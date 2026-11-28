package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CatchingPokemon
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.BallType
import com.example.data.model.CreatureSpecies
import com.example.data.model.EncounterStatus
import com.example.data.model.HabitatTheme
import com.example.data.model.PokeGameCatalog
import com.example.data.model.PokeGameState
import com.example.services.WidgetBitmapHelper
import kotlin.math.roundToInt

@Composable
fun PokeDexGameScreen(
  state: PokeGameState,
  onScanWild: () -> Unit,
  onThrowBall: () -> Unit,
  onApplyBerry: () -> Unit,
  onSelectBall: (BallType) -> Unit,
  onReturnScreensaver: () -> Unit,
  onSetScreensaverCreature: (String) -> Unit,
  onSelectHabitat: (HabitatTheme) -> Unit,
  onClaimSupply: () -> Unit,
) {
  val isEncounter = state.status != EncounterStatus.SCREENSAVER && state.activeEncounter != null
  val activeId = if (isEncounter) state.activeEncounter!!.speciesId else state.screensaverSpeciesId
  val activeSpecies = PokeGameCatalog.findById(activeId)
  val xpGoal = PokeGameCatalog.xpForNextLevel(state.trainerLevel)

  val stageArt =
    remember(activeSpecies.id, state.habitatTheme, isEncounter) {
      WidgetBitmapHelper.renderCreatureArtwork(
        species = activeSpecies,
        habitat = state.habitatTheme,
        sizePx = 280,
        isWildEncounter = isEncounter,
      ).asImageBitmap()
    }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    // 1. Trainer Stats & Supply Card
    item {
      Surface(
        shape = RoundedCornerShape(26.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
      ) {
        Column(modifier = Modifier.padding(18.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
              Text("Тренер Ур. ${state.trainerLevel}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
              Text(
                text = "Декс: ${state.caughtEntries.size}/${PokeGameCatalog.speciesList.size} · Поймано: ${state.totalCaught} · Пыль: ${state.stardust}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            FilledTonalButton(onClick = onClaimSupply, modifier = Modifier.testTag("poke_supply_btn")) {
              Icon(Icons.Rounded.Inventory2, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("Припасы")
            }
          }
          Spacer(modifier = Modifier.height(10.dp))
          LinearProgressIndicator(
            progress = { (state.trainerXp.toFloat() / xpGoal.coerceAtLeast(1)).coerceIn(0f, 1f) },
            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
          )
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = "Опыт: ${state.trainerXp} / $xpGoal XP · Серия поимок: ${state.catchStreak}",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
          )
        }
      }
    }

    // 2. Interactive Arena / Screensaver Stage
    item {
      Surface(
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
      ) {
        Column(modifier = Modifier.padding(18.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Surface(shape = RoundedCornerShape(10.dp), color = Color(activeSpecies.element.colorHex)) {
              Text(
                text = if (state.status == EncounterStatus.SCREENSAVER) "На скринсейвере" else "${activeSpecies.element.label} · ${activeSpecies.rarity.label}",
                color = Color.Black,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
              )
            }
            Spacer(modifier = Modifier.weight(1f))
            Text(
              text = "#${activeSpecies.dexNumber.toString().padStart(2, '0')}",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }

          Spacer(modifier = Modifier.height(12.dp))
          Row(verticalAlignment = Alignment.CenterVertically) {
            Image(
              bitmap = stageArt,
              contentDescription = activeSpecies.name,
              modifier = Modifier.size(124.dp).clip(RoundedCornerShape(24.dp)),
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(activeSpecies.name, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
              Spacer(modifier = Modifier.height(4.dp))
              val enc = state.activeEncounter
              if (isEncounter && enc != null) {
                val pct =
                  (PokeGameCatalog.computeCatchChance(
                    species = activeSpecies,
                    ball = state.selectedBall,
                    berryApplied = enc.berryApplied,
                    trainerLevel = state.trainerLevel,
                  ) * 100).roundToInt()
                Text("CP ${enc.cp} · Шанс поимки $pct%", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.height(4.dp))
                Text(enc.statusMessage, style = MaterialTheme.typography.bodyMedium)
              } else {
                val entry = state.caughtEntries[activeSpecies.id]
                Text("Лучший CP: ${entry?.bestCp ?: activeSpecies.minCp} · Дружба: ${entry?.friendshipLevel ?: 1}", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(4.dp))
                Text(activeSpecies.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
              }
            }
          }

          Spacer(modifier = Modifier.height(14.dp))

          // Ball selection strip
          Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            BallType.entries.forEach { ball ->
              val count = PokeGameCatalog.ballCount(state, ball)
              FilterChip(
                selected = state.selectedBall == ball,
                onClick = { onSelectBall(ball) },
                label = { Text("${ball.label} ($count)") },
              )
            }
          }

          Spacer(modifier = Modifier.height(12.dp))

          val inBattle = state.status == EncounterStatus.WILD_APPEARED || state.status == EncounterStatus.BROKE_FREE
          when {
            state.status == EncounterStatus.SCREENSAVER -> {
              Button(
                onClick = onScanWild,
                modifier = Modifier.fillMaxWidth().testTag("poke_scan_btn"),
              ) {
                Icon(Icons.Rounded.Search, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Искать дикого покемона")
              }
            }
            inBattle -> {
              Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalButton(
                  onClick = onApplyBerry,
                  enabled = state.berries > 0 && state.activeEncounter?.berryApplied == false,
                  modifier = Modifier.testTag("poke_berry_btn"),
                ) {
                  Icon(Icons.Rounded.Favorite, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(modifier = Modifier.width(4.dp))
                  Text("Ягода (${state.berries})")
                }
                Button(
                  onClick = onThrowBall,
                  colors = ButtonDefaults.buttonColors(containerColor = Color(state.selectedBall.accentHex), contentColor = Color.Black),
                  modifier = Modifier.weight(1f).testTag("poke_throw_btn"),
                ) {
                  Icon(Icons.Rounded.CatchingPokemon, contentDescription = null)
                  Spacer(modifier = Modifier.width(6.dp))
                  Text("Бросить!")
                }
                OutlinedButton(onClick = onReturnScreensaver) {
                  Text("Уйти")
                }
              }
            }
            state.status == EncounterStatus.CAUGHT -> {
              Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalButton(
                  onClick = { onSetScreensaverCreature(activeSpecies.id) },
                  modifier = Modifier.weight(1f).testTag("poke_pin_caught_btn"),
                ) {
                  Icon(Icons.Rounded.Star, contentDescription = null)
                  Spacer(modifier = Modifier.width(6.dp))
                  Text("На скринсейвер")
                }
                Button(onClick = onScanWild, modifier = Modifier.weight(1f)) {
                  Text("Искать ещё")
                }
              }
            }
            else -> {
              Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onScanWild, modifier = Modifier.weight(1f)) { Text("Искать снова") }
                OutlinedButton(onClick = onReturnScreensaver) { Text("Скринсейвер") }
              }
            }
          }
        }
      }
    }

    // 3. Habitat Theme Picker
    item {
      Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
      ) {
        Column(modifier = Modifier.padding(16.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Фон скринсейвера виджета", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
          }
          Spacer(modifier = Modifier.height(10.dp))
          Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            HabitatTheme.entries.forEach { theme ->
              FilterChip(
                selected = state.habitatTheme == theme,
                onClick = { onSelectHabitat(theme) },
                label = { Text(theme.label) },
              )
            }
          }
        }
      }
    }

    // 4. Pokedex Collection & Screensaver Selector
    item {
      Column(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
        Text(
          text = "Покедекс — нажмите на пойманного для скринсейвера",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
        )
        Spacer(modifier = Modifier.height(10.dp))

        val rows = PokeGameCatalog.speciesList.chunked(2)
        rows.forEach { pair ->
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            pair.forEach { species ->
              val caught = state.caughtEntries[species.id]
              val isScreensaver = state.screensaverSpeciesId == species.id
              PokedexCreatureCard(
                species = species,
                caughtCount = caught?.caughtCount ?: 0,
                bestCp = caught?.bestCp,
                isScreensaver = isScreensaver,
                onSelectForScreensaver = {
                  if (caught != null) onSetScreensaverCreature(species.id)
                },
                modifier = Modifier.weight(1f),
              )
            }
          }
          Spacer(modifier = Modifier.height(10.dp))
        }
      }
    }
  }
}

@Composable
private fun PokedexCreatureCard(
  species: CreatureSpecies,
  caughtCount: Int,
  bestCp: Int?,
  isScreensaver: Boolean,
  onSelectForScreensaver: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val unlocked = caughtCount > 0
  val bmp =
    remember(species.id) {
      WidgetBitmapHelper.renderCreatureArtwork(
        species = species,
        habitat = null,
        sizePx = 140,
      ).asImageBitmap()
    }

  Surface(
    shape = RoundedCornerShape(20.dp),
    color = MaterialTheme.colorScheme.surfaceContainerHigh,
    modifier =
      modifier
        .then(
          if (isScreensaver) {
            Modifier.border(2.5.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(20.dp))
          } else {
            Modifier
          }
        )
        .clickable(enabled = unlocked, onClick = onSelectForScreensaver)
        .alpha(if (unlocked) 1f else 0.52f),
  ) {
    Row(
      modifier = Modifier.padding(10.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Image(
        bitmap = bmp,
        contentDescription = species.name,
        modifier = Modifier.size(52.dp),
      )
      Spacer(modifier = Modifier.width(8.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = if (unlocked) species.name else "???",
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.Bold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = if (unlocked) "CP ${bestCp ?: species.minCp} · ×$caughtCount" else species.rarity.label,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (isScreensaver) {
          Text("★ Скринсейвер", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
        }
      }
    }
  }
}
