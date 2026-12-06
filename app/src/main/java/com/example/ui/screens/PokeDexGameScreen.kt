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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.Gen1Pokemon
import com.example.data.model.PokeGameCatalog
import com.example.data.model.PokeGameState
import com.example.services.PokemonSpriteService
import com.example.ui.theme.NothingChalk
import com.example.ui.theme.NothingRed

private enum class PokedexFilter(val label: String) {
  ALL("Все 151"),
  CAUGHT("Открыты"),
  EVOLVABLE("К эволюции"),
  EVO_ONLY("Только эвол."),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PokeDexGameScreen(
  state: PokeGameState,
  onSetScreensaver: (Int) -> Unit,
  onStartEvolution: (fromDex: Int, toDex: Int) -> Unit,
) {
  var query by remember { mutableStateOf("") }
  var filter by remember { mutableStateOf(PokedexFilter.ALL) }
  var inspectedPokemon by remember { mutableStateOf<Gen1Pokemon?>(null) }

  val xpGoal = PokeGameCatalog.xpForNextLevel(state.trainerLevel)

  val filteredList =
    remember(query, filter, state.caughtEntries) {
      val q = query.trim().lowercase()
      PokeGameCatalog.gen1List.filter { p ->
        val unlocked = state.caughtEntries.containsKey(p.dexNumber)
        val matchesFilter =
          when (filter) {
            PokedexFilter.ALL -> true
            PokedexFilter.CAUGHT -> unlocked
            PokedexFilter.EVOLVABLE -> unlocked && p.evolvesToDexes.isNotEmpty()
            PokedexFilter.EVO_ONLY -> !p.canCatchWild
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
    // Trainer Summary Header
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
              text = "SOHO POKEDEX · УР. ${state.trainerLevel}",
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
            text = "Опыт: ${state.trainerXp} / $xpGoal XP · Поймано: ${state.totalCaught} · Нажмите на карточку для эволюции или скринсейвера",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }

    // Search & Filters
    item {
      Column(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
        OutlinedTextField(
          value = query,
          onValueChange = { query = it },
          label = { Text("Поиск по имени или номеру (#001, Пикачу)") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("pokedex_search_input"),
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(
          modifier = Modifier.horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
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
          val isEvolving = state.activeEvolutions.any { it.fromDex == pokemon.dexNumber }
          PokedexGen1Card(
            pokemon = pokemon,
            caughtCount = caught?.caughtCount ?: 0,
            isScreensaver = state.screensaverDexNumber == pokemon.dexNumber,
            isEvolving = isEvolving,
            onClick = { inspectedPokemon = pokemon },
            modifier = Modifier.weight(1f),
          )
        }
        if (pair.size == 1) {
          Spacer(modifier = Modifier.weight(1f))
        }
      }
    }
  }

  inspectedPokemon?.let { detailPoke ->
    PokemonDetailBottomSheet(
      pokemon = detailPoke,
      state = state,
      onDismiss = { inspectedPokemon = null },
      onSetScreensaver = {
        onSetScreensaver(detailPoke.dexNumber)
        inspectedPokemon = null
      },
      onStartEvolution = { targetDex ->
        onStartEvolution(detailPoke.dexNumber, targetDex)
        inspectedPokemon = null
      },
    )
  }
}

@Composable
private fun PokedexGen1Card(
  pokemon: Gen1Pokemon,
  caughtCount: Int,
  isScreensaver: Boolean,
  isEvolving: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val unlocked = caughtCount > 0
  val cachedFile = remember(pokemon.dexNumber) { PokemonSpriteService(context).spriteFile(pokemon.dexNumber) }
  val spriteModel: Any =
    if (cachedFile.exists()) cachedFile
    else "https://raw.githubusercontent.com/PokeAPI/sprites/master/sprites/pokemon/${pokemon.dexNumber}.png"

  Surface(
    shape = RoundedCornerShape(18.dp),
    color = MaterialTheme.colorScheme.surfaceContainerHigh,
    border = BorderStroke(if (isScreensaver) 2.dp else 1.dp, if (isScreensaver) NothingRed else MaterialTheme.colorScheme.outline),
    modifier =
      modifier
        .clickable(onClick = onClick)
        .alpha(if (unlocked) 1f else 0.52f)
        .testTag("pokedex_card_${pokemon.dexNumber}"),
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
              isEvolving -> "⏳ Эволюция..."
              unlocked -> "Открыт ×$caughtCount"
              !pokemon.canCatchWild -> "Только эвол."
              else -> pokemon.type.label
            },
          style = MaterialTheme.typography.labelSmall,
          color =
            when {
              isScreensaver || isEvolving -> NothingRed
              else -> MaterialTheme.colorScheme.onSurfaceVariant
            },
        )
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PokemonDetailBottomSheet(
  pokemon: Gen1Pokemon,
  state: PokeGameState,
  onDismiss: () -> Unit,
  onSetScreensaver: () -> Unit,
  onStartEvolution: (Int) -> Unit,
) {
  val unlocked = state.caughtEntries.containsKey(pokemon.dexNumber)
  val entry = state.caughtEntries[pokemon.dexNumber]
  val family = remember(pokemon.dexNumber) { PokeGameCatalog.evolutionFamilyChain(pokemon.dexNumber) }
  val root = PokeGameCatalog.familyRootDex(pokemon.dexNumber)
  val candies = state.speciesCandies[root] ?: 0
  val cost = PokeGameCatalog.evolutionCandyCost(pokemon)
  val isCurrentlyEvolving = state.activeEvolutions.any { it.fromDex == pokemon.dexNumber }

  var selectedBranch by remember(pokemon.dexNumber) {
    mutableIntStateOf(pokemon.evolvesToDexes.firstOrNull() ?: pokemon.dexNumber)
  }

  ModalBottomSheet(onDismissRequest = onDismiss) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        PokemonSpriteThumb(pokemon.dexNumber, 74)
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "#${pokemon.dexNumber.toString().padStart(3, '0')} · ${pokemon.nameRu}",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = "${pokemon.nameEn} · ${pokemon.type.label} · Стадия ${pokemon.evolutionStage}",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          if (!pokemon.canCatchWild) {
            Text(
              text = "Нельзя поймать диким — открывается только эволюцией за 24ч",
              style = MaterialTheme.typography.labelMedium,
              color = NothingRed,
            )
          }
        }
      }

      // Evolution Family Row
      Text("Линия эволюции", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
      Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        family.forEachIndexed { idx, member ->
          if (idx > 0) {
            Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
          }
          Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border =
              BorderStroke(
                if (member.dexNumber == pokemon.dexNumber) 1.5.dp else 1.dp,
                if (member.dexNumber == pokemon.dexNumber) NothingRed else MaterialTheme.colorScheme.outline,
              ),
          ) {
            Column(modifier = Modifier.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
              PokemonSpriteThumb(member.dexNumber, 40)
              Text(member.nameRu, style = MaterialTheme.typography.labelSmall)
            }
          }
        }
      }

      if (unlocked && entry != null) {
        Text(
          text = "Дружба: ${entry.friendship}/100 · Конфет семьи: $candies",
          style = MaterialTheme.typography.bodyMedium,
        )

        Button(
          onClick = onSetScreensaver,
          colors = ButtonDefaults.buttonColors(containerColor = NothingRed, contentColor = NothingChalk),
          modifier = Modifier.fillMaxWidth().testTag("sheet_set_screensaver_btn"),
        ) {
          Icon(Icons.Rounded.Star, contentDescription = null)
          Spacer(modifier = Modifier.width(6.dp))
          Text(if (state.screensaverDexNumber == pokemon.dexNumber) "Уже на скринсейвере" else "Вывести на скринсейвер")
        }

        if (pokemon.evolvesToDexes.isNotEmpty() && !isCurrentlyEvolving) {
          if (pokemon.evolvesToDexes.size > 1) {
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              pokemon.evolvesToDexes.forEach { target ->
                FilterChip(
                  selected = selectedBranch == target,
                  onClick = { selectedBranch = target },
                  label = { Text(PokeGameCatalog.findByDex(target).nameRu) },
                  colors = FilterChipDefaults.filterChipColors(selectedContainerColor = NothingRed, selectedLabelColor = NothingChalk),
                )
              }
            }
          }
          OutlinedButton(
            onClick = { onStartEvolution(selectedBranch) },
            enabled = candies >= cost,
            modifier = Modifier.fillMaxWidth().testTag("sheet_start_evo_btn"),
          ) {
            Icon(Icons.Rounded.Science, contentDescription = null)
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              if (candies >= cost) {
                "Эволюционировать в ${PokeGameCatalog.findByDex(selectedBranch).nameRu} ($cost конф. · 24ч)"
              } else {
                "Для эволюции нужно $cost конфет (сейчас $candies)"
              }
            )
          }
        }
      } else {
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = MaterialTheme.colorScheme.surfaceContainerHigh,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Lock, contentDescription = null, tint = NothingRed)
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text =
                if (pokemon.canCatchWild) {
                  "Обитает в дикой природе. Поймайте на круглом виджете!"
                } else {
                  val pre = pokemon.evolvesFromDex?.let { PokeGameCatalog.findByDex(it).nameRu } ?: "базовой формы"
                  "Нельзя поймать! Эволюционируйте из $pre за 24 часа."
                },
              style = MaterialTheme.typography.bodyMedium,
            )
          }
        }
      }
      Spacer(modifier = Modifier.height(12.dp))
    }
  }
}
