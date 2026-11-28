package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.BatterySuiteState
import com.example.data.model.FrameStyle
import com.example.data.model.HabitatTheme
import com.example.data.model.HealthMetricsState
import com.example.data.model.MediaPlaybackState
import com.example.data.model.MediaSuiteState
import com.example.data.model.NothingClockState
import com.example.data.model.NothingNotesState
import com.example.data.model.NothingProgressState
import com.example.data.model.NothingQuickPanelState
import com.example.data.model.PhotoEntry
import com.example.data.model.PhotoFrameState
import com.example.data.model.PhotoSourceType
import com.example.data.model.PokeGameCatalog
import com.example.data.model.PokeGameState
import com.example.data.model.RotationInterval
import com.example.data.model.SpotifyPlaylistItem
import com.example.data.model.TrackedDeviceBattery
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
    val PHOTO_FRAME = stringPreferencesKey("photo_frame_state")
    val BATTERY_SUITE = stringPreferencesKey("battery_suite_state")
    val MEDIA_SUITE = stringPreferencesKey("media_suite_state")
    val HEALTH_METRICS = stringPreferencesKey("health_metrics_state")
    val POKE_GAME = stringPreferencesKey("poke_game_gen1_v2_state")
    val NOTHING_NOTES = stringPreferencesKey("nothing_notes_state")
    val NOTHING_PROGRESS = stringPreferencesKey("nothing_progress_state")
    val NOTHING_QUICK = stringPreferencesKey("nothing_quick_state")
    val NOTHING_CLOCK = stringPreferencesKey("nothing_clock_state")
  }

  private fun defaultPhotoState(): PhotoFrameState =
    PhotoFrameState(
      photos =
        listOf(
          PhotoEntry(
            id = "bundled_alpine",
            title = "Альпийский рассвет",
            sourceType = PhotoSourceType.BUNDLED,
            drawableName = "img_frame_alpine",
          ),
          PhotoEntry(
            id = "bundled_botanical",
            title = "Утро в саду Киото",
            sourceType = PhotoSourceType.BUNDLED,
            drawableName = "img_frame_botanical",
          ),
          PhotoEntry(
            id = "bundled_cosmos",
            title = "Каньон под Млечным Путём",
            sourceType = PhotoSourceType.BUNDLED,
            drawableName = "img_frame_cosmos",
          ),
        ),
      currentIndex = 0,
      interval = RotationInterval.ONE_HOUR,
      frameStyle = FrameStyle.EDITORIAL,
    )

  private fun defaultMediaState(): MediaSuiteState =
    MediaSuiteState(
      playback = MediaPlaybackState(),
      playlists =
        listOf(
          SpotifyPlaylistItem(
            id = "sp_lofi",
            title = "Lo-Fi Beats",
            subtitle = "Spotify · Focus & Chill",
            spotifyUri = "spotify:playlist:37i9dQZF1DWWQRwui0ExPn",
            webUrl = "https://open.spotify.com/playlist/37i9dQZF1DWWQRwui0ExPn",
            accentHex = 0xFFD71921L,
          ),
          SpotifyPlaylistItem(
            id = "sp_hits",
            title = "Today's Top Hits",
            subtitle = "Spotify · Pop & Electronic",
            spotifyUri = "spotify:playlist:37i9dQZF1DXcBWIGoYBM5M",
            webUrl = "https://open.spotify.com/playlist/37i9dQZF1DXcBWIGoYBM5M",
            accentHex = 0xFFF3F3F1L,
          ),
          SpotifyPlaylistItem(
            id = "sp_synth",
            title = "Night Rider Synth",
            subtitle = "Spotify · Retrowave Drive",
            spotifyUri = "spotify:playlist:37i9dQZF1DXdLEN7aqioXM",
            webUrl = "https://open.spotify.com/playlist/37i9dQZF1DXdLEN7aqioXM",
            accentHex = 0xFFD71921L,
          ),
          SpotifyPlaylistItem(
            id = "sp_workout",
            title = "Beast Mode",
            subtitle = "Spotify · Fitbit Cardio",
            spotifyUri = "spotify:playlist:37i9dQZF1DX76Wlfdnj7AP",
            webUrl = "https://open.spotify.com/playlist/37i9dQZF1DX76Wlfdnj7AP",
            accentHex = 0xFF1DB954L,
          ),
        ),
    )

  val photoFrameFlow: Flow<PhotoFrameState> =
    context.suiteDataStore.data.map { prefs ->
      prefs[Keys.PHOTO_FRAME]?.let { runCatching { json.decodeFromString<PhotoFrameState>(it) }.getOrNull() }
        ?: defaultPhotoState()
    }

  val batterySuiteFlow: Flow<BatterySuiteState> =
    context.suiteDataStore.data.map { prefs ->
      prefs[Keys.BATTERY_SUITE]?.let { runCatching { json.decodeFromString<BatterySuiteState>(it) }.getOrNull() }
        ?: BatterySuiteState()
    }

  val mediaSuiteFlow: Flow<MediaSuiteState> =
    context.suiteDataStore.data.map { prefs ->
      prefs[Keys.MEDIA_SUITE]?.let { runCatching { json.decodeFromString<MediaSuiteState>(it) }.getOrNull() }
        ?: defaultMediaState()
    }

  val healthMetricsFlow: Flow<HealthMetricsState> =
    context.suiteDataStore.data.map { prefs ->
      prefs[Keys.HEALTH_METRICS]?.let { runCatching { json.decodeFromString<HealthMetricsState>(it) }.getOrNull() }
        ?: HealthMetricsState()
    }

  val pokeGameFlow: Flow<PokeGameState> =
    context.suiteDataStore.data.map { prefs ->
      prefs[Keys.POKE_GAME]?.let { runCatching { json.decodeFromString<PokeGameState>(it) }.getOrNull() }
        ?: PokeGameState()
    }

  val nothingNotesFlow: Flow<NothingNotesState> =
    context.suiteDataStore.data.map { prefs ->
      prefs[Keys.NOTHING_NOTES]?.let { runCatching { json.decodeFromString<NothingNotesState>(it) }.getOrNull() }
        ?: NothingNotesState()
    }

  val nothingProgressFlow: Flow<NothingProgressState> =
    context.suiteDataStore.data.map { prefs ->
      prefs[Keys.NOTHING_PROGRESS]?.let { runCatching { json.decodeFromString<NothingProgressState>(it) }.getOrNull() }
        ?: NothingProgressState()
    }

  val nothingQuickFlow: Flow<NothingQuickPanelState> =
    context.suiteDataStore.data.map { prefs ->
      prefs[Keys.NOTHING_QUICK]?.let { runCatching { json.decodeFromString<NothingQuickPanelState>(it) }.getOrNull() }
        ?: NothingQuickPanelState()
    }

  val nothingClockFlow: Flow<NothingClockState> =
    context.suiteDataStore.data.map { prefs ->
      prefs[Keys.NOTHING_CLOCK]?.let { runCatching { json.decodeFromString<NothingClockState>(it) }.getOrNull() }
        ?: NothingClockState()
    }

  suspend fun getPhotoFrameState(): PhotoFrameState = photoFrameFlow.first()
  suspend fun getBatterySuiteState(): BatterySuiteState = batterySuiteFlow.first()
  suspend fun getMediaSuiteState(): MediaSuiteState = mediaSuiteFlow.first()
  suspend fun getHealthMetricsState(): HealthMetricsState = healthMetricsFlow.first()
  suspend fun getPokeGameState(): PokeGameState = pokeGameFlow.first()
  suspend fun getNothingNotesState(): NothingNotesState = nothingNotesFlow.first()
  suspend fun getNothingProgressState(): NothingProgressState = nothingProgressFlow.first()
  suspend fun getNothingQuickState(): NothingQuickPanelState = nothingQuickFlow.first()
  suspend fun getNothingClockState(): NothingClockState = nothingClockFlow.first()

  suspend fun updatePhotoFrame(transform: (PhotoFrameState) -> PhotoFrameState): PhotoFrameState {
    var updated = defaultPhotoState()
    context.suiteDataStore.edit { prefs ->
      val current =
        prefs[Keys.PHOTO_FRAME]?.let { runCatching { json.decodeFromString<PhotoFrameState>(it) }.getOrNull() }
          ?: defaultPhotoState()
      updated = transform(current)
      prefs[Keys.PHOTO_FRAME] = json.encodeToString(updated)
    }
    return updated
  }

  suspend fun updateBatterySuite(transform: (BatterySuiteState) -> BatterySuiteState): BatterySuiteState {
    var updated = BatterySuiteState()
    context.suiteDataStore.edit { prefs ->
      val current =
        prefs[Keys.BATTERY_SUITE]?.let { runCatching { json.decodeFromString<BatterySuiteState>(it) }.getOrNull() }
          ?: BatterySuiteState()
      updated = transform(current)
      prefs[Keys.BATTERY_SUITE] = json.encodeToString(updated)
    }
    return updated
  }

  suspend fun mergeBatteryDevices(
    freshDevices: List<TrackedDeviceBattery>,
    bluetoothGranted: Boolean,
    phoneTempCelsius: Float,
  ): BatterySuiteState {
    return updateBatterySuite { prev ->
      val existingById = prev.devices.associateBy { it.id }
      val merged =
        freshDevices.map { fresh ->
          val old = existingById[fresh.id]
          if (old != null) {
            fresh.copy(
              category = old.category,
              pinnedToWidget = old.pinnedToWidget,
              batteryPercent = fresh.batteryPercent ?: old.batteryPercent,
            )
          } else {
            fresh
          }
        }
      prev.copy(
        devices = merged,
        bluetoothPermissionGranted = bluetoothGranted,
        phoneTempCelsius = phoneTempCelsius,
        lastUpdatedMillis = System.currentTimeMillis(),
      )
    }
  }

  suspend fun updateMediaSuite(transform: (MediaSuiteState) -> MediaSuiteState): MediaSuiteState {
    var updated = defaultMediaState()
    context.suiteDataStore.edit { prefs ->
      val current =
        prefs[Keys.MEDIA_SUITE]?.let { runCatching { json.decodeFromString<MediaSuiteState>(it) }.getOrNull() }
          ?: defaultMediaState()
      updated = transform(current)
      prefs[Keys.MEDIA_SUITE] = json.encodeToString(updated)
    }
    return updated
  }

  suspend fun updateHealthMetrics(transform: (HealthMetricsState) -> HealthMetricsState): HealthMetricsState {
    var updated = HealthMetricsState()
    context.suiteDataStore.edit { prefs ->
      val current =
        prefs[Keys.HEALTH_METRICS]?.let { runCatching { json.decodeFromString<HealthMetricsState>(it) }.getOrNull() }
          ?: HealthMetricsState()
      updated = transform(current)
      prefs[Keys.HEALTH_METRICS] = json.encodeToString(updated)
    }
    return updated
  }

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

  suspend fun updateNothingNotes(transform: (NothingNotesState) -> NothingNotesState): NothingNotesState {
    var updated = NothingNotesState()
    context.suiteDataStore.edit { prefs ->
      val current =
        prefs[Keys.NOTHING_NOTES]?.let { runCatching { json.decodeFromString<NothingNotesState>(it) }.getOrNull() }
          ?: NothingNotesState()
      updated = transform(current)
      prefs[Keys.NOTHING_NOTES] = json.encodeToString(updated)
    }
    return updated
  }

  suspend fun updateNothingProgress(transform: (NothingProgressState) -> NothingProgressState): NothingProgressState {
    var updated = NothingProgressState()
    context.suiteDataStore.edit { prefs ->
      val current =
        prefs[Keys.NOTHING_PROGRESS]?.let { runCatching { json.decodeFromString<NothingProgressState>(it) }.getOrNull() }
          ?: NothingProgressState()
      updated = transform(current)
      prefs[Keys.NOTHING_PROGRESS] = json.encodeToString(updated)
    }
    return updated
  }

  suspend fun updateNothingQuick(transform: (NothingQuickPanelState) -> NothingQuickPanelState): NothingQuickPanelState {
    var updated = NothingQuickPanelState()
    context.suiteDataStore.edit { prefs ->
      val current =
        prefs[Keys.NOTHING_QUICK]?.let { runCatching { json.decodeFromString<NothingQuickPanelState>(it) }.getOrNull() }
          ?: NothingQuickPanelState()
      updated = transform(current)
      prefs[Keys.NOTHING_QUICK] = json.encodeToString(updated)
    }
    return updated
  }

  suspend fun updateNothingClock(transform: (NothingClockState) -> NothingClockState): NothingClockState {
    var updated = NothingClockState()
    context.suiteDataStore.edit { prefs ->
      val current =
        prefs[Keys.NOTHING_CLOCK]?.let { runCatching { json.decodeFromString<NothingClockState>(it) }.getOrNull() }
          ?: NothingClockState()
      updated = transform(current)
      prefs[Keys.NOTHING_CLOCK] = json.encodeToString(updated)
    }
    return updated
  }
}
