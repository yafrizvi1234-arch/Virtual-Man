package com.example.service

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Path
import android.graphics.Rect
import android.os.Build
import android.os.Bundle
import android.view.Display
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.example.agent.AgentCoordinator
import com.example.agent.AgentServiceBridge
import com.example.agent.GeminiAgentClient
import com.example.agent.GeminiResult
import com.example.agent.Personality
import com.example.data.AgentAction
import com.example.data.AgentActionType
import com.example.data.AgentMode
import com.example.data.InstalledAppSummary
import com.example.data.PendingPermission
import com.example.data.ReplaySession
import com.example.data.ReplayStep
import com.example.data.ScreenElement
import com.example.data.ScreenSnapshot
import com.example.safety.SafetyGuard
import java.io.ByteArrayOutputStream
import kotlin.coroutines.resume
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext

/**
 * Core AccessibilityService powering Virtual Man.
 * Enforces SafetyGuard deterministically before every read, screenshot, Gemini call, and action.
 */
class VirtualManAccessibilityService : AccessibilityService(), AgentServiceBridge {

  private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
  private val geminiClient = GeminiAgentClient()

  private var overlayController: AgentOverlayController? = null
  private var tapIndicator: TapIndicatorOverlay? = null
  private var agentJob: Job? = null

  private var permissionDeferred: CompletableDeferred<Boolean>? = null
  private var userPauseDeferred: CompletableDeferred<Boolean>? = null

  private val nodeRefsByIndex = mutableMapOf<Int, AccessibilityNodeInfo>()

  override fun onServiceConnected() {
    super.onServiceConnected()
    AgentCoordinator.init(this)
    overlayController = AgentOverlayController(
      context = this,
      onStopClicked = { stopTask() },
      onAllowClicked = { approvePendingPermission() },
      onDenyClicked = { denyPendingPermission() },
      onResumeClicked = { resumeFromUserPause() },
    )
    tapIndicator = TapIndicatorOverlay(this)
    AgentCoordinator.attachService(this)
  }

  override fun onAccessibilityEvent(event: AccessibilityEvent?) {
    // Active agent pulls screen state on demand during a user-initiated task only.
  }

  override fun onInterrupt() {
    stopTask("সিস্টেম থামিয়ে দিয়েছে — আমিও থেমে গেলাম!")
  }

  override fun onUnbind(intent: Intent?): Boolean {
    cleanup()
    return super.onUnbind(intent)
  }

  override fun onDestroy() {
    cleanup()
    super.onDestroy()
  }

  private fun cleanup() {
    agentJob?.cancel()
    permissionDeferred?.complete(false)
    userPauseDeferred?.complete(false)
    overlayController?.destroy()
    tapIndicator?.destroy()
    overlayController = null
    tapIndicator = null
    AgentCoordinator.detachService(this)
    serviceScope.cancel()
  }

  override fun startTask(task: String) {
    val cleanTask = task.trim()
    if (cleanTask.isEmpty()) return

    val apiKey = AgentCoordinator.getKeyStore(this).getApiKey()
    if (apiKey.isBlank()) {
      updateAndOverlay {
        it.copy(
          mode = AgentMode.ERROR,
          statusMessageBn = "আগে Gemini API কী বসাও ভাই! নাহলে আমার মাথা চলবে না।",
        )
      }
      return
    }

    // Cancel any existing run cleanly
    agentJob?.cancel()
    permissionDeferred?.cancel()
    userPauseDeferred?.cancel()

    agentJob = serviceScope.launch {
      runAgentLoop(apiKey = apiKey, task = cleanTask)
    }
  }

  override fun stopTask(reasonBn: String) {
    permissionDeferred?.complete(false)
    userPauseDeferred?.complete(false)
    agentJob?.cancel()
    tapIndicator?.hideImmediately()
    updateAndOverlay {
      it.copy(
        mode = AgentMode.IDLE,
        pendingPermission = null,
        pauseReasonBn = null,
        statusMessageBn = reasonBn,
      )
    }
  }

  override fun approvePendingPermission() {
    permissionDeferred?.complete(true)
  }

  override fun denyPendingPermission() {
    permissionDeferred?.complete(false)
  }

  override fun resumeFromUserPause() {
    userPauseDeferred?.complete(true)
  }

  private suspend fun runAgentLoop(apiKey: String, task: String) {
    val sessionId = "vm_${System.currentTimeMillis()}"
    val startedAt = System.currentTimeMillis()
    val steps = mutableListOf<ReplayStep>()
    val recentHistory = mutableListOf<String>()
    val replayStore = AgentCoordinator.getReplayStore(this)
    val installedApps = loadNonBlockedInstalledApps()

    val startMsg = Personality.randomStart()
    updateAndOverlay {
      it.copy(
        mode = AgentMode.RUNNING,
        currentTask = task,
        stepNumber = 0,
        maxSteps = MAX_STEPS,
        statusMessageBn = startMsg,
        pendingPermission = null,
        pauseReasonBn = null,
        lastSessionId = sessionId,
      )
    }

    // Wait briefly for the transition to the launcher/target screen so step 1 starts cleanly
    // outside Virtual Man and never captures the API key screen.
    var waitedMs = 0L
    while (waitedMs < 1600L) {
      val activePkg = rootInActiveWindow?.packageName?.toString().orEmpty()
      if (activePkg.isNotEmpty() && activePkg != packageName) break
      delay(200L)
      waitedMs += 200L
    }

    try {
      for (step in 1..MAX_STEPS) {
        updateAndOverlay {
          it.copy(
            mode = AgentMode.RUNNING,
            stepNumber = step,
            statusMessageBn = Personality.randomThinking(),
            pendingPermission = null,
            pauseReasonBn = null,
          )
        }

        val snapshot = captureSafeSnapshot(taskInsideOurAppAllowed = true)
        val isOwnApp = snapshot.packageName == packageName

        // Safety Rule 3: Never read or act in banking/payment/wallet/authenticator/settings/installer
        if (snapshot.isBlockedApp) {
          val blockedMsg =
            snapshot.sensitiveReasonBn ?: "এটি সুরক্ষিত অ্যাপ! এখানে আমি কাজ করব না।"
          steps.add(
            ReplayStep(
              stepNumber = step,
              timestampMs = System.currentTimeMillis(),
              actionType = "blocked",
              targetLabel = snapshot.appLabel,
              commentBn = blockedMsg,
              appName = snapshot.appLabel,
              screenshotPath = null,
              screenshotSkippedSensitive = true,
            )
          )
          saveSessionSnapshot(replayStore, sessionId, task, startedAt, "সুরক্ষার জন্য থামানো", blockedMsg, steps)
          updateAndOverlay {
            it.copy(
              mode = AgentMode.BLOCKED_APP,
              currentAppLabel = snapshot.appLabel,
              statusMessageBn = blockedMsg,
            )
          }
          delay(2800L)
          return
        }

        // Safety Rule 2: OTP / Password / PIN detected -> Pause & let user handle it
        if (!isOwnApp && snapshot.isSensitiveScreen) {
          val pauseMsg =
            snapshot.sensitiveReasonBn ?: "এখানে পাসওয়ার্ড/OTP দেখা যাচ্ছে! তুই নিজেই দে ভাই।"
          steps.add(
            ReplayStep(
              stepNumber = step,
              timestampMs = System.currentTimeMillis(),
              actionType = "pause_sensitive",
              targetLabel = "সুরক্ষিত স্ক্রিন",
              commentBn = pauseMsg,
              appName = snapshot.appLabel,
              screenshotPath = null,
              screenshotSkippedSensitive = true,
            )
          )
          saveSessionSnapshot(replayStore, sessionId, task, startedAt, "পজ করা হয়েছে", pauseMsg, steps)

          val shouldContinue = awaitUserResume(pauseMsg)
          if (!shouldContinue) {
            stopTask(Personality.randomStopped())
            return
          }
          delay(500L)
          continue
        }

        // Never screenshot Virtual Man's own screen (protects API key field!)
        val screenshotBytes = if (!isOwnApp && !snapshot.isSensitiveScreen) {
          captureScreenshotJpeg()
        } else {
          null
        }
        val screenshotPath = screenshotBytes?.let { bytes ->
          replayStore.saveStepScreenshot(sessionId, step, bytes)
        }

        val snapshotForModel = snapshot.copy(screenshotJpegBytes = screenshotBytes)
        val geminiResult = geminiClient.decideNextAction(
          apiKey = apiKey,
          userTask = task,
          stepNumber = step,
          maxSteps = MAX_STEPS,
          snapshot = snapshotForModel,
          installedApps = installedApps,
          recentHistory = recentHistory,
        )

        when (geminiResult) {
          is GeminiResult.Failure -> {
            val errMsg = geminiResult.messageBn
            steps.add(
              ReplayStep(
                stepNumber = step,
                timestampMs = System.currentTimeMillis(),
                actionType = "error",
                targetLabel = "",
                commentBn = errMsg,
                appName = snapshot.appLabel,
                screenshotPath = screenshotPath,
                screenshotSkippedSensitive = isOwnApp,
              )
            )
            saveSessionSnapshot(replayStore, sessionId, task, startedAt, "ত্রুটি", errMsg, steps)
            updateAndOverlay {
              it.copy(mode = AgentMode.ERROR, statusMessageBn = errMsg)
            }
            delay(3200L)
            return
          }

          is GeminiResult.Success -> {
            val action = geminiResult.action
            val targetElement = action.nodeIndex?.let { idx ->
              snapshot.elements.firstOrNull { it.index == idx }
            }

            if (action.type == AgentActionType.DONE) {
              val finalComment = action.summaryBn.ifBlank { action.commentBn }.ifBlank { Personality.randomDone() }
              steps.add(
                ReplayStep(
                  stepNumber = step,
                  timestampMs = System.currentTimeMillis(),
                  actionType = "done",
                  targetLabel = "সম্পন্ন",
                  commentBn = finalComment,
                  appName = snapshot.appLabel,
                  screenshotPath = screenshotPath,
                  screenshotSkippedSensitive = isOwnApp,
                )
              )
              saveSessionSnapshot(replayStore, sessionId, task, startedAt, "সম্পন্ন", finalComment, steps)
              updateAndOverlay {
                it.copy(mode = AgentMode.DONE, statusMessageBn = finalComment, lastActionSummaryBn = finalComment)
              }
              delay(2600L)
              return
            }

            if (action.type == AgentActionType.PAUSE_FOR_USER) {
              val pauseMsg = action.commentBn.ifBlank { "এই জায়গাটা তুই নিজে কর ভাই — তারপর এগিয়ে যাও চাপিস!" }
              steps.add(
                ReplayStep(
                  stepNumber = step,
                  timestampMs = System.currentTimeMillis(),
                  actionType = "pause_for_user",
                  targetLabel = "ব্যবহারকারীর অপেক্ষায়",
                  commentBn = pauseMsg,
                  appName = snapshot.appLabel,
                  screenshotPath = screenshotPath,
                  screenshotSkippedSensitive = isOwnApp,
                )
              )
              saveSessionSnapshot(replayStore, sessionId, task, startedAt, "পজ করা হয়েছে", pauseMsg, steps)
              val goOn = awaitUserResume(pauseMsg)
              if (!goOn) {
                stopTask(Personality.randomStopped())
                return
              }
              continue
            }

            // Determine tap coordinates if applicable
            val (px, py, normX, normY) = resolveCoordinates(action, targetElement, snapshot.screenWidth, snapshot.screenHeight)

            // Safety Rule 1 & 2 & 3: Deterministic Risk Evaluation
            val risk = SafetyGuard.evaluateActionRisk(action, targetElement)
            var askedPermission = false

            if (risk.requiresPermission) {
              // Hard block opening banned apps — never offer "Allow"
              if (action.type == AgentActionType.OPEN_APP) {
                steps.add(
                  ReplayStep(
                    stepNumber = step,
                    timestampMs = System.currentTimeMillis(),
                    actionType = "blocked",
                    targetLabel = action.appName ?: action.packageName.orEmpty(),
                    commentBn = risk.reasonBn,
                    appName = snapshot.appLabel,
                    screenshotPath = null,
                    screenshotSkippedSensitive = true,
                  )
                )
                saveSessionSnapshot(replayStore, sessionId, task, startedAt, "নিষিদ্ধ অ্যাপ ব্লক", risk.reasonBn, steps)
                updateAndOverlay {
                  it.copy(mode = AgentMode.BLOCKED_APP, statusMessageBn = risk.reasonBn)
                }
                delay(2800L)
                return
              }

              // Hard pause for password/OTP field typing
              if (action.type == AgentActionType.TYPE) {
                val goOn = awaitUserResume(risk.reasonBn)
                if (!goOn) {
                  stopTask(Personality.randomStopped())
                  return
                }
                continue
              }

              // Show permission prompt in overlay & in app UI
              askedPermission = true
              val pending = PendingPermission(
                action = action,
                targetX = normX,
                targetY = normY,
                reasonBn = risk.reasonBn,
                categoryLabelBn = risk.categoryLabelBn,
                stepNumber = step,
              )
              val approved = awaitUserPermission(pending)
              if (!approved) {
                val deniedMsg = "ঠিক আছে বস, তোর অনুমতি না পেয়ে থেমে গেলাম!"
                steps.add(
                  ReplayStep(
                    stepNumber = step,
                    timestampMs = System.currentTimeMillis(),
                    actionType = "permission_denied",
                    targetLabel = action.targetLabel,
                    commentBn = deniedMsg,
                    appName = snapshot.appLabel,
                    normalizedTapX = normX,
                    normalizedTapY = normY,
                    screenshotPath = screenshotPath,
                    screenshotSkippedSensitive = isOwnApp,
                    requiredPermission = true,
                  )
                )
                saveSessionSnapshot(replayStore, sessionId, task, startedAt, "অনুমতি বাতিল", deniedMsg, steps)
                stopTask(deniedMsg)
                return
              }
            }

            // Show funny Bengali commentary right before performing the action
            val commentary = action.commentBn.ifBlank {
              when (action.type) {
                AgentActionType.SCROLL -> Personality.randomScroll()
                AgentActionType.BACK -> Personality.randomBack()
                else -> "চল, এটা সেরে ফেলি!"
              }
            }
            updateAndOverlay {
              it.copy(
                mode = AgentMode.RUNNING,
                currentAppLabel = snapshot.appLabel,
                statusMessageBn = commentary,
                pendingPermission = null,
                lastActionSummaryBn = "${action.type.wireValue}: ${action.targetLabel}",
              )
            }

            // Perform action!
            val didSucceed = executeAction(action, targetElement, px, py, installedApps)

            // Save replay step
            steps.add(
              ReplayStep(
                stepNumber = step,
                timestampMs = System.currentTimeMillis(),
                actionType = action.type.wireValue,
                targetLabel = action.targetLabel.ifBlank {
                  targetElement?.displayLabel.orEmpty()
                }.ifBlank {
                  action.appName.orEmpty()
                },
                commentBn = commentary,
                appName = snapshot.appLabel,
                normalizedTapX = if (action.type == AgentActionType.TAP || action.type == AgentActionType.TYPE) normX else null,
                normalizedTapY = if (action.type == AgentActionType.TAP || action.type == AgentActionType.TYPE) normY else null,
                screenshotPath = screenshotPath,
                screenshotSkippedSensitive = isOwnApp || snapshot.isSensitiveScreen,
                requiredPermission = askedPermission,
              )
            )
            saveSessionSnapshot(replayStore, sessionId, task, startedAt, "চলছে…", commentary, steps)

            recentHistory.add(
              "Step $step: ${action.type.wireValue} target='${action.targetLabel}' ok=$didSucceed"
            )
            delay(if (action.type == AgentActionType.OPEN_APP) 1500L else 950L)
          }
        }
      }

      // Max 25 steps reached
      val limitMsg = "২৫টা ধাপ শেষ ভাই! নিরাপত্তার জন্য থেমে গেলাম — বাকিটা চাইলে আবার শুরু করো।"
      saveSessionSnapshot(replayStore, sessionId, task, startedAt, "২৫ ধাপ সম্পন্ন", limitMsg, steps)
      updateAndOverlay {
        it.copy(mode = AgentMode.DONE, statusMessageBn = limitMsg)
      }
      delay(2600L)
    } catch (ce: CancellationException) {
      if (steps.isNotEmpty()) {
        saveSessionSnapshot(
          replayStore,
          sessionId,
          task,
          startedAt,
          "থামানো হয়েছে",
          Personality.randomStopped(),
          steps,
        )
      }
      throw ce
    } finally {
      nodeRefsByIndex.clear()
      tapIndicator?.hideImmediately()
      AgentCoordinator.refreshSessions()
      // Auto-dismiss overlay after final Done/Error/Blocked pause
      val finalMode = AgentCoordinator.uiState.value.mode
      if (finalMode == AgentMode.DONE || finalMode == AgentMode.ERROR || finalMode == AgentMode.BLOCKED_APP) {
        updateAndOverlay { it.copy(mode = AgentMode.IDLE, pendingPermission = null, pauseReasonBn = null) }
      }
    }
  }

  private suspend fun awaitUserPermission(pending: PendingPermission): Boolean {
    val deferred = CompletableDeferred<Boolean>()
    permissionDeferred = deferred
    updateAndOverlay {
      it.copy(
        mode = AgentMode.WAITING_PERMISSION,
        pendingPermission = pending,
        statusMessageBn = pending.reasonBn,
      )
    }
    return try {
      deferred.await()
    } finally {
      permissionDeferred = null
      updateAndOverlay { it.copy(pendingPermission = null) }
    }
  }

  private suspend fun awaitUserResume(reasonBn: String): Boolean {
    val deferred = CompletableDeferred<Boolean>()
    userPauseDeferred = deferred
    updateAndOverlay {
      it.copy(
        mode = AgentMode.PAUSED_SENSITIVE_INPUT,
        pauseReasonBn = reasonBn,
        statusMessageBn = reasonBn,
      )
    }
    return try {
      deferred.await()
    } finally {
      userPauseDeferred = null
      updateAndOverlay { it.copy(pauseReasonBn = null) }
    }
  }

  private fun captureSafeSnapshot(taskInsideOurAppAllowed: Boolean): ScreenSnapshot {
    nodeRefsByIndex.clear()
    val metrics = resources.displayMetrics
    val w = metrics.widthPixels.coerceAtLeast(1)
    val h = metrics.heightPixels.coerceAtLeast(1)

    val root = rootInActiveWindow ?: return ScreenSnapshot(
      packageName = "",
      appLabel = "অজানা স্ক্রিন",
      screenWidth = w,
      screenHeight = h,
      elements = emptyList(),
      isBlockedApp = false,
      isSensitiveScreen = false,
      sensitiveReasonBn = null,
    )

    val pkg = root.packageName?.toString().orEmpty()
    val appLabel = resolveAppLabel(pkg)

    // Safety Rule 3: Immediately stop reading tree if active app is blocked!
    if (SafetyGuard.isBlockedPackage(pkg, appLabel)) {
      return ScreenSnapshot(
        packageName = pkg,
        appLabel = appLabel,
        screenWidth = w,
        screenHeight = h,
        elements = emptyList(),
        isBlockedApp = true,
        isSensitiveScreen = true,
        sensitiveReasonBn = "নিরাপদ অঞ্চল! \"$appLabel\" অ্যাপে আমি চোখ বন্ধ করে রাখি — এখানে কোনো কাজ করি না।",
      )
    }

    val collected = mutableListOf<ScreenElement>()
    collectElements(root, collected, w, h)

    val isOwnApp = pkg == packageName
    val sensitiveCheck = if (isOwnApp && taskInsideOurAppAllowed) {
      com.example.safety.SensitiveCheckResult(isSensitive = false)
    } else {
      SafetyGuard.isSensitiveScreen(pkg, appLabel, collected)
    }

    return ScreenSnapshot(
      packageName = pkg,
      appLabel = appLabel,
      screenWidth = w,
      screenHeight = h,
      elements = collected,
      isBlockedApp = false,
      isSensitiveScreen = sensitiveCheck.isSensitive,
      sensitiveReasonBn = sensitiveCheck.reasonBn,
    )
  }

  private fun collectElements(
    node: AccessibilityNodeInfo?,
    out: MutableList<ScreenElement>,
    screenW: Int,
    screenH: Int,
  ) {
    if (node == null || out.size >= 70) return
    val bounds = Rect()
    node.getBoundsInScreen(bounds)
    val visibleOnScreen =
      bounds.width() > 6 && bounds.height() > 6 &&
        bounds.right > 0 && bounds.bottom > 0 &&
        bounds.left < screenW && bounds.top < screenH

    val isSensitiveField = SafetyGuard.isPasswordOrOtpNode(node)
    // Safety Rule 2: NEVER read text inside password/OTP/PIN fields!
    val safeText = if (isSensitiveField) "" else node.text?.toString()?.trim().orEmpty()
    val safeDesc = if (isSensitiveField) "" else node.contentDescription?.toString()?.trim().orEmpty()

    val isInteractive = node.isClickable || node.isEditable || node.isScrollable
    if (visibleOnScreen && (isInteractive || safeText.isNotEmpty() || safeDesc.isNotEmpty() || isSensitiveField)) {
      val idx = out.size
      out.add(
        ScreenElement(
          index = idx,
          text = safeText,
          contentDescription = safeDesc,
          viewId = node.viewIdResourceName.orEmpty(),
          className = node.className?.toString().orEmpty(),
          isClickable = node.isClickable,
          isEditable = node.isEditable,
          isScrollable = node.isScrollable,
          isPassword = node.isPassword,
          isSensitiveField = isSensitiveField,
          left = bounds.left.coerceIn(0, screenW),
          top = bounds.top.coerceIn(0, screenH),
          right = bounds.right.coerceIn(0, screenW),
          bottom = bounds.bottom.coerceIn(0, screenH),
        )
      )
      nodeRefsByIndex[idx] = node
    }

    for (i in 0 until node.childCount) {
      if (out.size >= 70) break
      collectElements(node.getChild(i), out, screenW, screenH)
    }
  }

  private suspend fun captureScreenshotJpeg(): ByteArray? {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return null

    overlayController?.setTemporarilyHidden(true)
    tapIndicator?.hideImmediately()
    delay(110L)

    val bitmap = try {
      suspendCancellableCoroutine<Bitmap?> { cont ->
        takeScreenshot(
          Display.DEFAULT_DISPLAY,
          mainExecutor,
          object : TakeScreenshotCallback {
            override fun onSuccess(screenshot: ScreenshotResult) {
              val hwBitmap = Bitmap.wrapHardwareBuffer(
                screenshot.hardwareBuffer,
                screenshot.colorSpace,
              )
              val swBitmap = hwBitmap?.copy(Bitmap.Config.ARGB_8888, false)
              screenshot.hardwareBuffer.close()
              hwBitmap?.recycle()
              if (cont.isActive) cont.resume(swBitmap)
            }

            override fun onFailure(errorCode: Int) {
              if (cont.isActive) cont.resume(null)
            }
          },
        )
      }
    } finally {
      overlayController?.setTemporarilyHidden(false)
    }

    if (bitmap == null) return null

    return withContext(Dispatchers.Default) {
      runCatching {
        val targetWidth = 540
        val scale = if (bitmap.width > targetWidth) targetWidth.toFloat() / bitmap.width else 1f
        val scaled = if (scale < 1f) {
          Bitmap.createScaledBitmap(
            bitmap,
            (bitmap.width * scale).toInt().coerceAtLeast(1),
            (bitmap.height * scale).toInt().coerceAtLeast(1),
            true,
          )
        } else {
          bitmap
        }
        val stream = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, 68, stream)
        if (scaled !== bitmap) scaled.recycle()
        bitmap.recycle()
        stream.toByteArray()
      }.getOrNull()
    }
  }

  private data class ResolvedCoords(
    val px: Float?,
    val py: Float?,
    val normX: Float?,
    val normY: Float?,
  )

  private fun resolveCoordinates(
    action: AgentAction,
    targetElement: ScreenElement?,
    screenW: Int,
    screenH: Int,
  ): ResolvedCoords {
    if (targetElement != null) {
      val cx = targetElement.centerX.toFloat()
      val cy = targetElement.centerY.toFloat()
      return ResolvedCoords(
        px = cx,
        py = cy,
        normX = (cx / screenW).coerceIn(0f, 1f),
        normY = (cy / screenH).coerceIn(0f, 1f),
      )
    }
    if (action.normalizedX != null && action.normalizedY != null) {
      return ResolvedCoords(
        px = action.normalizedX * screenW,
        py = action.normalizedY * screenH,
        normX = action.normalizedX,
        normY = action.normalizedY,
      )
    }
    return ResolvedCoords(null, null, null, null)
  }

  private suspend fun executeAction(
    action: AgentAction,
    targetElement: ScreenElement?,
    px: Float?,
    py: Float?,
    installedApps: List<InstalledAppSummary>,
  ): Boolean {
    return when (action.type) {
      AgentActionType.OPEN_APP -> launchAppSafely(action, installedApps)
      AgentActionType.TAP -> {
        if (px != null && py != null) {
          tapIndicator?.showTapAt(px, py)
          delay(140L)
          performTapGesture(px, py)
        } else {
          false
        }
      }
      AgentActionType.TYPE -> {
        val text = action.textToType.orEmpty()
        if (text.isEmpty()) return false
        val node = targetElement?.let { nodeRefsByIndex[it.index] }
        if (node != null && SafetyGuard.isPasswordOrOtpNode(node)) return false
        if (px != null && py != null) {
          tapIndicator?.showTapAt(px, py)
          delay(120L)
          performTapGesture(px, py)
          delay(180L)
        }
        val targetNode = node ?: rootInActiveWindow?.findFocus(AccessibilityNodeInfo.FOCUS_INPUT)
        if (targetNode != null && !SafetyGuard.isPasswordOrOtpNode(targetNode)) {
          val args = Bundle().apply {
            putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, text)
          }
          targetNode.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args)
        } else {
          false
        }
      }
      AgentActionType.SCROLL -> performScrollGesture(action.scrollDirection ?: "down")
      AgentActionType.BACK -> performGlobalAction(GLOBAL_ACTION_BACK)
      AgentActionType.DONE, AgentActionType.PAUSE_FOR_USER -> true
    }
  }

  private fun launchAppSafely(
    action: AgentAction,
    installedApps: List<InstalledAppSummary>,
  ): Boolean {
    val desiredPkg = action.packageName?.trim().orEmpty()
    val desiredName = action.appName?.trim().orEmpty()

    val resolvedPkg = when {
      desiredPkg.isNotEmpty() -> desiredPkg
      desiredName.isNotEmpty() -> installedApps.firstOrNull {
        it.label.contains(desiredName, ignoreCase = true) ||
          it.packageName.contains(desiredName, ignoreCase = true)
      }?.packageName.orEmpty()
      else -> ""
    }
    if (resolvedPkg.isEmpty()) return false
    if (SafetyGuard.isBlockedPackage(resolvedPkg, resolveAppLabel(resolvedPkg))) return false

    val launchIntent = packageManager.getLaunchIntentForPackage(resolvedPkg) ?: return false
    launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    return runCatching {
      startActivity(launchIntent)
      true
    }.getOrDefault(false)
  }

  private suspend fun performTapGesture(x: Float, y: Float): Boolean =
    suspendCancellableCoroutine { cont ->
      val path = Path().apply { moveTo(x, y) }
      val stroke = GestureDescription.StrokeDescription(path, 0L, 90L)
      val gesture = GestureDescription.Builder().addStroke(stroke).build()
      val dispatched = dispatchGesture(
        gesture,
        object : GestureResultCallback() {
          override fun onCompleted(gestureDescription: GestureDescription?) {
            if (cont.isActive) cont.resume(true)
          }

          override fun onCancelled(gestureDescription: GestureDescription?) {
            if (cont.isActive) cont.resume(false)
          }
        },
        null,
      )
      if (!dispatched && cont.isActive) cont.resume(false)
    }

  private suspend fun performScrollGesture(direction: String): Boolean {
    val m = resources.displayMetrics
    val w = m.widthPixels.toFloat()
    val h = m.heightPixels.toFloat()
    val (sx, sy, ex, ey) = when (direction.lowercase()) {
      "up" -> floatArrayOf(w * 0.5f, h * 0.30f, w * 0.5f, h * 0.78f)
      "left" -> floatArrayOf(w * 0.80f, h * 0.52f, w * 0.20f, h * 0.52f)
      "right" -> floatArrayOf(w * 0.20f, h * 0.52f, w * 0.80f, h * 0.52f)
      else -> floatArrayOf(w * 0.5f, h * 0.76f, w * 0.5f, h * 0.28f) // down
    }
    return suspendCancellableCoroutine { cont ->
      val path = Path().apply {
        moveTo(sx, sy)
        lineTo(ex, ey)
      }
      val stroke = GestureDescription.StrokeDescription(path, 0L, 380L)
      val gesture = GestureDescription.Builder().addStroke(stroke).build()
      val dispatched = dispatchGesture(
        gesture,
        object : GestureResultCallback() {
          override fun onCompleted(gestureDescription: GestureDescription?) {
            if (cont.isActive) cont.resume(true)
          }

          override fun onCancelled(gestureDescription: GestureDescription?) {
            if (cont.isActive) cont.resume(false)
          }
        },
        null,
      )
      if (!dispatched && cont.isActive) cont.resume(false)
    }
  }

  private fun loadNonBlockedInstalledApps(): List<InstalledAppSummary> {
    val intent = Intent(Intent.ACTION_MAIN).apply { addCategory(Intent.CATEGORY_LAUNCHER) }
    val resolved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      packageManager.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0))
    } else {
      @Suppress("DEPRECATION")
      packageManager.queryIntentActivities(intent, 0)
    }
    return resolved.mapNotNull { info ->
      val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
      val label = info.loadLabel(packageManager)?.toString().orEmpty().ifBlank { pkg }
      if (pkg == packageName || SafetyGuard.isBlockedPackage(pkg, label)) return@mapNotNull null
      InstalledAppSummary(packageName = pkg, label = label)
    }.distinctBy { it.packageName }.sortedBy { it.label.lowercase() }
  }

  private fun resolveAppLabel(pkg: String): String {
    if (pkg.isBlank()) return "হোম স্ক্রিন"
    return runCatching {
      val appInfo = packageManager.getApplicationInfo(pkg, 0)
      packageManager.getApplicationLabel(appInfo).toString()
    }.getOrDefault(pkg)
  }

  private fun saveSessionSnapshot(
    replayStore: com.example.data.ReplayStore,
    sessionId: String,
    task: String,
    startedAtMs: Long,
    statusLabelBn: String,
    finalCommentBn: String,
    steps: List<ReplayStep>,
  ) {
    replayStore.saveSession(
      ReplaySession(
        sessionId = sessionId,
        task = task,
        startedAtMs = startedAtMs,
        endedAtMs = System.currentTimeMillis(),
        statusLabelBn = statusLabelBn,
        finalCommentBn = finalCommentBn,
        steps = steps.toList(),
      )
    )
    AgentCoordinator.refreshSessions()
  }

  private fun updateAndOverlay(transform: (com.example.data.AgentUiState) -> com.example.data.AgentUiState) {
    AgentCoordinator.updateState(transform)
    overlayController?.update(AgentCoordinator.uiState.value)
  }

  companion object {
    private const val MAX_STEPS = 25
  }
}
