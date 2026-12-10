package com.example.data.model

import java.util.Calendar
import java.util.UUID
import kotlin.random.Random

data class RarityOdds(
  val commonPct: Int,
  val uncommonPct: Int,
  val rarePct: Int,
  val epicPct: Int,
  val legendaryPct: Int,
)

data class PokemonLevelProgress(
  val level: Int,
  val xpInLevel: Int,
  val xpToNextLevel: Int,
  val totalXp: Long,
  val isMaxLevel: Boolean,
)

object PokeGameCatalog {

  // Fair random wild spawn window: between 45 minutes and 150 minutes
  const val MIN_SPAWN_INTERVAL_MS = 45L * 60L * 1000L
  const val MAX_SPAWN_INTERVAL_MS = 150L * 60L * 1000L
  const val TAP_REACTION_DURATION_MS = 5_000L

  // 24 real hours & Lv.50+ required for evolution (1 active at a time)
  const val EVOLUTION_DURATION_MS = 24L * 60L * 60L * 1000L
  const val EVOLUTION_MIN_LEVEL = 50

  // Pokémon Leveling (Lv.1 -> Lv.99 takes ~7 days on screensaver, accelerated by taps)
  const val MAX_POKEMON_LEVEL = 99
  const val POKEMON_XP_MS_PER_POINT = 6_000L // 10 XP per minute -> ~99,274 XP ≈ 6.89 days passive
  const val POKEMON_XP_PER_TAP = 20 // +20 XP per tap on companion

  private fun p(
    dex: Int,
    ru: String,
    en: String,
    type: PokemonType,
    rarity: CreatureRarity = CreatureRarity.COMMON,
  ) = Gen1Pokemon(dexNumber = dex, nameRu = ru, nameEn = en, type = type, rarity = rarity)

  // Accurate Gen-1 evolution graph
  private val evolutionLinks: Map<Int, List<Int>> =
    mapOf(
      1 to listOf(2), 2 to listOf(3),
      4 to listOf(5), 5 to listOf(6),
      7 to listOf(8), 8 to listOf(9),
      10 to listOf(11), 11 to listOf(12),
      13 to listOf(14), 14 to listOf(15),
      16 to listOf(17), 17 to listOf(18),
      19 to listOf(20),
      21 to listOf(22),
      23 to listOf(24),
      25 to listOf(26),
      27 to listOf(28),
      29 to listOf(30), 30 to listOf(31),
      32 to listOf(33), 33 to listOf(34),
      35 to listOf(36),
      37 to listOf(38),
      39 to listOf(40),
      41 to listOf(42),
      43 to listOf(44), 44 to listOf(45),
      46 to listOf(47),
      48 to listOf(49),
      50 to listOf(51),
      52 to listOf(53),
      54 to listOf(55),
      56 to listOf(57),
      58 to listOf(59),
      60 to listOf(61), 61 to listOf(62),
      63 to listOf(64), 64 to listOf(65),
      66 to listOf(67), 67 to listOf(68),
      69 to listOf(70), 70 to listOf(71),
      72 to listOf(73),
      74 to listOf(75), 75 to listOf(76),
      77 to listOf(78),
      79 to listOf(80),
      81 to listOf(82),
      84 to listOf(85),
      86 to listOf(87),
      88 to listOf(89),
      90 to listOf(91),
      92 to listOf(93), 93 to listOf(94),
      96 to listOf(97),
      98 to listOf(99),
      100 to listOf(101),
      102 to listOf(103),
      104 to listOf(105),
      109 to listOf(110),
      111 to listOf(112),
      116 to listOf(117),
      118 to listOf(119),
      120 to listOf(121),
      129 to listOf(130),
      133 to listOf(134, 135, 136),
      138 to listOf(139),
      140 to listOf(141),
      147 to listOf(148), 148 to listOf(149),
    )

  private val preEvolutionOf: Map<Int, Int> =
    buildMap {
      evolutionLinks.forEach { (from, tos) ->
        tos.forEach { to -> put(to, from) }
      }
    }

  private val rawList: List<Gen1Pokemon> =
    listOf(
      p(1, "Бульбазавр", "Bulbasaur", PokemonType.GRASS, CreatureRarity.UNCOMMON),
      p(2, "Ивизавр", "Ivysaur", PokemonType.GRASS, CreatureRarity.RARE),
      p(3, "Венузавр", "Venusaur", PokemonType.GRASS, CreatureRarity.EPIC),
      p(4, "Чармандер", "Charmander", PokemonType.FIRE, CreatureRarity.UNCOMMON),
      p(5, "Чармелеон", "Charmeleon", PokemonType.FIRE, CreatureRarity.RARE),
      p(6, "Чаризард", "Charizard", PokemonType.FIRE, CreatureRarity.EPIC),
      p(7, "Сквиртл", "Squirtle", PokemonType.WATER, CreatureRarity.UNCOMMON),
      p(8, "Вартортл", "Wartortle", PokemonType.WATER, CreatureRarity.RARE),
      p(9, "Бластойз", "Blastoise", PokemonType.WATER, CreatureRarity.EPIC),
      p(10, "Катерпи", "Caterpie", PokemonType.BUG),
      p(11, "Метапод", "Metapod", PokemonType.BUG),
      p(12, "Баттерфри", "Butterfree", PokemonType.BUG, CreatureRarity.UNCOMMON),
      p(13, "Видл", "Weedle", PokemonType.BUG),
      p(14, "Какуна", "Kakuna", PokemonType.BUG),
      p(15, "Бидрилл", "Beedrill", PokemonType.BUG, CreatureRarity.UNCOMMON),
      p(16, "Пиджи", "Pidgey", PokemonType.FLYING),
      p(17, "Пиджеотто", "Pidgeotto", PokemonType.FLYING, CreatureRarity.UNCOMMON),
      p(18, "Пиджеот", "Pidgeot", PokemonType.FLYING, CreatureRarity.RARE),
      p(19, "Раттата", "Rattata", PokemonType.NORMAL),
      p(20, "Ратикейт", "Raticate", PokemonType.NORMAL, CreatureRarity.UNCOMMON),
      p(21, "Спироу", "Spearow", PokemonType.FLYING),
      p(22, "Фироу", "Fearow", PokemonType.FLYING, CreatureRarity.UNCOMMON),
      p(23, "Эканс", "Ekans", PokemonType.POISON),
      p(24, "Арбок", "Arbok", PokemonType.POISON, CreatureRarity.UNCOMMON),
      p(25, "Пикачу", "Pikachu", PokemonType.ELECTRIC, CreatureRarity.UNCOMMON),
      p(26, "Райчу", "Raichu", PokemonType.ELECTRIC, CreatureRarity.RARE),
      p(27, "Сэндшрю", "Sandshrew", PokemonType.GROUND),
      p(28, "Сэндслэш", "Sandslash", PokemonType.GROUND, CreatureRarity.UNCOMMON),
      p(29, "Нидоран♀", "Nidoran♀", PokemonType.POISON),
      p(30, "Нидорина", "Nidorina", PokemonType.POISON, CreatureRarity.UNCOMMON),
      p(31, "Нидоквин", "Nidoqueen", PokemonType.POISON, CreatureRarity.RARE),
      p(32, "Нидоран♂", "Nidoran♂", PokemonType.POISON),
      p(33, "Нидорино", "Nidorino", PokemonType.POISON, CreatureRarity.UNCOMMON),
      p(34, "Нидокинг", "Nidoking", PokemonType.POISON, CreatureRarity.RARE),
      p(35, "Клефейри", "Clefairy", PokemonType.FAIRY, CreatureRarity.UNCOMMON),
      p(36, "Клефейбл", "Clefable", PokemonType.FAIRY, CreatureRarity.RARE),
      p(37, "Вульпикс", "Vulpix", PokemonType.FIRE, CreatureRarity.UNCOMMON),
      p(38, "Найнтейлс", "Ninetales", PokemonType.FIRE, CreatureRarity.RARE),
      p(39, "Джигглипафф", "Jigglypuff", PokemonType.FAIRY, CreatureRarity.UNCOMMON),
      p(40, "Вигглитафф", "Wigglytuff", PokemonType.FAIRY, CreatureRarity.RARE),
      p(41, "Зубат", "Zubat", PokemonType.POISON),
      p(42, "Голбат", "Golbat", PokemonType.POISON, CreatureRarity.UNCOMMON),
      p(43, "Оддиш", "Oddish", PokemonType.GRASS),
      p(44, "Глум", "Gloom", PokemonType.GRASS, CreatureRarity.UNCOMMON),
      p(45, "Вайлплум", "Vileplume", PokemonType.GRASS, CreatureRarity.RARE),
      p(46, "Парас", "Paras", PokemonType.BUG),
      p(47, "Парасект", "Parasect", PokemonType.BUG, CreatureRarity.UNCOMMON),
      p(48, "Венонат", "Venonat", PokemonType.BUG),
      p(49, "Веномот", "Venomoth", PokemonType.BUG, CreatureRarity.UNCOMMON),
      p(50, "Диглетт", "Diglett", PokemonType.GROUND),
      p(51, "Дагтрио", "Dugtrio", PokemonType.GROUND, CreatureRarity.UNCOMMON),
      p(52, "Мяут", "Meowth", PokemonType.NORMAL),
      p(53, "Персиан", "Persian", PokemonType.NORMAL, CreatureRarity.UNCOMMON),
      p(54, "Псидак", "Psyduck", PokemonType.WATER, CreatureRarity.UNCOMMON),
      p(55, "Голдак", "Golduck", PokemonType.WATER, CreatureRarity.RARE),
      p(56, "Манки", "Mankey", PokemonType.FIGHTING),
      p(57, "Праймейп", "Primeape", PokemonType.FIGHTING, CreatureRarity.UNCOMMON),
      p(58, "Гроулит", "Growlithe", PokemonType.FIRE, CreatureRarity.UNCOMMON),
      p(59, "Арканайн", "Arcanine", PokemonType.FIRE, CreatureRarity.EPIC),
      p(60, "Поливаг", "Poliwag", PokemonType.WATER),
      p(61, "Поливирл", "Poliwhirl", PokemonType.WATER, CreatureRarity.UNCOMMON),
      p(62, "Поливрат", "Poliwrath", PokemonType.WATER, CreatureRarity.RARE),
      p(63, "Абра", "Abra", PokemonType.PSYCHIC, CreatureRarity.UNCOMMON),
      p(64, "Кадабра", "Kadabra", PokemonType.PSYCHIC, CreatureRarity.RARE),
      p(65, "Алаказам", "Alakazam", PokemonType.PSYCHIC, CreatureRarity.EPIC),
      p(66, "Мачоп", "Machop", PokemonType.FIGHTING, CreatureRarity.UNCOMMON),
      p(67, "Мачок", "Machoke", PokemonType.FIGHTING, CreatureRarity.RARE),
      p(68, "Мачамп", "Machamp", PokemonType.FIGHTING, CreatureRarity.EPIC),
      p(69, "Беллспраут", "Bellsprout", PokemonType.GRASS),
      p(70, "Випинбелл", "Weepinbell", PokemonType.GRASS, CreatureRarity.UNCOMMON),
      p(71, "Виктрибелл", "Victreebel", PokemonType.GRASS, CreatureRarity.RARE),
      p(72, "Тентакул", "Tentacool", PokemonType.WATER),
      p(73, "Тентакруэль", "Tentacruel", PokemonType.WATER, CreatureRarity.RARE),
      p(74, "Джеодуд", "Geodude", PokemonType.ROCK),
      p(75, "Гравелер", "Graveler", PokemonType.ROCK, CreatureRarity.UNCOMMON),
      p(76, "Голем", "Golem", PokemonType.ROCK, CreatureRarity.EPIC),
      p(77, "Понита", "Ponyta", PokemonType.FIRE, CreatureRarity.UNCOMMON),
      p(78, "Рапидаш", "Rapidash", PokemonType.FIRE, CreatureRarity.RARE),
      p(79, "Слоупок", "Slowpoke", PokemonType.WATER),
      p(80, "Слоубро", "Slowbro", PokemonType.WATER, CreatureRarity.RARE),
      p(81, "Магнемайт", "Magnemite", PokemonType.ELECTRIC, CreatureRarity.UNCOMMON),
      p(82, "Магнетон", "Magneton", PokemonType.ELECTRIC, CreatureRarity.RARE),
      p(83, "Фарфетчд", "Farfetch'd", PokemonType.FLYING, CreatureRarity.RARE),
      p(84, "Додуо", "Doduo", PokemonType.NORMAL, CreatureRarity.UNCOMMON),
      p(85, "Додрио", "Dodrio", PokemonType.NORMAL, CreatureRarity.RARE),
      p(86, "Сил", "Seel", PokemonType.WATER, CreatureRarity.UNCOMMON),
      p(87, "Дьюгонг", "Dewgong", PokemonType.ICE, CreatureRarity.RARE),
      p(88, "Граймер", "Grimer", PokemonType.POISON, CreatureRarity.UNCOMMON),
      p(89, "Мак", "Muk", PokemonType.POISON, CreatureRarity.RARE),
      p(90, "Шеллдер", "Shellder", PokemonType.WATER),
      p(91, "Клойстер", "Cloyster", PokemonType.ICE, CreatureRarity.RARE),
      p(92, "Гастли", "Gastly", PokemonType.GHOST, CreatureRarity.UNCOMMON),
      p(93, "Хантер", "Haunter", PokemonType.GHOST, CreatureRarity.RARE),
      p(94, "Генгар", "Gengar", PokemonType.GHOST, CreatureRarity.EPIC),
      p(95, "Оникс", "Onix", PokemonType.ROCK, CreatureRarity.RARE),
      p(96, "Дроузи", "Drowzee", PokemonType.PSYCHIC),
      p(97, "Гипно", "Hypno", PokemonType.PSYCHIC, CreatureRarity.RARE),
      p(98, "Крабби", "Krabby", PokemonType.WATER),
      p(99, "Кинглер", "Kingler", PokemonType.WATER, CreatureRarity.UNCOMMON),
      p(100, "Волторб", "Voltorb", PokemonType.ELECTRIC),
      p(101, "Электрод", "Electrode", PokemonType.ELECTRIC, CreatureRarity.RARE),
      p(102, "Экзегкьют", "Exeggcute", PokemonType.GRASS, CreatureRarity.UNCOMMON),
      p(103, "Экзегкьютор", "Exeggutor", PokemonType.GRASS, CreatureRarity.RARE),
      p(104, "Кьюбон", "Cubone", PokemonType.GROUND, CreatureRarity.UNCOMMON),
      p(105, "Маровак", "Marowak", PokemonType.GROUND, CreatureRarity.RARE),
      p(106, "Хитмонли", "Hitmonlee", PokemonType.FIGHTING, CreatureRarity.EPIC),
      p(107, "Хитмончан", "Hitmonchan", PokemonType.FIGHTING, CreatureRarity.EPIC),
      p(108, "Ликитунг", "Lickitung", PokemonType.NORMAL, CreatureRarity.RARE),
      p(109, "Коффинг", "Koffing", PokemonType.POISON),
      p(110, "Визинг", "Weezing", PokemonType.POISON, CreatureRarity.RARE),
      p(111, "Райхорн", "Rhyhorn", PokemonType.GROUND, CreatureRarity.UNCOMMON),
      p(112, "Райдон", "Rhydon", PokemonType.GROUND, CreatureRarity.RARE),
      p(113, "Ченси", "Chansey", PokemonType.NORMAL, CreatureRarity.RARE),
      p(114, "Тангела", "Tangela", PokemonType.GRASS, CreatureRarity.UNCOMMON),
      p(115, "Кангасхан", "Kangaskhan", PokemonType.NORMAL, CreatureRarity.RARE),
      p(116, "Хорси", "Horsea", PokemonType.WATER),
      p(117, "Сидра", "Seadra", PokemonType.WATER, CreatureRarity.RARE),
      p(118, "Голдин", "Goldeen", PokemonType.WATER),
      p(119, "Сикинг", "Seaking", PokemonType.WATER, CreatureRarity.UNCOMMON),
      p(120, "Старью", "Staryu", PokemonType.WATER),
      p(121, "Старми", "Starmie", PokemonType.WATER, CreatureRarity.RARE),
      p(122, "Мистер Майм", "Mr. Mime", PokemonType.PSYCHIC, CreatureRarity.RARE),
      p(123, "Сайтер", "Scyther", PokemonType.BUG, CreatureRarity.RARE),
      p(124, "Джинкс", "Jynx", PokemonType.ICE, CreatureRarity.RARE),
      p(125, "Электабазз", "Electabuzz", PokemonType.ELECTRIC, CreatureRarity.EPIC),
      p(126, "Магмар", "Magmar", PokemonType.FIRE, CreatureRarity.EPIC),
      p(127, "Пинсир", "Pinsir", PokemonType.BUG, CreatureRarity.RARE),
      p(128, "Таурос", "Tauros", PokemonType.NORMAL, CreatureRarity.UNCOMMON),
      p(129, "Мэджикарп", "Magikarp", PokemonType.WATER),
      p(130, "Гярадос", "Gyarados", PokemonType.WATER, CreatureRarity.EPIC),
      p(131, "Лапрас", "Lapras", PokemonType.ICE, CreatureRarity.EPIC),
      p(132, "Дитто", "Ditto", PokemonType.NORMAL, CreatureRarity.RARE),
      p(133, "Иви", "Eevee", PokemonType.NORMAL, CreatureRarity.UNCOMMON),
      p(134, "Вапореон", "Vaporeon", PokemonType.WATER, CreatureRarity.EPIC),
      p(135, "Джолтеон", "Jolteon", PokemonType.ELECTRIC, CreatureRarity.EPIC),
      p(136, "Флареон", "Flareon", PokemonType.FIRE, CreatureRarity.EPIC),
      p(137, "Поригон", "Porygon", PokemonType.NORMAL, CreatureRarity.EPIC),
      p(138, "Оманайт", "Omanyte", PokemonType.ROCK, CreatureRarity.EPIC),
      p(139, "Омастар", "Omastar", PokemonType.ROCK, CreatureRarity.EPIC),
      p(140, "Кабуто", "Kabuto", PokemonType.ROCK, CreatureRarity.EPIC),
      p(141, "Кабутопс", "Kabutops", PokemonType.ROCK, CreatureRarity.EPIC),
      p(142, "Аэродактиль", "Aerodactyl", PokemonType.ROCK, CreatureRarity.EPIC),
      p(143, "Снорлакс", "Snorlax", PokemonType.NORMAL, CreatureRarity.EPIC),
      p(144, "Артикуно", "Articuno", PokemonType.ICE, CreatureRarity.LEGENDARY),
      p(145, "Запдос", "Zapdos", PokemonType.ELECTRIC, CreatureRarity.LEGENDARY),
      p(146, "Молтрес", "Moltres", PokemonType.FIRE, CreatureRarity.LEGENDARY),
      p(147, "Дратини", "Dratini", PokemonType.DRAGON, CreatureRarity.EPIC),
      p(148, "Драгонейр", "Dragonair", PokemonType.DRAGON, CreatureRarity.EPIC),
      p(149, "Драгонайт", "Dragonite", PokemonType.DRAGON, CreatureRarity.EPIC),
      p(150, "Мьюту", "Mewtwo", PokemonType.PSYCHIC, CreatureRarity.LEGENDARY),
      p(151, "Мью", "Mew", PokemonType.PSYCHIC, CreatureRarity.LEGENDARY),
    )

  val gen1List: List<Gen1Pokemon> =
    rawList.map { base ->
      val prev = preEvolutionOf[base.dexNumber]
      val prevPrev = prev?.let { preEvolutionOf[it] }
      val stage =
        when {
          prevPrev != null -> 3
          prev != null -> 2
          else -> 1
        }
      base.copy(
        evolutionStage = stage,
        evolvesFromDex = prev,
        evolvesToDexes = evolutionLinks[base.dexNumber].orEmpty(),
      )
    }

  private val byDex = gen1List.associateBy { it.dexNumber }

  // Stage-1 / base-form Pokémon ONLY can appear in the wild!
  val wildSpawnableList: List<Gen1Pokemon> = gen1List.filter { it.canCatchWild }

  val achievementsCatalog: List<AchievementDefinition> =
    listOf(
      AchievementDefinition(
        id = "ach_first_catch",
        title = "Первое дикое существо",
        titleEn = "First Wild Encounter",
        description = "Поймайте 1 дикое существо на круглом виджете",
        descriptionEn = "Catch 1 wild creature from the circular widget",
        rewardSummary = "Шапка: Кепка тренера · +50 XP",
        rewardSummaryEn = "Hat: Trainer Cap · +50 XP",
        rewardHat = PokemonHat.TRAINER_CAP,
        xpBonus = 50,
        target = 1,
      ),
      AchievementDefinition(
        id = "ach_widget_tap",
        title = "Живой контакт",
        titleEn = "Playful Bond",
        description = "Нажмите на круглый виджет 5 раз для реакции напарника",
        descriptionEn = "Tap the circular widget 5 times to cheer up your partner",
        rewardSummary = "Шапка: Клоунский колпак · +45 XP",
        rewardSummaryEn = "Hat: Jester Hat · +45 XP",
        rewardHat = PokemonHat.CLOWN_HAT,
        xpBonus = 45,
        target = 5,
      ),
      AchievementDefinition(
        id = "ach_tap_50",
        title = "Дружба в касаниях",
        titleEn = "Best Friends",
        description = "Поприветствуйте напарника на виджете 50 раз",
        descriptionEn = "Tap your companion widget 50 times",
        rewardSummary = "Шапка: Берет художника + Токен Особой Версии · +120 XP",
        rewardSummaryEn = "Hat: Studio Beret + Special Variant Token · +120 XP",
        rewardHat = PokemonHat.BERET,
        grantsSpecialVariantToken = true,
        xpBonus = 120,
        target = 50,
      ),
      AchievementDefinition(
        id = "ach_tap_250",
        title = "Верный ритм",
        titleEn = "Loyal Companion",
        description = "Наберите 250 нажатий на круглое окно напарника",
        descriptionEn = "Reach 250 taps on your circular companion widget",
        rewardSummary = "Аура Сохо Crimson · +220 XP",
        rewardSummaryEn = "Soho Crimson Aura · +220 XP",
        rewardAura = PokemonAura.SOHO_CRIMSON,
        xpBonus = 220,
        target = 250,
      ),
      AchievementDefinition(
        id = "ach_music_dance",
        title = "Меломан Сохо",
        titleEn = "Soho Beat Lover",
        description = "Включите музыку на телефоне и посмотрите танец компаньона с нотами",
        descriptionEn = "Play music on your phone and watch your partner dance to the beat",
        rewardSummary = "Шапка: Наушники Soho · +55 XP",
        rewardSummaryEn = "Hat: Soho Phones · +55 XP",
        rewardHat = PokemonHat.HEADPHONES,
        xpBonus = 55,
        target = 1,
      ),
      AchievementDefinition(
        id = "ach_music_15",
        title = "Танцпол Сохо",
        titleEn = "Soho Dancefloor",
        description = "Запустите музыкальный ритм для напарника 15 раз",
        descriptionEn = "Trigger music dance mode 15 times",
        rewardSummary = "+140 XP тренера",
        rewardSummaryEn = "+140 Trainer XP",
        xpBonus = 140,
        target = 15,
      ),
      AchievementDefinition(
        id = "ach_weather_cozy",
        title = "Хранитель погоды",
        titleEn = "Weather Watcher",
        description = "Ощутите перемену погоды или ночного режима вместе с компаньоном",
        descriptionEn = "Experience live weather or night sleep mode with your partner",
        rewardSummary = "Шапка: Тёплая бини · +45 XP",
        rewardSummaryEn = "Hat: Knit Beanie · +45 XP",
        rewardHat = PokemonHat.BEANIE,
        xpBonus = 45,
        target = 1,
      ),
      AchievementDefinition(
        id = "ach_starter_trio",
        title = "Стартовое трио",
        titleEn = "Starter Trio",
        description = "Соберите Бульбазавра (#001), Чармандера (#004) и Сквиртла (#007)",
        descriptionEn = "Collect Bulbasaur (#001), Charmander (#004), and Squirtle (#007)",
        rewardSummary = "Шапка: Праздничный колпак + Токен · +160 XP",
        rewardSummaryEn = "Hat: Party Cone + Special Token · +160 XP",
        rewardHat = PokemonHat.PARTY_HAT,
        grantsSpecialVariantToken = true,
        xpBonus = 160,
        target = 3,
      ),
      AchievementDefinition(
        id = "ach_types_6",
        title = "Исследователь стихий",
        titleEn = "Element Explorer",
        description = "Откройте существ 6 различных стихий (типов)",
        descriptionEn = "Unlock creatures across 6 different elemental types",
        rewardSummary = "Шапка: Пиратская треуголка · +140 XP",
        rewardSummaryEn = "Hat: Corsair Tricorne · +140 XP",
        rewardHat = PokemonHat.PIRATE_HAT,
        xpBonus = 140,
        target = 6,
      ),
      AchievementDefinition(
        id = "ach_types_12",
        title = "Хранитель стихий",
        titleEn = "Elemental Master",
        description = "Откройте существ 12 различных стихий в Бестиарии",
        descriptionEn = "Unlock creatures across 12 different elemental types",
        rewardSummary = "Аура Плазма + Токен Особой Версии · +240 XP",
        rewardSummaryEn = "Plasma Surge Aura + Special Variant Token · +240 XP",
        rewardAura = PokemonAura.INDIGO_PLASMA,
        grantsSpecialVariantToken = true,
        xpBonus = 240,
        target = 12,
      ),
      AchievementDefinition(
        id = "ach_kanto_10_base",
        title = "10 базовых форм",
        titleEn = "10 Base Forms",
        description = "Откройте 10 базовых (1-й стадии) существ из начала пути",
        descriptionEn = "Unlock 10 Stage-1 base creatures in your collection",
        rewardSummary = "Особая версия на выбор + Золотая и Crimson ауры · +100 XP",
        rewardSummaryEn = "Special Variant Token + Gold & Crimson Auras · +100 XP",
        rewardAura = PokemonAura.CHAMPION_GOLD,
        grantsSpecialVariantToken = true,
        xpBonus = 100,
        target = 10,
      ),
      AchievementDefinition(
        id = "ach_catch_total_25",
        title = "Опытный ловец",
        titleEn = "Seasoned Catcher",
        description = "Совершите 25 поимок диких существ (включая копии)",
        descriptionEn = "Complete 25 wild catches (duplicates included)",
        rewardSummary = "Шапка: Ковбойская шляпа + Токен · +150 XP",
        rewardSummaryEn = "Hat: Cowboy Hat + Special Token · +150 XP",
        rewardHat = PokemonHat.COWBOY_HAT,
        grantsSpecialVariantToken = true,
        xpBonus = 150,
        target = 25,
      ),
      AchievementDefinition(
        id = "ach_first_evo",
        title = "Алхимия 24 часов",
        titleEn = "24-Hour Alchemy",
        description = "Завершите первую 24-часовую эволюцию",
        descriptionEn = "Complete your first 24-hour real-time evolution",
        rewardSummary = "Шапка: Каска + Аура Плазменный разряд · +120 XP",
        rewardSummaryEn = "Hat: Hard Hat + Plasma Surge Aura · +120 XP",
        rewardHat = PokemonHat.HARD_HAT,
        rewardAura = PokemonAura.INDIGO_PLASMA,
        xpBonus = 120,
        target = 1,
      ),
      AchievementDefinition(
        id = "ach_evo_5",
        title = "Мастер метаморфоз",
        titleEn = "Evolution Master",
        description = "Откройте 5 эволюционировавших форм (2-й или 3-й стадии)",
        descriptionEn = "Unlock 5 evolved Stage 2 or Stage 3 forms",
        rewardSummary = "Шапка: Рогатый шлем + Токен · +200 XP",
        rewardSummaryEn = "Hat: Viking Helm + Special Token · +200 XP",
        rewardHat = PokemonHat.VIKING_HELM,
        grantsSpecialVariantToken = true,
        xpBonus = 200,
        target = 5,
      ),
      AchievementDefinition(
        id = "ach_eevee_trio",
        title = "Трио эволюций Иви",
        titleEn = "Eevee Eons Trio",
        description = "Эволюционируйте Иви во все 3 ветки: Вапореон, Джолтеон, Флареон",
        descriptionEn = "Evolve Eevee into Vaporeon, Jolteon, and Flareon",
        rewardSummary = "Аура: Призма Сияние · +300 XP",
        rewardSummaryEn = "Aura: Prism Spark · +300 XP",
        rewardAura = PokemonAura.SHINY_PRISM,
        xpBonus = 300,
        target = 3,
      ),
      AchievementDefinition(
        id = "ach_screen_off_1h",
        title = "Цифровой детокс",
        titleEn = "Digital Detox",
        description = "Не включайте экран 60+ минут подряд, приманив редкое существо",
        descriptionEn = "Leave your screen off for 60+ minutes straight to attract a rare tier",
        rewardSummary = "Шапка: Шляпа мага ★ · +120 XP",
        rewardSummaryEn = "Hat: Wizard Hat ★ · +120 XP",
        rewardHat = PokemonHat.WIZARD_HAT,
        xpBonus = 120,
        target = 60,
      ),
      AchievementDefinition(
        id = "ach_screen_off_3h",
        title = "Дзен без экрана",
        titleEn = "Deep Zen Focus",
        description = "Отложите телефон с выключенным экраном на 180+ минут подряд",
        descriptionEn = "Leave your phone untouched with screen off for 180+ minutes",
        rewardSummary = "Шапка: Ангельский нимб + Токен · +280 XP",
        rewardSummaryEn = "Hat: Pixel Halo + Special Token · +280 XP",
        rewardHat = PokemonHat.HALO,
        grantsSpecialVariantToken = true,
        xpBonus = 280,
        target = 180,
      ),
      AchievementDefinition(
        id = "ach_collect_20",
        title = "Опытный исследователь",
        titleEn = "Seasoned Explorer",
        description = "Соберите 20 уникальных существ в Бестиарии",
        descriptionEn = "Collect 20 unique creatures in the Bestiary",
        rewardSummary = "Шапка: Зимний колпак · +180 XP",
        rewardSummaryEn = "Hat: Festive Cap · +180 XP",
        rewardHat = PokemonHat.SANTA_HAT,
        xpBonus = 180,
        target = 20,
      ),
      AchievementDefinition(
        id = "ach_collect_35",
        title = "Мастер Бестиария",
        titleEn = "Bestiary Master",
        description = "Соберите 35 уникальных существ (включая эволюции)",
        descriptionEn = "Collect 35 unique creatures (including evolutions)",
        rewardSummary = "Аура: Призма Сияние + Особая версия! · +250 XP",
        rewardSummaryEn = "Aura: Prism Spark + Special Variant! · +250 XP",
        rewardAura = PokemonAura.SHINY_PRISM,
        grantsSpecialVariantToken = true,
        xpBonus = 250,
        target = 35,
      ),
      AchievementDefinition(
        id = "ach_collect_75",
        title = "Половина Бестиария",
        titleEn = "Halfway Legend",
        description = "Соберите 75 уникальных существ в своей коллекции",
        descriptionEn = "Collect 75 unique creatures in your Bestiary",
        rewardSummary = "Шапка: Цилиндр + Золотая аура + Токен · +400 XP",
        rewardSummaryEn = "Hat: Top Hat + Champion Gold Aura + Token · +400 XP",
        rewardHat = PokemonHat.TOP_HAT,
        rewardAura = PokemonAura.CHAMPION_GOLD,
        grantsSpecialVariantToken = true,
        xpBonus = 400,
        target = 75,
      ),
      AchievementDefinition(
        id = "ach_rare_hunt",
        title = "Охотник на легенд",
        titleEn = "Legend Seeker",
        description = "Поймайте Эпическое или Легендарное существо",
        descriptionEn = "Catch an Epic or Legendary creature",
        rewardSummary = "Токен Особой Версии · +250 XP",
        rewardSummaryEn = "Special Variant Token · +250 XP",
        grantsSpecialVariantToken = true,
        xpBonus = 250,
        target = 1,
      ),
      AchievementDefinition(
        id = "ach_max_level_99",
        title = "Легенда 99 уровня",
        titleEn = "Level 99 Legend",
        description = "Прокачайте компаньона до 99 уровня (время на скринсейвере и тапы)",
        descriptionEn = "Level any partner up to Lv.99 (screensaver time + widget taps)",
        rewardSummary = "Шапка: Корона Лиги + Особая версия Lv.99! · +500 XP",
        rewardSummaryEn = "Hat: Trainer Crown + Lv.99 Special Variant! · +500 XP",
        rewardHat = PokemonHat.CROWN,
        rewardAura = PokemonAura.CHAMPION_GOLD,
        grantsSpecialVariantToken = false,
        xpBonus = 500,
        target = MAX_POKEMON_LEVEL,
      ),
      AchievementDefinition(
        id = "ach_collect_151",
        title = "Абсолютный чемпион",
        titleEn = "Complete 151 Bestiary",
        description = "Соберите всю коллекцию из 151 уникального существа!",
        descriptionEn = "Collect all 151 unique creatures in the Bestiary!",
        rewardSummary = "Корона Лиги + Особая версия · +1000 XP",
        rewardSummaryEn = "Trainer Crown + Special Variant Token · +1000 XP",
        rewardHat = PokemonHat.CROWN,
        grantsSpecialVariantToken = true,
        xpBonus = 1000,
        target = 151,
      ),
    )

  fun findByDex(dexNumber: Int): Gen1Pokemon = byDex[dexNumber] ?: byDex.getValue(1)

  fun familyRootDex(dexNumber: Int): Int {
    var cur = dexNumber
    while (true) {
      val prev = preEvolutionOf[cur] ?: return cur
      cur = prev
    }
  }

  fun evolutionFamilyChain(dexNumber: Int): List<Gen1Pokemon> {
    val root = familyRootDex(dexNumber)
    val result = mutableListOf<Gen1Pokemon>()
    val queue = ArrayDeque<Int>()
    queue.add(root)
    while (queue.isNotEmpty()) {
      val d = queue.removeFirst()
      val poke = findByDex(d)
      result.add(poke)
      poke.evolvesToDexes.forEach { queue.add(it) }
    }
    return result
  }

  fun xpForNextLevel(level: Int): Int = 100 + (level - 1) * 75

  fun computeNextRandomSpawnTime(nowMillis: Long): Long {
    val delayMs = Random.nextLong(MIN_SPAWN_INTERVAL_MS, MAX_SPAWN_INTERVAL_MS + 1L)
    return nowMillis + delayMs
  }

  /**
   * The longer the phone screen stays off untouched, the higher the rarity tier odds!
   */
  fun rarityOddsForScreenOffMinutes(screenOffMinutes: Long): RarityOdds =
    when {
      screenOffMinutes >= 180L -> RarityOdds(commonPct = 5, uncommonPct = 15, rarePct = 30, epicPct = 32, legendaryPct = 18)
      screenOffMinutes >= 120L -> RarityOdds(commonPct = 12, uncommonPct = 24, rarePct = 32, epicPct = 24, legendaryPct = 8)
      screenOffMinutes >= 60L -> RarityOdds(commonPct = 25, uncommonPct = 35, rarePct = 26, epicPct = 12, legendaryPct = 2)
      screenOffMinutes >= 30L -> RarityOdds(commonPct = 46, uncommonPct = 38, rarePct = 13, epicPct = 3, legendaryPct = 0)
      else -> RarityOdds(commonPct = 72, uncommonPct = 24, rarePct = 4, epicPct = 0, legendaryPct = 0)
    }

  fun achievementProgress(state: PokeGameState, ach: AchievementDefinition): Int {
    val caughtList = state.caughtEntries.keys.map { findByDex(it) }
    val baseCaughtCount = caughtList.count { it.evolutionStage == 1 }
    val evolvedCount = caughtList.count { it.evolutionStage >= 2 }
    val distinctTypesCount = caughtList.map { it.type }.distinct().size
    val starterTrioCount = listOf(1, 4, 7).count { state.caughtEntries.containsKey(it) }
    val eeveeTrioCount = listOf(134, 135, 136).count { state.caughtEntries.containsKey(it) }
    val epicOrLegendCount = caughtList.count { it.rarity == CreatureRarity.EPIC || it.rarity == CreatureRarity.LEGENDARY }
    val longestMinutes = state.longestScreenOffMs / 60_000L
    val highestPokemonLevel = state.caughtEntries.values.maxOfOrNull { it.level } ?: 1
    val wildCatches = (state.totalCaught - 1).coerceAtLeast(0)

    return when (ach.id) {
      "ach_first_catch" -> wildCatches.coerceAtMost(ach.target)
      "ach_widget_tap" -> state.totalWidgetTaps.coerceAtMost(ach.target)
      "ach_tap_50" -> state.totalWidgetTaps.coerceAtMost(ach.target)
      "ach_tap_250" -> state.totalWidgetTaps.coerceAtMost(ach.target)
      "ach_music_dance" -> state.musicDanceSeenCount.coerceAtMost(ach.target)
      "ach_music_15" -> state.musicDanceSeenCount.coerceAtMost(ach.target)
      "ach_weather_cozy" -> state.weatherReactionSeenCount.coerceAtMost(ach.target)
      "ach_starter_trio" -> starterTrioCount.coerceAtMost(ach.target)
      "ach_types_6" -> distinctTypesCount.coerceAtMost(ach.target)
      "ach_types_12" -> distinctTypesCount.coerceAtMost(ach.target)
      "ach_kanto_10_base" -> baseCaughtCount.coerceAtMost(ach.target)
      "ach_catch_total_25" -> wildCatches.coerceAtMost(ach.target)
      "ach_first_evo" -> evolvedCount.coerceAtMost(ach.target)
      "ach_evo_5" -> evolvedCount.coerceAtMost(ach.target)
      "ach_eevee_trio" -> eeveeTrioCount.coerceAtMost(ach.target)
      "ach_screen_off_1h" -> longestMinutes.toInt().coerceAtMost(ach.target)
      "ach_screen_off_3h" -> longestMinutes.toInt().coerceAtMost(ach.target)
      "ach_collect_20" -> state.caughtEntries.size.coerceAtMost(ach.target)
      "ach_collect_35" -> state.caughtEntries.size.coerceAtMost(ach.target)
      "ach_collect_75" -> state.caughtEntries.size.coerceAtMost(ach.target)
      "ach_rare_hunt" -> epicOrLegendCount.coerceAtMost(ach.target)
      "ach_max_level_99" -> highestPokemonLevel.coerceAtMost(ach.target)
      "ach_collect_151" -> state.caughtEntries.size.coerceAtMost(ach.target)
      else -> 0
    }
  }

  fun xpForNextPokemonLevel(level: Int): Int =
    if (level >= MAX_POKEMON_LEVEL) 0 else 140 + (level - 1) * 18

  fun computePokemonProgress(screensaverActiveMs: Long, tapCount: Int): PokemonLevelProgress {
    val safeMs = screensaverActiveMs.coerceAtLeast(0L)
    val safeTaps = tapCount.coerceAtLeast(0)
    val totalXp = (safeMs / POKEMON_XP_MS_PER_POINT) + (safeTaps.toLong() * POKEMON_XP_PER_TAP)

    var level = 1
    var remaining = totalXp
    while (level < MAX_POKEMON_LEVEL) {
      val needed = xpForNextPokemonLevel(level).toLong()
      if (remaining < needed) break
      remaining -= needed
      level += 1
    }
    val nextNeed = xpForNextPokemonLevel(level)
    return PokemonLevelProgress(
      level = level,
      xpInLevel = if (level >= MAX_POKEMON_LEVEL) 0 else remaining.toInt(),
      xpToNextLevel = nextNeed,
      totalXp = totalXp,
      isMaxLevel = level >= MAX_POKEMON_LEVEL,
    )
  }

  /**
   * Credits real elapsed time spent on the active screensaver Pokémon (slow ~7 days to Lv.99),
   * and grants Crown Hat + Special Version of that Pokémon when reaching Lv.99!
   */
  fun syncScreensaverProgress(
    state: PokeGameState,
    nowMillis: Long = System.currentTimeMillis(),
    extraTapsOnActive: Int = 0,
  ): PokeGameState {
    val lastSync = state.lastScreensaverXpSyncAtMillis
    val deltaMs =
      if (lastSync <= 0L) 0L
      else (nowMillis - lastSync).coerceAtLeast(0L)

    val dex = state.screensaverDexNumber
    val currentEntry = state.caughtEntries[dex]
      ?: return state.copy(lastScreensaverXpSyncAtMillis = nowMillis)

    if (deltaMs == 0L && extraTapsOnActive == 0 && lastSync > 0L) {
      return state
    }

    val newActiveMs = currentEntry.screensaverActiveMs + deltaMs
    val newTapCount = currentEntry.tapCount + extraTapsOnActive.coerceAtLeast(0)
    val progress = computePokemonProgress(newActiveMs, newTapCount)
    val justReachedMax = currentEntry.level < MAX_POKEMON_LEVEL && progress.level >= MAX_POKEMON_LEVEL

    val updatedAura =
      if (justReachedMax && currentEntry.specialAura == PokemonAura.NONE) {
        PokemonAura.CHAMPION_GOLD
      } else {
        currentEntry.specialAura
      }

    val updatedEntry =
      currentEntry.copy(
        level = progress.level,
        xp = progress.xpInLevel,
        screensaverActiveMs = newActiveMs,
        tapCount = newTapCount,
        specialAura = updatedAura,
        reachedMaxLevelAtMillis =
          if (progress.isMaxLevel && currentEntry.reachedMaxLevelAtMillis == 0L) nowMillis
          else currentEntry.reachedMaxLevelAtMillis,
      )

    var nextState =
      state.copy(
        lastScreensaverXpSyncAtMillis = nowMillis,
        caughtEntries = state.caughtEntries + (dex to updatedEntry),
      )

    if (justReachedMax) {
      val lang = state.language
      val poke = findByDex(dex)
      val name = poke.displayName(lang)
      val note =
        TrainerNotification(
          id = "lvl99_${dex}_$nowMillis",
          title = if (lang == AppLanguage.RU) "$name достиг 99 уровня!" else "$name reached Lv. 99!",
          message =
            if (lang == AppLanguage.RU) {
              "Максимальный уровень открыт! $name получил особую версию и шапку «Корона Лиги»."
            } else {
              "Max level unlocked! $name gained a Special Variant & Trainer Crown."
            },
          dexNumber = dex,
          timestampMillis = nowMillis,
          isRead = false,
          kind = "ACHIEVEMENT",
        )
      nextState =
        nextState.copy(
          unlockedHats = nextState.unlockedHats + PokemonHat.CROWN,
          unlockedAuras = nextState.unlockedAuras + PokemonAura.CHAMPION_GOLD,
          notifications = (listOf(note) + nextState.notifications).take(50),
        )
      nextState = evaluateAchievements(nextState, nowMillis)
    }

    return nextState
  }

  fun evaluateAchievements(state: PokeGameState, nowMillis: Long = System.currentTimeMillis()): PokeGameState {
    var cur = state
    val newlyUnlocked =
      achievementsCatalog.filter { ach ->
        !cur.unlockedAchievementIds.contains(ach.id) && achievementProgress(cur, ach) >= ach.target
      }
    if (newlyUnlocked.isEmpty()) return cur

    val lang = cur.language
    val newUnlockedIds = cur.unlockedAchievementIds.toMutableSet()
    val newHats = cur.unlockedHats.toMutableSet()
    val newAuras = cur.unlockedAuras.toMutableSet()
    var newTokens = cur.pendingSpecialVariantTokens
    val newNotifications = cur.notifications.toMutableList()
    var xpEarned = 0

    newlyUnlocked.forEach { ach ->
      newUnlockedIds.add(ach.id)
      ach.rewardHat?.let { newHats.add(it) }
      ach.rewardAura?.let { newAuras.add(it) }
      if (ach.id == "ach_kanto_10_base") {
        newAuras.add(PokemonAura.SOHO_CRIMSON)
      }
      if (ach.grantsSpecialVariantToken) {
        newTokens += 1
      }
      xpEarned += ach.xpBonus
      val titlePrefix = if (lang == AppLanguage.RU) "Достижение:" else "Achievement:"
      val rewardPrefix = if (lang == AppLanguage.RU) "Награда:" else "Reward:"
      newNotifications.add(
        0,
        TrainerNotification(
          id = "ach_${ach.id}_$nowMillis",
          title = "$titlePrefix ${ach.localizedTitle(lang)}",
          message = "$rewardPrefix ${ach.localizedReward(lang)}",
          dexNumber = cur.screensaverDexNumber,
          timestampMillis = nowMillis,
          isRead = false,
          kind = "ACHIEVEMENT",
        ),
      )
    }

    cur = addTrainerXp(cur, xpEarned)
    return cur.copy(
      unlockedAchievementIds = newUnlockedIds,
      unlockedHats = newHats,
      unlockedAuras = newAuras,
      pendingSpecialVariantTokens = newTokens,
      notifications = newNotifications.take(50),
    )
  }

  private fun addTrainerXp(state: PokeGameState, xpGain: Int): PokeGameState {
    var level = state.trainerLevel
    var xp = state.trainerXp + xpGain
    while (xp >= xpForNextLevel(level)) {
      xp -= xpForNextLevel(level)
      level += 1
    }
    return state.copy(trainerLevel = level, trainerXp = xp)
  }

  /**
   * Picks a wild Stage-1 companion weighted by how long the screen stayed turned off.
   */
  fun spawnWildPokemon(
    state: PokeGameState,
    nowMillis: Long = System.currentTimeMillis(),
    screenOffDurationMs: Long = state.currentScreenOffBonusMs,
    cachedDexPool: Set<Int>? = null,
  ): PokeGameState {
    val screenOffMinutes = (screenOffDurationMs / 60_000L).coerceAtLeast(0L)
    val odds = rarityOddsForScreenOffMinutes(screenOffMinutes)
    val roll = Random.nextInt(100)

    val desiredRarity =
      when {
        roll < odds.legendaryPct -> CreatureRarity.LEGENDARY
        roll < odds.legendaryPct + odds.epicPct -> CreatureRarity.EPIC
        roll < odds.legendaryPct + odds.epicPct + odds.rarePct -> CreatureRarity.RARE
        roll < odds.legendaryPct + odds.epicPct + odds.rarePct + odds.uncommonPct -> CreatureRarity.UNCOMMON
        else -> CreatureRarity.COMMON
      }

    val eligibleBase =
      if (!cachedDexPool.isNullOrEmpty()) {
        wildSpawnableList.filter { cachedDexPool.contains(it.dexNumber) }.ifEmpty { wildSpawnableList }
      } else {
        wildSpawnableList
      }

    val tierPool = eligibleBase.filter { it.rarity == desiredRarity }.ifEmpty { eligibleBase }
    val chosen = tierPool.random()

    return state.copy(
      wildSpawnDexNumber = chosen.dexNumber,
      wildSpawnedAtMillis = nowMillis,
      nextSpawnAtMillis = computeNextRandomSpawnTime(nowMillis),
    )
  }

  /**
   * Reconciles screensaver Lv.1-99 XP, 24h evolutions, schedules/triggers Stage-1 wild spawns, and updates achievements.
   */
  fun maybeAutoSpawn(
    state: PokeGameState,
    nowMillis: Long = System.currentTimeMillis(),
    cachedDexPool: Set<Int>? = null,
  ): PokeGameState {
    var cur = syncScreensaverProgress(state, nowMillis)
    val lang = cur.language

    // 1. Complete any 24h real-time evolutions that finished
    val finished = cur.activeEvolutions.filter { nowMillis >= it.completesAtMillis }
    if (finished.isNotEmpty()) {
      val remaining = cur.activeEvolutions.filterNot { nowMillis >= it.completesAtMillis }
      val newEntries = cur.caughtEntries.toMutableMap()
      val newNotifications = cur.notifications.toMutableList()
      var revealDex = cur.pendingEvolutionRevealDex
      var xpTotal = 0

      finished.forEach { task ->
        val fromPoke = findByDex(task.fromDex)
        val toPoke = findByDex(task.toDex)
        val existing = newEntries[task.toDex]
        val isBrandNew = existing == null
        val inheritedAura = newEntries[task.fromDex]?.specialAura ?: PokemonAura.NONE
        newEntries[task.toDex] =
          if (existing == null) {
            CaughtPokemonEntry(
              dexNumber = task.toDex,
              caughtCount = 1,
              firstCaughtAtMillis = nowMillis,
              specialAura = inheritedAura,
            )
          } else {
            existing.copy(caughtCount = existing.caughtCount + 1)
          }

        xpTotal += if (isBrandNew) 160 else 70
        revealDex = task.toDex

        val code = toPoke.dexNumber.toString().padStart(3, '0')
        newNotifications.add(
          0,
          TrainerNotification(
            id = "evo_${task.id}",
            title = if (lang == AppLanguage.RU) "Эволюция открыла новую форму!" else "Evolution unlocked a new form!",
            message =
              if (lang == AppLanguage.RU) {
                "${fromPoke.nameRu} эволюционировал в ${toPoke.nameRu} (#$code). Поставьте его на скринсейвер!"
              } else {
                "${fromPoke.nameEn} evolved into ${toPoke.nameEn} (#$code). Showcase it on your screensaver!"
              },
            dexNumber = task.toDex,
            timestampMillis = nowMillis,
            isRead = false,
            kind = "EVOLUTION",
          ),
        )
      }

      cur = addTrainerXp(cur, xpTotal).copy(
        caughtEntries = newEntries,
        activeEvolutions = remaining,
        notifications = newNotifications.take(50),
        pendingEvolutionRevealDex = revealDex,
      )
      cur = evaluateAchievements(cur, nowMillis)
    }

    // 2. If wild spawn is waiting, leave it visible until tapped
    if (cur.wildSpawnDexNumber != null) {
      return cur
    }

    if (cur.nextSpawnAtMillis == 0L) {
      return cur.copy(nextSpawnAtMillis = computeNextRandomSpawnTime(nowMillis))
    }

    return if (nowMillis >= cur.nextSpawnAtMillis) {
      spawnWildPokemon(cur, nowMillis, cur.currentScreenOffBonusMs, cachedDexPool)
    } else {
      cur
    }
  }

  /**
   * 1-tap catch directly from the widget! Returns IMMEDIATELY to the screensaver companion!
   */
  fun catchWildPokemon(state: PokeGameState, nowMillis: Long = System.currentTimeMillis()): PokeGameState {
    val wildDex = state.wildSpawnDexNumber ?: return state
    val lang = state.language
    val creature = findByDex(wildDex)
    val prev = state.caughtEntries[wildDex]
    val newEntry =
      if (prev == null) {
        CaughtPokemonEntry(dexNumber = wildDex, caughtCount = 1, firstCaughtAtMillis = nowMillis)
      } else {
        prev.copy(caughtCount = prev.caughtCount + 1)
      }

    val xpGain = creature.rarity.xpReward + (if (prev == null) 45 else 10)
    var cur = addTrainerXp(state, xpGain)
    val code = wildDex.toString().padStart(3, '0')
    val name = creature.displayName(lang)

    val note =
      TrainerNotification(
        id = "catch_${wildDex}_$nowMillis",
        title =
          if (lang == AppLanguage.RU) {
            if (prev == null) "Новое существо: ${creature.rarity.localizedLabel(lang)}" else "Поймана копия!"
          } else {
            if (prev == null) "New Creature: ${creature.rarity.localizedLabel(lang)}" else "Duplicate Caught!"
          },
        message =
          if (lang == AppLanguage.RU) "#$code $name добавлен в Бестиарий (+$xpGain XP)."
          else "#$code $name added to Bestiary (+$xpGain XP).",
        dexNumber = wildDex,
        timestampMillis = nowMillis,
        isRead = prev != null,
        kind = "CATCH",
      )

    cur =
      cur.copy(
        totalCaught = cur.totalCaught + 1,
        wildSpawnDexNumber = null,
        wildSpawnedAtMillis = 0L,
        currentScreenOffBonusMs = 0L,
        nextSpawnAtMillis = computeNextRandomSpawnTime(nowMillis),
        caughtEntries = cur.caughtEntries + (wildDex to newEntry),
        notifications = (listOf(note) + cur.notifications).take(50),
      )

    return evaluateAchievements(cur, nowMillis)
  }

  fun startEvolution(
    state: PokeGameState,
    fromDex: Int,
    toDex: Int? = null,
    nowMillis: Long = System.currentTimeMillis(),
  ): Result<PokeGameState> {
    val lang = state.language
    val fromPoke = findByDex(fromDex)
    val name = fromPoke.displayName(lang)
    val entry = state.caughtEntries[fromDex]
      ?: return Result.failure(
        IllegalStateException(if (lang == AppLanguage.RU) "Сначала откройте $name" else "Unlock $name first")
      )
    if (fromPoke.evolvesToDexes.isEmpty()) {
      return Result.failure(
        IllegalStateException(if (lang == AppLanguage.RU) "$name — финальная форма" else "$name is already final stage")
      )
    }
    if (state.activeEvolutions.isNotEmpty()) {
      return Result.failure(
        IllegalStateException(
          if (lang == AppLanguage.RU) "Одновременно может идти только одна эволюция"
          else "Only one evolution can run at a time"
        )
      )
    }
    if (entry.level < EVOLUTION_MIN_LEVEL) {
      return Result.failure(
        IllegalStateException(
          if (lang == AppLanguage.RU) "Для эволюции нужен $EVOLUTION_MIN_LEVEL уровень (сейчас Ур. ${entry.level})"
          else "Requires Lv.$EVOLUTION_MIN_LEVEL to evolve (currently Lv.${entry.level})"
        )
      )
    }
    val chosenTarget =
      if (toDex != null && toDex in fromPoke.evolvesToDexes) toDex else fromPoke.evolvesToDexes.first()

    val task =
      EvolutionTask(
        id = UUID.randomUUID().toString().take(8),
        fromDex = fromDex,
        toDex = chosenTarget,
        startedAtMillis = nowMillis,
        completesAtMillis = nowMillis + EVOLUTION_DURATION_MS,
      )
    return Result.success(state.copy(activeEvolutions = listOf(task)))
  }

  /**
   * Playful tap reaction on the widget: adds Lv.1-99 tap XP to the active screensaver companion.
   */
  fun reactToWidgetTap(state: PokeGameState, nowMillis: Long = System.currentTimeMillis()): PokeGameState {
    val synced = syncScreensaverProgress(state, nowMillis, extraTapsOnActive = 1)
    val updated =
      synced.copy(
        lastTapReactionAtMillis = nowMillis,
        totalWidgetTaps = synced.totalWidgetTaps + 1,
      )
    return evaluateAchievements(updated, nowMillis)
  }

  fun applySpecialAuraToPokemon(
    state: PokeGameState,
    dexNumber: Int,
    aura: PokemonAura,
    nowMillis: Long = System.currentTimeMillis(),
  ): Result<PokeGameState> {
    val lang = state.language
    val entry = state.caughtEntries[dexNumber]
      ?: return Result.failure(IllegalStateException(if (lang == AppLanguage.RU) "Существо ещё не открыто" else "Creature not unlocked yet"))

    if (aura == PokemonAura.NONE) {
      if (entry.specialAura == PokemonAura.NONE) {
        return Result.success(state)
      }
      val clearedEntry = entry.copy(specialAura = PokemonAura.NONE)
      return Result.success(state.copy(caughtEntries = state.caughtEntries + (dexNumber to clearedEntry)))
    }

    if (!state.unlockedAuras.contains(aura)) {
      return Result.failure(IllegalStateException(if (lang == AppLanguage.RU) "Эта аура ещё не разблокирована" else "Aura not unlocked yet"))
    }
    val hasMasteredLv99 = entry.level >= MAX_POKEMON_LEVEL
    if (!hasMasteredLv99 && state.pendingSpecialVariantTokens <= 0 && entry.specialAura == PokemonAura.NONE) {
      return Result.failure(IllegalStateException(if (lang == AppLanguage.RU) "Нет доступного токена Особой Версии" else "No Special Variant token available"))
    }
    val consumeToken = !hasMasteredLv99 && entry.specialAura == PokemonAura.NONE
    val updatedEntry = entry.copy(specialAura = aura)
    val poke = findByDex(dexNumber)
    val note =
      TrainerNotification(
        id = "aura_${dexNumber}_$nowMillis",
        title = if (lang == AppLanguage.RU) "Особая версия открыта!" else "Special Variant Unlocked!",
        message = "${poke.displayName(lang)}: ${aura.localizedLabel(lang)}!",
        dexNumber = dexNumber,
        timestampMillis = nowMillis,
        isRead = false,
        kind = "ACHIEVEMENT",
      )
    return Result.success(
      state.copy(
        caughtEntries = state.caughtEntries + (dexNumber to updatedEntry),
        pendingSpecialVariantTokens = (state.pendingSpecialVariantTokens - if (consumeToken) 1 else 0).coerceAtLeast(0),
        notifications = (listOf(note) + state.notifications).take(50),
      )
    )
  }

  fun equipHat(state: PokeGameState, hat: PokemonHat): PokeGameState {
    if (!state.unlockedHats.contains(hat)) return state
    return state.copy(equippedHat = hat)
  }

  fun dismissEvolutionReveal(state: PokeGameState): PokeGameState =
    state.copy(pendingEvolutionRevealDex = null)

  fun markAllNotificationsRead(state: PokeGameState): PokeGameState =
    state.copy(notifications = state.notifications.map { it.copy(isRead = true) })

  fun setScreensaverPokemon(
    state: PokeGameState,
    dexNumber: Int,
    nowMillis: Long = System.currentTimeMillis(),
  ): PokeGameState {
    if (!state.caughtEntries.containsKey(dexNumber)) return state
    val syncedPrev = syncScreensaverProgress(state, nowMillis)
    return syncedPrev.copy(
      screensaverDexNumber = dexNumber,
      lastScreensaverXpSyncAtMillis = nowMillis,
    )
  }

  fun evaluateCondition(
    state: PokeGameState,
    batteryPercent: Int,
    isCharging: Boolean,
    phoneTempCelsius: Float,
    isMusicPlaying: Boolean = false,
    nowMillis: Long = System.currentTimeMillis(),
  ): PokemonConditionSnapshot {
    val lang = state.language
    val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
    val hour = cal.get(Calendar.HOUR_OF_DAY)
    val timePhase =
      when {
        hour >= 23 || hour < 7 -> DayTimePhase.NIGHT
        hour in 7..10 -> DayTimePhase.MORNING
        hour in 11..17 -> DayTimePhase.DAY
        else -> DayTimePhase.EVENING
      }

    val activeDex = state.wildSpawnDexNumber ?: state.screensaverDexNumber
    val poke = findByDex(activeDex)
    val pokeName = poke.displayName(lang)
    val isNightSleep = timePhase == DayTimePhase.NIGHT
    val lowBatteryCry = batteryPercent < 30 && !isCharging
    val heartBoost = batteryPercent > 60 || isCharging
    val isTapActive = (nowMillis - state.lastTapReactionAtMillis) in 0L..TAP_REACTION_DURATION_MS
    val readyEvoCount = state.activeEvolutions.count { nowMillis >= it.completesAtMillis }

    val weatherCond = state.weather.condition
    val isColdWeather =
      weatherCond == WeatherCondition.SNOW ||
        state.weather.tempCelsius <= 2f ||
        ((weatherCond == WeatherCondition.RAIN || weatherCond == WeatherCondition.STORM) &&
          poke.type != PokemonType.WATER)

    val liveScreenOffMs =
      if (state.lastScreenOffAtMillis > 0L) {
        maxOf(state.currentScreenOffBonusMs, (nowMillis - state.lastScreenOffAtMillis).coerceAtLeast(0L))
      } else {
        state.currentScreenOffBonusMs
      }

    val dominantMood: ScreensaverMood
    val candidates: List<ScreensaverMood>
    val reason: String

    when {
      isTapActive -> {
        dominantMood = ScreensaverMood.TAP_REACT
        candidates = listOf(ScreensaverMood.TAP_REACT, ScreensaverMood.BOUNCE, ScreensaverMood.SPIN)
        reason = if (lang == AppLanguage.RU) "Отклик на нажатие · $pokeName рад вниманию!" else "Tap reaction · $pokeName loves the attention!"
      }
      lowBatteryCry -> {
        dominantMood = ScreensaverMood.CRY
        candidates = listOf(ScreensaverMood.CRY)
        reason = if (lang == AppLanguage.RU) "Заряд $batteryPercent% (<30%) · переживает и ждёт зарядку" else "Battery $batteryPercent% (<30%) · anxious & low power"
      }
      isMusicPlaying -> {
        dominantMood = ScreensaverMood.DANCE
        candidates = listOf(ScreensaverMood.DANCE, ScreensaverMood.DANCE, ScreensaverMood.BOUNCE)
        reason = if (lang == AppLanguage.RU) "Играет музыка · $pokeName танцует в ритм ♪" else "Music playing · $pokeName dances to the beat ♪"
      }
      isNightSleep -> {
        dominantMood = ScreensaverMood.SLEEP
        candidates = listOf(ScreensaverMood.SLEEP)
        reason = if (lang == AppLanguage.RU) "Ночной сон (23:00–07:00) · $pokeName спит Zzz" else "Night sleep (23:00–07:00) · $pokeName sleeps Zzz"
      }
      isColdWeather -> {
        dominantMood = ScreensaverMood.SHIVER
        candidates = listOf(ScreensaverMood.SHIVER, ScreensaverMood.LOOK, ScreensaverMood.SHIVER)
        reason =
          if (weatherCond == WeatherCondition.SNOW) {
            if (lang == AppLanguage.RU) "Снег (${state.weather.tempCelsius.toInt()}°C) · мёрзнет ❄"
            else "Snowing (${state.weather.tempCelsius.toInt()}°C) · shivering ❄"
          } else {
            if (lang == AppLanguage.RU) "${weatherCond.localizedLabel(lang)} (${state.weather.tempCelsius.toInt()}°C) · прохладно"
            else "${weatherCond.localizedLabel(lang)} (${state.weather.tempCelsius.toInt()}°C) · chilly outside"
          }
      }
      isCharging -> {
        dominantMood = ScreensaverMood.CHARGE
        candidates = listOf(ScreensaverMood.CHARGE, ScreensaverMood.LOVE, ScreensaverMood.BOUNCE)
        reason = if (lang == AppLanguage.RU) "Зарядка $batteryPercent% ⚡ · полон энергии" else "Charging $batteryPercent% ⚡ · energized"
      }
      weatherCond == WeatherCondition.RAIN && poke.type == PokemonType.WATER -> {
        dominantMood = ScreensaverMood.LOVE
        candidates = listOf(ScreensaverMood.LOVE, ScreensaverMood.BOUNCE, ScreensaverMood.SPIN)
        reason = if (lang == AppLanguage.RU) "Дождь · водный компаньон счастлив ♥" else "Rainy · water partner thrives ♥"
      }
      heartBoost -> {
        dominantMood = ScreensaverMood.LOVE
        candidates = listOf(
          ScreensaverMood.LOVE,
          ScreensaverMood.WALK,
          ScreensaverMood.BOUNCE,
          ScreensaverMood.SPIN,
          ScreensaverMood.LOOK,
        )
        reason = if (lang == AppLanguage.RU) "Заряд $batteryPercent% (>60%) · отличное настроение ♥" else "Battery $batteryPercent% (>60%) · feeling great ♥"
      }
      else -> {
        dominantMood = ScreensaverMood.WALK
        candidates = listOf(
          ScreensaverMood.WALK,
          ScreensaverMood.BOUNCE,
          ScreensaverMood.SPIN,
          ScreensaverMood.LOOK,
          if (timePhase == DayTimePhase.EVENING) ScreensaverMood.SLEEP else ScreensaverMood.IDLE,
        )
        reason = "${timePhase.localizedLabel(lang)} · ${weatherCond.localizedLabel(lang)} ${state.weather.tempCelsius.toInt()}°C"
      }
    }

    return PokemonConditionSnapshot(
      batteryPercent = batteryPercent,
      isCharging = isCharging,
      phoneTempCelsius = phoneTempCelsius,
      isMusicPlaying = isMusicPlaying,
      screenOffMinutes = liveScreenOffMs / 60_000L,
      timePhase = timePhase,
      weather = state.weather,
      dominantMood = dominantMood,
      candidateMoods = candidates,
      reasonText = reason,
      heartBoost = heartBoost,
      lowBatteryCry = lowBatteryCry,
      isNightSleep = isNightSleep,
      isColdWeather = isColdWeather,
      isTapReactionActive = isTapActive,
      evolutionReadyCount = readyEvoCount,
    )
  }
}
