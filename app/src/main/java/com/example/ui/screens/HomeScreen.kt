package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PauseCircle
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.AgentMode
import com.example.data.AgentUiState
import com.example.ui.theme.TapRed

@Composable
fun HomeScreen(
  agentState: AgentUiState,
  apiKeyInput: String,
  hasSavedKey: Boolean,
  taskInput: String,
  feedbackBanner: String?,
  onApiKeyChanged: (String) -> Unit,
  onSaveApiKey: () -> Unit,
  onClearApiKey: () -> Unit,
  onTaskChanged: (String) -> Unit,
  onQuickTaskSelected: (String) -> Unit,
  onStartClicked: () -> Unit,
  onStopClicked: () -> Unit,
  onApprovePermission: () -> Unit,
  onDenyPermission: () -> Unit,
  onResumeFromPause: () -> Unit,
  onOpenAccessibilitySettings: () -> Unit,
  onOpenOverlaySettings: () -> Unit,
  onOpenAppInfoSettings: () -> Unit,
  onOpenGeminiApiKeyPage: () -> Unit,
  onDismissFeedback: () -> Unit,
  onOpenReplayTab: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var showApiKey by rememberSaveable { mutableStateOf(false) }
  var showHowTo by rememberSaveable { mutableStateOf(false) }
  val scrollState = rememberScrollState()

  val isActive = agentState.mode == AgentMode.RUNNING ||
    agentState.mode == AgentMode.WAITING_PERMISSION ||
    agentState.mode == AgentMode.PAUSED_SENSITIVE_INPUT

  Box(
    modifier = modifier.fillMaxSize(),
    contentAlignment = Alignment.TopCenter,
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .widthIn(max = 620.dp)
        .verticalScroll(scrollState)
        .padding(horizontal = 16.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      // Hero Companion Card
      VirtualManHeroCard(
        agentState = agentState,
        onOpenReplayTab = onOpenReplayTab,
      )

      // Feedback banner (inline friendly Bengali toast)
      AnimatedVisibility(
        visible = feedbackBanner != null,
        enter = fadeIn() + expandVertically(spring()),
        exit = fadeOut() + shrinkVertically(),
      ) {
        if (feedbackBanner != null) {
          Surface(
            color = MaterialTheme.colorScheme.secondaryContainer,
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier.padding(start = 14.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(
                imageVector = Icons.Rounded.AutoAwesome,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.size(20.dp),
              )
              Spacer(Modifier.width(10.dp))
              Text(
                text = feedbackBanner,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.weight(1f),
              )
              IconButton(
                onClick = onDismissFeedback,
                modifier = Modifier.testTag("dismiss_feedback_button"),
              ) {
                Icon(
                  imageVector = Icons.Rounded.Close,
                  contentDescription = stringResource(R.string.overlay_stop),
                  tint = MaterialTheme.colorScheme.onSecondaryContainer,
                  modifier = Modifier.size(20.dp),
                )
              }
            }
          }
        }
      }

      // Easy 3-Step Setup Checklist (shows until all 3 steps are green!)
      val allReady = hasSavedKey && agentState.isServiceConnected && agentState.hasOverlayPermission
      if (!allReady) {
        EasySetupChecklistCard(
          hasSavedKey = hasSavedKey,
          isAccessibilityReady = agentState.isServiceConnected,
          isAccessibilityEnabledInSettings = agentState.isAccessibilityEnabledInSettings,
          hasOverlayPermission = agentState.hasOverlayPermission,
          onOpenGeminiApiKeyPage = onOpenGeminiApiKeyPage,
          onOpenAccessibilitySettings = onOpenAccessibilitySettings,
          onOpenAppInfoSettings = onOpenAppInfoSettings,
          onOpenOverlaySettings = onOpenOverlaySettings,
        )
      }

      // System readiness pills (Accessibility + Overlay)
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        ReadinessPill(
          isReady = agentState.isServiceConnected,
          readyText = stringResource(R.string.status_accessibility_on),
          notReadyText = stringResource(R.string.status_accessibility_off),
          icon = Icons.Rounded.AccessibilityNew,
          onClick = onOpenAccessibilitySettings,
          modifier = Modifier
            .weight(1f)
            .testTag("accessibility_status_pill"),
        )
        ReadinessPill(
          isReady = agentState.hasOverlayPermission,
          readyText = stringResource(R.string.status_overlay_on),
          notReadyText = stringResource(R.string.status_overlay_off),
          icon = Icons.Rounded.Layers,
          onClick = onOpenOverlaySettings,
          modifier = Modifier
            .weight(1f)
            .testTag("overlay_status_pill"),
        )
      }

      // Expandable simple Bengali How-To-Use Guide
      HowToUseCard(
        expanded = showHowTo,
        onToggle = { showHowTo = !showHowTo },
      )

      // Live Agent Control Card when active / paused / waiting for permission
      AnimatedVisibility(
        visible = agentState.mode != AgentMode.IDLE,
        enter = fadeIn() + expandVertically(spring()),
        exit = fadeOut() + shrinkVertically(),
      ) {
        LiveAgentStatusCard(
          agentState = agentState,
          onStopClicked = onStopClicked,
          onApprovePermission = onApprovePermission,
          onDenyPermission = onDenyPermission,
          onResumeFromPause = onResumeFromPause,
        )
      }

      // Gemini API Key Card
      Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Box(
              modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.primaryContainer),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Rounded.Key,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
              )
            }
            Text(
              text = stringResource(R.string.section_api_key),
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onSurface,
              modifier = Modifier.weight(1f),
            )
            if (hasSavedKey) {
              Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(999.dp),
              ) {
                Text(
                  text = stringResource(R.string.api_key_saved),
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onPrimaryContainer,
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
              }
            }
          }

          OutlinedTextField(
            value = apiKeyInput,
            onValueChange = onApiKeyChanged,
            placeholder = { Text(stringResource(R.string.api_key_placeholder)) },
            singleLine = true,
            visualTransformation = if (showApiKey) VisualTransformation.None else PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            trailingIcon = {
              IconButton(
                onClick = { showApiKey = !showApiKey },
                modifier = Modifier.testTag("toggle_api_key_visibility"),
              ) {
                Icon(
                  imageVector = if (showApiKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                  contentDescription = stringResource(R.string.cd_toggle_key_visibility),
                )
              }
            },
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("api_key_input"),
          )

          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = stringResource(R.string.api_key_helper),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
              if (hasSavedKey || apiKeyInput.isNotBlank()) {
                TextButton(
                  onClick = onClearApiKey,
                  modifier = Modifier.testTag("clear_api_key_button"),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                  )
                  Spacer(Modifier.width(4.dp))
                  Text(stringResource(R.string.btn_clear_key))
                }
              }
              OutlinedButton(
                onClick = onSaveApiKey,
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier.testTag("save_api_key_button"),
              ) {
                Icon(
                  imageVector = Icons.Rounded.Save,
                  contentDescription = null,
                  modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(4.dp))
                Text(stringResource(R.string.btn_save_key))
              }
            }
          }
        }
      }

      // Task Card + Start / Stop + Settings Buttons
      Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Box(
              modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.secondaryContainer),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Rounded.AutoAwesome,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(18.dp),
              )
            }
            Text(
              text = stringResource(R.string.section_task),
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onSurface,
            )
          }

          OutlinedTextField(
            value = taskInput,
            onValueChange = onTaskChanged,
            placeholder = { Text(stringResource(R.string.task_placeholder)) },
            minLines = 3,
            maxLines = 5,
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("task_input"),
          )

          // Quick Bengali Task Examples
          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
              text = stringResource(R.string.quick_tasks_label),
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            val q1 = stringResource(R.string.quick_task_1)
            val q2 = stringResource(R.string.quick_task_2)
            val q3 = stringResource(R.string.quick_task_3)
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              listOf(q1, q2, q3).forEachIndexed { idx, preset ->
                AssistChip(
                  onClick = { onQuickTaskSelected(preset) },
                  label = {
                    Text(
                      text = preset,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                      style = MaterialTheme.typography.labelSmall,
                    )
                  },
                  modifier = Modifier.testTag("quick_task_chip_$idx"),
                )
              }
            }
          }

          // Primary Start / Stop CTA
          if (isActive) {
            Button(
              onClick = onStopClicked,
              colors = ButtonDefaults.buttonColors(
                containerColor = TapRed,
                contentColor = Color.White,
              ),
              shape = RoundedCornerShape(16.dp),
              modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .testTag("stop_agent_button"),
            ) {
              Icon(imageVector = Icons.Rounded.Stop, contentDescription = null)
              Spacer(Modifier.width(8.dp))
              Text(
                text = stringResource(R.string.btn_stop),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
              )
            }
          } else {
            Button(
              onClick = onStartClicked,
              shape = RoundedCornerShape(16.dp),
              modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .testTag("start_agent_button"),
            ) {
              Icon(imageVector = Icons.Rounded.PlayArrow, contentDescription = null)
              Spacer(Modifier.width(8.dp))
              Text(
                text = stringResource(R.string.btn_start),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
              )
            }
          }

          Text(
            text = stringResource(R.string.max_steps_info),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )

          // Settings Action Buttons
          OutlinedButton(
            onClick = onOpenAccessibilitySettings,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
              .fillMaxWidth()
              .height(50.dp)
              .testTag("open_accessibility_settings_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.AccessibilityNew,
              contentDescription = null,
              modifier = Modifier.size(20.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text(
              text = stringResource(R.string.btn_open_accessibility),
              style = MaterialTheme.typography.labelLarge,
            )
          }

          if (!agentState.hasOverlayPermission) {
            OutlinedButton(
              onClick = onOpenOverlaySettings,
              shape = RoundedCornerShape(14.dp),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary),
              colors = ButtonDefaults.outlinedButtonColors(
                contentColor = MaterialTheme.colorScheme.secondary,
              ),
              modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("open_overlay_settings_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.Layers,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
              Spacer(Modifier.width(8.dp))
              Text(
                text = stringResource(R.string.btn_open_overlay),
                style = MaterialTheme.typography.labelLarge,
              )
            }
          }
        }
      }

      // Studio Footer
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(bottom = 12.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Icon(
          imageVector = Icons.Rounded.Security,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(15.dp),
        )
        Spacer(Modifier.width(6.dp))
        Text(
          text = "${stringResource(R.string.app_name)} • ${stringResource(R.string.studio_name)} • ${stringResource(R.string.personal_use_badge)}",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}

@Composable
private fun VirtualManHeroCard(
  agentState: AgentUiState,
  onOpenReplayTab: () -> Unit,
) {
  val bannerPreview = if (LocalInspectionMode.current) painterResource(R.drawable.img_hero_banner) else null
  val avatarPreview = if (LocalInspectionMode.current) painterResource(R.drawable.img_virtual_man_avatar) else null

  Box(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(24.dp)),
  ) {
    AsyncImage(
      model = R.drawable.img_hero_banner,
      contentDescription = stringResource(R.string.cd_hero_banner),
      placeholder = bannerPreview,
      error = bannerPreview,
      contentScale = ContentScale.Crop,
      modifier = Modifier.matchParentSize(),
    )

    Box(
      modifier = Modifier
        .matchParentSize()
        .background(
          Brush.horizontalGradient(
            colors = listOf(
              Color(0xD9062A26),
              Color(0x990A3E39),
              Color(0x66062A26),
            )
          )
        ),
    )

    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(18.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Box(
        modifier = Modifier
          .size(78.dp)
          .clip(CircleShape)
          .border(2.5.dp, Color(0xCCFFFFFF), CircleShape)
          .background(Color(0xFFE6F4F1)),
      ) {
        AsyncImage(
          model = R.drawable.img_virtual_man_avatar,
          contentDescription = stringResource(R.string.cd_virtual_man_avatar),
          placeholder = avatarPreview,
          error = avatarPreview,
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxSize(),
        )
      }

      Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.headlineSmall,
            color = Color.White,
          )
          Surface(
            color = Color(0x33FFFFFF),
            shape = RoundedCornerShape(999.dp),
          ) {
            Text(
              text = stringResource(R.string.studio_name),
              style = MaterialTheme.typography.labelSmall,
              color = Color(0xFFFDE68A),
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
            )
          }
        }
        Text(
          text = agentState.statusMessageBn.ifBlank { stringResource(R.string.hero_subtitle) },
          style = MaterialTheme.typography.bodyMedium,
          color = Color(0xFFEBF7F5),
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
        if (agentState.lastSessionId != null && agentState.mode == AgentMode.DONE) {
          TextButton(
            onClick = onOpenReplayTab,
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
          ) {
            Text(
              text = "ভার্চুয়াল ফোনে রিপ্লে দেখ →",
              style = MaterialTheme.typography.labelMedium,
              color = Color(0xFFFDE68A),
            )
          }
        }
      }
    }
  }
}

@Composable
private fun ReadinessPill(
  isReady: Boolean,
  readyText: String,
  notReadyText: String,
  icon: ImageVector,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val bg = if (isReady) {
    MaterialTheme.colorScheme.primaryContainer
  } else {
    MaterialTheme.colorScheme.errorContainer
  }
  val fg = if (isReady) {
    MaterialTheme.colorScheme.onPrimaryContainer
  } else {
    MaterialTheme.colorScheme.onErrorContainer
  }

  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(14.dp),
    color = bg,
    modifier = modifier.height(50.dp),
  ) {
    Row(
      modifier = Modifier
        .fillMaxSize()
        .padding(horizontal = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Icon(
        imageVector = if (isReady) Icons.Rounded.CheckCircle else icon,
        contentDescription = null,
        tint = fg,
        modifier = Modifier.size(18.dp),
      )
      Text(
        text = if (isReady) readyText else notReadyText,
        style = MaterialTheme.typography.labelMedium,
        color = fg,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
private fun LiveAgentStatusCard(
  agentState: AgentUiState,
  onStopClicked: () -> Unit,
  onApprovePermission: () -> Unit,
  onDenyPermission: () -> Unit,
  onResumeFromPause: () -> Unit,
) {
  val accentColor = when (agentState.mode) {
    AgentMode.WAITING_PERMISSION, AgentMode.PAUSED_SENSITIVE_INPUT -> MaterialTheme.colorScheme.secondary
    AgentMode.BLOCKED_APP, AgentMode.ERROR -> TapRed
    else -> MaterialTheme.colorScheme.primary
  }
  val titleBn = when (agentState.mode) {
    AgentMode.WAITING_PERMISSION -> stringResource(R.string.overlay_permission_title)
    AgentMode.PAUSED_SENSITIVE_INPUT -> stringResource(R.string.overlay_paused_title)
    AgentMode.BLOCKED_APP -> stringResource(R.string.overlay_blocked_title)
    AgentMode.DONE -> "মিশন কমপ্লিট!"
    AgentMode.ERROR -> "একটু ঝামেলা হয়েছে"
    else -> "ধাপ ${agentState.stepNumber}/${agentState.maxSteps}"
  }

  Card(
    shape = MaterialTheme.shapes.large,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.5.dp, accentColor),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
          imageVector = when (agentState.mode) {
            AgentMode.WAITING_PERMISSION -> Icons.Rounded.WarningAmber
            AgentMode.PAUSED_SENSITIVE_INPUT -> Icons.Rounded.PauseCircle
            AgentMode.BLOCKED_APP -> Icons.Rounded.Security
            else -> Icons.Rounded.AutoAwesome
          },
          contentDescription = null,
          tint = accentColor,
          modifier = Modifier.size(22.dp),
        )
        Spacer(Modifier.width(8.dp))
        Text(
          text = titleBn,
          style = MaterialTheme.typography.titleMedium,
          color = accentColor,
          modifier = Modifier.weight(1f),
        )
        Surface(
          color = accentColor.copy(alpha = 0.14f),
          shape = RoundedCornerShape(999.dp),
        ) {
          Text(
            text = "${agentState.stepNumber}/${agentState.maxSteps}",
            style = MaterialTheme.typography.labelSmall,
            color = accentColor,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
          )
        }
      }

      if (agentState.mode == AgentMode.RUNNING) {
        LinearProgressIndicator(
          progress = { (agentState.stepNumber.toFloat() / agentState.maxSteps.coerceAtLeast(1)).coerceIn(0f, 1f) },
          modifier = Modifier
            .fillMaxWidth()
            .height(6.dp)
            .clip(RoundedCornerShape(4.dp)),
        )
      }

      Text(
        text = agentState.statusMessageBn,
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurface,
      )

      when (agentState.mode) {
        AgentMode.WAITING_PERMISSION -> {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Button(
              onClick = onApprovePermission,
              modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .testTag("home_permission_allow"),
            ) {
              Text(stringResource(R.string.overlay_allow))
            }
            OutlinedButton(
              onClick = onDenyPermission,
              modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .testTag("home_permission_deny"),
            ) {
              Text(stringResource(R.string.overlay_deny))
            }
          }
        }
        AgentMode.PAUSED_SENSITIVE_INPUT -> {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Button(
              onClick = onResumeFromPause,
              modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .testTag("home_resume_button"),
            ) {
              Text(stringResource(R.string.overlay_resume))
            }
            Button(
              onClick = onStopClicked,
              colors = ButtonDefaults.buttonColors(containerColor = TapRed, contentColor = Color.White),
              modifier = Modifier
                .height(48.dp)
                .testTag("home_stop_paused_button"),
            ) {
              Text(stringResource(R.string.btn_stop))
            }
          }
        }
        AgentMode.RUNNING -> {
          Button(
            onClick = onStopClicked,
            colors = ButtonDefaults.buttonColors(containerColor = TapRed, contentColor = Color.White),
            modifier = Modifier
              .fillMaxWidth()
              .height(48.dp)
              .testTag("live_card_stop_button"),
          ) {
            Icon(Icons.Rounded.Stop, contentDescription = null)
            Spacer(Modifier.width(6.dp))
            Text(stringResource(R.string.btn_stop))
          }
        }
        else -> Unit
      }
    }
  }
}
