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
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.PhonelinkLock
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.WbSunny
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.DayTimePhase
import com.example.data.model.HabitatTheme
import com.example.data.model.PokeGameCatalog
import com.example.data.model.PokeGameState
import com.example.data.model.PokemonAura
import com.example.data.model.PokemonConditionSnapshot
import com.example.data.model.PokemonHat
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
  onSelectHabitat: (HabitatTheme) -> Unit,
  onEquipHat: (PokemonHat) -> Unit,
  onRefreshWeather: () -> Unit,
  onSearchCityWeather: (String) -> Unit,
  onUseGpsWeather: () -> Unit,
  onOpenEvolutionTab: () -> Unit,
  onOpenAchievementsTab: () -> Unit,
) {
  var previewExpanded2x2 by remember { mutableStateOf(true) }
  var currentMood by remember { mutableStateOf(condition.dominantMood) }
  var cityInput by remember { mutableStateOf("") }

  val isWild = state.wildSpawnDexNumber != null
  val activeDex = state.wildSpawnDexNumber ?: state.screensaverDexNumber
  val activePoke = PokeGameCatalog.findByDex(activeDex)
  val activeEntry = state.caughtEntries[activeDex]
  val activeAura = if (isWild) PokemonAura.NONE else (activeEntry?.specialAura ?: PokemonAura.NONE)
  val rarityOdds = PokeGameCatalog.rarityOddsForScreenOffMinutes(condition.screenOffMinutes)

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    // 1. Circular Live Widget Studio Card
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
                if (isWild) "ДИКИЙ ПОКЕМОН НА ВИДЖЕТЕ!"
                else "СКРИНСЕЙВЕР · ${currentMood.label.uppercase()}",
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

          Box(
            modifier = Modifier.fillMaxWidth().height(176.dp),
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
              modifier = Modifier.size(if (previewExpanded2x2) 168.dp else 84.dp),
            )
          }

          Spacer(modifier = Modifier.height(10.dp))

          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Text(
              text = "${activePoke.nameRu} (#${activePoke.dexNumber.toString().padStart(3, '0')})",
              style = MaterialTheme.typography.headlineSmall,
              fontWeight = FontWeight.Bold,
            )
            Surface(
              shape = RoundedCornerShape(8.dp),
              color = Color(activePoke.rarity.colorHex).copy(alpha = 0.2f),
              border = BorderStroke(1.dp, Color(activePoke.rarity.colorHex)),
            ) {
              Text(
                text = activePoke.rarity.label,
                style = MaterialTheme.typography.labelSmall,
                color = Color(activePoke.rarity.colorHex),
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
              )
            }
          }

          if (activeAura != PokemonAura.NONE) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text = "★ ${activeAura.label}",
              style = MaterialTheme.typography.labelMedium,
              color = Color(activeAura.primaryHex),
              fontWeight = FontWeight.Bold,
            )
          }

          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = condition.reasonText,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )

          Spacer(modifier = Modifier.height(14.dp))

          if (isWild) {
            Button(
              onClick = onTapStage,
              colors = ButtonDefaults.buttonColors(containerColor = NothingRed, contentColor = NothingChalk),
              modifier = Modifier.fillMaxWidth().testTag("catch_wild_btn"),
            ) {
              Icon(Icons.Rounded.CatchingPokemon, contentDescription = null)
              Spacer(modifier = Modifier.width(8.dp))
              Text("Поймать ${activePoke.nameRu} и вернуть сейвер")
            }
          } else {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Button(
                onClick = onTapStage,
                colors = ButtonDefaults.buttonColors(containerColor = NothingRed, contentColor = NothingChalk),
                modifier = Modifier.weight(1f).testTag("tap_companion_btn"),
              ) {
                Icon(Icons.Rounded.TouchApp, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Порадовать")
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

    // 2. Hat Wardrobe Card
    item {
      Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
      ) {
        Column(modifier = Modifier.padding(16.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Rounded.Checkroom, contentDescription = null, tint = NothingRed)
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = "Гардероб шапок (${state.unlockedHats.count { it != PokemonHat.NONE }} / ${PokemonHat.entries.size - 1})",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              modifier = Modifier.weight(1f),
            )
            OutlinedButton(onClick = onOpenAchievementsTab) {
              Text("Награды")
            }
          }
          Spacer(modifier = Modifier.height(6.dp))
          Text(
            text = "Открывайте шапки за достижения и надевайте на скринсейвер прямо на рабочий стол.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Spacer(modifier = Modifier.height(10.dp))
          Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            PokemonHat.entries.forEach { hat ->
              val unlocked = state.unlockedHats.contains(hat)
              val selected = state.equippedHat == hat
              FilterChip(
                selected = selected,
                enabled = unlocked,
                onClick = { onEquipHat(hat) },
                leadingIcon =
                  if (!unlocked) {
                    { Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(14.dp)) }
                  } else null,
                label = { Text(hat.label) },
                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = NothingRed, selectedLabelColor = NothingChalk),
              )
            }
          }
        }
      }
    }

    // 3. Contrast Backgrounds Picker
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
            Text("Контрастные фоны виджета", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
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
                leadingIcon = {
                  Box(modifier = Modifier.size(12.dp).background(Color(theme.bgTopHex), CircleShape))
                },
                label = { Text(theme.label) },
                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = NothingRed, selectedLabelColor = NothingChalk),
              )
            }
          }
        }
      }
    }

    // 4. Live Behavior Factors (Time, Battery Ring, Music Dance, Screen-off Streak, Weather)
    item {
      Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text("Живые факторы поведения", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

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
                    text = if (condition.isNightSleep) "Ночной сон Zzz" else "Бодрое время",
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
                      condition.heartBoost -> Color(0xFF4ADE80)
                      else -> MaterialTheme.colorScheme.onSurface
                    },
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                  Text(
                    text = "Контур ${condition.batteryPercent}%${if (condition.isCharging) " ⚡" else ""}",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                  )
                  Text(
                    text =
                      when {
                        condition.lowBatteryCry -> "<30% · слёзы"
                        condition.heartBoost -> ">60% · сердечки ♥"
                        else -> "Шкала по кругу"
                      },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
            }
          }

          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Surface(
              shape = RoundedCornerShape(14.dp),
              color = MaterialTheme.colorScheme.surfaceContainerHigh,
              modifier = Modifier.weight(1f),
            ) {
              Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(
                  imageVector = Icons.Rounded.MusicNote,
                  contentDescription = null,
                  tint = if (condition.isMusicPlaying) Color(0xFF22D3EE) else MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                  Text(
                    text = if (condition.isMusicPlaying) "Музыка играет ♪" else "Плеер на паузе",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                  )
                  Text(
                    text = if (condition.isMusicPlaying) "Покемон танцует!" else "Включите трек для танца",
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
                  imageVector = Icons.Rounded.PhonelinkLock,
                  contentDescription = null,
                  tint = if (condition.screenOffMinutes >= 60L) Color(0xFFC084FC) else NothingRed,
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                  Text(
                    text = "Без экрана: ${condition.screenOffMinutes}м",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                  )
                  Text(
                    text = "Редк+: ${rarityOdds.rarePct + rarityOdds.epicPct + rarityOdds.legendaryPct}%",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
            }
          }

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
  }
}
