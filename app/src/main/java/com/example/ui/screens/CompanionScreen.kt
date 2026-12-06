package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.rounded.AddToHomeScreen
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.CatchingPokemon
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.DayTimePhase
import com.example.data.model.HabitatTheme
import com.example.data.model.PokeGameCatalog
import com.example.data.model.PokeGameState
import com.example.data.model.PokemonConditionSnapshot
import com.example.data.model.ScreensaverMood
import com.example.ui.components.CircularPokemonStage
import com.example.ui.theme.NothingChalk
import com.example.ui.theme.NothingRed

@Composable
fun CompanionScreen(
  state: PokeGameState,
  condition: PokemonConditionSnapshot,
  isBusy: Boolean,
  onTapStage: () -> Unit,
  onPinCircularWidget: () -> Unit,
  onFeedRazzBerry: () -> Unit,
  onFeedPinapBerry: () -> Unit,
  onSelectHabitat: (HabitatTheme) -> Unit,
  onRefreshWeather: () -> Unit,
  onSearchCityWeather: (String) -> Unit,
  onUseGpsWeather: () -> Unit,
  onOpenEvolutionTab: () -> Unit,
) {
  var previewExpanded2x2 by remember { mutableStateOf(true) }
  var currentMood by remember { mutableStateOf(condition.dominantMood) }
  var cityInput by remember { mutableStateOf("") }

  val activeDex = state.wildSpawnDexNumber ?: state.justCaughtDexNumber ?: state.screensaverDexNumber
  val activePoke = PokeGameCatalog.findByDex(activeDex)
  val isWild = state.wildSpawnDexNumber != null
  val isJustCaught = state.justCaughtDexNumber != null
  val entry = state.caughtEntries[state.screensaverDexNumber]
  val friendship = entry?.friendship ?: 25
  val familyCandies = state.speciesCandies[PokeGameCatalog.familyRootDex(state.screensaverDexNumber)] ?: 0

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    // 1. Live Interactive Circular Widget Studio Card
    item {
      Surface(
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, if (isWild) NothingRed else MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
      ) {
        Column(
          modifier = Modifier.padding(18.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Box(modifier = Modifier.size(8.dp).background(if (isWild) NothingRed else Color(0xFF00C896), CircleShape))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text =
                when {
                  isWild -> "ДИКИЙ ПОКЕМОН РЯДОМ!"
                  isJustCaught -> "УСПЕШНАЯ ПОИМКА!"
                  else -> "КРУГЛЫЙ ВИДЖЕТ · ${currentMood.label.uppercase()}"
                },
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.Bold,
              color = if (isWild) NothingRed else MaterialTheme.colorScheme.onSurface,
              modifier = Modifier.weight(1f),
            )
            FilterChip(
              selected = !previewExpanded2x2,
              onClick = { previewExpanded2x2 = false },
              label = { Text("1×1") },
              colors = FilterChipDefaults.filterChipColors(selectedContainerColor = NothingRed, selectedLabelColor = NothingChalk),
            )
            Spacer(modifier = Modifier.width(6.dp))
            FilterChip(
              selected = previewExpanded2x2,
              onClick = { previewExpanded2x2 = true },
              label = { Text("2×2") },
              colors = FilterChipDefaults.filterChipColors(selectedContainerColor = NothingRed, selectedLabelColor = NothingChalk),
            )
          }

          Spacer(modifier = Modifier.height(14.dp))

          // Real circular preview from 1x1 to 2x2
          Box(
            modifier = Modifier.fillMaxWidth().height(176.dp),
            contentAlignment = Alignment.Center,
          ) {
            CircularPokemonStage(
              pokemon = activePoke,
              habitat = state.habitatTheme,
              condition = condition,
              isWild = isWild,
              isJustCaught = isJustCaught,
              isExpanded2x2 = previewExpanded2x2,
              onTap = onTapStage,
              onMoodChanged = { currentMood = it },
              modifier = Modifier.size(if (previewExpanded2x2) 168.dp else 84.dp),
            )
          }

          Spacer(modifier = Modifier.height(10.dp))

          Text(
            text = "${activePoke.nameRu} (#${activePoke.dexNumber.toString().padStart(3, '0')})",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = condition.reasonText,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )

          if (!isWild) {
            Spacer(modifier = Modifier.height(10.dp))
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = "Дружба $friendship/100",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
              )
              LinearProgressIndicator(
                progress = { (friendship / 100f).coerceIn(0f, 1f) },
                color = NothingRed,
                modifier = Modifier.weight(1f).height(6.dp).clip(RoundedCornerShape(3.dp)),
              )
              Text(
                text = "Конфет: $familyCandies",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }

          Spacer(modifier = Modifier.height(14.dp))

          if (isWild) {
            Button(
              onClick = onTapStage,
              colors = ButtonDefaults.buttonColors(containerColor = NothingRed, contentColor = NothingChalk),
              modifier = Modifier.fillMaxWidth().testTag("catch_wild_btn"),
            ) {
              Icon(Icons.Rounded.CatchingPokemon, contentDescription = null)
              Spacer(modifier = Modifier.width(8.dp))
              Text("Поймать ${activePoke.nameRu} в 1 касание")
            }
          } else {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Button(
                onClick = onTapStage,
                colors = ButtonDefaults.buttonColors(containerColor = NothingRed, contentColor = NothingChalk),
                modifier = Modifier.weight(1f).testTag("pet_companion_btn"),
              ) {
                Icon(Icons.Rounded.Favorite, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Погладить")
              }
              OutlinedButton(
                onClick = onPinCircularWidget,
                modifier = Modifier.weight(1f).testTag("pin_circular_widget_btn"),
              ) {
                Icon(Icons.Rounded.AddToHomeScreen, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("На экран")
              }
            }
          }

          if (condition.evolutionReadyCount > 0) {
            Spacer(modifier = Modifier.height(10.dp))
            Button(
              onClick = onOpenEvolutionTab,
              colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF5B400), contentColor = Color(0xFF0E0F11)),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text("Эволюция готова! Открыть новую форму (${condition.evolutionReadyCount})")
            }
          }
        }
      }
    }

    // 2. Berries & Interaction Boosts
    item {
      Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
      ) {
        Column(modifier = Modifier.padding(16.dp)) {
          Text("Забота и ягоды тренера", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
          Spacer(modifier = Modifier.height(6.dp))
          Text(
            text = "Нажатие по круглому виджету на рабочем столе тоже радует покемона и копит дружбу + конфеты (каждые 5 касаний +1 конфета).",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Spacer(modifier = Modifier.height(10.dp))
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
              onClick = onFeedRazzBerry,
              enabled = state.inventory.razzBerries > 0,
              modifier = Modifier.weight(1f).testTag("feed_razz_btn"),
            ) {
              Text("Малина (${state.inventory.razzBerries})")
            }
            OutlinedButton(
              onClick = onFeedPinapBerry,
              enabled = state.inventory.pinapBerries > 0,
              modifier = Modifier.weight(1f).testTag("feed_pinap_btn"),
            ) {
              Text("Пинап (${state.inventory.pinapBerries})")
            }
          }
          if (state.razzBoostActive) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
              text = "★ Активен бонус Малины: повышен шанс редкого спавна!",
              style = MaterialTheme.typography.labelMedium,
              color = NothingRed,
            )
          }
        }
      }
    }

    // 3. Real-World Factors Panel (Time, Battery, Live Weather)
    item {
      Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text("Живые факторы поведения", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

          // Time & Battery badges
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Surface(
              shape = RoundedCornerShape(14.dp),
              color = MaterialTheme.colorScheme.surfaceContainerHigh,
              modifier = Modifier.weight(1f),
            ) {
              Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(
                  imageVector = if (condition.timePhase == DayTimePhase.NIGHT) Icons.Rounded.NightsStay else Icons.Rounded.WbSunny,
                  contentDescription = null,
                  tint = if (condition.isNightSleep) Color(0xFFFDE68A) else NothingRed,
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                  Text(condition.timePhase.label, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                  Text(
                    text = if (condition.isNightSleep) "Режим сна Zzz" else "Активное время",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
            }

            Surface(
              shape = RoundedCornerShape(14.dp),
              color = MaterialTheme.colorScheme.surfaceContainerHigh,
              modifier = Modifier.weight(1f),
            ) {
              Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(
                  imageVector = if (condition.isCharging) Icons.Rounded.BatteryChargingFull else Icons.Rounded.BatteryStd,
                  contentDescription = null,
                  tint =
                    when {
                      condition.lowBatteryCry -> NothingRed
                      condition.isCharging -> Color(0xFF00C896)
                      condition.heartBoost -> Color(0xFFFF4D54)
                      else -> MaterialTheme.colorScheme.onSurface
                    },
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                  Text(
                    text = "${condition.batteryPercent}%${if (condition.isCharging) " ⚡" else ""}",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                  )
                  Text(
                    text =
                      when {
                        condition.lowBatteryCry -> "<30% · плачет"
                        condition.heartBoost -> ">60% · сердечки ♥"
                        else -> "Обычный заряд"
                      },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
            }
          }

          // Live Open-Meteo Weather Bar
          Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(modifier = Modifier.padding(12.dp)) {
              Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text(
                  text = "${condition.weather.condition.badge} ${condition.weather.cityName}: ${condition.weather.tempCelsius.toInt()}°C · ${condition.weather.condition.label}",
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = FontWeight.Bold,
                  modifier = Modifier.weight(1f),
                )
                IconButton(onClick = onRefreshWeather, enabled = !isBusy) {
                  Icon(Icons.Rounded.Refresh, contentDescription = "Обновить погоду")
                }
                IconButton(onClick = onUseGpsWeather, enabled = !isBusy) {
                  Icon(Icons.Rounded.LocationOn, contentDescription = "Погода по геолокации", tint = NothingRed)
                }
              }
              Spacer(modifier = Modifier.height(6.dp))
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                OutlinedTextField(
                  value = cityInput,
                  onValueChange = { cityInput = it },
                  label = { Text("Город для погоды (напр. Москва)") },
                  singleLine = true,
                  modifier = Modifier.weight(1f).testTag("weather_city_input"),
                )
                Button(
                  onClick = {
                    if (cityInput.isNotBlank()) {
                      onSearchCityWeather(cityInput)
                      cityInput = ""
                    }
                  },
                  enabled = !isBusy && cityInput.isNotBlank(),
                  colors = ButtonDefaults.buttonColors(containerColor = NothingRed, contentColor = NothingChalk),
                ) {
                  Text("ОК")
                }
              }
            }
          }
        }
      }
    }

    // 4. Habitat Theme Picker
    item {
      Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
      ) {
        Column(modifier = Modifier.padding(16.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = NothingRed)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Оформление круга-скринсейвера", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
          }
          Spacer(modifier = Modifier.height(8.dp))
          Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            HabitatTheme.entries.forEach { theme ->
              FilterChip(
                selected = state.habitatTheme == theme,
                onClick = { onSelectHabitat(theme) },
                label = { Text(theme.label) },
                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = NothingRed, selectedLabelColor = NothingChalk),
              )
            }
          }
        }
      }
    }
  }
}
