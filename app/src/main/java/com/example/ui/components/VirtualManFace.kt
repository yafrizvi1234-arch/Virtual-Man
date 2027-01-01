package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.example.data.FaceEmotion
import kotlinx.coroutines.delay

/**
 * Expressive animated Virtual Man face drawn on Compose Canvas.
 * Blinks naturally, moves mouth while speaking, and shifts eyes/brows/mouth across
 * HAPPY, SAD, SURPRISED, ANGRY, and NEUTRAL emotions.
 */
@Composable
fun VirtualManFace(
  emotion: FaceEmotion,
  isSpeaking: Boolean,
  isSleepy: Boolean = false,
  isListening: Boolean = false,
  isThinking: Boolean = false,
  modifier: Modifier = Modifier,
) {
  // Natural blinking loop + curious idle gaze drift
  var eyeOpen by remember { mutableFloatStateOf(1f) }
  var gazeX by remember { mutableFloatStateOf(0f) }
  LaunchedEffect(Unit) {
    while (true) {
      delay((2600L..4400L).random())
      // Blink close
      for (step in listOf(0.55f, 0.12f, 0.04f)) {
        eyeOpen = step
        delay(26L)
      }
      delay(45L)
      // Blink open
      for (step in listOf(0.25f, 0.7f, 1f)) {
        eyeOpen = step
        delay(28L)
      }
    }
  }
  LaunchedEffect(isSpeaking, isListening, isThinking) {
    if (isSpeaking || isListening) {
      gazeX = 0f
    } else if (isThinking) {
      gazeX = 0.35f
    } else {
      while (true) {
        delay((1800L..3400L).random())
        gazeX = listOf(-0.45f, 0f, 0.45f, 0f).random()
      }
    }
  }

  val infinite = rememberInfiniteTransition(label = "face_motion")
  val mouthWave by infinite.animateFloat(
    initialValue = 0f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 190, easing = FastOutSlowInEasing),
      repeatMode = RepeatMode.Reverse,
    ),
    label = "mouth_wave",
  )
  val floatOffset by infinite.animateFloat(
    initialValue = -4f,
    targetValue = 4f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
      repeatMode = RepeatMode.Reverse,
    ),
    label = "idle_float",
  )

  val accentGlow by animateColorAsState(
    targetValue = when (emotion) {
      FaceEmotion.HAPPY -> Color(0xFF2DD4BF)
      FaceEmotion.SAD -> Color(0xFF60A5FA)
      FaceEmotion.SURPRISED -> Color(0xFFFBBF24)
      FaceEmotion.ANGRY -> Color(0xFFEF5350)
      FaceEmotion.NEUTRAL -> Color(0xFF4FD1C5)
    },
    animationSpec = tween(350),
    label = "accent_glow",
  )

  val cheekColor by animateColorAsState(
    targetValue = when (emotion) {
      FaceEmotion.HAPPY -> Color(0x66FF8A80)
      FaceEmotion.ANGRY -> Color(0x88E53935)
      FaceEmotion.SURPRISED -> Color(0x44FBBF24)
      FaceEmotion.SAD -> Color(0x3364B5F6)
      FaceEmotion.NEUTRAL -> Color(0x334FD1C5)
    },
    animationSpec = tween(350),
    label = "cheek_color",
  )

  Canvas(modifier = modifier.size(156.dp)) {
    val w = size.width
    val h = size.height
    val cx = w / 2f
    val cy = h / 2f + floatOffset

    // Soft ambient halo behind head (+ pulsing teal ring while listening via mic!)
    if (isListening) {
      drawCircle(
        color = Color(0xFFEF5350).copy(alpha = 0.25f + 0.35f * mouthWave),
        radius = w * (0.43f + 0.06f * mouthWave),
        center = Offset(cx, cy),
        style = Stroke(width = w * 0.025f),
      )
    }
    drawCircle(
      brush = Brush.radialGradient(
        colors = listOf(accentGlow.copy(alpha = 0.28f), Color.Transparent),
        center = Offset(cx, cy),
        radius = w * 0.50f,
      ),
      radius = w * 0.50f,
      center = Offset(cx, cy),
    )

    // Side ear headphones / pods
    val podW = w * 0.085f
    val podH = h * 0.22f
    drawRoundRect(
      color = Color(0xFF0B5C55),
      topLeft = Offset(cx - w * 0.42f, cy - podH / 2f),
      size = Size(podW, podH),
      cornerRadius = CornerRadius(podW / 2f, podW / 2f),
    )
    drawRoundRect(
      color = Color(0xFF0B5C55),
      topLeft = Offset(cx + w * 0.42f - podW, cy - podH / 2f),
      size = Size(podW, podH),
      cornerRadius = CornerRadius(podW / 2f, podW / 2f),
    )

    // Little antenna on top
    drawLine(
      color = Color(0xFF0B5C55),
      start = Offset(cx, cy - h * 0.34f),
      end = Offset(cx, cy - h * 0.43f),
      strokeWidth = w * 0.03f,
      cap = StrokeCap.Round,
    )
    drawCircle(
      color = if (isSpeaking) Color(0xFFE53935) else accentGlow,
      radius = w * 0.042f,
      center = Offset(cx, cy - h * 0.44f),
    )

    // Head outer shell (smooth ivory-mint rounded squircle)
    val headW = w * 0.74f
    val headH = h * 0.66f
    val headLeft = cx - headW / 2f
    val headTop = cy - headH / 2f
    drawRoundRect(
      brush = Brush.verticalGradient(
        colors = listOf(Color(0xFFFAFFFE), Color(0xFFE2F1EF)),
        startY = headTop,
        endY = headTop + headH,
      ),
      topLeft = Offset(headLeft, headTop),
      size = Size(headW, headH),
      cornerRadius = CornerRadius(w * 0.22f, w * 0.22f),
    )
    drawRoundRect(
      color = accentGlow.copy(alpha = 0.55f),
      topLeft = Offset(headLeft, headTop),
      size = Size(headW, headH),
      cornerRadius = CornerRadius(w * 0.22f, w * 0.22f),
      style = Stroke(width = w * 0.02f),
    )

    // Inner dark visor screen
    val visorW = headW * 0.80f
    val visorH = headH * 0.68f
    val visorLeft = cx - visorW / 2f
    val visorTop = cy - visorH * 0.48f
    drawRoundRect(
      color = Color(0xFF0F2026),
      topLeft = Offset(visorLeft, visorTop),
      size = Size(visorW, visorH),
      cornerRadius = CornerRadius(w * 0.14f, w * 0.14f),
    )

    // Soft glass highlight on visor
    drawRoundRect(
      color = Color.White.copy(alpha = 0.07f),
      topLeft = Offset(visorLeft + visorW * 0.08f, visorTop + visorH * 0.06f),
      size = Size(visorW * 0.45f, visorH * 0.16f),
      cornerRadius = CornerRadius(w * 0.06f, w * 0.06f),
    )

    // Cheeks
    val cheekY = cy + h * 0.03f
    drawCircle(cheekColor, radius = w * 0.055f, center = Offset(cx - w * 0.18f, cheekY))
    drawCircle(cheekColor, radius = w * 0.055f, center = Offset(cx + w * 0.18f, cheekY))

    val eyeY = cy - h * 0.05f - if (isThinking) h * 0.03f else 0f
    val gazeOffset = gazeX * w * 0.03f
    val leftEyeX = cx - w * 0.115f + gazeOffset
    val rightEyeX = cx + w * 0.115f + gazeOffset
    val eyeRadius = w * 0.048f

    // Eyebrows based on emotion
    val browStroke = Stroke(width = w * 0.026f, cap = StrokeCap.Round)
    when (emotion) {
      FaceEmotion.ANGRY -> {
        drawLine(
          color = accentGlow,
          start = Offset(leftEyeX - eyeRadius * 1.2f, eyeY - eyeRadius * 2.2f),
          end = Offset(leftEyeX + eyeRadius * 1.1f, eyeY - eyeRadius * 1.3f),
          strokeWidth = w * 0.028f,
          cap = StrokeCap.Round,
        )
        drawLine(
          color = accentGlow,
          start = Offset(rightEyeX + eyeRadius * 1.2f, eyeY - eyeRadius * 2.2f),
          end = Offset(rightEyeX - eyeRadius * 1.1f, eyeY - eyeRadius * 1.3f),
          strokeWidth = w * 0.028f,
          cap = StrokeCap.Round,
        )
      }
      FaceEmotion.SAD -> {
        drawLine(
          color = accentGlow,
          start = Offset(leftEyeX - eyeRadius * 1.1f, eyeY - eyeRadius * 1.3f),
          end = Offset(leftEyeX + eyeRadius * 1.1f, eyeY - eyeRadius * 2.1f),
          strokeWidth = w * 0.024f,
          cap = StrokeCap.Round,
        )
        drawLine(
          color = accentGlow,
          start = Offset(rightEyeX + eyeRadius * 1.1f, eyeY - eyeRadius * 1.3f),
          end = Offset(rightEyeX - eyeRadius * 1.1f, eyeY - eyeRadius * 2.1f),
          strokeWidth = w * 0.024f,
          cap = StrokeCap.Round,
        )
      }
      FaceEmotion.SURPRISED -> {
        drawArc(
          color = accentGlow,
          startAngle = 200f,
          sweepAngle = 140f,
          useCenter = false,
          topLeft = Offset(leftEyeX - eyeRadius, eyeY - eyeRadius * 2.8f),
          size = Size(eyeRadius * 2f, eyeRadius * 1.1f),
          style = browStroke,
        )
        drawArc(
          color = accentGlow,
          startAngle = 200f,
          sweepAngle = 140f,
          useCenter = false,
          topLeft = Offset(rightEyeX - eyeRadius, eyeY - eyeRadius * 2.8f),
          size = Size(eyeRadius * 2f, eyeRadius * 1.1f),
          style = browStroke,
        )
      }
      else -> Unit
    }

    // Eyes with blinking
    val closed = eyeOpen < 0.2f
    if (closed) {
      drawLine(
        color = accentGlow,
        start = Offset(leftEyeX - eyeRadius, eyeY),
        end = Offset(leftEyeX + eyeRadius, eyeY),
        strokeWidth = w * 0.026f,
        cap = StrokeCap.Round,
      )
      drawLine(
        color = accentGlow,
        start = Offset(rightEyeX - eyeRadius, eyeY),
        end = Offset(rightEyeX + eyeRadius, eyeY),
        strokeWidth = w * 0.026f,
        cap = StrokeCap.Round,
      )
    } else if (emotion == FaceEmotion.HAPPY) {
      // Bright upward joyful arc eyes
      val arcStyle = Stroke(width = w * 0.030f, cap = StrokeCap.Round)
      drawArc(
        color = accentGlow,
        startAngle = 195f,
        sweepAngle = 150f,
        useCenter = false,
        topLeft = Offset(leftEyeX - eyeRadius * 1.1f, eyeY - eyeRadius * 0.9f),
        size = Size(eyeRadius * 2.2f, eyeRadius * 1.9f * eyeOpen),
        style = arcStyle,
      )
      drawArc(
        color = accentGlow,
        startAngle = 195f,
        sweepAngle = 150f,
        useCenter = false,
        topLeft = Offset(rightEyeX - eyeRadius * 1.1f, eyeY - eyeRadius * 0.9f),
        size = Size(eyeRadius * 2.2f, eyeRadius * 1.9f * eyeOpen),
        style = arcStyle,
      )
    } else {
      val radiusScale = if (emotion == FaceEmotion.SURPRISED) 1.25f else 1f
      val sleepyFactor = if (isSleepy && emotion == FaceEmotion.NEUTRAL && !isListening && !isSpeaking) 0.45f else 1f
      val eh = (eyeRadius * 2f * radiusScale * eyeOpen * sleepyFactor).coerceAtLeast(3f)
      val ew = eyeRadius * 1.8f * radiusScale
      val eyeDropY = if (sleepyFactor < 1f) eyeRadius * 0.25f else 0f
      drawRoundRect(
        color = accentGlow,
        topLeft = Offset(leftEyeX - ew / 2f, eyeY - eh / 2f + eyeDropY),
        size = Size(ew, eh),
        cornerRadius = CornerRadius(ew / 2f, ew / 2f),
      )
      drawRoundRect(
        color = accentGlow,
        topLeft = Offset(rightEyeX - ew / 2f, eyeY - eh / 2f + eyeDropY),
        size = Size(ew, eh),
        cornerRadius = CornerRadius(ew / 2f, ew / 2f),
      )
      // Tiny sparkle glint inside eyes
      if (sleepyFactor >= 1f) {
        drawCircle(Color.White.copy(alpha = 0.8f), radius = w * 0.015f, center = Offset(leftEyeX - ew * 0.16f, eyeY - eh * 0.16f))
        drawCircle(Color.White.copy(alpha = 0.8f), radius = w * 0.015f, center = Offset(rightEyeX - ew * 0.16f, eyeY - eh * 0.16f))
      }
    }

    // Floating sleepy dots when drowsy at night / early morning
    if (isSleepy && emotion == FaceEmotion.NEUTRAL && !isSpeaking && !isListening) {
      val drift = mouthWave * h * 0.03f
      drawCircle(Color(0x9990CAF9), radius = w * 0.018f, center = Offset(cx + w * 0.25f, cy - h * 0.26f - drift))
      drawCircle(Color(0xCC90CAF9), radius = w * 0.026f, center = Offset(cx + w * 0.31f, cy - h * 0.33f - drift))
      drawCircle(Color(0xFF90CAF9), radius = w * 0.032f, center = Offset(cx + w * 0.36f, cy - h * 0.41f - drift))
    }

    // Teardrop when sad
    if (emotion == FaceEmotion.SAD) {
      val dropPath = Path().apply {
        val dx = rightEyeX + eyeRadius * 0.7f
        val dy = eyeY + eyeRadius * 0.9f + floatOffset * 0.5f
        moveTo(dx, dy - 6f)
        cubicTo(dx + 8f, dy + 6f, dx + 6f, dy + 14f, dx, dy + 14f)
        cubicTo(dx - 6f, dy + 14f, dx - 8f, dy + 6f, dx, dy - 6f)
        close()
      }
      drawPath(dropPath, color = Color(0xFF64B5F6))
    }

    // Little anger mark on corner when angry
    if (emotion == FaceEmotion.ANGRY) {
      val ax = cx + w * 0.28f
      val ay = cy - h * 0.26f
      val s = w * 0.04f
      val markStroke = w * 0.018f
      drawLine(Color(0xFFE53935), Offset(ax - s, ay - s * 0.3f), Offset(ax - s * 0.2f, ay - s * 0.3f), markStroke, StrokeCap.Round)
      drawLine(Color(0xFFE53935), Offset(ax - s * 0.2f, ay - s * 0.3f), Offset(ax - s * 0.2f, ay - s), markStroke, StrokeCap.Round)
      drawLine(Color(0xFFE53935), Offset(ax + s, ay + s * 0.3f), Offset(ax + s * 0.2f, ay + s * 0.3f), markStroke, StrokeCap.Round)
      drawLine(Color(0xFFE53935), Offset(ax + s * 0.2f, ay + s * 0.3f), Offset(ax + s * 0.2f, ay + s), markStroke, StrokeCap.Round)
    }

    // Animated Mouth (moves when speaking!)
    val mouthY = cy + h * 0.09f
    val mouthStroke = Stroke(width = w * 0.026f, cap = StrokeCap.Round)
    if (isSpeaking) {
      val mh = (w * (0.022f + 0.068f * mouthWave)).coerceAtLeast(4f)
      val mw = w * (0.14f + 0.04f * (1f - mouthWave))
      drawRoundRect(
        color = accentGlow,
        topLeft = Offset(cx - mw / 2f, mouthY - mh / 2f),
        size = Size(mw, mh),
        cornerRadius = CornerRadius(mh / 2f, mh / 2f),
      )
      drawRoundRect(
        color = Color(0xFF061519),
        topLeft = Offset(cx - mw * 0.32f, mouthY - mh * 0.26f),
        size = Size(mw * 0.64f, mh * 0.52f),
        cornerRadius = CornerRadius(mh * 0.26f, mh * 0.26f),
      )
    } else {
      when (emotion) {
        FaceEmotion.HAPPY -> {
          drawArc(
            color = accentGlow,
            startAngle = 15f,
            sweepAngle = 150f,
            useCenter = false,
            topLeft = Offset(cx - w * 0.11f, mouthY - h * 0.055f),
            size = Size(w * 0.22f, h * 0.11f),
            style = mouthStroke,
          )
        }
        FaceEmotion.SAD -> {
          drawArc(
            color = accentGlow,
            startAngle = 200f,
            sweepAngle = 140f,
            useCenter = false,
            topLeft = Offset(cx - w * 0.09f, mouthY + h * 0.005f),
            size = Size(w * 0.18f, h * 0.085f),
            style = mouthStroke,
          )
        }
        FaceEmotion.SURPRISED -> {
          drawCircle(
            color = accentGlow,
            radius = w * 0.048f,
            center = Offset(cx, mouthY + h * 0.01f),
            style = mouthStroke,
          )
        }
        FaceEmotion.ANGRY -> {
          val frownPath = Path().apply {
            moveTo(cx - w * 0.08f, mouthY + h * 0.025f)
            lineTo(cx, mouthY - h * 0.005f)
            lineTo(cx + w * 0.08f, mouthY + h * 0.025f)
          }
          drawPath(frownPath, color = accentGlow, style = mouthStroke)
        }
        FaceEmotion.NEUTRAL -> {
          drawArc(
            color = accentGlow,
            startAngle = 20f,
            sweepAngle = 140f,
            useCenter = false,
            topLeft = Offset(cx - w * 0.085f, mouthY - h * 0.03f),
            size = Size(w * 0.17f, h * 0.065f),
            style = mouthStroke,
          )
        }
      }
    }
  }
}
