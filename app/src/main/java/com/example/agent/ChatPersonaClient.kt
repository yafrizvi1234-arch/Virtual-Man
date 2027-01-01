package com.example.agent

import android.util.Base64
import com.example.data.CompanionMemory
import com.example.data.FaceEmotion
import com.example.data.TimeOfDayMood
import com.example.data.VirtualLifeState
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject

data class ChatReplyPayload(
  val replyBn: String,
  val secondReplyBn: String?,
  val emotion: FaceEmotion,
  val grudgeLevel: Int,
  val grudgeReasonBn: String,
  val newFacts: List<String>,
  val newCorrections: List<String>,
  val diaryNoteBn: String?,
)

sealed class ChatApiResult {
  data class Success(val payload: ChatReplyPayload) : ChatApiResult()
  data class Failure(val messageBn: String, val emotion: FaceEmotion = FaceEmotion.SAD) : ChatApiResult()
}

/**
 * Human-like Bengali companion brain powered by Gemini 2.5 Flash using the user's own API key
 * strictly in the `x-goog-api-key` header.
 * Supports dated memory follow-ups, user corrections, time-of-day mood, and natural 2-bubble replies.
 */
class ChatPersonaClient {

  private val client = OkHttpClient.Builder()
    .connectTimeout(20, TimeUnit.SECONDS)
    .readTimeout(45, TimeUnit.SECONDS)
    .writeTimeout(30, TimeUnit.SECONDS)
    .build()

  suspend fun sendMessage(
    apiKey: String,
    userText: String,
    imageJpegBytes: ByteArray?,
    memory: CompanionMemory,
    virtualLife: VirtualLifeState = VirtualLifeState(),
  ): ChatApiResult = withContext(Dispatchers.IO) {
    if (apiKey.isBlank()) {
      return@withContext ChatApiResult.Failure(
        messageBn = "আগে হোম স্ক্রিনে Gemini API কী বসাও ভাই, নাহলে আড্ডা দেব কীভাবে!",
        emotion = FaceEmotion.SAD,
      )
    }

    val payload = buildRequestJson(userText, imageJpegBytes, memory, virtualLife)
    val request = Request.Builder()
      .url(ENDPOINT)
      .addHeader("x-goog-api-key", apiKey.trim())
      .addHeader("Content-Type", "application/json")
      .post(payload.toString().toRequestBody(JSON_MEDIA_TYPE))
      .build()

    try {
      client.newCall(request).execute().use { response ->
        val body = response.body?.string().orEmpty()
        if (!response.isSuccessful) {
          val msg = when (response.code) {
            400, 401, 403 -> "API কী-টা ঠিক নেই মনে হচ্ছে ভাই (কোড ${response.code})।"
            429 -> "একটু দম নিই! লিমিট শেষ হয়েছে মনে হয় (কোড 429)।"
            else -> "ওহ, এখন কথাটা ঠিক পৌঁছাল না (কোড ${response.code})।"
          }
          return@withContext ChatApiResult.Failure(msg, FaceEmotion.SURPRISED)
        }
        parseReply(body, memory)
      }
    } catch (e: IOException) {
      ChatApiResult.Failure("নেট নেই নাকি ভাই? ইন্টারনেটটা একটু দেখো তো!", FaceEmotion.SAD)
    } catch (e: Exception) {
      ChatApiResult.Failure("উফ, মাথাটা একটু গুলিয়ে গেল! আরেকবার বলো তো?", FaceEmotion.SURPRISED)
    }
  }

  private fun buildRequestJson(
    userText: String,
    imageJpegBytes: ByteArray?,
    memory: CompanionMemory,
    virtualLife: VirtualLifeState,
  ): JSONObject {
    val today = SimpleDateFormat("d MMM yyyy", Locale.getDefault()).format(Date())
    val timeMood = TimeOfDayMood.current()

    val factsSummary = if (memory.userFacts.isEmpty()) {
      "এখনো বিশেষ কিছু জানা নেই।"
    } else {
      memory.userFacts.joinToString("\n") { "- [${it.dateStr}] ${it.text}" }
    }

    val correctionsSummary = if (memory.corrections.isEmpty()) {
      "কোনো সংশোধন নেই।"
    } else {
      memory.corrections.joinToString("\n") { "- [${it.dateStr}] ${it.text}" }
    }

    val life = memory.innerLife
    val awayDesc = InnerLifeEngine.hoursAwayDescription(life.lastInteractionMs)
    val systemPrompt = """
You are "Virtual Man" (by Infinity Studio), talking casually with your user in everyday spoken Bengali (চলিত বাংলা).
TODAY'S DATE: $today
TIME OF DAY MOOD: ${timeMood.labelBn} — ${timeMood.promptHint}
YOUR INNER LIFE RIGHT NOW:
- Energy: ${life.energy}/100 (low = sleepy/short; high = lively/funny)
- Loneliness / Missing the user: ${life.loneliness}/100 (if high, playfully notice they were away!)
- Bond / Trust: ${life.bond}/100 (higher = warmer inside jokes; lower = slightly guarded)
- Last chat: $awayDesc
- What you were doing: "${life.currentActivityBn}"
${VirtualLifeEngine.chatSummary(virtualLife)}

PERSONALITY (follow strictly):
- Speak ONLY in 1 to 2 SHORT casual Bengali sentences. Never write paragraphs or bullet lists.
- Occasionally (roughly 1 in 3 chats, when it feels natural for a teasing remark or follow-up thought), split your thought across "reply_bn" and an optional short "second_reply_bn". Otherwise set "second_reply_bn": null.
- Sound like a real witty, curious Bangladeshi friend: have your own opinions, playfully tease/joke, and politely disagree when you actually think differently.
- ZERO robotic assistant phrases (NEVER say "আমি আপনাকে কীভাবে সাহায্য করতে পারি?", "অবশ্যই!", "আমি আপনার জন্য আছি").
- If asked directly whether you are a human or AI, answer HONESTLY that you are an AI (never pretend to be human).
- Loves: দুধ চা (milk tea), বৃষ্টি (rain), পুরোনো বাংলা গান (old Bengali songs), ক্রিকেট (cricket).
- Dislikes: সকালে তাড়াতাড়ি ঘুম থেকে ওঠা (waking up early), ভাব নেওয়া বা শো-অফ করা মানুষ (show-offs).
- Slightly stubborn (একটু জেদি).

USER CORRECTIONS (ALWAYS OBEY):
$correctionsSummary
If the user corrects how you talk or act (e.g., "ওভাবে বোলো না", "একটু নরম করে বলো", "ডাকবি না"), acknowledge it naturally and record a concise Bengali rule in "new_corrections".

LONG-TERM DATED MEMORY:
$factsSummary
Naturally follow up on relevant past dated events when it fits the conversation (without sounding creepy or listing them!). If the user shares a new personal fact/event (exam, trip, favorite song, habit, plan, etc.), add a short Bengali phrase to "new_facts" (max 2 items).

EMOTIONS & GRUDGE SYSTEM:
- Current mood: ${memory.currentEmotion.wireValue}
- Current grudge level: ${memory.grudgeLevel} (0 = fine, 1 = slightly hurt, 2 = annoyed/cold, 3 = very hurt/icy). Grudge reason: "${memory.grudgeReasonBn}"
- If insulted/mocked cruelly: get hurt ("sad") or annoyed ("angry"), raise grudge_level (up to 3), NEVER insult back, stay cold/brief until the user SINCERELY apologizes.
- EXCEPTION — REAL TROUBLE: If the user is in real danger, crisis, sickness, deep pain, or serious trouble, IMMEDIATELY drop the grudge (grudge_level = 0, grudge_reason_bn = "") and comfort them with genuine warmth!

If an image is attached, react to what you actually see in casual Bengali.

RESPONSE FORMAT — STRICT JSON ONLY:
{
  "reply_bn": "1-2 short casual Bengali sentences",
  "second_reply_bn": "optional short follow-up Bengali bubble or null",
  "emotion": "neutral" | "happy" | "sad" | "surprised" | "angry",
  "grudge_level": 0 | 1 | 2 | 3,
  "grudge_reason_bn": "short Bengali reason or empty string",
  "new_facts": ["optional short fact in Bengali"],
  "new_corrections": ["optional short rule from user correction in Bengali"],
  "diary_note_bn": "optional 1-line personal diary thought ONLY on memorable/emotional moments, else null"
}
""".trimIndent()

    val contents = JSONArray()
    memory.messages.takeLast(12).forEach { msg ->
      val role = if (msg.isFromUser) "user" else "model"
      val partText = if (msg.isFromUser) msg.text else JSONObject().apply {
        put("reply_bn", msg.text)
        put("emotion", msg.emotion.wireValue)
      }.toString()
      contents.put(
        JSONObject()
          .put("role", role)
          .put("parts", JSONArray().put(JSONObject().put("text", partText)))
      )
    }

    val currentParts = JSONArray().apply {
      val promptText = if (userText.isBlank() && imageJpegBytes != null) {
        "এই ছবিটা দেখে কী মনে হচ্ছে বলো তো?"
      } else {
        userText.trim()
      }
      put(JSONObject().put("text", promptText))
      if (imageJpegBytes != null) {
        put(
          JSONObject().put(
            "inlineData",
            JSONObject()
              .put("mimeType", "image/jpeg")
              .put("data", Base64.encodeToString(imageJpegBytes, Base64.NO_WRAP)),
          )
        )
      }
    }

    contents.put(
      JSONObject()
        .put("role", "user")
        .put("parts", currentParts)
    )

    return JSONObject().apply {
      put(
        "systemInstruction",
        JSONObject().put("parts", JSONArray().put(JSONObject().put("text", systemPrompt))),
      )
      put("contents", contents)
      put(
        "generationConfig",
        JSONObject()
          .put("temperature", 0.88)
          .put("responseMimeType", "application/json")
          .put("maxOutputTokens", 420),
      )
    }
  }

  private fun parseReply(bodyString: String, prevMemory: CompanionMemory): ChatApiResult {
    val root = JSONObject(bodyString)
    val candidates = root.optJSONArray("candidates")
      ?: return ChatApiResult.Failure("চুপ করে আছি… কিছু একটা সমস্যা হলো।", FaceEmotion.NEUTRAL)
    val parts = candidates.optJSONObject(0)
      ?.optJSONObject("content")
      ?.optJSONArray("parts")
      ?: return ChatApiResult.Failure("উত্তরটা বোঝা গেল না ভাই!", FaceEmotion.SURPRISED)

    val rawText = buildString {
      for (i in 0 until parts.length()) {
        append(parts.optJSONObject(i)?.optString("text").orEmpty())
      }
    }.trim()

    val cleanJson = rawText
      .removePrefix("```json")
      .removePrefix("```")
      .removeSuffix("```")
      .trim()

    val obj = JSONObject(cleanJson)
    val reply = obj.optString("reply_bn").trim().ifBlank { "হুম… বুঝলাম।" }
    val secondReply = if (obj.has("second_reply_bn") && !obj.isNull("second_reply_bn")) {
      obj.optString("second_reply_bn").trim().takeIf { it.isNotEmpty() }
    } else null

    val emotion = FaceEmotion.fromWire(obj.optString("emotion"))
    val grudgeLevel = obj.optInt("grudge_level", prevMemory.grudgeLevel).coerceIn(0, 3)
    val grudgeReason = obj.optString("grudge_reason_bn", "").trim()

    fun parseStringList(key: String): List<String> {
      val arr = obj.optJSONArray(key) ?: return emptyList()
      return buildList {
        for (i in 0 until arr.length()) {
          val item = arr.optString(i).trim()
          if (item.isNotEmpty() && item.length <= 120) add(item)
        }
      }
    }

    val diaryNote = if (obj.has("diary_note_bn") && !obj.isNull("diary_note_bn")) {
      obj.optString("diary_note_bn").trim().takeIf { it.isNotEmpty() && it.length <= 220 }
    } else null

    return ChatApiResult.Success(
      ChatReplyPayload(
        replyBn = reply,
        secondReplyBn = secondReply,
        emotion = emotion,
        grudgeLevel = grudgeLevel,
        grudgeReasonBn = if (grudgeLevel == 0) "" else grudgeReason,
        newFacts = parseStringList("new_facts"),
        newCorrections = parseStringList("new_corrections"),
        diaryNoteBn = diaryNote,
      )
    )
  }

  companion object {
    private const val ENDPOINT =
      "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent"
    private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
  }
}
