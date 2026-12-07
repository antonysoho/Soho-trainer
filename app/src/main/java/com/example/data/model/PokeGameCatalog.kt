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

object PokeGameCatalog {

  // Fair random wild spawn window: between 45 minutes and 150 minutes
  const val MIN_SPAWN_INTERVAL_MS = 45L * 60L * 1000L
  const val MAX_SPAWN_INTERVAL_MS = 150L * 60L * 1000L
  const val TAP_REACTION_DURATION_MS = 5_000L

  // 24 real hours required for evolution
  const val EVOLUTION_DURATION_MS = 24L * 60L * 60L * 1000L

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
        title = "Первый дикий покемон",
        description = "Поймайте 1 дикого покемона на круглом виджете",
        rewardSummary = "Шапка: Кепка тренера · +50 XP",
        rewardHat = PokemonHat.TRAINER_CAP,
        target = 1,
      ),
      AchievementDefinition(
        id = "ach_widget_tap",
        title = "Живой контакт",
        description = "Нажмите на круглый виджет 5 раз для реакции напарника",
        rewardSummary = "Шапка: Клоунский колпак · +45 XP",
        rewardHat = PokemonHat.CLOWN_HAT,
        target = 5,
      ),
      AchievementDefinition(
        id = "ach_music_dance",
        title = "Меломан Сохо",
        description = "Включите музыку на телефоне и посмотрите танец покемона с нотами",
        rewardSummary = "Шапка: Наушники Soho · +55 XP",
        rewardHat = PokemonHat.HEADPHONES,
        target = 1,
      ),
      AchievementDefinition(
        id = "ach_weather_cozy",
        title = "Синоптик Канто",
        description = "Ощутите перемену погоды или ночного режима вместе с покемоном",
        rewardSummary = "Шапка: Тёплая бини · +45 XP",
        rewardHat = PokemonHat.BEANIE,
        target = 1,
      ),
      AchievementDefinition(
        id = "ach_kanto_10_base",
        title = "10 базовых из Канто",
        description = "Откройте 10 базовых (1-й стадии) покемонов из начала пути",
        rewardSummary = "Особая версия покемона на выбор + Золотая и Crimson ауры!",
        rewardAura = PokemonAura.CHAMPION_GOLD,
        grantsSpecialVariantToken = true,
        target = 10,
      ),
      AchievementDefinition(
        id = "ach_first_evo",
        title = "Алхимия 24 часов",
        description = "Завершите первую 24-часовую эволюцию",
        rewardSummary = "Шапка: Каска + Аура Плазменный разряд",
        rewardHat = PokemonHat.HARD_HAT,
        rewardAura = PokemonAura.INDIGO_PLASMA,
        target = 1,
      ),
      AchievementDefinition(
        id = "ach_screen_off_1h",
        title = "Цифровой детокс",
        description = "Не включайте экран 60+ минут подряд, приманив редкого покемона",
        rewardSummary = "Шапка: Шляпа мага ★ · +120 XP",
        rewardHat = PokemonHat.WIZARD_HAT,
        target = 60,
      ),
      AchievementDefinition(
        id = "ach_collect_20",
        title = "Опытный коллекционер",
        description = "Соберите 20 уникальных покемонов в Покедексе",
        rewardSummary = "Шапка: Новогодний колпак · +180 XP",
        rewardHat = PokemonHat.SANTA_HAT,
        target = 20,
      ),
      AchievementDefinition(
        id = "ach_collect_35",
        title = "Мастер Лиги Индиго",
        description = "Соберите 35 уникальных покемонов (включая эволюции)",
        rewardSummary = "Шапка: Корона Лиги + Призма Аура + Особая версия!",
        rewardHat = PokemonHat.CROWN,
        rewardAura = PokemonAura.SHINY_PRISM,
        grantsSpecialVariantToken = true,
        target = 35,
      ),
      AchievementDefinition(
        id = "ach_rare_hunt",
        title = "Охотник на легенд",
        description = "Поймайте Эпического или Легендарного покемона",
        rewardSummary = "Токен Особой Версии + 250 XP",
        grantsSpecialVariantToken = true,
        target = 1,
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
    val epicOrLegendCount = caughtList.count { it.rarity == CreatureRarity.EPIC || it.rarity == CreatureRarity.LEGENDARY }
    val longestMinutes = state.longestScreenOffMs / 60_000L

    return when (ach.id) {
      "ach_first_catch" -> (state.totalCaught - 1).coerceAtLeast(0).coerceAtMost(ach.target)
      "ach_widget_tap" -> state.totalWidgetTaps.coerceAtMost(ach.target)
      "ach_music_dance" -> state.musicDanceSeenCount.coerceAtMost(ach.target)
      "ach_weather_cozy" -> state.weatherReactionSeenCount.coerceAtMost(ach.target)
      "ach_kanto_10_base" -> baseCaughtCount.coerceAtMost(ach.target)
      "ach_first_evo" -> evolvedCount.coerceAtMost(ach.target)
      "ach_screen_off_1h" -> longestMinutes.toInt().coerceAtMost(ach.target)
      "ach_collect_20" -> state.caughtEntries.size.coerceAtMost(ach.target)
      "ach_collect_35" -> state.caughtEntries.size.coerceAtMost(ach.target)
      "ach_rare_hunt" -> epicOrLegendCount.coerceAtMost(ach.target)
      else -> 0
    }
  }

  fun evaluateAchievements(state: PokeGameState, nowMillis: Long = System.currentTimeMillis()): PokeGameState {
    var cur = state
    val newlyUnlocked =
      achievementsCatalog.filter { ach ->
        !cur.unlockedAchievementIds.contains(ach.id) && achievementProgress(cur, ach) >= ach.target
      }
    if (newlyUnlocked.isEmpty()) return cur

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
      xpEarned += 60
      newNotifications.add(
        0,
        TrainerNotification(
          id = "ach_${ach.id}_$nowMillis",
          title = "Достижение: ${ach.title}",
          message = "Награда: ${ach.rewardSummary}",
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
   * Picks a wild Stage-1 Pokémon weighted by how long the screen stayed turned off.
   * Optional cachedDexPool restricts spawns to pre-cached sprites so placeholders never appear.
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
   * Reconciles 24h evolutions, schedules/triggers Stage-1 wild spawns, and updates achievements.
   */
  fun maybeAutoSpawn(
    state: PokeGameState,
    nowMillis: Long = System.currentTimeMillis(),
    cachedDexPool: Set<Int>? = null,
  ): PokeGameState {
    var cur = state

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

        newNotifications.add(
          0,
          TrainerNotification(
            id = "evo_${task.id}",
            title = "Эволюция открыла новую форму!",
            message = "${fromPoke.nameRu} эволюционировал в ${toPoke.nameRu} (#${toPoke.dexNumber.toString().padStart(3, '0')}). Поставьте его на скринсейвер!",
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
   * 1-tap catch directly from the widget! Returns IMMEDIATELY to the screensaver Pokémon!
   */
  fun catchWildPokemon(state: PokeGameState, nowMillis: Long = System.currentTimeMillis()): PokeGameState {
    val wildDex = state.wildSpawnDexNumber ?: return state
    val pokemon = findByDex(wildDex)
    val prev = state.caughtEntries[wildDex]
    val newEntry =
      if (prev == null) {
        CaughtPokemonEntry(dexNumber = wildDex, caughtCount = 1, firstCaughtAtMillis = nowMillis)
      } else {
        prev.copy(caughtCount = prev.caughtCount + 1)
      }

    val xpGain = pokemon.rarity.xpReward + (if (prev == null) 45 else 10)
    var cur = addTrainerXp(state, xpGain)

    val note =
      TrainerNotification(
        id = "catch_${wildDex}_$nowMillis",
        title = if (prev == null) "Новый покемон: ${pokemon.rarity.label}" else "Поймана копия!",
        message = "#${wildDex.toString().padStart(3, '0')} ${pokemon.nameRu} добавлен в Покедекс (+$xpGain XP).",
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
    val fromPoke = findByDex(fromDex)
    if (!state.caughtEntries.containsKey(fromDex)) {
      return Result.failure(IllegalStateException("Сначала поймайте ${fromPoke.nameRu}"))
    }
    if (fromPoke.evolvesToDexes.isEmpty()) {
      return Result.failure(IllegalStateException("${fromPoke.nameRu} — финальная форма"))
    }
    val chosenTarget =
      if (toDex != null && toDex in fromPoke.evolvesToDexes) toDex else fromPoke.evolvesToDexes.first()

    if (state.activeEvolutions.any { it.fromDex == fromDex || it.toDex == chosenTarget }) {
      return Result.failure(IllegalStateException("Эволюция этого покемона уже идёт"))
    }

    val task =
      EvolutionTask(
        id = UUID.randomUUID().toString().take(8),
        fromDex = fromDex,
        toDex = chosenTarget,
        startedAtMillis = nowMillis,
        completesAtMillis = nowMillis + EVOLUTION_DURATION_MS,
      )
    return Result.success(state.copy(activeEvolutions = state.activeEvolutions + task))
  }

  /**
   * Pure playful tap reaction on the widget (no petting/candy counter).
   */
  fun reactToWidgetTap(state: PokeGameState, nowMillis: Long = System.currentTimeMillis()): PokeGameState {
    val updated =
      state.copy(
        lastTapReactionAtMillis = nowMillis,
        totalWidgetTaps = state.totalWidgetTaps + 1,
      )
    return evaluateAchievements(updated, nowMillis)
  }

  fun applySpecialAuraToPokemon(
    state: PokeGameState,
    dexNumber: Int,
    aura: PokemonAura,
    nowMillis: Long = System.currentTimeMillis(),
  ): Result<PokeGameState> {
    val entry = state.caughtEntries[dexNumber]
      ?: return Result.failure(IllegalStateException("Покемон ещё не открыт"))
    if (aura == PokemonAura.NONE || !state.unlockedAuras.contains(aura)) {
      return Result.failure(IllegalStateException("Эта аура ещё не разблокирована"))
    }
    if (state.pendingSpecialVariantTokens <= 0 && entry.specialAura == PokemonAura.NONE) {
      return Result.failure(IllegalStateException("Нет доступного токена Особой Версии"))
    }
    val consumeToken = entry.specialAura == PokemonAura.NONE
    val updatedEntry = entry.copy(specialAura = aura)
    val poke = findByDex(dexNumber)
    val note =
      TrainerNotification(
        id = "aura_${dexNumber}_$nowMillis",
        title = "Особая версия открыта!",
        message = "${poke.nameRu} получил: ${aura.label}!",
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

  fun setScreensaverPokemon(state: PokeGameState, dexNumber: Int): PokeGameState {
    if (!state.caughtEntries.containsKey(dexNumber)) return state
    return state.copy(screensaverDexNumber = dexNumber)
  }

  fun evaluateCondition(
    state: PokeGameState,
    batteryPercent: Int,
    isCharging: Boolean,
    phoneTempCelsius: Float,
    isMusicPlaying: Boolean = false,
    nowMillis: Long = System.currentTimeMillis(),
  ): PokemonConditionSnapshot {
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
        reason = "Отклик на нажатие · ${poke.nameRu} рад вниманию!"
      }
      lowBatteryCry -> {
        dominantMood = ScreensaverMood.CRY
        candidates = listOf(ScreensaverMood.CRY)
        reason = "Заряд $batteryPercent% (<30%) · переживает и ждёт зарядку"
      }
      isMusicPlaying -> {
        dominantMood = ScreensaverMood.DANCE
        candidates = listOf(ScreensaverMood.DANCE, ScreensaverMood.DANCE, ScreensaverMood.BOUNCE)
        reason = "Играет музыка · ${poke.nameRu} танцует в ритм ♪"
      }
      isNightSleep -> {
        dominantMood = ScreensaverMood.SLEEP
        candidates = listOf(ScreensaverMood.SLEEP)
        reason = "Ночной сон (23:00–07:00) · ${poke.nameRu} сладко спит Zzz"
      }
      isColdWeather -> {
        dominantMood = ScreensaverMood.SHIVER
        candidates = listOf(ScreensaverMood.SHIVER, ScreensaverMood.LOOK, ScreensaverMood.SHIVER)
        reason =
          if (weatherCond == WeatherCondition.SNOW) {
            "Идёт снег (${state.weather.tempCelsius.toInt()}°C) · мёрзнет и дрожит ❄"
          } else {
            "${weatherCond.label} (${state.weather.tempCelsius.toInt()}°C) · зябко на улице"
          }
      }
      isCharging -> {
        dominantMood = ScreensaverMood.CHARGE
        candidates = listOf(ScreensaverMood.CHARGE, ScreensaverMood.LOVE, ScreensaverMood.BOUNCE)
        reason = "Зарядка $batteryPercent% ⚡ · полон энергии"
      }
      weatherCond == WeatherCondition.RAIN && poke.type == PokemonType.WATER -> {
        dominantMood = ScreensaverMood.LOVE
        candidates = listOf(ScreensaverMood.LOVE, ScreensaverMood.BOUNCE, ScreensaverMood.SPIN)
        reason = "Дождь · водный покемон счастлив ♥"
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
        reason = "Заряд $batteryPercent% (>60%) · отличное настроение ♥"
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
        reason = "${timePhase.label} · ${weatherCond.label} ${state.weather.tempCelsius.toInt()}°C"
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
