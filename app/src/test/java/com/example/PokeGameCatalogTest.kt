package com.example

import com.example.data.model.PokeGameCatalog
import com.example.data.model.PokeGameState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PokeGameCatalogTest {

  @Test
  fun gen1Catalog_containsAll151UniquePokemon_andBulbasaurIsStarter() {
    assertEquals(151, PokeGameCatalog.gen1List.size)
    assertEquals(151, PokeGameCatalog.gen1List.map { it.dexNumber }.distinct().size)
    assertEquals("Bulbasaur", PokeGameCatalog.findByDex(1).nameEn)
    assertEquals("Mewtwo", PokeGameCatalog.findByDex(150).nameEn)
    assertEquals("Mew", PokeGameCatalog.findByDex(151).nameEn)

    val initial = PokeGameState()
    assertEquals(1, initial.screensaverDexNumber)
    assertTrue(initial.caughtEntries.containsKey(1))
  }

  @Test
  fun spawnWildPokemon_populatesWildDexNumber_andSchedulesRandomNextSpawn() {
    val initial = PokeGameState()
    val spawned = PokeGameCatalog.spawnWildPokemon(initial, nowMillis = 12345L)

    assertNotNull(spawned.wildSpawnDexNumber)
    assertTrue(spawned.wildSpawnDexNumber!! in 1..151)
    assertEquals(12345L, spawned.wildSpawnedAtMillis)
    assertTrue(spawned.nextSpawnAtMillis >= 12345L + PokeGameCatalog.MIN_SPAWN_INTERVAL_MS)
  }

  @Test
  fun maybeAutoSpawn_startsInScreensaver_andSpawnsOnlyWhenRandomWindowArrives() {
    val firstInit = PokeGameCatalog.maybeAutoSpawn(PokeGameState(), nowMillis = 1_000_000L)
    assertNull(firstInit.wildSpawnDexNumber)
    assertEquals(1, firstInit.screensaverDexNumber)
    assertTrue(firstInit.nextSpawnAtMillis >= 1_000_000L + PokeGameCatalog.MIN_SPAWN_INTERVAL_MS)

    val beforeTarget = PokeGameCatalog.maybeAutoSpawn(firstInit, nowMillis = firstInit.nextSpawnAtMillis - 10_000L)
    assertNull(beforeTarget.wildSpawnDexNumber)

    val afterTarget = PokeGameCatalog.maybeAutoSpawn(firstInit, nowMillis = firstInit.nextSpawnAtMillis + 1_000L)
    assertNotNull(afterTarget.wildSpawnDexNumber)
  }

  @Test
  fun catchWildPokemon_immediatelyClearsWildSpawnAndReturnsToScreensaver() {
    val wild = PokeGameState(screensaverDexNumber = 1, wildSpawnDexNumber = 150, wildSpawnedAtMillis = 1000L)
    val caught = PokeGameCatalog.catchWildPokemon(wild, nowMillis = 2000L)

    assertNull(caught.wildSpawnDexNumber)
    assertEquals(1, caught.screensaverDexNumber)
    assertEquals(2, caught.totalCaught)
    assertTrue(caught.caughtEntries.containsKey(150))
  }

  @Test
  fun setScreensaverPokemon_onlyAcceptsCaughtPokemon() {
    val initial = PokeGameState()
    val rejected = PokeGameCatalog.setScreensaverPokemon(initial, 6)
    assertEquals(1, rejected.screensaverDexNumber)

    val wild = PokeGameState(wildSpawnDexNumber = 6)
    val caught = PokeGameCatalog.catchWildPokemon(wild)
    val accepted = PokeGameCatalog.setScreensaverPokemon(caught, 6)
    assertEquals(6, accepted.screensaverDexNumber)
    assertNull(accepted.wildSpawnDexNumber)
  }

  @Test
  fun pokemonLeveling_takesAroundSevenDaysPassive_andUnlocksCrownAndSpecialVersionAt99() {
    val startMs = 1_000_000L
    val initial = PokeGameCatalog.syncScreensaverProgress(PokeGameState(), nowMillis = startMs)
    assertEquals(1, initial.caughtEntries[1]?.level)

    // After 1 hour purely passive -> early progression, not rushed
    val oneHour = PokeGameCatalog.syncScreensaverProgress(initial, nowMillis = startMs + 3_600_000L)
    val lvl1h = oneHour.caughtEntries.getValue(1).level
    assertTrue("Expected modest level after 1 hour, got $lvl1h", lvl1h in 2..6)

    // Taps contribute to active Pokémon XP
    val tapped = PokeGameCatalog.reactToWidgetTap(oneHour, nowMillis = startMs + 3_601_000L)
    assertEquals(1, tapped.caughtEntries.getValue(1).tapCount)

    // After ~7 days on screensaver -> reaches Lv.99, unlocks Crown + Special Version + Achievement!
    val sevenDaysMs = 7L * 24L * 60L * 60L * 1000L
    val maxed = PokeGameCatalog.syncScreensaverProgress(tapped, nowMillis = startMs + sevenDaysMs)
    val entry = maxed.caughtEntries.getValue(1)

    assertEquals(99, entry.level)
    assertTrue(entry.specialAura != com.example.data.model.PokemonAura.NONE)
    assertTrue(maxed.unlockedHats.contains(com.example.data.model.PokemonHat.CROWN))
    assertTrue(maxed.unlockedAchievementIds.contains("ach_max_level_99"))
    assertTrue(maxed.notifications.any { it.kind == "ACHIEVEMENT" && it.dexNumber == 1 })
  }

  @Test
  fun expandedAchievementsCatalog_hasUniqueIds_andUnlocksDiverseMilestones() {
    val ids = PokeGameCatalog.achievementsCatalog.map { it.id }
    assertTrue("Expected at least 20 achievements", ids.size >= 20)
    assertEquals("Achievement IDs must be unique", ids.size, ids.distinct().size)

    // Trigger Starter Trio (#1, #4, #7) + 50 taps + Eevee Trio (#134, #135, #136) + 6 types
    val caught =
      listOf(1, 4, 7, 25, 134, 135, 136, 144, 150).associateWith { dex ->
        com.example.data.model.CaughtPokemonEntry(dexNumber = dex, caughtCount = 1)
      }
    val state =
      PokeGameState(
        caughtEntries = caught,
        totalCaught = 9,
        totalWidgetTaps = 55,
        longestScreenOffMs = 185L * 60_000L,
      )
    val evaluated = PokeGameCatalog.evaluateAchievements(state, nowMillis = 500_000L)

    assertTrue(evaluated.unlockedAchievementIds.contains("ach_starter_trio"))
    assertTrue(evaluated.unlockedAchievementIds.contains("ach_eevee_trio"))
    assertTrue(evaluated.unlockedAchievementIds.contains("ach_tap_50"))
    assertTrue(evaluated.unlockedAchievementIds.contains("ach_types_6"))
    assertTrue(evaluated.unlockedAchievementIds.contains("ach_screen_off_3h"))
    assertTrue(evaluated.unlockedAchievementIds.contains("ach_rare_hunt"))
    assertTrue(evaluated.unlockedAuras.contains(com.example.data.model.PokemonAura.SHINY_PRISM))
    assertTrue(evaluated.pendingSpecialVariantTokens >= 3)
  }
}
