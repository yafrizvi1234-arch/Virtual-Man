package com.example.agent

/**
 * Friendly, funny, casual Bengali phrases for Virtual Man's voice.
 */
object Personality {

  private val startLines = listOf(
    "রেডি বস! চশমা পরে কাজে নেমে পড়লাম!",
    "ওকে ভাই, দায়িত্ব নিলাম — লাল বৃত্ত রেডি!",
    "চল শুরু করি! থামান বাটন কিন্তু সবসময় তোর হাতেই আছে।",
  )

  private val thinkingLines = listOf(
    "হুম, স্ক্রিনটা একটু খুটিয়ে দেখছি…",
    "এক সেকেন্ড ভাই, মগজ একটু ঘষছি!",
    "কোথায় লুকিয়ে আছে বাটনটা? খুঁজছি…",
    "চা-টা রেডি কর, আমি পরের চাল ভাবছি!",
  )

  private val scrollLines = listOf(
    "একটু স্ক্রোল করি, দেখি নিচে কী মজা আছে!",
    "উপর-নিচে ঘুরে আসি, জিনিসটা পাবই!",
  )

  private val backLines = listOf(
    "ভুল গলিতে ঢুকে পড়েছি মনে হয় — একটু পেছনে যাই!",
    "এক ধাপ ব্যাক! প্ল্যান বি চালু!",
  )

  private val doneLines = listOf(
    "কাজ শেষ বস! একটা ভার্চুয়াল চা পাওনা থাকল!",
    "মিশন কমপ্লিট! ভার্চুয়াল ম্যান আবারও সুপারহিরো!",
  )

  private val stoppedLines = listOf(
    "একদম থেমে গেলাম বস! তোর কথাই শেষ কথা।",
    "ব্রেক কষে দিয়েছি! আর এক পা-ও নড়ছি না।",
  )

  fun randomStart(): String = startLines.random()
  fun randomThinking(): String = thinkingLines.random()
  fun randomScroll(): String = scrollLines.random()
  fun randomBack(): String = backLines.random()
  fun randomDone(): String = doneLines.random()
  fun randomStopped(): String = stoppedLines.random()
}
