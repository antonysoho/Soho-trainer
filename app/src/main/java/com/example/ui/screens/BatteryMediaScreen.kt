package com.example.ui.screens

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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Watch
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.BatterySuiteState
import com.example.data.model.DeviceCategory
import com.example.data.model.MediaSuiteState
import com.example.data.model.SpotifyPlaylistItem
import com.example.ui.theme.BatteryCritical
import com.example.ui.theme.BatteryHealthy
import com.example.ui.theme.BatteryMedium
import com.example.ui.theme.SpotifyGreen
import java.io.File

@Composable
fun BatteryMediaScreen(
  batteryState: BatterySuiteState,
  mediaState: MediaSuiteState,
  isBusy: Boolean,
  onRequestBluetoothPermission: () -> Unit,
  onRefreshBattery: () -> Unit,
  onToggleDevicePinned: (String) -> Unit,
  onChangeDeviceCategory: (String, DeviceCategory) -> Unit,
  onOpenNotificationAccess: () -> Unit,
  onRefreshMedia: () -> Unit,
  onPlayPause: () -> Unit,
  onNext: () -> Unit,
  onPrev: () -> Unit,
  onAddSpotifyPlaylist: (String) -> Unit,
  onLaunchPlaylist: (SpotifyPlaylistItem) -> Unit,
  onTogglePlaylistPinned: (String) -> Unit,
) {
  var spotifyUrl by remember { mutableStateOf("") }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    // 1. Battery Devices Section
    item {
      Surface(
        shape = RoundedCornerShape(26.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
      ) {
        Column(modifier = Modifier.padding(18.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.weight(1f)) {
              Text("Батареи устройств", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
              Text(
                text = "Температура Pixel: ${"%.1f".format(batteryState.phoneTempCelsius)}°C",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            IconButton(onClick = onRefreshBattery, modifier = Modifier.testTag("refresh_battery_btn")) {
              Icon(Icons.Rounded.Refresh, contentDescription = "Обновить батареи")
            }
          }

          if (!batteryState.bluetoothPermissionGranted) {
            Spacer(modifier = Modifier.height(10.dp))
            Button(
              onClick = onRequestBluetoothPermission,
              modifier = Modifier.fillMaxWidth().testTag("grant_bluetooth_btn"),
            ) {
              Icon(Icons.Rounded.Bluetooth, contentDescription = null)
              Spacer(modifier = Modifier.width(8.dp))
              Text("Разрешить поиск наушников и часов (Bluetooth)")
            }
          }

          Spacer(modifier = Modifier.height(12.dp))
          batteryState.devices.forEach { dev ->
            val pct = dev.batteryPercent
            val barColor =
              when {
                pct == null -> MaterialTheme.colorScheme.outline
                pct <= 20 -> BatteryCritical
                pct <= 45 -> BatteryMedium
                else -> BatteryHealthy
              }

            Surface(
              shape = RoundedCornerShape(18.dp),
              color = MaterialTheme.colorScheme.surfaceContainerHigh,
              modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
            ) {
              Column(modifier = Modifier.padding(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Icon(
                    imageVector =
                      when (dev.category) {
                        DeviceCategory.PHONE, DeviceCategory.TABLET -> Icons.Rounded.PhoneAndroid
                        DeviceCategory.EARBUDS -> Icons.Rounded.Headphones
                        DeviceCategory.WATCH, DeviceCategory.FITNESS_BAND -> Icons.Rounded.Watch
                      },
                    contentDescription = dev.category.label,
                    tint = barColor,
                  )
                  Spacer(modifier = Modifier.width(10.dp))
                  Column(modifier = Modifier.weight(1f)) {
                    Text(dev.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                      text = "${dev.category.label} · ${if (dev.isCharging) "Заряжается" else if (dev.isConnected) "Подключено" else "Сопряжено"}",
                      style = MaterialTheme.typography.bodyMedium,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                  Text(
                    text = pct?.let { "$it%" } ?: "—",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = barColor,
                  )
                  Spacer(modifier = Modifier.width(8.dp))
                  Switch(
                    checked = dev.pinnedToWidget,
                    onCheckedChange = { onToggleDevicePinned(dev.id) },
                  )
                }

                if (pct != null) {
                  Spacer(modifier = Modifier.height(8.dp))
                  LinearProgressIndicator(
                    progress = { pct / 100f },
                    color = barColor,
                    trackColor = barColor.copy(alpha = 0.2f),
                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                  )
                }

                if (!dev.isPhoneSelf) {
                  Spacer(modifier = Modifier.height(8.dp))
                  Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                  ) {
                    listOf(DeviceCategory.EARBUDS, DeviceCategory.WATCH, DeviceCategory.FITNESS_BAND).forEach { cat ->
                      FilterChip(
                        selected = dev.category == cat,
                        onClick = { onChangeDeviceCategory(dev.id, cat) },
                        label = { Text(cat.label) },
                      )
                    }
                  }
                }
              }
            }
          }
        }
      }
    }

    // 2. Media Player & Spotify Playlists Section
    item {
      val pb = mediaState.playback
      Surface(
        shape = RoundedCornerShape(26.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
      ) {
        Column(modifier = Modifier.padding(18.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text("Плеер & Spotify", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            IconButton(onClick = onRefreshMedia) {
              Icon(Icons.Rounded.Refresh, contentDescription = "Обновить плеер")
            }
          }

          if (!pb.hasNotificationAccess) {
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedButton(
              onClick = onOpenNotificationAccess,
              modifier = Modifier.fillMaxWidth().testTag("grant_media_listener_btn"),
            ) {
              Icon(Icons.Rounded.NotificationsActive, contentDescription = null)
              Spacer(modifier = Modifier.width(8.dp))
              Text("Включить доступ к уведомлениям для обложек Spotify")
            }
          }

          Spacer(modifier = Modifier.height(12.dp))
          Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(modifier = Modifier.padding(14.dp)) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                  modifier = Modifier.size(56.dp).clip(RoundedCornerShape(14.dp)).background(SpotifyGreen.copy(alpha = 0.2f)),
                  contentAlignment = Alignment.Center,
                ) {
                  if (pb.artLocalPath != null) {
                    AsyncImage(
                      model = File(pb.artLocalPath),
                      contentDescription = pb.trackTitle,
                      contentScale = ContentScale.Crop,
                      modifier = Modifier.fillMaxSize(),
                    )
                  } else {
                    Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = SpotifyGreen)
                  }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                  Text(pb.trackTitle, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                  Text(pb.artistName, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                }
              }

              Spacer(modifier = Modifier.height(12.dp))
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                OutlinedButton(onClick = onPrev, modifier = Modifier.weight(1f)) {
                  Icon(Icons.Rounded.SkipPrevious, contentDescription = "Предыдущий")
                }
                Button(
                  onClick = onPlayPause,
                  colors = ButtonDefaults.buttonColors(containerColor = SpotifyGreen, contentColor = Color.Black),
                  modifier = Modifier.weight(1.5f).testTag("media_play_pause_btn"),
                ) {
                  Icon(if (pb.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, contentDescription = "Пауза/Пуск")
                  Spacer(modifier = Modifier.width(4.dp))
                  Text(if (pb.isPlaying) "Пауза" else "Играть")
                }
                OutlinedButton(onClick = onNext, modifier = Modifier.weight(1f)) {
                  Icon(Icons.Rounded.SkipNext, contentDescription = "Следующий")
                }
              }
            }
          }

          Spacer(modifier = Modifier.height(16.dp))
          Text("Плейлисты Spotify", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
          Spacer(modifier = Modifier.height(8.dp))
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
              value = spotifyUrl,
              onValueChange = { spotifyUrl = it },
              label = { Text("Ссылка https://open.spotify.com/playlist/...") },
              singleLine = true,
              modifier = Modifier.weight(1f).testTag("spotify_playlist_input"),
            )
            Button(
              onClick = {
                if (spotifyUrl.isNotBlank()) {
                  onAddSpotifyPlaylist(spotifyUrl)
                  spotifyUrl = ""
                }
              },
              enabled = !isBusy && spotifyUrl.isNotBlank(),
              modifier = Modifier.testTag("add_spotify_playlist_btn"),
            ) {
              Icon(Icons.Rounded.PlaylistAdd, contentDescription = "Добавить плейлист")
            }
          }

          Spacer(modifier = Modifier.height(10.dp))
          mediaState.playlists.forEach { pl ->
            Surface(
              shape = RoundedCornerShape(16.dp),
              color = MaterialTheme.colorScheme.surfaceContainerHigh,
              modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
            ) {
              Row(
                modifier = Modifier.padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Box(modifier = Modifier.size(42.dp).clip(RoundedCornerShape(10.dp)).background(Color(pl.accentHex).copy(alpha = 0.25f)), contentAlignment = Alignment.Center) {
                  if (pl.coverLocalPath != null) {
                    AsyncImage(model = File(pl.coverLocalPath), contentDescription = pl.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                  } else {
                    Box(modifier = Modifier.size(14.dp).background(Color(pl.accentHex), CircleShape))
                  }
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                  Text(pl.title, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                  Text(pl.subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                }
                IconButton(onClick = { onLaunchPlaylist(pl) }) {
                  Icon(Icons.Rounded.OpenInNew, contentDescription = "Открыть в Spotify", tint = SpotifyGreen)
                }
                Switch(checked = pl.isPinned, onCheckedChange = { onTogglePlaylistPinned(pl.id) })
              }
            }
          }
        }
      }
    }
  }
}
