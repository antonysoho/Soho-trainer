package com.example.data.model

import kotlin.math.roundToInt
import kotlin.random.Random

object PokeGameCatalog {
  val speciesList: List<CreatureSpecies> =
    listOf(
      CreatureSpecies(
        id = "voltchu",
        dexNumber = 1,
        name = "Вольтчу",
        element = ElementType.ELECTRIC,
        rarity = CreatureRarity.COMMON,
        baseCatchRate = 0.62f,
        minCp = 180,
        maxCp = 560,
        description = "Игривый электро-питомец, заряжающий экран тёплыми искрами.",
      ),
      CreatureSpecies(
        id = "pyrofox",
        dexNumber = 2,
        name = "Пиролис",
        element = ElementType.FIRE,
        rarity = CreatureRarity.COMMON,
        baseCatchRate = 0.58f,
        minCp = 210,
        maxCp = 620,
        description = "Хвост этого лисёнка мерцает как угли уютного костра.",
      ),
      CreatureSpecies(
        id = "aquafin",
        dexNumber = 3,
        name = "Аквафин",
        element = ElementType.WATER,
        rarity = CreatureRarity.COMMON,
        baseCatchRate = 0.60f,
        minCp = 190,
        maxCp = 580,
        description = "Скользит по каплям дождя и обожает прохладный утренний туман.",
      ),
      CreatureSpecies(
        id = "mosspuff",
        dexNumber = 4,
        name = "Мосспаф",
        element = ElementType.GRASS,
        rarity = CreatureRarity.COMMON,
        baseCatchRate = 0.65f,
        minCp = 160,
        maxCp = 510,
        description = "Мягкий лесной дух с листочком-антенной на макушке.",
      ),
      CreatureSpecies(
        id = "sparklynx",
        dexNumber = 5,
        name = "Спарклинкс",
        element = ElementType.ELECTRIC,
        rarity = CreatureRarity.RARE,
        baseCatchRate = 0.44f,
        minCp = 420,
        maxCp = 940,
        description = "Молниеносный рысёнок, оставляющий золотой статический след.",
      ),
      CreatureSpecies(
        id = "cinderhorn",
        dexNumber = 6,
        name = "Синдерхорн",
        element = ElementType.FIRE,
        rarity = CreatureRarity.RARE,
        baseCatchRate = 0.42f,
        minCp = 460,
        maxCp = 990,
        description = "Закалённый в вулканах страж с кристальным рогом.",
      ),
      CreatureSpecies(
        id = "tideowl",
        dexNumber = 7,
        name = "Тайдаул",
        element = ElementType.WATER,
        rarity = CreatureRarity.RARE,
        baseCatchRate = 0.45f,
        minCp = 410,
        maxCp = 910,
        description = "Ночная морская сова, предсказывающая приливы.",
      ),
      CreatureSpecies(
        id = "florakitsune",
        dexNumber = 8,
        name = "Флоракицунэ",
        element = ElementType.GRASS,
        rarity = CreatureRarity.EPIC,
        baseCatchRate = 0.32f,
        minCp = 680,
        maxCp = 1320,
        description = "Древний дух сакуры, расцветающий в лунном свете.",
      ),
      CreatureSpecies(
        id = "psylotus",
        dexNumber = 9,
        name = "Псилотус",
        element = ElementType.PSYCHIC,
        rarity = CreatureRarity.RARE,
        baseCatchRate = 0.40f,
        minCp = 480,
        maxCp = 1040,
        description = "Парит в невесомости, считывая настроение владельца Pixel.",
      ),
      CreatureSpecies(
        id = "auracat",
        dexNumber = 10,
        name = "Ауракэт",
        element = ElementType.PSYCHIC,
        rarity = CreatureRarity.EPIC,
        baseCatchRate = 0.30f,
        minCp = 740,
        maxCp = 1450,
        description = "Телепатический кот с третьим сапфировым глазом.",
      ),
      CreatureSpecies(
        id = "nebularay",
        dexNumber = 11,
        name = "Небуларей",
        element = ElementType.COSMIC,
        rarity = CreatureRarity.EPIC,
        baseCatchRate = 0.28f,
        minCp = 820,
        maxCp = 1580,
        description = "Звёздный скат, путешествующий сквозь северное сияние.",
      ),
      CreatureSpecies(
        id = "astragon",
        dexNumber = 12,
        name = "Астрагон",
        element = ElementType.COSMIC,
        rarity = CreatureRarity.LEGENDARY,
        baseCatchRate = 0.18f,
        minCp = 1250,
        maxCp = 2400,
        description = "Легендарный хранитель галактических виджетов и ночного неба.",
      ),
    )

  private val byId = speciesList.associateBy { it.id }

  fun findById(id: String): CreatureSpecies = byId[id] ?: speciesList.first()

  fun xpForNextLevel(level: Int): Int = 100 + (level - 1) * 65

  fun computeCatchChance(
    species: CreatureSpecies,
    ball: BallType,
    berryApplied: Boolean,
    trainerLevel: Int,
  ): Float {
    val berryMult = if (berryApplied) 1.30f else 1.0f
    val trainerBonus = 1.0f + ((trainerLevel - 1).coerceAtMost(15) * 0.02f)
    return (species.baseCatchRate * ball.multiplier * berryMult * trainerBonus).coerceIn(0.08f, 0.96f)
  }

  fun ballCount(state: PokeGameState, ball: BallType): Int =
    when (ball) {
      BallType.POKEBALL -> state.pokeballs
      BallType.GREATBALL -> state.greatballs
      BallType.ULTRABALL -> state.ultraballs
    }

  fun bestAvailableBall(state: PokeGameState): BallType {
    if (ballCount(state, state.selectedBall) > 0) return state.selectedBall
    return listOf(BallType.POKEBALL, BallType.GREATBALL, BallType.ULTRABALL)
      .firstOrNull { ballCount(state, it) > 0 } ?: state.selectedBall
  }

  fun startWildEncounter(state: PokeGameState): PokeGameState {
    val roll = Random.nextFloat()
    val pool =
      when {
        roll < 0.07f -> speciesList.filter { it.rarity == CreatureRarity.LEGENDARY }
        roll < 0.25f -> speciesList.filter { it.rarity == CreatureRarity.EPIC }
        roll < 0.56f -> speciesList.filter { it.rarity == CreatureRarity.RARE }
        else -> speciesList.filter { it.rarity == CreatureRarity.COMMON }
      }
    val chosen = pool.random()
    val cp = Random.nextInt(chosen.minCp, chosen.maxCp + 1)
    return state.copy(
      selectedBall = bestAvailableBall(state),
      status = EncounterStatus.WILD_APPEARED,
      activeEncounter =
        WildEncounter(
          speciesId = chosen.id,
          cp = cp,
          berryApplied = false,
          throwsAttempted = 0,
          lastShakeCount = 0,
          statusMessage = "Дикий ${chosen.name} (CP $cp)!",
        ),
    )
  }

  fun applyBerry(state: PokeGameState): PokeGameState {
    val enc = state.activeEncounter ?: return state
    if (state.berries <= 0 || enc.berryApplied) return state
    if (state.status != EncounterStatus.WILD_APPEARED && state.status != EncounterStatus.BROKE_FREE) {
      return state
    }
    return state.copy(
      berries = state.berries - 1,
      activeEncounter =
        enc.copy(
          berryApplied = true,
          statusMessage = "Ягода дана! Шанс поимки +30%",
        ),
    )
  }

  fun selectBall(state: PokeGameState, ball: BallType): PokeGameState {
    return state.copy(selectedBall = ball)
  }

  fun cycleBall(state: PokeGameState): PokeGameState {
    val order = BallType.entries
    val nextIdx = (order.indexOf(state.selectedBall) + 1) % order.size
    return state.copy(selectedBall = order[nextIdx])
  }

  fun throwBall(state: PokeGameState): PokeGameState {
    val enc = state.activeEncounter ?: return state
    if (state.status != EncounterStatus.WILD_APPEARED && state.status != EncounterStatus.BROKE_FREE) {
      return state
    }
    val ball = state.selectedBall
    val available = ballCount(state, ball)
    if (available <= 0) {
      return state.copy(
        activeEncounter = enc.copy(statusMessage = "Нет ${ball.label}ов! Пополни припасы."),
      )
    }

    val species = findById(enc.speciesId)
    val chance = computeCatchChance(species, ball, enc.berryApplied, state.trainerLevel)
    val caught = Random.nextFloat() <= chance

    val afterBallConsume =
      when (ball) {
        BallType.POKEBALL -> state.copy(pokeballs = (state.pokeballs - 1).coerceAtLeast(0))
        BallType.GREATBALL -> state.copy(greatballs = (state.greatballs - 1).coerceAtLeast(0))
        BallType.ULTRABALL -> state.copy(ultraballs = (state.ultraballs - 1).coerceAtLeast(0))
      }

    return if (caught) {
      val prevEntry = afterBallConsume.caughtEntries[species.id]
      val newEntry =
        if (prevEntry == null) {
          CaughtEntry(speciesId = species.id, caughtCount = 1, bestCp = enc.cp, friendshipLevel = 1)
        } else {
          prevEntry.copy(
            caughtCount = prevEntry.caughtCount + 1,
            bestCp = maxOf(prevEntry.bestCp, enc.cp),
            friendshipLevel = (prevEntry.friendshipLevel + 1).coerceAtMost(10),
          )
        }

      val xpGain = species.rarity.xpReward + (if (prevEntry == null) 50 else 0)
      var newLevel = afterBallConsume.trainerLevel
      var newXp = afterBallConsume.trainerXp + xpGain
      var bonusPoke = 0
      var bonusGreat = 0
      var bonusUltra = 0
      var bonusBerry = 0

      while (newXp >= xpForNextLevel(newLevel)) {
        newXp -= xpForNextLevel(newLevel)
        newLevel += 1
        bonusPoke += 5
        bonusGreat += 2
        bonusUltra += 1
        bonusBerry += 2
      }

      val dustGain = (species.rarity.stars * 75) + (enc.cp / 20f).roundToInt()
      val nextSelectedBall = bestAvailableBall(afterBallConsume)

      afterBallConsume.copy(
        trainerLevel = newLevel,
        trainerXp = newXp,
        stardust = afterBallConsume.stardust + dustGain,
        pokeballs = afterBallConsume.pokeballs + bonusPoke + 1,
        greatballs = afterBallConsume.greatballs + bonusGreat,
        ultraballs = afterBallConsume.ultraballs + bonusUltra,
        berries = afterBallConsume.berries + bonusBerry,
        selectedBall = nextSelectedBall,
        catchStreak = afterBallConsume.catchStreak + 1,
        totalCaught = afterBallConsume.totalCaught + 1,
        status = EncounterStatus.CAUGHT,
        caughtEntries = afterBallConsume.caughtEntries + (species.id to newEntry),
        activeEncounter =
          enc.copy(
            throwsAttempted = enc.throwsAttempted + 1,
            lastShakeCount = 3,
            statusMessage = "Пойман ${species.name}! +$xpGain XP",
          ),
      )
    } else {
      val nextThrows = enc.throwsAttempted + 1
      val shakes = Random.nextInt(1, 3)
      val fleeChance =
        when {
          nextThrows >= 3 -> 0.65f
          nextThrows == 2 -> 0.30f
          else -> 0.12f
        } * (if (enc.berryApplied) 0.55f else 1.0f)

      val fled = Random.nextFloat() < fleeChance
      if (fled) {
        afterBallConsume.copy(
          catchStreak = 0,
          status = EncounterStatus.FLED,
          activeEncounter =
            enc.copy(
              throwsAttempted = nextThrows,
              lastShakeCount = shakes,
              statusMessage = "${species.name} сбежал после $shakes кач.",
            ),
        )
      } else {
        afterBallConsume.copy(
          selectedBall = bestAvailableBall(afterBallConsume),
          status = EncounterStatus.BROKE_FREE,
          activeEncounter =
            enc.copy(
              throwsAttempted = nextThrows,
              berryApplied = false,
              lastShakeCount = shakes,
              statusMessage = "Вырвался на $shakes-м качке!",
            ),
        )
      }
    }
  }

  fun returnToScreensaver(state: PokeGameState): PokeGameState {
    return state.copy(status = EncounterStatus.SCREENSAVER, activeEncounter = null)
  }

  fun setScreensaverCreature(state: PokeGameState, speciesId: String): PokeGameState {
    if (!state.caughtEntries.containsKey(speciesId)) return state
    return state.copy(
      screensaverSpeciesId = speciesId,
      status = EncounterStatus.SCREENSAVER,
      activeEncounter = null,
    )
  }

  fun claimSupplyDrop(state: PokeGameState, nowMillis: Long = System.currentTimeMillis()): PokeGameState {
    return state.copy(
      pokeballs = (state.pokeballs + 6).coerceAtMost(50),
      greatballs = (state.greatballs + 2).coerceAtMost(25),
      ultraballs = (state.ultraballs + 1).coerceAtMost(15),
      berries = (state.berries + 3).coerceAtMost(25),
      lastSupplyClaimMillis = nowMillis,
    )
  }
}
