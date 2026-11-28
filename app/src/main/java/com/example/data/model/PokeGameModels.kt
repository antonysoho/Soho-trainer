package com.example.data.model

import kotlinx.serialization.Serializable

@Serializable
enum class ElementType(val label: String, val colorHex: Long) {
  ELECTRIC("Электро", 0xFFFBC02DL),
  FIRE("Огонь", 0xFFFF7043L),
  WATER("Вода", 0xFF42A5F5L),
  GRASS("Трава", 0xFF66BB6AL),
  PSYCHIC("Пси", 0xFFAB47BCL),
  COSMIC("Космос", 0xFF5C6BC0L),
}

@Serializable
enum class CreatureRarity(val label: String, val stars: Int, val xpReward: Int) {
  COMMON("Обычный", 1, 25),
  RARE("Редкий", 2, 55),
  EPIC("Эпический", 3, 110),
  LEGENDARY("Легенда", 4, 240),
}

@Serializable
enum class BallType(val label: String, val multiplier: Float, val accentHex: Long) {
  POKEBALL("Покебол", 1.0f, 0xFFEF5350L),
  GREATBALL("Грейтбол", 1.55f, 0xFF42A5F5L),
  ULTRABALL("Ультрабол", 2.25f, 0xFFFFCA28L),
}

@Serializable
enum class HabitatTheme(val label: String, val bgTopHex: Long, val bgBottomHex: Long) {
  PIXEL_MEADOW("Пиксель-луг", 0xFF1B3B2BL, 0xFF0E2018L),
  NEON_CITY("Неон-Токио", 0xFF1E2246L, 0xFF101228L),
  STARLIGHT_PEAK("Звёздный пик", 0xFF2B1C3DL, 0xFF150E22L),
  SUNSET_SHORE("Тёплый берег", 0xFF42231CL, 0xFF1E110EL),
}

@Serializable
data class CreatureSpecies(
  val id: String,
  val dexNumber: Int,
  val name: String,
  val element: ElementType,
  val rarity: CreatureRarity,
  val baseCatchRate: Float,
  val minCp: Int,
  val maxCp: Int,
  val description: String,
)

@Serializable
data class CaughtEntry(
  val speciesId: String,
  val caughtCount: Int = 1,
  val bestCp: Int = 100,
  val nickname: String? = null,
  val friendshipLevel: Int = 1,
  val firstCaughtAtMillis: Long = System.currentTimeMillis(),
)

@Serializable
enum class EncounterStatus {
  SCREENSAVER,
  WILD_APPEARED,
  BROKE_FREE,
  CAUGHT,
  FLED,
}

@Serializable
data class WildEncounter(
  val speciesId: String,
  val cp: Int,
  val berryApplied: Boolean = false,
  val throwsAttempted: Int = 0,
  val lastShakeCount: Int = 0,
  val statusMessage: String = "Дикий покемон появился!",
)

@Serializable
data class PokeGameState(
  val trainerLevel: Int = 1,
  val trainerXp: Int = 0,
  val stardust: Int = 150,
  val pokeballs: Int = 12,
  val greatballs: Int = 4,
  val ultraballs: Int = 2,
  val berries: Int = 5,
  val selectedBall: BallType = BallType.POKEBALL,
  val catchStreak: Int = 0,
  val totalCaught: Int = 1,
  val screensaverSpeciesId: String = "voltchu",
  val habitatTheme: HabitatTheme = HabitatTheme.PIXEL_MEADOW,
  val status: EncounterStatus = EncounterStatus.SCREENSAVER,
  val activeEncounter: WildEncounter? = null,
  val caughtEntries: Map<String, CaughtEntry> =
    mapOf(
      "voltchu" to CaughtEntry(speciesId = "voltchu", caughtCount = 1, bestCp = 420, friendshipLevel = 2)
    ),
  val lastSupplyClaimMillis: Long = 0L,
)
