package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.example.data.FaceEmotion
import com.example.data.VirtualLifeCatalog
import com.example.data.VirtualLifeState

/**
 * Full-body animated Virtual Man avatar wearing the shirt/panjabi, pant,
 * and accessory bought with its own virtual Taka.
 */
@Composable
fun VirtualManBodyAvatar(
  life: VirtualLifeState,
  emotion: FaceEmotion,
  isSpeaking: Boolean = false,
  isSleepy: Boolean = false,
  modifier: Modifier = Modifier,
) {
  val shirt = VirtualLifeCatalog.findItem(life.equippedShirtId) ?: VirtualLifeCatalog.defaultShirt()
  val pant = VirtualLifeCatalog.findItem(life.equippedPantId) ?: VirtualLifeCatalog.defaultPant()
  val accessory = VirtualLifeCatalog.findItem(life.equippedAccessoryId)

  val shirtColor = Color(shirt.colorHex)
  val shirtAccent = Color(shirt.secondaryColorHex)
  val pantColor = Color(pant.colorHex)
  val pantAccent = Color(pant.secondaryColorHex)

  val motion = rememberInfiniteTransition(label = "body_idle")
  val armWave by motion.animateFloat(
    initialValue = -5f,
    targetValue = 5f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 1900, easing = FastOutSlowInEasing),
      repeatMode = RepeatMode.Reverse,
    ),
    label = "arm_wave",
  )
  val steamDrift by motion.animateFloat(
    initialValue = 0f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 1600, easing = FastOutSlowInEasing),
      repeatMode = RepeatMode.Restart,
    ),
    label = "steam_drift",
  )

  Box(
    modifier = modifier,
    contentAlignment = Alignment.TopCenter,
  ) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
      Box(contentAlignment = Alignment.Center) {
        VirtualManFace(
          emotion = emotion,
          isSpeaking = isSpeaking,
          isSleepy = isSleepy,
          modifier = Modifier.size(106.dp),
        )

        // Head / Visor Accessories drawn cleanly over the face
        if (accessory?.id == "acc_sunglasses" ||
          accessory?.id == "acc_cricket_cap" ||
          accessory?.id == "acc_headphones"
        ) {
          Canvas(modifier = Modifier.size(106.dp)) {
            val w = size.width
            val h = size.height
            val cx = w / 2f
            val cy = h / 2f
            when (accessory.id) {
              "acc_sunglasses" -> {
                val eyeY = cy - h * 0.055f
                val lensW = w * 0.16f
                val lensH = h * 0.095f
                drawRoundRect(
                  color = Color(0xFF090D12),
                  topLeft = Offset(cx - w * 0.20f, eyeY - lensH / 2f),
                  size = Size(lensW, lensH),
                  cornerRadius = CornerRadius(6f, 6f),
                )
                drawRoundRect(
                  color = Color(0xFF090D12),
                  topLeft = Offset(cx + w * 0.04f, eyeY - lensH / 2f),
                  size = Size(lensW, lensH),
                  cornerRadius = CornerRadius(6f, 6f),
                )
                // Glossy cyan reflection strip
                drawLine(
                  color = Color(0x8838BDF8),
                  start = Offset(cx - w * 0.17f, eyeY - lensH * 0.2f),
                  end = Offset(cx - w * 0.09f, eyeY + lensH * 0.2f),
                  strokeWidth = 3f,
                  cap = StrokeCap.Round,
                )
                drawLine(
                  color = Color(0x8838BDF8),
                  start = Offset(cx + w * 0.07f, eyeY - lensH * 0.2f),
                  end = Offset(cx + w * 0.15f, eyeY + lensH * 0.2f),
                  strokeWidth = 3f,
                  cap = StrokeCap.Round,
                )
                // Bridge
                drawLine(
                  color = Color(0xFF1F2937),
                  start = Offset(cx - w * 0.04f, eyeY - lensH * 0.12f),
                  end = Offset(cx + w * 0.04f, eyeY - lensH * 0.12f),
                  strokeWidth = 4f,
                )
              }
              "acc_cricket_cap" -> {
                // Green & red Bangladesh-inspired cricket cap
                drawArc(
                  color = Color(0xFF16A34A),
                  startAngle = 180f,
                  sweepAngle = 180f,
                  useCenter = true,
                  topLeft = Offset(cx - w * 0.34f, cy - h * 0.44f),
                  size = Size(w * 0.68f, h * 0.32f),
                )
                drawCircle(
                  color = Color(0xFFDC2626),
                  radius = w * 0.055f,
                  center = Offset(cx, cy - h * 0.34f),
                )
                drawRoundRect(
                  color = Color(0xFF15803D),
                  topLeft = Offset(cx - w * 0.34f, cy - h * 0.295f),
                  size = Size(w * 0.72f, h * 0.055f),
                  cornerRadius = CornerRadius(12f, 12f),
                )
              }
              "acc_headphones" -> {
                // Stylish purple over-ear headphones
                drawArc(
                  color = Color(0xFF6D28D9),
                  startAngle = 185f,
                  sweepAngle = 170f,
                  useCenter = false,
                  topLeft = Offset(cx - w * 0.42f, cy - h * 0.42f),
                  size = Size(w * 0.84f, h * 0.65f),
                  style = Stroke(width = 11f, cap = StrokeCap.Round),
                )
                drawRoundRect(
                  color = Color(0xFF7C3AED),
                  topLeft = Offset(cx - w * 0.46f, cy - h * 0.14f),
                  size = Size(w * 0.12f, h * 0.28f),
                  cornerRadius = CornerRadius(16f, 16f),
                )
                drawRoundRect(
                  color = Color(0xFF7C3AED),
                  topLeft = Offset(cx + w * 0.34f, cy - h * 0.14f),
                  size = Size(w * 0.12f, h * 0.28f),
                  cornerRadius = CornerRadius(16f, 16f),
                )
              }
            }
          }
        }
      }

      // Torso, Shirt/Panjabi, Pants, Shoes & Handheld Accessories
      Canvas(
        modifier = Modifier
          .offset(y = (-14).dp)
          .size(width = 138.dp, height = 112.dp),
      ) {
        val w = size.width
        val h = size.height
        val cx = w / 2f

        // Ground shadow
        drawOval(
          color = Color(0x22000000),
          topLeft = Offset(cx - w * 0.28f, h * 0.90f),
          size = Size(w * 0.56f, h * 0.09f),
        )

        // Arms (sleeves matching shirt color + cute round hands)
        val leftArmTop = Offset(cx - w * 0.24f, h * 0.16f)
        val rightArmTop = Offset(cx + w * 0.24f, h * 0.16f)
        val leftHandEnd = Offset(cx - w * 0.33f, h * 0.45f + armWave)
        val rightHandEnd = Offset(cx + w * 0.34f, h * 0.43f - armWave)

        drawLine(
          color = shirtColor,
          start = leftArmTop,
          end = leftHandEnd,
          strokeWidth = w * 0.115f,
          cap = StrokeCap.Round,
        )
        drawLine(
          color = shirtColor,
          start = rightArmTop,
          end = rightHandEnd,
          strokeWidth = w * 0.115f,
          cap = StrokeCap.Round,
        )
        // Hands
        drawCircle(Color(0xFFE2F1EF), radius = w * 0.052f, center = leftHandEnd)
        drawCircle(Color(0xFFE2F1EF), radius = w * 0.052f, center = rightHandEnd)

        // Neck
        drawRoundRect(
          color = Color(0xFFD5E6E4),
          topLeft = Offset(cx - w * 0.06f, 0f),
          size = Size(w * 0.12f, h * 0.10f),
          cornerRadius = CornerRadius(8f, 8f),
        )

        // Pants (drawn under long panjabi if worn)
        val waistY = h * 0.50f
        val legW = w * 0.155f
        val legH = h * 0.36f
        // Left leg
        drawRoundRect(
          color = pantColor,
          topLeft = Offset(cx - legW - 3f, waistY),
          size = Size(legW, legH),
          cornerRadius = CornerRadius(12f, 12f),
        )
        // Right leg
        drawRoundRect(
          color = pantColor,
          topLeft = Offset(cx + 3f, waistY),
          size = Size(legW, legH),
          cornerRadius = CornerRadius(12f, 12f),
        )
        // Belt / waist seam
        drawRoundRect(
          color = pantAccent,
          topLeft = Offset(cx - legW - 3f, waistY),
          size = Size(legW * 2f + 6f, h * 0.06f),
          cornerRadius = CornerRadius(6f, 6f),
        )

        // Shoes
        drawRoundRect(
          color = Color(0xFF0F172A),
          topLeft = Offset(cx - legW - 6f, waistY + legH - 4f),
          size = Size(legW + 4f, h * 0.09f),
          cornerRadius = CornerRadius(10f, 10f),
        )
        drawRoundRect(
          color = Color(0xFF0F172A),
          topLeft = Offset(cx + 2f, waistY + legH - 4f),
          size = Size(legW + 4f, h * 0.09f),
          cornerRadius = CornerRadius(10f, 10f),
        )

        // Shirt / Panjabi / Hoodie Torso
        val torsoH = if (shirt.styleTag == "panjabi") h * 0.55f else h * 0.44f
        val torsoW = w * 0.46f
        val torsoLeft = cx - torsoW / 2f
        val torsoTop = h * 0.08f
        drawRoundRect(
          color = shirtColor,
          topLeft = Offset(torsoLeft, torsoTop),
          size = Size(torsoW, torsoH),
          cornerRadius = CornerRadius(22f, 22f),
        )
        drawRoundRect(
          color = Color(0x28000000),
          topLeft = Offset(torsoLeft, torsoTop),
          size = Size(torsoW, torsoH),
          cornerRadius = CornerRadius(22f, 22f),
          style = Stroke(width = 2.5f),
        )

        // Outfit style details
        when (shirt.styleTag) {
          "check" -> {
            // Crisp check grid
            for (i in 1..3) {
              val x = torsoLeft + (torsoW * i / 4f)
              drawLine(shirtAccent.copy(alpha = 0.55f), Offset(x, torsoTop + 6f), Offset(x, torsoTop + torsoH - 6f), 2.5f)
            }
            for (j in 1..2) {
              val y = torsoTop + (torsoH * j / 3f)
              drawLine(shirtAccent.copy(alpha = 0.55f), Offset(torsoLeft + 6f, y), Offset(torsoLeft + torsoW - 6f, y), 2.5f)
            }
            // Buttons
            for (b in 0..2) {
              drawCircle(Color.White, radius = 3.2f, center = Offset(cx, torsoTop + 16f + b * 22f))
            }
          }
          "panjabi" -> {
            // Vertical embroidered placket + tiny collar
            drawRoundRect(
              color = shirtAccent.copy(alpha = 0.85f),
              topLeft = Offset(cx - 7f, torsoTop + 4f),
              size = Size(14f, torsoH * 0.50f),
              cornerRadius = CornerRadius(6f, 6f),
            )
            for (b in 0..2) {
              drawCircle(Color(0xFF0F2026), radius = 3f, center = Offset(cx, torsoTop + 18f + b * 18f))
            }
          }
          "hoodie" -> {
            // Front pocket & drawstrings
            drawRoundRect(
              color = shirtAccent.copy(alpha = 0.65f),
              topLeft = Offset(cx - torsoW * 0.28f, torsoTop + torsoH * 0.56f),
              size = Size(torsoW * 0.56f, torsoH * 0.30f),
              cornerRadius = CornerRadius(10f, 10f),
            )
            drawLine(Color.White, Offset(cx - 8f, torsoTop + 8f), Offset(cx - 8f, torsoTop + 36f), 3f, StrokeCap.Round)
            drawLine(Color.White, Offset(cx + 8f, torsoTop + 8f), Offset(cx + 8f, torsoTop + 36f), 3f, StrokeCap.Round)
          }
          "collar" -> {
            // Collar flaps & chest pocket
            val leftCollar = Path().apply {
              moveTo(cx - 18f, torsoTop + 2f)
              lineTo(cx, torsoTop + 20f)
              lineTo(cx - 4f, torsoTop + 2f)
              close()
            }
            val rightCollar = Path().apply {
              moveTo(cx + 18f, torsoTop + 2f)
              lineTo(cx, torsoTop + 20f)
              lineTo(cx + 4f, torsoTop + 2f)
              close()
            }
            drawPath(leftCollar, shirtAccent)
            drawPath(rightCollar, shirtAccent)
            drawRoundRect(
              color = shirtAccent.copy(alpha = 0.8f),
              topLeft = Offset(cx + 8f, torsoTop + 28f),
              size = Size(18f, 16f),
              cornerRadius = CornerRadius(4f, 4f),
            )
          }
          else -> {
            // Clean tee collar ring
            drawArc(
              color = shirtAccent,
              startAngle = 0f,
              sweepAngle = 180f,
              useCenter = false,
              topLeft = Offset(cx - 14f, torsoTop - 4f),
              size = Size(28f, 18f),
              style = Stroke(width = 4f),
            )
          }
        }

        // Handheld Accessories
        when (accessory?.id) {
          "acc_tea_cup" -> {
            val cupCenter = Offset(rightHandEnd.x + 8f, rightHandEnd.y - 6f)
            drawRoundRect(
              color = Color(0xFFFB923C),
              topLeft = Offset(cupCenter.x - 11f, cupCenter.y - 9f),
              size = Size(22f, 20f),
              cornerRadius = CornerRadius(5f, 5f),
            )
            // Cup handle
            drawArc(
              color = Color(0xFFFB923C),
              startAngle = -90f,
              sweepAngle = 180f,
              useCenter = false,
              topLeft = Offset(cupCenter.x + 7f, cupCenter.y - 6f),
              size = Size(11f, 12f),
              style = Stroke(width = 3.5f),
            )
            // Tea steam
            val steamY = cupCenter.y - 12f - (steamDrift * 14f)
            drawCircle(Color(0x99FFFFFF), radius = 3.5f, center = Offset(cupCenter.x - 4f, steamY))
            drawCircle(Color(0x66FFFFFF), radius = 4.2f, center = Offset(cupCenter.x + 4f, steamY - 6f))
          }
          "acc_umbrella" -> {
            val poleX = rightHandEnd.x + 12f
            drawLine(
              color = Color(0xFF334155),
              start = Offset(poleX, rightHandEnd.y + 8f),
              end = Offset(poleX, h * 0.01f),
              strokeWidth = 4f,
              cap = StrokeCap.Round,
            )
            drawArc(
              color = Color(0xFF0EA5E9),
              startAngle = 180f,
              sweepAngle = 180f,
              useCenter = true,
              topLeft = Offset(poleX - 30f, -h * 0.14f),
              size = Size(60f, 36f),
            )
          }
        }
      }
    }
  }
}
