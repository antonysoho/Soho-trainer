package com.example.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.EvolutionTask
import com.example.data.model.Gen1Pokemon
import com.example.data.model.PokeGameCatalog
import com.example.data.model.PokeGameState
import com.example.services.PokemonSpriteService
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.NothingChalk
import com.example.ui.theme.NothingRed
import kotlinx.coroutines.delay

@Composable
fun EvolutionLabScreen(
  state: PokeGameState,
  onStartEvolution: (fromDex: Int, toDex: Int) -> Unit,
  onReconcileNow: () -> Unit,
) {
  val strings = LocalAppStrings.current
  var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

  LaunchedEffect(state.activeEvolutions) {
    while (true) {
      nowMillis = System.currentTimeMillis()
      if (state.activeEvolutions.any { nowMillis >= it.completesAtMillis }) {
        onReconcileNow()
      }
      delay(1_000L)
    }
  }

  val hasActiveEvolution = state.activeEvolutions.isNotEmpty()
  val evolvableOwned: List<Gen1Pokemon> =
    remember(state.caughtEntries, state.activeEvolutions) {
      val busyFrom = state.activeEvolutions.map { it.fromDex }.toSet()
      state.caughtEntries.keys
        .map { PokeGameCatalog.findByDex(it) }
        .filter { it.evolvesToDexes.isNotEmpty() && !busyFrom.contains(it.dexNumber) }
        .sortedWith(
          compareByDescending<Gen1Pokemon> {
            (state.caughtEntries[it.dexNumber]?.level ?: 1) >= PokeGameCatalog.EVOLUTION_MIN_LEVEL
          }
            .thenByDescending { state.caughtEntries[it.dexNumber]?.level ?: 1 }
            .thenBy { it.dexNumber }
        )
    }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    item {
      Surface(
        shape = RoundedCornerShape(20.dp),
        color = Color(0xFF14161D),
        border = BorderStroke(0.8.dp, Color(0xFF262934)),
        modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
      ) {
        Column(modifier = Modifier.padding(18.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Science, contentDescription = null, tint = NothingRed)
            Spacer(modifier = Modifier.width(8.dp))
            Text(strings.evoLabTitle, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
          }
          Spacer(modifier = Modifier.height(8.dp))
          Text(
            text = strings.evoLabDesc,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }

    if (state.activeEvolutions.isNotEmpty()) {
      item {
        Text(
          text = strings.activeEvoChambersFormat.format(state.activeEvolutions.size),
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
        )
      }
      items(state.activeEvolutions, key = { it.id }) { task ->
        ActiveEvolutionCard(
          task = task,
          nowMillis = nowMillis,
          onClaimReady = onReconcileNow,
          modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
        )
      }
    }

    item {
      Text(
        text = strings.readyToEvolveFormat.format(evolvableOwned.size),
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
      )
    }

    if (evolvableOwned.isEmpty()) {
      item {
        Surface(
          shape = RoundedCornerShape(18.dp),
          color = Color(0xFF14161D),
          border = BorderStroke(0.8.dp, Color(0xFF262934)),
          modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
        ) {
          Column(modifier = Modifier.padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(Icons.Rounded.HourglassTop, contentDescription = null, tint = NothingRed)
            Spacer(modifier = Modifier.height(6.dp))
            Text(strings.noReadyToEvolve, style = MaterialTheme.typography.bodyMedium)
          }
        }
      }
    } else {
      items(evolvableOwned, key = { it.dexNumber }) { poke ->
        val pokeLevel = state.caughtEntries[poke.dexNumber]?.level ?: 1
        ReadyToEvolveCard(
          fromPokemon = poke,
          currentLevel = pokeLevel,
          hasActiveEvolution = hasActiveEvolution,
          onStart = { toDex -> onStartEvolution(poke.dexNumber, toDex) },
          modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
        )
      }
    }
  }
}

@Composable
private fun ActiveEvolutionCard(
  task: EvolutionTask,
  nowMillis: Long,
  onClaimReady: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val strings = LocalAppStrings.current
  val fromPoke = PokeGameCatalog.findByDex(task.fromDex)
  val toPoke = PokeGameCatalog.findByDex(task.toDex)
  val total = (task.completesAtMillis - task.startedAtMillis).coerceAtLeast(1L)
  val remainingMs = (task.completesAtMillis - nowMillis).coerceAtLeast(0L)
  val progress = (1f - (remainingMs.toFloat() / total.toFloat())).coerceIn(0f, 1f)
  val isReady = remainingMs == 0L

  val hours = remainingMs / 3_600_000L
  val mins = (remainingMs % 3_600_000L) / 60_000L
  val secs = (remainingMs % 60_000L) / 1_000L
  val timeFormatted = "%02d:%02d:%02d".format(hours, mins, secs)

  Surface(
    shape = RoundedCornerShape(18.dp),
    color = Color(0xFF14161D),
    border = BorderStroke(1.2.dp, if (isReady) Color(0xFFF5B400) else NothingRed),
    modifier = modifier,
  ) {
    Column(modifier = Modifier.padding(16.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        PokemonSpriteThumb(fromPoke.dexNumber, 48)
        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.padding(horizontal = 8.dp))
        PokemonSpriteThumb(toPoke.dexNumber, 48)
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "${fromPoke.displayName(strings.lang)} → ${toPoke.displayName(strings.lang)}",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = if (isReady) strings.formUnlocked else strings.timeRemainingFormat.format(timeFormatted),
            style = MaterialTheme.typography.labelLarge,
            color = if (isReady) Color(0xFFF5B400) else NothingRed,
            fontWeight = FontWeight.Bold,
          )
        }
      }
      Spacer(modifier = Modifier.height(10.dp))
      LinearProgressIndicator(
        progress = { progress },
        color = if (isReady) Color(0xFFF5B400) else NothingRed,
        modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp)),
      )
      if (isReady) {
        Spacer(modifier = Modifier.height(10.dp))
        Button(
          onClick = onClaimReady,
          colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF5B400), contentColor = Color(0xFF0E0F11)),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(strings.claimNewFormBtn)
        }
      }
    }
  }
}

@Composable
private fun ReadyToEvolveCard(
  fromPokemon: Gen1Pokemon,
  currentLevel: Int,
  hasActiveEvolution: Boolean,
  onStart: (Int) -> Unit,
  modifier: Modifier = Modifier,
) {
  val strings = LocalAppStrings.current
  var selectedTargetDex by remember(fromPokemon.dexNumber) {
    mutableIntStateOf(fromPokemon.evolvesToDexes.first())
  }
  val targetPoke = PokeGameCatalog.findByDex(selectedTargetDex)
  val levelMet = currentLevel >= PokeGameCatalog.EVOLUTION_MIN_LEVEL
  val canStart = levelMet && !hasActiveEvolution
  val levelRatio = (currentLevel.toFloat() / PokeGameCatalog.EVOLUTION_MIN_LEVEL.toFloat()).coerceIn(0f, 1f)

  Surface(
    shape = RoundedCornerShape(18.dp),
    color = Color(0xFF14161D),
    border = BorderStroke(if (canStart) 1.dp else 0.8.dp, if (canStart) NothingRed.copy(alpha = 0.7f) else Color(0xFF262934)),
    modifier = modifier,
  ) {
    Column(modifier = Modifier.padding(14.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        PokemonSpriteThumb(fromPokemon.dexNumber, 48)
        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.padding(horizontal = 6.dp))
        PokemonSpriteThumb(targetPoke.dexNumber, 48)
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "${fromPokemon.displayName(strings.lang)} → ${targetPoke.displayName(strings.lang)}",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = strings.evoLevelProgressFormat.format(currentLevel, PokeGameCatalog.EVOLUTION_MIN_LEVEL),
            style = MaterialTheme.typography.labelMedium,
            color = if (levelMet) Color(0xFF00C896) else MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.SemiBold,
          )
        }
      }

      Spacer(modifier = Modifier.height(8.dp))
      LinearProgressIndicator(
        progress = { levelRatio },
        color = if (levelMet) Color(0xFF00C896) else NothingRed,
        modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp)),
      )

      if (!levelMet) {
        Spacer(modifier = Modifier.height(6.dp))
        Text(
          text = strings.evoHowItWorksNote.format(PokeGameCatalog.EVOLUTION_MIN_LEVEL),
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      if (fromPokemon.evolvesToDexes.size > 1) {
        Spacer(modifier = Modifier.height(8.dp))
        Row(
          modifier = Modifier.horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          fromPokemon.evolvesToDexes.forEach { branchDex ->
            val branch = PokeGameCatalog.findByDex(branchDex)
            FilterChip(
              selected = selectedTargetDex == branchDex,
              onClick = { selectedTargetDex = branchDex },
              label = { Text(branch.displayName(strings.lang)) },
              colors = FilterChipDefaults.filterChipColors(selectedContainerColor = NothingRed, selectedLabelColor = NothingChalk),
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(10.dp))
      Button(
        onClick = { onStart(selectedTargetDex) },
        enabled = canStart,
        colors =
          ButtonDefaults.buttonColors(
            containerColor = NothingRed,
            contentColor = NothingChalk,
            disabledContainerColor = Color(0xFF23262F),
            disabledContentColor = Color(0xFF8E9099),
          ),
        modifier = Modifier.fillMaxWidth().testTag("start_evo_${fromPokemon.dexNumber}"),
      ) {
        Text(
          text =
            when {
              !levelMet -> strings.evoBlockedLevelFormat.format(PokeGameCatalog.EVOLUTION_MIN_LEVEL, currentLevel)
              hasActiveEvolution -> strings.evoBlockedActive
              else -> strings.startEvoBtn
            }
        )
      }
    }
  }
}

/**
 * Renders trimmed, chunky nearest-neighbor pixel sprite via [PokemonSpriteService] so every UI
 * thumbnail matches crisp pixel hardware aesthetics instead of padded 96px thumbnails.
 */
@Composable
fun ChunkyPixelSprite(
  dexNumber: Int,
  sizeDp: Int,
  contentDescription: String,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val spriteService = remember(context) { PokemonSpriteService(context) }
  val cachedBmp = remember(dexNumber) { spriteService.loadCachedSpriteBitmap(dexNumber) }
  val bmp by produceState<Bitmap?>(initialValue = cachedBmp, key1 = dexNumber) {
    if (value == null) {
      value = spriteService.ensureSpriteCached(dexNumber)
    }
  }

  if (bmp != null) {
    Image(
      bitmap = bmp!!.asImageBitmap(),
      contentDescription = contentDescription,
      filterQuality = FilterQuality.None,
      modifier = modifier.size(sizeDp.dp),
    )
  } else {
    AsyncImage(
      model = "https://raw.githubusercontent.com/PokeAPI/sprites/master/sprites/pokemon/$dexNumber.png",
      contentDescription = contentDescription,
      filterQuality = FilterQuality.None,
      modifier = modifier.size(sizeDp.dp),
    )
  }
}

@Composable
fun PokemonSpriteThumb(dexNumber: Int, sizeDp: Int) {
  val strings = LocalAppStrings.current
  val desc = PokeGameCatalog.findByDex(dexNumber).displayName(strings.lang)

  Box(
    modifier = Modifier.size(sizeDp.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceContainerHighest),
    contentAlignment = Alignment.Center,
  ) {
    ChunkyPixelSprite(
      dexNumber = dexNumber,
      sizeDp = (sizeDp - 6).coerceAtLeast(16),
      contentDescription = desc,
    )
  }
}
