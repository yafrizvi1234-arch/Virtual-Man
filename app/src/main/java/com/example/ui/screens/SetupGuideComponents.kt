package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun EasySetupChecklistCard(
  hasSavedKey: Boolean,
  isAccessibilityReady: Boolean,
  isAccessibilityEnabledInSettings: Boolean,
  hasOverlayPermission: Boolean,
  onOpenGeminiApiKeyPage: () -> Unit,
  onOpenAccessibilitySettings: () -> Unit,
  onOpenAppInfoSettings: () -> Unit,
  onOpenOverlaySettings: () -> Unit,
) {
  val doneCount = listOf(hasSavedKey, isAccessibilityReady, hasOverlayPermission).count { it }

  Card(
    shape = MaterialTheme.shapes.large,
    colors = CardDefaults.cardColors(
      containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.48f),
    ),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f)),
    modifier = Modifier
      .fillMaxWidth()
      .testTag("easy_setup_checklist_card"),
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "শুরু করার আগে সহজ ৩ ধাপ",
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onSurface,
          modifier = Modifier.weight(1f),
        )
        Surface(
          color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.16f),
          shape = RoundedCornerShape(999.dp),
        ) {
          Text(
            text = "$doneCount/৩ রেডি",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
          )
        }
      }

      // Step 1: Gemini API Key
      SetupStepRow(
        isDone = hasSavedKey,
        title = "১. Gemini API কী বসাও ও সেভ করো",
        subtitle = if (hasSavedKey) {
          "চমৎকার! API কী সেভ করা আছে।"
        } else {
          "নিচের ঘরে AIza... কী বসাও। না থাকলে এখান থেকে ফ্রি কী নাও:"
        },
        actionLabel = if (hasSavedKey) null else "কী নাও",
        actionIcon = true,
        onAction = onOpenGeminiApiKeyPage,
        testTag = "setup_get_api_key_button",
      )

      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))

      // Step 2: Accessibility Service
      Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        SetupStepRow(
          isDone = isAccessibilityReady,
          title = "২. অ্যাক্সেসিবিলিটি চালু করো",
          subtitle = when {
            isAccessibilityReady -> "সার্ভিস চালু ও কানেক্টেড!"
            isAccessibilityEnabledInSettings -> "চালু দেখাচ্ছে, কিন্তু কানেক্ট হয়নি। একবার OFF করে আবার ON করো।"
            else -> "সেটিংস → Installed/Downloaded apps → Virtual Man সহকারী → ON"
          },
          actionLabel = if (isAccessibilityReady) null else "খোলো",
          actionIcon = false,
          onAction = onOpenAccessibilitySettings,
          testTag = "setup_open_accessibility_button",
        )
        if (!isAccessibilityReady) {
          TextButton(
            onClick = onOpenAppInfoSettings,
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
            modifier = Modifier.testTag("setup_open_app_info_button"),
          ) {
            Text(
              text = "অপশন ধূসর/বন্ধ থাকলে? App Info খুলে উপরের ৩-ডট থেকে Allow restricted settings দাও →",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.secondary,
            )
          }
        }
      }

      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))

      // Step 3: Overlay permission
      SetupStepRow(
        isDone = hasOverlayPermission,
        title = "৩. ওভারলে অনুমতি দাও",
        subtitle = if (hasOverlayPermission) {
          "থামান বাটন ও লাল ট্যাপ বৃত্ত দেখানোর অনুমতি চালু!"
        } else {
          "এটা দিলে কাজের সময় স্ক্রিনে থামান বাটন ও লাল বৃত্ত দেখাবে।"
        },
        actionLabel = if (hasOverlayPermission) null else "চালু করো",
        actionIcon = false,
        onAction = onOpenOverlaySettings,
        testTag = "setup_open_overlay_button",
      )
    }
  }
}

@Composable
private fun SetupStepRow(
  isDone: Boolean,
  title: String,
  subtitle: String,
  actionLabel: String?,
  actionIcon: Boolean,
  onAction: () -> Unit,
  testTag: String,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Icon(
      imageVector = if (isDone) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
      contentDescription = null,
      tint = if (isDone) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary,
      modifier = Modifier.size(22.dp),
    )
    Column(
      modifier = Modifier.weight(1f),
      verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
      Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
    if (actionLabel != null) {
      OutlinedButton(
        onClick = onAction,
        shape = RoundedCornerShape(12.dp),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
        modifier = Modifier.testTag(testTag),
      ) {
        Text(text = actionLabel, style = MaterialTheme.typography.labelMedium)
        if (actionIcon) {
          Spacer(Modifier.width(4.dp))
          Icon(
            imageVector = Icons.Rounded.OpenInNew,
            contentDescription = null,
            modifier = Modifier.size(14.dp),
          )
        }
      }
    }
  }
}

@Composable
fun HowToUseCard(
  expanded: Boolean,
  onToggle: () -> Unit,
) {
  Card(
    shape = MaterialTheme.shapes.medium,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier = Modifier
      .fillMaxWidth()
      .clickable(onClick = onToggle)
      .testTag("how_to_use_card"),
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(
          imageVector = Icons.Rounded.HelpOutline,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(20.dp),
        )
        Text(
          text = "ব্যবহার করব কীভাবে? (৩০ সেকেন্ডে শেখো)",
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.onSurface,
          modifier = Modifier.weight(1f),
        )
        Icon(
          imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      AnimatedVisibility(
        visible = expanded,
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically(),
      ) {
        Column(
          modifier = Modifier.padding(top = 4.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Text(
            text = "১. উপরে ৩টা ধাপ সবুজ করো: Gemini API কী সেভ, অ্যাক্সেসিবিলিটি ON, আর ওভারলে ON।",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Text(
            text = "২. 'আজকের কাজ কী?' ঘরে সহজ করে বাংলায় বা ইংরেজিতে লেখো — অথবা নিচের যেকোনো উদাহরণ চিপে ট্যাপ করো।",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Text(
            text = "৩. 'শুরু করুন' চাপলে অ্যাপটি মিনিমাইজ হবে, আর উপরে ভাসমান Virtual Man কার্ড ও লাল ট্যাপ বৃত্ত দেখাবে।",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Text(
            text = "৪. যেকোনো সময় লাল 'থামান' বাটন চাপতে পারো। কাজ শেষে 'রিপ্লে' ট্যাবে গিয়ে ভার্চুয়াল ফোনে ভিডিওর মতো দেখো!",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }
  }
}
