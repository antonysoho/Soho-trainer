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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.AddToHomeScreen
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PhonelinkLock
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.WbSunny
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AppLanguage
import com.example.data.model.DayTimePhase
import com.example.data.model.HabitatTheme
import com.example.data.model.PokeGameCatalog
import com.example.data.model.PokeGameState
import com.example.data.model.PokemonAura
import com.example.data.model.PokemonConditionSnapshot
import com.example.data.model.PokemonHat
import com.example.services.MusicSnapshot
import com.example.ui.components.AppleSegmentedSizeToggle
import com.example.ui.components.CircularPokemonStage
import com.example.ui.components.HabitatSwatchTile
import com.example.ui.components.HatWardrobeTile
import com.example.ui.components.MusicAndWeatherBentoRow
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.AppleEmerald
import com.example.ui.theme.AppleGold
import com.example.ui.theme.NothingChalk
import com.example.ui.theme.NothingRed

@Composable
fun CompanionScreen(
  state: PokeGameState,
  condition: PokemonConditionSnapshot,
  music: MusicSnapshot,
  isBusy: Boolean,
  hasNotificationPermission: Boolean,
  onRequestNotificationPermission: () -> Unit,
  onTapStage: () -> Unit,
  onPinCircularWidget: () -> Unit,
  onPinMusicWidget: () -> Unit,
  onPinWeatherWidget: () -> Unit,
  onPrevMusic: () -> Unit,
  onPlayPauseMusic: () -> Unit,
  onNextMusic: () -> Unit,
  onOpenMusicApp: () -> Unit,
  onSelectHabitat: (HabitatTheme) -> Unit,
  onEquipHat: (PokemonHat) -> Unit,
  onRefreshWeather: () -> Unit,
  onSearchCityWeather: (String) -> Unit,
  onUseGpsWeather: () -> Unit,
  onOpenEvolutionTab: () -> Unit,
  onOpenAchievementsTab: () -> Unit,
) {
  val strings = LocalAppStrings.current
  var previewExpanded2x2 by remember { mutableStateOf(true) }
  var currentMood by remember { mutableStateOf(condition.dominantMood) }
  var cityInput by remember { mutableStateOf("") }

  val isWild = state.wildSpawnDexNumber != null
  val activeDex = state.wildSpawnDexNumber ?: state.screensaverDexNumber
  val activePoke = PokeGameCatalog.findByDex(activeDex)
  val activeEntry = state.caughtEntries[activeDex]
  val activeAura = if (isWild) PokemonAura.NONE else (activeEntry?.specialAura ?: PokemonAura.NONE)
  val rarityOdds = PokeGameCatalog.rarityOddsForScreenOffMinutes(condition.screenOffMinutes)

  val screensaverPoke = PokeGameCatalog.findByDex(state.screensaverDexNumber)
  val screensaverEntry = state.caughtEntries[state.screensaverDexNumber]
  val screensaverProgress =
    remember(screensaverEntry) {
      PokeGameCatalog.computePokemonProgress(
        screensaverActiveMs = screensaverEntry?.screensaverActiveMs ?: 0L,
        tapCount = screensaverEntry?.tapCount ?: 0,
      )
    }

  val activeName = activePoke.displayName(strings.lang)
  val saverName = screensaverPoke.displayName(strings.lang)

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
    verticalArrangement = Arrangement.spacedBy(20.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    // 1. HERO CIRCULAR WIDGET STAGE (Airy, centered Apple-Nothing canvas matching mockup)
    item {
      Column(
        modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        // Subtle live status micro-pill
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.Center,
        ) {
          Box(
            modifier =
              Modifier
                .size(6.dp)
                .background(if (isWild) NothingRed else AppleEmerald, CircleShape),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text =
              if (isWild) strings.wildEncounterTitle
              else "${currentMood.localizedLabel(strings.lang)} · ${condition.batteryPercent}%",
            style = MaterialTheme.typography.labelMedium,
            color = if (isWild) NothingRed else MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
          // Left minimal metadata (#Dex + Rarity color dot)
          Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.width(64.dp),
          ) {
            Text(
              text = "#${activePoke.dexNumber.toString().padStart(3, '0')}",
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.SemiBold,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(3.dp))
            Box(
              modifier = Modifier.size(7.dp).background(Color(activePoke.rarity.colorHex), CircleShape),
            )
          }

          Box(
            modifier = Modifier.size(184.dp),
            contentAlignment = Alignment.Center,
          ) {
            CircularPokemonStage(
              pokemon = activePoke,
              habitat = state.habitatTheme,
              condition = condition,
              aura = activeAura,
              hat = state.equippedHat,
              isWild = isWild,
              isExpanded2x2 = previewExpanded2x2,
              onTap = onTapStage,
              onMoodChanged = { currentMood = it },
              modifier = Modifier.size(if (previewExpanded2x2) 180.dp else 98.dp),
            )
          }

          // Right minimal metadata (Lv. 1..99)
          Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.width(64.dp),
          ) {
            Text(
              text =
                when {
                  isWild -> strings.wildBadgeShort
                  strings.lang == AppLanguage.RU -> "Ур. ${screensaverProgress.level}"
                  else -> "Lv. ${screensaverProgress.level}"
                },
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.SemiBold,
              color = if (screensaverProgress.isMaxLevel && !isWild) AppleGold else MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
              text = activePoke.rarity.localizedLabel(strings.lang),
              style = MaterialTheme.typography.labelSmall,
              color = Color(activePoke.rarity.colorHex),
              maxLines = 1,
            )
          }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Text(
          text = activeName,
          style = MaterialTheme.typography.headlineSmall,
          fontWeight = FontWeight.Bold,
        )

        if (activeAura != PokemonAura.NONE) {
          Spacer(modifier = Modifier.height(2.dp))
          Text(
            text = strings.specialVersionTag.format(activeAura.localizedLabel(strings.lang)),
            style = MaterialTheme.typography.labelSmall,
            color = Color(activeAura.primaryHex),
          )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Text(
          text = strings.widgetSizeHeader,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          letterSpacing = 1.sp,
        )
        Spacer(modifier = Modifier.height(6.dp))
        AppleSegmentedSizeToggle(
          is2x2 = previewExpanded2x2,
          onSelect = { previewExpanded2x2 = it },
        )

        Spacer(modifier = Modifier.height(14.dp))

        // Refined balanced action + Add to Home row
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          if (isWild) {
            Button(
              onClick = onTapStage,
              shape = RoundedCornerShape(14.dp),
              colors = ButtonDefaults.buttonColors(containerColor = NothingRed, contentColor = NothingChalk),
              modifier = Modifier.weight(1f).height(42.dp).testTag("catch_wild_btn"),
            ) {
              Icon(Icons.Rounded.Star, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text(strings.catchAndReturnBtn.format(activeName), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
          } else {
            Surface(
              shape = RoundedCornerShape(14.dp),
              color = MaterialTheme.colorScheme.surfaceContainerHigh,
              border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline),
              modifier =
                Modifier
                  .weight(1f)
                  .height(42.dp)
                  .clip(RoundedCornerShape(14.dp))
                  .clickable(onClick = onTapStage)
                  .testTag("tap_companion_btn"),
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.padding(horizontal = 12.dp),
              ) {
                Icon(Icons.Rounded.TouchApp, contentDescription = null, tint = NothingRed, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(strings.cheerShortBtn, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
              }
            }
          }

          Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline),
            modifier =
              Modifier
                .weight(1f)
                .height(42.dp)
                .clip(RoundedCornerShape(14.dp))
                .clickable(onClick = onPinCircularWidget)
                .testTag("pin_circular_widget_btn"),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.Center,
              modifier = Modifier.padding(horizontal = 12.dp),
            ) {
              Icon(Icons.AutoMirrored.Rounded.AddToHomeScreen, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text(strings.addShort, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            }
          }
        }

        if (condition.evolutionReadyCount > 0) {
          Spacer(modifier = Modifier.height(10.dp))
          Button(
            onClick = onOpenEvolutionTab,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = AppleGold, contentColor = Color(0xFF0E0F11)),
            modifier = Modifier.fillMaxWidth().height(40.dp),
          ) {
            Text(strings.evolutionReadyBtn.format(condition.evolutionReadyCount))
          }
        }
      }
    }

    // 2. PIXEL HAT WARDROBE (Frameless minimalist shelf matching mockup)
    item {
      Column(
        modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = strings.hatWardrobeHeader,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            letterSpacing = 1.sp,
          )
          Text(
            text = "${state.unlockedHats.count { it != PokemonHat.NONE }} / ${PokemonHat.entries.size - 1}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.clickable(onClick = onOpenAchievementsTab),
          )
        }
        Row(
          modifier = Modifier.horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          PokemonHat.entries.forEach { hat ->
            HatWardrobeTile(
              hat = hat,
              accentRgb = screensaverPoke.type.colorHex.toInt(),
              unlocked = state.unlockedHats.contains(hat),
              selected = state.equippedHat == hat,
              onClick = { onEquipHat(hat) },
            )
          }
        }
      }
    }

    // 3. BACKGROUND COLOR (Frameless minimalist swatches matching mockup)
    item {
      Column(
        modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Text(
          text = strings.bgColorHeader,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          letterSpacing = 1.sp,
        )
        Row(
          modifier = Modifier.horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          HabitatTheme.entries.forEach { theme ->
            HabitatSwatchTile(
              theme = theme,
              selected = state.habitatTheme == theme,
              onClick = { onSelectHabitat(theme) },
            )
          }
        }
      }
    }

    // 4. BENTO 2-COLUMN MUSIC & WEATHER WIDGETS + ADD BUTTONS
    item {
      MusicAndWeatherBentoRow(
        companionPokemon = screensaverPoke,
        pokemonLevel = screensaverProgress.level,
        aura = screensaverEntry?.specialAura ?: PokemonAura.NONE,
        hat = state.equippedHat,
        music = music,
        condition = condition,
        isBusy = isBusy,
        onPrev = onPrevMusic,
        onPlayPause = onPlayPauseMusic,
        onNext = onNextMusic,
        onOpenPlayer = onOpenMusicApp,
        onRefreshWeather = onRefreshWeather,
        onPinMusicWidget = onPinMusicWidget,
        onPinWeatherWidget = onPinWeatherWidget,
        modifier = Modifier.widthIn(max = 680.dp),
      )
    }

    // Optional compact push prompt if permission missing
    if (!hasNotificationPermission) {
      item {
        Surface(
          shape = RoundedCornerShape(18.dp),
          color = Color(0xFF14161D),
          border = BorderStroke(0.8.dp, NothingRed.copy(alpha = 0.45f)),
          modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = NothingRed, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(strings.pushBannerTitle, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
              Text(strings.pushBannerDesc, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(modifier = Modifier.width(8.dp))
            OutlinedButton(onClick = onRequestNotificationPermission, shape = RoundedCornerShape(10.dp)) {
              Text(strings.enableShort)
            }
          }
        }
      }
    }

    // 5. Minimalist Level 1..99 Progress Card
    item {
      val activeHours = (screensaverEntry?.screensaverActiveMs ?: 0L) / 3_600_000.0
      val daysApprox = activeHours / 24.0
      val xpRatio =
        if (screensaverProgress.isMaxLevel) 1f
        else (screensaverProgress.xpInLevel.toFloat() / screensaverProgress.xpToNextLevel.coerceAtLeast(1)).coerceIn(0f, 1f)

      Surface(
        shape = RoundedCornerShape(20.dp),
        color = Color(0xFF14161D),
        border = BorderStroke(0.8.dp, if (screensaverProgress.isMaxLevel) AppleGold.copy(alpha = 0.6f) else Color(0xFF262934)),
        modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = if (screensaverProgress.isMaxLevel) AppleGold else NothingRed, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = strings.levelTitlePrefix.format(saverName, screensaverProgress.level, PokeGameCatalog.MAX_POKEMON_LEVEL),
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.SemiBold,
              modifier = Modifier.weight(1f),
            )
            Text(
              text =
                if (screensaverProgress.isMaxLevel) "MAX ★"
                else "${screensaverProgress.xpInLevel}/${screensaverProgress.xpToNextLevel}",
              style = MaterialTheme.typography.labelSmall,
              color = if (screensaverProgress.isMaxLevel) AppleGold else MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          LinearProgressIndicator(
            progress = { xpRatio },
            color = if (screensaverProgress.isMaxLevel) AppleGold else NothingRed,
            modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp)),
          )
          Text(
            text = strings.screensaverTimeSummary.format(activeHours, daysApprox),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }

    // 6. Clean Live Telemetry + City Weather Search
    item {
      Column(
        modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Text(
          text = strings.liveEnvTitle,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          letterSpacing = 1.sp,
        )

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          Surface(
            shape = RoundedCornerShape(16.dp),
            color = Color(0xFF14161D),
            border = BorderStroke(0.8.dp, Color(0xFF262934)),
            modifier = Modifier.weight(1f),
          ) {
            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = if (condition.timePhase == DayTimePhase.NIGHT) Icons.Rounded.NightsStay else Icons.Rounded.WbSunny,
                contentDescription = null,
                tint = if (condition.isNightSleep) Color(0xFFFDE68A) else NothingRed,
                modifier = Modifier.size(16.dp),
              )
              Spacer(modifier = Modifier.width(8.dp))
              Column {
                Text(if (condition.isNightSleep) strings.statusSleep else strings.statusActive, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                Text(condition.timePhase.localizedLabel(strings.lang).substringBefore(' '), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
              }
            }
          }

          Surface(
            shape = RoundedCornerShape(16.dp),
            color = Color(0xFF14161D),
            border = BorderStroke(0.8.dp, Color(0xFF262934)),
            modifier = Modifier.weight(1f),
          ) {
            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = if (condition.isCharging) Icons.Rounded.BatteryChargingFull else Icons.Rounded.BatteryStd,
                contentDescription = null,
                tint = if (condition.lowBatteryCry) NothingRed else AppleEmerald,
                modifier = Modifier.size(16.dp),
              )
              Spacer(modifier = Modifier.width(8.dp))
              Column {
                Text(strings.ringBatteryLabel.format(condition.batteryPercent, if (condition.isCharging) " ⚡" else ""), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                Text(
                  text =
                    when {
                      condition.lowBatteryCry -> strings.batteryLow
                      condition.heartBoost -> strings.batteryHigh
                      else -> strings.batteryNormal
                    },
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1,
                )
              }
            }
          }

          Surface(
            shape = RoundedCornerShape(16.dp),
            color = Color(0xFF14161D),
            border = BorderStroke(0.8.dp, Color(0xFF262934)),
            modifier = Modifier.weight(1f),
          ) {
            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = Icons.Rounded.PhonelinkLock,
                contentDescription = null,
                tint = if (condition.screenOffMinutes >= 60L) Color(0xFFC084FC) else NothingRed,
                modifier = Modifier.size(16.dp),
              )
              Spacer(modifier = Modifier.width(8.dp))
              Column {
                Text("${condition.screenOffMinutes}m", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                Text("${rarityOdds.rarePct + rarityOdds.epicPct + rarityOdds.legendaryPct}%", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
              }
            }
          }
        }

        // Sleek rounded capsule city weather search
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = Color(0xFF14161D),
          border = BorderStroke(0.8.dp, Color(0xFF262934)),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(Icons.Rounded.Search, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Box(modifier = Modifier.weight(1f)) {
              if (cityInput.isEmpty()) {
                Text(
                  text = strings.cityWeatherLabel,
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              BasicTextField(
                value = cityInput,
                onValueChange = { cityInput = it },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
                cursorBrush = SolidColor(NothingRed),
                modifier = Modifier.fillMaxWidth().testTag("weather_city_input"),
              )
            }
            IconButton(onClick = onUseGpsWeather, enabled = !isBusy, modifier = Modifier.size(34.dp)) {
              Icon(
                Icons.Rounded.LocationOn,
                contentDescription = "GPS",
                tint = NothingRed,
                modifier = Modifier.size(18.dp),
              )
            }
            IconButton(onClick = onRefreshWeather, enabled = !isBusy, modifier = Modifier.size(34.dp)) {
              Icon(
                Icons.Rounded.Refresh,
                contentDescription = "Refresh",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
              )
            }
            if (cityInput.isNotBlank()) {
              Surface(
                shape = RoundedCornerShape(10.dp),
                color = NothingRed,
                modifier =
                  Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(enabled = !isBusy) {
                      onSearchCityWeather(cityInput)
                      cityInput = ""
                    },
              ) {
                Text(
                  text = strings.okBtn,
                  style = MaterialTheme.typography.labelMedium,
                  color = NothingChalk,
                  fontWeight = FontWeight.SemiBold,
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                )
              }
            }
          }
        }
      }
    }
  }
}
