package com.example.agent

import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

data class GeminiHttpResponse(
  val code: Int,
  val body: String,
  val modelId: String = "",
)

/**
 * Calls Gemini `generateContent` using `gemini-4-carbon` first, adapts `generationConfig`
 * for Gemini 4 thinking models, and automatically falls back / discovers active models
 * via `/v1beta/models` if any model ID returns 404.
 */
object GeminiModelResolver {

  private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
  private val DEFAULT_MODELS = listOf(
    "gemini-4-carbon",
    "gemini-3.8-flash",
    "gemini-3.5-flash-lite",
    "gemini-2.5-flash",
  )

  @Volatile
  private var activeModel: String = DEFAULT_MODELS.first()

  @Volatile
  private var carbonCooldownUntilMs: Long = 0L

  fun postGenerateContent(
    client: OkHttpClient,
    apiKey: String,
    payloadJson: String,
  ): GeminiHttpResponse = postGenerateContent(client, apiKey) { modelId ->
    adaptPayloadForModel(modelId, payloadJson)
  }

  fun postGenerateContent(
    client: OkHttpClient,
    apiKey: String,
    payloadForModel: (modelId: String) -> String,
  ): GeminiHttpResponse {
    val cleanKey = sanitizeApiKey(apiKey)
    val tried = linkedSetOf<String>()
    val now = System.currentTimeMillis()
    val carbonInCooldown = now < carbonCooldownUntilMs

    val orderedDefaults = if (carbonInCooldown) {
      DEFAULT_MODELS.filterNot { it == "gemini-4-carbon" } + "gemini-4-carbon"
    } else {
      DEFAULT_MODELS
    }
    val candidates = buildList {
      if (!carbonInCooldown || activeModel != "gemini-4-carbon") {
        add(activeModel)
      }
      addAll(orderedDefaults)
    }

    var lastResult = GeminiHttpResponse(code = 404, body = "")
    var carbonRateLimited = false

    for (model in candidates) {
      if (!tried.add(model)) continue
      lastResult = executeWithAdaptiveRetry(client, cleanKey, model, payloadForModel(model))
      if (lastResult.code in 200..299) {
        activeModel = model
        if (model == "gemini-4-carbon") {
          carbonCooldownUntilMs = 0L
        } else if (carbonRateLimited) {
          // Keep Carbon in cooldown for 5 minutes so every step doesn't burn a 429 request
          carbonCooldownUntilMs = System.currentTimeMillis() + 5 * 60_000L
        }
        return lastResult
      }
      if (model == "gemini-4-carbon" && lastResult.code == 429) {
        carbonRateLimited = true
      }
      if (!shouldFallbackToNextModel(lastResult.code)) {
        return lastResult
      }
    }

    // Dynamic fallback: query available models for this API key if static IDs returned 404/429/5xx
    val discoveredList = discoverAvailableModels(client, cleanKey)
    for (discovered in discoveredList) {
      if (!tried.add(discovered)) continue
      lastResult = executeWithAdaptiveRetry(client, cleanKey, discovered, payloadForModel(discovered))
      if (lastResult.code in 200..299) {
        activeModel = discovered
        if (carbonRateLimited && discovered != "gemini-4-carbon") {
          carbonCooldownUntilMs = System.currentTimeMillis() + 5 * 60_000L
        }
        return lastResult
      }
      if (!shouldFallbackToNextModel(lastResult.code)) {
        return lastResult
      }
    }

    // Brief backoff & single retry on the highest-quota Flash/Flash-Lite model if all models hit 429/503
    if (lastResult.code == 429 || lastResult.code == 503) {
      val backoffModel = (discoveredList + orderedDefaults)
        .firstOrNull { it.contains("flash-lite") }
        ?: (discoveredList + orderedDefaults).firstOrNull { it.contains("flash") }
      if (backoffModel != null) {
        runCatching { Thread.sleep(2200L) }
        val retryRes = executeWithAdaptiveRetry(client, cleanKey, backoffModel, payloadForModel(backoffModel))
        if (retryRes.code in 200..299) {
          activeModel = backoffModel
        }
        return retryRes
      }
    }

    return lastResult
  }

  private fun shouldFallbackToNextModel(code: Int): Boolean =
    code == 404 || code == 429 || code in 500..599

  fun postGenerateWithSpecificModel(
    client: OkHttpClient,
    apiKey: String,
    modelId: String,
    payloadJson: String,
  ): GeminiHttpResponse {
    val cleanKey = sanitizeApiKey(apiKey)
    val res = executeWithAdaptiveRetry(client, cleanKey, modelId, payloadJson)
    if (res.code in 200..299) {
      activeModel = modelId
    }
    return res
  }

  fun resetStateForTest() {
    activeModel = DEFAULT_MODELS.first()
    carbonCooldownUntilMs = 0L
  }

  private fun sanitizeApiKey(apiKey: String): String =
    apiKey.replace(Regex("[\\s\\r\\n]+"), "")

  private fun executeWithAdaptiveRetry(
    client: OkHttpClient,
    apiKey: String,
    modelId: String,
    payloadJson: String,
  ): GeminiHttpResponse {
    val first = executeGenerate(client, apiKey, modelId, payloadJson)
    if (first.code == 400 && payloadJson.contains("\"thinkingConfig\"")) {
      // Retry without thinkingConfig in case an endpoint/model rejects thinkingConfig fields
      val stripped = stripThinkingConfig(payloadJson)
      return executeGenerate(client, apiKey, modelId, stripped)
    }
    return first
  }

  private fun executeGenerate(
    client: OkHttpClient,
    apiKey: String,
    modelId: String,
    payloadJson: String,
  ): GeminiHttpResponse {
    val url = "https://generativelanguage.googleapis.com/v1beta/models/$modelId:generateContent"
    val request = Request.Builder()
      .url(url)
      .addHeader("x-goog-api-key", apiKey)
      .addHeader("Content-Type", "application/json")
      .post(payloadJson.toRequestBody(JSON_MEDIA_TYPE))
      .build()
    client.newCall(request).execute().use { response ->
      return GeminiHttpResponse(
        code = response.code,
        body = response.body?.string().orEmpty(),
        modelId = modelId,
      )
    }
  }

  fun adaptPayloadForModel(modelId: String, payloadJson: String): String {
    if (!modelId.startsWith("gemini-4")) return payloadJson
    // Gemini 4 Carbon deprecates sampling params (temperature/topP/topK) and counts thinking tokens in maxOutputTokens.
    var out = payloadJson
      .replace(Regex(""""(?:temperature|topP|topK)"\s*:\s*[-0-9.]+\s*,?\s*"""), "")
      .replace(Regex(""",\s*}"""), "}")
    out = out.replace(Regex(""""maxOutputTokens"\s*:\s*\d+""")) { "\"maxOutputTokens\":8192" }
    if (!out.contains("\"thinkingConfig\"")) {
      out = out.replaceFirst(
        Regex(""""generationConfig"\s*:\s*\{"""),
        "\"generationConfig\":{\"thinkingConfig\":{\"thinkingLevel\":\"LOW\"},",
      )
      out = out.replace(Regex(""",\s*}"""), "}")
    }
    return out
  }

  private fun stripThinkingConfig(payloadJson: String): String =
    payloadJson
      .replace(Regex(""""thinkingConfig"\s*:\s*\{[^}]*\}\s*,?\s*"""), "")
      .replace(Regex(""",\s*}"""), "}")

  fun extractFirstJsonObject(rawText: String): String? {
    val cleaned = rawText
      .trim()
      .removePrefix("```json")
      .removePrefix("```")
      .removeSuffix("```")
      .trim()
    val start = cleaned.indexOf('{')
    if (start < 0) return null

    var inString = false
    var escaped = false
    var depth = 0
    for (i in start until cleaned.length) {
      val c = cleaned[i]
      if (escaped) {
        escaped = false
      } else if (c == '\\' && inString) {
        escaped = true
      } else if (c == '"') {
        inString = !inString
      } else if (!inString) {
        if (c == '{') {
          depth++
        } else if (c == '}') {
          depth--
          if (depth == 0) {
            return cleaned.substring(start, i + 1)
          }
        }
      }
    }
    return null
  }

  private fun discoverAvailableModels(
    client: OkHttpClient,
    apiKey: String,
  ): List<String> {
    val request = Request.Builder()
      .url("https://generativelanguage.googleapis.com/v1beta/models")
      .addHeader("x-goog-api-key", apiKey)
      .get()
      .build()
    return runCatching {
      client.newCall(request).execute().use { response ->
        if (!response.isSuccessful) return@use emptyList()
        pickBestModelsFromListJson(response.body?.string().orEmpty())
      }
    }.getOrDefault(emptyList())
  }

  fun pickBestModelFromListJson(rawJson: String): String? =
    pickBestModelsFromListJson(rawJson).firstOrNull()

  fun pickBestModelsFromListJson(rawJson: String): List<String> {
    val modelsArrayStart = Regex(""""models"\s*:\s*\[""").find(rawJson)?.range?.last?.plus(1) ?: return emptyList()
    val nameRegex = Regex(""""name"\s*:\s*"models/([^"]+)"""")
    val genRegex = Regex(""""supportedGenerationMethods"\s*:\s*\[[^\]]*"generateContent"[^\]]*]""", RegexOption.DOT_MATCHES_ALL)

    val valid = mutableListOf<String>()
    var i = modelsArrayStart
    var inString = false
    var escaped = false
    var depth = 0
    var objectStart = -1

    while (i < rawJson.length) {
      val c = rawJson[i]
      if (escaped) {
        escaped = false
      } else if (c == '\\' && inString) {
        escaped = true
      } else if (c == '"') {
        inString = !inString
      } else if (!inString) {
        when (c) {
          '{' -> {
            if (depth == 0) objectStart = i
            depth++
          }
          '}' -> {
            depth--
            if (depth == 0 && objectStart >= 0) {
              val objSlice = rawJson.substring(objectStart, i + 1)
              val rawName = nameRegex.find(objSlice)?.groupValues?.getOrNull(1)?.trim().orEmpty()
              val isChatCandidate = rawName.startsWith("gemini-") &&
                !rawName.contains("tts") &&
                !rawName.contains("image") &&
                !rawName.contains("embedding") &&
                !rawName.contains("live") &&
                !rawName.contains("cyber")
              if (isChatCandidate && genRegex.containsMatchIn(objSlice)) {
                valid.add(rawName)
              }
              objectStart = -1
            }
          }
          ']' -> if (depth == 0) break
        }
      }
      i++
    }

    val ordered = linkedSetOf<String>()
    valid.reversed().filter { it == "gemini-4-carbon" }.forEach { ordered.add(it) }
    valid.reversed().filter { it.startsWith("gemini-4") }.forEach { ordered.add(it) }
    valid.reversed().filter { it.contains("flash") && !it.contains("lite") }.forEach { ordered.add(it) }
    valid.reversed().filter { it.contains("flash") }.forEach { ordered.add(it) }
    valid.reversed().forEach { ordered.add(it) }
    return ordered.toList()
  }
}
