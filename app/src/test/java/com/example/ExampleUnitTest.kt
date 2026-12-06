package com.example

import com.example.data.model.DayTimePhase
import com.example.data.model.PokeGameCatalog
import com.example.data.model.PokeGameState
import com.example.data.model.ScreensaverMood
import java.util.Calendar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

  @Test
  fun wildSpawnsNeverIncludeStage2OrStage3() {
    var state = PokeGameState()
    repeat(200) { idx ->
      val spawned = PokeGameCatalog.spawnWildPokemon(state, nowMillis = 1_000_000L + idx)
      val dex = spawned.wildSpawnDexNumber!!
      val poke = PokeGameCatalog.findByDex(dex)
      assertEquals("Wild spawn #${poke.dexNumber} (${poke.nameEn}) must be stage 1", 1, poke.evolutionStage)
      assertTrue(poke.canCatchWild)
      state = spawned.copy(wildSpawnDexNumber = null)
    }
    assertFalse(PokeGameCatalog.findByDex(2).canCatchWild)
    assertFalse(PokeGameCatalog.findByDex(3).canCatchWild)
    assertFalse(PokeGameCatalog.findByDex(134).canCatchWild)
  }

  @Test
  fun evolutionRequires24RealHoursAndEmitsNotification() {
    val t0 = 1_700_000_000_000L
    val initial = PokeGameState(nextSpawnAtMillis = t0 + 99_999_999L)
    val started = PokeGameCatalog.startEvolution(initial, fromDex = 1, toDex = 2, nowMillis = t0).getOrThrow()

    assertEquals(1, started.activeEvolutions.size)
    assertFalse(started.caughtEntries.containsKey(2))

    // 23 hours later: still evolving, not unlocked yet
    val after23h = PokeGameCatalog.maybeAutoSpawn(started, nowMillis = t0 + 23L * 3_600_000L)
    assertFalse(after23h.caughtEntries.containsKey(2))
    assertNull(after23h.pendingEvolutionRevealDex)

    // 24 hours later: unlocks Ivysaur (#2), creates in-app notification & reveal modal!
    val after24h = PokeGameCatalog.maybeAutoSpawn(after23h, nowMillis = t0 + 24L * 3_600_000L)
    assertTrue(after24h.caughtEntries.containsKey(2))
    assertEquals(2, after24h.pendingEvolutionRevealDex)
    assertTrue(after24h.notifications.any { it.kind == "EVOLUTION" && it.dexNumber == 2 })
  }

  @Test
  fun contextMoodReactsToNightSleepLowBatteryAndHighBattery() {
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

    val highBat = PokeGameCatalog.evaluateCondition(base, batteryPercent = 82, isCharging = false, phoneTempCelsius = 27f, nowMillis = dayNoon)
    assertTrue(highBat.heartBoost)
    assertEquals(ScreensaverMood.LOVE, highBat.dominantMood)

    val nightCond = PokeGameCatalog.evaluateCondition(base, batteryPercent = 55, isCharging = false, phoneTempCelsius = 27f, nowMillis = nightLate)
    assertEquals(DayTimePhase.NIGHT, nightCond.timePhase)
    assertTrue(nightCond.isNightSleep)
    assertEquals(ScreensaverMood.SLEEP, nightCond.dominantMood)

    val tapped = PokeGameCatalog.reactToTapOrPet(base, nowMillis = dayNoon)
    val tapCond = PokeGameCatalog.evaluateCondition(tapped, batteryPercent = 50, isCharging = false, phoneTempCelsius = 27f, nowMillis = dayNoon + 500L)
    assertTrue(tapCond.isTapReactionActive)
    assertEquals(ScreensaverMood.TAP_REACT, tapCond.dominantMood)
  }
}
