package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.offset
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
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Watch
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.BatterySuiteState
import com.example.data.model.DeviceCategory
import com.example.data.model.FrameStyle
import com.example.data.model.Gen1Pokemon
import com.example.data.model.HabitatTheme
import com.example.data.model.HealthConnectionStatus
import com.example.data.model.HealthMetricsState
import com.example.data.model.MediaSuiteState
import com.example.data.model.NothingClockState
import com.example.data.model.NothingNotesState
import com.example.data.model.NothingProgressState
import com.example.data.model.NothingQuickActionType
import com.example.data.model.NothingQuickPanelState
import com.example.data.model.PhotoFrameState
import com.example.data.model.PhotoSourceType
import com.example.data.model.PokeGameCatalog
import com.example.data.model.PokeGameState
import com.example.data.model.ScreensaverMood
import com.example.services.PokemonSpriteService
import com.example.services.WidgetBitmapHelper
import com.example.ui.WidgetSizePreview
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlin.random.Random
import com.example.ui.theme.BatteryCritical
import com.example.ui.theme.BatteryHealthy
import com.example.ui.theme.BatteryMedium
import com.example.ui.theme.DotMatrixFontFamily
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.NothingAsh
import com.example.ui.theme.NothingBlack
import com.example.ui.theme.NothingCard
import com.example.ui.theme.NothingCardElevated
import com.example.ui.theme.NothingChalk
import com.example.ui.theme.NothingCharcoal
import com.example.ui.theme.NothingHairline
import com.example.ui.theme.NothingRed
import com.example.widgets.NothingProgressWidget
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

private val WidgetBgDark = Color(0xFF0E0F11)
private val WidgetSurfaceDark = Color(0xFF191A1D)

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
    shape = RoundedCornerShape(26.dp),
    color = MaterialTheme.colorScheme.surfaceContainer,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.padding(16.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Box(modifier = Modifier.size(8.dp).background(NothingRed, CircleShape))
        Spacer(modifier = Modifier.width(8.dp))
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
        OutlinedButton(
          onClick = onPinClick,
          modifier = Modifier.testTag(pinTag),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
          Icon(
            imageVector = Icons.Rounded.AddToHomeScreen,
            contentDescription = "Добавить на экран",
            modifier = Modifier.size(16.dp),
            tint = NothingRed,
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text("На экран")
        }
      }

      Spacer(modifier = Modifier.height(12.dp))

      val stageWidthFraction =
        when (previewSize) {
          WidgetSizePreview.TINY_1X1 -> 0.34f
          WidgetSizePreview.COMPACT -> 0.58f
          WidgetSizePreview.WIDE, WidgetSizePreview.EXPANDED -> 1f
        }
      val stageHeight =
        when (previewSize) {
          WidgetSizePreview.TINY_1X1 -> 104.dp
          WidgetSizePreview.COMPACT -> 158.dp
          WidgetSizePreview.WIDE -> 132.dp
          WidgetSizePreview.EXPANDED -> 230.dp
        }

      Box(
        modifier =
          Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(NothingBlack)
            .padding(12.dp),
        contentAlignment = Alignment.Center,
      ) {
        Surface(
          shape = RoundedCornerShape(22.dp),
          color = WidgetBgDark,
          border = BorderStroke(1.dp, NothingHairline),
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
  val isTiny = previewSize == WidgetSizePreview.TINY_1X1

  Box(
    modifier =
      Modifier
        .fillMaxSize()
        .background(if (isPolaroid) Color(0xFFEAE8E1) else WidgetBgDark)
        .padding(
          start = if (isPolaroid) 6.dp else 0.dp,
          top = if (isPolaroid) 6.dp else 0.dp,
          end = if (isPolaroid) 6.dp else 0.dp,
          bottom = if (isPolaroid && !isTiny && previewSize != WidgetSizePreview.WIDE) 22.dp else if (isPolaroid) 6.dp else 0.dp,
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
            modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(18.dp)),
          )
        }
        else -> {
          AsyncImage(
            model = active.localPath?.let { File(it) } ?: active.cloudUrl,
            contentDescription = active.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(18.dp)),
          )
        }
      }
    }

    if (!isTiny && state.frameStyle != FrameStyle.MINIMAL) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Surface(shape = RoundedCornerShape(10.dp), color = WidgetBgDark.copy(alpha = 0.78f)) {
          Row(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Box(modifier = Modifier.size(6.dp).background(NothingRed, CircleShape))
            Spacer(modifier = Modifier.width(4.dp))
            Text(
              text = state.interval.label.uppercase(),
              color = NothingChalk,
              fontFamily = MonoFontFamily,
              fontSize = 9.sp,
            )
          }
        }
        if (active?.sourceType == PhotoSourceType.CLOUD_URL) {
          Surface(shape = RoundedCornerShape(10.dp), color = NothingRed) {
            Text(
              text = "CLOUD",
              color = NothingChalk,
              fontFamily = MonoFontFamily,
              fontSize = 9.sp,
              fontWeight = FontWeight.Bold,
              modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
            )
          }
        }
      }

      Row(
        modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        if (previewSize != WidgetSizePreview.COMPACT) {
          Surface(
            shape = RoundedCornerShape(10.dp),
            color = WidgetBgDark.copy(alpha = 0.78f),
            modifier = Modifier.weight(1f),
          ) {
            Text(
              text = (active?.title ?: "GALLERY").uppercase(),
              color = NothingChalk,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              fontFamily = MonoFontFamily,
              fontSize = 10.sp,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
            )
          }
          Spacer(modifier = Modifier.width(6.dp))
          IconButton(
            onClick = { onStep(-1) },
            modifier = Modifier.size(30.dp).background(WidgetBgDark.copy(alpha = 0.78f), CircleShape),
          ) {
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Назад", tint = NothingChalk)
          }
          Spacer(modifier = Modifier.width(4.dp))
        } else {
          Spacer(modifier = Modifier.weight(1f))
        }
        IconButton(
          onClick = { onStep(1) },
          modifier = Modifier.size(30.dp).background(NothingRed, CircleShape),
        ) {
          Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Вперёд", tint = NothingChalk)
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
  val isTiny = previewSize == WidgetSizePreview.TINY_1X1

  if (isTiny) {
    val first = devices.firstOrNull()
    val pct = first?.batteryPercent ?: 85
    val ring =
      remember(pct) {
        WidgetBitmapHelper.renderDotMatrixRingBitmap(
          sizePx = 128,
          progress = pct / 100f,
          centerText = "$pct%",
        ).asImageBitmap()
      }
    Box(modifier = Modifier.fillMaxSize().padding(8.dp), contentAlignment = Alignment.Center) {
      Image(bitmap = ring, contentDescription = first?.name ?: "Battery", modifier = Modifier.fillMaxSize())
    }
    return
  }

  Column(modifier = Modifier.fillMaxSize().padding(10.dp)) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
      Box(modifier = Modifier.size(6.dp).background(NothingRed, CircleShape))
      Spacer(modifier = Modifier.width(6.dp))
      Text(
        text = if (previewSize == WidgetSizePreview.COMPACT) "POWER" else "NOTHING // POWER",
        fontFamily = MonoFontFamily,
        fontSize = 10.sp,
        fontWeight = FontWeight.Bold,
        color = NothingChalk,
        modifier = Modifier.weight(1f),
      )
      Text(
        text = "${devices.size} DEV",
        fontFamily = MonoFontFamily,
        fontSize = 9.sp,
        color = NothingAsh,
      )
    }
    Spacer(modifier = Modifier.height(6.dp))

    if (previewSize == WidgetSizePreview.WIDE || previewSize == WidgetSizePreview.COMPACT) {
      val shown = if (previewSize == WidgetSizePreview.COMPACT) devices.take(2) else devices.take(4)
      Row(
        modifier = Modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        shown.forEach { dev ->
          Surface(
            shape = RoundedCornerShape(14.dp),
            color = WidgetSurfaceDark,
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
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.height(2.dp))
              Text(
                text = pct?.let { "$it%" } ?: "BT",
                fontFamily = DotMatrixFontFamily,
                fontSize = 14.sp,
                color = color,
              )
              Text(
                text = dev.name.uppercase(),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                fontFamily = MonoFontFamily,
                fontSize = 8.sp,
                color = NothingAsh,
              )
            }
          }
        }
      }
    } else {
      Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        devices.take(3).forEach { dev ->
          val pct = dev.batteryPercent
          val color = batteryColorFor(pct)
          Surface(
            shape = RoundedCornerShape(14.dp),
            color = WidgetSurfaceDark,
            modifier = Modifier.fillMaxWidth().weight(1f),
          ) {
            Row(
              modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(categoryIcon(dev.category), contentDescription = null, tint = color, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(8.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(dev.name.uppercase(), maxLines = 1, overflow = TextOverflow.Ellipsis, fontFamily = MonoFontFamily, fontSize = 10.sp, color = NothingChalk)
                Spacer(modifier = Modifier.height(3.dp))
                LinearProgressIndicator(
                  progress = { (pct ?: 15) / 100f },
                  color = if ((pct ?: 100) <= 25) NothingRed else NothingChalk,
                  trackColor = NothingHairline,
                  modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)),
                )
              }
              Spacer(modifier = Modifier.width(8.dp))
              if (dev.isCharging) {
                Icon(Icons.Rounded.BatteryChargingFull, contentDescription = "Зарядка", tint = NothingRed, modifier = Modifier.size(14.dp))
              }
              Text(
                text = pct?.let { "$it%" } ?: "—",
                fontFamily = DotMatrixFontFamily,
                fontSize = 12.sp,
                color = color,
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
  val isTiny = previewSize == WidgetSizePreview.TINY_1X1

  if (isTiny) {
    Box(
      modifier = Modifier.fillMaxSize().padding(8.dp).clickable(onClick = onPlayPause),
      contentAlignment = Alignment.Center,
    ) {
      if (pb.artLocalPath != null) {
        AsyncImage(
          model = "${pb.artLocalPath}?rev=${pb.revision}",
          contentDescription = pb.trackTitle,
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxSize().clip(if (pb.isPlaying) CircleShape else RoundedCornerShape(16.dp)),
        )
      } else {
        Surface(
          shape = CircleShape,
          color = NothingRed,
          modifier = Modifier.size(44.dp),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(if (pb.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, contentDescription = "Play", tint = NothingChalk)
          }
        }
      }
    }
    return
  }

  Column(modifier = Modifier.fillMaxSize().padding(10.dp)) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
      Box(
        modifier =
          Modifier
            .size(if (previewSize == WidgetSizePreview.COMPACT) 40.dp else 48.dp)
            .clip(if (pb.isPlaying) CircleShape else RoundedCornerShape(12.dp))
            .background(WidgetSurfaceDark),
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
          Box(modifier = Modifier.size(14.dp).background(NothingRed, CircleShape))
        }
      }
      Spacer(modifier = Modifier.width(10.dp))
      Column(modifier = Modifier.weight(1f)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Box(modifier = Modifier.size(5.dp).background(if (pb.isPlaying) NothingRed else NothingAsh, CircleShape))
          Spacer(modifier = Modifier.width(4.dp))
          Text(
            text = if (pb.packageName.contains("spotify", true)) "SPOTIFY" else "MEDIA",
            color = NothingAsh,
            fontFamily = MonoFontFamily,
            fontSize = 8.sp,
          )
        }
        Text(pb.trackTitle, maxLines = 1, overflow = TextOverflow.Ellipsis, fontFamily = MonoFontFamily, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = NothingChalk)
        Text(pb.artistName, maxLines = 1, overflow = TextOverflow.Ellipsis, fontFamily = MonoFontFamily, fontSize = 10.sp, color = NothingAsh)
      }
      if (previewSize == WidgetSizePreview.COMPACT) {
        IconButton(
          onClick = onPlayPause,
          modifier = Modifier.size(34.dp).background(NothingRed, CircleShape),
        ) {
          Icon(if (pb.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, contentDescription = "Воспроизвести", tint = NothingChalk)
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
          color = WidgetSurfaceDark,
          modifier = Modifier.weight(1f).height(32.dp).clickable(onClick = onPrev),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.SkipPrevious, contentDescription = "Назад", tint = NothingChalk)
          }
        }
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = NothingRed,
          modifier = Modifier.weight(1.4f).height(32.dp).clickable(onClick = onPlayPause),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(if (pb.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, contentDescription = "Пауза", tint = NothingChalk)
          }
        }
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = WidgetSurfaceDark,
          modifier = Modifier.weight(1f).height(32.dp).clickable(onClick = onNext),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.SkipNext, contentDescription = "Вперёд", tint = NothingChalk)
          }
        }
      }
    }

    if (previewSize == WidgetSizePreview.EXPANDED) {
      Spacer(modifier = Modifier.height(8.dp))
      Text("SPOTIFY // PLAYLISTS", fontFamily = MonoFontFamily, fontSize = 9.sp, color = NothingAsh)
      Spacer(modifier = Modifier.height(4.dp))
      state.playlists.filter { it.isPinned }.take(2).forEach { pl ->
        Surface(
          shape = RoundedCornerShape(10.dp),
          color = WidgetSurfaceDark,
          modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        ) {
          Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.size(6.dp).background(NothingRed, CircleShape))
            Spacer(modifier = Modifier.width(8.dp))
            Text(pl.title.uppercase(), fontFamily = MonoFontFamily, fontSize = 10.sp, color = NothingChalk, maxLines = 1, modifier = Modifier.weight(1f))
            Text("↗", fontFamily = MonoFontFamily, fontSize = 11.sp, color = NothingRed)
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
  val isTiny = previewSize == WidgetSizePreview.TINY_1X1
  val pct = (state.stepsToday.toFloat() / state.stepsGoal.coerceAtLeast(1L)).coerceIn(0f, 1f)

  if (isTiny) {
    val ring =
      remember(state.stepsToday, state.stepsGoal) {
        WidgetBitmapHelper.renderDotMatrixRingBitmap(
          sizePx = 128,
          progress = pct,
          centerText = if (state.stepsToday >= 1000) "${state.stepsToday / 1000}K" else "${state.stepsToday}",
        ).asImageBitmap()
      }
    Box(modifier = Modifier.fillMaxSize().padding(8.dp), contentAlignment = Alignment.Center) {
      Image(bitmap = ring, contentDescription = "Steps", modifier = Modifier.fillMaxSize())
    }
    return
  }

  Column(modifier = Modifier.fillMaxSize().padding(10.dp)) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
      Box(modifier = Modifier.size(6.dp).background(NothingRed, CircleShape))
      Spacer(modifier = Modifier.width(6.dp))
      Text(
        text = if (state.fitbitSourceDetected) "FITBIT // HEALTH" else "HEALTH CONNECT",
        fontFamily = MonoFontFamily,
        fontSize = 10.sp,
        fontWeight = FontWeight.Bold,
        color = NothingChalk,
        modifier = Modifier.weight(1f),
      )
    }

    Spacer(modifier = Modifier.height(6.dp))

    if (state.status != HealthConnectionStatus.CONNECTED) {
      Surface(
        shape = RoundedCornerShape(14.dp),
        color = WidgetSurfaceDark,
        modifier = Modifier.fillMaxSize(),
      ) {
        Column(
          modifier = Modifier.fillMaxSize().padding(10.dp),
          verticalArrangement = Arrangement.Center,
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          Icon(Icons.Rounded.Favorite, contentDescription = null, tint = NothingRed, modifier = Modifier.size(20.dp))
          Spacer(modifier = Modifier.height(4.dp))
          Text("ПОДКЛЮЧИТЬ FITBIT", fontFamily = MonoFontFamily, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = NothingChalk)
        }
      }
    } else {
      val km = String.format(Locale.US, "%.1f KM", state.distanceMeters / 1000.0)
      Text("${state.stepsToday}", fontFamily = DotMatrixFontFamily, fontSize = 20.sp, color = NothingChalk)
      Text("ШАГОВ · $km", fontFamily = MonoFontFamily, fontSize = 9.sp, color = NothingAsh)
      Spacer(modifier = Modifier.height(6.dp))
      LinearProgressIndicator(
        progress = { pct },
        color = NothingRed,
        trackColor = NothingHairline,
        modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp)),
      )
      if (previewSize == WidgetSizePreview.EXPANDED) {
        Spacer(modifier = Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          val hr = state.latestHeartRateBpm?.let { "$it BPM" } ?: "—"
          val sleep = if (state.sleepMinutesLastNight > 0) "${state.sleepMinutesLastNight / 60}Ч ${state.sleepMinutesLastNight % 60}М" else "—"
          MetricMiniTile("ПУЛЬС", hr, Modifier.weight(1f))
          MetricMiniTile("СОН", sleep, Modifier.weight(1f))
          MetricMiniTile("ККАЛ", "${state.activeCaloriesKcal}", Modifier.weight(1f))
        }
      }
    }
  }
}

@Composable
private fun MetricMiniTile(label: String, value: String, modifier: Modifier) {
  Surface(shape = RoundedCornerShape(12.dp), color = WidgetSurfaceDark, modifier = modifier) {
    Column(modifier = Modifier.padding(8.dp)) {
      Text(label, fontFamily = MonoFontFamily, fontSize = 8.sp, color = NothingRed)
      Text(value, fontFamily = DotMatrixFontFamily, fontSize = 11.sp, color = NothingChalk, maxLines = 1)
    }
  }
}

@Composable
fun AnimatedPokemonHabitatStage(
  pokemon: Gen1Pokemon,
  habitat: HabitatTheme,
  isWild: Boolean,
  modifier: Modifier = Modifier,
  onMoodChanged: ((ScreensaverMood) -> Unit)? = null,
) {
  val context = LocalContext.current
  val density = LocalDensity.current.density

  val spriteBmp by produceState<Bitmap?>(initialValue = null, key1 = pokemon.dexNumber) {
    value = PokemonSpriteService(context).ensureSpriteCached(pokemon.dexNumber)
  }

  val fallbackOrRealBmp =
    remember(pokemon.dexNumber, spriteBmp) {
      (spriteBmp ?: WidgetBitmapHelper.renderPokemonSceneBitmap(
        pokemon = pokemon,
        spriteBitmap = null,
        habitat = null,
        sizePx = 120,
        isWild = false,
      )).asImageBitmap()
    }

  var mood by remember(pokemon.dexNumber, isWild) {
    mutableStateOf(if (isWild) ScreensaverMood.JUMP else ScreensaverMood.IDLE)
  }
  var phaseProgress by remember(pokemon.dexNumber, isWild) { mutableFloatStateOf(0f) }

  LaunchedEffect(pokemon.dexNumber, isWild) {
    if (isWild) {
      mood = ScreensaverMood.JUMP
      val startMs = System.currentTimeMillis()
      while (true) {
        withFrameMillis {
          val elapsed = System.currentTimeMillis() - startMs
          phaseProgress = ((elapsed % 4_200L) / 4_200f).coerceIn(0f, 1f)
        }
      }
    } else {
      val randomMoods =
        listOf(
          ScreensaverMood.WALK,
          ScreensaverMood.JUMP,
          ScreensaverMood.SPIN,
          ScreensaverMood.PLAY,
          ScreensaverMood.SLEEP,
        )
      var lastEmotion: ScreensaverMood? = null

      while (true) {
        // 1) Calm IDLE period with random lifelike wait time (3.4s .. 6.8s)
        mood = ScreensaverMood.IDLE
        val idleDurationMs = Random.nextLong(3_400L, 6_800L)
        val idleStartMs = System.currentTimeMillis()
        while (true) {
          val elapsed = System.currentTimeMillis() - idleStartMs
          if (elapsed >= idleDurationMs) break
          withFrameMillis {
            phaseProgress = (elapsed / idleDurationMs.toFloat()).coerceIn(0f, 1f)
          }
        }

        // 2) Pick a random emotion (never repeating the immediate previous emotion)
        val candidates = randomMoods.filter { it != lastEmotion }
        val nextMood = candidates[Random.nextInt(candidates.size)]
        lastEmotion = nextMood
        mood = nextMood

        // Duration matches the calm widget cadence (~3.6s .. 4.8s per emotion)
        val actionDurationMs =
          when (nextMood) {
            ScreensaverMood.WALK -> 4_200L
            ScreensaverMood.JUMP -> 3_600L
            ScreensaverMood.SPIN -> 4_300L
            ScreensaverMood.PLAY -> 3_800L
            ScreensaverMood.SLEEP -> 4_800L
            ScreensaverMood.IDLE -> 3_600L
          }
        val actionStartMs = System.currentTimeMillis()
        while (true) {
          val elapsed = System.currentTimeMillis() - actionStartMs
          if (elapsed >= actionDurationMs) break
          withFrameMillis {
            phaseProgress = (elapsed / actionDurationMs.toFloat()).coerceIn(0f, 1f)
          }
        }
      }
    }
  }

  LaunchedEffect(mood) {
    onMoodChanged?.invoke(mood)
  }

  val localT = phaseProgress
  var offsetX = 0f
  var offsetY = 0f
  var rotY = 0f
  var rotZ = 0f
  var sx = 1f
  var sy = 1f
  var showSleepZ = false
  var showSparkle = false

  if (isWild) {
    val hop = abs(sin(localT * 2f * PI)).toFloat()
    offsetY = -hop * 12f
    offsetX = sin(localT * 2f * PI).toFloat() * 5f
    sy = 0.96f + hop * 0.08f
    sx = 1.04f - hop * 0.06f
    showSparkle = hop > 0.72f
  } else {
    when (mood) {
      ScreensaverMood.IDLE -> {
        val breath = sin(localT * 2f * PI).toFloat()
        offsetY = breath * 1.5f
        sx = 1f + breath * 0.012f
        sy = 1f - breath * 0.018f
      }
      ScreensaverMood.WALK -> {
        offsetX = sin(localT * 2f * PI).toFloat() * 10f
        val step = abs(sin(localT * 4f * PI)).toFloat()
        offsetY = -step * 4.5f
        rotZ = sin(localT * 4f * PI).toFloat() * 4f
      }
      ScreensaverMood.JUMP -> {
        val jumpArc = sin(localT * 2f * PI).toFloat()
        if (jumpArc >= 0f) {
          offsetY = -jumpArc * 16f
          sx = 1f - jumpArc * 0.07f
          sy = 1f + jumpArc * 0.08f
          showSparkle = jumpArc > 0.78f
        } else {
          offsetY = abs(jumpArc) * 4f
          sx = 1.08f
          sy = 0.91f
        }
      }
      ScreensaverMood.SPIN -> {
        rotY = localT * 360f
        offsetY = -sin(localT * PI).toFloat() * 6f
        showSparkle = localT in 0.40f..0.60f
      }
      ScreensaverMood.PLAY -> {
        rotZ = sin(localT * 3f * PI).toFloat() * 8f
        offsetY = -abs(sin(localT * 3f * PI)).toFloat() * 5f
        offsetX = sin(localT * 2f * PI).toFloat() * 4.5f
        showSparkle = true
      }
      ScreensaverMood.SLEEP -> {
        val breath = sin(localT * 2f * PI).toFloat()
        offsetY = 5f
        sx = 1.04f + breath * 0.025f
        sy = 0.91f - breath * 0.025f
        showSleepZ = true
      }
    }
  }

  val dotGridColor = if (habitat == HabitatTheme.NOTHING_PAPER) Color(0x22111214) else Color(0x1EFFFFFF)

  Box(
    modifier =
      modifier
        .clip(RoundedCornerShape(18.dp))
        .background(
          Brush.verticalGradient(
            listOf(Color(habitat.bgTopHex), Color(habitat.bgBottomHex))
          )
        ),
    contentAlignment = Alignment.Center,
  ) {
    // Dot-matrix background grid + dynamic ground shadow
    Canvas(modifier = Modifier.fillMaxSize()) {
      val stepX = size.width / 8f
      val stepY = size.height / 8f
      var y = stepY
      while (y < size.height - stepY * 0.4f) {
        var x = stepX
        while (x < size.width - stepX * 0.4f) {
          drawCircle(color = dotGridColor, radius = 1.5f * density, center = Offset(x, y))
          x += stepX
        }
        y += stepY
      }

      // Dynamic shadow beneath Pokemon
      val shadowScale = (1f + offsetY / 40f).coerceIn(0.55f, 1.15f)
      drawOval(
        color = if (isWild) Color(0x55D71921) else Color(0x44000000),
        topLeft = Offset(
          size.width * 0.5f + offsetX * density - size.width * 0.22f * shadowScale,
          size.height * 0.80f,
        ),
        size = androidx.compose.ui.geometry.Size(
          size.width * 0.44f * shadowScale,
          size.height * 0.09f * shadowScale,
        ),
      )
    }

    Image(
      bitmap = fallbackOrRealBmp,
      contentDescription = pokemon.nameRu,
      filterQuality = FilterQuality.None,
      modifier =
        Modifier
          .fillMaxSize(0.76f)
          .graphicsLayer {
            translationX = offsetX * density
            translationY = offsetY * density
            rotationY = rotY
            rotationZ = rotZ
            scaleX = sx
            scaleY = sy
            cameraDistance = 14f * density
          },
    )

    if (showSleepZ) {
      val zRise = (localT * 10f) % 10f
      val zStr =
        when (((localT * 3f).toInt()) % 3) {
          0 -> "z"
          1 -> "zZ"
          else -> "Zzz"
        }
      Text(
        text = zStr,
        fontFamily = DotMatrixFontFamily,
        fontSize = 10.sp,
        color = if (habitat == HabitatTheme.NOTHING_PAPER) NothingBlack else NothingChalk,
        modifier =
          Modifier
            .align(Alignment.TopEnd)
            .padding(top = 6.dp, end = 8.dp)
            .offset(y = (-zRise).dp),
      )
    }

    if (showSparkle || isWild) {
      Box(
        modifier =
          Modifier
            .align(Alignment.TopEnd)
            .padding(6.dp)
            .size(if (isWild) 9.dp else 6.dp)
            .background(NothingRed, CircleShape),
      )
    }
  }
}

@Composable
fun PokeCatchWidgetPreview(
  state: PokeGameState,
  previewSize: WidgetSizePreview,
  onTapWidget: () -> Unit,
) {
  val activeDex = state.wildSpawnDexNumber ?: state.justCaughtDexNumber ?: state.screensaverDexNumber
  val pokemon = PokeGameCatalog.findByDex(activeDex)
  val isWild = state.wildSpawnDexNumber != null
  val isJustCaught = state.justCaughtDexNumber != null
  val isTiny = previewSize == WidgetSizePreview.TINY_1X1

  if (isTiny) {
    Box(
      modifier = Modifier.fillMaxSize().padding(4.dp).clickable(onClick = onTapWidget),
      contentAlignment = Alignment.Center,
    ) {
      AnimatedPokemonHabitatStage(
        pokemon = pokemon,
        habitat = state.habitatTheme,
        isWild = isWild,
        modifier = Modifier.fillMaxSize(),
      )
      if (isWild) {
        Surface(
          shape = RoundedCornerShape(8.dp),
          color = NothingRed,
          modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 4.dp),
        ) {
          Text(
            text = "ЛОВИ!",
            fontFamily = DotMatrixFontFamily,
            fontSize = 8.sp,
            color = NothingChalk,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
          )
        }
      } else if (isJustCaught) {
        Surface(
          shape = RoundedCornerShape(8.dp),
          color = NothingChalk,
          modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 4.dp),
        ) {
          Text(
            text = "ПОЙМАН!",
            fontFamily = DotMatrixFontFamily,
            fontSize = 8.sp,
            color = NothingBlack,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
          )
        }
      }
    }
    return
  }

  Column(modifier = Modifier.fillMaxSize().padding(10.dp)) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
      Box(modifier = Modifier.size(6.dp).background(if (isWild) NothingRed else NothingChalk, CircleShape))
      Spacer(modifier = Modifier.width(6.dp))
      Text(
        text =
          when {
            isWild -> "WILD #${pokemon.dexNumber.toString().padStart(3, '0')}"
            isJustCaught -> "CAUGHT!"
            else -> "DEX ${state.caughtEntries.size}/151"
          },
        fontFamily = MonoFontFamily,
        fontSize = 10.sp,
        fontWeight = FontWeight.Bold,
        color = if (isWild) NothingRed else NothingAsh,
      )
    }

    Spacer(modifier = Modifier.height(4.dp))

    Row(
      modifier = Modifier.fillMaxWidth().weight(1f).clickable(onClick = onTapWidget),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      AnimatedPokemonHabitatStage(
        pokemon = pokemon,
        habitat = state.habitatTheme,
        isWild = isWild,
        modifier = Modifier.size(if (previewSize == WidgetSizePreview.COMPACT) 62.dp else 84.dp),
      )
      if (previewSize != WidgetSizePreview.COMPACT) {
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
          Text(pokemon.nameRu.uppercase(), fontFamily = DotMatrixFontFamily, fontSize = 13.sp, color = NothingChalk, maxLines = 1)
          Text("#${pokemon.dexNumber.toString().padStart(3, '0')} · ${pokemon.type.label}", fontFamily = MonoFontFamily, fontSize = 10.sp, color = NothingAsh)
          Spacer(modifier = Modifier.height(3.dp))
          Text(
            text =
              when {
                isWild -> "Нажмите на виджет — поймать!"
                isJustCaught -> "Пойман! Возврат к скринсейверу..."
                else -> "Живой скринсейвер · Покемоны приходят случайно"
              },
            fontFamily = MonoFontFamily,
            fontSize = 10.sp,
            color = if (isWild) NothingRed else NothingChalk,
            maxLines = 2,
          )
        }
      }
    }

    if (isWild) {
      Spacer(modifier = Modifier.height(6.dp))
      Button(
        onClick = onTapWidget,
        colors = ButtonDefaults.buttonColors(containerColor = NothingRed, contentColor = NothingChalk),
        modifier = Modifier.fillMaxWidth().height(34.dp),
      ) {
        Icon(
          imageVector = Icons.Rounded.CatchingPokemon,
          contentDescription = null,
          modifier = Modifier.size(15.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text("ПОЙМАТЬ", fontFamily = MonoFontFamily, fontSize = 10.sp)
      }
    }
  }
}

@Composable
fun NothingClockWidgetPreview(
  state: NothingClockState,
  previewSize: WidgetSizePreview,
) {
  val isTiny = previewSize == WidgetSizePreview.TINY_1X1
  val timeStr = remember { SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date()) }
  val dateStr = remember { SimpleDateFormat("EEE, dd MMM", Locale.forLanguageTag("ru")).format(Date()).uppercase() }

  Column(
    modifier = Modifier.fillMaxSize().padding(if (isTiny) 8.dp else 12.dp),
    verticalArrangement = Arrangement.Center,
    horizontalAlignment = if (previewSize == WidgetSizePreview.WIDE) Alignment.Start else Alignment.CenterHorizontally,
  ) {
    if (!isTiny) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Box(modifier = Modifier.size(6.dp).background(NothingRed, CircleShape))
        Spacer(modifier = Modifier.width(6.dp))
        Text(state.cityLabel.uppercase(), fontFamily = MonoFontFamily, fontSize = 9.sp, color = NothingAsh)
      }
      Spacer(modifier = Modifier.height(4.dp))
    }
    Text(
      text = timeStr,
      fontFamily = DotMatrixFontFamily,
      fontSize = if (isTiny) 20.sp else 30.sp,
      color = NothingChalk,
    )
    if (!isTiny && state.showDateLine) {
      Text(dateStr, fontFamily = MonoFontFamily, fontSize = 10.sp, color = NothingRed)
    }
  }
}

@Composable
fun NothingNotesWidgetPreview(
  state: NothingNotesState,
  previewSize: WidgetSizePreview,
  onToggleNote: (String) -> Unit,
) {
  val isTiny = previewSize == WidgetSizePreview.TINY_1X1
  if (isTiny) {
    val done = state.notes.count { it.isDone }
    Column(
      modifier = Modifier.fillMaxSize().padding(8.dp),
      verticalArrangement = Arrangement.Center,
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Box(modifier = Modifier.size(7.dp).background(NothingRed, CircleShape))
      Spacer(modifier = Modifier.height(4.dp))
      Text("$done/${state.notes.size}", fontFamily = DotMatrixFontFamily, fontSize = 16.sp, color = NothingChalk)
      Text("NOTES", fontFamily = MonoFontFamily, fontSize = 8.sp, color = NothingAsh)
    }
    return
  }

  Column(modifier = Modifier.fillMaxSize().padding(10.dp)) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
      Box(modifier = Modifier.size(6.dp).background(NothingRed, CircleShape))
      Spacer(modifier = Modifier.width(6.dp))
      Text(state.title.uppercase(), fontFamily = MonoFontFamily, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = NothingChalk, modifier = Modifier.weight(1f))
      Text("${state.notes.count { it.isDone }}/${state.notes.size}", fontFamily = MonoFontFamily, fontSize = 9.sp, color = NothingAsh)
    }
    Spacer(modifier = Modifier.height(6.dp))
    val maxNotes = if (previewSize == WidgetSizePreview.EXPANDED) 4 else 2
    state.notes.take(maxNotes).forEach { note ->
      Surface(
        shape = RoundedCornerShape(10.dp),
        color = WidgetSurfaceDark,
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp).clickable { onToggleNote(note.id) },
      ) {
        Row(modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
          Box(modifier = Modifier.size(8.dp).background(if (note.isDone) NothingRed else NothingCardElevated, CircleShape))
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = note.text,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            fontFamily = MonoFontFamily,
            fontSize = 10.sp,
            textDecoration = if (note.isDone) TextDecoration.LineThrough else TextDecoration.None,
            color = if (note.isDone) NothingAsh else NothingChalk,
          )
        }
      }
    }
  }
}

@Composable
fun NothingProgressWidgetPreview(
  state: NothingProgressState,
  previewSize: WidgetSizePreview,
  onCycleMode: () -> Unit,
) {
  val isTiny = previewSize == WidgetSizePreview.TINY_1X1
  val (label, fraction) = remember(state) { NothingProgressWidget.computeProgress(state) }
  val pct = (fraction * 100f).roundToInt()
  val gridBmp =
    remember(fraction) {
      WidgetBitmapHelper.renderDotMatrixGridBitmap(widthPx = 240, heightPx = 120, percent = fraction).asImageBitmap()
    }

  Column(
    modifier = Modifier.fillMaxSize().padding(if (isTiny) 8.dp else 10.dp).clickable(onClick = onCycleMode),
  ) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
      Box(modifier = Modifier.size(6.dp).background(NothingRed, CircleShape))
      Spacer(modifier = Modifier.width(5.dp))
      Text(
        text = if (isTiny) "$pct%" else label,
        fontFamily = MonoFontFamily,
        fontSize = 9.sp,
        color = NothingAsh,
        modifier = Modifier.weight(1f),
        maxLines = 1,
      )
      if (!isTiny) {
        Text("$pct%", fontFamily = DotMatrixFontFamily, fontSize = 12.sp, color = NothingChalk)
      }
    }
    Spacer(modifier = Modifier.height(6.dp))
    Image(
      bitmap = gridBmp,
      contentDescription = "$label $pct%",
      modifier = Modifier.fillMaxWidth().weight(1f),
    )
  }
}

@Composable
fun NothingQuickWidgetPreview(
  state: NothingQuickPanelState,
  previewSize: WidgetSizePreview,
) {
  val isTiny = previewSize == WidgetSizePreview.TINY_1X1
  val isWide = previewSize == WidgetSizePreview.WIDE
  val actions = state.enabledActions.take(if (isTiny) 1 else if (isWide) 6 else 4)

  Box(modifier = Modifier.fillMaxSize().padding(8.dp), contentAlignment = Alignment.Center) {
    if (isTiny) {
      QuickPreviewBubble(actions.first(), true, Modifier.fillMaxSize())
    } else if (isWide) {
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        actions.forEach { act ->
          QuickPreviewBubble(act, act == NothingQuickActionType.SPOTIFY, Modifier.weight(1f).height(52.dp))
        }
      }
    } else {
      Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        actions.chunked(2).forEach { pair ->
          Row(modifier = Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            pair.forEach { act ->
              QuickPreviewBubble(act, act == NothingQuickActionType.SPOTIFY, Modifier.weight(1f).fillMaxSize())
            }
          }
        }
      }
    }
  }
}

@Composable
private fun QuickPreviewBubble(item: NothingQuickActionType, isAccent: Boolean, modifier: Modifier) {
  Surface(
    shape = RoundedCornerShape(18.dp),
    color = if (isAccent) NothingRed else WidgetSurfaceDark,
    modifier = modifier,
  ) {
    Box(contentAlignment = Alignment.Center) {
      Text(item.shortCode, fontFamily = MonoFontFamily, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = NothingChalk)
    }
  }
}

private fun batteryColorFor(pct: Int?): Color =
  when {
    pct == null -> NothingAsh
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
