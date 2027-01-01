package com.example.agent

import com.example.data.DailyActivity
import com.example.data.DiaryEntry
import com.example.data.FaceEmotion
import com.example.data.HealthStatus
import com.example.data.LifeLogEntry
import com.example.data.ShopCategory
import com.example.data.VirtualFriendUpdate
import com.example.data.VirtualGoal
import com.example.data.VirtualJob
import com.example.data.VirtualLifeCatalog
import com.example.data.VirtualLifeState
import com.example.data.VirtualShopItem
import com.example.data.WeatherType
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class LifeTickResult(
  val state: VirtualLifeState,
  val energyDelta: Int,
  val highlightBn: String? = null,
  val reactionEmotion: FaceEmotion? = null,
  val wasRefused: Boolean = false,
)

/**
 * Autonomous simulation engine for Virtual Man's 100% virtual human life:
 * - Sleep & daily routine (resists waking early, rests on rainy afternoons, plays hobbies).
 * - Own room furnishing & weather outside the window.
 * - Eats rice/meals on schedule, earns virtual Taka from jobs, shops clothes & room gear.
 * - Health & mild sickness recovery with rest/medicine.
 * - Savings goals, virtual friend circle, and daily doodle diary.
 * - Stubborn refusal when bothered while playing/sleeping; after a playful scold/bonk,
 *   shows clean anger (NO profanity or slurs ever!) and reluctantly does the task.
 */
object VirtualLifeEngine {

  private const val MAX_LOGS = 36
  private const val MAX_DIARY = 20

  private fun todayLabel(nowMs: Long): String =
    SimpleDateFormat("d MMM", Locale.getDefault()).format(Date(nowMs))

  fun simulateAutonomousLife(
    state: VirtualLifeState,
    currentEnergy: Int,
    nowMs: Long = System.currentTimeMillis(),
    forceStep: Boolean = false,
  ): LifeTickResult {
    var cur = state
    var energy = currentEnergy.coerceIn(0, 100)
    val startEnergy = energy
    var highlight: String? = null

    val elapsedMinutes = ((nowMs - cur.lastAutoSimMs).coerceAtLeast(0L) / 60_000L).toInt()
    val hasUrgentNeed = cur.hunger <= 56 || cur.walletTaka < 180 || cur.healthStatus != HealthStatus.HEALTHY
    if (!forceStep && !hasUrgentNeed && elapsedMinutes < 1) {
      return LifeTickResult(state = cur, energyDelta = 0, highlightBn = null)
    }

    val hour = Calendar.getInstance().apply { timeInMillis = nowMs }.get(Calendar.HOUR_OF_DAY)
    val nextWeather = pickWeatherForHour(hour, cur.weather, forceStep)
    val isNight = hour >= 23 || hour < 6
    val hungerDecay = when {
      forceStep -> 6
      elapsedMinutes <= 0 -> 0
      else -> (elapsedMinutes / 18).coerceIn(1, 38)
    }

    cur = cur.copy(
      weather = nextWeather,
      hunger = (cur.hunger - hungerDecay).coerceIn(10, 100),
      lastAutoSimMs = nowMs,
    )

    // Sleep routine at night
    if (isNight && !cur.isSleeping && forceStep) {
      cur = cur.copy(
        isSleeping = true,
        lampOn = false,
        currentActivity = DailyActivity.SLEEPING,
        diaryEntries = prependDiary(
          cur.diaryEntries,
          "রাত হয়ে গেছে! লাইট নিভিয়ে বিছানায় যাচ্ছি… সকালের আগে ডেকো না যেন!",
          cur.weather.labelBn,
          "sleep",
          nowMs,
        ),
      )
      energy = (energy + 18).coerceIn(15, 100)
      highlight = "রাত হয়ে গেছে, লাইট নিভিয়ে ঘুমাতে যাচ্ছি!"
    }

    // Mild sickness if hunger or energy stays very low
    if ((cur.hunger <= 24 || energy <= 20) && cur.healthStatus == HealthStatus.HEALTHY) {
      val status = if (cur.weather == WeatherType.RAINY) HealthStatus.COLD else HealthStatus.HEADACHE
      cur = cur.copy(
        health = (cur.health - 18).coerceIn(30, 100),
        healthStatus = status,
      )
      highlight = "উফ! ঠিকমতো না খাওয়া বা ক্লান্তির জন্য একটু ${status.labelBn} লাগছে…"
    }

    // 1) If wallet is getting low and not sick/sleeping, autonomously work a virtual job
    if (cur.walletTaka < 150 && energy >= 26 && !cur.isSleeping) {
      val job = VirtualLifeCatalog.jobs.shuffled().firstOrNull { energy >= it.energyCost }
        ?: VirtualLifeCatalog.jobs.first()
      val res = workJob(cur, job, nowMs = nowMs, autonomous = true)
      cur = res.state
      energy = (energy + res.energyDelta).coerceIn(15, 100)
      highlight = res.highlightBn
    }

    // 2) Eat rice/breakfast/tea on time when hungry or during a meal window
    val isMealWindow = hour in 7..9 || hour in 12..15 || hour in 19..22
    val hoursSinceMeal = ((nowMs - cur.lastMealTimeMs).coerceAtLeast(0L) / 3_600_000L)
    val wantsMeal = cur.hunger <= 56 || (isMealWindow && hoursSinceMeal >= 3 && cur.hunger <= 74)
    if (wantsMeal) {
      val meal = pickMealForHour(hour, cur.walletTaka)
      if (meal != null && cur.walletTaka >= meal.priceTaka) {
        val res = buyAndUseItem(cur, meal, nowMs = nowMs, autonomous = true)
        cur = res.state
        energy = (energy + res.energyDelta).coerceIn(15, 100)
        highlight = res.highlightBn
      }
    }

    // 3) Auto-buy a needed shirt, pant, accessory, or room item if wallet is healthy
    val canShopNow = (cur.walletTaka >= 360) || (forceStep && cur.walletTaka >= 200)
    if (canShopNow && (forceStep || elapsedMinutes >= 60)) {
      val candidate = VirtualLifeCatalog.allItems
        .filter { it.category != ShopCategory.FOOD && it.category != ShopCategory.MEDICINE }
        .filter { it.id !in cur.ownedItemIds && it.priceTaka in 1..cur.walletTaka }
        .sortedBy { it.priceTaka }
        .firstOrNull()
      if (candidate != null) {
        val res = buyAndUseItem(cur, candidate, nowMs = nowMs, autonomous = true)
        cur = res.state
        highlight = res.highlightBn
      }
    }

    // 4) If forceStep was tapped and nothing major triggered, switch activity or earn money
    if (forceStep && highlight == null) {
      if (cur.walletTaka < 400) {
        val job = VirtualLifeCatalog.jobs.shuffled().first()
        val res = workJob(cur, job, nowMs = nowMs, autonomous = true)
        cur = res.state
        energy = (energy + res.energyDelta).coerceIn(15, 100)
        highlight = res.highlightBn
      } else {
        val hobbies = listOf(
          DailyActivity.PLAYING_CRICKET,
          DailyActivity.PLAYING_GUITAR,
          DailyActivity.READING,
          DailyActivity.RESTING,
        )
        val picked = hobbies.filter { it != cur.currentActivity }.random()
        cur = cur.copy(currentActivity = picked, isSleeping = false, lampOn = !isNight)
        highlight = "এখন নিজের মনে ${picked.labelBn}!"
      }
    }

    return LifeTickResult(
      state = cur,
      energyDelta = energy - startEnergy,
      highlightBn = highlight,
    )
  }

  /**
   * Real-time autonomous heartbeat called periodically while the app is open.
   * Virtual Man makes his OWN decisions (no button-puppeting by the user):
   * eats on time, works when low on cash, buys his own clothes & room items,
   * takes medicine if sick, sleeps at night, saves for his dream, chats with
   * virtual friends, plays hobbies, and writes his own diary.
   */
  fun liveTick(
    state: VirtualLifeState,
    currentEnergy: Int,
    nowMs: Long = System.currentTimeMillis(),
  ): LifeTickResult {
    var cur = state
    var energy = currentEnergy.coerceIn(0, 100)
    val startEnergy = energy
    val hour = Calendar.getInstance().apply { timeInMillis = nowMs }.get(Calendar.HOUR_OF_DAY)
    val isNight = hour >= 23 || hour < 6

    // Slowly drift hunger down and cool off mild anger over time naturally
    val nextHunger = (cur.hunger - if (cur.isSleeping) 1 else 3).coerceIn(12, 100)
    val nextAnger = if (cur.angerLevel > 0 && (0..3).random() == 0) cur.angerLevel - 1 else cur.angerLevel
    val nextWeather = if ((0..7).random() == 0) pickWeatherForHour(hour, cur.weather, true) else cur.weather

    cur = cur.copy(
      hunger = nextHunger,
      angerLevel = nextAnger,
      weather = nextWeather,
      lastAutoSimMs = nowMs,
    )

    // 1) Nighttime sleep routine (autonomous)
    if (isNight && !cur.isSleeping) {
      val msg = "অনেক রাত হয়েছে… আমি নিজেই লাইট নিভিয়ে ঘুমাতে গেলাম।"
      return LifeTickResult(
        state = cur.copy(
          isSleeping = true,
          lampOn = false,
          currentActivity = DailyActivity.SLEEPING,
          diaryEntries = prependDiary(cur.diaryEntries, msg, cur.weather.labelBn, "sleep", nowMs),
          logs = (listOf(LifeLogEntry("auto_sleep_$nowMs", msg, nowMs)) + cur.logs).take(MAX_LOGS),
        ),
        energyDelta = 15,
        highlightBn = msg,
        reactionEmotion = FaceEmotion.NEUTRAL,
      )
    }

    // Morning wake up autonomously
    if (!isNight && cur.isSleeping && hour >= 8) {
      val msg = "উফ… ঘুম ভেঙে গেল! একটু আলসেমি লাগছে, চা খাব এখন।"
      return LifeTickResult(
        state = cur.copy(
          isSleeping = false,
          lampOn = true,
          currentActivity = DailyActivity.CHILLING,
          logs = (listOf(LifeLogEntry("auto_wake_$nowMs", msg, nowMs)) + cur.logs).take(MAX_LOGS),
        ),
        energyDelta = 10,
        highlightBn = msg,
        reactionEmotion = FaceEmotion.NEUTRAL,
      )
    }

    if (cur.isSleeping) {
      return LifeTickResult(
        state = cur.copy(health = (cur.health + 2).coerceIn(0, 100)),
        energyDelta = 4,
        highlightBn = "ঘুমাচ্ছি… সকাল হলে নিজেই উঠব।",
      )
    }

    // 2) Self-care if sick (buys own ginger tea / medicine if affordable, else rests)
    if (cur.healthStatus != HealthStatus.HEALTHY || cur.health < 55) {
      val med = VirtualLifeCatalog.medicineItems.firstOrNull { cur.walletTaka >= it.priceTaka }
      if (med != null) {
        val res = buyAndUseItem(cur, med, nowMs = nowMs, autonomous = true)
        return res.copy(highlightBn = "শরীরটা খারাপ লাগছিল, তাই নিজেই '${med.nameBn}' নিয়ে নিলাম।")
      }
      val restMsg = "শরীরটা একটু ক্লান্ত, নিজেই শুয়ে বিশ্রাম নিচ্ছি…"
      return LifeTickResult(
        state = cur.copy(
          currentActivity = DailyActivity.RESTING,
          health = (cur.health + 6).coerceIn(0, 100),
          logs = (listOf(LifeLogEntry("auto_rest_$nowMs", restMsg, nowMs)) + cur.logs).take(MAX_LOGS),
        ),
        energyDelta = 10,
        highlightBn = restMsg,
      )
    }

    // 3) Eat rice/breakfast/tea on his own when hungry
    if (cur.hunger <= 55) {
      val meal = pickMealForHour(hour, cur.walletTaka)
      if (meal != null) {
        return buyAndUseItem(cur, meal, nowMs = nowMs, autonomous = true)
      }
    }

    // 4) Work on his own when wallet is low (< 220) or energy is high
    if (cur.walletTaka < 220 && energy >= 26) {
      val job = VirtualLifeCatalog.jobs.shuffled().firstOrNull { energy >= it.energyCost }
        ?: VirtualLifeCatalog.jobs.first()
      return workJob(cur, job, nowMs = nowMs, autonomous = true)
    }

    // 5) Autonomous weighted human decision: shop, dress up, save, friend chat, play hobby, or work!
    val roll = (1..100).random()
    return when {
      roll <= 26 -> {
        val unowned = VirtualLifeCatalog.allItems
          .filter { it.category != ShopCategory.FOOD && it.category != ShopCategory.MEDICINE }
          .filter { it.id !in cur.ownedItemIds && it.priceTaka in 1..cur.walletTaka }
        val pick = unowned.shuffled().firstOrNull()
        if (pick != null) {
          buyAndUseItem(cur, pick, nowMs = nowMs, autonomous = true)
        } else {
          val job = VirtualLifeCatalog.jobs.random()
          workJob(cur, job, nowMs = nowMs, autonomous = true)
        }
      }
      roll <= 42 && cur.walletTaka >= 160 && !cur.goal.completed -> {
        saveTowardsGoal(cur, amountTaka = 40, nowMs = nowMs)
      }
      roll <= 60 -> {
        triggerFriendChat(cur, nowMs = nowMs)
      }
      roll <= 82 -> {
        val hobbies = listOf(
          DailyActivity.PLAYING_CRICKET,
          DailyActivity.PLAYING_GUITAR,
          DailyActivity.READING,
          DailyActivity.RESTING,
          DailyActivity.CHILLING,
        ).filter { it != cur.currentActivity }
        val nextAct = hobbies.random()
        val msg = "নিজের মনে এখন ${nextAct.labelBn}!"
        LifeTickResult(
          state = cur.copy(
            currentActivity = nextAct,
            logs = (listOf(LifeLogEntry("auto_act_$nowMs", msg, nowMs)) + cur.logs).take(MAX_LOGS),
          ),
          energyDelta = if (nextAct == DailyActivity.RESTING) 8 else 2,
          highlightBn = msg,
          reactionEmotion = FaceEmotion.HAPPY,
        )
      }
      else -> {
        val ownedWearables = VirtualLifeCatalog.allItems
          .filter { (it.category == ShopCategory.SHIRT || it.category == ShopCategory.PANT || it.category == ShopCategory.ACCESSORY) && it.id in cur.ownedItemIds }
        val swap = ownedWearables.randomOrNull()
        if (swap != null && swap.id != cur.equippedShirtId && swap.id != cur.equippedPantId) {
          equipItem(cur, swap, nowMs = nowMs)
        } else {
          val job = VirtualLifeCatalog.jobs.random()
          workJob(cur, job, nowMs = nowMs, autonomous = true)
        }
      }
    }
  }

  /**
   * Variable human-like impulse timing: acts near-instantly (0.7-1.6s) when hungry, low on
   * virtual cash, sick, or sleepy; otherwise acts spontaneously at unpredictable human moments.
   */
  fun nextImpulseDelayMs(state: VirtualLifeState, energy: Int): Long {
    val urgent = state.hunger <= 56 ||
      (state.walletTaka < 220 && energy >= 26) ||
      state.healthStatus != HealthStatus.HEALTHY ||
      state.health < 55
    return if (urgent) {
      (700L..1600L).random()
    } else {
      (2800L..6800L).random()
    }
  }

  /**
   * User asks Virtual Man to do a job.
   * If Virtual Man is currently busy playing/sleeping/resting/reading, it refuses stubbornly first!
   * Only after a playful scold/bonk does it reluctantly obey while showing clean anger.
   */
  fun requestJob(
    state: VirtualLifeState,
    job: VirtualJob,
    nowMs: Long = System.currentTimeMillis(),
  ): LifeTickResult {
    if (state.currentActivity.isInterruptibleBusy && state.pendingRefusedJobId != job.id) {
      val line = when (state.currentActivity) {
        DailyActivity.PLAYING_CRICKET ->
          "আরে ধুর! আমি এখন ক্রিকেট খেলছি, বিরক্ত কোরো না! '${job.titleBn}' পরে করব!"
        DailyActivity.SLEEPING ->
          "উঁহু… ঘুম আসছে, এখন '${job.titleBn}' পারব না! আরেকটু ঘুমাই…"
        DailyActivity.PLAYING_GUITAR ->
          "একটু থামো তো! গিটারে সুর উঠেছে এখন, কাজ করতে বলো না!"
        DailyActivity.READING ->
          "বইটার সেরা জায়গায় আছি! এখন বিরক্ত কোরো না, পরে করব!"
        else ->
          "এখন একটু বিশ্রাম নিচ্ছি, বারবার তাড়া দিও না তো!"
      }
      val log = LifeLogEntry(
        id = "refuse_${nowMs}",
        textBn = "কাজ প্রত্যাখ্যান: ${state.currentActivity.labelBn} বলে '${job.titleBn}' করিনি!",
        timestampMs = nowMs,
      )
      return LifeTickResult(
        state = state.copy(
          annoyanceCount = state.annoyanceCount + 1,
          pendingRefusedJobId = job.id,
          pendingRefusalNoteBn = line,
          logs = (listOf(log) + state.logs).take(MAX_LOGS),
        ),
        energyDelta = 0,
        highlightBn = line,
        reactionEmotion = if (state.isSleeping) FaceEmotion.SAD else FaceEmotion.ANGRY,
        wasRefused = true,
      )
    }

    return workJob(state, job, nowMs = nowMs, autonomous = false)
  }

  /**
   * Playful cartoon scold/bonk ("মৃদু ধমক / থাপ্পড়"):
   * Makes Virtual Man visibly angry (NO profanity/gali ever!) and reluctantly comply
   * with any pending refused task or wake up from sleep.
   */
  fun scoldOrBonk(
    state: VirtualLifeState,
    nowMs: Long = System.currentTimeMillis(),
  ): LifeTickResult {
    val nextAnger = (state.angerLevel + 1).coerceIn(1, 3)
    val refusedJob = VirtualLifeCatalog.findJob(state.pendingRefusedJobId)

    if (refusedJob != null) {
      val worked = workJob(
        state = state.copy(
          isSleeping = false,
          lampOn = true,
          currentActivity = DailyActivity.WORKING,
          angerLevel = nextAnger,
          pendingRefusedJobId = null,
          pendingRefusalNoteBn = null,
        ),
        job = refusedJob,
        nowMs = nowMs,
        autonomous = false,
      )
      val angryLine = "উফ! মারলে কেন?! যাও, '${refusedJob.titleBn}' করে দিলাম (+৳ ${refusedJob.payTaka})… কিন্তু আমি খুব রেগে আছি!"
      val diary = prependDiary(
        worked.state.diaryEntries,
        "খেলার সময় ধমক খেয়ে মনটা খারাপ হয়ে গেল, তবুও রাগ চেপে '${refusedJob.titleBn}' শেষ করলাম।",
        state.weather.labelBn,
        "angry",
        nowMs,
      )
      val angerLog = LifeLogEntry(
        id = "bonk_${nowMs}",
        textBn = angryLine,
        timestampMs = nowMs,
        amountDeltaTaka = refusedJob.payTaka,
      )
      return LifeTickResult(
        state = worked.state.copy(
          diaryEntries = diary,
          logs = (listOf(angerLog) + worked.state.logs.drop(1)).take(MAX_LOGS),
        ),
        energyDelta = worked.energyDelta,
        highlightBn = angryLine,
        reactionEmotion = FaceEmotion.ANGRY,
      )
    }

    val cleanPouts = listOf(
      "এই! বিনা কারণে মারলে কেন? আমি একদম রেগে গেছি, কথা বলব না এখন!",
      "উফ, লাগে তো! যাও, রাগ করেছি… কিন্তু গালি দেব না, শুধু মুখ গোমড়া রাখব!",
      "ধুত্তোরি! আমি নিজের মনে ছিলাম, বিরক্ত করলে আমারও তো মেজাজ খারাপ হয়!",
    )
    val msg = if (state.isSleeping) {
      "আরেহ! ঘুমের মধ্যে মারলে কেন?! উঠে পড়লাম… কিন্তু খুব মেজাজ খারাপ হলো!"
    } else {
      cleanPouts.random()
    }
    val log = LifeLogEntry(id = "pout_${nowMs}", textBn = msg, timestampMs = nowMs)
    return LifeTickResult(
      state = state.copy(
        isSleeping = false,
        lampOn = true,
        currentActivity = DailyActivity.CHILLING,
        angerLevel = nextAnger,
        annoyanceCount = state.annoyanceCount + 1,
        pendingRefusalNoteBn = null,
        logs = (listOf(log) + state.logs).take(MAX_LOGS),
      ),
      energyDelta = -4,
      highlightBn = msg,
      reactionEmotion = FaceEmotion.ANGRY,
    )
  }

  fun apologizeAndCalm(
    state: VirtualLifeState,
    nowMs: Long = System.currentTimeMillis(),
  ): LifeTickResult {
    val msg = "আচ্ছা যাও, মাফ করে দিলাম! আর খেলতে গেলে বিরক্ত কোরো না যেন, ঠিক আছে?"
    val log = LifeLogEntry(id = "calm_${nowMs}", textBn = msg, timestampMs = nowMs)
    return LifeTickResult(
      state = state.copy(
        angerLevel = 0,
        annoyanceCount = 0,
        pendingRefusalNoteBn = null,
        logs = (listOf(log) + state.logs).take(MAX_LOGS),
      ),
      energyDelta = 6,
      highlightBn = msg,
      reactionEmotion = FaceEmotion.HAPPY,
    )
  }

  fun workJob(
    state: VirtualLifeState,
    job: VirtualJob,
    nowMs: Long = System.currentTimeMillis(),
    autonomous: Boolean = false,
  ): LifeTickResult {
    // Automatically tuck 15% of big virtual earnings into savings goal!
    val autoSave = if (!state.goal.completed && job.payTaka >= 140) 20 else 0
    val netWalletAdd = (job.payTaka - autoSave).coerceAtLeast(0)
    val nextSaved = state.goal.savedTaka + autoSave
    val goalReached = !state.goal.completed && nextSaved >= state.goal.targetTaka
    val updatedGoal = if (goalReached) {
      val nextTarget = VirtualLifeCatalog.upcomingGoals
        .firstOrNull { it.first != state.goal.titleBn }
        ?: ("নতুন স্বপ্ন" to 1000)
      VirtualGoal(
        id = "goal_${nowMs}",
        titleBn = nextTarget.first,
        targetTaka = nextTarget.second,
        savedTaka = 0,
        completed = false,
      )
    } else {
      state.goal.copy(savedTaka = nextSaved)
    }

    val prefix = if (autonomous) "নিজে কাজ করে" else "কাজ শেষ:"
    val goalNote = if (autoSave > 0) " (সঞ্চয়ে +৳ $autoSave)" else ""
    val log = LifeLogEntry(
      id = "job_${nowMs}_${job.id}",
      textBn = "$prefix '${job.titleBn}' থেকে +৳ ${job.payTaka} আয়!$goalNote",
      timestampMs = nowMs,
      amountDeltaTaka = job.payTaka,
    )

    val diaryList = if (goalReached) {
      prependDiary(
        state.diaryEntries,
        "ইয়ে! আমার '${state.goal.titleBn}' লক্ষ্য পূরণ হয়ে গেছে! খুব খুশি লাগছে!",
        state.weather.labelBn,
        "goal",
        nowMs,
      )
    } else {
      state.diaryEntries
    }

    val nextHealth = if (job.energyCost >= 18) (state.health - 4).coerceIn(25, 100) else state.health
    val updated = state.copy(
      walletTaka = (state.walletTaka + netWalletAdd).coerceAtLeast(0),
      totalEarned = state.totalEarned + job.payTaka,
      hunger = (state.hunger - 6).coerceIn(5, 100),
      health = nextHealth,
      isSleeping = false,
      lampOn = true,
      currentActivity = DailyActivity.WORKING,
      pendingRefusedJobId = null,
      pendingRefusalNoteBn = null,
      goal = updatedGoal,
      diaryEntries = diaryList,
      lastAutoSimMs = nowMs,
      logs = (listOf(log) + state.logs).take(MAX_LOGS),
    )
    return LifeTickResult(
      state = updated,
      energyDelta = -job.energyCost,
      highlightBn = if (goalReached) "ইয়ে! '${state.goal.titleBn}' জমানোর লক্ষ্য পূরণ!" else log.textBn,
      reactionEmotion = FaceEmotion.HAPPY,
    )
  }

  fun buyAndUseItem(
    state: VirtualLifeState,
    item: VirtualShopItem,
    nowMs: Long = System.currentTimeMillis(),
    autonomous: Boolean = false,
  ): LifeTickResult {
    val alreadyOwned = item.category != ShopCategory.FOOD &&
      item.category != ShopCategory.MEDICINE &&
      item.id in state.ownedItemIds
    if (alreadyOwned) {
      return equipItem(state, item, nowMs)
    }

    if (state.walletTaka < item.priceTaka) {
      val shortBy = item.priceTaka - state.walletTaka
      return LifeTickResult(
        state = state,
        energyDelta = 0,
        highlightBn = "টাকা কম পড়েছে ভাই! '${item.nameBn}' কিনতে আরও ৳ $shortBy লাগবে। আগে কাজ করে আয় করি!",
      )
    }

    val newWallet = (state.walletTaka - item.priceTaka).coerceAtLeast(0)
    val msg: String
    val energyDelta: Int
    val updatedState: VirtualLifeState

    when (item.category) {
      ShopCategory.FOOD -> {
        val verb = if (autonomous) "সময়মতো নিজেই" else "মজা করে"
        msg = "$verb '${item.nameBn}' খেলাম (-৳ ${item.priceTaka})।"
        val log = LifeLogEntry("eat_${nowMs}_${item.id}", msg, nowMs, -item.priceTaka)
        val diary = prependDiary(
          state.diaryEntries,
          "আজ '${item.nameBn}' খেলাম! পেট ভরে গেলে মনটাও ভালো হয়ে যায়।",
          state.weather.labelBn,
          if (item.id == "food_milk_tea") "tea" else "shop",
          nowMs,
        )
        energyDelta = item.energyRestore
        updatedState = state.copy(
          walletTaka = newWallet,
          totalSpent = state.totalSpent + item.priceTaka,
          hunger = (state.hunger + item.hungerRestore).coerceIn(0, 100),
          health = (state.health + 8).coerceIn(0, 100),
          mealsEatenCount = state.mealsEatenCount + 1,
          lastMealTimeMs = nowMs,
          lastMealNameBn = item.nameBn,
          lastAutoSimMs = nowMs,
          diaryEntries = diary,
          logs = (listOf(log) + state.logs).take(MAX_LOGS),
        )
      }
      ShopCategory.MEDICINE -> {
        msg = "'${item.nameBn}' খেলাম (-৳ ${item.priceTaka}) — একটু বিশ্রাম নিলেই একদম সুস্থ!"
        val log = LifeLogEntry("med_${nowMs}_${item.id}", msg, nowMs, -item.priceTaka)
        energyDelta = item.energyRestore
        updatedState = state.copy(
          walletTaka = newWallet,
          totalSpent = state.totalSpent + item.priceTaka,
          health = (state.health + 38).coerceIn(0, 100),
          healthStatus = HealthStatus.HEALTHY,
          currentActivity = DailyActivity.RESTING,
          lastAutoSimMs = nowMs,
          logs = (listOf(log) + state.logs).take(MAX_LOGS),
        )
      }
      ShopCategory.ROOM -> {
        msg = "রুমের জন্য '${item.nameBn}' কিনে সাজালাম (-৳ ${item.priceTaka})! কেমন লাগছে?"
        val log = LifeLogEntry("room_${nowMs}_${item.id}", msg, nowMs, -item.priceTaka)
        val diary = prependDiary(
          state.diaryEntries,
          "নিজের আয়ে রুমের জন্য '${item.nameBn}' কিনলাম! রুমটা এখন আরও আপন লাগছে।",
          state.weather.labelBn,
          "shop",
          nowMs,
        )
        energyDelta = 8
        updatedState = state.copy(
          walletTaka = newWallet,
          totalSpent = state.totalSpent + item.priceTaka,
          ownedItemIds = state.ownedItemIds + item.id,
          diaryEntries = diary,
          lastAutoSimMs = nowMs,
          logs = (listOf(log) + state.logs).take(MAX_LOGS),
        )
      }
      else -> {
        val verb = if (autonomous) "নিজের আয় দিয়ে" else "নতুন কিনে পরলাম:"
        msg = "$verb '${item.nameBn}' কিনে পরে নিলাম (-৳ ${item.priceTaka})!"
        val log = LifeLogEntry("buy_${nowMs}_${item.id}", msg, nowMs, -item.priceTaka)
        energyDelta = 6
        updatedState = state.copy(
          walletTaka = newWallet,
          totalSpent = state.totalSpent + item.priceTaka,
          ownedItemIds = state.ownedItemIds + item.id,
          equippedShirtId = if (item.category == ShopCategory.SHIRT) item.id else state.equippedShirtId,
          equippedPantId = if (item.category == ShopCategory.PANT) item.id else state.equippedPantId,
          equippedAccessoryId = if (item.category == ShopCategory.ACCESSORY) item.id else state.equippedAccessoryId,
          lastAutoSimMs = nowMs,
          logs = (listOf(log) + state.logs).take(MAX_LOGS),
        )
      }
    }

    return LifeTickResult(
      state = updatedState,
      energyDelta = energyDelta,
      highlightBn = msg,
      reactionEmotion = FaceEmotion.HAPPY,
    )
  }

  fun equipItem(
    state: VirtualLifeState,
    item: VirtualShopItem,
    nowMs: Long = System.currentTimeMillis(),
  ): LifeTickResult {
    if (item.category == ShopCategory.FOOD || item.category == ShopCategory.MEDICINE || item.category == ShopCategory.ROOM || item.id !in state.ownedItemIds) {
      return LifeTickResult(state = state, energyDelta = 0)
    }
    val nextAcc = if (item.category == ShopCategory.ACCESSORY) {
      if (state.equippedAccessoryId == item.id) null else item.id
    } else state.equippedAccessoryId

    val msg = if (item.category == ShopCategory.ACCESSORY && nextAcc == null) {
      "'${item.nameBn}' খুলে রাখলাম।"
    } else {
      "'${item.nameBn}' পরে নিলাম — কেমন লাগছে বলো তো!"
    }
    val log = LifeLogEntry("equip_${nowMs}_${item.id}", msg, nowMs, 0)
    return LifeTickResult(
      state = state.copy(
        equippedShirtId = if (item.category == ShopCategory.SHIRT) item.id else state.equippedShirtId,
        equippedPantId = if (item.category == ShopCategory.PANT) item.id else state.equippedPantId,
        equippedAccessoryId = nextAcc,
        logs = (listOf(log) + state.logs).take(MAX_LOGS),
      ),
      energyDelta = 0,
      highlightBn = msg,
    )
  }

  fun toggleSleepAndLamp(
    state: VirtualLifeState,
    nowMs: Long = System.currentTimeMillis(),
  ): LifeTickResult {
    return if (state.isSleeping) {
      val msg = "আহ… আর একটু ঘুমাতে দিলে ভালো হতো! আচ্ছা উঠলাম।"
      val log = LifeLogEntry("wake_${nowMs}", msg, nowMs)
      LifeTickResult(
        state = state.copy(
          isSleeping = false,
          lampOn = true,
          currentActivity = DailyActivity.CHILLING,
          logs = (listOf(log) + state.logs).take(MAX_LOGS),
        ),
        energyDelta = 12,
        highlightBn = msg,
        reactionEmotion = FaceEmotion.NEUTRAL,
      )
    } else {
      val msg = "লাইট নিভিয়ে ঘুমাতে যাচ্ছি… শুভরাত্রি বা একটু ন্যাপ!"
      val log = LifeLogEntry("sleep_${nowMs}", msg, nowMs)
      LifeTickResult(
        state = state.copy(
          isSleeping = true,
          lampOn = false,
          currentActivity = DailyActivity.SLEEPING,
          health = (state.health + 12).coerceIn(0, 100),
          healthStatus = if (state.healthStatus == HealthStatus.TIRED) HealthStatus.HEALTHY else state.healthStatus,
          logs = (listOf(log) + state.logs).take(MAX_LOGS),
        ),
        energyDelta = 26,
        highlightBn = msg,
        reactionEmotion = FaceEmotion.NEUTRAL,
      )
    }
  }

  fun switchActivity(state: VirtualLifeState, activity: DailyActivity): LifeTickResult {
    val sleeping = activity == DailyActivity.SLEEPING
    val msg = "এখন ${activity.labelBn}!"
    return LifeTickResult(
      state = state.copy(
        currentActivity = activity,
        isSleeping = sleeping,
        lampOn = !sleeping,
        pendingRefusedJobId = null,
        pendingRefusalNoteBn = null,
      ),
      energyDelta = if (sleeping || activity == DailyActivity.RESTING) 10 else 0,
      highlightBn = msg,
    )
  }

  fun cycleWeather(state: VirtualLifeState): LifeTickResult {
    val list = WeatherType.entries
    val next = list[(list.indexOf(state.weather) + 1) % list.size]
    return LifeTickResult(
      state = state.copy(weather = next),
      energyDelta = 0,
      highlightBn = "জানালার বাইরে এখন: ${next.labelBn}!",
    )
  }

  fun saveTowardsGoal(
    state: VirtualLifeState,
    amountTaka: Int = 50,
    nowMs: Long = System.currentTimeMillis(),
  ): LifeTickResult {
    val chunk = amountTaka.coerceAtLeast(10)
    if (state.walletTaka < chunk) {
      return LifeTickResult(
        state = state,
        energyDelta = 0,
        highlightBn = "সঞ্চয়ের জন্য পকেটে ৳ $chunk নেই! আগে একটু কাজ করে আয় করি।",
      )
    }
    val nextSaved = state.goal.savedTaka + chunk
    val reached = nextSaved >= state.goal.targetTaka
    val log = LifeLogEntry("save_${nowMs}", "'${state.goal.titleBn}'-এর জন্য ৳ $chunk জমালাম!", nowMs, -chunk)
    return if (reached) {
      val nextTarget = VirtualLifeCatalog.upcomingGoals
        .firstOrNull { it.first != state.goal.titleBn }
        ?: ("নতুন স্বপ্ন" to 1000)
      val doneMsg = "ইয়ে! '${state.goal.titleBn}' লক্ষ্য পূরণ! পরের স্বপ্ন: '${nextTarget.first}'!"
      LifeTickResult(
        state = state.copy(
          walletTaka = state.walletTaka - chunk,
          goal = VirtualGoal("goal_${nowMs}", nextTarget.first, nextTarget.second, savedTaka = 0),
          diaryEntries = prependDiary(state.diaryEntries, doneMsg, state.weather.labelBn, "goal", nowMs),
          logs = (listOf(LifeLogEntry("goal_done_${nowMs}", doneMsg, nowMs, -chunk)) + state.logs).take(MAX_LOGS),
        ),
        energyDelta = 10,
        highlightBn = doneMsg,
        reactionEmotion = FaceEmotion.HAPPY,
      )
    } else {
      LifeTickResult(
        state = state.copy(
          walletTaka = state.walletTaka - chunk,
          goal = state.goal.copy(savedTaka = nextSaved),
          logs = (listOf(log) + state.logs).take(MAX_LOGS),
        ),
        energyDelta = 4,
        highlightBn = log.textBn,
        reactionEmotion = FaceEmotion.HAPPY,
      )
    }
  }

  fun triggerFriendChat(
    state: VirtualLifeState,
    nowMs: Long = System.currentTimeMillis(),
  ): LifeTickResult {
    val pool = listOf(
      Triple("রাফি", "ক্রিকেট আড্ডা", "রাফি বলল আজ বিকেলে ভার্চুয়াল ক্রিকেট খেলবে — আমি তো ব্যাটিং না পেলে খেলবই না!"),
      Triple("তানিয়া", "বৃষ্টি ও চা", "তানিয়া জানতে চাইল আমার রুম থেকে বৃষ্টি দেখা যায় কি না; আমি বললাম হ্যাঁ, চায়ের কাপ হাতে!"),
      Triple("সাকিব", "কোডিং জোক", "সাকিব একটা বাগ ঠিক করতে গিয়ে তিনটা নতুন বাগ বানিয়েছে, শুনে হেসেই অস্থির!"),
      Triple("রাফি", "পুরোনো গান", "রাফি আর আমি মান্না দে নাকি হেমন্ত মুখোপাধ্যায় সেরা — এটা নিয়ে আধা ঘণ্টা তর্ক করলাম!"),
    )
    val pick = pool.random()
    val entry = VirtualFriendUpdate(
      id = "fr_${nowMs}",
      friendNameBn = pick.first,
      topicBn = pick.second,
      messageBn = pick.third,
      moodBn = "আড্ডা",
      timestampMs = nowMs,
    )
    val log = LifeLogEntry("frlog_${nowMs}", "${pick.first}-এর সাথে '${pick.second}' নিয়ে গল্প হলো!", nowMs)
    return LifeTickResult(
      state = state.copy(
        friendUpdates = (listOf(entry) + state.friendUpdates).take(12),
        logs = (listOf(log) + state.logs).take(MAX_LOGS),
      ),
      energyDelta = 5,
      highlightBn = pick.third,
      reactionEmotion = FaceEmotion.HAPPY,
    )
  }

  private fun prependDiary(
    list: List<DiaryEntry>,
    textBn: String,
    weatherLabelBn: String,
    doodleTag: String,
    nowMs: Long,
  ): List<DiaryEntry> {
    val entry = DiaryEntry(
      id = "diary_${nowMs}_${doodleTag}",
      dateStr = todayLabel(nowMs),
      textBn = textBn,
      weatherLabelBn = weatherLabelBn,
      doodleTag = doodleTag,
      timestampMs = nowMs,
    )
    return (listOf(entry) + list).take(MAX_DIARY)
  }

  private fun pickWeatherForHour(hour: Int, current: WeatherType, forceStep: Boolean): WeatherType {
    if (!forceStep && hour !in listOf(6, 12, 17, 22)) return current
    return when {
      hour >= 20 || hour < 5 -> if ((0..2).random() == 0) WeatherType.RAINY else WeatherType.CLEAR_NIGHT
      hour in 14..18 -> listOf(WeatherType.CLOUDY, WeatherType.RAINY, WeatherType.SUNNY).random()
      else -> WeatherType.SUNNY
    }
  }

  private fun pickMealForHour(hour: Int, walletTaka: Int): VirtualShopItem? {
    val preferredId = when (hour) {
      in 6..10 -> "food_paratha_egg"
      in 11..15 -> "food_lunch_fish"
      in 16..18 -> "food_milk_tea"
      in 19..23 -> "food_dinner_chicken"
      else -> "food_milk_tea"
    }
    val preferred = VirtualLifeCatalog.findItem(preferredId)
    if (preferred != null && walletTaka >= preferred.priceTaka) return preferred
    return VirtualLifeCatalog.foodItems
      .filter { it.priceTaka <= walletTaka }
      .maxByOrNull { it.hungerRestore }
  }

  fun hungerStatusLabelBn(hunger: Int): String = when {
    hunger >= 80 -> "পেট একদম ভরা!"
    hunger >= 55 -> "ঠিকঠাক আছি"
    hunger >= 30 -> "একটু খিদে পেয়েছে…"
    else -> "খুব খিদে! ভাত খাব!"
  }

  fun chatSummary(state: VirtualLifeState): String {
    val shirt = VirtualLifeCatalog.findItem(state.equippedShirtId)?.nameBn ?: "সাদা টি-শার্ট"
    val pant = VirtualLifeCatalog.findItem(state.equippedPantId)?.nameBn ?: "ছাই জিন্স"
    val acc = VirtualLifeCatalog.findItem(state.equippedAccessoryId)?.nameBn ?: "কিছুই না"
    val roomOwned = state.ownedItemIds.filter { it.startsWith("room_") }
      .mapNotNull { VirtualLifeCatalog.findItem(it)?.nameBn }
      .joinToString(", ")
    val latestFriend = state.friendUpdates.firstOrNull()?.let { "${it.friendNameBn}: ${it.messageBn}" } ?: "কোনো আপডেট নেই"
    return """
- Virtual Wallet: ৳ ${state.walletTaka} (100% virtual money, NOT real money) | Total earned: ৳ ${state.totalEarned}
- Hunger: ${state.hunger}/100 (${hungerStatusLabelBn(state.hunger)}) | Last meal: ${state.lastMealNameBn}
- Health: ${state.health}/100 (${state.healthStatus.labelBn}) | Sleep: ${if (state.isSleeping) "Sleeping (lamp off)" else "Awake"}
- Current Activity: ${state.currentActivity.labelBn} | Weather outside window: ${state.weather.labelBn}
- Wearing: Shirt/Panjabi="$shirt", Pant="$pant", Accessory="$acc"
- Room Furniture Owned: $roomOwned
- Savings Goal: "${state.goal.titleBn}" (${state.goal.savedTaka}/${state.goal.targetTaka} ৳)
- Recent Virtual Friend Chat: $latestFriend
- Anger Level from being bothered/scolded: ${state.angerLevel}/3
STUBBORN & PLAYFUL RULE:
If the user interrupts or bosses you around while you are playing/sleeping/reading/resting, refuse playfully the first time. If the user playfully scolds or taps/bonks you, show clean Bengali anger (sulky/annoyed, NEVER swear/gali or insult back!) and reluctantly agree to do it!
    """.trimIndent()
  }
}
