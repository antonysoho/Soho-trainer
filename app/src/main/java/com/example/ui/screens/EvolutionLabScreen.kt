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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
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
import com.example.ui.theme.NothingChalk
import com.example.ui.theme.NothingRed
import kotlinx.coroutines.delay

@Composable
fun EvolutionLabScreen(
  state: PokeGameState,
  onStartEvolution: (fromDex: Int, toDex: Int) -> Unit,
  onAccelerateEvolution: (taskId: String) -> Unit,
  onReconcileNow: () -> Unit,
) {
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

  val evolvableOwned: List<Gen1Pokemon> =
    remember(state.caughtEntries, state.activeEvolutions) {
      val busyFrom = state.activeEvolutions.map { it.fromDex }.toSet()
      state.caughtEntries.keys
        .map { PokeGameCatalog.findByDex(it) }
        .filter { it.evolvesToDexes.isNotEmpty() && !busyFrom.contains(it.dexNumber) }
        .sortedBy { it.dexNumber }
    }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    item {
      Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
      ) {
        Column(modifier = Modifier.padding(18.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Science, contentDescription = null, tint = NothingRed)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Лаборатория эволюции (24ч)", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
          }
          Spacer(modifier = Modifier.height(8.dp))
          Text(
            text = "Покемонов 2-й и 3-й стадии нельзя поймать в дикой природе — только эволюция через 24 часа реального времени.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Spacer(modifier = Modifier.height(8.dp))
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
          ) {
            Text(
              text = "Редкие конфеты в рюкзаке: ${state.inventory.rareCandies} (ускоряют камеру на -2 часа)",
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.Bold,
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            )
          }
        }
      }
    }

    if (state.activeEvolutions.isNotEmpty()) {
      item {
        Text(
          text = "Активные камеры эволюции (${state.activeEvolutions.size})",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
        )
      }
      items(state.activeEvolutions, key = { it.id }) { task ->
        ActiveEvolutionCard(
          task = task,
          nowMillis = nowMillis,
          rareCandyCount = state.inventory.rareCandies,
          onAccelerate = { onAccelerateEvolution(task.id) },
          onClaimReady = onReconcileNow,
          modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
        )
      }
    }

    item {
      Text(
        text = "Доступные к эволюции (${evolvableOwned.size})",
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
      )
    }

    if (evolvableOwned.isEmpty()) {
      item {
        Surface(
          shape = RoundedCornerShape(20.dp),
          color = MaterialTheme.colorScheme.surfaceContainer,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
          modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
        ) {
          Column(modifier = Modifier.padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(Icons.Rounded.HourglassTop, contentDescription = null, tint = NothingRed)
            Spacer(modifier = Modifier.height(6.dp))
            Text("Все пойманные формы пока эволюционируют или уже в финальной стадии.", style = MaterialTheme.typography.bodyMedium)
          }
        }
      }
    } else {
      items(evolvableOwned, key = { it.dexNumber }) { poke ->
        val root = PokeGameCatalog.familyRootDex(poke.dexNumber)
        val candies = state.speciesCandies[root] ?: 0
        val cost = PokeGameCatalog.evolutionCandyCost(poke)
        ReadyToEvolveCard(
          fromPokemon = poke,
          candiesOwned = candies,
          candyCost = cost,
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
  rareCandyCount: Int,
  onAccelerate: () -> Unit,
  onClaimReady: () -> Unit,
  modifier: Modifier = Modifier,
) {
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
    shape = RoundedCornerShape(22.dp),
    color = MaterialTheme.colorScheme.surfaceContainerHigh,
    border = BorderStroke(1.5.dp, if (isReady) Color(0xFFF5B400) else NothingRed),
    modifier = modifier,
  ) {
    Column(modifier = Modifier.padding(16.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        PokemonSpriteThumb(fromPoke.dexNumber, 48)
        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.padding(horizontal = 8.dp))
        PokemonSpriteThumb(toPoke.dexNumber, 48)
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
          Text("${fromPoke.nameRu} → ${toPoke.nameRu}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
          Text(
            text = if (isReady) "Форма открыта!" else "Осталось $timeFormatted",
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
      Spacer(modifier = Modifier.height(10.dp))
      if (isReady) {
        Button(
          onClick = onClaimReady,
          colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF5B400), contentColor = Color(0xFF0E0F11)),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text("Открыть новую форму!")
        }
      } else {
        OutlinedButton(
          onClick = onAccelerate,
          enabled = rareCandyCount > 0,
          modifier = Modifier.fillMaxWidth().testTag("accelerate_evo_${task.id}"),
        ) {
          Icon(Icons.Rounded.Bolt, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text("Ускорить на 2ч (Редкая конфета: $rareCandyCount)")
        }
      }
    }
  }
}

@Composable
private fun ReadyToEvolveCard(
  fromPokemon: Gen1Pokemon,
  candiesOwned: Int,
  candyCost: Int,
  onStart: (Int) -> Unit,
  modifier: Modifier = Modifier,
) {
  var selectedTargetDex by remember(fromPokemon.dexNumber) {
    mutableIntStateOf(fromPokemon.evolvesToDexes.first())
  }
  val targetPoke = PokeGameCatalog.findByDex(selectedTargetDex)
  val canAfford = candiesOwned >= candyCost

  Surface(
    shape = RoundedCornerShape(20.dp),
    color = MaterialTheme.colorScheme.surfaceContainer,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    modifier = modifier,
  ) {
    Column(modifier = Modifier.padding(14.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        PokemonSpriteThumb(fromPokemon.dexNumber, 48)
        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.padding(horizontal = 6.dp))
        PokemonSpriteThumb(targetPoke.dexNumber, 48)
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
          Text("${fromPokemon.nameRu} → ${targetPoke.nameRu}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
          Text(
            text = "Конфеты: $candiesOwned / $candyCost · Длительность 24ч",
            style = MaterialTheme.typography.labelMedium,
            color = if (canAfford) MaterialTheme.colorScheme.onSurfaceVariant else NothingRed,
          )
        }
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
              label = { Text(branch.nameRu) },
              colors = FilterChipDefaults.filterChipColors(selectedContainerColor = NothingRed, selectedLabelColor = NothingChalk),
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(10.dp))
      Button(
        onClick = { onStart(selectedTargetDex) },
        enabled = canAfford,
        colors = ButtonDefaults.buttonColors(containerColor = NothingRed, contentColor = NothingChalk),
        modifier = Modifier.fillMaxWidth().testTag("start_evo_${fromPokemon.dexNumber}"),
      ) {
        Text(if (canAfford) "Запустить эволюцию (24ч)" else "Недостаточно конфет ($candiesOwned/$candyCost)")
      }
    }
  }
}

@Composable
fun PokemonSpriteThumb(dexNumber: Int, sizeDp: Int) {
  val context = LocalContext.current
  val cachedFile = remember(dexNumber) { PokemonSpriteService(context).spriteFile(dexNumber) }
  val model: Any =
    if (cachedFile.exists()) cachedFile
    else "https://raw.githubusercontent.com/PokeAPI/sprites/master/sprites/pokemon/$dexNumber.png"

  Box(
    modifier = Modifier.size(sizeDp.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceContainerHighest),
    contentAlignment = Alignment.Center,
  ) {
    AsyncImage(
      model = model,
      contentDescription = PokeGameCatalog.findByDex(dexNumber).nameRu,
      filterQuality = FilterQuality.None,
      modifier = Modifier.size((sizeDp - 6).dp),
    )
  }
}
