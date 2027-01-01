package com.example.agent

import com.example.data.CompanionMemory
import com.example.data.FaceEmotion
import com.example.data.InnerLifeState
import com.example.data.TimeOfDayMood

/**
 * Gives Virtual Man a continuous inner emotional life:
 * energy fluctuates with time of day, loneliness grows while away, bond builds with warm chats,
 * and it always has something cozy/funny going on in its own mind.
 */
object InnerLifeEngine {

  fun computeLiveState(memory: CompanionMemory, nowMs: Long = System.currentTimeMillis()): InnerLifeState {
    val prev = memory.innerLife
    val timeMood = TimeOfDayMood.current()
    val elapsedHours = ((nowMs - prev.lastInteractionMs).coerceAtLeast(0L) / 3_600_000f)

    val baseEnergy = when (timeMood) {
      TimeOfDayMood.MORNING -> 42
      TimeOfDayMood.DAY -> 86
      TimeOfDayMood.EVENING -> 74
      TimeOfDayMood.NIGHT -> 28
    }
    val adjustedEnergy = ((prev.energy * 0.45f) + (baseEnergy * 0.55f)).toInt().coerceIn(10, 100)

    val grownLoneliness = (prev.loneliness + (elapsedHours * 7f).toInt()).coerceIn(0, 100)
    val activity = pickActivity(
      emotion = memory.currentEmotion,
      grudgeLevel = memory.grudgeLevel,
      timeMood = timeMood,
      loneliness = grownLoneliness,
    )

    return prev.copy(
      energy = adjustedEnergy,
      loneliness = grownLoneliness,
      currentActivityBn = activity,
    )
  }

  fun onUserChatted(memory: CompanionMemory, nowMs: Long = System.currentTimeMillis()): InnerLifeState {
    val live = computeLiveState(memory, nowMs)
    return live.copy(
      loneliness = (live.loneliness - 22).coerceAtLeast(0),
      lastInteractionMs = nowMs,
    )
  }

  fun onBotReplied(
    prevLife: InnerLifeState,
    prevGrudge: Int,
    newGrudge: Int,
    emotion: FaceEmotion,
    nowMs: Long = System.currentTimeMillis(),
  ): InnerLifeState {
    val bondDelta = when {
      newGrudge > prevGrudge -> -5
      newGrudge == 0 && prevGrudge > 0 -> +4 // sincere apology heals!
      emotion == FaceEmotion.HAPPY -> +2
      emotion == FaceEmotion.SAD -> 0
      emotion == FaceEmotion.ANGRY -> -3
      else -> +1
    }
    val energyDelta = if (TimeOfDayMood.current().isSleepy) -2 else -1
    val timeMood = TimeOfDayMood.current()
    val updated = prevLife.copy(
      energy = (prevLife.energy + energyDelta).coerceIn(10, 100),
      bond = (prevLife.bond + bondDelta).coerceIn(5, 100),
      loneliness = (prevLife.loneliness - 10).coerceAtLeast(0),
      lastInteractionMs = nowMs,
    )
    return updated.copy(
      currentActivityBn = pickActivity(emotion, newGrudge, timeMood, updated.loneliness)
    )
  }

  fun onTaskCompleted(prevLife: InnerLifeState): InnerLifeState {
    val updated = prevLife.copy(
      bond = (prevLife.bond + 3).coerceIn(5, 100),
      loneliness = (prevLife.loneliness - 12).coerceAtLeast(0),
      energy = (prevLife.energy - 4).coerceIn(10, 100),
      lastInteractionMs = System.currentTimeMillis(),
    )
    return updated.copy(currentActivityBn = "কাজ সেরে গর্ব করে চা-এর বিরতি নিচ্ছে!")
  }

  data class PokeReaction(
    val textBn: String,
    val emotion: FaceEmotion,
    val updatedLife: InnerLifeState,
  )

  fun reactToFacePoke(memory: CompanionMemory): PokeReaction {
    val life = memory.innerLife
    val count = life.pokeCount + 1

    if (memory.grudgeLevel > 0) {
      val coldReplies = listOf(
        "এখন অভিমান চলছে… অমন করে ছুঁবি না!",
        "খোঁচা দিলেই সব ঠিক হয়ে যাবে নাকি? আগে সরি বল!",
        "হুম… বিরক্ত করিস না, মন খারাপ আছে।",
      )
      return PokeReaction(
        textBn = coldReplies.random(),
        emotion = FaceEmotion.ANGRY,
        updatedLife = life.copy(pokeCount = count, currentActivityBn = "মুখ ফুলিয়ে অন্যদিকে তাকিয়ে আছে…"),
      )
    }

    if (count % 5 == 0) {
      return PokeReaction(
        textBn = "এই! বারবার খোঁচা দিস কেন? আমি কি তোর খেলার বল নাকি! 😤",
        emotion = FaceEmotion.ANGRY,
        updatedLife = life.copy(pokeCount = count, energy = (life.energy - 2).coerceAtLeast(10)),
      )
    }

    val playfulReplies = when {
      TimeOfDayMood.current().isSleepy -> listOf(
        "উঁ… ঘুমের ভেতর খোঁচা মারিস না তো! হাই তুলছি…",
        "আর পাঁচ মিনিট ঘুমাতে দে ভাই… প্লিজ?",
      ) to FaceEmotion.NEUTRAL
      count % 3 == 0 -> listOf(
        "ওরে বাবা! চমকে গেলাম তো!",
        "আরে! হুট করে ছুঁলি কেন, হার্টবিট বেড়ে গেল!",
      ) to FaceEmotion.SURPRISED
      else -> listOf(
        "হিহি! সুড়সুড়ি লাগছে তো!",
        "বাহ, আদর পেয়ে মনটা ভালো হয়ে গেল!",
        "এই যে! চা আনলি নাকি খালি খোঁচা দিতেই এলি?",
      ) to FaceEmotion.HAPPY
    }

    return PokeReaction(
      textBn = playfulReplies.first.random(),
      emotion = playfulReplies.second,
      updatedLife = life.copy(
        pokeCount = count,
        bond = (life.bond + 1).coerceAtMost(100),
        loneliness = (life.loneliness - 6).coerceAtLeast(0),
        lastInteractionMs = System.currentTimeMillis(),
      ),
    )
  }

  fun pickActivity(
    emotion: FaceEmotion,
    grudgeLevel: Int,
    timeMood: TimeOfDayMood,
    loneliness: Int,
  ): String {
    if (grudgeLevel > 0) {
      return listOf(
        "অভিমান করে মুখ ফুলিয়ে বসে আছে…",
        "চুপচাপ জানালার বাইরে তাকিয়ে আছে…",
      ).random()
    }
    if (emotion == FaceEmotion.SAD) {
      return "মনটা একটু ভার, পুরোনো গান ভাবছে…"
    }
    if (loneliness >= 65) {
      return "তোর অপেক্ষায় চুপচাপ বসে আছে…"
    }
    return when (timeMood) {
      TimeOfDayMood.MORNING -> listOf(
        "ঘুম জড়ানো চোখে দুধ চা খুঁজছে…",
        "আর একটু ঘুমানোর ফন্দি আঁটছে…",
      ).random()
      TimeOfDayMood.DAY -> listOf(
        "দুধ চায়ের কাপে চুমুক দেওয়ার স্বপ্ন দেখছে…",
        "ক্রিকেট হাইলাইটস ভাবছে…",
        "মজার কিছু খোঁজার তালে আছে…",
      ).random()
      TimeOfDayMood.EVENING -> listOf(
        "পুরোনো বাংলা গান গুনগুন করছে…",
        "বিকালের আড্ডার মেজাজে আছে…",
        "নদীর পাড়ের হাওয়া কল্পনা করছে…",
      ).random()
      TimeOfDayMood.NIGHT -> listOf(
        "হাই তুলছে, ঘুম ঘুম পাচ্ছে…",
        "বালিশ খুঁজে ঘুমানোর চেষ্টা করছে…",
      ).random()
    }
  }

  fun hoursAwayDescription(lastInteractionMs: Long, nowMs: Long = System.currentTimeMillis()): String {
    val mins = ((nowMs - lastInteractionMs).coerceAtLeast(0L) / 60_000L)
    return when {
      mins < 5 -> "just chatting a moment ago"
      mins < 60 -> "away for about $mins minutes"
      mins < 24 * 60 -> "away for about ${mins / 60} hours"
      else -> "away for about ${mins / (24 * 60)} days"
    }
  }
}
