package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import com.example.data.VirtualLifeState
import com.example.data.WeatherType

/**
 * Animated cozy bedroom/living room for Virtual Man drawn on Compose Canvas.
 * Dynamically reflects real weather outside the window (sun/clouds/rain/stars),
 * lamp on/off sleep mode, and every purchased room furniture item!
 */
@Composable
fun VirtualRoomCanvas(
  life: VirtualLifeState,
  modifier: Modifier = Modifier,
) {
  val owned = life.ownedItemIds
  val motion = rememberInfiniteTransition(label = "room_anim")
  val rainPhase by motion.animateFloat(
    initialValue = 0f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing), RepeatMode.Restart),
    label = "rain_fall",
  )
  val fanSpin by motion.animateFloat(
    initialValue = 0f,
    targetValue = 360f,
    animationSpec = infiniteRepeatable(tween(2100, easing = LinearEasing), RepeatMode.Restart),
    label = "fan_spin",
  )
  val steamPhase by motion.animateFloat(
    initialValue = 0f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(tween(1700, easing = LinearEasing), RepeatMode.Restart),
    label = "kettle_steam",
  )

  Canvas(
    modifier = modifier
      .fillMaxWidth()
      .height(172.dp),
  ) {
    val w = size.width
    val h = size.height
    val floorY = h * 0.72f

    // Wall & Floor (dimmed softly when lamp is off / sleeping!)
    val isDark = life.isSleeping || !life.lampOn
    val wallTop = if (isDark) Color(0xFF0E1B24) else Color(0xFFE6F4F1)
    val wallBottom = if (isDark) Color(0xFF162834) else Color(0xFFCCE7E2)
    val floorColor = if (isDark) Color(0xFF1E2028) else Color(0xFFBF9270)

    drawRect(
      brush = Brush.verticalGradient(listOf(wallTop, wallBottom), 0f, floorY),
      size = Size(w, floorY),
    )
    drawRect(
      color = floorColor,
      topLeft = Offset(0f, floorY),
      size = Size(w, h - floorY),
    )
    // Baseboard trim
    drawRect(
      color = if (isDark) Color(0xFF0B141B) else Color(0xFF8D6E63),
      topLeft = Offset(0f, floorY - 5f),
      size = Size(w, 6f),
    )

    // Window showing dynamic sky & weather
    val winW = w * 0.34f
    val winH = h * 0.42f
    val winLeft = w * 0.33f
    val winTop = h * 0.14f
    val skyColors = when (life.weather) {
      WeatherType.SUNNY -> listOf(Color(0xFF38BDF8), Color(0xFFBAE6FD))
      WeatherType.CLOUDY -> listOf(Color(0xFF64748B), Color(0xFFCBD5E1))
      WeatherType.RAINY -> listOf(Color(0xFF334155), Color(0xFF64748B))
      WeatherType.CLEAR_NIGHT -> listOf(Color(0xFF0B1120), Color(0xFF1E293B))
    }
    drawRoundRect(
      brush = Brush.verticalGradient(skyColors, winTop, winTop + winH),
      topLeft = Offset(winLeft, winTop),
      size = Size(winW, winH),
      cornerRadius = CornerRadius(10f, 10f),
    )

    // Weather details inside window
    when (life.weather) {
      WeatherType.SUNNY -> {
        drawCircle(
          color = Color(0xFFFDE047),
          radius = winH * 0.22f,
          center = Offset(winLeft + winW * 0.72f, winTop + winH * 0.32f),
        )
      }
      WeatherType.CLEAR_NIGHT -> {
        drawCircle(
          color = Color(0xFFFEF9C3),
          radius = winH * 0.16f,
          center = Offset(winLeft + winW * 0.72f, winTop + winH * 0.30f),
        )
        listOf(0.22f to 0.26f, 0.42f to 0.44f, 0.56f to 0.22f, 0.28f to 0.65f).forEach { (rx, ry) ->
          drawCircle(
            color = Color.White,
            radius = 2.6f,
            center = Offset(winLeft + winW * rx, winTop + winH * ry),
          )
        }
      }
      WeatherType.CLOUDY, WeatherType.RAINY -> {
        drawOval(
          color = Color(0xFF94A3B8),
          topLeft = Offset(winLeft + winW * 0.18f, winTop + winH * 0.14f),
          size = Size(winW * 0.58f, winH * 0.24f),
        )
        if (life.weather == WeatherType.RAINY) {
          for (i in 0..6) {
            val rx = winLeft + winW * (0.14f + i * 0.12f)
            val startY = winTop + winH * 0.25f + ((rainPhase + i * 0.21f) % 1f) * (winH * 0.68f)
            drawLine(
              color = Color(0xAA7DD3FC),
              start = Offset(rx, startY),
              end = Offset(rx - 4f, (startY + 14f).coerceAtMost(winTop + winH - 4f)),
              strokeWidth = 2.2f,
              cap = StrokeCap.Round,
            )
          }
        }
      }
    }

    // Window frame & mullions
    drawRoundRect(
      color = if (isDark) Color(0xFF273444) else Color(0xFFFFFFFF),
      topLeft = Offset(winLeft, winTop),
      size = Size(winW, winH),
      cornerRadius = CornerRadius(10f, 10f),
      style = Stroke(width = 6f),
    )
    drawLine(
      color = if (isDark) Color(0xFF273444) else Color(0xFFFFFFFF),
      start = Offset(winLeft + winW / 2f, winTop),
      end = Offset(winLeft + winW / 2f, winTop + winH),
      strokeWidth = 4f,
    )
    drawLine(
      color = if (isDark) Color(0xFF273444) else Color(0xFFFFFFFF),
      start = Offset(winLeft, winTop + winH / 2f),
      end = Offset(winLeft + winW, winTop + winH / 2f),
      strokeWidth = 4f,
    )

    // Warm Ceiling Lamp / Glow
    if (!isDark) {
      drawCircle(
        brush = Brush.radialGradient(
          colors = listOf(Color(0x44FDE68A), Color.Transparent),
          center = Offset(w * 0.50f, h * 0.10f),
          radius = w * 0.35f,
        ),
        radius = w * 0.35f,
        center = Offset(w * 0.50f, h * 0.10f),
      )
    }

    // Optional Purchased Item: Ceiling Fan (spinning!)
    if ("room_fan" in owned) {
      val fanCenter = Offset(w * 0.50f, h * 0.08f)
      drawLine(Color(0xFF475569), Offset(fanCenter.x, 0f), fanCenter, 4f)
      rotate(degrees = if (life.isSleeping) fanSpin * 0.25f else fanSpin, pivot = fanCenter) {
        drawOval(
          color = Color(0xFF64748B),
          topLeft = Offset(fanCenter.x - 42f, fanCenter.y - 5f),
          size = Size(84f, 10f),
        )
      }
      drawCircle(Color(0xFF334155), radius = 7f, center = fanCenter)
    }

    // Cozy Bed (left side, always owned by default)
    if ("room_bed" in owned) {
      val bedX = w * 0.05f
      val bedW = w * 0.27f
      drawRoundRect(
        color = Color(0xFF5D4037),
        topLeft = Offset(bedX, floorY - 26f),
        size = Size(bedW, 38f),
        cornerRadius = CornerRadius(8f, 8f),
      )
      // Mattress + teal blanket
      drawRoundRect(
        color = Color(0xFFF8FAFC),
        topLeft = Offset(bedX + 4f, floorY - 34f),
        size = Size(bedW - 8f, 18f),
        cornerRadius = CornerRadius(8f, 8f),
      )
      drawRoundRect(
        color = Color(0xFF0D9488),
        topLeft = Offset(bedX + bedW * 0.34f, floorY - 35f),
        size = Size(bedW * 0.62f, 22f),
        cornerRadius = CornerRadius(8f, 8f),
      )
      // Pillow
      drawRoundRect(
        color = Color(0xFFE2E8F0),
        topLeft = Offset(bedX + 8f, floorY - 40f),
        size = Size(bedW * 0.26f, 12f),
        cornerRadius = CornerRadius(6f, 6f),
      )
    }

    // Optional Purchased Item: Bookshelf (top-left wall)
    if ("room_bookshelf" in owned) {
      val shX = w * 0.06f
      val shY = h * 0.19f
      drawRoundRect(
        color = Color(0xFF78350F),
        topLeft = Offset(shX, shY),
        size = Size(w * 0.20f, h * 0.22f),
        cornerRadius = CornerRadius(6f, 6f),
      )
      val bookColors = listOf(Color(0xFFEF4444), Color(0xFF14B8A6), Color(0xFFF59E0B), Color(0xFF38BDF8))
      bookColors.forEachIndexed { idx, col ->
        drawRect(
          color = col,
          topLeft = Offset(shX + 8f + idx * 14f, shY + 8f),
          size = Size(10f, h * 0.14f),
        )
      }
    }

    // Optional Purchased Item: Coding & Study Desk (right side)
    if ("room_desk" in owned) {
      val dx = w * 0.70f
      val dw = w * 0.24f
      // Legs
      drawLine(Color(0xFF78350F), Offset(dx + 6f, floorY - 26f), Offset(dx + 6f, floorY + 12f), 6f)
      drawLine(Color(0xFF78350F), Offset(dx + dw - 6f, floorY - 26f), Offset(dx + dw - 6f, floorY + 12f), 6f)
      // Desk top
      drawRoundRect(
        color = Color(0xFF92400E),
        topLeft = Offset(dx, floorY - 30f),
        size = Size(dw, 9f),
        cornerRadius = CornerRadius(4f, 4f),
      )
      // Glowing Laptop on desk
      drawRoundRect(
        color = Color(0xFF1E293B),
        topLeft = Offset(dx + dw * 0.22f, floorY - 54f),
        size = Size(dw * 0.50f, 24f),
        cornerRadius = CornerRadius(5f, 5f),
      )
      drawRoundRect(
        color = if (isDark) Color(0xFF0EA5E9).copy(alpha = 0.4f) else Color(0xFF7DD3FC),
        topLeft = Offset(dx + dw * 0.26f, floorY - 50f),
        size = Size(dw * 0.42f, 16f),
        cornerRadius = CornerRadius(3f, 3f),
      )
    }

    // Optional Purchased Item: Tea Kettle Setup (center-right)
    if ("room_kettle" in owned) {
      val kx = w * 0.44f
      val ky = floorY - 22f
      drawRoundRect(
        color = Color(0xFFB45309),
        topLeft = Offset(kx - 14f, ky + 12f),
        size = Size(44f, 20f),
        cornerRadius = CornerRadius(6f, 6f),
      )
      drawCircle(Color(0xFFF59E0B), radius = 12f, center = Offset(kx + 8f, ky + 4f))
      // Kettle steam
      val sy = ky - 10f - steamPhase * 16f
      drawCircle(Color(0xAAFFFFFF), radius = 3.5f, center = Offset(kx + 4f, sy))
      drawCircle(Color(0x66FFFFFF), radius = 4.2f, center = Offset(kx + 11f, sy - 6f))
    }

    // Optional Purchased Item: Acoustic Guitar leaning near window
    if ("room_guitar" in owned) {
      val gx = w * 0.63f
      val gy = floorY - 12f
      val neck = Path().apply {
        moveTo(gx, gy - 12f)
        lineTo(gx + 10f, gy - 54f)
      }
      drawPath(neck, color = Color(0xFF451A03), style = Stroke(width = 6f, cap = StrokeCap.Round))
      drawCircle(Color(0xFFD97706), radius = 13f, center = Offset(gx - 1f, gy - 6f))
      drawCircle(Color(0xFFD97706), radius = 9.5f, center = Offset(gx + 2f, gy - 20f))
      drawCircle(Color(0xFF451A03), radius = 4f, center = Offset(gx, gy - 12f))
    }

    // Subtle sleeping zZz indicator inside dark room
    if (life.isSleeping) {
      val zShift = steamPhase * 12f
      drawCircle(Color(0xAA93C5FD), radius = 3.5f, center = Offset(w * 0.24f, floorY - 56f - zShift))
      drawCircle(Color(0xCC93C5FD), radius = 4.5f, center = Offset(w * 0.27f, floorY - 68f - zShift))
    }
  }
}
