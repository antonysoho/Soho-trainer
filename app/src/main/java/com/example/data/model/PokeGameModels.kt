package com.example.data.model

import kotlinx.serialization.Serializable

@Serializable
enum class PokemonType(val label: String, val colorHex: Long) {
  GRASS("Трава", 0xFF78C850L),
  FIRE("Огонь", 0xFFF08030L),
  WATER("Вода", 0xFF6890F0L),
  ELECTRIC("Электро", 0xFFF8D030L),
  NORMAL("Нормал", 0xFFA8A878L),
  POISON("Яд", 0xFFA040A0L),
  FLYING("Полёт", 0xFFA890F0L),
  BUG("Насек.", 0xFFA8B820L),
  GROUND("Земля", 0xFFE0C068L),
  ROCK("Камень", 0xFFB8A038L),
  FIGHTING("Боевой", 0xFFC03028L),
  PSYCHIC("Пси", 0xFFF85888L),
  GHOST("Призрак", 0xFF705898L),
  ICE("Лёд", 0xFF98D8D8L),
  DRAGON("Дракон", 0xFF7038F8L),
  FAIRY("Фея", 0xFFEE99ACL),
}

@Serializable
enum class CreatureRarity(val label: String, val xpReward: Int) {
  COMMON("Обычный", 25),
  UNCOMMON("Необычный", 45),
  RARE("Редкий", 85),
  LEGENDARY("Легенда", 220),
}

@Serializable
enum class HabitatTheme(val label: String, val bgTopHex: Long, val bgBottomHex: Long) {
  NOTHING_MATRIX("Soho Матрица", 0xFF15161AL, 0xFF0A0B0DL),
  NOTHING_CRIMSON("Crimson Покебол", 0xFF2B1014L, 0xFF0E0B0CL),
  NOTHING_PAPER("Светлая бумага", 0xFFEAE8E1L, 0xFFD9D6CDL),
  GAMEBOY_POCKET("GameBoy Dot", 0xFF1F2B1EL, 0xFF101810L),
}

enum class ScreensaverMood(val label: String) {
  IDLE("Спокоен"),
  WALK("Гуляет"),
  JUMP("Прыгает"),
  SPIN("Кружится"),
  PLAY("Играет"),
  SLEEP("Спит Zzz"),
  LOVE("Счастлив ♥"),
  CRY("Переживает"),
  CHARGE("Заряжается ⚡"),
  SHIVER("Зябко"),
  TAP_REACT("Рад касанию ♥"),
}

@Serializable
enum class WeatherCondition(val label: String, val badge: String) {
  CLEAR("Ясно", "☀"),
  CLOUDY("Облачно", "☁"),
  RAIN("Дождь", "☂"),
  STORM("Гроза", "⚡"),
  SNOW("Снег", "❄"),
  FOG("Туман", "≡"),
}

enum class DayTimePhase(val label: String) {
  NIGHT("Ночь · 23:00–07:00"),
  MORNING("Утро · 07:00–11:00"),
  DAY("День · 11:00–18:00"),
  EVENING("Вечер · 18:00–23:00"),
}

@Serializable
data class WeatherSnapshot(
  val cityName: String = "Soho · London",
  val latitude: Double = 51.5136,
  val longitude: Double = -0.1365,
  val tempCelsius: Float = 15f,
  val condition: WeatherCondition = WeatherCondition.CLOUDY,
  val weatherCode: Int = 2,
  val updatedAtMillis: Long = 0L,
  val isCustomLocation: Boolean = false,
)

data class PokemonConditionSnapshot(
  val batteryPercent: Int,
  val isCharging: Boolean,
  val phoneTempCelsius: Float,
  val timePhase: DayTimePhase,
  val weather: WeatherSnapshot,
  val dominantMood: ScreensaverMood,
  val candidateMoods: List<ScreensaverMood>,
  val reasonText: String,
  val heartBoost: Boolean,
  val lowBatteryCry: Boolean,
  val isNightSleep: Boolean,
  val isTapReactionActive: Boolean,
  val evolutionReadyCount: Int,
)

@Serializable
data class Gen1Pokemon(
  val dexNumber: Int,
  val nameRu: String,
  val nameEn: String,
  val type: PokemonType,
  val rarity: CreatureRarity,
  val evolutionStage: Int = 1,
  val evolvesFromDex: Int? = null,
  val evolvesToDexes: List<Int> = emptyList(),
) {
  val canCatchWild: Boolean
    get() = evolutionStage == 1
}

@Serializable
data class CaughtPokemonEntry(
  val dexNumber: Int,
  val caughtCount: Int = 1,
  val firstCaughtAtMillis: Long = System.currentTimeMillis(),
  val friendship: Int = 25,
  val lastPetAtMillis: Long = 0L,
  val lastFedAtMillis: Long = 0L,
)

@Serializable
data class EvolutionTask(
  val id: String,
  val fromDex: Int,
  val toDex: Int,
  val startedAtMillis: Long,
  val completesAtMillis: Long,
)

@Serializable
data class TrainerNotification(
  val id: String,
  val title: String,
  val message: String,
  val dexNumber: Int,
  val timestampMillis: Long,
  val isRead: Boolean = false,
  val kind: String = "EVOLUTION",
)

@Serializable
data class TrainerInventory(
  val razzBerries: Int = 2,
  val pinapBerries: Int = 2,
  val rareCandies: Int = 1,
)

@Serializable
data class TrainerQuestProgress(
  val questDayKey: String = "",
  val petClicksToday: Int = 0,
  val feedCountToday: Int = 0,
  val catchesToday: Int = 0,
  val claimedQuestIds: Set<String> = emptySet(),
)

@Serializable
data class PokeGameState(
  val trainerLevel: Int = 1,
  val trainerXp: Int = 0,
  val totalCaught: Int = 1,
  val screensaverDexNumber: Int = 1,
  val wildSpawnDexNumber: Int? = null,
  val wildSpawnedAtMillis: Long = 0L,
  val nextSpawnAtMillis: Long = 0L,
  val justCaughtDexNumber: Int? = null,
  val justCaughtAtMillis: Long = 0L,
  val habitatTheme: HabitatTheme = HabitatTheme.NOTHING_MATRIX,
  val caughtEntries: Map<Int, CaughtPokemonEntry> =
    mapOf(1 to CaughtPokemonEntry(dexNumber = 1, caughtCount = 1, friendship = 35)),
  val speciesCandies: Map<Int, Int> = mapOf(1 to 3),
  val activeEvolutions: List<EvolutionTask> = emptyList(),
  val notifications: List<TrainerNotification> = emptyList(),
  val pendingEvolutionRevealDex: Int? = null,
  val lastTapReactionAtMillis: Long = 0L,
  val lastTapCount: Int = 0,
  val weather: WeatherSnapshot = WeatherSnapshot(),
  val inventory: TrainerInventory = TrainerInventory(),
  val quests: TrainerQuestProgress = TrainerQuestProgress(),
  val razzBoostActive: Boolean = false,
)
