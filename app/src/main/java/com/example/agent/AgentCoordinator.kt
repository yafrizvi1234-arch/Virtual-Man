package com.example.agent

import android.content.Context
import android.provider.Settings
import com.example.data.AgentMode
import com.example.data.AgentUiState
import com.example.data.PendingPermission
import com.example.data.ReplaySession
import com.example.data.ReplayStore
import com.example.data.SecureKeyStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

interface AgentServiceBridge {
  fun startTask(task: String)
  fun stopTask(reasonBn: String = Personality.randomStopped())
  fun approvePendingPermission()
  fun denyPendingPermission()
  fun resumeFromUserPause()
}

/**
 * Shared process-wide coordinator keeping MainActivity, VirtualManAccessibilityService,
 * and the floating OverlayController synchronized.
 */
object AgentCoordinator {

  private val _uiState = MutableStateFlow(AgentUiState())
  val uiState: StateFlow<AgentUiState> = _uiState.asStateFlow()

  private val _sessions = MutableStateFlow<List<ReplaySession>>(emptyList())
  val sessions: StateFlow<List<ReplaySession>> = _sessions.asStateFlow()

  @Volatile
  var serviceBridge: AgentServiceBridge? = null
    private set

  private var replayStore: ReplayStore? = null
  private var keyStore: SecureKeyStore? = null

  fun init(context: Context) {
    if (replayStore == null) {
      replayStore = ReplayStore(context.applicationContext)
    }
    if (keyStore == null) {
      keyStore = SecureKeyStore(context.applicationContext)
    }
    refreshSessions()
    refreshSystemStatuses(context)
  }

  fun getKeyStore(context: Context): SecureKeyStore {
    init(context)
    return keyStore!!
  }

  fun getReplayStore(context: Context): ReplayStore {
    init(context)
    return replayStore!!
  }

  fun attachService(bridge: AgentServiceBridge) {
    serviceBridge = bridge
    _uiState.update { it.copy(isServiceConnected = true) }
  }

  fun detachService(bridge: AgentServiceBridge) {
    if (serviceBridge === bridge) {
      serviceBridge = null
      _uiState.update { it.copy(isServiceConnected = false, mode = AgentMode.IDLE) }
    }
  }

  fun isAccessibilityEnabledInSettings(context: Context): Boolean {
    return runCatching {
      val enabled = Settings.Secure.getString(
        context.contentResolver,
        Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
      ).orEmpty()
      val pkg = context.packageName
      enabled.split(':').any { entry ->
        entry.contains(pkg, ignoreCase = true) &&
          entry.contains("VirtualManAccessibilityService", ignoreCase = true)
      }
    }.getOrDefault(false)
  }

  fun refreshSystemStatuses(context: Context) {
    val overlayGranted = Settings.canDrawOverlays(context)
    val enabledInSettings = isAccessibilityEnabledInSettings(context)
    val connected = serviceBridge != null
    _uiState.update {
      it.copy(
        hasOverlayPermission = overlayGranted,
        isServiceConnected = connected,
        isAccessibilityEnabledInSettings = enabledInSettings,
      )
    }
  }

  fun refreshSessions() {
    val loaded = replayStore?.loadAllSessions().orEmpty()
    _sessions.value = loaded
  }

  fun deleteSession(sessionId: String) {
    replayStore?.deleteSession(sessionId)
    refreshSessions()
  }

  fun clearAllSessions() {
    replayStore?.clearAllSessions()
    refreshSessions()
  }

  fun updateState(transform: (AgentUiState) -> AgentUiState) {
    _uiState.update(transform)
  }

  fun setPendingPermission(permission: PendingPermission?) {
    _uiState.update {
      it.copy(
        mode = if (permission != null) AgentMode.WAITING_PERMISSION else AgentMode.RUNNING,
        pendingPermission = permission,
        statusMessageBn = permission?.reasonBn ?: it.statusMessageBn,
      )
    }
  }

  fun startTask(task: String) {
    serviceBridge?.startTask(task)
  }

  fun stopTask(reasonBn: String = Personality.randomStopped()) {
    serviceBridge?.stopTask(reasonBn)
      ?: _uiState.update {
        it.copy(
          mode = AgentMode.IDLE,
          pendingPermission = null,
          pauseReasonBn = null,
          statusMessageBn = reasonBn,
        )
      }
  }

  fun approvePendingPermission() {
    serviceBridge?.approvePendingPermission()
  }

  fun denyPendingPermission() {
    serviceBridge?.denyPendingPermission()
  }

  fun resumeFromUserPause() {
    serviceBridge?.resumeFromUserPause()
  }
}
