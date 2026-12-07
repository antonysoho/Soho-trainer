package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.PokeGameCatalog
import com.example.data.model.PokeGameState
import com.example.data.model.PokemonAura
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
  onApplySpecialAura: (dexNumber: Int, aura: PokemonAura) -> Unit,
  onMarkAllRead: () -> Unit,
  onSetScreensaver: (Int) -> Unit,
  onExportBackup: () -> Unit,
  onImportBackup: () -> Unit,
  onOpenInstagram: () -> Unit,
) {
  val formatter = remember { SimpleDateFormat("dd MMM · HH:mm", Locale.getDefault()) }
  var showAuraPickerDialog by remember { mutableStateOf(false) }

  val unlockedAuras = remember(state.unlockedAuras) {
    state.unlockedAuras.filter { it != PokemonAura.NONE }
  }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    // 1. Special Variant Token Banner (if earned!)
    if (state.pendingSpecialVariantTokens > 0 && unlockedAuras.isNotEmpty()) {
      item {
        Surface(
          shape = RoundedCornerShape(22.dp),
          color = Color(0xFF2B210B),
          border = BorderStroke(1.5.dp, Color(0xFFFBBF24)),
          modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
        ) {
          Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = Color(0xFFFBBF24))
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = "Особая версия покемона (Токен ×${state.pendingSpecialVariantTokens})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = Color(0xFFFEF08A),
              )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
              text = "Награда за достижение! Выберите любого пойманного покемона и подарите ему особую светящуюся ауру.",
              style = MaterialTheme.typography.bodySmall,
              color = Color(0xFFFDE68A),
            )
            Spacer(modifier = Modifier.height(10.dp))
            Button(
              onClick = { showAuraPickerDialog = true },
              colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFBBF24), contentColor = Color(0xFF0E0F11)),
              modifier = Modifier.fillMaxWidth().testTag("open_special_aura_picker_btn"),
            ) {
              Text("Выбрать покемона и ауру")
            }
          }
        }
      }
    }

    // 2. Achievements & Rewards Catalog
    item {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
      ) {
        Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = NothingRed)
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = "Достижения и награды (${state.unlockedAchievementIds.size}/${PokeGameCatalog.achievementsCatalog.size})",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
        )
      }
    }

    items(PokeGameCatalog.achievementsCatalog, key = { it.id }) { ach ->
      val isUnlocked = state.unlockedAchievementIds.contains(ach.id)
      val progress = PokeGameCatalog.achievementProgress(state, ach)
      Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, if (isUnlocked) Color(0xFF00C896) else MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp).testTag("achievement_card_${ach.id}"),
      ) {
        Column(modifier = Modifier.padding(14.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
              text = ach.title,
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              modifier = Modifier.weight(1f),
            )
            if (isUnlocked) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = Color(0xFF00C896), modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Открыто", style = MaterialTheme.typography.labelMedium, color = Color(0xFF00C896), fontWeight = FontWeight.Bold)
              }
            } else {
              Text("$progress/${ach.target}", style = MaterialTheme.typography.labelLarge, color = NothingRed, fontWeight = FontWeight.Bold)
            }
          }
          Spacer(modifier = Modifier.height(4.dp))
          Text(ach.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
          Spacer(modifier = Modifier.height(8.dp))
          LinearProgressIndicator(
            progress = { (progress.toFloat() / ach.target.coerceAtLeast(1)).coerceIn(0f, 1f) },
            color = if (isUnlocked) Color(0xFF00C896) else NothingRed,
            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
          )
          Spacer(modifier = Modifier.height(6.dp))
          Text(
            text = "Награда: ${ach.rewardSummary}",
            style = MaterialTheme.typography.labelMedium,
            color = if (isUnlocked) Color(0xFF00C896) else MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.SemiBold,
          )
        }
      }
    }

    // 3. Backup Export & Import (.json)
    item {
      Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
      ) {
        Column(modifier = Modifier.padding(16.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Save, contentDescription = null, tint = NothingRed)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Бэкап коллекции (.json)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
          }
          Spacer(modifier = Modifier.height(6.dp))
          Text(
            text = "Выгрузите прогресс Покедекса, шапок, аур и достижений в файл, чтобы восстановить всё после обновления приложения.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Spacer(modifier = Modifier.height(10.dp))
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
              onClick = onExportBackup,
              colors = ButtonDefaults.buttonColors(containerColor = NothingRed, contentColor = NothingChalk),
              modifier = Modifier.weight(1f).testTag("export_backup_btn"),
            ) {
              Icon(Icons.Rounded.Upload, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("Выгрузить")
            }
            OutlinedButton(
              onClick = onImportBackup,
              modifier = Modifier.weight(1f).testTag("import_backup_btn"),
            ) {
              Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("Загрузить")
            }
          }
        }
      }
    }

    // 4. System Notification Toggle & Inbox
    item {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
      ) {
        Text(
          text = "Уведомления (${state.notifications.size})",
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

    if (!hasNotificationPermission) {
      item {
        OutlinedButton(
          onClick = onRequestNotificationPermission,
          modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
        ) {
          Icon(Icons.Rounded.Notifications, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text("Разрешить системные уведомления об эволюции")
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
            text = "Здесь будут храниться уведомления о 24-часовых эволюциях, редких поимках и открытых шапках.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(16.dp),
          )
        }
      }
    } else {
      items(state.notifications.take(15), key = { it.id }) { note ->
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
              Text(note.message, style = MaterialTheme.typography.bodySmall)
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                text = formatter.format(Date(note.timestampMillis)),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            if (state.caughtEntries.containsKey(note.dexNumber) && state.screensaverDexNumber != note.dexNumber) {
              OutlinedButton(onClick = { onSetScreensaver(note.dexNumber) }) {
                Text("На сейвер")
              }
            }
          }
        }
      }
    }

    // 5. Creator Section: Antony Soho (@antony.soho)
    item {
      Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp).testTag("creator_card"),
      ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
              modifier = Modifier.size(40.dp).background(NothingRed, CircleShape),
              contentAlignment = Alignment.Center,
            ) {
              Icon(Icons.Rounded.Person, contentDescription = null, tint = NothingChalk)
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text("О создателе", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
              Text("Antony Soho", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            }
          }
          Text(
            text = "Soho pokemon — коллекционный интерактивный виджет-скрисейвер с живыми эмоциями, редким спавном и кастомизацией.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          OutlinedButton(
            onClick = onOpenInstagram,
            modifier = Modifier.fillMaxWidth().testTag("creator_instagram_btn"),
          ) {
            Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp), tint = NothingRed)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Instagram · @antony.soho", fontWeight = FontWeight.Bold)
          }
        }
      }
    }
  }

  if (showAuraPickerDialog && unlockedAuras.isNotEmpty()) {
    SpecialVariantPickerDialog(
      state = state,
      unlockedAuras = unlockedAuras,
      onDismiss = { showAuraPickerDialog = false },
      onConfirm = { dex, aura ->
        onApplySpecialAura(dex, aura)
        showAuraPickerDialog = false
      },
    )
  }
}

@Composable
private fun SpecialVariantPickerDialog(
  state: PokeGameState,
  unlockedAuras: List<PokemonAura>,
  onDismiss: () -> Unit,
  onConfirm: (dexNumber: Int, aura: PokemonAura) -> Unit,
) {
  val caughtDexList = remember(state.caughtEntries) { state.caughtEntries.keys.sorted() }
  var selectedDex by remember { mutableIntStateOf(state.screensaverDexNumber) }
  var selectedAura by remember { mutableStateOf(unlockedAuras.first()) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Особая версия покемона", fontWeight = FontWeight.Bold) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("1. Выберите покемона из вашей коллекции:", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        Row(
          modifier = Modifier.horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          caughtDexList.forEach { dex ->
            val p = PokeGameCatalog.findByDex(dex)
            val isSel = selectedDex == dex
            Surface(
              shape = RoundedCornerShape(14.dp),
              color = if (isSel) NothingRed.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceContainerHigh,
              border = BorderStroke(if (isSel) 2.dp else 1.dp, if (isSel) NothingRed else MaterialTheme.colorScheme.outline),
              modifier = Modifier.clickable { selectedDex = dex },
            ) {
              Column(modifier = Modifier.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                PokemonSpriteThumb(dex, 42)
                Text(p.nameRu, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
              }
            }
          }
        }

        Text("2. Выберите особую ауру:", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        Row(
          modifier = Modifier.horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          unlockedAuras.forEach { aura ->
            FilterChip(
              selected = selectedAura == aura,
              onClick = { selectedAura = aura },
              leadingIcon = {
                Box(modifier = Modifier.size(10.dp).background(Color(aura.primaryHex), CircleShape))
              },
              label = { Text(aura.label) },
              colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Color(aura.primaryHex), selectedLabelColor = Color(0xFF0E0F11)),
            )
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = { onConfirm(selectedDex, selectedAura) },
        colors = ButtonDefaults.buttonColors(containerColor = NothingRed, contentColor = NothingChalk),
      ) {
        Text("Применить ауру")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text("Отмена")
      }
    },
  )
}
