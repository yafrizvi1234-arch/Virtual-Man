package com.example

import com.example.agent.VirtualLifeEngine
import com.example.data.DailyActivity
import com.example.data.FaceEmotion
import com.example.data.HealthStatus
import com.example.data.VirtualLifeCatalog
import com.example.data.VirtualLifeState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VirtualLifeEngineTest {

  @Test
  fun cannotSpendBelowZero() {
    val broke = VirtualLifeState(walletTaka = 20)
    val panjabi = VirtualLifeCatalog.findItem("shirt_teal_panjabi")!!
    val res = VirtualLifeEngine.buyAndUseItem(broke, panjabi)
    assertEquals(20, res.state.walletTaka)
    assertEquals("shirt_white", res.state.equippedShirtId)
    assertTrue(res.highlightBn.orEmpty().contains("কম পড়েছে"))
  }

  @Test
  fun workJobEarnsVirtualMoneyAndUpdatesLog() {
    val start = VirtualLifeState(walletTaka = 100)
    val job = VirtualLifeCatalog.jobs.first() // +120
    val res = VirtualLifeEngine.workJob(start, job)
    assertEquals(220, res.state.walletTaka)
    assertEquals(120, res.state.totalEarned)
    assertTrue(res.energyDelta < 0)
  }

  @Test
  fun buyingShirtAndPantEquipsThemAndTracksWallet() {
    val rich = VirtualLifeState(walletTaka = 800)
    val shirt = VirtualLifeCatalog.findItem("shirt_blue_check")!! // 260
    val pant = VirtualLifeCatalog.findItem("pant_formal_black")!! // 280
    val afterShirt = VirtualLifeEngine.buyAndUseItem(rich, shirt).state
    assertEquals(540, afterShirt.walletTaka)
    assertEquals("shirt_blue_check", afterShirt.equippedShirtId)
    assertTrue("shirt_blue_check" in afterShirt.ownedItemIds)

    val afterPant = VirtualLifeEngine.buyAndUseItem(afterShirt, pant).state
    assertEquals(260, afterPant.walletTaka)
    assertEquals("pant_formal_black", afterPant.equippedPantId)
    assertEquals(540, afterPant.totalSpent)
  }

  @Test
  fun refusesTaskWhilePlayingThenCompliesAngrilyAfterScold() {
    val playing = VirtualLifeState(
      walletTaka = 100,
      currentActivity = DailyActivity.PLAYING_CRICKET,
    )
    val job = VirtualLifeCatalog.jobs.first()

    // First attempt while playing -> stubborn refusal!
    val refused = VirtualLifeEngine.requestJob(playing, job)
    assertTrue(refused.wasRefused)
    assertEquals(job.id, refused.state.pendingRefusedJobId)
    assertEquals(100, refused.state.walletTaka)

    // After playful scold/bonk -> gets angry (clean Bengali, NO profanity) and reluctantly does the task!
    val complied = VirtualLifeEngine.scoldOrBonk(refused.state)
    assertEquals(FaceEmotion.ANGRY, complied.reactionEmotion)
    assertTrue(complied.state.angerLevel >= 1)
    assertNull(complied.state.pendingRefusedJobId)
    assertTrue(complied.state.walletTaka > 100)
    assertTrue(complied.highlightBn.orEmpty().contains("রেগে"))

    // Apologizing calms Virtual Man back down
    val calmed = VirtualLifeEngine.apologizeAndCalm(complied.state)
    assertEquals(0, calmed.state.angerLevel)
    assertEquals(FaceEmotion.HAPPY, calmed.reactionEmotion)
  }

  @Test
  fun roomItemMedicineAndSavingsGoalWork() {
    val state = VirtualLifeState(
      walletTaka = 600,
      health = 50,
      healthStatus = HealthStatus.COLD,
    )
    val guitar = VirtualLifeCatalog.findItem("room_guitar")!! // 480
    val withGuitar = VirtualLifeEngine.buyAndUseItem(state, guitar).state
    assertTrue("room_guitar" in withGuitar.ownedItemIds)
    assertEquals(120, withGuitar.walletTaka)

    val med = VirtualLifeCatalog.findItem("med_fever_pill")!! // 60
    val healed = VirtualLifeEngine.buyAndUseItem(withGuitar, med).state
    assertEquals(HealthStatus.HEALTHY, healed.healthStatus)
    assertTrue(healed.health > 50)

    val saved = VirtualLifeEngine.saveTowardsGoal(healed, 50).state
    assertTrue(saved.goal.savedTaka > state.goal.savedTaka)

    val friend = VirtualLifeEngine.triggerFriendChat(saved).state
    assertNotEquals(saved.friendUpdates.size, friend.friendUpdates.size)
  }

  @Test
  fun autonomousLifeWorksWhenLowOnCashAndEatsWhenHungry() {
    val now = 1_700_000_000_000L
    val hungryBroke = VirtualLifeState(
      walletTaka = 60,
      hunger = 30,
      isSleeping = false,
      lastMealTimeMs = now - (5L * 3_600_000L),
      lastAutoSimMs = now - (60L * 60_000L),
    )
    val res = VirtualLifeEngine.simulateAutonomousLife(hungryBroke, currentEnergy = 85, nowMs = now)
    assertTrue(res.state.totalEarned > 0)
    assertTrue(res.state.mealsEatenCount > 0)
    assertTrue(res.state.hunger > 30)
    assertTrue(res.state.walletTaka >= 0)
  }

  @Test
  fun liveTickMakesAutonomousDecisionsWithoutUserInput() {
    val start = VirtualLifeState(
      walletTaka = 80,
      hunger = 40,
      isSleeping = false,
    )
    // Noon timestamp so he stays awake and decides for himself
    val noonMs = 1_700_049_600_000L
    val res = VirtualLifeEngine.liveTick(start, currentEnergy = 85, nowMs = noonMs)
    assertTrue(res.highlightBn != null)
    assertTrue(res.state.walletTaka >= 0)
  }

  @Test
  fun pickBestModelSelectsCarbonThenNewestFlashChatModel() {
    val withCarbonJson = """
      {
        "models": [
          {"name": "models/gemini-3.8-flash", "supportedGenerationMethods": ["generateContent"]},
          {"name": "models/gemini-4-carbon-cyber-permissive", "supportedGenerationMethods": ["generateContent"]},
          {"name": "models/gemini-4-carbon", "supportedGenerationMethods": ["generateContent"]}
        ]
      }
    """.trimIndent()
    assertEquals("gemini-4-carbon", com.example.agent.GeminiModelResolver.pickBestModelFromListJson(withCarbonJson))

    val flashOnlyJson = """
      {
        "models": [
          {"name": "models/gemini-3.8-flash-tts", "supportedGenerationMethods": ["generateContent"]},
          {"name": "models/gemini-3.5-flash-lite", "supportedGenerationMethods": ["generateContent"]},
          {"name": "models/gemini-3.8-flash", "supportedGenerationMethods": ["generateContent"]}
        ]
      }
    """.trimIndent()
    assertEquals("gemini-3.8-flash", com.example.agent.GeminiModelResolver.pickBestModelFromListJson(flashOnlyJson))
  }

  @Test
  fun adaptPayloadForCarbonStripsTemperatureAndAddsThinkingConfig() {
    val raw = """{"contents":[],"generationConfig":{"temperature":0.88,"responseMimeType":"application/json","maxOutputTokens":420}}"""
    val adapted = com.example.agent.GeminiModelResolver.adaptPayloadForModel("gemini-4-carbon", raw)
    assertTrue(!adapted.contains("\"temperature\""))
    assertTrue(adapted.contains("\"thinkingLevel\":\"LOW\""))
    assertTrue(adapted.contains("\"maxOutputTokens\":8192"))

    val flashUntouched = com.example.agent.GeminiModelResolver.adaptPayloadForModel("gemini-3.8-flash", raw)
    assertEquals(raw, flashUntouched)
  }

  @Test
  fun extractFirstJsonObjectHandlesMarkdownAndBraces() {
    val messy = """
      ```json
      {"action": "tap", "comment_bn": "হয়েছে {ঠিক}"}
      ```
      extra trailing note {}
    """.trimIndent()
    assertEquals(
      """{"action": "tap", "comment_bn": "হয়েছে {ঠিক}"}""",
      com.example.agent.GeminiModelResolver.extractFirstJsonObject(messy),
    )
  }

  @Test
  fun postGenerateContentFallsBackFrom429CarbonToFlash() {
    com.example.agent.GeminiModelResolver.resetStateForTest()
    val calledModels = mutableListOf<String>()
    val client = okhttp3.OkHttpClient.Builder()
      .addInterceptor { chain ->
        val url = chain.request().url.toString()
        val model = url.substringAfter("/models/").substringBefore(":generateContent")
        calledModels.add(model)
        val (code, body) = if (model == "gemini-4-carbon") {
          429 to """{"error":{"code":429,"message":"Quota exceeded"}}"""
        } else {
          200 to """{"candidates":[{"content":{"parts":[{"text":"{}"}]}}]}"""
        }
        okhttp3.Response.Builder()
          .request(chain.request())
          .protocol(okhttp3.Protocol.HTTP_1_1)
          .code(code)
          .message(if (code == 200) "OK" else "Too Many Requests")
          .body(okhttp3.ResponseBody.create(null, body))
          .build()
      }
      .build()

    val first = com.example.agent.GeminiModelResolver.postGenerateContent(client, "test-key") { "{}" }
    assertEquals(200, first.code)
    assertEquals("gemini-3.8-flash", first.modelId)
    assertEquals(listOf("gemini-4-carbon", "gemini-3.8-flash"), calledModels)

    // Subsequent call during cooldown skips 429 Carbon and goes straight to gemini-3.8-flash
    calledModels.clear()
    val second = com.example.agent.GeminiModelResolver.postGenerateContent(client, "test-key") { "{}" }
    assertEquals(200, second.code)
    assertEquals(listOf("gemini-3.8-flash"), calledModels)
    com.example.agent.GeminiModelResolver.resetStateForTest()
  }
}
