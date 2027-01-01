package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import com.example.data.BuiltInDrawing

/**
 * Charming hand-drawn style Canvas illustrations for Virtual Man's personal Gallery:
 * milk tea (দুধ চা), rain (বৃষ্টি), cricket (ক্রিকেট), and riverside (নদীর পাড়).
 */
@Composable
fun GalleryDrawingCanvas(
  drawing: BuiltInDrawing,
  modifier: Modifier = Modifier,
) {
  when (drawing) {
    BuiltInDrawing.MILK_TEA -> MilkTeaDrawing(modifier)
    BuiltInDrawing.RAIN -> RainDrawing(modifier)
    BuiltInDrawing.CRICKET -> CricketDrawing(modifier)
    BuiltInDrawing.RIVERSIDE -> RiversideDrawing(modifier)
  }
}

@Composable
private fun MilkTeaDrawing(modifier: Modifier) {
  Canvas(modifier = modifier) {
    val w = size.width
    val h = size.height
    // Warm cream background
    drawRect(
      brush = Brush.verticalGradient(
        listOf(Color(0xFFFFF3E0), Color(0xFFFFE0B2))
      )
    )
    // Wooden table surface
    drawRect(
      color = Color(0xFFBCAAA4),
      topLeft = Offset(0f, h * 0.76f),
      size = Size(w, h * 0.24f),
    )
    // Saucer
    drawOval(
      color = Color(0xFFF5F5F5),
      topLeft = Offset(w * 0.16f, h * 0.70f),
      size = Size(w * 0.68f, h * 0.14f),
    )
    // Cup handle
    drawArc(
      color = Color(0xFFFFFFFF),
      startAngle = -85f,
      sweepAngle = 170f,
      useCenter = false,
      topLeft = Offset(w * 0.60f, h * 0.44f),
      size = Size(w * 0.18f, h * 0.20f),
      style = Stroke(width = w * 0.045f, cap = StrokeCap.Round),
    )
    // Cup body
    drawRoundRect(
      color = Color.White,
      topLeft = Offset(w * 0.26f, h * 0.36f),
      size = Size(w * 0.44f, h * 0.38f),
      cornerRadius = CornerRadius(w * 0.09f, w * 0.12f),
    )
    // Teal decorative band on cup
    drawRect(
      color = Color(0xFF00796B),
      topLeft = Offset(w * 0.26f, h * 0.52f),
      size = Size(w * 0.44f, h * 0.06f),
    )
    // Rich milk tea top ellipse
    drawOval(
      color = Color(0xFFBF7D46),
      topLeft = Offset(w * 0.28f, h * 0.33f),
      size = Size(w * 0.40f, h * 0.09f),
    )
    // Rising cozy steam curls
    listOf(0.38f, 0.48f, 0.58f).forEachIndexed { idx, xFrac ->
      val path = Path().apply {
        val sx = w * xFrac
        val sy = h * (0.29f - idx % 2 * 0.02f)
        moveTo(sx, sy)
        cubicTo(sx - w * 0.04f, sy - h * 0.06f, sx + w * 0.04f, sy - h * 0.10f, sx, sy - h * 0.17f)
      }
      drawPath(
        path = path,
        color = Color(0x998D6E63),
        style = Stroke(width = w * 0.022f, cap = StrokeCap.Round),
      )
    }
  }
}

@Composable
private fun RainDrawing(modifier: Modifier) {
  Canvas(modifier = modifier) {
    val w = size.width
    val h = size.height
    drawRect(
      brush = Brush.verticalGradient(
        listOf(Color(0xFF1F3B4D), Color(0xFF3E6C7A), Color(0xFF90BEC2))
      )
    )
    // Fluffy rain clouds
    val cloudColor = Color(0xFFCFD8DC)
    drawCircle(cloudColor, w * 0.16f, Offset(w * 0.30f, h * 0.24f))
    drawCircle(cloudColor, w * 0.19f, Offset(w * 0.50f, h * 0.20f))
    drawCircle(cloudColor, w * 0.15f, Offset(w * 0.70f, h * 0.25f))
    drawRoundRect(
      cloudColor,
      Offset(w * 0.18f, h * 0.22f),
      Size(w * 0.64f, h * 0.14f),
      CornerRadius(w * 0.08f, w * 0.08f),
    )
    // Diagonal falling raindrops
    val drops = listOf(
      0.20f to 0.44f, 0.32f to 0.52f, 0.44f to 0.42f, 0.58f to 0.54f,
      0.72f to 0.45f, 0.26f to 0.68f, 0.40f to 0.74f, 0.54f to 0.66f,
      0.66f to 0.75f, 0.78f to 0.62f,
    )
    drops.forEach { (fx, fy) ->
      drawLine(
        color = Color(0xCCE0F7FA),
        start = Offset(w * fx, h * fy),
        end = Offset(w * (fx - 0.04f), h * (fy + 0.09f)),
        strokeWidth = w * 0.022f,
        cap = StrokeCap.Round,
      )
    }
    // Cozy glowing window sill puddle ripples
    drawRect(Color(0xFF263238), Offset(0f, h * 0.86f), Size(w, h * 0.14f))
    drawOval(
      color = Color(0x88E0F7FA),
      topLeft = Offset(w * 0.22f, h * 0.88f),
      size = Size(w * 0.26f, h * 0.05f),
      style = Stroke(width = w * 0.014f),
    )
    drawOval(
      color = Color(0x88E0F7FA),
      topLeft = Offset(w * 0.58f, h * 0.90f),
      size = Size(w * 0.22f, h * 0.04f),
      style = Stroke(width = w * 0.014f),
    )
  }
}

@Composable
private fun CricketDrawing(modifier: Modifier) {
  Canvas(modifier = modifier) {
    val w = size.width
    val h = size.height
    // Sunny evening sky + lush pitch
    drawRect(
      brush = Brush.verticalGradient(
        listOf(Color(0xFF0288D1), Color(0xFF4FC3F7), Color(0xFFA5D6A7))
      )
    )
    drawRect(
      color = Color(0xFF2E7D32),
      topLeft = Offset(0f, h * 0.64f),
      size = Size(w, h * 0.36f),
    )
    // Pitch strip
    drawRect(
      color = Color(0xFFD7CCC8),
      topLeft = Offset(w * 0.30f, h * 0.68f),
      size = Size(w * 0.40f, h * 0.26f),
    )
    // 3 wickets
    listOf(0.42f, 0.50f, 0.58f).forEach { fx ->
      drawLine(
        color = Color(0xFFF5DEB3),
        start = Offset(w * fx, h * 0.48f),
        end = Offset(w * fx, h * 0.72f),
        strokeWidth = w * 0.025f,
        cap = StrokeCap.Round,
      )
    }
    // Bails
    drawLine(Color(0xFFFFCA28), Offset(w * 0.41f, h * 0.47f), Offset(w * 0.59f, h * 0.47f), w * 0.022f, StrokeCap.Round)
    // Cricket bat tilted playfully
    drawRoundRect(
      color = Color(0xFFFFCC80),
      topLeft = Offset(w * 0.14f, h * 0.40f),
      size = Size(w * 0.14f, h * 0.38f),
      cornerRadius = CornerRadius(w * 0.03f, w * 0.03f),
    )
    drawLine(Color(0xFF00695C), Offset(w * 0.21f, h * 0.24f), Offset(w * 0.21f, h * 0.41f), w * 0.045f, StrokeCap.Round)
    // Red cricket ball with white seam
    val ballCenter = Offset(w * 0.74f, h * 0.38f)
    drawCircle(Color(0xFFD32F2F), radius = w * 0.11f, center = ballCenter)
    drawArc(
      color = Color.White,
      startAngle = -50f,
      sweepAngle = 100f,
      useCenter = false,
      topLeft = Offset(ballCenter.x - w * 0.08f, ballCenter.y - w * 0.08f),
      size = Size(w * 0.16f, w * 0.16f),
      style = Stroke(width = w * 0.015f, cap = StrokeCap.Round),
    )
  }
}

@Composable
private fun RiversideDrawing(modifier: Modifier) {
  Canvas(modifier = modifier) {
    val w = size.width
    val h = size.height
    // Golden sunset sky
    drawRect(
      brush = Brush.verticalGradient(
        listOf(Color(0xFFFF8A65), Color(0xFFFFCC80), Color(0xFFFFF8E1))
      )
    )
    // Warm sun
    drawCircle(
      color = Color(0xFFFFF176),
      radius = w * 0.14f,
      center = Offset(w * 0.72f, h * 0.30f),
    )
    // Distant green river bank
    val bankPath = Path().apply {
      moveTo(0f, h * 0.56f)
      cubicTo(w * 0.3f, h * 0.46f, w * 0.65f, h * 0.60f, w, h * 0.52f)
      lineTo(w, h * 0.64f)
      lineTo(0f, h * 0.64f)
      close()
    }
    drawPath(bankPath, color = Color(0xFF2E7D32))
    // River water
    drawRect(
      brush = Brush.verticalGradient(
        listOf(Color(0xFF00838F), Color(0xFF00ACC1), Color(0xFF006064))
      ),
      topLeft = Offset(0f, h * 0.60f),
      size = Size(w, h * 0.40f),
    )
    // Little boat (নৌকা) with sail
    val boatPath = Path().apply {
      moveTo(w * 0.24f, h * 0.72f)
      lineTo(w * 0.60f, h * 0.72f)
      lineTo(w * 0.52f, h * 0.80f)
      lineTo(w * 0.32f, h * 0.80f)
      close()
    }
    drawPath(boatPath, color = Color(0xFF4E342E))
    val sailPath = Path().apply {
      moveTo(w * 0.40f, h * 0.72f)
      lineTo(w * 0.40f, h * 0.48f)
      lineTo(w * 0.54f, h * 0.68f)
      close()
    }
    drawPath(sailPath, color = Color(0xFFFFF8E1))
    // Gentle sunlit water ripples
    listOf(0.84f, 0.91f).forEachIndexed { idx, fy ->
      drawLine(
        color = Color(0xAAFFE082),
        start = Offset(w * (0.20f + idx * 0.28f), h * fy),
        end = Offset(w * (0.48f + idx * 0.26f), h * fy),
        strokeWidth = w * 0.018f,
        cap = StrokeCap.Round,
      )
    }
  }
}
