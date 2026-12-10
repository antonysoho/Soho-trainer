package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.AddToHomeScreen
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AppLanguage
import com.example.data.model.Gen1Pokemon
import com.example.data.model.HabitatTheme
import com.example.data.model.PokemonAura
import com.example.data.model.PokemonConditionSnapshot
import com.example.data.model.PokemonHat
import com.example.data.model.WeatherCondition
import com.example.services.HatAndAuraRenderer
import com.example.services.MusicSnapshot
import com.example.services.PokemonSpriteService
import com.example.services.WidgetBitmapHelper
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.AppleCyan
import com.example.ui.theme.AppleGold
import com.example.ui.theme.NothingChalk
import com.example.ui.theme.NothingRed

@Composable
fun AppleSegmentedSizeToggle(
  is2x2: Boolean,
  onSelect: (Boolean) -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    shape = RoundedCornerShape(999.dp),
    color = MaterialTheme.colorScheme.surfaceContainerHigh,
    border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline),
    modifier = modifier,
  ) {
    Row(
      modifier = Modifier.padding(3.dp),
      horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
      listOf(false to "1×1", true to "2×2").forEach { (value, label) ->
        val selected = is2x2 == value
        val bg by animateColorAsState(
          targetValue = if (selected) NothingRed else Color.Transparent,
          label = "seg_bg",
        )
        Surface(
          shape = RoundedCornerShape(999.dp),
          color = bg,
          modifier =
            Modifier
              .clip(RoundedCornerShape(999.dp))
              .clickable { onSelect(value) },
        ) {
          Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = if (selected) NothingChalk else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
          )
        }
      }
    }
  }
}

@Composable
fun AddToHomeScreenButton(
  label: String,
  testTag: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  compact: Boolean = false,
) {
  Surface(
    shape = RoundedCornerShape(if (compact) 12.dp else 14.dp),
    color = MaterialTheme.colorScheme.surfaceContainerHigh,
    border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline),
    modifier =
      modifier
        .fillMaxWidth()
        .height(if (compact) 34.dp else 40.dp)
        .clip(RoundedCornerShape(if (compact) 12.dp else 14.dp))
        .clickable(onClick = onClick)
        .testTag(testTag),
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.Center,
      modifier = Modifier.padding(horizontal = 10.dp),
    ) {
      Icon(
        imageVector = Icons.AutoMirrored.Rounded.AddToHomeScreen,
        contentDescription = null,
        tint = NothingRed,
        modifier = Modifier.size(if (compact) 14.dp else 16.dp),
      )
      Spacer(modifier = Modifier.width(6.dp))
      Text(
        text = label,
        style = if (compact) MaterialTheme.typography.labelSmall else MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurface,
        fontWeight = FontWeight.SemiBold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

/**
 * Refined 2-column Bento preview matching the mockup: compact Music widget + compact Weather widget side-by-side.
 */
@Composable
fun MusicAndWeatherBentoRow(
  companionPokemon: Gen1Pokemon,
  pokemonLevel: Int,
  aura: PokemonAura,
  hat: PokemonHat,
  music: MusicSnapshot,
  condition: PokemonConditionSnapshot,
  isBusy: Boolean,
  onPrev: () -> Unit,
  onPlayPause: () -> Unit,
  onNext: () -> Unit,
  onOpenPlayer: () -> Unit,
  onRefreshWeather: () -> Unit,
  onPinMusicWidget: () -> Unit,
  onPinWeatherWidget: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val strings = LocalAppStrings.current
  val context = LocalContext.current
  val spriteService = remember(context) { PokemonSpriteService(context) }
  val initialBmp = remember(companionPokemon.dexNumber) { spriteService.loadCachedSpriteBitmap(companionPokemon.dexNumber) }
  val spriteBmp by produceState<Bitmap?>(initialValue = initialBmp, key1 = companionPokemon.dexNumber) {
    if (value == null) {
      value = spriteService.ensureSpriteCached(companionPokemon.dexNumber)
    }
  }

  var animFrame by remember { mutableIntStateOf(0) }
  LaunchedEffect(companionPokemon.dexNumber, music.isPlaying, condition.weather.condition) {
    while (true) {
      delay(280L)
      animFrame = (animFrame + 1) % 8
    }
  }

  val musicCompanionFrames =
    remember(companionPokemon.dexNumber, spriteBmp, aura, hat, music.isPlaying, condition.isNightSleep) {
      WidgetBitmapHelper.renderCompanionBadgeFrames(
        pokemon = companionPokemon,
        spriteBitmap = spriteBmp,
        aura = aura,
        hat = hat,
        weather = null,
        isMusicActive = music.isPlaying,
        isSleeping = condition.isNightSleep && !music.isPlaying,
        sizePx = 96,
      ).map { it.asImageBitmap() }
    }

  val weather = condition.weather
  val weatherCompanionFrames =
    remember(companionPokemon.dexNumber, spriteBmp, aura, hat, weather.condition, condition.isNightSleep, music.isPlaying) {
      WidgetBitmapHelper.renderCompanionBadgeFrames(
        pokemon = companionPokemon,
        spriteBitmap = spriteBmp,
        aura = aura,
        hat = hat,
        weather = weather.condition,
        isMusicActive = music.isPlaying,
        isSleeping = condition.isNightSleep && !music.isPlaying,
        sizePx = 96,
      ).map { it.asImageBitmap() }
    }

  val musicCompanionBadge = musicCompanionFrames[animFrame % musicCompanionFrames.size]
  val weatherCompanionBadge = weatherCompanionFrames[animFrame % weatherCompanionFrames.size]

  val companionName = companionPokemon.displayName(strings.lang)

  Row(
    modifier = modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    // Left Bento: Music Widget + Pin
    Column(
      modifier = Modifier.weight(1f),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Surface(
        shape = RoundedCornerShape(22.dp),
        color = Color(0xFF14161D),
        border = BorderStroke(0.8.dp, if (music.isPlaying) AppleCyan.copy(alpha = 0.45f) else Color(0xFF262934)),
        modifier = Modifier.fillMaxWidth().height(172.dp).testTag("music_widget_preview_card"),
      ) {
        Column(
          modifier = Modifier.padding(14.dp).fillMaxHeight(),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.SpaceBetween,
        ) {
          val needsTrackAccess = !music.hasTrackAccess
          Column(
            modifier = Modifier.fillMaxWidth().clickable(onClick = onOpenPlayer),
            horizontalAlignment = Alignment.Start,
          ) {
            Text(
              text = if (music.isPlaying) strings.nowPlayingTag else strings.musicWidgetTag,
              style = MaterialTheme.typography.labelSmall,
              color = if (music.isPlaying) AppleCyan else Color(0xFF8E9099),
              letterSpacing = 0.8.sp,
              maxLines = 1,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
              text = music.trackTitle,
              style = MaterialTheme.typography.titleSmall,
              color = Color(0xFFF5F5F7),
              fontWeight = FontWeight.SemiBold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text =
                if (needsTrackAccess) {
                  if (strings.lang == AppLanguage.RU) "Вкл. названия →" else "Enable titles →"
                } else {
                  music.artistName
                },
              style = MaterialTheme.typography.labelSmall,
              color = if (needsTrackAccess) AppleGold else Color(0xFF8E9099),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }

          Image(
            bitmap = musicCompanionBadge,
            contentDescription = companionName,
            filterQuality = FilterQuality.None,
            modifier = Modifier.size(54.dp).clickable(onClick = onOpenPlayer),
          )

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              imageVector = Icons.Rounded.SkipPrevious,
              contentDescription = if (strings.lang == AppLanguage.RU) "Предыдущий" else "Previous",
              tint = Color(0xFFD1D1D6),
              modifier = Modifier.size(24.dp).clip(CircleShape).clickable(onClick = onPrev),
            )
            Surface(
              shape = CircleShape,
              color = if (music.isPlaying) NothingRed else Color(0xFFF5F5F7),
              modifier = Modifier.size(34.dp).clip(CircleShape).clickable(onClick = onPlayPause),
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(
                  imageVector = if (music.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                  contentDescription = if (music.isPlaying) "Pause" else "Play",
                  tint = if (music.isPlaying) Color.White else Color(0xFF111216),
                  modifier = Modifier.size(18.dp),
                )
              }
            }
            Icon(
              imageVector = Icons.Rounded.SkipNext,
              contentDescription = if (strings.lang == AppLanguage.RU) "Следующий" else "Next",
              tint = Color(0xFFD1D1D6),
              modifier = Modifier.size(24.dp).clip(CircleShape).clickable(onClick = onNext),
            )
          }
        }
      }

      AddToHomeScreenButton(
        label = strings.addShort,
        testTag = "pin_music_widget_btn",
        onClick = onPinMusicWidget,
        compact = true,
      )
    }

    // Right Bento: Weather Widget + Pin
    Column(
      modifier = Modifier.weight(1f),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Surface(
        shape = RoundedCornerShape(22.dp),
        color = Color(0xFF14161D),
        border = BorderStroke(0.8.dp, Color(0xFF262934)),
        modifier = Modifier.fillMaxWidth().height(172.dp).testTag("weather_widget_preview_card"),
      ) {
        Column(
          modifier = Modifier.padding(14.dp).fillMaxHeight(),
          verticalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = strings.weatherWidgetTag,
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFF8E9099),
                letterSpacing = 0.8.sp,
                maxLines = 1,
              )
              Text(
                text = weather.cityName,
                style = MaterialTheme.typography.titleSmall,
                color = Color(0xFFF5F5F7),
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
            IconButton(
              onClick = onRefreshWeather,
              enabled = !isBusy,
              modifier = Modifier.size(24.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.Refresh,
                contentDescription = if (strings.lang == AppLanguage.RU) "Обновить" else "Refresh",
                tint = Color(0xFF8E9099),
                modifier = Modifier.size(15.dp),
              )
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column {
              Text(
                text = "${weather.tempCelsius.toInt()}°C",
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFFF5F5F7),
                letterSpacing = (-1).sp,
              )
              Text(
                text = "${weather.condition.badge} ${weather.condition.localizedLabel(strings.lang)}",
                style = MaterialTheme.typography.labelSmall,
                color = AppleCyan,
                maxLines = 1,
              )
              Text(
                text = if (strings.lang == AppLanguage.RU) "Ур.$pokemonLevel" else "Lv.$pokemonLevel",
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFF8E9099),
              )
            }

            Image(
              bitmap = weatherCompanionBadge,
              contentDescription = companionName,
              filterQuality = FilterQuality.None,
              modifier = Modifier.size(54.dp),
            )
          }
        }
      }

      AddToHomeScreenButton(
        label = strings.addShort,
        testTag = "pin_weather_widget_btn",
        onClick = onPinWeatherWidget,
        compact = true,
      )
    }
  }
}

@Composable
fun HatWardrobeTile(
  hat: PokemonHat,
  accentRgb: Int,
  unlocked: Boolean,
  selected: Boolean,
  onClick: () -> Unit,
) {
  val strings = LocalAppStrings.current
  val previewBmp =
    remember(hat, accentRgb) {
      HatAndAuraRenderer.renderHatThumbnailBitmap(hat = hat, accentRgb = accentRgb, sizePx = 80).asImageBitmap()
    }

  val shortTitle = hat.localizedShort(strings.lang)

  Column(
    horizontalAlignment = Alignment.CenterHorizontally,
    modifier =
      Modifier
        .width(66.dp)
        .clip(RoundedCornerShape(16.dp))
        .clickable(enabled = unlocked, onClick = onClick)
        .alpha(if (unlocked) 1f else 0.40f)
        .padding(vertical = 2.dp),
  ) {
    Box(
      modifier =
        Modifier
          .size(62.dp)
          .clip(RoundedCornerShape(16.dp))
          .background(if (selected) NothingRed else Color(0xFF171921))
          .border(
            width = if (selected) 0.dp else 0.8.dp,
            color = if (selected) Color.Transparent else if (hat == PokemonHat.CROWN && unlocked) AppleGold.copy(alpha = 0.55f) else Color(0xFF282B36),
            shape = RoundedCornerShape(16.dp),
          ),
      contentAlignment = Alignment.Center,
    ) {
      Image(
        bitmap = previewBmp,
        contentDescription = hat.localizedLabel(strings.lang),
        filterQuality = FilterQuality.None,
        modifier = Modifier.size(44.dp),
      )
      if (!unlocked) {
        Box(
          modifier =
            Modifier
              .align(Alignment.TopEnd)
              .padding(4.dp)
              .size(15.dp)
              .clip(CircleShape)
              .background(Color(0xCC08090C)),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Rounded.Lock,
            contentDescription = if (strings.lang == AppLanguage.RU) "Заблокировано" else "Locked",
            tint = Color(0xFFF5F5F7),
            modifier = Modifier.size(9.dp),
          )
        }
      }
    }
    Spacer(modifier = Modifier.height(6.dp))
    Text(
      text = shortTitle,
      style = MaterialTheme.typography.labelSmall,
      color = if (selected) Color(0xFFF5F5F7) else MaterialTheme.colorScheme.onSurfaceVariant,
      fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

@Composable
fun HabitatSwatchTile(
  theme: HabitatTheme,
  selected: Boolean,
  onClick: () -> Unit,
) {
  val strings = LocalAppStrings.current
  Column(
    horizontalAlignment = Alignment.CenterHorizontally,
    modifier =
      Modifier
        .width(62.dp)
        .clip(RoundedCornerShape(14.dp))
        .clickable(onClick = onClick)
        .padding(vertical = 2.dp),
  ) {
    Box(
      modifier =
        Modifier
          .size(50.dp)
          .clip(RoundedCornerShape(14.dp))
          .background(Brush.verticalGradient(listOf(Color(theme.bgTopHex), Color(theme.bgBottomHex))))
          .border(
            width = if (selected) 2.dp else 0.8.dp,
            color = if (selected) Color(0xFFF5F5F7) else Color(0xFF282B36),
            shape = RoundedCornerShape(14.dp),
          ),
    )
    Spacer(modifier = Modifier.height(6.dp))
    Text(
      text = theme.localizedLabel(strings.lang).substringBefore(' '),
      style = MaterialTheme.typography.labelSmall,
      color = if (selected) Color(0xFFF5F5F7) else MaterialTheme.colorScheme.onSurfaceVariant,
      fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}
