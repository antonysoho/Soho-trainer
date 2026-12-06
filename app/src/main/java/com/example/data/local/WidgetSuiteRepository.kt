package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.HabitatTheme
import com.example.data.model.PokeGameCatalog
import com.example.data.model.PokeGameState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json

private val Context.suiteDataStore: DataStore<Preferences> by preferencesDataStore(name = "nothing_pixel_widgets_v2")

class WidgetSuiteRepository(private val context: Context) {

  private val json = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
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

  suspend fun setScreensaverPokemon(dexNumber: Int): PokeGameState =
    updatePokeGame { PokeGameCatalog.setScreensaverPokemon(it, dexNumber) }
}
