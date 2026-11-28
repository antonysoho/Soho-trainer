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
  fun gen1Catalog_containsAll151UniquePokemon() {
    assertEquals(151, PokeGameCatalog.gen1List.size)
    assertEquals(151, PokeGameCatalog.gen1List.map { it.dexNumber }.distinct().size)
    assertEquals("Bulbasaur", PokeGameCatalog.findByDex(1).nameEn)
    assertEquals("Pikachu", PokeGameCatalog.findByDex(25).nameEn)
    assertEquals("Mewtwo", PokeGameCatalog.findByDex(150).nameEn)
    assertEquals("Mew", PokeGameCatalog.findByDex(151).nameEn)
  }

  @Test
  fun spawnWildPokemon_populatesWildDexNumber() {
    val initial = PokeGameState()
    val spawned = PokeGameCatalog.spawnWildPokemon(initial, nowMillis = 12345L)

    assertNotNull(spawned.wildSpawnDexNumber)
    assertTrue(spawned.wildSpawnDexNumber!! in 1..151)
    assertEquals(12345L, spawned.wildSpawnedAtMillis)
    assertNull(spawned.justCaughtDexNumber)
  }

  @Test
  fun maybeAutoSpawn_respectsCooldownAndSpawnsAfterElapsed() {
    val recent = PokeGameState(wildSpawnDexNumber = null, wildSpawnedAtMillis = 1_000_000L)
    val stillWaiting = PokeGameCatalog.maybeAutoSpawn(recent, nowMillis = 1_000_000L + 60_000L)
    assertNull(stillWaiting.wildSpawnDexNumber)

    val ready = PokeGameCatalog.maybeAutoSpawn(recent, nowMillis = 1_000_000L + 16L * 60_000L)
    assertNotNull(ready.wildSpawnDexNumber)
  }

  @Test
  fun catchWildPokemon_catchesInOneTapAndRecordsInPokedex() {
    val wild = PokeGameState(wildSpawnDexNumber = 150, wildSpawnedAtMillis = 1000L)
    val caught = PokeGameCatalog.catchWildPokemon(wild, nowMillis = 2000L)

    assertNull(caught.wildSpawnDexNumber)
    assertEquals(150, caught.justCaughtDexNumber)
    assertEquals(2, caught.totalCaught)
    assertTrue(caught.caughtEntries.containsKey(150))
    assertTrue(caught.trainerXp > 0 || caught.trainerLevel > 1)
  }

  @Test
  fun setScreensaverPokemon_onlyAcceptsCaughtPokemon() {
    val initial = PokeGameState()
    val rejected = PokeGameCatalog.setScreensaverPokemon(initial, 6)
    assertEquals(25, rejected.screensaverDexNumber)

    val wild = PokeGameState(wildSpawnDexNumber = 6)
    val caught = PokeGameCatalog.catchWildPokemon(wild)
    val accepted = PokeGameCatalog.setScreensaverPokemon(caught, 6)
    assertEquals(6, accepted.screensaverDexNumber)
    assertNull(accepted.wildSpawnDexNumber)
    assertNull(accepted.justCaughtDexNumber)
  }
}
