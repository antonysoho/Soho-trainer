package com.example

import com.example.data.model.CaughtPokemonEntry
import com.example.data.model.DayTimePhase
import com.example.data.model.PokeBackupEnvelope
import com.example.data.model.PokeGameCatalog
import com.example.data.model.PokeGameState
import com.example.data.model.PokemonAura
import com.example.data.model.PokemonHat
import com.example.data.model.ScreensaverMood
import java.util.Calendar
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

  @Test
  fun wildSpawnsNeverIncludeStage2OrStage3AndRespectCachedPool() {
    var state = PokeGameState()
    val cachedSample = setOf(1, 4, 7, 25, 133, 150)
    repeat(150) { idx ->
      val spawned =
        PokeGameCatalog.spawnWildPokemon(
          state = state,
          nowMillis = 1_000_000L + idx,
          cachedDexPool = cachedSample,
        )
      val dex = spawned.wildSpawnDexNumber!!
      val poke = PokeGameCatalog.findByDex(dex)
      assertEquals("Wild spawn #${poke.dexNumber} (${poke.nameEn}) must be stage 1", 1, poke.evolutionStage)
      assertTrue("Spawned dex $dex must be from cached pool", dex in cachedSample)
      assertTrue(poke.canCatchWild)
      state = spawned.copy(wildSpawnDexNumber = null)
    }
    assertFalse(PokeGameCatalog.findByDex(2).canCatchWild)
    assertFalse(PokeGameCatalog.findByDex(3).canCatchWild)
    assertFalse(PokeGameCatalog.findByDex(134).canCatchWild)
  }

  @Test
  fun evolutionRequires24RealHoursWithoutCandiesAndEmitsNotification() {
    val t0 = 1_700_000_000_000L
    val initial =
      PokeGameState(
        nextSpawnAtMillis = t0 + 99_999_999L,
        caughtEntries = mapOf(1 to CaughtPokemonEntry(dexNumber = 1, level = PokeGameCatalog.EVOLUTION_MIN_LEVEL)),
      )
    val started = PokeGameCatalog.startEvolution(initial, fromDex = 1, toDex = 2, nowMillis = t0).getOrThrow()

    assertEquals(1, started.activeEvolutions.size)
    assertFalse(started.caughtEntries.containsKey(2))

    val after23h = PokeGameCatalog.maybeAutoSpawn(started, nowMillis = t0 + 23L * 3_600_000L)
    assertFalse(after23h.caughtEntries.containsKey(2))
    assertNull(after23h.pendingEvolutionRevealDex)

    val after24h = PokeGameCatalog.maybeAutoSpawn(after23h, nowMillis = t0 + 24L * 3_600_000L)
    assertTrue(after24h.caughtEntries.containsKey(2))
    assertEquals(2, after24h.pendingEvolutionRevealDex)
    assertTrue(after24h.notifications.any { it.kind == "EVOLUTION" && it.dexNumber == 2 })
  }

  @Test
  fun evolutionRequiresLevel50AndBlocksParallelEvolutions() {
    val t0 = 1_700_000_000_000L
    val lowLevelState =
      PokeGameState(
        caughtEntries =
          mapOf(
            1 to CaughtPokemonEntry(dexNumber = 1, level = 12),
            4 to CaughtPokemonEntry(dexNumber = 4, level = 50),
          )
      )
    val deniedLowLevel = PokeGameCatalog.startEvolution(lowLevelState, fromDex = 1, toDex = 2, nowMillis = t0)
    assertTrue(deniedLowLevel.isFailure)

    val startedFour = PokeGameCatalog.startEvolution(lowLevelState, fromDex = 4, toDex = 5, nowMillis = t0).getOrThrow()
    assertEquals(1, startedFour.activeEvolutions.size)

    val readyOneState =
      startedFour.copy(
        caughtEntries = startedFour.caughtEntries + (1 to CaughtPokemonEntry(dexNumber = 1, level = 55))
      )
    val deniedParallel = PokeGameCatalog.startEvolution(readyOneState, fromDex = 1, toDex = 2, nowMillis = t0 + 1000L)
    assertTrue(deniedParallel.isFailure)
  }

  @Test
  fun contextMoodReactsToMusicSleepLowBatteryHighBatteryAndTap() {
    val dayNoon =
      Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 14)
        set(Calendar.MINUTE, 0)
      }.timeInMillis

    val nightLate =
      Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 23)
        set(Calendar.MINUTE, 30)
      }.timeInMillis

    val base = PokeGameState()

    val lowBat = PokeGameCatalog.evaluateCondition(base, batteryPercent = 22, isCharging = false, phoneTempCelsius = 27f, nowMillis = dayNoon)
    assertTrue(lowBat.lowBatteryCry)
    assertEquals(ScreensaverMood.CRY, lowBat.dominantMood)

    val musicCond = PokeGameCatalog.evaluateCondition(base, batteryPercent = 55, isCharging = false, phoneTempCelsius = 27f, isMusicPlaying = true, nowMillis = dayNoon)
    assertTrue(musicCond.isMusicPlaying)
    assertEquals(ScreensaverMood.DANCE, musicCond.dominantMood)

    val highBat = PokeGameCatalog.evaluateCondition(base, batteryPercent = 82, isCharging = false, phoneTempCelsius = 27f, nowMillis = dayNoon)
    assertTrue(highBat.heartBoost)
    assertEquals(ScreensaverMood.LOVE, highBat.dominantMood)

    val nightCond = PokeGameCatalog.evaluateCondition(base, batteryPercent = 55, isCharging = false, phoneTempCelsius = 27f, nowMillis = nightLate)
    assertEquals(DayTimePhase.NIGHT, nightCond.timePhase)
    assertTrue(nightCond.isNightSleep)
    assertEquals(ScreensaverMood.SLEEP, nightCond.dominantMood)

    val tapped = PokeGameCatalog.reactToWidgetTap(base, nowMillis = dayNoon)
    val tapCond = PokeGameCatalog.evaluateCondition(tapped, batteryPercent = 50, isCharging = false, phoneTempCelsius = 27f, nowMillis = dayNoon + 500L)
    assertTrue(tapCond.isTapReactionActive)
    assertEquals(ScreensaverMood.TAP_REACT, tapCond.dominantMood)
  }

  @Test
  fun screenOffDurationBoostsRareEpicAndLegendaryOdds() {
    val instantOdds = PokeGameCatalog.rarityOddsForScreenOffMinutes(0)
    val threeHourOdds = PokeGameCatalog.rarityOddsForScreenOffMinutes(180)
    assertEquals(0, instantOdds.legendaryPct)
    assertTrue(threeHourOdds.legendaryPct >= 15)
    assertTrue(threeHourOdds.epicPct > instantOdds.epicPct)
  }

  @Test
  fun tenBaseCatchesUnlockSpecialVariantAurasAndHats() {
    val tenBaseEntries =
      listOf(1, 4, 7, 10, 13, 16, 19, 21, 23, 25).associateWith { CaughtPokemonEntry(dexNumber = it) }
    var state =
      PokeGameState(
        totalCaught = 10,
        totalWidgetTaps = 5,
        musicDanceSeenCount = 1,
        caughtEntries = tenBaseEntries,
      )
    state = PokeGameCatalog.evaluateAchievements(state, nowMillis = 5000L)

    assertTrue(state.unlockedAchievementIds.contains("ach_kanto_10_base"))
    assertTrue(state.unlockedAchievementIds.contains("ach_widget_tap"))
    assertTrue(state.unlockedAchievementIds.contains("ach_music_dance"))
    assertTrue(state.pendingSpecialVariantTokens >= 1)
    assertTrue(state.unlockedAuras.contains(PokemonAura.CHAMPION_GOLD))
    assertTrue(state.unlockedAuras.contains(PokemonAura.SOHO_CRIMSON))
    assertTrue(state.unlockedHats.contains(PokemonHat.TRAINER_CAP))
    assertTrue(state.unlockedHats.contains(PokemonHat.CLOWN_HAT))
    assertTrue(state.unlockedHats.contains(PokemonHat.HEADPHONES))

    val applied = PokeGameCatalog.applySpecialAuraToPokemon(state, dexNumber = 25, aura = PokemonAura.CHAMPION_GOLD).getOrThrow()
    assertEquals(PokemonAura.CHAMPION_GOLD, applied.caughtEntries[25]?.specialAura)
    assertEquals(state.pendingSpecialVariantTokens - 1, applied.pendingSpecialVariantTokens)

    val cleared = PokeGameCatalog.applySpecialAuraToPokemon(applied, dexNumber = 25, aura = PokemonAura.NONE).getOrThrow()
    assertEquals(PokemonAura.NONE, cleared.caughtEntries[25]?.specialAura)

    val hatted = PokeGameCatalog.equipHat(cleared, PokemonHat.CLOWN_HAT)
    assertEquals(PokemonHat.CLOWN_HAT, hatted.equippedHat)
    assertTrue(PokemonHat.entries.size >= 16)
  }

  @Test
  fun backupJsonEnvelopeRoundTripsStateCleanly() {
    val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    val state =
      PokeGameState(
        trainerLevel = 4,
        totalCaught = 12,
        screensaverDexNumber = 25,
        equippedHat = PokemonHat.HEADPHONES,
        unlockedHats = setOf(PokemonHat.NONE, PokemonHat.TRAINER_CAP, PokemonHat.HEADPHONES),
      )
    val encoded = json.encodeToString(PokeBackupEnvelope(state = state))
    val decoded = json.decodeFromString<PokeBackupEnvelope>(encoded)
    assertEquals("Soho trainer", decoded.appName)
    assertEquals(25, decoded.state.screensaverDexNumber)
    assertEquals(PokemonHat.HEADPHONES, decoded.state.equippedHat)
  }
}
