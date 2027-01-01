package com.example.ui

import android.app.Application
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.agent.AgentCoordinator
import com.example.agent.BengaliTtsSpeaker
import com.example.agent.ChatApiResult
import com.example.agent.ChatPersonaClient
import com.example.agent.InnerLifeEngine
import com.example.agent.LifeTickResult
import com.example.agent.ProactiveCallScheduler
import com.example.agent.VirtualLifeEngine
import com.example.data.AgentUiState
import com.example.data.ChatMessage
import com.example.data.CompanionMemory
import com.example.data.CompanionMemoryStore
import com.example.data.FaceEmotion
import com.example.data.MemoryFact
import com.example.data.ReplaySession
import com.example.data.VirtualJob
import com.example.data.VirtualLifeState
import com.example.data.VirtualLifeStore
import com.example.data.VirtualNote
import com.example.data.VirtualPhoneData
import com.example.data.VirtualTodo
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AppTab { HOME, CHAT, PHONE, REPLAY, SAFETY }

class MainViewModel(application: Application) : AndroidViewModel(application) {

  private val keyStore = AgentCoordinator.getKeyStore(application)
  private val memoryStore = CompanionMemoryStore(application)
  private val lifeStore = VirtualLifeStore(application)
  private val chatClient = ChatPersonaClient()
  private val ttsSpeaker = BengaliTtsSpeaker(application)

  val agentState: StateFlow<AgentUiState> = AgentCoordinator.uiState
  val sessions: StateFlow<List<ReplaySession>> = AgentCoordinator.sessions
  val isSpeaking: StateFlow<Boolean> = ttsSpeaker.isSpeaking

  private val _currentTab = MutableStateFlow(AppTab.HOME)
  val currentTab: StateFlow<AppTab> = _currentTab.asStateFlow()

  private val _apiKeyInput = MutableStateFlow(keyStore.getApiKey())
  val apiKeyInput: StateFlow<String> = _apiKeyInput.asStateFlow()

  private val _hasSavedKey = MutableStateFlow(keyStore.hasApiKey())
  val hasSavedKey: StateFlow<Boolean> = _hasSavedKey.asStateFlow()

  private val _taskInput = MutableStateFlow(keyStore.getLastTask())
  val taskInput: StateFlow<String> = _taskInput.asStateFlow()

  private val _feedbackBanner = MutableStateFlow<String?>(null)
  val feedbackBanner: StateFlow<String?> = _feedbackBanner.asStateFlow()

  // Companion chat & memory state
  private val _memory = MutableStateFlow(memoryStore.loadMemory())
  val memory: StateFlow<CompanionMemory> = _memory.asStateFlow()

  private val _isChatThinking = MutableStateFlow(false)
  val isChatThinking: StateFlow<Boolean> = _isChatThinking.asStateFlow()

  private val _callsEnabled = MutableStateFlow(ProactiveCallScheduler.isEnabled(application))
  val callsEnabled: StateFlow<Boolean> = _callsEnabled.asStateFlow()

  // Virtual Man's own phone state
  private val _virtualPhone = MutableStateFlow(memoryStore.loadVirtualPhoneData())
  val virtualPhone: StateFlow<VirtualPhoneData> = _virtualPhone.asStateFlow()

  // Virtual Man's 100% virtual human life state (meals, earnings, wardrobe)
  private val _virtualLife = MutableStateFlow(lifeStore.load())
  val virtualLife: StateFlow<VirtualLifeState> = _virtualLife.asStateFlow()

  private val _lifeNotice = MutableStateFlow<String?>(null)
  val lifeNotice: StateFlow<String?> = _lifeNotice.asStateFlow()

  init {
    AgentCoordinator.init(application)
    ProactiveCallScheduler.ensureChannel(application)
    if (_callsEnabled.value) {
      ProactiveCallScheduler.scheduleNextSpontaneousCall(application)
    }
    // Immediate spontaneous decision right when Virtual Man wakes/opens
    applyLifeResult(
      VirtualLifeEngine.liveTick(
        state = _virtualLife.value,
        currentEnergy = _memory.value.innerLife.energy,
      )
    )
    // Dynamic human-like impulse loop (no fixed timer; instant when needs hit, variable when relaxed)
    viewModelScope.launch {
      while (isActive) {
        delay(VirtualLifeEngine.nextImpulseDelayMs(_virtualLife.value, _memory.value.innerLife.energy))
        if (_virtualLife.value.pendingRefusedJobId == null) {
          applyLifeResult(
            VirtualLifeEngine.liveTick(
              state = _virtualLife.value,
              currentEnergy = _memory.value.innerLife.energy,
            )
          )
        }
      }
    }
  }

  override fun onCleared() {
    ttsSpeaker.shutdown()
    super.onCleared()
  }

  fun selectTab(tab: AppTab) {
    if (tab != AppTab.CHAT) {
      ttsSpeaker.stop()
    }
    _currentTab.value = tab
    if ((tab == AppTab.PHONE || tab == AppTab.CHAT) && _virtualLife.value.pendingRefusedJobId == null) {
      applyLifeResult(
        VirtualLifeEngine.liveTick(
          state = _virtualLife.value,
          currentEnergy = _memory.value.innerLife.energy,
        )
      )
    }
  }

  fun onApiKeyChanged(newValue: String) {
    _apiKeyInput.value = newValue
  }

  fun saveApiKey() {
    val ctx = getApplication<Application>()
    val clean = _apiKeyInput.value.trim()
    if (clean.isEmpty()) {
      _feedbackBanner.value = ctx.getString(R.string.msg_enter_api_key)
      return
    }
    keyStore.saveApiKey(clean)
    _apiKeyInput.value = clean
    _hasSavedKey.value = true
    _feedbackBanner.value = ctx.getString(R.string.msg_key_saved_toast)
  }

  fun clearApiKey() {
    val ctx = getApplication<Application>()
    keyStore.clearApiKey()
    _apiKeyInput.value = ""
    _hasSavedKey.value = false
    _feedbackBanner.value = ctx.getString(R.string.msg_key_cleared_toast)
  }

  fun onTaskChanged(newValue: String) {
    _taskInput.value = newValue
  }

  fun applyQuickTask(task: String) {
    _taskInput.value = task
  }

  fun dismissFeedback() {
    _feedbackBanner.value = null
  }

  fun refreshStatuses(context: Context) {
    AgentCoordinator.refreshSystemStatuses(context)
    AgentCoordinator.refreshSessions()
    val loaded = memoryStore.loadMemory()
    val refreshed = loaded.copy(innerLife = InnerLifeEngine.computeLiveState(loaded))
    _memory.value = refreshed
    memoryStore.saveMemory(refreshed)
    _callsEnabled.value = ProactiveCallScheduler.isEnabled(context)
    applyAutonomousLifeTick(forceStep = false)
  }

  fun startAgent(context: Context) {
    val cleanKey = _apiKeyInput.value.trim()
    val cleanTask = _taskInput.value.trim()

    if (cleanKey.isEmpty() && !keyStore.hasApiKey()) {
      _feedbackBanner.value = context.getString(R.string.msg_enter_api_key)
      return
    }
    if (cleanKey.isNotEmpty()) {
      keyStore.saveApiKey(cleanKey)
      _hasSavedKey.value = true
    }

    if (cleanTask.isEmpty()) {
      _feedbackBanner.value = context.getString(R.string.msg_enter_task)
      return
    }
    keyStore.saveLastTask(cleanTask)

    AgentCoordinator.refreshSystemStatuses(context)
    val current = agentState.value
    if (!current.isServiceConnected) {
      _feedbackBanner.value = if (current.isAccessibilityEnabledInSettings) {
        "অ্যাক্সেসিবিলিটি চালু দেখাচ্ছে, কিন্তু এখনো কানেক্ট হয়নি। একবার বন্ধ করে আবার চালু করো ভাই!"
      } else {
        "ধাপ ২ বাকি আছে: নিচের 'অ্যাক্সেসিবিলিটি সেটিংস খুলুন' চেপে Downloaded/Installed apps → Virtual Man সহকারী ON করো!"
      }
      return
    }

    if (!Settings.canDrawOverlays(context)) {
      _feedbackBanner.value = "ধাপ ৩ বাকি আছে: ওভারলে অনুমতি না দিলে থামান বাটন ও লাল বৃত্ত দেখা যাবে না! উপরে 'অনুমতি দিন' চাপো।"
      return
    }

    _feedbackBanner.value = context.getString(R.string.msg_started_toast)
    AgentCoordinator.startTask(cleanTask)

    val homeIntent = Intent(Intent.ACTION_MAIN).apply {
      addCategory(Intent.CATEGORY_HOME)
      flags = Intent.FLAG_ACTIVITY_NEW_TASK
    }
    runCatching { context.startActivity(homeIntent) }
  }

  fun stopAgent() {
    AgentCoordinator.stopTask()
  }

  fun approvePermission() {
    AgentCoordinator.approvePendingPermission()
  }

  fun denyPermission() {
    AgentCoordinator.denyPendingPermission()
  }

  fun resumeFromPause() {
    AgentCoordinator.resumeFromUserPause()
  }

  fun deleteSession(sessionId: String) {
    AgentCoordinator.deleteSession(sessionId)
  }

  // ---- Chat + Memory + TTS ----

  fun toggleTts() {
    val updated = _memory.value.copy(ttsEnabled = !_memory.value.ttsEnabled)
    if (!updated.ttsEnabled) ttsSpeaker.stop()
    _memory.value = updated
    memoryStore.saveMemory(updated)
  }

  fun setCallsEnabled(context: Context, enabled: Boolean) {
    ProactiveCallScheduler.setEnabled(context, enabled)
    _callsEnabled.value = enabled
  }

  fun triggerTestCall(context: Context) {
    val (line, emotion) = ProactiveCallScheduler.triggerCallNow(context, isManualPreview = true)
    _memory.value = memoryStore.loadMemory().copy(currentEmotion = emotion)
    ttsSpeaker.speak(line, _memory.value.ttsEnabled)
  }

  fun onFacePoked() {
    val cur = _memory.value
    val reaction = InnerLifeEngine.reactToFacePoke(cur)
    val pokeMsg = ChatMessage(
      id = "poke_${System.currentTimeMillis()}",
      isFromUser = false,
      text = reaction.textBn,
      timestampMs = System.currentTimeMillis(),
      emotion = reaction.emotion,
    )
    val updated = cur.copy(
      messages = (cur.messages + pokeMsg).takeLast(40),
      currentEmotion = reaction.emotion,
      innerLife = reaction.updatedLife,
    )
    _memory.value = updated
    memoryStore.saveMemory(updated)
    ttsSpeaker.speak(reaction.textBn, updated.ttsEnabled)
    if (_virtualLife.value.pendingRefusedJobId == null) {
      applyLifeResult(
        VirtualLifeEngine.liveTick(
          state = _virtualLife.value,
          currentEnergy = updated.innerLife.energy,
        )
      )
    }
  }

  fun clearMemoryConfirmed() {
    ttsSpeaker.stop()
    val fresh = memoryStore.clearMemoryKeepTts(_memory.value.ttsEnabled)
    _memory.value = fresh
  }

  fun sendChatMessage(text: String, imageJpegBytes: ByteArray?) {
    val cleanText = text.trim()
    if (cleanText.isEmpty() && imageJpegBytes == null) return
    if (_isChatThinking.value) return

    val savedPhotoPath = imageJpegBytes?.let { bytes ->
      memoryStore.saveGalleryImage(bytes).also {
        _virtualPhone.value = memoryStore.loadVirtualPhoneData()
      }
    }

    val userMsg = ChatMessage(
      id = "u_${System.currentTimeMillis()}",
      isFromUser = true,
      text = cleanText,
      timestampMs = System.currentTimeMillis(),
      imagePath = savedPhotoPath,
    )

    val priorMemory = _memory.value
    val afterUserMemory = priorMemory.copy(messages = (priorMemory.messages + userMsg).takeLast(40))
    _memory.value = afterUserMemory
    memoryStore.saveMemory(afterUserMemory)

    val apiKey = _apiKeyInput.value.trim().ifBlank { keyStore.getApiKey() }
    _isChatThinking.value = true

    viewModelScope.launch {
      val result = chatClient.sendMessage(
        apiKey = apiKey,
        userText = cleanText,
        imageJpegBytes = imageJpegBytes,
        memory = priorMemory,
        virtualLife = _virtualLife.value,
      )

      when (result) {
        is ChatApiResult.Success -> {
          val p = result.payload
          val today = memoryStore.todayDateString()

          // Short natural human-like pause before answering
          delay((450L..850L).random())
          _isChatThinking.value = false

          val botMsg1 = ChatMessage(
            id = "b1_${System.currentTimeMillis()}",
            isFromUser = false,
            text = p.replyBn,
            timestampMs = System.currentTimeMillis(),
            emotion = p.emotion,
          )
          val addedFacts = p.newFacts.map { MemoryFact(text = it, dateStr = today, isCorrection = false) }
          val addedCorrections = p.newCorrections.map { MemoryFact(text = it, dateStr = today, isCorrection = true) }
          val mergedFacts = (afterUserMemory.userFacts + addedFacts).distinctBy { it.text }.takeLast(24)
          val mergedCorrections = (afterUserMemory.corrections + addedCorrections).distinctBy { it.text }.takeLast(16)

          val updatedLife = InnerLifeEngine.onBotReplied(
            prevLife = afterUserMemory.innerLife,
            prevGrudge = priorMemory.grudgeLevel,
            newGrudge = p.grudgeLevel,
            emotion = p.emotion,
          )

          // If Virtual Man had a memorable thought, let it write its own diary note!
          val diaryNote = p.diaryNoteBn
          if (!diaryNote.isNullOrBlank()) {
            addVirtualNote("আমার ডায়েরি (${today})", diaryNote)
          }

          val afterFirst = afterUserMemory.copy(
            messages = (afterUserMemory.messages + botMsg1).takeLast(40),
            userFacts = mergedFacts,
            corrections = mergedCorrections,
            currentEmotion = p.emotion,
            grudgeLevel = p.grudgeLevel,
            grudgeReasonBn = p.grudgeReasonBn,
            innerLife = updatedLife,
          )
          _memory.value = afterFirst
          memoryStore.saveMemory(afterFirst)
          ttsSpeaker.speak(p.replyBn, afterFirst.ttsEnabled)
          if (_virtualLife.value.pendingRefusedJobId == null) {
            applyLifeResult(
              VirtualLifeEngine.liveTick(
                state = _virtualLife.value,
                currentEnergy = afterFirst.innerLife.energy,
              )
            )
          }

          // Optional natural second bubble after a short pause
          val second = p.secondReplyBn
          if (!second.isNullOrBlank()) {
            _isChatThinking.value = true
            delay((1100L..1650L).random())
            _isChatThinking.value = false

            val botMsg2 = ChatMessage(
              id = "b2_${System.currentTimeMillis()}",
              isFromUser = false,
              text = second,
              timestampMs = System.currentTimeMillis(),
              emotion = p.emotion,
            )
            val afterSecond = _memory.value.copy(
              messages = (_memory.value.messages + botMsg2).takeLast(40),
            )
            _memory.value = afterSecond
            memoryStore.saveMemory(afterSecond)
            ttsSpeaker.speak(second, afterSecond.ttsEnabled)
          }
        }
        is ChatApiResult.Failure -> {
          _isChatThinking.value = false
          val botMsg = ChatMessage(
            id = "e_${System.currentTimeMillis()}",
            isFromUser = false,
            text = result.messageBn,
            timestampMs = System.currentTimeMillis(),
            emotion = result.emotion,
          )
          val updated = afterUserMemory.copy(
            messages = (afterUserMemory.messages + botMsg).takeLast(40),
            currentEmotion = result.emotion,
          )
          _memory.value = updated
          memoryStore.saveMemory(updated)
        }
      }
    }
  }

  // ---- Virtual Phone Notes & To-Do ----

  fun addVirtualNote(title: String, body: String) {
    val note = VirtualNote(
      id = "note_${System.currentTimeMillis()}",
      title = title,
      body = body,
      updatedAtMs = System.currentTimeMillis(),
    )
    _virtualPhone.update { cur ->
      cur.copy(notes = listOf(note) + cur.notes).also { memoryStore.saveVirtualPhoneData(it) }
    }
  }

  fun deleteVirtualNote(id: String) {
    _virtualPhone.update { cur ->
      cur.copy(notes = cur.notes.filterNot { it.id == id }).also { memoryStore.saveVirtualPhoneData(it) }
    }
  }

  fun addVirtualTodo(text: String) {
    val item = VirtualTodo(
      id = "todo_${System.currentTimeMillis()}",
      text = text,
      isDone = false,
    )
    _virtualPhone.update { cur ->
      cur.copy(todos = listOf(item) + cur.todos).also { memoryStore.saveVirtualPhoneData(it) }
    }
  }

  fun toggleVirtualTodo(id: String) {
    _virtualPhone.update { cur ->
      cur.copy(
        todos = cur.todos.map { if (it.id == id) it.copy(isDone = !it.isDone) else it }
      ).also { memoryStore.saveVirtualPhoneData(it) }
    }
  }

  fun deleteVirtualTodo(id: String) {
    _virtualPhone.update { cur ->
      cur.copy(todos = cur.todos.filterNot { it.id == id }).also { memoryStore.saveVirtualPhoneData(it) }
    }
  }

  // ---- Virtual Life Economy (100% virtual) ----

  fun runAutonomousLifeTick() {
    applyAutonomousLifeTick(forceStep = true)
  }

  private fun applyAutonomousLifeTick(forceStep: Boolean) {
    val curMemory = _memory.value
    val result = VirtualLifeEngine.simulateAutonomousLife(
      state = _virtualLife.value,
      currentEnergy = curMemory.innerLife.energy,
      forceStep = forceStep,
    )
    if (result.state != _virtualLife.value) {
      _virtualLife.value = result.state
      lifeStore.save(result.state)
    }
    if (result.energyDelta != 0) {
      val updatedLife = curMemory.innerLife.copy(
        energy = (curMemory.innerLife.energy + result.energyDelta).coerceIn(10, 100),
      )
      val updatedMem = curMemory.copy(innerLife = updatedLife)
      _memory.value = updatedMem
      memoryStore.saveMemory(updatedMem)
    }
    if (!result.highlightBn.isNullOrBlank()) {
      _lifeNotice.value = result.highlightBn
    }
  }

  private fun applyLifeResult(result: LifeTickResult) {
    _virtualLife.value = result.state
    lifeStore.save(result.state)
    val curMemory = _memory.value
    val nextEnergy = (curMemory.innerLife.energy + result.energyDelta).coerceIn(10, 100)
    val nextEmotion = result.reactionEmotion ?: curMemory.currentEmotion
    val nextActivityText = result.highlightBn ?: curMemory.innerLife.currentActivityBn
    val updatedMem = curMemory.copy(
      currentEmotion = nextEmotion,
      innerLife = curMemory.innerLife.copy(
        energy = nextEnergy,
        currentActivityBn = nextActivityText,
      ),
    )
    _memory.value = updatedMem
    memoryStore.saveMemory(updatedMem)
    if (!result.highlightBn.isNullOrBlank()) {
      _lifeNotice.value = result.highlightBn
    }
  }

  fun askVirtualJob(job: VirtualJob) {
    applyLifeResult(VirtualLifeEngine.requestJob(_virtualLife.value, job))
  }

  fun scoldOrBonk() {
    applyLifeResult(VirtualLifeEngine.scoldOrBonk(_virtualLife.value))
  }

  fun apologizeToCalm() {
    applyLifeResult(VirtualLifeEngine.apologizeAndCalm(_virtualLife.value))
  }

  // ---- System Settings Helpers ----

  fun openAccessibilitySettings(context: Context) {
    val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(intent) }
  }

  fun openOverlaySettings(context: Context) {
    val intent = Intent(
      Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
      Uri.parse("package:${context.packageName}"),
    ).apply {
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(intent) }
  }

  fun openAppInfoSettings(context: Context) {
    val intent = Intent(
      Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
      Uri.parse("package:${context.packageName}"),
    ).apply {
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(intent) }
  }

  fun openGeminiApiKeyPage(context: Context) {
    val intent = Intent(
      Intent.ACTION_VIEW,
      Uri.parse("https://aistudio.google.com/apikey"),
    ).apply {
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(intent) }
  }
}
