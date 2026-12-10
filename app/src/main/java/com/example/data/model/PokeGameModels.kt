package com.example.data.model

import kotlinx.serialization.Serializable

@Serializable
enum class AppLanguage(val code: String, val nativeName: String) {
  RU("ru", "Русский"),
  EN("en", "English"),
}

@Serializable
enum class PokemonType(val label: String, val labelEn: String, val colorHex: Long) {
  GRASS("Трава", "Grass", 0xFF78C850L),
  FIRE("Огонь", "Fire", 0xFFF08030L),
  WATER("Вода", "Water", 0xFF6890F0L),
  ELECTRIC("Электро", "Electric", 0xFFF8D030L),
  NORMAL("Нормал", "Normal", 0xFFA8A878L),
  POISON("Яд", "Poison", 0xFFA040A0L),
  FLYING("Полёт", "Flying", 0xFFA890F0L),
  BUG("Насек.", "Bug", 0xFFA8B820L),
  GROUND("Земля", "Ground", 0xFFE0C068L),
  ROCK("Камень", "Rock", 0xFFB8A038L),
  FIGHTING("Боевой", "Fighting", 0xFFC03028L),
  PSYCHIC("Пси", "Psychic", 0xFFF85888L),
  GHOST("Призрак", "Ghost", 0xFF705898L),
  ICE("Лёд", "Ice", 0xFF98D8D8L),
  DRAGON("Дракон", "Dragon", 0xFF7038F8L),
  FAIRY("Фея", "Fairy", 0xFFEE99ACL);

  fun localizedLabel(lang: AppLanguage): String = if (lang == AppLanguage.RU) label else labelEn
}

@Serializable
enum class CreatureRarity(
  val label: String,
  val labelEn: String,
  val colorHex: Long,
  val xpReward: Int,
  val minRecommendedHours: Float,
) {
  COMMON("Обычный", "Common", 0xFF9A9CA2L, 25, 0f),
  UNCOMMON("Необычный", "Uncommon", 0xFF4ADE80L, 45, 0.5f),
  RARE("Редкий", "Rare", 0xFF38BDF8L, 90, 1.0f),
  EPIC("Эпический", "Epic", 0xFFC084FCL, 150, 2.0f),
  LEGENDARY("Легендарный", "Legendary", 0xFFFBBF24L, 260, 3.0f);

  fun localizedLabel(lang: AppLanguage): String = if (lang == AppLanguage.RU) label else labelEn
}

/**
 * High-contrast backgrounds tuned so small circular widgets clearly separate the pixel companion.
 */
@Serializable
enum class HabitatTheme(
  val label: String,
  val labelEn: String,
  val bgTopHex: Long,
  val bgBottomHex: Long,
  val centerGlowHex: Long,
  val isLight: Boolean = false,
) {
  NOTHING_MATRIX("Матовый Сохо", "Matte Soho", 0xFF16171CL, 0xFF0A0B0EL, 0xFF282B34L, false),
  WARM_CREAM("Пергамент", "Parchment", 0xFFF4F0E6L, 0xFFE3DDD0L, 0xFFFFFFFFL, true),
  CYBER_NOIR("Ночной неон", "Night Neon", 0xFF0E1424L, 0xFF070A14L, 0xFF1E2D4AL, false),
  POKEBALL_STUDIO("Капсула Сохо", "Capsule Red", 0xFF251216L, 0xFF101116L, 0xFF3A1D24L, false),
  SAGE_MINIMAL("Шалфей Дзен", "Sage Zen", 0xFF1B2B24L, 0xFF0E1814L, 0xFF2B463AL, false),
  SAND_DUNE("Песок Дзен", "Sand Zen", 0xFFEDE3CEL, 0xFFD9CBB0L, 0xFFF9F4E8L, true),
  ROYAL_PLUM("Вечерний неон", "Royal Plum", 0xFF21172FL, 0xFF100B18L, 0xFF36254EL, false);

  fun localizedLabel(lang: AppLanguage): String = if (lang == AppLanguage.RU) label else labelEn
}

@Serializable
enum class PokemonHat(
  val label: String,
  val labelEn: String,
  val shortRu: String,
  val shortEn: String,
  val description: String,
  val descriptionEn: String,
) {
  NONE("Без шапки", "No Hat", "Снять", "None", "Естественный вид компаньона", "Natural look"),
  TRAINER_CAP("Кепка тренера", "Trainer Cap", "Кепка", "Cap", "Классическая красно-белая кепка", "Classic red & white trainer cap"),
  CLOWN_HAT("Клоунский колпак", "Jester Hat", "Колпак", "Jester", "Пёстрый колпак с помпонами", "Colorful pixel jester cap"),
  HEADPHONES("Наушники Soho", "Soho Phones", "Наушники", "Phones", "Студийные наушники с красной точкой", "Studio headphones with red accent"),
  SANTA_HAT("Зимний колпак", "Festive Cap", "Зима", "Winter", "Тёплый красный колпак с опушкой", "Warm festive red cap"),
  HARD_HAT("Строительная каска", "Hard Hat", "Каска", "Helmet", "Ярко-жёлтая защитная каска", "Bright yellow safety helmet"),
  BEANIE("Тёплая бини", "Knit Beanie", "Бини", "Beanie", "Уютная вязаная шапка для прохлады", "Cozy knit pixel beanie"),
  WIZARD_HAT("Шляпа мага ★", "Wizard Hat ★", "Мага", "Wizard", "Звёздная шляпа ночного охотника", "Starry midnight wizard hat"),
  BERET("Берет художника", "Studio Beret", "Берет", "Beret", "Творческий берет для тёплых дней", "Artistic pixel studio beret"),
  PARTY_HAT("Праздничный колпак", "Party Cone", "Колпак+", "Party", "Яркий конус с конфетти", "Festive striped party cone"),
  COWBOY_HAT("Ковбойская шляпа", "Cowboy Hat", "Ковбой", "Cowboy", "Широкополая шляпа следопыта", "Wide-brim frontier cowboy hat"),
  PIRATE_HAT("Пиратская треуголка", "Corsair Tricorne", "Пират", "Pirate", "Треуголка морского искателя", "Adventurer tricorne hat"),
  VIKING_HELM("Рогатый шлем", "Viking Helm", "Шлем", "Viking", "Железный шлем с пиксельными рогами", "Forged pixel helm with horns"),
  HALO("Ангельский нимб", "Pixel Halo", "Нимб", "Halo", "Сияющий парящий золотой нимб", "Floating golden pixel halo"),
  TOP_HAT("Цилиндр джентльмена", "Top Hat", "Цилиндр", "Top Hat", "Высокий строгий цилиндр Сохо", "Classic tall Soho top hat"),
  CROWN("Корона Лиги", "Trainer Crown", "Корона", "Crown", "Золотая корона чемпиона 99 уровня", "Golden Lv.99 champion crown");

  fun localizedLabel(lang: AppLanguage): String = if (lang == AppLanguage.RU) label else labelEn
  fun localizedShort(lang: AppLanguage): String = if (lang == AppLanguage.RU) shortRu else shortEn
  fun localizedDesc(lang: AppLanguage): String = if (lang == AppLanguage.RU) description else descriptionEn
}

@Serializable
enum class PokemonAura(
  val label: String,
  val labelEn: String,
  val description: String,
  val descriptionEn: String,
  val primaryHex: Long,
  val secondaryHex: Long,
) {
  NONE("Без ауры", "No Aura", "Снять особую ауру и дымку", "Remove special aura & mist", 0x00000000L, 0x00000000L),
  CHAMPION_GOLD("Золотая аура", "Champion Gold", "Мягкий золотистый дымок Чемпиона и искры", "Soft golden champion mist & sparks", 0xFFFBBF24L, 0xFFFEF08AL),
  SOHO_CRIMSON("Аура Сохо Crimson", "Soho Crimson", "Тонкий алый дымок в стиле Soho", "Subtle crimson studio mist", 0xFFD71921L, 0xFFFF6B73L),
  SHINY_PRISM("Призма Сияние", "Prism Spark", "Бирюзово-розовый призматический дымок", "Iridescent cyan-pink mist & sparks", 0xFF22D3EEL, 0xFFF472B6L),
  INDIGO_PLASMA("Плазменный разряд", "Plasma Surge", "Лёгкий фиолетовый плазменный дымок", "Wispy violet plasma mist", 0xFFA855F7L, 0xFF38BDF8L);

  fun localizedLabel(lang: AppLanguage): String = if (lang == AppLanguage.RU) label else labelEn
}

enum class ScreensaverMood(val label: String, val labelEn: String) {
  IDLE("Спокоен", "Calm"),
  WALK("Гуляет", "Strolling"),
  BOUNCE("Прыгает", "Bouncing"),
  SPIN("Кружится", "Spinning"),
  LOOK("Осматривается", "Looking"),
  DANCE("Танцует ♪", "Dancing ♪"),
  SLEEP("Спит Zzz", "Sleeping Zzz"),
  LOVE("Счастлив ♥", "Happy ♥"),
  CRY("Разряжается", "Low Battery"),
  CHARGE("Заряжается ⚡", "Charging ⚡"),
  SHIVER("Мёрзнет ❄", "Chilly ❄"),
  TAP_REACT("Рад касанию!", "Happy Tap!");

  fun localizedLabel(lang: AppLanguage): String = if (lang == AppLanguage.RU) label else labelEn
}

@Serializable
enum class WeatherCondition(val label: String, val labelEn: String, val badge: String) {
  CLEAR("Ясно", "Clear", "☀"),
  CLOUDY("Облачно", "Cloudy", "☁"),
  RAIN("Дождь", "Rain", "☂"),
  STORM("Гроза", "Storm", "⚡"),
  SNOW("Снег", "Snow", "❄"),
  FOG("Туман", "Fog", "≡");

  fun localizedLabel(lang: AppLanguage): String = if (lang == AppLanguage.RU) label else labelEn
}

enum class DayTimePhase(val label: String, val labelEn: String) {
  NIGHT("Ночь · 23:00–07:00", "Night · 23:00–07:00"),
  MORNING("Утро · 07:00–11:00", "Morning · 07:00–11:00"),
  DAY("День · 11:00–18:00", "Day · 11:00–18:00"),
  EVENING("Вечер · 18:00–23:00", "Evening · 18:00–23:00");

  fun localizedLabel(lang: AppLanguage): String = if (lang == AppLanguage.RU) label else labelEn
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

  fun displayName(lang: AppLanguage): String = if (lang == AppLanguage.RU) nameRu else nameEn
}

@Serializable
data class CaughtPokemonEntry(
  val dexNumber: Int,
  val caughtCount: Int = 1,
  val firstCaughtAtMillis: Long = System.currentTimeMillis(),
  val specialAura: PokemonAura = PokemonAura.NONE,
  val level: Int = 1,
  val xp: Int = 0,
  val screensaverActiveMs: Long = 0L,
  val tapCount: Int = 0,
  val reachedMaxLevelAtMillis: Long = 0L,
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
  val titleEn: String,
  val description: String,
  val descriptionEn: String,
  val rewardSummary: String,
  val rewardSummaryEn: String,
  val rewardHat: PokemonHat? = null,
  val rewardAura: PokemonAura? = null,
  val grantsSpecialVariantToken: Boolean = false,
  val xpBonus: Int = 60,
  val target: Int,
) {
  fun localizedTitle(lang: AppLanguage): String = if (lang == AppLanguage.RU) title else titleEn
  fun localizedDesc(lang: AppLanguage): String = if (lang == AppLanguage.RU) description else descriptionEn
  fun localizedReward(lang: AppLanguage): String = if (lang == AppLanguage.RU) rewardSummary else rewardSummaryEn
}

@Serializable
data class PokeGameState(
  val language: AppLanguage = AppLanguage.RU,
  val hasSelectedLanguage: Boolean = false,
  val trainerLevel: Int = 1,
  val trainerXp: Int = 0,
  val totalCaught: Int = 1,
  val screensaverDexNumber: Int = 1, // #001 starter companion
  val lastScreensaverXpSyncAtMillis: Long = 0L,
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
  val appName: String = "Soho trainer",
  val state: PokeGameState,
)
