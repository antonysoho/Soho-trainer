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
enum class CreatureRarity(val label: String, val colorHex: Long, val xpReward: Int, val minRecommendedHours: Float) {
  COMMON("Обычный", 0xFF9A9CA2L, 25, 0f),
  UNCOMMON("Необычный", 0xFF4ADE80L, 45, 0.5f),
  RARE("Редкий", 0xFF38BDF8L, 90, 1.0f),
  EPIC("Эпический", 0xFFC084FCL, 150, 2.0f),
  LEGENDARY("Легендарный", 0xFFFBBF24L, 260, 3.0f),
}

/**
 * High-contrast backgrounds tuned so small circular widgets clearly separate the Pokémon sprite.
 */
@Serializable
enum class HabitatTheme(
  val label: String,
  val bgTopHex: Long,
  val bgBottomHex: Long,
  val centerGlowHex: Long,
  val isLight: Boolean = false,
) {
  NOTHING_MATRIX("Матовый Сохо", 0xFF16171CL, 0xFF0A0B0EL, 0xFF282B34L, false),
  WARM_CREAM("Тёплый пергамент", 0xFFF4F0E6L, 0xFFE3DDD0L, 0xFFFFFFFFL, true),
  CYBER_NOIR("Ночной неон", 0xFF0E1424L, 0xFF070A14L, 0xFF1E2D4AL, false),
  POKEBALL_STUDIO("Студия Покебол", 0xFF251216L, 0xFF101116L, 0xFF3A1D24L, false),
  SAGE_MINIMAL("Шалфей Дзен", 0xFF1B2B24L, 0xFF0E1814L, 0xFF2B463AL, false),
  SAND_DUNE("Песчаный дзен", 0xFFEDE3CEL, 0xFFD9CBB0L, 0xFFF9F4E8L, true),
  ROYAL_PLUM("Вечерний индиго", 0xFF21172FL, 0xFF100B18L, 0xFF36254EL, false),
}

@Serializable
enum class PokemonHat(val label: String, val description: String) {
  NONE("Без шапки", "Естественный вид покемона"),
  TRAINER_CAP("Кепка тренера", "Классическая красно-белая кепка Канто"),
  CLOWN_HAT("Клоунский колпак", "Пёстрый колпак с помпоном"),
  HEADPHONES("Наушники Soho", "Студийные наушники с красной точкой"),
  SANTA_HAT("Новогодний колпак", "Зимний красный колпак с опушкой"),
  HARD_HAT("Строительная каска", "Ярко-жёлтая защитная каска"),
  BEANIE("Тёплая бини", "Уютная вязаная шапка для прохлады"),
  WIZARD_HAT("Шляпа мага ★", "Звёздная шляпа ночного охотника"),
  CROWN("Корона Лиги", "Золотая корона с рубином"),
}

@Serializable
enum class PokemonAura(val label: String, val description: String, val primaryHex: Long, val secondaryHex: Long) {
  NONE("Обычная", "Стандартное отображение без ауры", 0x00000000L, 0x00000000L),
  CHAMPION_GOLD("Золотая аура", "Сияющее золотое кольцо Чемпиона и звёздочки", 0xFFFBBF24L, 0xFFFEF08AL),
  SOHO_CRIMSON("Аура Сохо Crimson", "Пульсирующий красный контур в стиле Nothing", 0xFFD71921L, 0xFFFF6B73L),
  SHINY_PRISM("Призма Сияние", "Переливающиеся бирюзово-розовые искры", 0xFF22D3EEL, 0xFFF472B6L),
  INDIGO_PLASMA("Плазменный разряд", "Энергетическая фиолетовая аура эволюции", 0xFFA855F7L, 0xFF38BDF8L),
}

enum class ScreensaverMood(val label: String) {
  IDLE("Спокоен"),
  WALK("Гуляет"),
  BOUNCE("Прыгает"),
  SPIN("Кружится"),
  LOOK("Осматривается"),
  DANCE("Танцует ♪"),
  SLEEP("Спит Zzz"),
  LOVE("Счастлив ♥"),
  CRY("Разряжается"),
  CHARGE("Заряжается ⚡"),
  SHIVER("Мёрзнет ❄"),
  TAP_REACT("Рад касанию!"),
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
  val isMusicPlaying: Boolean,
  val screenOffMinutes: Long,
  val timePhase: DayTimePhase,
  val weather: WeatherSnapshot,
  val dominantMood: ScreensaverMood,
  val candidateMoods: List<ScreensaverMood>,
  val reasonText: String,
  val heartBoost: Boolean,
  val lowBatteryCry: Boolean,
  val isNightSleep: Boolean,
  val isColdWeather: Boolean,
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
  val specialAura: PokemonAura = PokemonAura.NONE,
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
data class AchievementDefinition(
  val id: String,
  val title: String,
  val description: String,
  val rewardSummary: String,
  val rewardHat: PokemonHat? = null,
  val rewardAura: PokemonAura? = null,
  val grantsSpecialVariantToken: Boolean = false,
  val target: Int,
)

@Serializable
data class PokeGameState(
  val trainerLevel: Int = 1,
  val trainerXp: Int = 0,
  val totalCaught: Int = 1,
  val screensaverDexNumber: Int = 1, // #001 Bulbasaur as starter!
  val wildSpawnDexNumber: Int? = null,
  val wildSpawnedAtMillis: Long = 0L,
  val nextSpawnAtMillis: Long = 0L,
  val habitatTheme: HabitatTheme = HabitatTheme.NOTHING_MATRIX,
  val equippedHat: PokemonHat = PokemonHat.NONE,
  val unlockedHats: Set<PokemonHat> = setOf(PokemonHat.NONE),
  val unlockedAuras: Set<PokemonAura> = setOf(PokemonAura.NONE),
  val pendingSpecialVariantTokens: Int = 0,
  val unlockedAchievementIds: Set<String> = emptySet(),
  val caughtEntries: Map<Int, CaughtPokemonEntry> =
    mapOf(1 to CaughtPokemonEntry(dexNumber = 1, caughtCount = 1)),
  val activeEvolutions: List<EvolutionTask> = emptyList(),
  val notifications: List<TrainerNotification> = emptyList(),
  val pendingEvolutionRevealDex: Int? = null,
  val lastTapReactionAtMillis: Long = 0L,
  val totalWidgetTaps: Int = 0,
  val musicDanceSeenCount: Int = 0,
  val weatherReactionSeenCount: Int = 0,
  val lastScreenOffAtMillis: Long = 0L,
  val currentScreenOffBonusMs: Long = 0L,
  val longestScreenOffMs: Long = 0L,
  val weather: WeatherSnapshot = WeatherSnapshot(),
)

@Serializable
data class PokeBackupEnvelope(
  val formatVersion: Int = 2,
  val exportedAtMillis: Long = System.currentTimeMillis(),
  val appName: String = "Soho pokemon",
  val state: PokeGameState,
)
