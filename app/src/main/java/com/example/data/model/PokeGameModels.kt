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
  COMMON("Обычный", 20),
  UNCOMMON("Необычный", 40),
  RARE("Редкий", 75),
  LEGENDARY("Легенда", 200),
}

@Serializable
enum class HabitatTheme(val label: String, val bgTopHex: Long, val bgBottomHex: Long) {
  NOTHING_MATRIX("Nothing Матрица", 0xFF141518L, 0xFF0A0B0DL),
  NOTHING_CRIMSON("Crimson Точка", 0xFF281013L, 0xFF0E0B0CL),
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
}

@Serializable
data class Gen1Pokemon(
  val dexNumber: Int,
  val nameRu: String,
  val nameEn: String,
  val type: PokemonType,
  val rarity: CreatureRarity,
)

@Serializable
data class CaughtPokemonEntry(
  val dexNumber: Int,
  val caughtCount: Int = 1,
  val firstCaughtAtMillis: Long = System.currentTimeMillis(),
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
  val justCaughtDexNumber: Int? = null,
  val justCaughtAtMillis: Long = 0L,
  val habitatTheme: HabitatTheme = HabitatTheme.NOTHING_MATRIX,
  val caughtEntries: Map<Int, CaughtPokemonEntry> =
    mapOf(1 to CaughtPokemonEntry(dexNumber = 1, caughtCount = 1)),
)
