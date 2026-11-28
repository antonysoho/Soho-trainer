package com.example.ui.components

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AddToHomeScreen
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.CatchingPokemon
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Watch
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.BatterySuiteState
import com.example.data.model.DeviceCategory
import com.example.data.model.EncounterStatus
import com.example.data.model.FrameStyle
import com.example.data.model.HealthConnectionStatus
import com.example.data.model.HealthMetricsState
import com.example.data.model.MediaSuiteState
import com.example.data.model.PhotoFrameState
import com.example.data.model.PhotoSourceType
import com.example.data.model.PokeGameCatalog
import com.example.data.model.PokeGameState
import com.example.services.WidgetBitmapHelper
import com.example.ui.WidgetSizePreview
import com.example.ui.theme.BatteryCritical
import com.example.ui.theme.BatteryHealthy
import com.example.ui.theme.BatteryMedium
import com.example.ui.theme.FitbitTeal
import com.example.ui.theme.SpotifyGreen
import java.io.File
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun WidgetShowcaseFrame(
  title: String,
  subtitle: String,
  previewSize: WidgetSizePreview,
  pinTag: String,
  onPinClick: () -> Unit,
  onOpenSettings: () -> Unit,
  content: @Composable () -> Unit,
) {
  Surface(
    shape = RoundedCornerShape(28.dp),
    color = MaterialTheme.colorScheme.surfaceContainer,
    tonalElevation = 2.dp,
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.padding(16.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        FilledTonalButton(
          onClick = onPinClick,
          modifier = Modifier.testTag(pinTag),
        ) {
          Icon(
            imageVector = Icons.Rounded.AddToHomeScreen,
            contentDescription = "Добавить на экран",
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text("На экран")
        }
      }

      Spacer(modifier = Modifier.height(12.dp))

      // Pixel Wallpaper Backdrop simulating Pixel 11 Pro XL Launcher Grid
      val stageWidthFraction =
        when (previewSize) {
          WidgetSizePreview.COMPACT -> 0.56f
          WidgetSizePreview.WIDE, WidgetSizePreview.EXPANDED -> 1f
        }
      val stageHeight =
        when (previewSize) {
          WidgetSizePreview.COMPACT -> 158.dp
          WidgetSizePreview.WIDE -> 132.dp
          WidgetSizePreview.EXPANDED -> 236.dp
        }

      Box(
        modifier =
          Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(
              Brush.linearGradient(
                listOf(
                  MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                  MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                )
              )
            )
            .padding(12.dp),
        contentAlignment = Alignment.Center,
      ) {
        Surface(
          shape = RoundedCornerShape(26.dp),
          color = MaterialTheme.colorScheme.surface,
          tonalElevation = 6.dp,
          shadowElevation = 4.dp,
          modifier =
            Modifier
              .fillMaxWidth(stageWidthFraction)
              .height(stageHeight)
              .animateContentSize(animationSpec = spring(stiffness = Spring.StiffnessMediumLow))
              .clickable(onClick = onOpenSettings),
        ) {
          content()
        }
      }
    }
  }
}

@Composable
fun PhotoFrameWidgetPreview(
  state: PhotoFrameState,
  previewSize: WidgetSizePreview,
  onStep: (Int) -> Unit,
) {
  val active = state.photos.getOrNull(state.currentIndex.coerceIn(0, (state.photos.size - 1).coerceAtLeast(0)))
  val isPolaroid = state.frameStyle == FrameStyle.POLAROID

  Box(
    modifier =
      Modifier
        .fillMaxSize()
        .background(if (isPolaroid) Color(0xFFF5F3EC) else MaterialTheme.colorScheme.surface)
        .padding(
          start = if (isPolaroid) 8.dp else 0.dp,
          top = if (isPolaroid) 8.dp else 0.dp,
          end = if (isPolaroid) 8.dp else 0.dp,
          bottom = if (isPolaroid && previewSize != WidgetSizePreview.WIDE) 28.dp else if (isPolaroid) 8.dp else 0.dp,
        ),
  ) {
    if (active != null) {
      when (active.sourceType) {
        PhotoSourceType.BUNDLED -> {
          val resId =
            when (active.drawableName) {
              "img_frame_botanical" -> R.drawable.img_frame_botanical
              "img_frame_cosmos" -> R.drawable.img_frame_cosmos
              else -> R.drawable.img_frame_alpine
            }
          Image(
            painter = painterResource(id = resId),
            contentDescription = active.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(22.dp)),
          )
        }
        else -> {
          AsyncImage(
            model = active.localPath?.let { File(it) } ?: active.cloudUrl,
            contentDescription = active.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(22.dp)),
          )
        }
      }
    }

    if (state.frameStyle != FrameStyle.MINIMAL) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = Color.Black.copy(alpha = 0.55f),
        ) {
          Text(
            text = if (previewSize == WidgetSizePreview.COMPACT) state.interval.label else "14:20 · ${state.interval.label}",
            color = Color.White,
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
          )
        }
        if (active?.sourceType == PhotoSourceType.CLOUD_URL) {
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.9f),
          ) {
            Text(
              text = "Облако",
              color = MaterialTheme.colorScheme.onSecondary,
              style = MaterialTheme.typography.labelSmall,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            )
          }
        }
      }

      Row(
        modifier =
          Modifier
            .align(Alignment.BottomCenter)
            .fillMaxWidth()
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        if (previewSize != WidgetSizePreview.COMPACT) {
          Surface(
            shape = RoundedCornerShape(14.dp),
            color = Color.Black.copy(alpha = 0.6f),
            modifier = Modifier.weight(1f),
          ) {
            Text(
              text = active?.title ?: "Галерея",
              color = Color.White,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              style = MaterialTheme.typography.labelLarge,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            )
          }
          Spacer(modifier = Modifier.width(6.dp))
          IconButton(
            onClick = { onStep(-1) },
            modifier = Modifier.size(32.dp).background(Color.Black.copy(alpha = 0.55f), CircleShape),
          ) {
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Предыдущее фото", tint = Color.White)
          }
          Spacer(modifier = Modifier.width(4.dp))
        } else {
          Spacer(modifier = Modifier.weight(1f))
        }
        IconButton(
          onClick = { onStep(1) },
          modifier = Modifier.size(32.dp).background(MaterialTheme.colorScheme.primary, CircleShape),
        ) {
          Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Следующее фото", tint = MaterialTheme.colorScheme.onPrimary)
        }
      }
    }
  }
}

@Composable
fun BatteryWidgetPreview(
  state: BatterySuiteState,
  previewSize: WidgetSizePreview,
) {
  val devices = state.devices.filter { it.pinnedToWidget }.ifEmpty { state.devices }.take(4)
  Column(modifier = Modifier.fillMaxSize().padding(12.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = if (previewSize == WidgetSizePreview.COMPACT) "Заряд" else "Батареи устройств",
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.weight(1f),
      )
      Text(
        text = "${devices.size} устр.",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
    Spacer(modifier = Modifier.height(8.dp))

    if (previewSize == WidgetSizePreview.WIDE || previewSize == WidgetSizePreview.COMPACT) {
      val shown = if (previewSize == WidgetSizePreview.COMPACT) devices.take(2) else devices.take(4)
      Row(
        modifier = Modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        shown.forEach { dev ->
          Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHighest,
            modifier = Modifier.weight(1f).fillMaxSize(),
          ) {
            Column(
              modifier = Modifier.padding(6.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.Center,
            ) {
              val pct = dev.batteryPercent
              val color = batteryColorFor(pct)
              Icon(
                imageVector = categoryIcon(dev.category),
                contentDescription = dev.name,
                tint = color,
                modifier = Modifier.size(20.dp),
              )
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                text = pct?.let { "$it%" } ?: "BT",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = color,
              )
              Text(
                text = dev.name,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.labelSmall,
              )
            }
          }
        }
      }
    } else {
      Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        devices.take(3).forEach { dev ->
          val pct = dev.batteryPercent
          val color = batteryColorFor(pct)
          Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHighest,
            modifier = Modifier.fillMaxWidth().weight(1f),
          ) {
            Row(
              modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(categoryIcon(dev.category), contentDescription = null, tint = color, modifier = Modifier.size(20.dp))
              Spacer(modifier = Modifier.width(8.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(dev.name, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelLarge)
                LinearProgressIndicator(
                  progress = { (pct ?: 15) / 100f },
                  color = color,
                  trackColor = color.copy(alpha = 0.2f),
                  modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp)),
                )
              }
              Spacer(modifier = Modifier.width(8.dp))
              if (dev.isCharging) {
                Icon(Icons.Rounded.BatteryChargingFull, contentDescription = "Зарядка", tint = BatteryHealthy, modifier = Modifier.size(16.dp))
              }
              Text(
                text = pct?.let { "$it%" } ?: "—",
                style = MaterialTheme.typography.labelMedium,
                color = color,
                fontWeight = FontWeight.Bold,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
fun MediaPlayerWidgetPreview(
  state: MediaSuiteState,
  previewSize: WidgetSizePreview,
  onPlayPause: () -> Unit,
  onPrev: () -> Unit,
  onNext: () -> Unit,
) {
  val pb = state.playback
  Column(modifier = Modifier.fillMaxSize().padding(12.dp)) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
      Box(
        modifier =
          Modifier
            .size(if (previewSize == WidgetSizePreview.COMPACT) 42.dp else 50.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(SpotifyGreen.copy(alpha = 0.22f)),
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
      Spacer(modifier = Modifier.width(10.dp))
      Column(modifier = Modifier.weight(1f)) {
        Surface(shape = RoundedCornerShape(6.dp), color = SpotifyGreen) {
          Text(
            text = "Spotify",
            color = Color.Black,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
          )
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(pb.trackTitle, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelLarge)
        Text(pb.artistName, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
      }
      if (previewSize == WidgetSizePreview.COMPACT) {
        IconButton(
          onClick = onPlayPause,
          modifier = Modifier.size(36.dp).background(SpotifyGreen, CircleShape),
        ) {
          Icon(if (pb.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, contentDescription = "Воспроизвести", tint = Color.Black)
        }
      }
    }

    if (previewSize != WidgetSizePreview.COMPACT) {
      Spacer(modifier = Modifier.height(8.dp))
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = MaterialTheme.colorScheme.surfaceContainerHighest,
          modifier = Modifier.weight(1f).height(34.dp).clickable(onClick = onPrev),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.SkipPrevious, contentDescription = "Назад")
          }
        }
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = SpotifyGreen,
          modifier = Modifier.weight(1.4f).height(34.dp).clickable(onClick = onPlayPause),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              if (pb.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
              contentDescription = "Пауза",
              tint = Color.Black,
            )
          }
        }
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = MaterialTheme.colorScheme.surfaceContainerHighest,
          modifier = Modifier.weight(1f).height(34.dp).clickable(onClick = onNext),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.SkipNext, contentDescription = "Вперёд")
          }
        }
      }
    }

    if (previewSize == WidgetSizePreview.EXPANDED) {
      Spacer(modifier = Modifier.height(10.dp))
      Text("Плейлисты Spotify", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
      Spacer(modifier = Modifier.height(4.dp))
      state.playlists.filter { it.isPinned }.take(2).forEach { pl ->
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = MaterialTheme.colorScheme.surfaceContainerHighest,
          modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        ) {
          Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.size(8.dp).background(Color(pl.accentHex), CircleShape))
            Spacer(modifier = Modifier.width(8.dp))
            Text(pl.title, style = MaterialTheme.typography.bodyMedium, maxLines = 1, modifier = Modifier.weight(1f))
            Text("Открыть ↗", style = MaterialTheme.typography.labelSmall, color = SpotifyGreen)
          }
        }
      }
    }
  }
}

@Composable
fun HealthFitbitWidgetPreview(
  state: HealthMetricsState,
  previewSize: WidgetSizePreview,
) {
  Column(modifier = Modifier.fillMaxSize().padding(12.dp)) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
      Surface(shape = RoundedCornerShape(8.dp), color = FitbitTeal) {
        Text(
          text = if (state.fitbitSourceDetected) "Fitbit" else "Health",
          color = Color.Black,
          style = MaterialTheme.typography.labelSmall,
          fontWeight = FontWeight.Bold,
          modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
        )
      }
      Spacer(modifier = Modifier.width(6.dp))
      Text(
        text = "Health Connect",
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.weight(1f),
      )
    }

    Spacer(modifier = Modifier.height(8.dp))

    if (state.status != HealthConnectionStatus.CONNECTED) {
      Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
        modifier = Modifier.fillMaxSize(),
      ) {
        Column(
          modifier = Modifier.fillMaxSize().padding(12.dp),
          verticalArrangement = Arrangement.Center,
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          Icon(Icons.Rounded.Favorite, contentDescription = null, tint = FitbitTeal)
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = "Подключить Fitbit и Health Connect",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = state.errorNote ?: "Нажмите для выдачи разрешений",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
          )
        }
      }
    } else {
      val km = String.format(Locale.US, "%.1f км", state.distanceMeters / 1000.0)
      Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1f)) {
          Text("${state.stepsToday} шагов", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = FitbitTeal)
          Text("Цель ${state.stepsGoal} · $km", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
          Spacer(modifier = Modifier.height(6.dp))
          LinearProgressIndicator(
            progress = { (state.stepsToday.toFloat() / state.stepsGoal.coerceAtLeast(1L)).coerceIn(0f, 1f) },
            color = FitbitTeal,
            trackColor = FitbitTeal.copy(alpha = 0.2f),
            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
          )
        }
      }
      if (previewSize == WidgetSizePreview.EXPANDED) {
        Spacer(modifier = Modifier.height(10.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          val hr = state.latestHeartRateBpm?.let { "$it уд/м" } ?: "—"
          val sleep = if (state.sleepMinutesLastNight > 0) "${state.sleepMinutesLastNight / 60}ч ${state.sleepMinutesLastNight % 60}м" else "—"
          MetricMiniTile("Пульс", hr, Color(0xFFFF6E6E), Modifier.weight(1f))
          MetricMiniTile("Сон", sleep, Color(0xFF9C8CFF), Modifier.weight(1f))
          MetricMiniTile("Ккал", "${state.activeCaloriesKcal}", Color(0xFFFFB74D), Modifier.weight(1f))
        }
      }
    }
  }
}

@Composable
private fun MetricMiniTile(label: String, value: String, color: Color, modifier: Modifier) {
  Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceContainerHighest, modifier = modifier) {
    Column(modifier = Modifier.padding(8.dp)) {
      Text(label, style = MaterialTheme.typography.labelSmall, color = color)
      Text(value, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, maxLines = 1)
    }
  }
}

@Composable
fun PokeCatchWidgetPreview(
  state: PokeGameState,
  previewSize: WidgetSizePreview,
  onScan: () -> Unit,
  onThrow: () -> Unit,
) {
  val isEncounter = state.status != EncounterStatus.SCREENSAVER && state.activeEncounter != null
  val speciesId = if (isEncounter) state.activeEncounter!!.speciesId else state.screensaverSpeciesId
  val species = PokeGameCatalog.findById(speciesId)

  val artBmp =
    remember(species.id, state.habitatTheme, isEncounter) {
      WidgetBitmapHelper.renderCreatureArtwork(
        species = species,
        habitat = state.habitatTheme,
        sizePx = 200,
        isWildEncounter = isEncounter,
      ).asImageBitmap()
    }

  Column(modifier = Modifier.fillMaxSize().padding(12.dp)) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
      Surface(shape = RoundedCornerShape(8.dp), color = Color(species.element.colorHex)) {
        Text(
          text = if (state.status == EncounterStatus.SCREENSAVER) "Скринсейвер" else species.element.label,
          color = Color.Black,
          style = MaterialTheme.typography.labelSmall,
          fontWeight = FontWeight.Bold,
          modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
        )
      }
      Spacer(modifier = Modifier.width(6.dp))
      Text(
        text = "Ур.${state.trainerLevel} · Декс ${state.caughtEntries.size}/${PokeGameCatalog.speciesList.size}",
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }

    Spacer(modifier = Modifier.height(6.dp))

    Row(
      modifier = Modifier.fillMaxWidth().weight(1f),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Image(
        bitmap = artBmp,
        contentDescription = species.name,
        modifier =
          Modifier
            .size(if (previewSize == WidgetSizePreview.COMPACT) 62.dp else 84.dp)
            .clip(RoundedCornerShape(18.dp)),
      )
      if (previewSize != WidgetSizePreview.COMPACT) {
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
          Text(species.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
          if (isEncounter) {
            val enc = state.activeEncounter!!
            val chance =
              (PokeGameCatalog.computeCatchChance(
                species = species,
                ball = state.selectedBall,
                berryApplied = enc.berryApplied,
                trainerLevel = state.trainerLevel,
              ) * 100).roundToInt()
            Text("CP ${enc.cp} · Шанс $chance%", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            Text(enc.statusMessage, style = MaterialTheme.typography.bodyMedium, maxLines = 2)
          } else {
            val entry = state.caughtEntries[species.id]
            Text("CP ${entry?.bestCp ?: species.minCp} · Дружба ${entry?.friendshipLevel ?: 1}", style = MaterialTheme.typography.bodyMedium)
            Text("Поймано всего: ${state.totalCaught}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
          }
        }
      }
    }

    Spacer(modifier = Modifier.height(6.dp))
    val inBattle = state.status == EncounterStatus.WILD_APPEARED || state.status == EncounterStatus.BROKE_FREE
    FilledTonalButton(
      onClick = if (inBattle) onThrow else onScan,
      modifier = Modifier.fillMaxWidth().height(36.dp),
    ) {
      Icon(
        imageVector = if (inBattle) Icons.Rounded.CatchingPokemon else Icons.Rounded.Star,
        contentDescription = null,
        modifier = Modifier.size(16.dp),
      )
      Spacer(modifier = Modifier.width(6.dp))
      Text(if (inBattle) "Бросить ${state.selectedBall.label}" else "Искать покемона")
    }
  }
}

private fun batteryColorFor(pct: Int?): Color =
  when {
    pct == null -> Color(0xFF78909C)
    pct <= 20 -> BatteryCritical
    pct <= 45 -> BatteryMedium
    else -> BatteryHealthy
  }

private fun categoryIcon(cat: DeviceCategory) =
  when (cat) {
    DeviceCategory.PHONE -> Icons.Rounded.PhoneAndroid
    DeviceCategory.EARBUDS -> Icons.Rounded.Headphones
    DeviceCategory.WATCH, DeviceCategory.FITNESS_BAND -> Icons.Rounded.Watch
    DeviceCategory.TABLET -> Icons.Rounded.PhoneAndroid
  }
