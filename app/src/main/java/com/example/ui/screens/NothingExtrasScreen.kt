package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddToHomeScreen
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.data.model.NothingClockState
import com.example.data.model.NothingNotesState
import com.example.data.model.NothingProgressMode
import com.example.data.model.NothingProgressState
import com.example.data.model.NothingQuickActionType
import com.example.data.model.NothingQuickPanelState
import com.example.ui.theme.NothingChalk
import com.example.ui.theme.NothingRed
import com.example.widgets.NothingClockWidgetReceiver
import com.example.widgets.NothingNotesWidgetReceiver
import com.example.widgets.NothingProgressWidgetReceiver
import com.example.widgets.NothingQuickWidgetReceiver

@Composable
fun NothingExtrasScreen(
  clockState: NothingClockState,
  notesState: NothingNotesState,
  progressState: NothingProgressState,
  quickState: NothingQuickPanelState,
  onUpdateClock: (String, Boolean) -> Unit,
  onToggleNote: (String) -> Unit,
  onAddNote: (String) -> Unit,
  onDeleteNote: (String) -> Unit,
  onSelectProgressMode: (NothingProgressMode) -> Unit,
  onUpdateCustomProgress: (String, Int, Int) -> Unit,
  onToggleQuickAction: (NothingQuickActionType) -> Unit,
  onPinWidget: (Class<*>, String) -> Unit,
) {
  var newNoteText by remember { mutableStateOf("") }
  var cityInput by remember(clockState.cityLabel) { mutableStateOf(clockState.cityLabel) }
  var customGoalLabel by remember(progressState.customLabel) { mutableStateOf(progressState.customLabel) }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    // 1. Nothing Clock Widget Settings
    item {
      NothingSectionCard(
        title = "NOTHING // ЧАСЫ",
        subtitle = "1×1 — 4×2 · Точечный шрифт и дата",
        onPinClick = { onPinWidget(NothingClockWidgetReceiver::class.java, "Nothing Часы") },
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          OutlinedTextField(
            value = cityInput,
            onValueChange = { cityInput = it },
            label = { Text("Подпись / город") },
            singleLine = true,
            modifier = Modifier.weight(1f),
          )
          Button(
            onClick = { onUpdateClock(cityInput, clockState.showDateLine) },
            colors = ButtonDefaults.buttonColors(containerColor = NothingRed, contentColor = NothingChalk),
          ) {
            Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("ОК")
          }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text("Показывать строку даты", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
          Switch(
            checked = clockState.showDateLine,
            onCheckedChange = { onUpdateClock(cityInput, it) },
          )
        }
      }
    }

    // 2. Nothing Notes Widget Settings
    item {
      NothingSectionCard(
        title = "NOTHING // ЗАМЕТКИ",
        subtitle = "Интерактивный чеклист с отметкой на экране",
        onPinClick = { onPinWidget(NothingNotesWidgetReceiver::class.java, "Nothing Заметки") },
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          OutlinedTextField(
            value = newNoteText,
            onValueChange = { newNoteText = it },
            label = { Text("Новая заметка") },
            singleLine = true,
            modifier = Modifier.weight(1f).testTag("nothing_note_input"),
          )
          Button(
            onClick = {
              if (newNoteText.isNotBlank()) {
                onAddNote(newNoteText)
                newNoteText = ""
              }
            },
            colors = ButtonDefaults.buttonColors(containerColor = NothingRed, contentColor = NothingChalk),
            modifier = Modifier.testTag("nothing_note_add_btn"),
          ) {
            Icon(Icons.Rounded.Add, contentDescription = "Добавить")
          }
        }

        Spacer(modifier = Modifier.height(10.dp))
        notesState.notes.forEach { note ->
          Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier =
              Modifier
                .fillMaxWidth()
                .padding(vertical = 3.dp)
                .clickable { onToggleNote(note.id) },
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Surface(
                shape = CircleShape,
                color = if (note.isDone) NothingRed else MaterialTheme.colorScheme.outline,
                modifier = Modifier.size(18.dp),
              ) {
                if (note.isDone) {
                  Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Check, contentDescription = null, tint = NothingChalk, modifier = Modifier.size(12.dp))
                  }
                }
              }
              Spacer(modifier = Modifier.width(10.dp))
              Text(
                text = note.text,
                style = MaterialTheme.typography.bodyMedium,
                textDecoration = if (note.isDone) TextDecoration.LineThrough else TextDecoration.None,
                color = if (note.isDone) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
              )
              IconButton(onClick = { onDeleteNote(note.id) }, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Удалить", tint = MaterialTheme.colorScheme.onSurfaceVariant)
              }
            }
          }
        }
      }
    }

    // 3. Nothing Dot-Matrix Progress Widget Settings
    item {
      NothingSectionCard(
        title = "NOTHING // ПРОГРЕСС-МАТРИЦА",
        subtitle = "Сетка 12×6 точек: День, Год или Личная цель",
        onPinClick = { onPinWidget(NothingProgressWidgetReceiver::class.java, "Nothing Прогресс") },
      ) {
        Row(
          modifier = Modifier.horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          NothingProgressMode.entries.forEach { mode ->
            FilterChip(
              selected = progressState.mode == mode,
              onClick = { onSelectProgressMode(mode) },
              label = { Text(mode.label) },
              colors =
                FilterChipDefaults.filterChipColors(
                  selectedContainerColor = NothingRed,
                  selectedLabelColor = NothingChalk,
                ),
            )
          }
        }

        if (progressState.mode == NothingProgressMode.CUSTOM_COUNTER) {
          Spacer(modifier = Modifier.height(10.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            OutlinedTextField(
              value = customGoalLabel,
              onValueChange = { customGoalLabel = it },
              label = { Text("Название цели") },
              singleLine = true,
              modifier = Modifier.weight(1f),
            )
            OutlinedButton(
              onClick = {
                onUpdateCustomProgress(customGoalLabel, progressState.customCurrent, progressState.customTarget)
              },
            ) {
              Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
            }
          }
          Spacer(modifier = Modifier.height(8.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "${progressState.customCurrent} / ${progressState.customTarget}",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              modifier = Modifier.weight(1f),
            )
            OutlinedButton(onClick = {
              onUpdateCustomProgress(customGoalLabel, (progressState.customCurrent - 5).coerceAtLeast(0), progressState.customTarget)
            }) { Text("-5") }
            Button(
              onClick = {
                onUpdateCustomProgress(customGoalLabel, (progressState.customCurrent + 5).coerceAtMost(progressState.customTarget), progressState.customTarget)
              },
              colors = ButtonDefaults.buttonColors(containerColor = NothingRed, contentColor = NothingChalk),
            ) { Text("+5") }
          }
        }
      }
    }

    // 4. Nothing Quick Tiles Widget Settings
    item {
      NothingSectionCard(
        title = "NOTHING // БЫСТРЫЕ ПЛИТКИ",
        subtitle = "Выберите кнопки для быстрого доступа (1×1 — 4×2)",
        onPinClick = { onPinWidget(NothingQuickWidgetReceiver::class.java, "Nothing Плитки") },
      ) {
        Row(
          modifier = Modifier.horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          NothingQuickActionType.entries.forEach { action ->
            val enabled = quickState.enabledActions.contains(action)
            FilterChip(
              selected = enabled,
              onClick = { onToggleQuickAction(action) },
              label = { Text("${action.shortCode} · ${action.label}") },
              colors =
                FilterChipDefaults.filterChipColors(
                  selectedContainerColor = NothingRed,
                  selectedLabelColor = NothingChalk,
                ),
            )
          }
        }
      }
    }
  }
}

@Composable
private fun NothingSectionCard(
  title: String,
  subtitle: String,
  onPinClick: () -> Unit,
  content: @Composable () -> Unit,
) {
  Surface(
    shape = RoundedCornerShape(26.dp),
    color = MaterialTheme.colorScheme.surfaceContainer,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
  ) {
    Column(modifier = Modifier.padding(18.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
          Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        OutlinedButton(onClick = onPinClick) {
          Icon(Icons.Rounded.AddToHomeScreen, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text("На экран")
        }
      }
      Spacer(modifier = Modifier.height(12.dp))
      content()
    }
  }
}
