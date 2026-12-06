package com.example.data.model

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.random.Random

data class DailyQuestDefinition(
  val id: String,
  val title: String,
  val description: String,
  val target: Int,
  val progress: Int,
  val rewardLabel: String,
  val claimed: Boolean,
)

object PokeGameCatalog {

  // Fair random wild spawn window: between 60 minutes and 180 minutes (1-3 hours)
  const val MIN_SPAWN_INTERVAL_MS = 60L * 60L * 1000L
  const val MAX_SPAWN_INTERVAL_MS = 180L * 60L * 1000L
  const val CAUGHT_BANNER_DURATION_MS = 3_500L
  const val TAP_REACTION_DURATION_MS = 5_500L

  // 24 real hours required for evolution
  const val EVOLUTION_DURATION_MS = 24L * 60L * 60L * 1000L
  const val RARE_CANDY_BOOST_MS = 2L * 60L * 60L * 1000L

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
      133 to listOf(134, 135, 136), // Eevee branches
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
      p(3, "Венузавр", "Venusaur", PokemonType.GRASS, CreatureRarity.RARE),
      p(4, "Чармандер", "Charmander", PokemonType.FIRE, CreatureRarity.UNCOMMON),
      p(5, "Чармелеон", "Charmeleon", PokemonType.FIRE, CreatureRarity.RARE),
      p(6, "Чаризард", "Charizard", PokemonType.FIRE, CreatureRarity.RARE),
      p(7, "Сквиртл", "Squirtle", PokemonType.WATER, CreatureRarity.UNCOMMON),
      p(8, "Вартортл", "Wartortle", PokemonType.WATER, CreatureRarity.RARE),
      p(9, "Бластойз", "Blastoise", PokemonType.WATER, CreatureRarity.RARE),
      p(10, "Катерпи", "Caterpie", PokemonType.BUG),
      p(11, "Метапод", "Metapod", PokemonType.BUG),
      p(12, "Баттерфри", "Butterfree", PokemonType.BUG, CreatureRarity.UNCOMMON),
      p(13, "Видл", "Weedle", PokemonType.BUG),
      p(14, "Какуна", "Kakuna", PokemonType.BUG),
      p(15, "Бидрилл", "Beedrill", PokemonType.BUG, CreatureRarity.UNCOMMON),
      p(16, "Пиджи", "Pidgey", PokemonType.FLYING),
      p(17, "Пиджеотто", "Pidgeotto", PokemonType.FLYING),
      p(18, "Пиджеот", "Pidgeot", PokemonType.FLYING, CreatureRarity.UNCOMMON),
      p(19, "Раттата", "Rattata", PokemonType.NORMAL),
      p(20, "Ратикейт", "Raticate", PokemonType.NORMAL),
      p(21, "Спироу", "Spearow", PokemonType.FLYING),
      p(22, "Фироу", "Fearow", PokemonType.FLYING, CreatureRarity.UNCOMMON),
      p(23, "Эканс", "Ekans", PokemonType.POISON),
      p(24, "Арбок", "Arbok", PokemonType.POISON, CreatureRarity.UNCOMMON),
      p(25, "Пикачу", "Pikachu", PokemonType.ELECTRIC, CreatureRarity.UNCOMMON),
      p(26, "Райчу", "Raichu", PokemonType.ELECTRIC, CreatureRarity.RARE),
      p(27, "Сэндшрю", "Sandshrew", PokemonType.GROUND),
      p(28, "Сэндслэш", "Sandslash", PokemonType.GROUND, CreatureRarity.UNCOMMON),
      p(29, "Нидоран♀", "Nidoran♀", PokemonType.POISON),
      p(30, "Нидорина", "Nidorina", PokemonType.POISON),
      p(31, "Нидоквин", "Nidoqueen", PokemonType.POISON, CreatureRarity.RARE),
      p(32, "Нидоран♂", "Nidoran♂", PokemonType.POISON),
      p(33, "Нидорино", "Nidorino", PokemonType.POISON),
      p(34, "Нидокинг", "Nidoking", PokemonType.POISON, CreatureRarity.RARE),
      p(35, "Клефейри", "Clefairy", PokemonType.FAIRY, CreatureRarity.UNCOMMON),
      p(36, "Клефейбл", "Clefable", PokemonType.FAIRY, CreatureRarity.RARE),
      p(37, "Вульпикс", "Vulpix", PokemonType.FIRE),
      p(38, "Найнтейлс", "Ninetales", PokemonType.FIRE, CreatureRarity.RARE),
      p(39, "Джигглипафф", "Jigglypuff", PokemonType.FAIRY, CreatureRarity.UNCOMMON),
      p(40, "Вигглитафф", "Wigglytuff", PokemonType.FAIRY, CreatureRarity.RARE),
      p(41, "Зубат", "Zubat", PokemonType.POISON),
      p(42, "Голбат", "Golbat", PokemonType.POISON),
      p(43, "Оддиш", "Oddish", PokemonType.GRASS),
      p(44, "Глум", "Gloom", PokemonType.GRASS),
      p(45, "Вайлплум", "Vileplume", PokemonType.GRASS, CreatureRarity.UNCOMMON),
      p(46, "Парас", "Paras", PokemonType.BUG),
      p(47, "Парасект", "Parasect", PokemonType.BUG),
      p(48, "Венонат", "Venonat", PokemonType.BUG),
      p(49, "Веномот", "Venomoth", PokemonType.BUG, CreatureRarity.UNCOMMON),
      p(50, "Диглетт", "Diglett", PokemonType.GROUND),
      p(51, "Дагтрио", "Dugtrio", PokemonType.GROUND, CreatureRarity.UNCOMMON),
      p(52, "Мяут", "Meowth", PokemonType.NORMAL),
      p(53, "Персиан", "Persian", PokemonType.NORMAL, CreatureRarity.UNCOMMON),
      p(54, "Псидак", "Psyduck", PokemonType.WATER),
      p(55, "Голдак", "Golduck", PokemonType.WATER, CreatureRarity.UNCOMMON),
      p(56, "Манки", "Mankey", PokemonType.FIGHTING),
      p(57, "Праймейп", "Primeape", PokemonType.FIGHTING, CreatureRarity.UNCOMMON),
      p(58, "Гроулит", "Growlithe", PokemonType.FIRE),
      p(59, "Арканайн", "Arcanine", PokemonType.FIRE, CreatureRarity.RARE),
      p(60, "Поливаг", "Poliwag", PokemonType.WATER),
      p(61, "Поливирл", "Poliwhirl", PokemonType.WATER),
      p(62, "Поливрат", "Poliwrath", PokemonType.WATER, CreatureRarity.RARE),
      p(63, "Абра", "Abra", PokemonType.PSYCHIC, CreatureRarity.UNCOMMON),
      p(64, "Кадабра", "Kadabra", PokemonType.PSYCHIC, CreatureRarity.UNCOMMON),
      p(65, "Алаказам", "Alakazam", PokemonType.PSYCHIC, CreatureRarity.RARE),
      p(66, "Мачоп", "Machop", PokemonType.FIGHTING),
      p(67, "Мачок", "Machoke", PokemonType.FIGHTING),
      p(68, "Мачамп", "Machamp", PokemonType.FIGHTING, CreatureRarity.RARE),
      p(69, "Беллспраут", "Bellsprout", PokemonType.GRASS),
      p(70, "Випинбелл", "Weepinbell", PokemonType.GRASS),
      p(71, "Виктрибелл", "Victreebel", PokemonType.GRASS, CreatureRarity.UNCOMMON),
      p(72, "Тентакул", "Tentacool", PokemonType.WATER),
      p(73, "Тентакруэль", "Tentacruel", PokemonType.WATER, CreatureRarity.UNCOMMON),
      p(74, "Джеодуд", "Geodude", PokemonType.ROCK),
      p(75, "Гравелер", "Graveler", PokemonType.ROCK),
      p(76, "Голем", "Golem", PokemonType.ROCK, CreatureRarity.RARE),
      p(77, "Понита", "Ponyta", PokemonType.FIRE),
      p(78, "Рапидаш", "Rapidash", PokemonType.FIRE, CreatureRarity.UNCOMMON),
      p(79, "Слоупок", "Slowpoke", PokemonType.WATER),
      p(80, "Слоубро", "Slowbro", PokemonType.WATER, CreatureRarity.UNCOMMON),
      p(81, "Магнемайт", "Magnemite", PokemonType.ELECTRIC),
      p(82, "Магнетон", "Magneton", PokemonType.ELECTRIC, CreatureRarity.UNCOMMON),
      p(83, "Фарфетчд", "Farfetch'd", PokemonType.FLYING, CreatureRarity.UNCOMMON),
      p(84, "Додуо", "Doduo", PokemonType.NORMAL),
      p(85, "Додрио", "Dodrio", PokemonType.NORMAL),
      p(86, "Сил", "Seel", PokemonType.WATER),
      p(87, "Дьюгонг", "Dewgong", PokemonType.ICE, CreatureRarity.UNCOMMON),
      p(88, "Граймер", "Grimer", PokemonType.POISON),
      p(89, "Мак", "Muk", PokemonType.POISON, CreatureRarity.UNCOMMON),
      p(90, "Шеллдер", "Shellder", PokemonType.WATER),
      p(91, "Клойстер", "Cloyster", PokemonType.ICE, CreatureRarity.UNCOMMON),
      p(92, "Гастли", "Gastly", PokemonType.GHOST),
      p(93, "Хантер", "Haunter", PokemonType.GHOST, CreatureRarity.UNCOMMON),
      p(94, "Генгар", "Gengar", PokemonType.GHOST, CreatureRarity.RARE),
      p(95, "Оникс", "Onix", PokemonType.ROCK, CreatureRarity.UNCOMMON),
      p(96, "Дроузи", "Drowzee", PokemonType.PSYCHIC),
      p(97, "Гипно", "Hypno", PokemonType.PSYCHIC, CreatureRarity.UNCOMMON),
      p(98, "Крабби", "Krabby", PokemonType.WATER),
      p(99, "Кинглер", "Kingler", PokemonType.WATER),
      p(100, "Волторб", "Voltorb", PokemonType.ELECTRIC),
      p(101, "Электрод", "Electrode", PokemonType.ELECTRIC, CreatureRarity.UNCOMMON),
      p(102, "Экзегкьют", "Exeggcute", PokemonType.GRASS),
      p(103, "Экзегкьютор", "Exeggutor", PokemonType.GRASS, CreatureRarity.UNCOMMON),
      p(104, "Кьюбон", "Cubone", PokemonType.GROUND),
      p(105, "Маровак", "Marowak", PokemonType.GROUND, CreatureRarity.UNCOMMON),
      p(106, "Хитмонли", "Hitmonlee", PokemonType.FIGHTING, CreatureRarity.RARE),
      p(107, "Хитмончан", "Hitmonchan", PokemonType.FIGHTING, CreatureRarity.RARE),
      p(108, "Ликитунг", "Lickitung", PokemonType.NORMAL, CreatureRarity.UNCOMMON),
      p(109, "Коффинг", "Koffing", PokemonType.POISON),
      p(110, "Визинг", "Weezing", PokemonType.POISON, CreatureRarity.UNCOMMON),
      p(111, "Райхорн", "Rhyhorn", PokemonType.GROUND),
      p(112, "Райдон", "Rhydon", PokemonType.GROUND, CreatureRarity.UNCOMMON),
      p(113, "Ченси", "Chansey", PokemonType.NORMAL, CreatureRarity.RARE),
      p(114, "Тангела", "Tangela", PokemonType.GRASS, CreatureRarity.UNCOMMON),
      p(115, "Кангасхан", "Kangaskhan", PokemonType.NORMAL, CreatureRarity.RARE),
      p(116, "Хорси", "Horsea", PokemonType.WATER),
      p(117, "Сидра", "Seadra", PokemonType.WATER, CreatureRarity.UNCOMMON),
      p(118, "Голдин", "Goldeen", PokemonType.WATER),
      p(119, "Сикинг", "Seaking", PokemonType.WATER),
      p(120, "Старью", "Staryu", PokemonType.WATER),
      p(121, "Старми", "Starmie", PokemonType.WATER, CreatureRarity.UNCOMMON),
      p(122, "Мистер Майм", "Mr. Mime", PokemonType.PSYCHIC, CreatureRarity.RARE),
      p(123, "Сайтер", "Scyther", PokemonType.BUG, CreatureRarity.RARE),
      p(124, "Джинкс", "Jynx", PokemonType.ICE, CreatureRarity.UNCOMMON),
      p(125, "Электабазз", "Electabuzz", PokemonType.ELECTRIC, CreatureRarity.RARE),
      p(126, "Магмар", "Magmar", PokemonType.FIRE, CreatureRarity.RARE),
      p(127, "Пинсир", "Pinsir", PokemonType.BUG, CreatureRarity.RARE),
      p(128, "Таурос", "Tauros", PokemonType.NORMAL, CreatureRarity.UNCOMMON),
      p(129, "Мэджикарп", "Magikarp", PokemonType.WATER),
      p(130, "Гярадос", "Gyarados", PokemonType.WATER, CreatureRarity.RARE),
      p(131, "Лапрас", "Lapras", PokemonType.ICE, CreatureRarity.RARE),
      p(132, "Дитто", "Ditto", PokemonType.NORMAL, CreatureRarity.RARE),
      p(133, "Иви", "Eevee", PokemonType.NORMAL, CreatureRarity.UNCOMMON),
      p(134, "Вапореон", "Vaporeon", PokemonType.WATER, CreatureRarity.RARE),
      p(135, "Джолтеон", "Jolteon", PokemonType.ELECTRIC, CreatureRarity.RARE),
      p(136, "Флареон", "Flareon", PokemonType.FIRE, CreatureRarity.RARE),
      p(137, "Поригон", "Porygon", PokemonType.NORMAL, CreatureRarity.RARE),
      p(138, "Оманайт", "Omanyte", PokemonType.ROCK, CreatureRarity.UNCOMMON),
      p(139, "Омастар", "Omastar", PokemonType.ROCK, CreatureRarity.RARE),
      p(140, "Кабуто", "Kabuto", PokemonType.ROCK, CreatureRarity.UNCOMMON),
      p(141, "Кабутопс", "Kabutops", PokemonType.ROCK, CreatureRarity.RARE),
      p(142, "Аэродактиль", "Aerodactyl", PokemonType.ROCK, CreatureRarity.RARE),
      p(143, "Снорлакс", "Snorlax", PokemonType.NORMAL, CreatureRarity.RARE),
      p(144, "Артикуно", "Articuno", PokemonType.ICE, CreatureRarity.LEGENDARY),
      p(145, "Запдос", "Zapdos", PokemonType.ELECTRIC, CreatureRarity.LEGENDARY),
      p(146, "Молтрес", "Moltres", PokemonType.FIRE, CreatureRarity.LEGENDARY),
      p(147, "Дратини", "Dratini", PokemonType.DRAGON, CreatureRarity.UNCOMMON),
      p(148, "Драгонейр", "Dragonair", PokemonType.DRAGON, CreatureRarity.RARE),
      p(149, "Драгонайт", "Dragonite", PokemonType.DRAGON, CreatureRarity.RARE),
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

  // Only Stage-1 / base-form Pokémon can ever appear in the wild!
  val wildSpawnableList: List<Gen1Pokemon> = gen1List.filter { it.canCatchWild }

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

  fun evolutionCandyCost(fromPokemon: Gen1Pokemon): Int =
    if (fromPokemon.evolutionStage <= 1) 2 else 4

  fun xpForNextLevel(level: Int): Int = 100 + (level - 1) * 70

  fun todayKey(nowMillis: Long = System.currentTimeMillis()): String =
    SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(nowMillis))

  fun computeNextRandomSpawnTime(nowMillis: Long): Long {
    val delayMs = Random.nextLong(MIN_SPAWN_INTERVAL_MS, MAX_SPAWN_INTERVAL_MS + 1L)
    return nowMillis + delayMs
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

  private fun normalizeDailyQuests(state: PokeGameState, nowMillis: Long): PokeGameState {
    val day = todayKey(nowMillis)
    return if (state.quests.questDayKey == day) {
      state
    } else {
      state.copy(quests = TrainerQuestProgress(questDayKey = day))
    }
  }

  fun buildDailyQuests(state: PokeGameState, nowMillis: Long = System.currentTimeMillis()): List<DailyQuestDefinition> {
    val cur = normalizeDailyQuests(state, nowMillis)
    val q = cur.quests
    return listOf(
      DailyQuestDefinition(
        id = "q_pet_3",
        title = "Забота о напарнике",
        description = "Погладьте покемона на виджете или в приложении 3 раза",
        target = 3,
        progress = q.petClicksToday.coerceAtMost(3),
        rewardLabel = "+35 XP · +1 Редкая конфета",
        claimed = q.claimedQuestIds.contains("q_pet_3"),
      ),
      DailyQuestDefinition(
        id = "q_feed_1",
        title = "Сладкая ягода",
        description = "Покормите напарника любой ягодой 1 раз",
        target = 1,
        progress = q.feedCountToday.coerceAtMost(1),
        rewardLabel = "+30 XP · +2 Конфеты напарника",
        claimed = q.claimedQuestIds.contains("q_feed_1"),
      ),
      DailyQuestDefinition(
        id = "q_catch_1",
        title = "Охотник Канто",
        description = "Поймайте 1 дикого покемона на виджете или в приложении",
        target = 1,
        progress = q.catchesToday.coerceAtMost(1),
        rewardLabel = "+50 XP · +1 Ягода Пинап",
        claimed = q.claimedQuestIds.contains("q_catch_1"),
      ),
    )
  }

  fun claimDailyQuest(state: PokeGameState, questId: String, nowMillis: Long = System.currentTimeMillis()): PokeGameState {
    var cur = normalizeDailyQuests(state, nowMillis)
    val def = buildDailyQuests(cur, nowMillis).firstOrNull { it.id == questId } ?: return cur
    if (def.claimed || def.progress < def.target) return cur

    val updatedQuests = cur.quests.copy(claimedQuestIds = cur.quests.claimedQuestIds + questId)
    val root = familyRootDex(cur.screensaverDexNumber)
    cur =
      when (questId) {
        "q_pet_3" ->
          addTrainerXp(cur, 35).copy(
            quests = updatedQuests,
            inventory = cur.inventory.copy(rareCandies = cur.inventory.rareCandies + 1),
          )
        "q_feed_1" ->
          addTrainerXp(cur, 30).copy(
            quests = updatedQuests,
            speciesCandies = cur.speciesCandies + (root to ((cur.speciesCandies[root] ?: 0) + 2)),
          )
        "q_catch_1" ->
          addTrainerXp(cur, 50).copy(
            quests = updatedQuests,
            inventory = cur.inventory.copy(pinapBerries = cur.inventory.pinapBerries + 1),
          )
        else -> cur
      }
    return cur
  }

  fun spawnWildPokemon(state: PokeGameState, nowMillis: Long = System.currentTimeMillis()): PokeGameState {
    val roll = Random.nextFloat()
    val rareThreshold = if (state.razzBoostActive) 0.40f else 0.22f
    val legendaryThreshold = if (state.razzBoostActive) 0.08f else 0.04f

    val pool =
      when {
        roll < legendaryThreshold -> wildSpawnableList.filter { it.rarity == CreatureRarity.LEGENDARY }
        roll < rareThreshold -> wildSpawnableList.filter { it.rarity == CreatureRarity.RARE }
        roll < 0.56f -> wildSpawnableList.filter { it.rarity == CreatureRarity.UNCOMMON }
        else -> wildSpawnableList.filter { it.rarity == CreatureRarity.COMMON }
      }.ifEmpty { wildSpawnableList }

    val chosen = pool.random()
    return state.copy(
      wildSpawnDexNumber = chosen.dexNumber,
      wildSpawnedAtMillis = nowMillis,
      justCaughtDexNumber = null,
      justCaughtAtMillis = 0L,
      razzBoostActive = false,
      nextSpawnAtMillis = computeNextRandomSpawnTime(nowMillis),
    )
  }

  /**
   * Reconciles expired banners, completes any 24h evolutions whose timer finished,
   * emits in-app notifications + unlock modal for completed evolutions,
   * and schedules/triggers fair random wild Stage-1 encounters (1-3 hours).
   */
  fun maybeAutoSpawn(state: PokeGameState, nowMillis: Long = System.currentTimeMillis()): PokeGameState {
    var cur = normalizeDailyQuests(state, nowMillis)

    // 1. Check 24-hour real-time evolutions that have finished!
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
        newEntries[task.toDex] =
          if (existing == null) {
            CaughtPokemonEntry(
              dexNumber = task.toDex,
              caughtCount = 1,
              firstCaughtAtMillis = nowMillis,
              friendship = (newEntries[task.fromDex]?.friendship ?: 35).coerceAtLeast(40),
            )
          } else {
            existing.copy(caughtCount = existing.caughtCount + 1)
          }

        xpTotal += if (isBrandNew) 150 else 60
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
        notifications = newNotifications.take(40),
        pendingEvolutionRevealDex = revealDex,
      )
    }

    // 2. Auto-return to screensaver after caught banner elapsed
    if (cur.justCaughtDexNumber != null && (nowMillis - cur.justCaughtAtMillis) >= CAUGHT_BANNER_DURATION_MS) {
      cur = cur.copy(justCaughtDexNumber = null, justCaughtAtMillis = 0L)
    }

    // 3. Keep active wild encounter or short caught banner untouched
    if (cur.wildSpawnDexNumber != null || cur.justCaughtDexNumber != null) {
      return cur
    }

    if (cur.nextSpawnAtMillis == 0L) {
      return cur.copy(nextSpawnAtMillis = computeNextRandomSpawnTime(nowMillis))
    }

    return if (nowMillis >= cur.nextSpawnAtMillis) {
      spawnWildPokemon(cur, nowMillis)
    } else {
      cur
    }
  }

  /**
   * 1-tap catch directly from the circular widget! Grants XP + family candies.
   */
  fun catchWildPokemon(state: PokeGameState, nowMillis: Long = System.currentTimeMillis()): PokeGameState {
    var cur = normalizeDailyQuests(state, nowMillis)
    val wildDex = cur.wildSpawnDexNumber ?: return cur
    val pokemon = findByDex(wildDex)
    val prev = cur.caughtEntries[wildDex]
    val newEntry =
      if (prev == null) {
        CaughtPokemonEntry(dexNumber = wildDex, caughtCount = 1, firstCaughtAtMillis = nowMillis)
      } else {
        prev.copy(caughtCount = prev.caughtCount + 1)
      }

    val root = familyRootDex(wildDex)
    val candyGain = if (prev == null) 3 else 2
    val updatedCandies = cur.speciesCandies + (root to ((cur.speciesCandies[root] ?: 0) + candyGain))

    val xpGain = pokemon.rarity.xpReward + (if (prev == null) 45 else 10)
    cur = addTrainerXp(cur, xpGain)

    val note =
      TrainerNotification(
        id = "catch_${wildDex}_$nowMillis",
        title = if (prev == null) "Новый покемон в Покедексе!" else "Повторная поимка!",
        message = "Пойман #${wildDex.toString().padStart(3, '0')} ${pokemon.nameRu} (+$candyGain конфет семьи, +$xpGain XP).",
        dexNumber = wildDex,
        timestampMillis = nowMillis,
        isRead = prev != null,
        kind = "CATCH",
      )

    return cur.copy(
      totalCaught = cur.totalCaught + 1,
      wildSpawnDexNumber = null,
      wildSpawnedAtMillis = 0L,
      nextSpawnAtMillis = computeNextRandomSpawnTime(nowMillis),
      justCaughtDexNumber = wildDex,
      justCaughtAtMillis = nowMillis,
      caughtEntries = cur.caughtEntries + (wildDex to newEntry),
      speciesCandies = updatedCandies,
      quests = cur.quests.copy(catchesToday = cur.quests.catchesToday + 1),
      notifications = (listOf(note) + cur.notifications).take(40),
    )
  }

  fun startEvolution(
    state: PokeGameState,
    fromDex: Int,
    toDex: Int? = null,
    nowMillis: Long = System.currentTimeMillis(),
  ): Result<PokeGameState> {
    val cur = normalizeDailyQuests(state, nowMillis)
    val fromPoke = findByDex(fromDex)
    if (!cur.caughtEntries.containsKey(fromDex)) {
      return Result.failure(IllegalStateException("Сначала откройте ${fromPoke.nameRu}"))
    }
    if (fromPoke.evolvesToDexes.isEmpty()) {
      return Result.failure(IllegalStateException("${fromPoke.nameRu} — финальная форма"))
    }
    val chosenTarget =
      if (toDex != null && toDex in fromPoke.evolvesToDexes) {
        toDex
      } else {
        fromPoke.evolvesToDexes.first()
      }
    if (cur.activeEvolutions.any { it.fromDex == fromDex || it.toDex == chosenTarget }) {
      return Result.failure(IllegalStateException("Эволюция этого покемона уже идёт"))
    }
    val root = familyRootDex(fromDex)
    val haveCandies = cur.speciesCandies[root] ?: 0
    val cost = evolutionCandyCost(fromPoke)
    if (haveCandies < cost) {
      return Result.failure(IllegalStateException("Нужно $cost конфет (сейчас $haveCandies)"))
    }

    val task =
      EvolutionTask(
        id = UUID.randomUUID().toString().take(8),
        fromDex = fromDex,
        toDex = chosenTarget,
        startedAtMillis = nowMillis,
        completesAtMillis = nowMillis + EVOLUTION_DURATION_MS,
      )
    val nextCandies = cur.speciesCandies + (root to (haveCandies - cost))
    return Result.success(
      cur.copy(
        speciesCandies = nextCandies,
        activeEvolutions = cur.activeEvolutions + task,
      )
    )
  }

  fun accelerateEvolutionWithRareCandy(
    state: PokeGameState,
    taskId: String,
    nowMillis: Long = System.currentTimeMillis(),
  ): Result<PokeGameState> {
    if (state.inventory.rareCandies <= 0) {
      return Result.failure(IllegalStateException("Нет Редких конфет (выполните квест дня)"))
    }
    val task = state.activeEvolutions.firstOrNull { it.id == taskId }
      ?: return Result.failure(IllegalStateException("Камера эволюции не найдена"))

    val updatedTasks =
      state.activeEvolutions.map {
        if (it.id == taskId) {
          it.copy(completesAtMillis = (it.completesAtMillis - RARE_CANDY_BOOST_MS).coerceAtLeast(nowMillis))
        } else {
          it
        }
      }
    val afterUse =
      state.copy(
        activeEvolutions = updatedTasks,
        inventory = state.inventory.copy(rareCandies = state.inventory.rareCandies - 1),
      )
    return Result.success(maybeAutoSpawn(afterUse, nowMillis))
  }

  /**
   * Interactive widget or in-app pet/tap reaction: boosts friendship, advances daily quest,
   * grants +5 XP and +1 family candy every 5 pets!
   */
  fun reactToTapOrPet(state: PokeGameState, nowMillis: Long = System.currentTimeMillis()): PokeGameState {
    var cur = normalizeDailyQuests(state, nowMillis)
    val activeDex = cur.screensaverDexNumber
    val existing = cur.caughtEntries[activeDex]
    val nextTapCount = cur.lastTapCount + 1

    val updatedEntries =
      if (existing != null) {
        cur.caughtEntries + (
          activeDex to existing.copy(
            friendship = (existing.friendship + 3).coerceAtMost(100),
            lastPetAtMillis = nowMillis,
          )
        )
      } else {
        cur.caughtEntries
      }

    val root = familyRootDex(activeDex)
    val bonusCandy = if (nextTapCount % 5 == 0) 1 else 0
    val updatedCandies =
      if (bonusCandy > 0) {
        cur.speciesCandies + (root to ((cur.speciesCandies[root] ?: 0) + bonusCandy))
      } else {
        cur.speciesCandies
      }

    cur = addTrainerXp(cur, 5)
    return cur.copy(
      caughtEntries = updatedEntries,
      speciesCandies = updatedCandies,
      lastTapReactionAtMillis = nowMillis,
      lastTapCount = nextTapCount,
      quests = cur.quests.copy(petClicksToday = cur.quests.petClicksToday + 1),
    )
  }

  fun feedBerry(state: PokeGameState, useRazz: Boolean, nowMillis: Long = System.currentTimeMillis()): Result<PokeGameState> {
    var cur = normalizeDailyQuests(state, nowMillis)
    if (useRazz && cur.inventory.razzBerries <= 0) {
      return Result.failure(IllegalStateException("Ягоды Малины закончились"))
    }
    if (!useRazz && cur.inventory.pinapBerries <= 0) {
      return Result.failure(IllegalStateException("Ягоды Пинап закончились"))
    }

    val activeDex = cur.screensaverDexNumber
    val existing = cur.caughtEntries[activeDex]
    val updatedEntries =
      if (existing != null) {
        cur.caughtEntries + (
          activeDex to existing.copy(
            friendship = (existing.friendship + 10).coerceAtMost(100),
            lastFedAtMillis = nowMillis,
          )
        )
      } else {
        cur.caughtEntries
      }

    val root = familyRootDex(activeDex)
    val extraCandy = if (!useRazz) 1 else 0
    val updatedCandies =
      if (extraCandy > 0) {
        cur.speciesCandies + (root to ((cur.speciesCandies[root] ?: 0) + extraCandy))
      } else {
        cur.speciesCandies
      }

    val nextInventory =
      if (useRazz) {
        cur.inventory.copy(razzBerries = cur.inventory.razzBerries - 1)
      } else {
        cur.inventory.copy(pinapBerries = cur.inventory.pinapBerries - 1)
      }

    cur = addTrainerXp(cur, 15)
    return Result.success(
      cur.copy(
        caughtEntries = updatedEntries,
        speciesCandies = updatedCandies,
        inventory = nextInventory,
        razzBoostActive = cur.razzBoostActive || useRazz,
        lastTapReactionAtMillis = nowMillis,
        quests = cur.quests.copy(feedCountToday = cur.quests.feedCountToday + 1),
      )
    )
  }

  fun acknowledgeCaught(state: PokeGameState): PokeGameState =
    state.copy(justCaughtDexNumber = null, justCaughtAtMillis = 0L)

  fun dismissEvolutionReveal(state: PokeGameState): PokeGameState =
    state.copy(pendingEvolutionRevealDex = null)

  fun markAllNotificationsRead(state: PokeGameState): PokeGameState =
    state.copy(notifications = state.notifications.map { it.copy(isRead = true) })

  fun setScreensaverPokemon(state: PokeGameState, dexNumber: Int): PokeGameState {
    if (!state.caughtEntries.containsKey(dexNumber)) return state
    return state.copy(
      screensaverDexNumber = dexNumber,
      justCaughtDexNumber = null,
      justCaughtAtMillis = 0L,
    )
  }

  /**
   * Computes time-of-day, battery, charging, temperature, weather, and interactive tap behavior.
   * Rules requested:
   *  - 23:00 .. 07:00 -> Pokémon sleeps (unless woken by tap reaction)
   *  - Battery < 30% (and not charging) -> Pokémon cries / worries
   *  - Battery > 60% (or charging) -> Releases hearts more often & joyful moods
   *  - Weather (Rain/Storm/Snow/Clear/Cloudy) -> Reacts by weather + Pokémon elemental affinity
   */
  fun evaluateCondition(
    state: PokeGameState,
    batteryPercent: Int,
    isCharging: Boolean,
    phoneTempCelsius: Float,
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

    val activeDex = state.wildSpawnDexNumber ?: state.justCaughtDexNumber ?: state.screensaverDexNumber
    val poke = findByDex(activeDex)
    val isNightSleep = timePhase == DayTimePhase.NIGHT
    val lowBatteryCry = batteryPercent < 30 && !isCharging
    val heartBoost = batteryPercent > 60 || isCharging
    val isTapActive = (nowMillis - state.lastTapReactionAtMillis) in 0L..TAP_REACTION_DURATION_MS
    val readyEvoCount = state.activeEvolutions.count { nowMillis >= it.completesAtMillis }

    val weatherCond = state.weather.condition
    val isColdOrRain =
      weatherCond == WeatherCondition.RAIN ||
        weatherCond == WeatherCondition.STORM ||
        weatherCond == WeatherCondition.SNOW

    val dominantMood: ScreensaverMood
    val candidates: List<ScreensaverMood>
    val reason: String

    when {
      isTapActive -> {
        dominantMood = ScreensaverMood.TAP_REACT
        candidates = listOf(ScreensaverMood.TAP_REACT, ScreensaverMood.LOVE, ScreensaverMood.JUMP)
        reason = "Реакция на ваше нажатие · +дружба ♥"
      }
      lowBatteryCry -> {
        dominantMood = ScreensaverMood.CRY
        candidates = listOf(ScreensaverMood.CRY, ScreensaverMood.CRY, ScreensaverMood.SHIVER)
        reason = "Заряд $batteryPercent% (<30%) · переживает и просит зарядку"
      }
      isNightSleep -> {
        dominantMood = ScreensaverMood.SLEEP
        candidates =
          if (poke.type == PokemonType.GHOST || poke.type == PokemonType.PSYCHIC) {
            listOf(ScreensaverMood.SLEEP, ScreensaverMood.SLEEP, ScreensaverMood.PLAY)
          } else {
            listOf(ScreensaverMood.SLEEP)
          }
        reason = "Ночной режим (23:00–07:00) · ${poke.nameRu} сладко спит Zzz"
      }
      isCharging -> {
        dominantMood = ScreensaverMood.CHARGE
        candidates = listOf(ScreensaverMood.CHARGE, ScreensaverMood.LOVE, ScreensaverMood.JUMP, ScreensaverMood.PLAY)
        reason = "На зарядке ($batteryPercent%) · заряжен энергией ⚡♥"
      }
      weatherCond == WeatherCondition.SNOW || (isColdOrRain && poke.type == PokemonType.FIRE) -> {
        dominantMood = ScreensaverMood.SHIVER
        candidates = listOf(ScreensaverMood.SHIVER, ScreensaverMood.IDLE, ScreensaverMood.WALK)
        reason =
          if (weatherCond == WeatherCondition.SNOW) {
            "Снег (${state.weather.tempCelsius.toInt()}°C) · мёрзнет и жмётся к теплу"
          } else {
            "Дождь для огненного типа · ${poke.nameRu} прячется от капель"
          }
      }
      isColdOrRain && poke.type == PokemonType.WATER -> {
        dominantMood = ScreensaverMood.LOVE
        candidates = listOf(ScreensaverMood.LOVE, ScreensaverMood.PLAY, ScreensaverMood.JUMP, ScreensaverMood.LOVE)
        reason = "Дождливая погода · водный тип обожает дождь ♥"
      }
      heartBoost -> {
        dominantMood = ScreensaverMood.LOVE
        candidates = listOf(
          ScreensaverMood.LOVE,
          ScreensaverMood.LOVE,
          ScreensaverMood.PLAY,
          ScreensaverMood.JUMP,
          ScreensaverMood.SPIN,
          ScreensaverMood.WALK,
        )
        reason = "Заряд $batteryPercent% (>60%) · ${poke.nameRu} счастлив и шлёт сердечки ♥"
      }
      else -> {
        dominantMood = ScreensaverMood.WALK
        candidates = listOf(
          ScreensaverMood.WALK,
          ScreensaverMood.PLAY,
          ScreensaverMood.JUMP,
          ScreensaverMood.SPIN,
          if (timePhase == DayTimePhase.EVENING) ScreensaverMood.SLEEP else ScreensaverMood.LOVE,
        )
        reason = "${timePhase.label} · ${weatherCond.label} ${state.weather.tempCelsius.toInt()}°C"
      }
    }

    return PokemonConditionSnapshot(
      batteryPercent = batteryPercent,
      isCharging = isCharging,
      phoneTempCelsius = phoneTempCelsius,
      timePhase = timePhase,
      weather = state.weather,
      dominantMood = dominantMood,
      candidateMoods = candidates,
      reasonText = reason,
      heartBoost = heartBoost,
      lowBatteryCry = lowBatteryCry,
      isNightSleep = isNightSleep,
      isTapReactionActive = isTapActive,
      evolutionReadyCount = readyEvoCount,
    )
  }
}
