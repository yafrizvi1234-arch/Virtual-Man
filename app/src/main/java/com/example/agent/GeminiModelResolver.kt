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
    val candidates = listOf(activeModel) + DEFAULT_MODELS

    var lastResult = GeminiHttpResponse(code = 404, body = "")
    for (model in candidates) {
      if (!tried.add(model)) continue
      lastResult = executeWithAdaptiveRetry(client, cleanKey, model, payloadForModel(model))
      if (lastResult.code != 404) {
        if (lastResult.code in 200..299) {
          activeModel = model
        }
        return lastResult
      }
    }

    // Dynamic fallback: query available models for this API key if static IDs returned 404
    val discovered = discoverAvailableModel(client, cleanKey)
    if (discovered != null && tried.add(discovered)) {
      lastResult = executeWithAdaptiveRetry(client, cleanKey, discovered, payloadForModel(discovered))
      if (lastResult.code in 200..299) {
        activeModel = discovered
      }
    }
    return lastResult
  }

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

  private fun discoverAvailableModel(
    client: OkHttpClient,
    apiKey: String,
  ): String? {
    val request = Request.Builder()
      .url("https://generativelanguage.googleapis.com/v1beta/models")
      .addHeader("x-goog-api-key", apiKey)
      .get()
      .build()
    return runCatching {
      client.newCall(request).execute().use { response ->
        if (!response.isSuccessful) return@use null
        pickBestModelFromListJson(response.body?.string().orEmpty())
      }
    }.getOrNull()
  }

  fun pickBestModelFromListJson(rawJson: String): String? {
    val modelsArrayStart = Regex(""""models"\s*:\s*\[""").find(rawJson)?.range?.last?.plus(1) ?: return null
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

    return valid.lastOrNull { it == "gemini-4-carbon" }
      ?: valid.lastOrNull { it.startsWith("gemini-4") }
      ?: valid.lastOrNull { it.contains("flash") && !it.contains("lite") }
      ?: valid.lastOrNull { it.contains("flash") }
      ?: valid.lastOrNull()
  }
}
