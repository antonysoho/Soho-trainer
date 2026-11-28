package com.example.ui.screens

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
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
import com.example.data.model.PhotoFrameState
import com.example.data.model.PokeGameCatalog
import com.example.data.model.PokeGameState
import com.example.ui.WidgetSizePreview
import com.example.ui.components.BatteryWidgetPreview
import com.example.ui.components.HealthFitbitWidgetPreview
import com.example.ui.components.MediaPlayerWidgetPreview
import com.example.ui.components.PhotoFrameWidgetPreview
import com.example.ui.components.PokeCatchWidgetPreview
import com.example.ui.components.WidgetShowcaseFrame
import com.example.widgets.BatteryWidgetReceiver
import com.example.widgets.HealthFitbitWidgetReceiver
import com.example.widgets.MediaPlayerWidgetReceiver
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
  onSelectPreviewSize: (WidgetSizePreview) -> Unit,
  onPinWidget: (Class<*>, String) -> Unit,
  onNavigateTab: (String) -> Unit,
  onStepPhoto: (Int) -> Unit,
  onMediaPlayPause: () -> Unit,
  onMediaPrev: () -> Unit,
  onMediaNext: () -> Unit,
  onPokeScan: () -> Unit,
  onPokeThrow: () -> Unit,
) {
  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    item {
      Surface(
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
        modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
      ) {
        Column(modifier = Modifier.padding(20.dp)) {
          Text(
            text = "Pixel 11 Pro XL · Расширенный набор",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
          )
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = "Material You Виджет-Студия",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
          )
          Spacer(modifier = Modifier.height(6.dp))
          Text(
            text = "Все 5 виджетов поддерживают растягивание и сжатие на сетке Pixel. Выберите размер превью ниже или добавьте сразу на рабочий стол.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
          )
          Spacer(modifier = Modifier.height(12.dp))
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            WidgetSizePreview.entries.forEach { preset ->
              FilterChip(
                selected = previewSize == preset,
                onClick = { onSelectPreviewSize(preset) },
                label = { Text("${preset.cells} (${preset.label})") },
                modifier = Modifier.testTag("size_chip_${preset.name.lowercase()}"),
              )
            }
          }
        }
      }
    }

    item {
      Column(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
        WidgetShowcaseFrame(
          title = "1. Pixel Фоторамка",
          subtitle = "Галерея, расписание (${photoState.interval.label}) и облако",
          previewSize = previewSize,
          pinTag = "pin_photo_widget",
          onPinClick = { onPinWidget(PhotoFrameWidgetReceiver::class.java, "Pixel Фоторамка") },
          onOpenSettings = { onNavigateTab("photos") },
        ) {
          PhotoFrameWidgetPreview(
            state = photoState,
            previewSize = previewSize,
            onStep = onStepPhoto,
          )
        }
      }
    }

    item {
      Column(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
        WidgetShowcaseFrame(
          title = "2. Заряд устройств",
          subtitle = "Pixel, наушники и часы (${batteryState.devices.size} устр.)",
          previewSize = previewSize,
          pinTag = "pin_battery_widget",
          onPinClick = { onPinWidget(BatteryWidgetReceiver::class.java, "Заряд устройств") },
          onOpenSettings = { onNavigateTab("devices") },
        ) {
          BatteryWidgetPreview(
            state = batteryState,
            previewSize = previewSize,
          )
        }
      }
    }

    item {
      Column(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
        WidgetShowcaseFrame(
          title = "3. Плеер & Spotify",
          subtitle = "Управление треками и быстрые плейлисты (${mediaState.playlists.size})",
          previewSize = previewSize,
          pinTag = "pin_media_widget",
          onPinClick = { onPinWidget(MediaPlayerWidgetReceiver::class.java, "Плеер & Spotify") },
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

    item {
      Column(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
        WidgetShowcaseFrame(
          title = "4. Google Health & Fitbit",
          subtitle = healthState.sourceAppLabel,
          previewSize = previewSize,
          pinTag = "pin_health_widget",
          onPinClick = { onPinWidget(HealthFitbitWidgetReceiver::class.java, "Health & Fitbit") },
          onOpenSettings = { onNavigateTab("health") },
        ) {
          HealthFitbitWidgetPreview(
            state = healthState,
            previewSize = previewSize,
          )
        }
      }
    }

    item {
      Column(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
        WidgetShowcaseFrame(
          title = "5. Поке-Ловец & Скринсейвер",
          subtitle = "Декс: ${pokeState.caughtEntries.size}/${PokeGameCatalog.speciesList.size} · Скринсейвер: ${PokeGameCatalog.findById(pokeState.screensaverSpeciesId).name}",
          previewSize = previewSize,
          pinTag = "pin_poke_widget",
          onPinClick = { onPinWidget(PokeCatchWidgetReceiver::class.java, "Поке-Ловец") },
          onOpenSettings = { onNavigateTab("poke") },
        ) {
          PokeCatchWidgetPreview(
            state = pokeState,
            previewSize = previewSize,
            onScan = onPokeScan,
            onThrow = onPokeThrow,
          )
        }
      }
    }
  }
}
