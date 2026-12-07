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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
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
import com.example.data.model.CreatureRarity
import com.example.data.model.Gen1Pokemon
import com.example.data.model.PokeGameCatalog
import com.example.data.model.PokeGameState
import com.example.data.model.PokemonAura
import com.example.data.model.PokemonConditionSnapshot
import com.example.services.PokemonSpriteService
import com.example.ui.theme.NothingChalk
import com.example.ui.theme.NothingRed

private enum class PokedexFilter(val label: String) {
  ALL("Все 151"),
  CAUGHT("Открыты"),
  EVOLVABLE("К эволюции"),
  RARE_PLUS("Редкие+"),
  EVO_ONLY("Только эвол."),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PokeDexGameScreen(
  state: PokeGameState,
  condition: PokemonConditionSnapshot,
  onSetScreensaver: (Int) -> Unit,
  onStartEvolution: (fromDex: Int, toDex: Int) -> Unit,
  onApplyAura: (dexNumber: Int, aura: PokemonAura) -> Unit,
) {
  var query by remember { mutableStateOf("") }
  var filter by remember { mutableStateOf(PokedexFilter.ALL) }
  var inspectedPokemon by remember { mutableStateOf<Gen1Pokemon?>(null) }
  var showGuide by remember { mutableStateOf(true) }

  val xpGoal = PokeGameCatalog.xpForNextLevel(state.trainerLevel)
  val liveOdds = PokeGameCatalog.rarityOddsForScreenOffMinutes(condition.screenOffMinutes)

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
            PokedexFilter.RARE_PLUS ->
              p.rarity == CreatureRarity.RARE ||
                p.rarity == CreatureRarity.EPIC ||
                p.rarity == CreatureRarity.LEGENDARY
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
    // 1. Trainer Summary Header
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
            text = "Опыт: ${state.trainerXp} / $xpGoal XP · Всего поймано: ${state.totalCaught}",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }

    // 2. Instruction Guide: Rarity & Screen-Off & Evolution Rules
    item {
      Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp).clickable { showGuide = !showGuide },
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Rounded.Info, contentDescription = null, tint = NothingRed)
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = "Инструкция: редкость и эволюция",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              modifier = Modifier.weight(1f),
            )
            Icon(
              imageVector = if (showGuide) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
              contentDescription = null,
            )
          }

          if (showGuide) {
            Text(
              text = "• Градация редкости как в сериале: чем дольше вы не включаете экран телефона (бездействуете), тем более редкий покемон появится на виджете!",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = MaterialTheme.colorScheme.surfaceContainerHigh,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                  text = "Ваш текущий шанс спавна (пауза экрана: ${condition.screenOffMinutes} мин.):",
                  style = MaterialTheme.typography.labelMedium,
                  fontWeight = FontWeight.Bold,
                )
                Text(
                  text = "Обычный ${liveOdds.commonPct}% · Необычный ${liveOdds.uncommonPct}% · Редкий ${liveOdds.rarePct}% · Эпич. ${liveOdds.epicPct}% · Легенд. ${liveOdds.legendaryPct}%",
                  style = MaterialTheme.typography.labelSmall,
                  color = NothingRed,
                  fontWeight = FontWeight.Bold,
                )
                Text(
                  text = "0м → базовый шанс · 30м+ → больше Редких · 60м+ → Эпические · 120–180м+ → Легендарные (Артикуно, Запдос, Молтрес, Мьюту, Мью)!",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
            Row(
              modifier = Modifier.horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              CreatureRarity.entries.forEach { r ->
                Surface(
                  shape = RoundedCornerShape(8.dp),
                  color = Color(r.colorHex).copy(alpha = 0.16f),
                  border = BorderStroke(1.dp, Color(r.colorHex)),
                ) {
                  Text(
                    text = r.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(r.colorHex),
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                  )
                }
              }
            }
            Text(
              text = "• Покемоны 2-й и 3-й стадии не ловятся дикими — запускайте их 24-часовую эволюцию прямо из карточки покемона (бесплатно, без конфет).",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    }

    // 3. Search & Filters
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
            specialAura = caught?.specialAura ?: PokemonAura.NONE,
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
      onApplyAura = { aura ->
        onApplyAura(detailPoke.dexNumber, aura)
        inspectedPokemon = null
      },
    )
  }
}

@Composable
private fun PokedexGen1Card(
  pokemon: Gen1Pokemon,
  caughtCount: Int,
  specialAura: PokemonAura,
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

  val borderColor =
    when {
      isScreensaver -> NothingRed
      specialAura != PokemonAura.NONE -> Color(specialAura.primaryHex)
      else -> MaterialTheme.colorScheme.outline
    }

  Surface(
    shape = RoundedCornerShape(18.dp),
    color = MaterialTheme.colorScheme.surfaceContainerHigh,
    border = BorderStroke(if (isScreensaver || specialAura != PokemonAura.NONE) 2.dp else 1.dp, borderColor),
    modifier =
      modifier
        .clickable(onClick = onClick)
        .alpha(if (unlocked) 1f else 0.54f)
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
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
          Text(
            text = "#${pokemon.dexNumber.toString().padStart(3, '0')}",
            style = MaterialTheme.typography.labelSmall,
            color = if (isScreensaver) NothingRed else MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Box(
            modifier =
              Modifier
                .size(6.dp)
                .background(Color(pokemon.rarity.colorHex), CircleShape),
          )
        }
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
              specialAura != PokemonAura.NONE -> "✦ ${specialAura.label}"
              isEvolving -> "⏳ Эволюция..."
              unlocked -> "${pokemon.rarity.label} ×$caughtCount"
              !pokemon.canCatchWild -> "Только эвол."
              else -> pokemon.rarity.label
            },
          style = MaterialTheme.typography.labelSmall,
          color =
            when {
              isScreensaver || isEvolving -> NothingRed
              specialAura != PokemonAura.NONE -> Color(specialAura.primaryHex)
              else -> Color(pokemon.rarity.colorHex)
            },
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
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
  onApplyAura: (PokemonAura) -> Unit,
) {
  val unlocked = state.caughtEntries.containsKey(pokemon.dexNumber)
  val entry = state.caughtEntries[pokemon.dexNumber]
  val family = remember(pokemon.dexNumber) { PokeGameCatalog.evolutionFamilyChain(pokemon.dexNumber) }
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
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
              text = "${pokemon.nameEn} · ${pokemon.type.label} · Ст. ${pokemon.evolutionStage}",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Surface(
              shape = RoundedCornerShape(6.dp),
              color = Color(pokemon.rarity.colorHex).copy(alpha = 0.2f),
            ) {
              Text(
                text = pokemon.rarity.label,
                style = MaterialTheme.typography.labelSmall,
                color = Color(pokemon.rarity.colorHex),
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
              )
            }
          }
          if (!pokemon.canCatchWild) {
            Text(
              text = "Нельзя поймать диким — только эволюция за 24ч",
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
        Button(
          onClick = onSetScreensaver,
          colors = ButtonDefaults.buttonColors(containerColor = NothingRed, contentColor = NothingChalk),
          modifier = Modifier.fillMaxWidth().testTag("sheet_set_screensaver_btn"),
        ) {
          Icon(Icons.Rounded.Star, contentDescription = null)
          Spacer(modifier = Modifier.width(6.dp))
          Text(if (state.screensaverDexNumber == pokemon.dexNumber) "Уже на скринсейвере" else "Вывести на скринсейвер")
        }

        // Special Variant Aura selection
        val availableAuras = state.unlockedAuras.filter { it != PokemonAura.NONE }
        val canApplyAura = availableAuras.isNotEmpty() && (state.pendingSpecialVariantTokens > 0 || entry.specialAura != PokemonAura.NONE)
        if (canApplyAura) {
          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = Color(0xFFFBBF24), modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text =
                  if (entry.specialAura != PokemonAura.NONE) {
                    "Особая аура (${entry.specialAura.label})"
                  } else {
                    "Наделить Особой Аурой (Токенов: ${state.pendingSpecialVariantTokens})"
                  },
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
              )
            }
            Row(
              modifier = Modifier.horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              availableAuras.forEach { aura ->
                FilterChip(
                  selected = entry.specialAura == aura,
                  onClick = { onApplyAura(aura) },
                  leadingIcon = {
                    Box(modifier = Modifier.size(10.dp).background(Color(aura.primaryHex), CircleShape))
                  },
                  label = { Text(aura.label) },
                  colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Color(aura.primaryHex), selectedLabelColor = Color(0xFF0E0F11)),
                )
              }
            }
          }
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
            modifier = Modifier.fillMaxWidth().testTag("sheet_start_evo_btn"),
          ) {
            Icon(Icons.Rounded.Science, contentDescription = null)
            Spacer(modifier = Modifier.width(6.dp))
            Text("Эволюционировать в ${PokeGameCatalog.findByDex(selectedBranch).nameRu} (24ч)")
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
                  "Дикий покемон (${pokemon.rarity.label}). Для редких оставляйте экран телефона выключенным дольше!"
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
