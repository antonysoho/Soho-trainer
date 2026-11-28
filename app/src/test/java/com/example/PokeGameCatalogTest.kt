package com.example

import com.example.data.model.BallType
import com.example.data.model.EncounterStatus
import com.example.data.model.PokeGameCatalog
import com.example.data.model.PokeGameState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PokeGameCatalogTest {

  @Test
  fun startWildEncounter_populatesEncounterAndMovesOutOfScreensaver() {
    val initial = PokeGameState()
    val encountered = PokeGameCatalog.startWildEncounter(initial)

    assertEquals(EncounterStatus.WILD_APPEARED, encountered.status)
    val active = encountered.activeEncounter
    assertNotNull(active)
    val species = PokeGameCatalog.findById(active!!.speciesId)
    assertTrue(active.cp in species.minCp..species.maxCp)
  }

  @Test
  fun applyBerry_decrementsBerriesAndIncreasesCatchChance() {
    val encountered = PokeGameCatalog.startWildEncounter(PokeGameState())
    val activeBefore = encountered.activeEncounter!!
    val species = PokeGameCatalog.findById(activeBefore.speciesId)

    val chanceBefore =
      PokeGameCatalog.computeCatchChance(
        species = species,
        ball = BallType.POKEBALL,
        berryApplied = false,
        trainerLevel = encountered.trainerLevel,
      )
    val withBerry = PokeGameCatalog.applyBerry(encountered)
    val activeAfter = withBerry.activeEncounter!!
    val chanceAfter =
      PokeGameCatalog.computeCatchChance(
        species = species,
        ball = BallType.POKEBALL,
        berryApplied = activeAfter.berryApplied,
        trainerLevel = withBerry.trainerLevel,
      )

    assertEquals(encountered.berries - 1, withBerry.berries)
    assertTrue(activeAfter.berryApplied)
    assertTrue(chanceAfter >= chanceBefore)
  }

  @Test
  fun throwBall_consumesSelectedBallAndTransitionsState() {
    val encountered =
      PokeGameCatalog.startWildEncounter(PokeGameState(pokeballs = 5, selectedBall = BallType.POKEBALL))
    val afterThrow = PokeGameCatalog.throwBall(encountered)

    assertTrue(afterThrow.pokeballs == 4 || afterThrow.status == EncounterStatus.CAUGHT)
    assertTrue(
      afterThrow.status == EncounterStatus.CAUGHT ||
        afterThrow.status == EncounterStatus.BROKE_FREE ||
        afterThrow.status == EncounterStatus.FLED
    )
  }

  @Test
  fun setScreensaverCreature_onlyAcceptsCaughtCreatures() {
    val initial = PokeGameState()
    val rejected = PokeGameCatalog.setScreensaverCreature(initial, "astragon")
    assertEquals("voltchu", rejected.screensaverSpeciesId)

    val withTwo =
      initial.copy(
        caughtEntries =
          initial.caughtEntries +
            ("astragon" to com.example.data.model.CaughtEntry(speciesId = "astragon", bestCp = 1900))
      )
    val accepted = PokeGameCatalog.setScreensaverCreature(withTwo, "astragon")
    assertEquals("astragon", accepted.screensaverSpeciesId)
    assertEquals(EncounterStatus.SCREENSAVER, accepted.status)
  }
}
