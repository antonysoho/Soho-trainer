package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.BatterySuiteState
import com.example.data.model.HealthMetricsState
import com.example.data.model.MediaSuiteState
import com.example.data.model.NothingClockState
import com.example.data.model.NothingNotesState
import com.example.data.model.NothingProgressState
import com.example.data.model.NothingQuickPanelState
import com.example.data.model.PhotoFrameState
import com.example.data.model.PokeGameCatalog
import com.example.data.model.PokeGameState
import com.example.ui.WidgetSizePreview
import com.example.ui.components.BatteryWidgetPreview
import com.example.ui.components.HealthFitbitWidgetPreview
import com.example.ui.components.MediaPlayerWidgetPreview
import com.example.ui.components.NothingClockWidgetPreview
import com.example.ui.components.NothingNotesWidgetPreview
import com.example.ui.components.NothingProgressWidgetPreview
import com.example.ui.components.NothingQuickWidgetPreview
import com.example.ui.components.PhotoFrameWidgetPreview
import com.example.ui.components.PokeCatchWidgetPreview
import com.example.ui.components.WidgetShowcaseFrame
import com.example.ui.theme.NothingChalk
import com.example.ui.theme.NothingRed
import com.example.widgets.BatteryWidgetReceiver
import com.example.widgets.HealthFitbitWidgetReceiver
import com.example.widgets.MediaPlayerWidgetReceiver
import com.example.widgets.NothingClockWidgetReceiver
import com.example.widgets.NothingNotesWidgetReceiver
import com.example.widgets.NothingProgressWidgetReceiver
import com.example.widgets.NothingQuickWidgetReceiver
import com.example.widgets.PhotoFrameWidgetReceiver
import com.example.widgets.PokeCatchWidgetReceiver

@Composable
fun StudioHubScreen(
  previewSize: WidgetSizePreview,
  photoState: PhotoFrameState,
  batteryState: BatterySuiteState,
  mediaState: MediaSuiteState,
  healthState: HealthMetricsState,
  pokeState: PokeGameState,
  clockState: NothingClockState,
  notesState: NothingNotesState,
  progressState: NothingProgressState,
  quickState: NothingQuickPanelState,
  onSelectPreviewSize: (WidgetSizePreview) -> Unit,
  onPinWidget: (Class<*>, String) -> Unit,
  onNavigateTab: (String) -> Unit,
  onStepPhoto: (Int) -> Unit,
  onMediaPlayPause: () -> Unit,
  onMediaPrev: () -> Unit,
  onMediaNext: () -> Unit,
  onPokeTap: () -> Unit,
  onPokeSpawnWild: () -> Unit,
  onToggleNote: (String) -> Unit,
  onCycleProgressMode: () -> Unit,
) {
  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    item {
      Surface(
        shape = RoundedCornerShape(26.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
      ) {
        Column(modifier = Modifier.padding(20.dp)) {
          Text(
            text = "NOTHING OS // PIXEL 11 PRO XL",
            style = MaterialTheme.typography.labelMedium,
            color = NothingRed,
          )
          Spacer(modifier = Modifier.height(6.dp))
          Text(
            text = "NOTHING WIDGET STUDIO",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
          )
          Spacer(modifier = Modifier.height(6.dp))
          Text(
            text = "9 виджетов в фирменной точечной эстетике Nothing: от плитки 1×1 до полной панели 4×4.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Spacer(modifier = Modifier.height(12.dp))
          Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            WidgetSizePreview.entries.forEach { preset ->
              FilterChip(
                selected = previewSize == preset,
                onClick = { onSelectPreviewSize(preset) },
                label = { Text(preset.label) },
                colors =
                  FilterChipDefaults.filterChipColors(
                    selectedContainerColor = NothingRed,
                    selectedLabelColor = NothingChalk,
                  ),
                modifier = Modifier.testTag("size_chip_${preset.name.lowercase()}"),
              )
            }
          }
        }
      }
    }

    // 1. Photo Frame
    item {
      Column(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
        WidgetShowcaseFrame(
          title = "1. Nothing Фоторамка",
          subtitle = "Галерея, расписание (${photoState.interval.label}) и облако",
          previewSize = previewSize,
          pinTag = "pin_photo_widget",
          onPinClick = { onPinWidget(PhotoFrameWidgetReceiver::class.java, "Nothing Фоторамка") },
          onOpenSettings = { onNavigateTab("photos") },
        ) {
          PhotoFrameWidgetPreview(state = photoState, previewSize = previewSize, onStep = onStepPhoto)
        }
      }
    }

    // 2. Battery Devices
    item {
      Column(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
        WidgetShowcaseFrame(
          title = "2. Nothing Батареи",
          subtitle = "Точечные кольца заряда (${batteryState.devices.size} устр.)",
          previewSize = previewSize,
          pinTag = "pin_battery_widget",
          onPinClick = { onPinWidget(BatteryWidgetReceiver::class.java, "Nothing Батареи") },
          onOpenSettings = { onNavigateTab("devices") },
        ) {
          BatteryWidgetPreview(state = batteryState, previewSize = previewSize)
        }
      }
    }

    // 3. Media Player & Spotify
    item {
      Column(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
        WidgetShowcaseFrame(
          title = "3. Nothing Плеер & Spotify",
          subtitle = "Мгновенная обложка и плейлисты (${mediaState.playlists.size})",
          previewSize = previewSize,
          pinTag = "pin_media_widget",
          onPinClick = { onPinWidget(MediaPlayerWidgetReceiver::class.java, "Nothing Плеер") },
          onOpenSettings = { onNavigateTab("devices") },
        ) {
          MediaPlayerWidgetPreview(
            state = mediaState,
            previewSize = previewSize,
            onPlayPause = onMediaPlayPause,
            onPrev = onMediaPrev,
            onNext = onMediaNext,
          )
        }
      }
    }

    // 4. Health & Fitbit
    item {
      Column(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
        WidgetShowcaseFrame(
          title = "4. Nothing Health & Fitbit",
          subtitle = healthState.sourceAppLabel,
          previewSize = previewSize,
          pinTag = "pin_health_widget",
          onPinClick = { onPinWidget(HealthFitbitWidgetReceiver::class.java, "Nothing Health") },
          onOpenSettings = { onNavigateTab("health") },
        ) {
          HealthFitbitWidgetPreview(state = healthState, previewSize = previewSize)
        }
      }
    }

    // 5. Gen-1 Pokemon 1x1 Catch & Screensaver
    item {
      Column(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
        WidgetShowcaseFrame(
          title = "5. Поке-Ловец Gen 1 (1×1)",
          subtitle = "Декс: ${pokeState.caughtEntries.size}/151 · Скринсейвер: ${PokeGameCatalog.findByDex(pokeState.screensaverDexNumber).nameRu}",
          previewSize = previewSize,
          pinTag = "pin_poke_widget",
          onPinClick = { onPinWidget(PokeCatchWidgetReceiver::class.java, "Поке-Ловец 1×1") },
          onOpenSettings = { onNavigateTab("poke") },
        ) {
          PokeCatchWidgetPreview(
            state = pokeState,
            previewSize = previewSize,
            onTapWidget = onPokeTap,
            onSpawnWild = onPokeSpawnWild,
          )
        }
      }
    }

    // 6. Nothing Clock
    item {
      Column(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
        WidgetShowcaseFrame(
          title = "6. Nothing Часы",
          subtitle = "Dot-matrix время и дата (1×1 — 4×2)",
          previewSize = previewSize,
          pinTag = "pin_clock_widget",
          onPinClick = { onPinWidget(NothingClockWidgetReceiver::class.java, "Nothing Часы") },
          onOpenSettings = { onNavigateTab("nothing") },
        ) {
          NothingClockWidgetPreview(state = clockState, previewSize = previewSize)
        }
      }
    }

    // 7. Nothing Notes
    item {
      Column(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
        WidgetShowcaseFrame(
          title = "7. Nothing Заметки",
          subtitle = "Быстрый чеклист с отметкой на экране",
          previewSize = previewSize,
          pinTag = "pin_notes_widget",
          onPinClick = { onPinWidget(NothingNotesWidgetReceiver::class.java, "Nothing Заметки") },
          onOpenSettings = { onNavigateTab("nothing") },
        ) {
          NothingNotesWidgetPreview(state = notesState, previewSize = previewSize, onToggleNote = onToggleNote)
        }
      }
    }

    // 8. Nothing Dot-Matrix Progress
    item {
      Column(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
        WidgetShowcaseFrame(
          title = "8. Nothing Прогресс",
          subtitle = "Матрица прогресса: ${progressState.mode.label}",
          previewSize = previewSize,
          pinTag = "pin_progress_widget",
          onPinClick = { onPinWidget(NothingProgressWidgetReceiver::class.java, "Nothing Прогресс") },
          onOpenSettings = { onNavigateTab("nothing") },
        ) {
          NothingProgressWidgetPreview(state = progressState, previewSize = previewSize, onCycleMode = onCycleProgressMode)
        }
      }
    }

    // 9. Nothing Quick Tiles
    item {
      Column(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
        WidgetShowcaseFrame(
          title = "9. Nothing Плитки",
          subtitle = "Быстрые переключатели Wi-Fi, BT, Spotify, Камеры",
          previewSize = previewSize,
          pinTag = "pin_quick_widget",
          onPinClick = { onPinWidget(NothingQuickWidgetReceiver::class.java, "Nothing Плитки") },
          onOpenSettings = { onNavigateTab("nothing") },
        ) {
          NothingQuickWidgetPreview(state = quickState, previewSize = previewSize)
        }
      }
    }
  }
}
