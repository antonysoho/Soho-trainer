package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Backpack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.PokeGameCatalog
import com.example.data.model.PokeGameState
import com.example.ui.theme.NothingChalk
import com.example.ui.theme.NothingRed
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun TrainerActivityScreen(
  state: PokeGameState,
  hasNotificationPermission: Boolean,
  onRequestNotificationPermission: () -> Unit,
  onClaimQuest: (String) -> Unit,
  onMarkAllRead: () -> Unit,
  onSetScreensaver: (Int) -> Unit,
) {
  val quests = remember(state) { PokeGameCatalog.buildDailyQuests(state) }
  val formatter = remember { SimpleDateFormat("dd MMM · HH:mm", Locale.getDefault()) }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    // 1. Backpack & Notification Permission Status
    item {
      Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
      ) {
        Column(modifier = Modifier.padding(16.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Backpack, contentDescription = null, tint = NothingRed)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Рюкзак тренера", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
          }
          Spacer(modifier = Modifier.height(10.dp))
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            InventoryChip("Малина", state.inventory.razzBerries, Modifier.weight(1f))
            InventoryChip("Пинап", state.inventory.pinapBerries, Modifier.weight(1f))
            InventoryChip("Ред. конф.", state.inventory.rareCandies, Modifier.weight(1f))
          }
          if (!hasNotificationPermission) {
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedButton(onClick = onRequestNotificationPermission, modifier = Modifier.fillMaxWidth()) {
              Icon(Icons.Rounded.Notifications, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("Включить системные уведомления об эволюции")
            }
          }
        }
      }
    }

    // 2. Daily Quests
    item {
      Text(
        text = "Ежедневные задания тренера",
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
      )
    }

    items(quests, key = { it.id }) { q ->
      val ready = !q.claimed && q.progress >= q.target
      Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, if (ready) NothingRed else MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
      ) {
        Column(modifier = Modifier.padding(14.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Text(q.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            Text("${q.progress}/${q.target}", style = MaterialTheme.typography.labelLarge, color = NothingRed)
          }
          Spacer(modifier = Modifier.height(4.dp))
          Text(q.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
          Spacer(modifier = Modifier.height(8.dp))
          LinearProgressIndicator(
            progress = { (q.progress.toFloat() / q.target.coerceAtLeast(1)).coerceIn(0f, 1f) },
            color = if (q.claimed) Color(0xFF00C896) else NothingRed,
            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
          )
          Spacer(modifier = Modifier.height(8.dp))
          Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text(q.rewardLabel, style = MaterialTheme.typography.labelMedium, modifier = Modifier.weight(1f))
            if (q.claimed) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = Color(0xFF00C896), modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Получено", style = MaterialTheme.typography.labelMedium, color = Color(0xFF00C896))
              }
            } else {
              Button(
                onClick = { onClaimQuest(q.id) },
                enabled = ready,
                colors = ButtonDefaults.buttonColors(containerColor = NothingRed, contentColor = NothingChalk),
              ) {
                Text("Забрать")
              }
            }
          }
        }
      }
    }

    // 3. In-App Notifications Inbox (Evolution unlocks & milestones)
    item {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
      ) {
        Text(
          text = "Уведомления в приложении (${state.notifications.size})",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          modifier = Modifier.weight(1f),
        )
        if (state.notifications.any { !it.isRead }) {
          OutlinedButton(onClick = onMarkAllRead) {
            Text("Прочитать всё")
          }
        }
      }
    }

    if (state.notifications.isEmpty()) {
      item {
        Surface(
          shape = RoundedCornerShape(18.dp),
          color = MaterialTheme.colorScheme.surfaceContainer,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
          modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
        ) {
          Text(
            text = "Здесь появятся уведомления об открытии новых форм эволюции через 24 часа и новых поимках.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(16.dp),
          )
        }
      }
    } else {
      items(state.notifications, key = { it.id }) { note ->
        Surface(
          shape = RoundedCornerShape(18.dp),
          color = MaterialTheme.colorScheme.surfaceContainerHigh,
          border = BorderStroke(1.dp, if (!note.isRead) NothingRed else MaterialTheme.colorScheme.outline),
          modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
        ) {
          Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            PokemonSpriteThumb(note.dexNumber, 44)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                if (!note.isRead) {
                  Box(modifier = Modifier.size(7.dp).background(NothingRed, CircleShape))
                  Spacer(modifier = Modifier.width(6.dp))
                }
                Text(note.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
              }
              Text(note.message, style = MaterialTheme.typography.bodyMedium)
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                text = formatter.format(Date(note.timestampMillis)),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            if (state.caughtEntries.containsKey(note.dexNumber) && state.screensaverDexNumber != note.dexNumber) {
              OutlinedButton(onClick = { onSetScreensaver(note.dexNumber) }) {
                Text("На виджет")
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun InventoryChip(label: String, count: Int, modifier: Modifier = Modifier) {
  Surface(
    shape = RoundedCornerShape(14.dp),
    color = MaterialTheme.colorScheme.surfaceContainerHigh,
    modifier = modifier,
  ) {
    Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
      Text("×$count", style = MaterialTheme.typography.titleLarge, color = NothingRed, fontWeight = FontWeight.Bold)
      Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
  }
}
