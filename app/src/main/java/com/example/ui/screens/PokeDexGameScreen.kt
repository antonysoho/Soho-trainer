package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AppLanguage
import com.example.data.model.CreatureRarity
import com.example.data.model.Gen1Pokemon
import com.example.data.model.PokeGameCatalog
import com.example.data.model.PokeGameState
import com.example.data.model.PokemonAura
import com.example.data.model.PokemonConditionSnapshot
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.AppleEmerald
import com.example.ui.theme.AppleGold
import com.example.ui.theme.NothingChalk
import com.example.ui.theme.NothingRed

private enum class BestiaryRarityFilter(val rarity: CreatureRarity?) {
  ALL(null),
  COMMON(CreatureRarity.COMMON),
  UNCOMMON(CreatureRarity.UNCOMMON),
  RARE(CreatureRarity.RARE),
  EPIC(CreatureRarity.EPIC),
  LEGENDARY(CreatureRarity.LEGENDARY),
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
  val strings = LocalAppStrings.current
  var query by remember { mutableStateOf("") }
  var rarityFilter by remember { mutableStateOf(BestiaryRarityFilter.ALL) }
  var onlyUnlocked by remember { mutableStateOf(false) }
  var inspectedPokemon by remember { mutableStateOf<Gen1Pokemon?>(null) }
  var showHelpSheet by remember { mutableStateOf(false) }

  val liveOdds = PokeGameCatalog.rarityOddsForScreenOffMinutes(condition.screenOffMinutes)

  val filteredList =
    remember(query, rarityFilter, onlyUnlocked, state.caughtEntries) {
      val q = query.trim().lowercase()
      PokeGameCatalog.gen1List.filter { p ->
        val unlocked = state.caughtEntries.containsKey(p.dexNumber)
        val matchesUnlocked = !onlyUnlocked || unlocked
        val matchesRarity = rarityFilter.rarity == null || p.rarity == rarityFilter.rarity
        val matchesQuery =
          q.isEmpty() ||
            p.nameRu.lowercase().contains(q) ||
            p.nameEn.lowercase().contains(q) ||
            p.dexNumber.toString() == q.removePrefix("#")
        matchesUnlocked && matchesRarity && matchesQuery
      }
    }

  val chunkedRows = remember(filteredList) { filteredList.chunked(2) }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    // 1. Minimal Header Strip with Progress + ? Help Modal trigger
    item {
      Row(
        modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = strings.bestiaryHeaderFormat.format(state.trainerLevel),
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          letterSpacing = 0.8.sp,
          modifier = Modifier.weight(1f),
        )
        Surface(
          shape = RoundedCornerShape(999.dp),
          color = Color(0xFF14161D),
          border = BorderStroke(0.8.dp, Color(0xFF262934)),
        ) {
          Text(
            text = "${state.caughtEntries.size} / 151",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
          )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Surface(
          shape = CircleShape,
          color = Color(0xFF14161D),
          border = BorderStroke(0.8.dp, Color(0xFF262934)),
          modifier = Modifier.size(32.dp),
        ) {
          IconButton(
            onClick = { showHelpSheet = true },
            modifier = Modifier.fillMaxSize().testTag("bestiary_help_btn"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Rounded.HelpOutline,
              contentDescription = strings.bestiaryHelpTitle,
              tint = NothingRed,
              modifier = Modifier.size(16.dp),
            )
          }
        }
      }
    }

    // 2. Clean Capsule Search Field
    item {
      Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color(0xFF14161D),
        border = BorderStroke(0.8.dp, Color(0xFF262934)),
        modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(
            imageVector = Icons.Rounded.Search,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(10.dp))
          Box(modifier = Modifier.weight(1f)) {
            if (query.isEmpty()) {
              Text(
                text = strings.searchHint,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            BasicTextField(
              value = query,
              onValueChange = { query = it },
              singleLine = true,
              textStyle = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
              cursorBrush = SolidColor(NothingRed),
              modifier = Modifier.fillMaxWidth().testTag("pokedex_search_input"),
            )
          }
          if (query.isNotEmpty()) {
            Icon(
              imageVector = Icons.Rounded.Close,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(18.dp).clickable { query = "" },
            )
          }
        }
      }
    }

    // 3. Color-Coded Rarity Filter Pills + Unlocked Filter
    item {
      Column(
        modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = strings.rarityHeader,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            letterSpacing = 1.sp,
          )
          Surface(
            shape = RoundedCornerShape(999.dp),
            color = if (onlyUnlocked) NothingRed else Color(0xFF14161D),
            border = BorderStroke(0.8.dp, if (onlyUnlocked) NothingRed else Color(0xFF262934)),
            modifier = Modifier.clip(RoundedCornerShape(999.dp)).clickable { onlyUnlocked = !onlyUnlocked },
          ) {
            Text(
              text = strings.filterCaught,
              style = MaterialTheme.typography.labelSmall,
              color = if (onlyUnlocked) NothingChalk else MaterialTheme.colorScheme.onSurfaceVariant,
              fontWeight = FontWeight.SemiBold,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            )
          }
        }

        Row(
          modifier = Modifier.horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          BestiaryRarityFilter.entries.forEach { rf ->
            val selected = rarityFilter == rf
            val chipColor = rf.rarity?.let { Color(it.colorHex) } ?: NothingChalk
            val label = rf.rarity?.localizedLabel(strings.lang) ?: strings.filterAll
            Surface(
              shape = RoundedCornerShape(999.dp),
              color = if (selected) chipColor.copy(alpha = 0.22f) else Color(0xFF14161D),
              border = BorderStroke(if (selected) 1.2.dp else 0.8.dp, if (selected) chipColor else Color(0xFF262934)),
              modifier = Modifier.clip(RoundedCornerShape(999.dp)).clickable { rarityFilter = rf },
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
              ) {
                if (rf.rarity != null) {
                  Box(modifier = Modifier.size(7.dp).background(chipColor, CircleShape))
                  Spacer(modifier = Modifier.width(6.dp))
                }
                Text(
                  text = label,
                  style = MaterialTheme.typography.labelMedium,
                  color = if (selected) chipColor else MaterialTheme.colorScheme.onSurfaceVariant,
                  fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                )
              }
            }
          }
        }
      }
    }

    // 4. Clean 2-Column Bestiary Cards matching mockup (zero "Только", rarity color indicator)
    items(chunkedRows, key = { row -> row.first().dexNumber }) { pair ->
      Row(
        modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        pair.forEach { pokemon ->
          val caught = state.caughtEntries[pokemon.dexNumber]
          val isEvolving = state.activeEvolutions.any { it.fromDex == pokemon.dexNumber }
          BestiaryCreatureCard(
            pokemon = pokemon,
            caughtCount = caught?.caughtCount ?: 0,
            pokemonLevel = caught?.level ?: 1,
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

  // Modal Instruction & Spawn Odds Sheet (`?` button)
  if (showHelpSheet) {
    ModalBottomSheet(onDismissRequest = { showHelpSheet = false }) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            imageVector = Icons.AutoMirrored.Rounded.HelpOutline,
            contentDescription = null,
            tint = NothingRed,
            modifier = Modifier.size(22.dp),
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = strings.bestiaryHelpTitle,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
          )
        }

        Text(
          text = strings.bestiaryHelpRule1,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurface,
        )

        Surface(
          shape = RoundedCornerShape(16.dp),
          color = MaterialTheme.colorScheme.surfaceContainerHigh,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
              text = strings.bestiaryHelpOddsTitleFormat.format(condition.screenOffMinutes),
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text =
                strings.bestiaryHelpOddsSummaryFormat.format(
                  liveOdds.commonPct,
                  liveOdds.uncommonPct,
                  liveOdds.rarePct,
                  liveOdds.epicPct,
                  liveOdds.legendaryPct,
                ),
              style = MaterialTheme.typography.labelMedium,
              color = NothingRed,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = strings.bestiaryHelpMilestones,
              style = MaterialTheme.typography.bodySmall,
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
                text = r.localizedLabel(strings.lang),
                style = MaterialTheme.typography.labelSmall,
                color = Color(r.colorHex),
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
              )
            }
          }
        }

        Text(
          text = strings.bestiaryHelpRule2,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Spacer(modifier = Modifier.height(10.dp))
      }
    }
  }

  inspectedPokemon?.let { detailPoke ->
    BestiaryDetailBottomSheet(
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
private fun BestiaryCreatureCard(
  pokemon: Gen1Pokemon,
  caughtCount: Int,
  pokemonLevel: Int,
  specialAura: PokemonAura,
  isScreensaver: Boolean,
  isEvolving: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val strings = LocalAppStrings.current
  val unlocked = caughtCount > 0
  val isMaxLv = unlocked && pokemonLevel >= PokeGameCatalog.MAX_POKEMON_LEVEL
  val rarityColor = Color(pokemon.rarity.colorHex)

  val borderColor =
    when {
      isScreensaver -> Color(0xFFF5F5F7)
      isMaxLv -> AppleGold
      specialAura != PokemonAura.NONE -> Color(specialAura.primaryHex)
      else -> rarityColor.copy(alpha = if (unlocked) 0.42f else 0.24f)
    }

  val displayName = pokemon.displayName(strings.lang)

  Surface(
    shape = RoundedCornerShape(18.dp),
    color = Color(0xFF14161D),
    border = BorderStroke(if (isScreensaver || isMaxLv) 1.4.dp else 0.9.dp, borderColor),
    modifier =
      modifier
        .heightIn(min = 132.dp)
        .clickable(onClick = onClick)
        .alpha(if (unlocked) 1f else 0.62f)
        .testTag("pokedex_card_${pokemon.dexNumber}"),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min).padding(13.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(
        modifier = Modifier.weight(1f).fillMaxHeight(),
        verticalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Text(
            text = displayName,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = Color(0xFFF5F5F7),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
          ) {
            Text(
              text = "#${pokemon.dexNumber.toString().padStart(3, '0')}",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Box(modifier = Modifier.size(6.dp).background(rarityColor, CircleShape))
          }
          Text(
            text = pokemon.type.localizedLabel(strings.lang),
            style = MaterialTheme.typography.labelSmall,
            color = Color(pokemon.type.colorHex),
            maxLines = 1,
          )
        }

        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
          if (unlocked) {
            Text(
              text = if (isMaxLv) "★ 99" else "${strings.levelShortLabel} $pokemonLevel",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
              color = if (isMaxLv) AppleGold else Color(0xFFF5F5F7),
              maxLines = 1,
            )
          }
          // Color-coded rarity indicator (Common, Uncommon, Rare, Epic, Legendary) - never "Только"
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
          ) {
            Box(
              modifier =
                Modifier
                  .width(3.dp)
                  .height(10.dp)
                  .clip(RoundedCornerShape(2.dp))
                  .background(rarityColor),
            )
            Text(
              text =
                when {
                  isEvolving -> strings.evolvingBadge
                  else -> pokemon.rarity.localizedLabel(strings.lang)
                },
              style = MaterialTheme.typography.labelSmall,
              color = if (isEvolving) NothingRed else rarityColor,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }

      Spacer(modifier = Modifier.width(4.dp))

      Column(
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxHeight(),
      ) {
        when {
          isScreensaver -> {
            Icon(
              imageVector = Icons.Rounded.Star,
              contentDescription = strings.onScreensaverBadge,
              tint = Color(0xFFF5F5F7),
              modifier = Modifier.size(16.dp),
            )
          }
          unlocked -> {
            Icon(
              imageVector = Icons.Rounded.CheckCircle,
              contentDescription = strings.unlockedBadge,
              tint = if (isMaxLv) AppleGold else AppleEmerald,
              modifier = Modifier.size(15.dp),
            )
          }
          else -> {
            Icon(
              imageVector = Icons.Rounded.Lock,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(13.dp),
            )
          }
        }

        ChunkyPixelSprite(
          dexNumber = pokemon.dexNumber,
          sizeDp = 68,
          contentDescription = displayName,
        )
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BestiaryDetailBottomSheet(
  pokemon: Gen1Pokemon,
  state: PokeGameState,
  onDismiss: () -> Unit,
  onSetScreensaver: () -> Unit,
  onStartEvolution: (Int) -> Unit,
  onApplyAura: (PokemonAura) -> Unit,
) {
  val strings = LocalAppStrings.current
  val unlocked = state.caughtEntries.containsKey(pokemon.dexNumber)
  val entry = state.caughtEntries[pokemon.dexNumber]
  val family = remember(pokemon.dexNumber) { PokeGameCatalog.evolutionFamilyChain(pokemon.dexNumber) }
  val isCurrentlyEvolving = state.activeEvolutions.any { it.fromDex == pokemon.dexNumber }

  var selectedBranch by remember(pokemon.dexNumber) {
    mutableIntStateOf(pokemon.evolvesToDexes.firstOrNull() ?: pokemon.dexNumber)
  }

  val displayName = pokemon.displayName(strings.lang)
  val secondaryName = if (strings.lang == AppLanguage.RU) pokemon.nameEn else pokemon.nameRu

  ModalBottomSheet(onDismissRequest = onDismiss) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        PokemonSpriteThumb(pokemon.dexNumber, 76)
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "#${pokemon.dexNumber.toString().padStart(3, '0')} · $displayName",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
          )
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
              text = "$secondaryName · ${pokemon.type.localizedLabel(strings.lang)} · ${strings.stagePrefix} ${pokemon.evolutionStage}",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Surface(
              shape = RoundedCornerShape(6.dp),
              color = Color(pokemon.rarity.colorHex).copy(alpha = 0.2f),
            ) {
              Text(
                text = pokemon.rarity.localizedLabel(strings.lang),
                style = MaterialTheme.typography.labelSmall,
                color = Color(pokemon.rarity.colorHex),
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
              )
            }
          }
          if (!pokemon.canCatchWild) {
            Text(
              text = strings.cannotCatchWildNote,
              style = MaterialTheme.typography.labelMedium,
              color = NothingRed,
            )
          }
        }
      }

      // Evolution Family Row
      Text(strings.evolutionLineTitle, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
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
              PokemonSpriteThumb(member.dexNumber, 42)
              Text(member.displayName(strings.lang), style = MaterialTheme.typography.labelSmall)
            }
          }
        }
      }

      if (unlocked && entry != null) {
        val pokeProg = PokeGameCatalog.computePokemonProgress(entry.screensaverActiveMs, entry.tapCount)
        val hours = entry.screensaverActiveMs / 3_600_000.0
        val xpRatio =
          if (pokeProg.isMaxLevel) 1f
          else (pokeProg.xpInLevel.toFloat() / pokeProg.xpToNextLevel.coerceAtLeast(1)).coerceIn(0f, 1f)

        Surface(
          shape = RoundedCornerShape(16.dp),
          color = MaterialTheme.colorScheme.surfaceContainerHigh,
          border = BorderStroke(1.dp, if (pokeProg.isMaxLevel) AppleGold else MaterialTheme.colorScheme.outline),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
              Text(
                text = strings.levelDetailFormat.format(pokeProg.level, PokeGameCatalog.MAX_POKEMON_LEVEL),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = if (pokeProg.isMaxLevel) AppleGold else MaterialTheme.colorScheme.onSurface,
              )
              Text(
                text = strings.saverTapsDetailFormat.format(hours, entry.tapCount),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            LinearProgressIndicator(
              progress = { xpRatio },
              color = if (pokeProg.isMaxLevel) AppleGold else NothingRed,
              modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
            )
            Text(
              text =
                if (pokeProg.isMaxLevel) strings.maxLevelUnlockedNote
                else strings.lv99HintNote.format(displayName),
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }

        Button(
          onClick = onSetScreensaver,
          shape = RoundedCornerShape(14.dp),
          colors = ButtonDefaults.buttonColors(containerColor = NothingRed, contentColor = NothingChalk),
          modifier = Modifier.fillMaxWidth().testTag("sheet_set_screensaver_btn"),
        ) {
          Icon(Icons.Rounded.Star, contentDescription = null)
          Spacer(modifier = Modifier.width(6.dp))
          Text(if (state.screensaverDexNumber == pokemon.dexNumber) strings.alreadyOnScreensaver else strings.setOnScreensaver)
        }

        val availableAuras = state.unlockedAuras.filter { it != PokemonAura.NONE }
        val canApplyAura =
          (availableAuras.isNotEmpty() && (pokeProg.isMaxLevel || state.pendingSpecialVariantTokens > 0)) ||
            entry.specialAura != PokemonAura.NONE
        if (canApplyAura) {
          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = Color(0xFFFBBF24), modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text =
                  when {
                    entry.specialAura != PokemonAura.NONE -> strings.specialAuraLabel.format(entry.specialAura.localizedLabel(strings.lang))
                    pokeProg.isMaxLevel -> strings.specialAuraLv99Free
                    else -> strings.applyAuraTokensFormat.format(state.pendingSpecialVariantTokens)
                  },
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
              )
            }
            Row(
              modifier = Modifier.horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              if (entry.specialAura != PokemonAura.NONE) {
                FilterChip(
                  selected = false,
                  onClick = { onApplyAura(PokemonAura.NONE) },
                  leadingIcon = {
                    Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(14.dp))
                  },
                  label = { Text(PokemonAura.NONE.localizedLabel(strings.lang)) },
                )
              }
              availableAuras.forEach { aura ->
                FilterChip(
                  selected = entry.specialAura == aura,
                  onClick = { onApplyAura(aura) },
                  leadingIcon = {
                    Box(modifier = Modifier.size(10.dp).background(Color(aura.primaryHex), CircleShape))
                  },
                  label = { Text(aura.localizedLabel(strings.lang)) },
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
                  label = { Text(PokeGameCatalog.findByDex(target).displayName(strings.lang)) },
                  colors = FilterChipDefaults.filterChipColors(selectedContainerColor = NothingRed, selectedLabelColor = NothingChalk),
                )
              }
            }
          }
          val levelMet = pokeProg.level >= PokeGameCatalog.EVOLUTION_MIN_LEVEL
          val anotherActive = state.activeEvolutions.isNotEmpty()
          val canEvolve = levelMet && !anotherActive
          OutlinedButton(
            onClick = { onStartEvolution(selectedBranch) },
            enabled = canEvolve,
            modifier = Modifier.fillMaxWidth().testTag("sheet_start_evo_btn"),
          ) {
            Icon(Icons.Rounded.Science, contentDescription = null)
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text =
                when {
                  !levelMet -> strings.evoBlockedLevelFormat.format(PokeGameCatalog.EVOLUTION_MIN_LEVEL, pokeProg.level)
                  anotherActive -> strings.evoBlockedActive
                  else -> strings.evolveTo24hFormat.format(PokeGameCatalog.findByDex(selectedBranch).displayName(strings.lang))
                }
            )
          }
          if (!levelMet) {
            Text(
              text = strings.evoHowItWorksNote.format(PokeGameCatalog.EVOLUTION_MIN_LEVEL),
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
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
                  strings.wildLockedHint.format(pokemon.rarity.localizedLabel(strings.lang))
                } else {
                  val pre = pokemon.evolvesFromDex?.let { PokeGameCatalog.findByDex(it).displayName(strings.lang) }
                    ?: strings.baseFormFallback
                  strings.evoLockedHintFormat.format(pre)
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
