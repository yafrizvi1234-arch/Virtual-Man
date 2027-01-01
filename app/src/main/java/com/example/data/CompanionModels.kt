package com.example.data

import java.util.Calendar

enum class FaceEmotion(val wireValue: String, val labelBn: String) {
  NEUTRAL("neutral", "স্বাভাবিক"),
  HAPPY("happy", "খুশি"),
  SAD("sad", "মন খারাপ"),
  SURPRISED("surprised", "অবাক"),
  ANGRY("angry", "অভিমানী / রাগী"),
  ;

  companion object {
    fun fromWire(raw: String?): FaceEmotion {
      val clean = raw?.trim()?.lowercase().orEmpty()
      return entries.firstOrNull { it.wireValue == clean } ?: NEUTRAL
    }
  }
}

enum class TimeOfDayMood(
  val labelBn: String,
  val isSleepy: Boolean,
  val promptHint: String,
) {
  MORNING(
    labelBn = "সকালের আলসেমি",
    isSleepy = true,
    promptHint = "It is morning right now — you dislike waking up early, so sound slightly groggy/reluctant and crave hot milk tea.",
  ),
  DAY(
    labelBn = "চনমনে দুপুর",
    isSleepy = false,
    promptHint = "It is midday/afternoon — you are curious, witty, slightly opinionated, and energetic.",
  ),
  EVENING(
    labelBn = "আড্ডার বিকাল/সন্ধ্যা",
    isSleepy = false,
    promptHint = "It is late afternoon/evening — cozy mood, love thinking about milk tea, rain, old Bengali songs, or cricket.",
  ),
  NIGHT(
    labelBn = "ঘুম ঘুম রাত",
    isSleepy = true,
    promptHint = "It is late night right now — you feel sleepy and soft-spoken, occasionally yawning or reminding them to sleep soon (unless they are in real trouble).",
  ),
  ;

  companion object {
    fun current(): TimeOfDayMood {
      val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
      return when (hour) {
        in 5..10 -> MORNING
        in 11..15 -> DAY
        in 16..20 -> EVENING
        else -> NIGHT
      }
    }
  }
}

data class MemoryFact(
  val text: String,
  val dateStr: String,
  val isCorrection: Boolean = false,
)

data class ChatMessage(
  val id: String,
  val isFromUser: Boolean,
  val text: String,
  val timestampMs: Long,
  val emotion: FaceEmotion = FaceEmotion.NEUTRAL,
  val imagePath: String? = null,
)

data class InnerLifeState(
  val energy: Int = 78,
  val loneliness: Int = 18,
  val bond: Int = 35,
  val lastInteractionMs: Long = System.currentTimeMillis(),
  val currentActivityBn: String = "দুধ চায়ের স্বপ্ন দেখছে…",
  val pokeCount: Int = 0,
)

data class CompanionMemory(
  val messages: List<ChatMessage> = emptyList(),
  val userFacts: List<MemoryFact> = emptyList(),
  val corrections: List<MemoryFact> = emptyList(),
  val currentEmotion: FaceEmotion = FaceEmotion.NEUTRAL,
  val grudgeLevel: Int = 0, // 0 = chill, 1..3 = annoyed/cold until sincere apology
  val grudgeReasonBn: String = "",
  val ttsEnabled: Boolean = true,
  val callsEnabled: Boolean = true,
  val moodIntensity: Float = 0.65f,
  val innerLife: InnerLifeState = InnerLifeState(),
)

data class VirtualNote(
  val id: String,
  val title: String,
  val body: String,
  val updatedAtMs: Long,
)

data class VirtualTodo(
  val id: String,
  val text: String,
  val isDone: Boolean,
)

enum class BuiltInDrawing(val titleBn: String, val captionBn: String) {
  MILK_TEA("দুধ চা", "গরম এক কাপ দুধ চা ছাড়া জীবন চলে নাকি!"),
  RAIN("বৃষ্টি", "জানালার পাশে বৃষ্টি আর পুরোনো বাংলা গান… আহা!"),
  CRICKET("ক্রিকেট", "শেষ ওভারে ছয় মারার উত্তেজনা কেউ ভুলতে পারে?"),
  RIVERSIDE("নদীর পাড়", "বিকালের হাওয়া, নদীর ঢেউ আর একদম শান্ত মন।"),
}

data class VirtualPhoneData(
  val notes: List<VirtualNote> = emptyList(),
  val todos: List<VirtualTodo> = emptyList(),
  val savedPhotoPaths: List<String> = emptyList(),
)
