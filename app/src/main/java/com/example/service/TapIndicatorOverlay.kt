package com.example.service

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PixelFormat
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.view.animation.DecelerateInterpolator

/**
 * Full-screen non-touchable transparent overlay that renders an animated red circle
 * at the exact coordinates where Virtual Man taps on screen.
 */
class TapIndicatorOverlay(private val context: Context) {

  private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
  private val mainHandler = Handler(Looper.getMainLooper())
  private var indicatorView: TapCircleView? = null
  private val hideRunnable = Runnable { removeView() }

  fun showTapAt(screenX: Float, screenY: Float) {
    if (!Settings.canDrawOverlays(context)) return
    mainHandler.post {
      mainHandler.removeCallbacks(hideRunnable)
      val view = indicatorView ?: TapCircleView(context).also { newView ->
        val params = WindowManager.LayoutParams(
          WindowManager.LayoutParams.MATCH_PARENT,
          WindowManager.LayoutParams.MATCH_PARENT,
          WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
          WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
          PixelFormat.TRANSLUCENT,
        ).apply {
          gravity = Gravity.TOP or Gravity.START
        }
        runCatching {
          windowManager.addView(newView, params)
          indicatorView = newView
        }
      }
      view.visibility = View.VISIBLE
      view.triggerTap(screenX, screenY)
      mainHandler.postDelayed(hideRunnable, 950L)
    }
  }

  fun hideImmediately() {
    mainHandler.post {
      mainHandler.removeCallbacks(hideRunnable)
      indicatorView?.visibility = View.INVISIBLE
    }
  }

  fun destroy() {
    mainHandler.post {
      mainHandler.removeCallbacks(hideRunnable)
      removeView()
    }
  }

  private fun removeView() {
    indicatorView?.let { view ->
      runCatching { windowManager.removeView(view) }
    }
    indicatorView = null
  }

  private class TapCircleView(context: Context) : View(context) {
    private val density = context.resources.displayMetrics.density
    private var tapX = -1f
    private var tapY = -1f
    private var progress = 0f
    private var animator: ValueAnimator? = null

    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#4DE53935")
      style = Paint.Style.FILL
    }
    private val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#FFE53935")
      style = Paint.Style.STROKE
      strokeWidth = 4f * density
    }
    private val ripplePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#FFE53935")
      style = Paint.Style.STROKE
      strokeWidth = 2.5f * density
    }
    private val centerDotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.WHITE
      style = Paint.Style.FILL
    }

    fun triggerTap(x: Float, y: Float) {
      tapX = x
      tapY = y
      animator?.cancel()
      animator = ValueAnimator.ofFloat(0f, 1f).apply {
        duration = 850L
        interpolator = DecelerateInterpolator()
        addUpdateListener { anim ->
          progress = anim.animatedValue as Float
          invalidate()
        }
        start()
      }
    }

    override fun onDraw(canvas: Canvas) {
      super.onDraw(canvas)
      if (tapX < 0f || tapY < 0f) return

      val location = IntArray(2)
      getLocationOnScreen(location)
      val drawX = tapX - location[0]
      val drawY = tapY - location[1]

      val baseRadius = 22f * density
      val rippleRadius = (18f + 34f * progress) * density
      val fadeAlpha = ((1f - progress * 0.85f).coerceIn(0f, 1f) * 255).toInt()

      ripplePaint.alpha = ((1f - progress).coerceIn(0f, 1f) * 220).toInt()
      canvas.drawCircle(drawX, drawY, rippleRadius, ripplePaint)

      fillPaint.alpha = (fadeAlpha * 0.35f).toInt()
      canvas.drawCircle(drawX, drawY, baseRadius, fillPaint)

      ringPaint.alpha = fadeAlpha
      canvas.drawCircle(drawX, drawY, baseRadius, ringPaint)

      centerDotPaint.alpha = fadeAlpha
      canvas.drawCircle(drawX, drawY, 4.5f * density, centerDotPaint)
    }
  }
}
