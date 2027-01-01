package com.example.data

enum class AgentMode {
  IDLE,
  RUNNING,
  WAITING_PERMISSION,
  PAUSED_SENSITIVE_INPUT,
  BLOCKED_APP,
  DONE,
  ERROR,
}

enum class AgentActionType(val wireValue: String) {
  OPEN_APP("open_app"),
  TAP("tap"),
  TYPE("type"),
  SCROLL("scroll"),
  BACK("back"),
  DONE("done"),
  PAUSE_FOR_USER("pause_for_user"),
  ;

  companion object {
    fun fromWire(raw: String?): AgentActionType {
      val normalized = raw?.trim()?.lowercase().orEmpty()
      return entries.firstOrNull { it.wireValue == normalized } ?: DONE
    }
  }
}

data class ScreenElement(
  val index: Int,
  val text: String,
  val contentDescription: String,
  val viewId: String,
  val className: String,
  val isClickable: Boolean,
  val isEditable: Boolean,
  val isScrollable: Boolean,
  val isPassword: Boolean,
  val isSensitiveField: Boolean,
  val left: Int,
  val top: Int,
  val right: Int,
  val bottom: Int,
) {
  val centerX: Int get() = (left + right) / 2
  val centerY: Int get() = (top + bottom) / 2
  val displayLabel: String
    get() = when {
      isPassword || isSensitiveField -> "[সুরক্ষিত ঘর]"
      text.isNotBlank() -> text
      contentDescription.isNotBlank() -> contentDescription
      else -> ""
    }
  val isUnlabeled: Boolean
    get() = text.isBlank() && contentDescription.isBlank()
}

data class ScreenSnapshot(
  val packageName: String,
  val appLabel: String,
  val screenWidth: Int,
  val screenHeight: Int,
  val elements: List<ScreenElement>,
  val isBlockedApp: Boolean,
  val isSensitiveScreen: Boolean,
  val sensitiveReasonBn: String?,
  val screenshotJpegBytes: ByteArray? = null,
)

data class InstalledAppSummary(
  val packageName: String,
  val label: String,
)

data class AgentAction(
  val type: AgentActionType,
  val nodeIndex: Int? = null,
  val normalizedX: Float? = null,
  val normalizedY: Float? = null,
  val textToType: String? = null,
  val packageName: String? = null,
  val appName: String? = null,
  val scrollDirection: String? = null,
  val targetLabel: String = "",
  val isUnlabeled: Boolean = false,
  val requiresConfirmation: Boolean = false,
  val commentBn: String = "",
  val summaryBn: String = "",
  val riskReasonBn: String = "",
)

data class PendingPermission(
  val action: AgentAction,
  val targetX: Float?,
  val targetY: Float?,
  val reasonBn: String,
  val categoryLabelBn: String,
  val stepNumber: Int,
)

data class ReplayStep(
  val stepNumber: Int,
  val timestampMs: Long,
  val actionType: String,
  val targetLabel: String,
  val commentBn: String,
  val appName: String,
  val normalizedTapX: Float? = null,
  val normalizedTapY: Float? = null,
  val screenshotPath: String? = null,
  val screenshotSkippedSensitive: Boolean = false,
  val requiredPermission: Boolean = false,
)

data class ReplaySession(
  val sessionId: String,
  val task: String,
  val startedAtMs: Long,
  val endedAtMs: Long? = null,
  val statusLabelBn: String,
  val finalCommentBn: String,
  val steps: List<ReplayStep> = emptyList(),
)

data class AgentUiState(
  val mode: AgentMode = AgentMode.IDLE,
  val currentTask: String = "",
  val stepNumber: Int = 0,
  val maxSteps: Int = 25,
  val statusMessageBn: String = "হ্যালো বস! একটা কাজ বলো, শুরু করে দিই!",
  val currentAppLabel: String = "",
  val pendingPermission: PendingPermission? = null,
  val pauseReasonBn: String? = null,
  val lastActionSummaryBn: String = "",
  val isServiceConnected: Boolean = false,
  val isAccessibilityEnabledInSettings: Boolean = false,
  val hasOverlayPermission: Boolean = false,
  val lastSessionId: String? = null,
)
