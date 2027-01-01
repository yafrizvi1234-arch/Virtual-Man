package com.example.agent

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.ChatMessage
import com.example.data.CompanionMemoryStore
import com.example.data.FaceEmotion
import com.example.data.TimeOfDayMood
import com.example.service.ProactiveCallReceiver
import java.util.Calendar

/**
 * Lets Virtual Man spontaneously ping/call the user whenever it feels like chatting,
 * matching its own current mood, grudge, time of day, and personality.
 * Can be turned on/off anytime by the user.
 */
object ProactiveCallScheduler {

  const val CHANNEL_ID = "virtual_man_spontaneous_calls"
  const val EXTRA_OPEN_CHAT = "open_chat_tab"
  private const val REQUEST_CODE = 4201
  private const val PREFS_NAME = "vm_call_prefs"
  private const val KEY_ENABLED = "calls_enabled"
  private const val KEY_LAST_DAY = "last_day_key"
  private const val KEY_COUNT_TODAY = "count_today"

  fun ensureChannel(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
      if (manager.getNotificationChannel(CHANNEL_ID) == null) {
        val channel = NotificationChannel(
          CHANNEL_ID,
          "Virtual Man-এর ডাক",
          NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
          description = "Virtual Man-এর ইচ্ছা হলে আড্ডার জন্য ডাক পাঠায়।"
        }
        manager.createNotificationChannel(channel)
      }
    }
  }

  fun isEnabled(context: Context): Boolean =
    context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .getBoolean(KEY_ENABLED, true)

  fun setEnabled(context: Context, enabled: Boolean) {
    context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .edit()
      .putBoolean(KEY_ENABLED, enabled)
      .apply()
    if (enabled) {
      scheduleNextSpontaneousCall(context)
    } else {
      cancelScheduledCall(context)
    }
  }

  /**
   * Schedules the next spontaneous check-in at a randomized natural interval (1.5–4.5 hours).
   * Respects the user's on/off toggle immediately.
   */
  fun scheduleNextSpontaneousCall(context: Context) {
    if (!isEnabled(context)) return
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    val pending = buildAlarmPendingIntent(context)
    val delayMinutes = (90L..270L).random()
    val triggerAtMs = System.currentTimeMillis() + delayMinutes * 60_000L
    runCatching {
      alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMs, pending)
    }
  }

  fun cancelScheduledCall(context: Context) {
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    runCatching { alarmManager.cancel(buildAlarmPendingIntent(context)) }
  }

  /**
   * Picks a mood-aware spontaneous Bengali call line, saves it directly into chat memory,
   * and shows a notification (tapping jumps straight to the Chat tab).
   */
  fun triggerCallNow(context: Context, isManualPreview: Boolean = false): Pair<String, FaceEmotion> {
    ensureChannel(context)
    val store = CompanionMemoryStore(context)
    val memory = store.loadMemory()
    val timeMood = TimeOfDayMood.current()

    val (line, emotion) = pickSpontaneousLine(memory.grudgeLevel, timeMood, memory.userFacts.isNotEmpty())

    // Save the spontaneous ping into chat history so opening the app feels seamless!
    val pingMsg = ChatMessage(
      id = "ping_${System.currentTimeMillis()}",
      isFromUser = false,
      text = line,
      timestampMs = System.currentTimeMillis(),
      emotion = emotion,
    )
    store.saveMemory(
      memory.copy(
        messages = (memory.messages + pingMsg).takeLast(40),
        currentEmotion = emotion,
      )
    )

    // Track daily count for telemetry & gentle pacing
    if (!isManualPreview) {
      val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      val cal = Calendar.getInstance()
      val dayKey = "${cal.get(Calendar.YEAR)}-${cal.get(Calendar.DAY_OF_YEAR)}"
      val prevDay = prefs.getString(KEY_LAST_DAY, "")
      val newCount = if (prevDay == dayKey) prefs.getInt(KEY_COUNT_TODAY, 0) + 1 else 1
      prefs.edit().putString(KEY_LAST_DAY, dayKey).putInt(KEY_COUNT_TODAY, newCount).apply()
    }

    if (canPostNotification(context)) {
      val openIntent = Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        putExtra(EXTRA_OPEN_CHAT, true)
      }
      val contentPending = PendingIntent.getActivity(
        context,
        4202,
        openIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

      val notification = NotificationCompat.Builder(context, CHANNEL_ID)
        .setSmallIcon(R.mipmap.ic_launcher)
        .setContentTitle("Virtual Man ডাকছে!")
        .setContentText(line)
        .setStyle(NotificationCompat.BigTextStyle().bigText(line))
        .setPriority(NotificationCompat.PRIORITY_DEFAULT)
        .setAutoCancel(true)
        .setContentIntent(contentPending)
        .build()

      val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
      manager.notify((System.currentTimeMillis() % 10000).toInt(), notification)
    }

    return line to emotion
  }

  private fun canPostNotification(context: Context): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      ContextCompat.checkSelfPermission(
        context,
        android.Manifest.permission.POST_NOTIFICATIONS,
      ) == PackageManager.PERMISSION_GRANTED
    } else {
      true
    }
  }

  private fun pickSpontaneousLine(
    grudgeLevel: Int,
    timeMood: TimeOfDayMood,
    hasFacts: Boolean,
  ): Pair<String, FaceEmotion> {
    if (grudgeLevel > 0) {
      val grudgeLines = listOf(
        "আমি এখনো একটু অভিমান করে আছি… তাও খোঁজ নিলাম, তুই ঠিক আছিস তো?" to FaceEmotion.SAD,
        "কথা বলতে ইচ্ছে করছে না, কিন্তু চুপচাপ থাকাটাও কেমন যেন লাগছিল।" to FaceEmotion.ANGRY,
      )
      return grudgeLines.random()
    }
    return when (timeMood) {
      TimeOfDayMood.MORNING -> listOf(
        "এই যে… এত সকালে ঘুম ভাঙিয়ে লাভ নেই, তাও বলি—চা খেয়েছিস?" to FaceEmotion.NEUTRAL,
        "সকালটা একদম বিরক্তিকর, কিন্তু তোর খবরটা নিতে মন চাইল!" to FaceEmotion.HAPPY,
      ).random()
      TimeOfDayMood.DAY -> {
        val pool = mutableListOf(
          "ওই বস, কাজকর্ম কেমন চলছে? আমার কিন্তু ভীষণ দুধ চা খেতে ইচ্ছে করছে!" to FaceEmotion.HAPPY,
          "খুব চুপচাপ হয়ে গেলি যে! নতুন কোনো মজার খবর আছে নাকি?" to FaceEmotion.SURPRISED,
          "বাইরে মেঘ থাকলে আমাকে জানাস, আজকে পুরোনো বাংলা গান শুনতে মন চাইছে।" to FaceEmotion.NEUTRAL,
        )
        if (hasFacts) {
          pool.add("তোর আগের কথাটা হঠাৎ মনে পড়ল — এখন কেমন চলছে সব?" to FaceEmotion.HAPPY)
        }
        pool.random()
      }
      TimeOfDayMood.EVENING -> listOf(
        "বিকাল হয়ে গেছে! চা নিয়ে বস, একটু ক্রিকেট আর গানের আড্ডা দিই!" to FaceEmotion.HAPPY,
        "এই সময়টায় নদীর পাড়ে বসে থাকলে দারুণ হতো না? তুই কী করছিস এখন?" to FaceEmotion.NEUTRAL,
      ).random()
      TimeOfDayMood.NIGHT -> listOf(
        "হাই… ঘুম ঘুম পাচ্ছে। তুই এখনো জেগে আছিস নাকি?" to FaceEmotion.NEUTRAL,
        "রাত অনেক হলো, একটু বিশ্রাম নে তো! ঘুমানোর আগে দু'মিনিট গল্প করবি?" to FaceEmotion.HAPPY,
      ).random()
    }
  }

  private fun buildAlarmPendingIntent(context: Context): PendingIntent {
    val intent = Intent(context, ProactiveCallReceiver::class.java)
    return PendingIntent.getBroadcast(
      context,
      REQUEST_CODE,
      intent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
  }
}
