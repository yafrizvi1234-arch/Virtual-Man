package com.example.service

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import com.example.data.AgentMode
import com.example.data.AgentUiState

/**
 * Floating draggable status overlay showing what Virtual Man is doing in casual Bengali,
 * with an always-visible red Stop button and inline Permission / OTP-Pause controls.
 */
class AgentOverlayController(
  private val context: Context,
  private val onStopClicked: () -> Unit,
  private val onAllowClicked: () -> Unit,
  private val onDenyClicked: () -> Unit,
  private val onResumeClicked: () -> Unit,
) {

  private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
  private val mainHandler = Handler(Looper.getMainLooper())
  private var rootView: LinearLayout? = null
  private var layoutParams: WindowManager.LayoutParams? = null

  private var stepBadgeView: TextView? = null
  private var titleView: TextView? = null
  private var messageView: TextView? = null
  private var actionButtonsRow: LinearLayout? = null
  private var allowBtn: Button? = null
  private var denyBtn: Button? = null
  private var resumeBtn: Button? = null

  private val density = context.resources.displayMetrics.density
  private fun dp(value: Int): Int = (value * density).toInt()

  fun update(state: AgentUiState) {
    if (!Settings.canDrawOverlays(context)) return
    mainHandler.post {
      if (state.mode == AgentMode.IDLE) {
        removeView()
        return@post
      }
      ensureViewAdded()
      val badge = stepBadgeView ?: return@post
      val title = titleView ?: return@post
      val msg = messageView ?: return@post
      val btnRow = actionButtonsRow ?: return@post
      val allow = allowBtn ?: return@post
      val deny = denyBtn ?: return@post
      val resume = resumeBtn ?: return@post

      badge.text = "${state.stepNumber}/${state.maxSteps}"
      msg.text = state.statusMessageBn

      when (state.mode) {
        AgentMode.WAITING_PERMISSION -> {
          title.text = "Virtual Man • অনুমতি দরকার!"
          badge.background = roundedRect("#F59E0B", 10)
          btnRow.visibility = View.VISIBLE
          allow.visibility = View.VISIBLE
          deny.visibility = View.VISIBLE
          resume.visibility = View.GONE
        }
        AgentMode.PAUSED_SENSITIVE_INPUT -> {
          title.text = "Virtual Man • পজ (তোর পালা!)"
          badge.background = roundedRect("#F59E0B", 10)
          btnRow.visibility = View.VISIBLE
          allow.visibility = View.GONE
          deny.visibility = View.GONE
          resume.visibility = View.VISIBLE
        }
        AgentMode.BLOCKED_APP -> {
          title.text = "Virtual Man • নিরাপদ অঞ্চল!"
          badge.background = roundedRect("#E53935", 10)
          btnRow.visibility = View.GONE
        }
        AgentMode.DONE -> {
          title.text = "Virtual Man • কাজ শেষ!"
          badge.background = roundedRect("#14B8A6", 10)
          btnRow.visibility = View.GONE
        }
        AgentMode.ERROR -> {
          title.text = "Virtual Man • একটু ঝামেলা!"
          badge.background = roundedRect("#E53935", 10)
          btnRow.visibility = View.GONE
        }
        else -> {
          title.text = "Virtual Man • কাজ চলছে"
          badge.background = roundedRect("#00897B", 10)
          btnRow.visibility = View.GONE
        }
      }
      rootView?.visibility = View.VISIBLE
    }
  }

  fun setTemporarilyHidden(hidden: Boolean) {
    mainHandler.post {
      val view = rootView ?: return@post
      val lp = layoutParams
      if (lp != null) {
        if (hidden) {
          lp.flags = lp.flags or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
        } else {
          lp.flags = lp.flags and WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE.inv()
        }
        runCatching { windowManager.updateViewLayout(view, lp) }
      }
      view.visibility = if (hidden) View.GONE else View.VISIBLE
    }
  }

  fun destroy() {
    mainHandler.post { removeView() }
  }

  @SuppressLint("ClickableViewAccessibility")
  private fun ensureViewAdded() {
    if (rootView != null) return

    val container = LinearLayout(context).apply {
      orientation = LinearLayout.VERTICAL
      background = roundedRect("#F0132229", 18, strokeColor = "#4D14B8A6", strokeWidthDp = 1)
      setPadding(dp(12), dp(10), dp(12), dp(10))
      elevation = dp(10).toFloat()
    }

    // Header row: title + step badge + ALWAYS-VISIBLE STOP BUTTON
    val headerRow = LinearLayout(context).apply {
      orientation = LinearLayout.HORIZONTAL
      gravity = Gravity.CENTER_VERTICAL
    }

    val leftCol = LinearLayout(context).apply {
      orientation = LinearLayout.VERTICAL
      layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
    }

    val titleLine = LinearLayout(context).apply {
      orientation = LinearLayout.HORIZONTAL
      gravity = Gravity.CENTER_VERTICAL
    }

    val dot = View(context).apply {
      layoutParams = LinearLayout.LayoutParams(dp(9), dp(9)).apply { marginEnd = dp(6) }
      background = roundedRect("#14B8A6", 5)
    }

    val titleTv = TextView(context).apply {
      text = "Virtual Man"
      setTextColor(Color.WHITE)
      setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
      typeface = Typeface.DEFAULT_BOLD
      maxLines = 1
      ellipsize = TextUtils.TruncateAt.END
    }
    titleView = titleTv

    val badgeTv = TextView(context).apply {
      text = "0/25"
      setTextColor(Color.WHITE)
      setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
      typeface = Typeface.DEFAULT_BOLD
      setPadding(dp(7), dp(2), dp(7), dp(2))
      background = roundedRect("#00897B", 10)
      layoutParams = LinearLayout.LayoutParams(
        LinearLayout.LayoutParams.WRAP_CONTENT,
        LinearLayout.LayoutParams.WRAP_CONTENT,
      ).apply { marginStart = dp(6) }
    }
    stepBadgeView = badgeTv

    titleLine.addView(dot)
    titleLine.addView(titleTv)
    titleLine.addView(badgeTv)

    val msgTv = TextView(context).apply {
      text = "রেডি বস!"
      setTextColor(Color.parseColor("#E2F2F0"))
      setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
      maxLines = 3
      ellipsize = TextUtils.TruncateAt.END
      setPadding(0, dp(4), dp(8), 0)
    }
    messageView = msgTv

    leftCol.addView(titleLine)
    leftCol.addView(msgTv)

    val stopButton = Button(context).apply {
      text = "থামান"
      isAllCaps = false
      setTextColor(Color.WHITE)
      setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
      typeface = Typeface.DEFAULT_BOLD
      background = roundedRect("#E53935", 12)
      minHeight = dp(48)
      minimumHeight = dp(48)
      minWidth = dp(76)
      minimumWidth = dp(76)
      setPadding(dp(12), dp(6), dp(12), dp(6))
      contentDescription = "থামান"
      setOnClickListener { onStopClicked() }
    }

    headerRow.addView(leftCol)
    headerRow.addView(stopButton)
    container.addView(headerRow)

    // Action row for permission / resume
    val btnRow = LinearLayout(context).apply {
      orientation = LinearLayout.HORIZONTAL
      gravity = Gravity.END
      visibility = View.GONE
      setPadding(0, dp(8), 0, 0)
    }
    actionButtonsRow = btnRow

    val allowButton = Button(context).apply {
      text = "হ্যাঁ, করো"
      isAllCaps = false
      setTextColor(Color.WHITE)
      setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
      typeface = Typeface.DEFAULT_BOLD
      background = roundedRect("#00897B", 12)
      minHeight = dp(48)
      minimumHeight = dp(48)
      setPadding(dp(14), dp(6), dp(14), dp(6))
      layoutParams = LinearLayout.LayoutParams(
        0,
        LinearLayout.LayoutParams.WRAP_CONTENT,
        1f,
      ).apply { marginEnd = dp(8) }
      setOnClickListener { onAllowClicked() }
    }
    allowBtn = allowButton

    val denyButton = Button(context).apply {
      text = "না, থামাও"
      isAllCaps = false
      setTextColor(Color.WHITE)
      setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
      typeface = Typeface.DEFAULT_BOLD
      background = roundedRect("#455A64", 12)
      minHeight = dp(48)
      minimumHeight = dp(48)
      setPadding(dp(14), dp(6), dp(14), dp(6))
      layoutParams = LinearLayout.LayoutParams(
        0,
        LinearLayout.LayoutParams.WRAP_CONTENT,
        1f,
      )
      setOnClickListener { onDenyClicked() }
    }
    denyBtn = denyButton

    val resumeButton = Button(context).apply {
      text = "আমি দিয়েছি, এগিয়ে যাও"
      isAllCaps = false
      setTextColor(Color.WHITE)
      setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
      typeface = Typeface.DEFAULT_BOLD
      background = roundedRect("#00897B", 12)
      minHeight = dp(48)
      minimumHeight = dp(48)
      visibility = View.GONE
      setPadding(dp(14), dp(6), dp(14), dp(6))
      layoutParams = LinearLayout.LayoutParams(
        LinearLayout.LayoutParams.MATCH_PARENT,
        LinearLayout.LayoutParams.WRAP_CONTENT,
      )
      setOnClickListener { onResumeClicked() }
    }
    resumeBtn = resumeButton

    btnRow.addView(allowButton)
    btnRow.addView(denyButton)
    btnRow.addView(resumeButton)
    container.addView(btnRow)

    val screenWidth = context.resources.displayMetrics.widthPixels
    val params = WindowManager.LayoutParams(
      (screenWidth - dp(24)).coerceAtMost(dp(420)),
      WindowManager.LayoutParams.WRAP_CONTENT,
      WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
      WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
        WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
        WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON,
      PixelFormat.TRANSLUCENT,
    ).apply {
      gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
      y = dp(40)
    }

    // Allow vertical dragging so the overlay never blocks content the user wants to inspect
    var initialY = 0
    var touchStartY = 0f
    headerRow.setOnTouchListener { _, event ->
      when (event.actionMasked) {
        MotionEvent.ACTION_DOWN -> {
          initialY = params.y
          touchStartY = event.rawY
          true
        }
        MotionEvent.ACTION_MOVE -> {
          val deltaY = (event.rawY - touchStartY).toInt()
          params.y = (initialY + deltaY).coerceAtLeast(dp(16))
          runCatching { windowManager.updateViewLayout(container, params) }
          true
        }
        else -> false
      }
    }

    runCatching {
      windowManager.addView(container, params)
      rootView = container
      layoutParams = params
    }
  }

  private fun removeView() {
    rootView?.let { view ->
      runCatching { windowManager.removeView(view) }
    }
    rootView = null
    layoutParams = null
  }

  private fun roundedRect(
    hexColor: String,
    cornerRadiusDp: Int,
    strokeColor: String? = null,
    strokeWidthDp: Int = 0,
  ): GradientDrawable = GradientDrawable().apply {
    shape = GradientDrawable.RECTANGLE
    cornerRadius = dp(cornerRadiusDp).toFloat()
    setColor(Color.parseColor(hexColor))
    if (strokeColor != null && strokeWidthDp > 0) {
      setStroke(dp(strokeWidthDp), Color.parseColor(strokeColor))
    }
  }
}
