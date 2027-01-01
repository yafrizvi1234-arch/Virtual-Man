package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.SentimentVeryDissatisfied
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.SportsCricket
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.DiaryEntry
import com.example.data.HealthStatus
import com.example.data.VirtualFriendUpdate
import com.example.data.VirtualLifeState
import com.example.data.WeatherType
import com.example.ui.components.VirtualRoomCanvas

/**
 * Read-only autonomous room observer: weather, lamp, sleep, and furniture are all
 * managed by Virtual Man himself without manual control buttons.
 */
@Composable
fun RoomSceneObserverCard(life: VirtualLifeState) {
  Card(
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column {
      VirtualRoomCanvas(
        life = life,
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)),
      )
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Icon(
            imageVector = if (life.isSleeping) Icons.Rounded.Bedtime else Icons.Rounded.WbSunny,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(16.dp),
          )
          Text(
            text = if (life.isSleeping) "রাত হয়েছে, লাইট নিভিয়ে ঘুমাচ্ছে" else life.currentActivity.labelBn,
            style = MaterialTheme.typography.labelMedium,
          )
        }
        Surface(
          color = MaterialTheme.colorScheme.secondaryContainer,
          shape = RoundedCornerShape(999.dp),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Icon(
              imageVector = when (life.weather) {
                WeatherType.RAINY -> Icons.Rounded.WaterDrop
                WeatherType.CLEAR_NIGHT -> Icons.Rounded.Bedtime
                else -> Icons.Rounded.Cloud
              },
              contentDescription = life.weather.labelBn,
              tint = MaterialTheme.colorScheme.onSecondaryContainer,
              modifier = Modifier.size(13.dp),
            )
            Text(
              text = life.weather.labelBn,
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSecondaryContainer,
            )
          }
        }
      }
    }
  }
}

@Composable
fun HealthAndGoalObserverCards(life: VirtualLifeState) {
  Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
    // Health Card (self-managed)
    Card(
      shape = RoundedCornerShape(18.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(
        modifier = Modifier.padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          Icon(
            Icons.Rounded.Favorite,
            contentDescription = "স্বাস্থ্য",
            tint = if (life.healthStatus == HealthStatus.HEALTHY) Color(0xFF16A34A) else Color(0xFFEA580C),
          )
          Text(
            text = "স্বাস্থ্য: ${life.healthStatus.labelBn} (${life.health}%)",
            style = MaterialTheme.typography.titleSmall,
          )
        }
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .height(8.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant),
        ) {
          Box(
            modifier = Modifier
              .fillMaxWidth(life.health.coerceIn(0, 100) / 100f)
              .height(8.dp)
              .clip(RoundedCornerShape(4.dp))
              .background(if (life.health >= 65) Color(0xFF16A34A) else Color(0xFFEA580C)),
          )
        }
        Text(
          text = "অসুস্থ লাগলে সে নিজেই আদা-পানি বা ওষুধ কিনে খাবে এবং বিশ্রাম নেবে।",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }

    // Savings Goal Card (self-managed)
    val goal = life.goal
    val progress = (goal.savedTaka.toFloat() / goal.targetTaka.coerceAtLeast(1)).coerceIn(0f, 1f)
    Card(
      shape = RoundedCornerShape(18.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)),
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(
        modifier = Modifier.padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          Icon(Icons.Rounded.Savings, contentDescription = "সঞ্চয় লক্ষ্য", tint = MaterialTheme.colorScheme.primary)
          Text("তার নিজের স্বপ্ন ও সঞ্চয়", style = MaterialTheme.typography.titleSmall)
        }
        Text(
          text = "${goal.titleBn}: ৳ ${goal.savedTaka} / ৳ ${goal.targetTaka}",
          style = MaterialTheme.typography.bodyMedium,
          fontWeight = FontWeight.SemiBold,
        )
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .height(9.dp)
            .clip(RoundedCornerShape(5.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant),
        ) {
          Box(
            modifier = Modifier
              .fillMaxWidth(progress)
              .height(9.dp)
              .clip(RoundedCornerShape(5.dp))
              .background(MaterialTheme.colorScheme.primary),
          )
        }
        Text(
          text = "নিজের আয় থেকে সে নিজেই একটু একটু করে টাকা জমাচ্ছে!",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}

@Composable
fun FriendsObserverSection(friends: List<VirtualFriendUpdate>) {
  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    Text(
      text = "তার ভার্চুয়াল বন্ধুদের সাথে নিজের আড্ডা",
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    friends.forEach { fr ->
      Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.padding(12.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text("${fr.friendNameBn} • ${fr.topicBn}", style = MaterialTheme.typography.titleSmall)
            Surface(
              color = MaterialTheme.colorScheme.secondaryContainer,
              shape = RoundedCornerShape(999.dp),
            ) {
              Text(
                fr.moodBn,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
              )
            }
          }
          Text(fr.messageBn, style = MaterialTheme.typography.bodySmall)
        }
      }
    }
  }
}

@Composable
fun DiaryCardItem(entry: DiaryEntry) {
  val icon = when (entry.doodleTag) {
    "tea" -> Icons.Rounded.LocalCafe
    "rain" -> Icons.Rounded.WaterDrop
    "cricket" -> Icons.Rounded.SportsCricket
    "sleep" -> Icons.Rounded.Bedtime
    "shop" -> Icons.Rounded.ShoppingBag
    "angry" -> Icons.Rounded.SentimentVeryDissatisfied
    "goal" -> Icons.Rounded.Star
    else -> Icons.Rounded.AutoStories
  }
  val tint = when (entry.doodleTag) {
    "tea" -> Color(0xFFB45309)
    "rain" -> Color(0xFF0EA5E9)
    "angry" -> Color(0xFFDC2626)
    "goal" -> Color(0xFFEAB308)
    else -> MaterialTheme.colorScheme.primary
  }

  Surface(
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier.padding(10.dp),
      verticalAlignment = Alignment.Top,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Box(
        modifier = Modifier
          .size(38.dp)
          .clip(CircleShape)
          .background(tint.copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(icon, contentDescription = entry.doodleTag, tint = tint, modifier = Modifier.size(20.dp))
      }
      Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(2.dp),
      ) {
        Text(
          text = "${entry.dateStr} • ${entry.weatherLabelBn}",
          style = MaterialTheme.typography.labelSmall,
          color = tint,
          fontWeight = FontWeight.SemiBold,
        )
        Text(entry.textBn, style = MaterialTheme.typography.bodySmall)
      }
    }
  }
}
