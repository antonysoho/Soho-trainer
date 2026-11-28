package com.example.data.model

import kotlin.random.Random

object PokeGameCatalog {

  // Fair random spawn window: between 60 minutes and 180 minutes (1-3 hours)
  const val MIN_SPAWN_INTERVAL_MS = 60L * 60L * 1000L
  const val MAX_SPAWN_INTERVAL_MS = 180L * 60L * 1000L
  const val CAUGHT_BANNER_DURATION_MS = 3_500L

  private fun p(dex: Int, ru: String, en: String, type: PokemonType, rarity: CreatureRarity = CreatureRarity.COMMON) =
    Gen1Pokemon(dex, ru, en, type, rarity)

  val gen1List: List<Gen1Pokemon> =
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

  private val byDex = gen1List.associateBy { it.dexNumber }

  fun findByDex(dexNumber: Int): Gen1Pokemon = byDex[dexNumber] ?: byDex.getValue(1)

  fun xpForNextLevel(level: Int): Int = 100 + (level - 1) * 60

  fun computeNextRandomSpawnTime(nowMillis: Long): Long {
    val delayMs = Random.nextLong(MIN_SPAWN_INTERVAL_MS, MAX_SPAWN_INTERVAL_MS + 1L)
    return nowMillis + delayMs
  }

  fun spawnWildPokemon(state: PokeGameState, nowMillis: Long = System.currentTimeMillis()): PokeGameState {
    val roll = Random.nextFloat()
    val pool =
      when {
        roll < 0.04f -> gen1List.filter { it.rarity == CreatureRarity.LEGENDARY }
        roll < 0.20f -> gen1List.filter { it.rarity == CreatureRarity.RARE }
        roll < 0.50f -> gen1List.filter { it.rarity == CreatureRarity.UNCOMMON }
        else -> gen1List.filter { it.rarity == CreatureRarity.COMMON }
      }
    val chosen = pool.random()
    return state.copy(
      wildSpawnDexNumber = chosen.dexNumber,
      wildSpawnedAtMillis = nowMillis,
      justCaughtDexNumber = null,
      justCaughtAtMillis = 0L,
      nextSpawnAtMillis = computeNextRandomSpawnTime(nowMillis),
    )
  }

  /**
   * Reconciles expired "just caught" notifications back to the screensaver and
   * schedules/triggers fair random wild Pokemon encounters (1-3 hours interval).
   */
  fun maybeAutoSpawn(state: PokeGameState, nowMillis: Long = System.currentTimeMillis()): PokeGameState {
    var cur = state

    // Automatically return to screensaver if caught banner elapsed
    if (cur.justCaughtDexNumber != null && (nowMillis - cur.justCaughtAtMillis) >= CAUGHT_BANNER_DURATION_MS) {
      cur = cur.copy(justCaughtDexNumber = null, justCaughtAtMillis = 0L)
    }

    // If a wild encounter or short caught banner is active, keep it untouched
    if (cur.wildSpawnDexNumber != null || cur.justCaughtDexNumber != null) {
      return cur
    }

    // First-ever initialization: start peacefully on Bulbasaur screensaver and schedule first random spawn!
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
   * 1-tap catch directly from the widget! Starts the next random 1-3h spawn timer immediately.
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

    val xpGain = pokemon.rarity.xpReward + (if (prev == null) 40 else 0)
    var level = state.trainerLevel
    var xp = state.trainerXp + xpGain
    while (xp >= xpForNextLevel(level)) {
      xp -= xpForNextLevel(level)
      level += 1
    }

    return state.copy(
      trainerLevel = level,
      trainerXp = xp,
      totalCaught = state.totalCaught + 1,
      wildSpawnDexNumber = null,
      wildSpawnedAtMillis = 0L,
      nextSpawnAtMillis = computeNextRandomSpawnTime(nowMillis),
      justCaughtDexNumber = wildDex,
      justCaughtAtMillis = nowMillis,
      caughtEntries = state.caughtEntries + (wildDex to newEntry),
    )
  }

  fun acknowledgeCaught(state: PokeGameState): PokeGameState {
    return state.copy(justCaughtDexNumber = null, justCaughtAtMillis = 0L)
  }

  fun setScreensaverPokemon(state: PokeGameState, dexNumber: Int): PokeGameState {
    if (!state.caughtEntries.containsKey(dexNumber)) return state
    return state.copy(
      screensaverDexNumber = dexNumber,
      justCaughtDexNumber = null,
      justCaughtAtMillis = 0L,
    )
  }
}
