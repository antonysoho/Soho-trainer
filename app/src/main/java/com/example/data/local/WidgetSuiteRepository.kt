package com.example.data.local

import android.content.Context
import android.net.Uri
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.CaughtPokemonEntry
import com.example.data.model.HabitatTheme
import com.example.data.model.PokeBackupEnvelope
import com.example.data.model.PokeGameCatalog
import com.example.data.model.PokeGameState
import com.example.data.model.PokemonHat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

private val Context.suiteDataStore: DataStore<Preferences> by preferencesDataStore(name = "nothing_pixel_widgets_v2")

class WidgetSuiteRepository(private val context: Context) {

  private val json = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
    prettyPrint = true
  }

  private object Keys {
    val POKE_GAME = stringPreferencesKey("poke_game_gen1_v2_state")
  }

  val pokeGameFlow: Flow<PokeGameState> =
    context.suiteDataStore.data.map { prefs ->
      prefs[Keys.POKE_GAME]?.let { runCatching { json.decodeFromString<PokeGameState>(it) }.getOrNull() }
        ?: PokeGameState()
    }

  suspend fun getPokeGameState(): PokeGameState = pokeGameFlow.first()

  suspend fun updatePokeGame(transform: (PokeGameState) -> PokeGameState): PokeGameState {
    var updated = PokeGameState()
    context.suiteDataStore.edit { prefs ->
      val current =
        prefs[Keys.POKE_GAME]?.let { runCatching { json.decodeFromString<PokeGameState>(it) }.getOrNull() }
          ?: PokeGameState()
      updated = transform(current)
      prefs[Keys.POKE_GAME] = json.encodeToString(updated)
    }
    return updated
  }

  suspend fun setHabitatTheme(theme: HabitatTheme): PokeGameState =
    updatePokeGame { it.copy(habitatTheme = theme) }

  suspend fun setLanguage(lang: com.example.data.model.AppLanguage): PokeGameState =
    updatePokeGame { it.copy(language = lang, hasSelectedLanguage = true) }

  suspend fun setScreensaverPokemon(dexNumber: Int): PokeGameState =
    updatePokeGame { PokeGameCatalog.setScreensaverPokemon(it, dexNumber) }

  suspend fun setEquippedHat(hat: PokemonHat): PokeGameState =
    updatePokeGame { PokeGameCatalog.equipHat(it, hat) }

  suspend fun markScreenOff(nowMillis: Long = System.currentTimeMillis()): PokeGameState =
    updatePokeGame { cur ->
      if (cur.lastScreenOffAtMillis == 0L) cur.copy(lastScreenOffAtMillis = nowMillis) else cur
    }

  suspend fun markScreenOn(nowMillis: Long = System.currentTimeMillis()): PokeGameState =
    updatePokeGame { cur ->
      if (cur.lastScreenOffAtMillis <= 0L) return@updatePokeGame cur
      val duration = (nowMillis - cur.lastScreenOffAtMillis).coerceAtLeast(0L)
      val nextLongest = maxOf(cur.longestScreenOffMs, duration)
      val nextBonus = maxOf(cur.currentScreenOffBonusMs, duration)
      PokeGameCatalog.evaluateAchievements(
        cur.copy(
          lastScreenOffAtMillis = 0L,
          currentScreenOffBonusMs = nextBonus,
          longestScreenOffMs = nextLongest,
        ),
        nowMillis,
      )
    }

  suspend fun exportBackupToUri(uri: Uri): Result<Int> =
    withContext(Dispatchers.IO) {
      runCatching {
        val state = getPokeGameState()
        val envelope =
          PokeBackupEnvelope(
            formatVersion = 2,
            exportedAtMillis = System.currentTimeMillis(),
            appName = "Soho trainer",
            state = state,
          )
        val payload = json.encodeToString(envelope)
        context.contentResolver.openOutputStream(uri)?.use { out ->
          out.write(payload.toByteArray(Charsets.UTF_8))
          out.flush()
        } ?: error("Не удалось открыть файл для записи / Failed to open file")
        state.caughtEntries.size
      }
    }

  suspend fun importBackupFromUri(uri: Uri): Result<PokeGameState> =
    withContext(Dispatchers.IO) {
      runCatching {
        val rawText =
          context.contentResolver.openInputStream(uri)?.use { input ->
            input.readBytes().toString(Charsets.UTF_8)
          } ?: error("Не удалось прочитать файл бэкапа / Failed to read backup")

        val decodedState =
          runCatching { json.decodeFromString<PokeBackupEnvelope>(rawText).state }.getOrNull()
            ?: runCatching { json.decodeFromString<PokeGameState>(rawText) }.getOrNull()
            ?: error("Некорректный файл бэкапа Soho trainer / Invalid backup file")

        // Guarantee starter #001 & clean state
        val guaranteedEntries =
          if (decodedState.caughtEntries.containsKey(1)) {
            decodedState.caughtEntries
          } else {
            decodedState.caughtEntries + (1 to CaughtPokemonEntry(dexNumber = 1, caughtCount = 1))
          }
        val validScreensaver =
          if (guaranteedEntries.containsKey(decodedState.screensaverDexNumber)) {
            decodedState.screensaverDexNumber
          } else {
            1
          }

        val normalized =
          PokeGameCatalog.maybeAutoSpawn(
            decodedState.copy(
              screensaverDexNumber = validScreensaver,
              caughtEntries = guaranteedEntries,
              wildSpawnDexNumber = null,
            )
          )
        updatePokeGame { normalized }
      }
    }
}
