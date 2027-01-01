package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.agent.BengaliSttListener
import com.example.data.ChatMessage
import com.example.data.CompanionMemory
import com.example.data.FaceEmotion
import com.example.data.TimeOfDayMood
import com.example.data.VirtualLifeState
import com.example.ui.components.VirtualManFace
import com.example.ui.theme.TapRed
import java.io.ByteArrayOutputStream
import java.io.File
import kotlinx.coroutines.delay

@Composable
fun ChatScreen(
  memory: CompanionMemory,
  virtualLife: VirtualLifeState = VirtualLifeState(),
  isThinking: Boolean,
  isSpeaking: Boolean,
  callsEnabled: Boolean,
  onSendMessage: (text: String, imageJpegBytes: ByteArray?) -> Unit,
  onToggleTts: () -> Unit,
  onToggleCalls: (Boolean) -> Unit,
  onTestCall: () -> Unit,
  onFacePoked: () -> Unit,
  onOpenLifeTab: () -> Unit = {},
  onClearMemoryConfirmed: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  var draftText by remember { mutableStateOf("") }
  var pendingImageBytes by remember { mutableStateOf<ByteArray?>(null) }
  var pendingPreviewBitmap by remember { mutableStateOf<Bitmap?>(null) }
  var clearArmed by remember { mutableStateOf(false) }
  var showFacts by remember { mutableStateOf(false) }
  var voiceNotice by remember { mutableStateOf<String?>(null) }

  val listState = rememberLazyListState()
  val timeMood = remember { TimeOfDayMood.current() }

  // Bengali Speech-to-Text listener for natural two-way voice chat
  val sttListener = remember(context) {
    BengaliSttListener(
      context = context,
      onFinalText = { spoken ->
        voiceNotice = null
        draftText = ""
        onSendMessage(spoken, pendingImageBytes)
        pendingImageBytes = null
        pendingPreviewBitmap = null
      },
      onPartialText = { partial ->
        draftText = partial
      },
      onErrorBn = { err ->
        voiceNotice = err
      },
    )
  }
  val isListening by sttListener.isListening.collectAsState()

  DisposableEffect(sttListener) {
    onDispose { sttListener.destroy() }
  }

  // Runtime permission launcher for RECORD_AUDIO
  val micPermissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission(),
  ) { granted ->
    if (granted) {
      voiceNotice = null
      sttListener.startListening()
    } else {
      voiceNotice = "কথা বলতে হলে মাইক্রোফোনের অনুমতি লাগবে ভাই!"
    }
  }

  // Runtime permission launcher for POST_NOTIFICATIONS (Android 13+)
  val notifPermissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission(),
  ) { granted ->
    onToggleCalls(granted)
    if (!granted) {
      voiceNotice = "নোটিফিকেশন অনুমতি বন্ধ থাকলে আমি তোমাকে ডাকতে পারব না!"
    }
  }

  // Auto-disarm double-tap Clear Memory button after 4 seconds
  LaunchedEffect(clearArmed) {
    if (clearArmed) {
      delay(4000L)
      clearArmed = false
    }
  }

  // Auto-clear brief voice notice
  LaunchedEffect(voiceNotice) {
    if (voiceNotice != null) {
      delay(3500L)
      voiceNotice = null
    }
  }

  // Auto-scroll to latest message
  LaunchedEffect(memory.messages.size, isThinking) {
    if (memory.messages.isNotEmpty()) {
      listState.animateScrollToItem(memory.messages.lastIndex)
    }
  }

  // Zero-permission Android Photo Picker
  val photoPickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia(),
  ) { uri: Uri? ->
    if (uri != null) {
      val compressed = runCatching {
        context.contentResolver.openInputStream(uri)?.use { stream ->
          val raw = BitmapFactory.decodeStream(stream) ?: return@use null
          val maxDim = 768
          val scale = minOf(maxDim.toFloat() / raw.width, maxDim.toFloat() / raw.height, 1f)
          val scaled = if (scale < 1f) {
            Bitmap.createScaledBitmap(
              raw,
              (raw.width * scale).toInt().coerceAtLeast(1),
              (raw.height * scale).toInt().coerceAtLeast(1),
              true,
            )
          } else {
            raw
          }
          val out = ByteArrayOutputStream()
          scaled.compress(Bitmap.CompressFormat.JPEG, 76, out)
          val bytes = out.toByteArray()
          if (scaled !== raw) raw.recycle()
          bytes to scaled
        }
      }.getOrNull()
      if (compressed != null) {
        pendingImageBytes = compressed.first
        pendingPreviewBitmap = compressed.second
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
        .widthIn(max = 620.dp),
    ) {
      // Animated Face Stage Header
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .background(
            Brush.verticalGradient(
              listOf(
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                MaterialTheme.colorScheme.background,
              )
            )
          )
          .padding(horizontal = 14.dp, vertical = 10.dp),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth(),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          // Controls row: Facts | TTS | Spontaneous Call | Clear Memory (scrolls cleanly on small phones)
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .horizontalScroll(rememberScrollState()),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Surface(
              onClick = { showFacts = !showFacts },
              shape = RoundedCornerShape(999.dp),
              color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
              modifier = Modifier.testTag("chat_facts_toggle"),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Icon(Icons.Rounded.Memory, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                Text("স্মৃতি (${memory.userFacts.size + memory.corrections.size})", style = MaterialTheme.typography.labelSmall)
              }
            }

            Surface(
              onClick = onToggleTts,
              shape = RoundedCornerShape(999.dp),
              color = if (memory.ttsEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
              modifier = Modifier.testTag("chat_tts_toggle"),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Icon(
                  imageVector = if (memory.ttsEnabled) Icons.Rounded.VolumeUp else Icons.Rounded.VolumeOff,
                  contentDescription = "বাংলা ভয়েস চালু বা বন্ধ",
                  tint = if (memory.ttsEnabled) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.size(16.dp),
                )
                Text(
                  text = if (memory.ttsEnabled) "ভয়েস অন" else "ভয়েস অফ",
                  style = MaterialTheme.typography.labelSmall,
                  color = if (memory.ttsEnabled) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }

            // Spontaneous Call ("নিজে থেকে ডাকবে") toggle
            Surface(
              onClick = {
                if (!callsEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                  val granted = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS,
                  ) == PackageManager.PERMISSION_GRANTED
                  if (granted) {
                    onToggleCalls(true)
                  } else {
                    notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                  }
                } else {
                  onToggleCalls(!callsEnabled)
                }
              },
              shape = RoundedCornerShape(999.dp),
              color = if (callsEnabled) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceVariant,
              modifier = Modifier.testTag("chat_calls_toggle"),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Icon(
                  imageVector = if (callsEnabled) Icons.Rounded.NotificationsActive else Icons.Rounded.NotificationsOff,
                  contentDescription = "নিজে থেকে ডাকবে",
                  tint = if (callsEnabled) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.size(16.dp),
                )
                Text(
                  text = if (callsEnabled) "ডাক অন" else "ডাক অফ",
                  style = MaterialTheme.typography.labelSmall,
                  color = if (callsEnabled) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }

            // Clear Memory (TAP TWICE!)
            Surface(
              onClick = {
                if (clearArmed) {
                  clearArmed = false
                  onClearMemoryConfirmed()
                } else {
                  clearArmed = true
                }
              },
              shape = RoundedCornerShape(999.dp),
              color = if (clearArmed) TapRed else MaterialTheme.colorScheme.surface,
              border = BorderStroke(1.dp, if (clearArmed) TapRed else MaterialTheme.colorScheme.outlineVariant),
              modifier = Modifier.testTag("chat_clear_memory_button"),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Icon(
                  imageVector = Icons.Rounded.DeleteSweep,
                  contentDescription = "মেমোরি মুছুন",
                  tint = if (clearArmed) Color.White else MaterialTheme.colorScheme.error,
                  modifier = Modifier.size(16.dp),
                )
                Text(
                  text = if (clearArmed) "নিশ্চিত? আবার চাপো" else "মেমোরি মুছুন",
                  style = MaterialTheme.typography.labelSmall,
                  color = if (clearArmed) Color.White else MaterialTheme.colorScheme.error,
                )
              }
            }
          }

          // Animated Character Face (tap to poke/pet! blinks, gazes, talks, sleeps!)
          VirtualManFace(
            emotion = memory.currentEmotion,
            isSpeaking = isSpeaking,
            isSleepy = timeMood.isSleepy,
            isListening = isListening,
            isThinking = isThinking,
            modifier = Modifier
              .size(124.dp)
              .clickable { onFacePoked() }
              .testTag("virtual_man_animated_face"),
          )

          // Live inner activity whisper ("what Virtual Man is doing right now")
          Text(
            text = memory.innerLife.currentActivityBn,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(bottom = 4.dp),
          )

          // Live mood / time-of-day / grudge / voice chips
          Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Surface(
              color = emotionChipColor(memory.currentEmotion).copy(alpha = 0.16f),
              shape = RoundedCornerShape(999.dp),
            ) {
              Text(
                text = "মুড: ${memory.currentEmotion.labelBn}",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = emotionChipColor(memory.currentEmotion),
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
              )
            }
            Surface(
              color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f),
              shape = RoundedCornerShape(999.dp),
            ) {
              Text(
                text = timeMood.labelBn,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
              )
            }
            if (isListening) {
              Surface(
                color = TapRed.copy(alpha = 0.16f),
                shape = RoundedCornerShape(999.dp),
              ) {
                Text(
                  text = "শুনছি…",
                  style = MaterialTheme.typography.labelSmall,
                  color = TapRed,
                  modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                )
              }
            } else if (memory.grudgeLevel > 0) {
              Surface(
                color = TapRed.copy(alpha = 0.14f),
                shape = RoundedCornerShape(999.dp),
              ) {
                Text(
                  text = "অভিমান চলছে…",
                  style = MaterialTheme.typography.labelSmall,
                  color = TapRed,
                  modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                )
              }
            } else if (isSpeaking) {
              Surface(
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
                shape = RoundedCornerShape(999.dp),
              ) {
                Text(
                  text = "কথা বলছে…",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                )
              }
            }
          }

          // Subtle live virtual life status chip (tap opens Virtual Phone -> Life)
          Surface(
            onClick = onOpenLifeTab,
            shape = RoundedCornerShape(999.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
              .padding(top = 6.dp)
              .testTag("chat_virtual_life_chip"),
          ) {
            Text(
              text = "ভার্চুয়াল ওয়ালেট: ৳ ${virtualLife.walletTaka}  •  পেট ভরা: ${virtualLife.hunger}%  •  ফোনে দেখো",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.primary,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            )
          }

          // Collapsible remembered facts, corrections & instant call preview button
          AnimatedVisibility(
            visible = showFacts,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically(),
          ) {
            Surface(
              shape = MaterialTheme.shapes.medium,
              color = MaterialTheme.colorScheme.surface,
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
              modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
            ) {
              Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                // Inner life micro-bars (Energy / Bond / Missing You)
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  InnerLifeMicroBar("এনার্জি", memory.innerLife.energy, MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                  InnerLifeMicroBar("বন্ধুত্ব", memory.innerLife.bond, MaterialTheme.colorScheme.secondary, Modifier.weight(1f))
                  InnerLifeMicroBar("মন টানছে", memory.innerLife.loneliness, Color(0xFFFB7185), Modifier.weight(1f))
                }
                if (memory.userFacts.isEmpty() && memory.corrections.isEmpty()) {
                  Text(
                    text = "তোর সম্পর্কে এখনো তেমন কিছু জানি না — আড্ডা দিলে তারিখসহ মনে রাখব!",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                } else {
                  Row(
                    modifier = Modifier
                      .fillMaxWidth()
                      .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                  ) {
                    memory.corrections.forEach { corr ->
                      Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(8.dp),
                      ) {
                        Text(
                          text = "সংশোধন (${corr.dateStr}): ${corr.text}",
                          style = MaterialTheme.typography.labelSmall,
                          color = MaterialTheme.colorScheme.onSecondaryContainer,
                          maxLines = 1,
                          overflow = TextOverflow.Ellipsis,
                          modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                      }
                    }
                    memory.userFacts.forEach { fact ->
                      Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(8.dp),
                      ) {
                        Text(
                          text = "${fact.dateStr}: ${fact.text}",
                          style = MaterialTheme.typography.labelSmall,
                          color = MaterialTheme.colorScheme.onPrimaryContainer,
                          maxLines = 1,
                          overflow = TextOverflow.Ellipsis,
                          modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                      }
                    }
                  }
                }
                OutlinedButton(
                  onClick = onTestCall,
                  shape = RoundedCornerShape(10.dp),
                  contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                  modifier = Modifier
                    .fillMaxWidth()
                    .testTag("chat_test_call_button"),
                ) {
                  Icon(Icons.Rounded.NotificationsActive, null, modifier = Modifier.size(16.dp))
                  Spacer(Modifier.width(6.dp))
                  Text("এখনই আমাকে ডাক দিয়ে দেখাও!", style = MaterialTheme.typography.labelMedium)
                }
              }
            }
          }
        }
      }

      // Brief friendly voice / permission notice
      AnimatedVisibility(visible = voiceNotice != null) {
        voiceNotice?.let { msg ->
          Surface(
            color = MaterialTheme.colorScheme.secondaryContainer,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text(
              text = msg,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSecondaryContainer,
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
            )
          }
        }
      }

      // Chat Messages List
      LazyColumn(
        state = listState,
        modifier = Modifier
          .weight(1f)
          .fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        items(memory.messages, key = { it.id }) { msg ->
          ChatBubbleRow(msg)
        }
        if (isThinking) {
          item(key = "thinking_row") {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.Start,
            ) {
              Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(18.dp, 18.dp, 18.dp, 4.dp),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                  Text("টাইপ করছে…", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
              }
            }
          }
        }
      }

      // Pending Image Preview Strip
      AnimatedVisibility(visible = pendingPreviewBitmap != null) {
        pendingPreviewBitmap?.let { bmp ->
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
              .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Image(
              bitmap = bmp.asImageBitmap(),
              contentDescription = "পাঠানোর ছবি",
              contentScale = ContentScale.Crop,
              modifier = Modifier
                .size(54.dp)
                .clip(RoundedCornerShape(10.dp)),
            )
            Text(
              text = "ছবি রেডি! কিছু লিখতে চাও নাকি পাঠিয়ে দেব?",
              style = MaterialTheme.typography.bodySmall,
              modifier = Modifier.weight(1f),
            )
            IconButton(
              onClick = {
                pendingImageBytes = null
                pendingPreviewBitmap = null
              },
              modifier = Modifier.testTag("chat_remove_pending_image"),
            ) {
              Icon(Icons.Rounded.Close, contentDescription = "ছবি বাদ দিন")
            }
          }
        }
      }

      // Input Composer Row (Photo Picker | Text Field | Voice Mic | Send)
      Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp, vertical = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          IconButton(
            onClick = {
              photoPickerLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
              )
            },
            modifier = Modifier.testTag("chat_pick_image_button"),
          ) {
            Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = "ছবি পাঠান", tint = MaterialTheme.colorScheme.primary)
          }

          OutlinedTextField(
            value = draftText,
            onValueChange = { draftText = it },
            placeholder = {
              Text(
                if (isListening) "বলো, শুনছি…" else "কিছু বলো…",
                style = MaterialTheme.typography.bodyMedium,
              )
            },
            maxLines = 3,
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier
              .weight(1f)
              .testTag("chat_message_input"),
          )

          // Bengali Speech-to-Text Mic Button
          FilledIconButton(
            onClick = {
              if (isListening) {
                sttListener.stopListening()
              } else {
                val hasMic = ContextCompat.checkSelfPermission(
                  context,
                  Manifest.permission.RECORD_AUDIO,
                ) == PackageManager.PERMISSION_GRANTED
                if (hasMic) {
                  sttListener.startListening()
                } else {
                  micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                }
              }
            },
            colors = IconButtonDefaults.filledIconButtonColors(
              containerColor = if (isListening) TapRed else MaterialTheme.colorScheme.secondaryContainer,
              contentColor = if (isListening) Color.White else MaterialTheme.colorScheme.onSecondaryContainer,
            ),
            modifier = Modifier
              .size(48.dp)
              .testTag("chat_mic_button"),
          ) {
            Icon(
              imageVector = if (isListening) Icons.Rounded.MicOff else Icons.Rounded.Mic,
              contentDescription = "ভয়েসে বলুন",
            )
          }

          FilledIconButton(
            onClick = {
              val clean = draftText.trim()
              val img = pendingImageBytes
              if (clean.isNotEmpty() || img != null) {
                onSendMessage(clean, img)
                draftText = ""
                pendingImageBytes = null
                pendingPreviewBitmap = null
              }
            },
            enabled = !isThinking && (draftText.isNotBlank() || pendingImageBytes != null),
            modifier = Modifier
              .size(48.dp)
              .testTag("chat_send_button"),
          ) {
            Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "পাঠান")
          }
        }
      }
    }
  }
}

@Composable
private fun ChatBubbleRow(message: ChatMessage) {
  val isUser = message.isFromUser
  val imgBitmap = remember(message.imagePath) {
    val path = message.imagePath
    if (path != null && File(path).exists()) {
      runCatching { BitmapFactory.decodeFile(path)?.asImageBitmap() }.getOrNull()
    } else {
      null
    }
  }

  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start,
  ) {
    Surface(
      color = if (isUser) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
      shape = RoundedCornerShape(
        topStart = 18.dp,
        topEnd = 18.dp,
        bottomStart = if (isUser) 18.dp else 4.dp,
        bottomEnd = if (isUser) 4.dp else 18.dp,
      ),
      border = if (isUser) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
      modifier = Modifier.widthIn(max = 285.dp),
    ) {
      Column(
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        if (imgBitmap != null) {
          Image(
            bitmap = imgBitmap,
            contentDescription = "পাঠানো ছবি",
            contentScale = ContentScale.Crop,
            modifier = Modifier
              .fillMaxWidth()
              .height(160.dp)
              .clip(RoundedCornerShape(12.dp)),
          )
        }
        if (message.text.isNotBlank()) {
          Text(
            text = message.text,
            style = MaterialTheme.typography.bodyLarge,
            color = if (isUser) Color.White else MaterialTheme.colorScheme.onSurface,
          )
        }
      }
    }
  }
}

@Composable
private fun InnerLifeMicroBar(
  label: String,
  value: Int,
  color: Color,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier = modifier,
    verticalArrangement = Arrangement.spacedBy(3.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
      Text("$value%", style = MaterialTheme.typography.labelSmall, color = color)
    }
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .height(5.dp)
        .clip(RoundedCornerShape(4.dp))
        .background(MaterialTheme.colorScheme.surfaceVariant),
    ) {
      Box(
        modifier = Modifier
          .fillMaxWidth((value.coerceIn(0, 100) / 100f))
          .height(5.dp)
          .clip(RoundedCornerShape(4.dp))
          .background(color),
      )
    }
  }
}

@Composable
private fun emotionChipColor(emotion: FaceEmotion): Color = when (emotion) {
  FaceEmotion.HAPPY -> MaterialTheme.colorScheme.primary
  FaceEmotion.SAD -> Color(0xFF3B82F6)
  FaceEmotion.SURPRISED -> MaterialTheme.colorScheme.secondary
  FaceEmotion.ANGRY -> TapRed
  FaceEmotion.NEUTRAL -> MaterialTheme.colorScheme.onSurfaceVariant
}
