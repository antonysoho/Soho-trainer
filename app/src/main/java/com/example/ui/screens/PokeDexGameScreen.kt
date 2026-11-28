package com.example.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CatchingPokemon
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.Gen1Pokemon
import com.example.data.model.HabitatTheme
import com.example.data.model.PokeGameCatalog
import com.example.data.model.PokeGameState
import com.example.services.PokemonSpriteService
import com.example.services.WidgetBitmapHelper
import com.example.ui.theme.NothingChalk
import com.example.ui.theme.NothingRed
import java.io.File

private enum class PokedexFilter(val label: String) {
  ALL("Все 151"),
  CAUGHT("Пойманные"),
  UNCAUGHT("Непойманные"),
}

@Composable
fun PokeDexGameScreen(
  state: PokeGameState,
  onTriggerWildSpawn: () -> Unit,
  onCatchWild: () -> Unit,
  onAcknowledgeCaught: () -> Unit,
  onSetScreensaver: (Int) -> Unit,
  onSelectHabitat: (HabitatTheme) -> Unit,
) {
  val context = LocalContext.current
  var query by remember { mutableStateOf("") }
  var filter by remember { mutableStateOf(PokedexFilter.ALL) }

  val activeDex = state.wildSpawnDexNumber ?: state.justCaughtDexNumber ?: state.screensaverDexNumber
  val activePokemon = PokeGameCatalog.findByDex(activeDex)
  val isWild = state.wildSpawnDexNumber != null
  val isJustCaught = state.justCaughtDexNumber != null
  val xpGoal = PokeGameCatalog.xpForNextLevel(state.trainerLevel)

  val stageSprite by produceState<Bitmap?>(initialValue = null, key1 = activeDex) {
    value = PokemonSpriteService(context).ensureSpriteCached(activeDex)
  }

  val stageArt =
    remember(activeDex, stageSprite, state.habitatTheme, isWild) {
      WidgetBitmapHelper.renderPokemonSceneBitmap(
        pokemon = activePokemon,
        spriteBitmap = stageSprite,
        habitat = state.habitatTheme,
        sizePx = 280,
        isWild = isWild,
      ).asImageBitmap()
    }

  val filteredList =
    remember(query, filter, state.caughtEntries) {
      val q = query.trim().lowercase()
      PokeGameCatalog.gen1List.filter { p ->
        val matchesFilter =
          when (filter) {
            PokedexFilter.ALL -> true
            PokedexFilter.CAUGHT -> state.caughtEntries.containsKey(p.dexNumber)
            PokedexFilter.UNCAUGHT -> !state.caughtEntries.containsKey(p.dexNumber)
          }
        val matchesQuery =
          q.isEmpty() ||
            p.nameRu.lowercase().contains(q) ||
            p.nameEn.lowercase().contains(q) ||
            p.dexNumber.toString() == q.removePrefix("#")
        matchesFilter && matchesQuery
      }
    }

  val chunkedRows = remember(filteredList) { filteredList.chunked(2) }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    // 1. Trainer Stats
    item {
      Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
      ) {
        Column(modifier = Modifier.padding(18.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.size(8.dp).background(NothingRed, CircleShape))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = "КАНТО POKEDEX · УР. ${state.trainerLevel}",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              modifier = Modifier.weight(1f),
            )
            Text(
              text = "${state.caughtEntries.size} / 151",
              style = MaterialTheme.typography.titleMedium,
              color = NothingRed,
              fontWeight = FontWeight.Bold,
            )
          }
          Spacer(modifier = Modifier.height(10.dp))
          LinearProgressIndicator(
            progress = { (state.trainerXp.toFloat() / xpGoal.coerceAtLeast(1)).coerceIn(0f, 1f) },
            color = NothingRed,
            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
          )
          Spacer(modifier = Modifier.height(6.dp))
          Text(
            text = "Опыт: ${state.trainerXp} / $xpGoal XP · Всего поймано: ${state.totalCaught}",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }

    // 2. Active Stage (Wild Encounter or Screensaver)
    item {
      Surface(
        shape = RoundedCornerShape(26.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, if (isWild) NothingRed else MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
      ) {
        Column(modifier = Modifier.padding(18.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Surface(
              shape = RoundedCornerShape(8.dp),
              color = if (isWild) NothingRed else Color(activePokemon.type.colorHex),
            ) {
              Text(
                text =
                  when {
                    isWild -> "ДИКИЙ ПОЯВИЛСЯ"
                    isJustCaught -> "ПОЙМАН!"
                    else -> "СКРИНСЕЙВЕР 1×1"
                  },
                color = if (isWild) NothingChalk else Color.Black,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
              )
            }
            Spacer(modifier = Modifier.weight(1f))
            Text(
              text = "#${activePokemon.dexNumber.toString().padStart(3, '0')}",
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }

          Spacer(modifier = Modifier.height(12.dp))

          Row(verticalAlignment = Alignment.CenterVertically) {
            Image(
              bitmap = stageArt,
              contentDescription = activePokemon.nameRu,
              filterQuality = FilterQuality.None,
              modifier = Modifier.size(118.dp).clip(RoundedCornerShape(22.dp)),
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(activePokemon.nameRu, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
              Text(
                text = "${activePokemon.nameEn} · ${activePokemon.type.label} · ${activePokemon.rarity.label}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Spacer(modifier = Modifier.height(6.dp))
              Text(
                text =
                  when {
                    isWild -> "Нажмите кнопку ниже или прямо на виджет 1×1, чтобы поймать!"
                    isJustCaught -> "Отличная поимка! Можете сразу поставить его на скринсейвер."
                    else -> "Периодически на виджете появляется новый дикий покемон."
                  },
                style = MaterialTheme.typography.bodyMedium,
              )
            }
          }

          Spacer(modifier = Modifier.height(14.dp))

          when {
            isWild -> {
              Button(
                onClick = onCatchWild,
                colors = ButtonDefaults.buttonColors(containerColor = NothingRed, contentColor = NothingChalk),
                modifier = Modifier.fillMaxWidth().testTag("poke_catch_one_tap_btn"),
              ) {
                Icon(Icons.Rounded.CatchingPokemon, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Поймать ${activePokemon.nameRu} в 1 касание!")
              }
            }
            isJustCaught -> {
              Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                  onClick = { onSetScreensaver(activePokemon.dexNumber) },
                  colors = ButtonDefaults.buttonColors(containerColor = NothingRed, contentColor = NothingChalk),
                  modifier = Modifier.weight(1f),
                ) {
                  Icon(Icons.Rounded.Star, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(modifier = Modifier.width(6.dp))
                  Text("На скринсейвер")
                }
                OutlinedButton(onClick = onAcknowledgeCaught) {
                  Text("Готово")
                }
              }
            }
            else -> {
              Button(
                onClick = onTriggerWildSpawn,
                colors = ButtonDefaults.buttonColors(containerColor = NothingRed, contentColor = NothingChalk),
                modifier = Modifier.fillMaxWidth().testTag("poke_spawn_btn"),
              ) {
                Icon(Icons.Rounded.Search, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Приманить дикого покемона на виджет")
              }
            }
          }
        }
      }
    }

    // 3. Habitat Theme Picker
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
            Text("Фон виджета и скринсейвера", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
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

    // 4. Search & Filter for 151 Gen 1 Pokedex
    item {
      Column(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
        Text(
          text = "Покедекс 1 поколения (151)",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
        )
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(
          value = query,
          onValueChange = { query = it },
          label = { Text("Поиск по имени или номеру (#025, Пикачу)") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("pokedex_search_input"),
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          PokedexFilter.entries.forEach { f ->
            FilterChip(
              selected = filter == f,
              onClick = { filter = f },
              label = { Text(f.label) },
              colors = FilterChipDefaults.filterChipColors(selectedContainerColor = NothingRed, selectedLabelColor = NothingChalk),
            )
          }
        }
      }
    }

    items(chunkedRows, key = { row -> row.first().dexNumber }) { pair ->
      Row(
        modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        pair.forEach { pokemon ->
          val caught = state.caughtEntries[pokemon.dexNumber]
          PokedexGen1Card(
            pokemon = pokemon,
            caughtCount = caught?.caughtCount ?: 0,
            isScreensaver = state.screensaverDexNumber == pokemon.dexNumber,
            onSelectForScreensaver = {
              if (caught != null) onSetScreensaver(pokemon.dexNumber)
            },
            modifier = Modifier.weight(1f),
          )
        }
        if (pair.size == 1) {
          Spacer(modifier = Modifier.weight(1f))
        }
      }
    }
  }
}

@Composable
private fun PokedexGen1Card(
  pokemon: Gen1Pokemon,
  caughtCount: Int,
  isScreensaver: Boolean,
  onSelectForScreensaver: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val unlocked = caughtCount > 0
  val cachedFile = remember(pokemon.dexNumber) { PokemonSpriteService(context).spriteFile(pokemon.dexNumber) }
  val spriteModel: Any =
    if (cachedFile.exists()) {
      cachedFile
    } else {
      "https://raw.githubusercontent.com/PokeAPI/sprites/master/sprites/pokemon/${pokemon.dexNumber}.png"
    }

  Surface(
    shape = RoundedCornerShape(18.dp),
    color = MaterialTheme.colorScheme.surfaceContainerHigh,
    border = BorderStroke(if (isScreensaver) 2.dp else 1.dp, if (isScreensaver) NothingRed else MaterialTheme.colorScheme.outline),
    modifier =
      modifier
        .clickable(enabled = unlocked, onClick = onSelectForScreensaver)
        .alpha(if (unlocked) 1f else 0.45f),
  ) {
    Row(
      modifier = Modifier.padding(10.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      AsyncImage(
        model = spriteModel,
        contentDescription = pokemon.nameRu,
        filterQuality = FilterQuality.None,
        modifier = Modifier.size(50.dp),
      )
      Spacer(modifier = Modifier.width(8.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = "#${pokemon.dexNumber.toString().padStart(3, '0')}",
          style = MaterialTheme.typography.labelSmall,
          color = if (isScreensaver) NothingRed else MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
          text = if (unlocked) pokemon.nameRu else pokemon.nameEn,
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.Bold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text =
            when {
              isScreensaver -> "★ Скринсейвер"
              unlocked -> "Пойман ×$caughtCount"
              else -> pokemon.type.label
            },
          style = MaterialTheme.typography.labelSmall,
          color = if (isScreensaver) NothingRed else MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}
