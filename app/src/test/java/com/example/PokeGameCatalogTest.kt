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
    assertNull(spawned.justCaughtDexNumber)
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
  fun catchWildPokemon_catchesAndAutoReturnsToScreensaverAfterBannerExpires() {
    val wild = PokeGameState(wildSpawnDexNumber = 150, wildSpawnedAtMillis = 1000L)
    val caught = PokeGameCatalog.catchWildPokemon(wild, nowMillis = 2000L)

    assertNull(caught.wildSpawnDexNumber)
    assertEquals(150, caught.justCaughtDexNumber)
    assertEquals(2, caught.totalCaught)
    assertTrue(caught.caughtEntries.containsKey(150))

    // Immediately after catch (< 3.5s) banner stays briefly
    val duringBanner = PokeGameCatalog.maybeAutoSpawn(caught, nowMillis = 3000L)
    assertEquals(150, duringBanner.justCaughtDexNumber)

    // After banner duration expires, widget automatically reverts to screensaver!
    val afterBanner = PokeGameCatalog.maybeAutoSpawn(caught, nowMillis = 6000L)
    assertNull(afterBanner.justCaughtDexNumber)
    assertNull(afterBanner.wildSpawnDexNumber)
    assertEquals(1, afterBanner.screensaverDexNumber)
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
    assertNull(accepted.justCaughtDexNumber)
  }
}
