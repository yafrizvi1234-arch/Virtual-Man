package com.example.data

import android.content.Context
import java.io.File
import org.json.JSONArray
import org.json.JSONObject

/**
 * Persists Virtual Man's 100% virtual human life (wallet, meals, room, health, goals, friends,
 * diary, stubbornness/anger, and logs) privately inside app internal storage (`filesDir/virtual_life.json`).
 */
class VirtualLifeStore(context: Context) {

  private val lifeFile = File(context.filesDir, "virtual_life.json")

  fun load(): VirtualLifeState {
    if (!lifeFile.exists()) return VirtualLifeState()
    return runCatching {
      val root = JSONObject(lifeFile.readText())
      val owned = buildSet {
        val arr = root.optJSONArray("ownedItemIds") ?: JSONArray()
        for (i in 0 until arr.length()) {
          val id = arr.optString(i).trim()
          if (id.isNotEmpty()) add(id)
        }
        add("shirt_white")
        add("pant_grey")
        add("room_bed")
      }
      val logs = buildList {
        val arr = root.optJSONArray("logs") ?: JSONArray()
        for (i in 0 until arr.length()) {
          val obj = arr.optJSONObject(i) ?: continue
          add(
            LifeLogEntry(
              id = obj.optString("id", "log_$i"),
              textBn = obj.optString("textBn", ""),
              timestampMs = obj.optLong("timestampMs", System.currentTimeMillis()),
              amountDeltaTaka = obj.optInt("amountDeltaTaka", 0),
            )
          )
        }
      }.ifEmpty { VirtualLifeState().logs }

      val friends = buildList {
        val arr = root.optJSONArray("friendUpdates") ?: JSONArray()
        for (i in 0 until arr.length()) {
          val obj = arr.optJSONObject(i) ?: continue
          add(
            VirtualFriendUpdate(
              id = obj.optString("id", "fr_$i"),
              friendNameBn = obj.optString("friendNameBn", "বন্ধু"),
              topicBn = obj.optString("topicBn", "আড্ডা"),
              messageBn = obj.optString("messageBn", ""),
              moodBn = obj.optString("moodBn", "খুশি"),
              timestampMs = obj.optLong("timestampMs", System.currentTimeMillis()),
            )
          )
        }
      }.ifEmpty { defaultFriendUpdates() }

      val diary = buildList {
        val arr = root.optJSONArray("diaryEntries") ?: JSONArray()
        for (i in 0 until arr.length()) {
          val obj = arr.optJSONObject(i) ?: continue
          add(
            DiaryEntry(
              id = obj.optString("id", "d_$i"),
              dateStr = obj.optString("dateStr", "আজ"),
              textBn = obj.optString("textBn", ""),
              weatherLabelBn = obj.optString("weatherLabelBn", "টিপটিপ বৃষ্টি"),
              doodleTag = obj.optString("doodleTag", "tea"),
              timestampMs = obj.optLong("timestampMs", System.currentTimeMillis()),
            )
          )
        }
      }.ifEmpty { VirtualLifeState().diaryEntries }

      val goalObj = root.optJSONObject("goal")
      val goal = if (goalObj != null) {
        VirtualGoal(
          id = goalObj.optString("id", "goal_guitar"),
          titleBn = goalObj.optString("titleBn", "নতুন অ্যাকোস্টিক গিটার"),
          targetTaka = goalObj.optInt("targetTaka", 800).coerceAtLeast(100),
          savedTaka = goalObj.optInt("savedTaka", 0).coerceAtLeast(0),
          completed = goalObj.optBoolean("completed", false),
        )
      } else VirtualLifeState().goal

      val accRaw = if (root.has("equippedAccessoryId") && !root.isNull("equippedAccessoryId")) {
        root.optString("equippedAccessoryId").takeIf { it.isNotBlank() }
      } else null
      val refusedJobId = if (root.has("pendingRefusedJobId") && !root.isNull("pendingRefusedJobId")) {
        root.optString("pendingRefusedJobId").takeIf { it.isNotBlank() }
      } else null
      val refusedNote = if (root.has("pendingRefusalNoteBn") && !root.isNull("pendingRefusalNoteBn")) {
        root.optString("pendingRefusalNoteBn").takeIf { it.isNotBlank() }
      } else null

      VirtualLifeState(
        walletTaka = root.optInt("walletTaka", 350).coerceAtLeast(0),
        hunger = root.optInt("hunger", 72).coerceIn(0, 100),
        health = root.optInt("health", 92).coerceIn(0, 100),
        healthStatus = runCatching {
          HealthStatus.valueOf(root.optString("healthStatus", HealthStatus.HEALTHY.name))
        }.getOrDefault(HealthStatus.HEALTHY),
        isSleeping = root.optBoolean("isSleeping", false),
        lampOn = root.optBoolean("lampOn", true),
        currentActivity = runCatching {
          DailyActivity.valueOf(root.optString("currentActivity", DailyActivity.PLAYING_CRICKET.name))
        }.getOrDefault(DailyActivity.PLAYING_CRICKET),
        weather = runCatching {
          WeatherType.valueOf(root.optString("weather", WeatherType.RAINY.name))
        }.getOrDefault(WeatherType.RAINY),
        angerLevel = root.optInt("angerLevel", 0).coerceIn(0, 3),
        annoyanceCount = root.optInt("annoyanceCount", 0).coerceAtLeast(0),
        pendingRefusedJobId = refusedJobId,
        pendingRefusalNoteBn = refusedNote,
        totalEarned = root.optInt("totalEarned", 0).coerceAtLeast(0),
        totalSpent = root.optInt("totalSpent", 0).coerceAtLeast(0),
        mealsEatenCount = root.optInt("mealsEatenCount", 0).coerceAtLeast(0),
        lastMealTimeMs = root.optLong("lastMealTimeMs", System.currentTimeMillis() - 7_200_000L),
        lastMealNameBn = root.optString("lastMealNameBn", "দুধ চা আর বিস্কুট"),
        lastAutoSimMs = root.optLong("lastAutoSimMs", System.currentTimeMillis()),
        equippedShirtId = root.optString("equippedShirtId", "shirt_white").ifBlank { "shirt_white" },
        equippedPantId = root.optString("equippedPantId", "pant_grey").ifBlank { "pant_grey" },
        equippedAccessoryId = accRaw,
        ownedItemIds = owned,
        goal = goal,
        friendUpdates = friends.take(15),
        diaryEntries = diary.take(25),
        logs = logs.take(40),
      )
    }.getOrElse { VirtualLifeState() }
  }

  fun save(state: VirtualLifeState) {
    runCatching {
      val root = JSONObject().apply {
        put("walletTaka", state.walletTaka.coerceAtLeast(0))
        put("hunger", state.hunger.coerceIn(0, 100))
        put("health", state.health.coerceIn(0, 100))
        put("healthStatus", state.healthStatus.name)
        put("isSleeping", state.isSleeping)
        put("lampOn", state.lampOn)
        put("currentActivity", state.currentActivity.name)
        put("weather", state.weather.name)
        put("angerLevel", state.angerLevel.coerceIn(0, 3))
        put("annoyanceCount", state.annoyanceCount.coerceAtLeast(0))
        put("pendingRefusedJobId", state.pendingRefusedJobId ?: JSONObject.NULL)
        put("pendingRefusalNoteBn", state.pendingRefusalNoteBn ?: JSONObject.NULL)
        put("totalEarned", state.totalEarned.coerceAtLeast(0))
        put("totalSpent", state.totalSpent.coerceAtLeast(0))
        put("mealsEatenCount", state.mealsEatenCount.coerceAtLeast(0))
        put("lastMealTimeMs", state.lastMealTimeMs)
        put("lastMealNameBn", state.lastMealNameBn)
        put("lastAutoSimMs", state.lastAutoSimMs)
        put("equippedShirtId", state.equippedShirtId)
        put("equippedPantId", state.equippedPantId)
        put("equippedAccessoryId", state.equippedAccessoryId ?: JSONObject.NULL)
        put("ownedItemIds", JSONArray(state.ownedItemIds.toList()))
        put(
          "goal",
          JSONObject().apply {
            put("id", state.goal.id)
            put("titleBn", state.goal.titleBn)
            put("targetTaka", state.goal.targetTaka)
            put("savedTaka", state.goal.savedTaka)
            put("completed", state.goal.completed)
          },
        )
        put(
          "friendUpdates",
          JSONArray().apply {
            state.friendUpdates.take(15).forEach { f ->
              put(
                JSONObject().apply {
                  put("id", f.id)
                  put("friendNameBn", f.friendNameBn)
                  put("topicBn", f.topicBn)
                  put("messageBn", f.messageBn)
                  put("moodBn", f.moodBn)
                  put("timestampMs", f.timestampMs)
                }
              )
            }
          },
        )
        put(
          "diaryEntries",
          JSONArray().apply {
            state.diaryEntries.take(25).forEach { d ->
              put(
                JSONObject().apply {
                  put("id", d.id)
                  put("dateStr", d.dateStr)
                  put("textBn", d.textBn)
                  put("weatherLabelBn", d.weatherLabelBn)
                  put("doodleTag", d.doodleTag)
                  put("timestampMs", d.timestampMs)
                }
              )
            }
          },
        )
        put(
          "logs",
          JSONArray().apply {
            state.logs.take(40).forEach { entry ->
              put(
                JSONObject().apply {
                  put("id", entry.id)
                  put("textBn", entry.textBn)
                  put("timestampMs", entry.timestampMs)
                  put("amountDeltaTaka", entry.amountDeltaTaka)
                }
              )
            }
          },
        )
      }
      lifeFile.writeText(root.toString())
    }
  }
}
