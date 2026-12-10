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
import androidx.compose.material.icons.rounded.Language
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
import com.example.data.model.AppLanguage
import com.example.data.model.PokeGameCatalog
import com.example.data.model.PokeGameState
import com.example.data.model.PokemonAura
import com.example.ui.i18n.LocalAppStrings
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
  onSelectLanguage: (AppLanguage) -> Unit,
  onOpenInstagram: () -> Unit,
) {
  val strings = LocalAppStrings.current
  val formatter = remember(strings.lang) { SimpleDateFormat("dd MMM · HH:mm", Locale.getDefault()) }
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
    // 1. Special Variant Token Banner (if earned)
    if (state.pendingSpecialVariantTokens > 0 && unlockedAuras.isNotEmpty()) {
      item {
        Surface(
          shape = RoundedCornerShape(20.dp),
          color = Color(0xFF231C0B),
          border = BorderStroke(1.dp, Color(0xFFFBBF24).copy(alpha = 0.7f)),
          modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
        ) {
          Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = Color(0xFFFBBF24), modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = strings.specialTokenTitleFormat.format(state.pendingSpecialVariantTokens),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = Color(0xFFFEF08A),
              )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
              text = strings.specialTokenDesc,
              style = MaterialTheme.typography.bodySmall,
              color = Color(0xFFFDE68A),
            )
            Spacer(modifier = Modifier.height(10.dp))
            Button(
              onClick = { showAuraPickerDialog = true },
              shape = RoundedCornerShape(12.dp),
              colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFBBF24), contentColor = Color(0xFF0E0F11)),
              modifier = Modifier.fillMaxWidth().testTag("open_special_aura_picker_btn"),
            ) {
              Text(strings.chooseCompanionAuraBtn)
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
        Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = NothingRed, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = strings.achievementsTitleFormat.format(state.unlockedAchievementIds.size, PokeGameCatalog.achievementsCatalog.size),
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.SemiBold,
        )
      }
    }

    items(PokeGameCatalog.achievementsCatalog, key = { it.id }) { ach ->
      val isUnlocked = state.unlockedAchievementIds.contains(ach.id)
      val progress = PokeGameCatalog.achievementProgress(state, ach)
      Surface(
        shape = RoundedCornerShape(18.dp),
        color = Color(0xFF14161D),
        border = BorderStroke(0.9.dp, if (isUnlocked) Color(0xFF00C896).copy(alpha = 0.65f) else Color(0xFF262934)),
        modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp).testTag("achievement_card_${ach.id}"),
      ) {
        Column(modifier = Modifier.padding(14.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
              text = ach.localizedTitle(strings.lang),
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.SemiBold,
              modifier = Modifier.weight(1f),
            )
            if (isUnlocked) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = Color(0xFF00C896), modifier = Modifier.size(15.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(strings.unlockedBadge, style = MaterialTheme.typography.labelSmall, color = Color(0xFF00C896), fontWeight = FontWeight.Bold)
              }
            } else {
              Text("$progress/${ach.target}", style = MaterialTheme.typography.labelLarge, color = NothingRed, fontWeight = FontWeight.Bold)
            }
          }
          Spacer(modifier = Modifier.height(4.dp))
          Text(ach.localizedDesc(strings.lang), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
          Spacer(modifier = Modifier.height(8.dp))
          LinearProgressIndicator(
            progress = { (progress.toFloat() / ach.target.coerceAtLeast(1)).coerceIn(0f, 1f) },
            color = if (isUnlocked) Color(0xFF00C896) else NothingRed,
            modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp)),
          )
          Spacer(modifier = Modifier.height(6.dp))
          Text(
            text = "${strings.rewardPrefix} ${ach.localizedReward(strings.lang)}",
            style = MaterialTheme.typography.labelSmall,
            color = if (isUnlocked) Color(0xFF00C896) else MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }

    // 3. Minimalist Flagless Language Selector Card
    item {
      Surface(
        shape = RoundedCornerShape(18.dp),
        color = Color(0xFF14161D),
        border = BorderStroke(0.8.dp, Color(0xFF262934)),
        modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Language, contentDescription = null, tint = NothingRed, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(strings.appLanguageTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
          }
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            listOf(AppLanguage.RU to "Русский", AppLanguage.EN to "English").forEach { (lang, label) ->
              val selected = state.language == lang
              Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (selected) NothingRed else Color(0xFF1C1F28),
                border = BorderStroke(0.8.dp, if (selected) NothingRed else Color(0xFF2B2F3C)),
                modifier =
                  Modifier
                    .weight(1f)
                    .height(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onSelectLanguage(lang) }
                    .testTag("lang_chip_${lang.code}"),
              ) {
                Box(contentAlignment = Alignment.Center) {
                  Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = if (selected) NothingChalk else MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
            }
          }
        }
      }
    }

    // 4. Backup Export & Import (.json)
    item {
      Surface(
        shape = RoundedCornerShape(18.dp),
        color = Color(0xFF14161D),
        border = BorderStroke(0.8.dp, Color(0xFF262934)),
        modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
      ) {
        Column(modifier = Modifier.padding(16.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Save, contentDescription = null, tint = NothingRed, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(strings.backupTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
          }
          Spacer(modifier = Modifier.height(6.dp))
          Text(
            text = strings.backupDesc,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Spacer(modifier = Modifier.height(10.dp))
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
              onClick = onExportBackup,
              shape = RoundedCornerShape(12.dp),
              colors = ButtonDefaults.buttonColors(containerColor = NothingRed, contentColor = NothingChalk),
              modifier = Modifier.weight(1f).testTag("export_backup_btn"),
            ) {
              Icon(Icons.Rounded.Upload, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text(strings.exportBtn)
            }
            OutlinedButton(
              onClick = onImportBackup,
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier.weight(1f).testTag("import_backup_btn"),
            ) {
              Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text(strings.importBtn)
            }
          }
        }
      }
    }

    // 5. System Notification Toggle & Inbox
    item {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
      ) {
        Text(
          text = strings.notificationsTitleFormat.format(state.notifications.size),
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.SemiBold,
          modifier = Modifier.weight(1f),
        )
        if (state.notifications.any { !it.isRead }) {
          OutlinedButton(onClick = onMarkAllRead, shape = RoundedCornerShape(10.dp)) {
            Text(strings.markAllReadBtn)
          }
        }
      }
    }

    if (!hasNotificationPermission) {
      item {
        OutlinedButton(
          onClick = onRequestNotificationPermission,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
        ) {
          Icon(Icons.Rounded.Notifications, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text(strings.enablePushBtn)
        }
      }
    }

    if (state.notifications.isEmpty()) {
      item {
        Surface(
          shape = RoundedCornerShape(18.dp),
          color = Color(0xFF14161D),
          border = BorderStroke(0.8.dp, Color(0xFF262934)),
          modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
        ) {
          Text(
            text = strings.notificationsEmpty,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(16.dp),
          )
        }
      }
    } else {
      items(state.notifications.take(15), key = { it.id }) { note ->
        Surface(
          shape = RoundedCornerShape(18.dp),
          color = Color(0xFF14161D),
          border = BorderStroke(0.9.dp, if (!note.isRead) NothingRed else Color(0xFF262934)),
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
                Text(note.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
              }
              Text(note.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                text = formatter.format(Date(note.timestampMillis)),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            if (state.caughtEntries.containsKey(note.dexNumber) && state.screensaverDexNumber != note.dexNumber) {
              OutlinedButton(onClick = { onSetScreensaver(note.dexNumber) }, shape = RoundedCornerShape(10.dp)) {
                Text(strings.toSaverBtn)
              }
            }
          }
        }
      }
    }

    // 6. Creator Section: Antony Soho (@antony.soho)
    item {
      Surface(
        shape = RoundedCornerShape(18.dp),
        color = Color(0xFF14161D),
        border = BorderStroke(0.8.dp, Color(0xFF262934)),
        modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp).testTag("creator_card"),
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
              modifier = Modifier.size(38.dp).background(NothingRed, CircleShape),
              contentAlignment = Alignment.Center,
            ) {
              Icon(Icons.Rounded.Person, contentDescription = null, tint = NothingChalk, modifier = Modifier.size(20.dp))
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(strings.creatorLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
              Text("Antony Soho", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
          }
          Text(
            text = strings.creatorDesc,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          OutlinedButton(
            onClick = onOpenInstagram,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().testTag("creator_instagram_btn"),
          ) {
            Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp), tint = NothingRed)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Instagram · @antony.soho", fontWeight = FontWeight.SemiBold)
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
  val strings = LocalAppStrings.current
  val caughtDexList = remember(state.caughtEntries) { state.caughtEntries.keys.sorted() }
  var selectedDex by remember { mutableIntStateOf(state.screensaverDexNumber) }
  var selectedAura by remember { mutableStateOf(unlockedAuras.first()) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(strings.specialPickerTitle, fontWeight = FontWeight.Bold) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(strings.specialPickerStep1, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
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
                Text(p.displayName(strings.lang), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
              }
            }
          }
        }

        Text(strings.specialPickerStep2, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        val hasCurrentAura = (state.caughtEntries[selectedDex]?.specialAura ?: PokemonAura.NONE) != PokemonAura.NONE
        val auraChoices = if (hasCurrentAura) listOf(PokemonAura.NONE) + unlockedAuras else unlockedAuras
        Row(
          modifier = Modifier.horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          auraChoices.forEach { aura ->
            val chipColor = if (aura == PokemonAura.NONE) Color(0xFF9A9CA2) else Color(aura.primaryHex)
            FilterChip(
              selected = selectedAura == aura,
              onClick = { selectedAura = aura },
              leadingIcon = {
                Box(modifier = Modifier.size(10.dp).background(chipColor, CircleShape))
              },
              label = { Text(aura.localizedLabel(strings.lang)) },
              colors = FilterChipDefaults.filterChipColors(selectedContainerColor = chipColor, selectedLabelColor = Color(0xFF0E0F11)),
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
        Text(strings.applyAuraBtn)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text(strings.cancelBtn)
      }
    },
  )
}
