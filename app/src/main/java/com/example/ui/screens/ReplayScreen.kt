package com.example.ui.screens

import android.graphics.BitmapFactory
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.ReplaySession
import com.example.data.ReplayStep
import com.example.ui.theme.PhoneBodyOuter
import com.example.ui.theme.PhoneBodyRim
import com.example.ui.theme.PhoneScreenBg
import com.example.ui.theme.TapRed
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.delay

@Composable
fun ReplayScreen(
  sessions: List<ReplaySession>,
  onDeleteSession: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  var selectedSessionId by remember(sessions) {
    mutableStateOf(sessions.firstOrNull()?.sessionId)
  }
  val activeSession = sessions.firstOrNull { it.sessionId == selectedSessionId }
    ?: sessions.firstOrNull()

  var currentStepIndex by remember(activeSession?.sessionId) { mutableIntStateOf(0) }
  var isPlaying by remember(activeSession?.sessionId) { mutableStateOf(false) }
  var speedMultiplier by remember { mutableFloatStateOf(1f) }

  val allSteps = activeSession?.steps.orEmpty()
  val steps = allSteps.takeLast(12)
  val clampedIndex = currentStepIndex.coerceIn(0, (steps.size - 1).coerceAtLeast(0))
  val activeStep = steps.getOrNull(clampedIndex)

  LaunchedEffect(isPlaying, clampedIndex, steps.size, speedMultiplier) {
    if (isPlaying && steps.isNotEmpty()) {
      val frameDelayMs = (1400f / speedMultiplier).toLong().coerceIn(450L, 3000L)
      delay(frameDelayMs)
      if (clampedIndex < steps.lastIndex) {
        currentStepIndex = clampedIndex + 1
      } else {
        isPlaying = false
      }
    }
  }

  Box(
    modifier = modifier.fillMaxSize(),
    contentAlignment = Alignment.TopCenter,
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .widthIn(max = 620.dp)
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 16.dp, vertical = 12.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      // Header
      Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(2.dp),
      ) {
        Text(
          text = stringResource(R.string.replay_title),
          style = MaterialTheme.typography.headlineSmall,
          color = MaterialTheme.colorScheme.onBackground,
        )
        Text(
          text = stringResource(R.string.replay_subtitle),
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      if (activeSession == null || steps.isEmpty()) {
        EmptyReplayState()
      } else {
        // Task summary pill
        Surface(
          shape = MaterialTheme.shapes.medium,
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = activeSession.task,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text = if (allSteps.size > 12) {
                  "${activeSession.statusLabelBn} • শেষ ১২ ধাপ (মোট ${allSteps.size}) • ${formatTimestamp(activeSession.startedAtMs)}"
                } else {
                  "${activeSession.statusLabelBn} • ${steps.size} ধাপ • ${formatTimestamp(activeSession.startedAtMs)}"
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            IconButton(
              onClick = { onDeleteSession(activeSession.sessionId) },
              modifier = Modifier.testTag("delete_replay_session_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.DeleteOutline,
                contentDescription = stringResource(R.string.replay_delete_session),
                tint = MaterialTheme.colorScheme.error,
              )
            }
          }
        }

        // THE VIRTUAL PHONE FRAME
        VirtualPhoneFrame(
          step = activeStep,
          stepIndex = clampedIndex,
          totalSteps = steps.size,
          isPlaying = isPlaying,
          modifier = Modifier
            .widthIn(max = 270.dp)
            .fillMaxWidth(0.76f),
        )

        // Caption Bubble under Virtual Phone
        if (activeStep != null) {
          Card(
            shape = MaterialTheme.shapes.medium,
            colors = CardDefaults.cardColors(
              containerColor = MaterialTheme.colorScheme.primaryContainer,
            ),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              modifier = Modifier.padding(14.dp),
              verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Surface(
                  color = MaterialTheme.colorScheme.primary,
                  shape = RoundedCornerShape(999.dp),
                ) {
                  Text(
                    text = "ধাপ ${activeStep.stepNumber}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                  )
                }
                Text(
                  text = actionLabelBn(activeStep.actionType, activeStep.targetLabel),
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.onPrimaryContainer,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                  modifier = Modifier.weight(1f),
                )
              }
              Text(
                text = activeStep.commentBn,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
              )
            }
          }
        }

        // Video Playback Controls
        Card(
          shape = MaterialTheme.shapes.large,
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            if (steps.size > 1) {
              Slider(
                value = clampedIndex.toFloat(),
                onValueChange = {
                  isPlaying = false
                  currentStepIndex = it.toInt().coerceIn(0, steps.lastIndex)
                },
                valueRange = 0f..steps.lastIndex.toFloat(),
                steps = (steps.size - 2).coerceAtLeast(0),
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("replay_scrubber"),
              )
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                IconButton(
                  onClick = {
                    isPlaying = false
                    currentStepIndex = (clampedIndex - 1).coerceAtLeast(0)
                  },
                  enabled = clampedIndex > 0,
                  modifier = Modifier.testTag("replay_prev_button"),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.SkipPrevious,
                    contentDescription = stringResource(R.string.cd_prev_step),
                  )
                }

                FilledIconButton(
                  onClick = {
                    if (!isPlaying && clampedIndex >= steps.lastIndex) {
                      currentStepIndex = 0
                    }
                    isPlaying = !isPlaying
                  },
                  modifier = Modifier
                    .size(50.dp)
                    .testTag("replay_play_pause_button"),
                ) {
                  Icon(
                    imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = stringResource(R.string.cd_play_pause),
                    modifier = Modifier.size(28.dp),
                  )
                }

                IconButton(
                  onClick = {
                    isPlaying = false
                    currentStepIndex = (clampedIndex + 1).coerceAtMost(steps.lastIndex)
                  },
                  enabled = clampedIndex < steps.lastIndex,
                  modifier = Modifier.testTag("replay_next_button"),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.SkipNext,
                    contentDescription = stringResource(R.string.cd_next_step),
                  )
                }
              }

              Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(0.5f to "0.5x", 1f to "1x", 2f to "2x").forEach { (speed, label) ->
                  FilterChip(
                    selected = speedMultiplier == speed,
                    onClick = { speedMultiplier = speed },
                    label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                    modifier = Modifier.testTag("replay_speed_$label"),
                  )
                }
              }
            }
          }
        }

        // Session Picker List
        if (sessions.size > 1) {
          Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Text(
              text = stringResource(R.string.replay_recent_sessions),
              style = MaterialTheme.typography.titleMedium,
            )
            sessions.forEach { session ->
              val isSelected = session.sessionId == activeSession.sessionId
              Surface(
                shape = MaterialTheme.shapes.medium,
                color = if (isSelected) {
                  MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                } else {
                  MaterialTheme.colorScheme.surface
                },
                border = BorderStroke(
                  1.dp,
                  if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                ),
                modifier = Modifier
                  .fillMaxWidth()
                  .clickable {
                    isPlaying = false
                    selectedSessionId = session.sessionId
                  }
                  .testTag("replay_session_item_${session.sessionId}"),
              ) {
                Row(
                  modifier = Modifier.padding(12.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.Smartphone,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                  )
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = session.task,
                      style = MaterialTheme.typography.bodyMedium,
                      fontWeight = FontWeight.SemiBold,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                      text = "${session.steps.size} ধাপ • ${session.statusLabelBn}",
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }
              }
            }
          }
        }
      }
      Spacer(Modifier.height(16.dp))
    }
  }
}

@Composable
private fun VirtualPhoneFrame(
  step: ReplayStep?,
  stepIndex: Int,
  totalSteps: Int,
  isPlaying: Boolean,
  modifier: Modifier = Modifier,
) {
  val bitmap = remember(step?.screenshotPath) {
    val path = step?.screenshotPath
    if (path != null && File(path).exists()) {
      runCatching { BitmapFactory.decodeFile(path)?.asImageBitmap() }.getOrNull()
    } else {
      null
    }
  }

  val pulseTransition = rememberInfiniteTransition(label = "tap_pulse")
  val pulse by pulseTransition.animateFloat(
    initialValue = 0f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 1000),
      repeatMode = RepeatMode.Restart,
    ),
    label = "pulse_progress",
  )

  // Sleek titanium smartphone bezel wrapper
  Box(
    modifier = modifier
      .clip(RoundedCornerShape(36.dp))
      .background(PhoneBodyOuter)
      .border(3.dp, PhoneBodyRim, RoundedCornerShape(36.dp))
      .padding(10.dp),
  ) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
      // Top Speaker / Camera Notch Bar
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .padding(top = 4.dp, bottom = 8.dp),
        contentAlignment = Alignment.Center,
      ) {
        Box(
          modifier = Modifier
            .width(56.dp)
            .height(6.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(Color(0xFF2B3A45)),
        )
        Box(
          modifier = Modifier
            .align(Alignment.CenterEnd)
            .padding(end = 16.dp)
            .size(8.dp)
            .clip(CircleShape)
            .background(Color(0xFF0E161B))
            .border(1.dp, Color(0xFF3A4F5E), CircleShape),
        )
      }

      // Inner Phone Screen
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .aspectRatio(9f / 18.5f)
          .clip(RoundedCornerShape(24.dp))
          .background(PhoneScreenBg),
        contentAlignment = Alignment.Center,
      ) {
        if (bitmap != null) {
          Image(
            bitmap = bitmap,
            contentDescription = "ধাপ ${step?.stepNumber ?: (stepIndex + 1)} স্ক্রিনশট",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
          )
        } else {
          // Safe privacy shield / unavailable frame
          Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Box(
              modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(Color(0xFF1A2E35)),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Rounded.Security,
                contentDescription = null,
                tint = Color(0xFF4FD1C5),
                modifier = Modifier.size(28.dp),
              )
            }
            Text(
              text = if (step?.screenshotSkippedSensitive == true) {
                stringResource(R.string.replay_sensitive_frame)
              } else {
                stringResource(R.string.replay_no_screenshot)
              },
              style = MaterialTheme.typography.bodyMedium,
              color = Color(0xFFD5E6E4),
              textAlign = TextAlign.Center,
            )
          }
        }

        // Animated Red Tap Circle Overlay drawn directly at recorded (x, y)
        val tx = step?.normalizedTapX
        val ty = step?.normalizedTapY
        if (tx != null && ty != null) {
          Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = tx.coerceIn(0.05f, 0.95f) * size.width
            val cy = ty.coerceIn(0.05f, 0.95f) * size.height
            val baseR = size.minDimension * 0.068f
            val rippleR = baseR * (1f + pulse * 1.15f)
            drawCircle(
              color = TapRed.copy(alpha = (1f - pulse) * 0.7f),
              radius = rippleR,
              center = Offset(cx, cy),
              style = Stroke(width = 3.dp.toPx()),
            )
            drawCircle(
              color = TapRed.copy(alpha = 0.25f),
              radius = baseR,
              center = Offset(cx, cy),
            )
            drawCircle(
              color = TapRed,
              radius = baseR,
              center = Offset(cx, cy),
              style = Stroke(width = 3.5.dp.toPx()),
            )
            drawCircle(
              color = Color.White,
              radius = 3.5.dp.toPx(),
              center = Offset(cx, cy),
            )
          }
        }

        // Tiny top status pill inside the virtual phone screen
        Surface(
          color = Color(0xB80E1B20),
          shape = RoundedCornerShape(999.dp),
          modifier = Modifier
            .align(Alignment.TopStart)
            .padding(10.dp),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
          ) {
            Box(
              modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(if (isPlaying) TapRed else Color(0xFF4FD1C5)),
            )
            Text(
              text = "${stepIndex + 1}/$totalSteps",
              style = MaterialTheme.typography.labelSmall,
              color = Color.White,
            )
          }
        }
      }

      // Bottom Home Gesture Pill
      Box(
        modifier = Modifier
          .padding(top = 10.dp, bottom = 4.dp)
          .width(84.dp)
          .height(4.dp)
          .clip(RoundedCornerShape(4.dp))
          .background(Color(0xFF3E5261)),
      )
    }
  }
}

@Composable
private fun EmptyReplayState() {
  val previewPainter = if (LocalInspectionMode.current) painterResource(R.drawable.img_empty_replay) else null
  Card(
    shape = MaterialTheme.shapes.extraLarge,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(24.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      AsyncImage(
        model = R.drawable.img_empty_replay,
        contentDescription = stringResource(R.string.cd_empty_replay),
        placeholder = previewPainter,
        error = previewPainter,
        contentScale = ContentScale.Crop,
        modifier = Modifier
          .fillMaxWidth()
          .aspectRatio(4f / 3f)
          .clip(MaterialTheme.shapes.large),
      )
      Text(
        text = stringResource(R.string.replay_empty_title),
        style = MaterialTheme.typography.titleLarge,
        textAlign = TextAlign.Center,
      )
      Text(
        text = stringResource(R.string.replay_empty_desc),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
      )
    }
  }
}

private fun actionLabelBn(actionType: String, targetLabel: String): String {
  val verb = when (actionType) {
    "open_app" -> "অ্যাপ খোলা"
    "tap" -> "ট্যাপ"
    "type" -> "টাইপ"
    "scroll" -> "স্ক্রোল"
    "back" -> "পেছনে"
    "done" -> "সম্পন্ন"
    "blocked" -> "নিরাপদ ব্লক"
    "pause_sensitive", "pause_for_user" -> "পজ (তোর পালা)"
    "permission_denied" -> "অনুমতি বাতিল"
    else -> actionType
  }
  return if (targetLabel.isNotBlank()) "$verb • $targetLabel" else verb
}

private fun formatTimestamp(ms: Long): String {
  if (ms <= 0L) return ""
  return runCatching {
    SimpleDateFormat("d MMM, h:mm a", Locale.getDefault()).format(Date(ms))
  }.getOrDefault("")
}
