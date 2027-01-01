package com.example.ui.screens

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.SentimentSatisfied
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.agent.VirtualLifeEngine
import com.example.data.FaceEmotion
import com.example.data.ShopCategory
import com.example.data.TimeOfDayMood
import com.example.data.VirtualJob
import com.example.data.VirtualLifeCatalog
import com.example.data.VirtualLifeState
import com.example.data.VirtualShopItem
import com.example.ui.components.VirtualManBodyAvatar
import com.example.ui.theme.TapRed
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class LifeSubTab(val labelBn: String, val icon: ImageVector) {
  ROOM("রুম", Icons.Rounded.Home),
  WARDROBE("পোশাক ও জিনিস", Icons.Rounded.Checkroom),
  WELLNESS("স্বাস্থ্য ও স্বপ্ন", Icons.Rounded.Favorite),
  SOCIAL("বন্ধু ও ডায়েরি", Icons.Rounded.Group),
  REQUEST("তাকে বলো", Icons.Rounded.Work),
}

/**
 * Fully AUTONOMOUS Virtual Life dashboard:
 * The user does NOT press buttons to make him eat, sleep, work, shop, save, or change weather.
 * Virtual Man runs his entire virtual life himself in real time!
 * Like a real person, you can only TALK/REQUEST something — he may refuse stubbornly
 * if busy playing/sleeping, and only reluctantly comply (angrily, zero profanity) if scolded.
 */
@Composable
fun VirtualLifeScreen(
  life: VirtualLifeState,
  emotion: FaceEmotion,
  energy: Int,
  lastActionNotice: String?,
  onAskJob: (VirtualJob) -> Unit,
  onScoldOrBonk: () -> Unit,
  onApologize: () -> Unit,
  onBack: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var activeTab by remember { mutableStateOf(LifeSubTab.ROOM) }
  val timeMood = remember { TimeOfDayMood.current() }
  val timeFmt = remember { SimpleDateFormat("hh:mm a", Locale.getDefault()) }

  val pulse = rememberInfiniteTransition(label = "live_dot")
  val dotAlpha by pulse.animateFloat(
    initialValue = 0.35f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
    label = "dot_alpha",
  )

  val displayEmotion = when {
    life.angerLevel > 0 || life.pendingRefusedJobId != null -> FaceEmotion.ANGRY
    life.isSleeping -> FaceEmotion.NEUTRAL
    else -> emotion
  }

  Column(modifier = modifier.fillMaxSize()) {
    // Mini header inside virtual phone bezel
    Surface(
      color = MaterialTheme.colorScheme.surface,
      tonalElevation = 1.dp,
      modifier = Modifier.fillMaxWidth(),
    ) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 4.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        IconButton(onClick = onBack, modifier = Modifier.testTag("life_back_button")) {
          Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "পেছনে")
        }
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Virtual Man-এর জীবন",
            style = MaterialTheme.typography.titleMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
          ) {
            Box(
              modifier = Modifier
                .size(7.dp)
                .alpha(dotAlpha)
                .clip(CircleShape)
                .background(Color(0xFF16A34A)),
            )
            Text(
              text = "মনের খেয়ালে তৎক্ষণাৎ চলছে • ১০০% ভার্চুয়াল",
              style = MaterialTheme.typography.labelSmall,
              color = Color(0xFF16A34A),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
        Surface(
          color = MaterialTheme.colorScheme.primaryContainer,
          shape = RoundedCornerShape(999.dp),
          modifier = Modifier.padding(end = 8.dp),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Icon(
              Icons.Rounded.AccountBalanceWallet,
              contentDescription = "ভার্চুয়াল ওয়ালেট",
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(14.dp),
            )
            Text(
              text = "৳ ${life.walletTaka}",
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
          }
        }
      }
    }

    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(12.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      // Hero Full-Body Avatar Card (strictly self-dressed, self-fed, self-living!)
      item(key = "avatar_stage") {
        Card(
          shape = RoundedCornerShape(22.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .background(
                Brush.verticalGradient(
                  listOf(
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    MaterialTheme.colorScheme.surface,
                  )
                )
              )
              .padding(12.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              VirtualManBodyAvatar(
                life = life,
                emotion = displayEmotion,
                isSleepy = life.isSleeping || timeMood.isSleepy,
              )

              Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp),
              ) {
                Surface(
                  color = if (life.angerLevel > 0) TapRed.copy(alpha = 0.14f) else MaterialTheme.colorScheme.secondaryContainer,
                  shape = RoundedCornerShape(999.dp),
                ) {
                  Text(
                    text = if (life.angerLevel > 0) "রেগে আছি! (রাগ ${life.angerLevel}/3)" else life.currentActivity.labelBn,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (life.angerLevel > 0) TapRed else MaterialTheme.colorScheme.onSecondaryContainer,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                  )
                }

                LifeMeterRow("পেট ভরা", life.hunger, Color(0xFF0D9488))
                LifeMeterRow("এনার্জি", energy, Color(0xFFF59E0B))
                LifeMeterRow("স্বাস্থ্য", life.health, if (life.health >= 65) Color(0xFF16A34A) else Color(0xFFEA580C))

                Text(
                  text = "শেষ খাবার: ${life.lastMealNameBn}",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Text(
                  text = "আয়: ৳ ${life.totalEarned} • খরচ: ৳ ${life.totalSpent}",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        }
      }

      // Live Autonomous Thought Banner (what he JUST decided on his own!)
      if (!lastActionNotice.isNullOrBlank()) {
        item(key = "live_notice") {
          Surface(
            color = if (life.angerLevel > 0) TapRed.copy(alpha = 0.10f) else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text(
              text = "এই মুহূর্তে: $lastActionNotice",
              style = MaterialTheme.typography.bodySmall,
              color = if (life.angerLevel > 0) TapRed else MaterialTheme.colorScheme.onPrimaryContainer,
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            )
          }
        }
      }

      // Only show human-reaction buttons when he REFUSES a request or is ANGRY!
      if (life.pendingRefusalNoteBn != null || life.angerLevel > 0) {
        item(key = "refusal_reaction_row") {
          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (life.pendingRefusalNoteBn != null) {
              Surface(
                color = Color(0xFFFFF7ED),
                border = BorderStroke(1.dp, Color(0xFFFB923C)),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Row(
                  modifier = Modifier.padding(10.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = Color(0xFFEA580C))
                  Text(
                    text = life.pendingRefusalNoteBn,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF7C2D12),
                    modifier = Modifier.weight(1f),
                  )
                }
              }
            }
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              if (life.pendingRefusedJobId != null) {
                Button(
                  onClick = onScoldOrBonk,
                  colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEA580C)),
                  shape = RoundedCornerShape(12.dp),
                  modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("life_scold_button"),
                ) {
                  Text("মৃদু ধমক দাও!", maxLines = 1)
                }
              }
              if (life.angerLevel > 0) {
                OutlinedButton(
                  onClick = onApologize,
                  shape = RoundedCornerShape(12.dp),
                  modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("life_apologize_button"),
                ) {
                  Icon(Icons.Rounded.SentimentSatisfied, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(Modifier.width(4.dp))
                  Text("সরি বলো", maxLines = 1)
                }
              }
            }
          }
        }
      }

      // Scrollable observer sub-tabs
      item(key = "sub_tabs") {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          LifeSubTab.entries.forEach { tab ->
            val selected = activeTab == tab
            Surface(
              onClick = { activeTab = tab },
              shape = RoundedCornerShape(999.dp),
              color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
              modifier = Modifier.testTag("life_tab_${tab.name.lowercase()}"),
            ) {
              Row(
                modifier = Modifier
                  .height(48.dp)
                  .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
              ) {
                Icon(
                  imageVector = tab.icon,
                  contentDescription = tab.labelBn,
                  tint = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.size(16.dp),
                )
                Text(
                  text = tab.labelBn,
                  style = MaterialTheme.typography.labelMedium,
                  color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        }
      }

      when (activeTab) {
        LifeSubTab.ROOM -> {
          item(key = "room_observer") {
            RoomSceneObserverCard(life = life)
          }
          item(key = "room_note") {
            Text(
              text = "সে নিজেই সময়মতো ঘুম, খাবার, কাজ, আবহাওয়া আর রুম সাজানো ঠিক করে — তোমাকে কোনো বাটন চাপতে হবে না!",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          item(key = "recent_activity_hdr") {
            Text(
              text = "সাম্প্রতিক নিজে করা কাজ",
              style = MaterialTheme.typography.titleSmall,
              color = MaterialTheme.colorScheme.primary,
            )
          }
          items(life.logs.take(10), key = { it.id }) { entry ->
            LifeLogRow(entry = entry, timeFmt = timeFmt)
          }
        }

        LifeSubTab.WARDROBE -> {
          item(key = "wardrobe_info") {
            Text(
              text = "নিজের আয় দিয়ে সে নিজেই এগুলো কেনে ও পরে (তুমি কিনে দিচ্ছো না!)",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          val groups = listOf(
            ShopCategory.SHIRT to "শার্ট / পাঞ্জাবি",
            ShopCategory.PANT to "প্যান্ট",
            ShopCategory.ACCESSORY to "প্রয়োজনীয় জিনিস",
            ShopCategory.ROOM to "রুমের জিনিসপত্র",
          )
          groups.forEach { (category, label) ->
            item(key = "grp_${category.name}") {
              Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(top = 4.dp),
              )
            }
            val list = VirtualLifeCatalog.allItems.filter { it.category == category }
            items(list, key = { it.id }) { item ->
              val isOwned = item.id in life.ownedItemIds
              val isEquipped = item.id == life.equippedShirtId ||
                item.id == life.equippedPantId ||
                item.id == life.equippedAccessoryId
              ReadOnlyItemCard(item = item, isOwned = isOwned, isEquipped = isEquipped)
            }
          }
        }

        LifeSubTab.WELLNESS -> {
          item(key = "wellness_obs") {
            HealthAndGoalObserverCards(life = life)
          }
        }

        LifeSubTab.SOCIAL -> {
          item(key = "friends_obs") {
            FriendsObserverSection(friends = life.friendUpdates)
          }
          item(key = "diary_hdr") {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              modifier = Modifier.padding(top = 4.dp),
            ) {
              Icon(Icons.Rounded.AutoStories, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
              Text("ছবি-ডায়েরি ও স্মৃতি", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
            }
          }
          items(life.diaryEntries, key = { it.id }) { entry ->
            DiaryCardItem(entry)
          }
        }

        LifeSubTab.REQUEST -> {
          item(key = "request_info") {
            Surface(
              color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text(
                text = "এখানে তাকে শুধু অনুরোধ করতে পারো — সে তখন ক্রিকেট, গিটার, ঘুম বা পড়া নিয়ে ব্যস্ত থাকলে নিজের ইচ্ছায় 'না' বলবে! তখন মৃদু ধমক দিলে রাগ করে (গালি ছাড়া) করবে।",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.padding(10.dp),
              )
            }
          }
          items(VirtualLifeCatalog.jobs, key = { it.id }) { job ->
            Card(
              shape = RoundedCornerShape(16.dp),
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                  Text(job.titleBn, style = MaterialTheme.typography.titleSmall)
                  Text(
                    "সম্ভাব্য আয়: +৳ ${job.payTaka}",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFF16A34A),
                  )
                }
                OutlinedButton(
                  onClick = { onAskJob(job) },
                  shape = RoundedCornerShape(12.dp),
                  modifier = Modifier
                    .height(48.dp)
                    .testTag("life_ask_${job.id}"),
                ) {
                  Text("অনুরোধ করো", maxLines = 1)
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun ReadOnlyItemCard(
  item: VirtualShopItem,
  isOwned: Boolean,
  isEquipped: Boolean,
) {
  val statusText = when {
    isEquipped && item.category != ShopCategory.ROOM -> "এখন পরে আছে"
    isOwned && item.category == ShopCategory.ROOM -> "রুমে সাজানো"
    isOwned -> "কিনে রেখেছে"
    else -> "৳ ${item.priceTaka} • নিজেই কিনবে"
  }
  Surface(
    shape = RoundedCornerShape(16.dp),
    color = if (isEquipped) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f) else MaterialTheme.colorScheme.surface,
    border = BorderStroke(
      width = if (isEquipped) 1.5.dp else 1.dp,
      color = if (isEquipped) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
    ),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Box(
        modifier = Modifier
          .size(36.dp)
          .clip(RoundedCornerShape(10.dp))
          .background(Color(item.colorHex).copy(alpha = if (isOwned) 1f else 0.35f)),
        contentAlignment = Alignment.Center,
      ) {
        if (isOwned) {
          Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
        }
      }
      Column(modifier = Modifier.weight(1f)) {
        Text(item.nameBn, style = MaterialTheme.typography.titleSmall)
        Text(
          text = statusText,
          style = MaterialTheme.typography.labelSmall,
          color = if (isOwned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
          fontWeight = if (isOwned) FontWeight.SemiBold else FontWeight.Normal,
        )
      }
    }
  }
}

@Composable
private fun LifeLogRow(
  entry: com.example.data.LifeLogEntry,
  timeFmt: SimpleDateFormat,
) {
  Surface(
    shape = RoundedCornerShape(14.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier.padding(10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Box(
        modifier = Modifier
          .size(10.dp)
          .clip(CircleShape)
          .background(
            when {
              entry.amountDeltaTaka > 0 -> Color(0xFF16A34A)
              entry.amountDeltaTaka < 0 -> Color(0xFFEA580C)
              else -> MaterialTheme.colorScheme.primary
            }
          ),
      )
      Column(modifier = Modifier.weight(1f)) {
        Text(entry.textBn, style = MaterialTheme.typography.bodySmall)
        Text(
          text = timeFmt.format(Date(entry.timestampMs)),
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}

@Composable
private fun LifeMeterRow(
  label: String,
  value: Int,
  color: Color,
) {
  Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
      Text("$value%", style = MaterialTheme.typography.labelSmall, color = color, fontWeight = FontWeight.SemiBold)
    }
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .height(6.dp)
        .clip(RoundedCornerShape(4.dp))
        .background(MaterialTheme.colorScheme.surfaceVariant),
    ) {
      Box(
        modifier = Modifier
          .fillMaxWidth(value.coerceIn(0, 100) / 100f)
          .height(6.dp)
          .clip(RoundedCornerShape(4.dp))
          .background(color),
      )
    }
  }
}
