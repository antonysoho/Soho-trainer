package com.example.ui

import android.app.Application
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.WidgetSuiteRepository
import com.example.data.model.BatterySuiteState
import com.example.data.model.DeviceCategory
import com.example.data.model.FrameStyle
import com.example.data.model.HabitatTheme
import com.example.data.model.HealthMetricsState
import com.example.data.model.MediaSuiteState
import com.example.data.model.NothingClockState
import com.example.data.model.NothingNoteItem
import com.example.data.model.NothingNotesState
import com.example.data.model.NothingProgressMode
import com.example.data.model.NothingProgressState
import com.example.data.model.NothingQuickActionType
import com.example.data.model.NothingQuickPanelState
import com.example.data.model.PhotoEntry
import com.example.data.model.PhotoFrameState
import com.example.data.model.PhotoSourceType
import com.example.data.model.PokeGameCatalog
import com.example.data.model.PokeGameState
import com.example.data.model.RotationInterval
import com.example.data.model.SpotifyPlaylistItem
import com.example.services.DeviceBatteryReader
import com.example.services.HealthConnectBridge
import com.example.services.MediaControlBridge
import com.example.services.PhotoCloudSyncService
import com.example.services.PokemonSpriteService
import com.example.services.WidgetWorkScheduler
import com.example.widgets.WidgetUpdateCoordinator
import java.util.UUID
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class WidgetSizePreview(val label: String, val cells: String) {
  TINY_1X1("1×1", "Плитка"),
  COMPACT("2×2", "Компакт"),
  WIDE("4×2", "Полоса"),
  EXPANDED("4×4", "Полный"),
}

class PixelWidgetsViewModel(application: Application) : AndroidViewModel(application) {

  private val appContext = application.applicationContext
  private val repository = WidgetSuiteRepository(appContext)
  private val photoCloudSync = PhotoCloudSyncService(appContext)
  private val batteryReader = DeviceBatteryReader(appContext)
  val healthBridge = HealthConnectBridge(appContext)
  private val mediaBridge = MediaControlBridge(appContext)
  val pokemonSpriteService = PokemonSpriteService(appContext)

  val photoState: StateFlow<PhotoFrameState> =
    repository.photoFrameFlow.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue = PhotoFrameState(),
    )

  val batteryState: StateFlow<BatterySuiteState> =
    repository.batterySuiteFlow.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue = BatterySuiteState(),
    )

  val mediaState: StateFlow<MediaSuiteState> =
    repository.mediaSuiteFlow.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue = MediaSuiteState(),
    )

  val healthState: StateFlow<HealthMetricsState> =
    repository.healthMetricsFlow.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue = HealthMetricsState(),
    )

  val pokeState: StateFlow<PokeGameState> =
    repository.pokeGameFlow.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue = PokeGameState(),
    )

  val notesState: StateFlow<NothingNotesState> =
    repository.nothingNotesFlow.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue = NothingNotesState(),
    )

  val progressState: StateFlow<NothingProgressState> =
    repository.nothingProgressFlow.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue = NothingProgressState(),
    )

  val quickState: StateFlow<NothingQuickPanelState> =
    repository.nothingQuickFlow.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue = NothingQuickPanelState(),
    )

  val clockState: StateFlow<NothingClockState> =
    repository.nothingClockFlow.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue = NothingClockState(),
    )

  private val _previewSize = MutableStateFlow(WidgetSizePreview.EXPANDED)
  val previewSize: StateFlow<WidgetSizePreview> = _previewSize.asStateFlow()

  private val _statusBanner = MutableStateFlow<String?>(null)
  val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

  private val _isBusy = MutableStateFlow(false)
  val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

  init {
    refreshAllTelemetry()
    viewModelScope.launch {
      // Cache starter #001 Bulbasaur sprite immediately and reconcile any expired banner
      pokemonSpriteService.ensureSpriteCached(1)
      repository.updatePokeGame { PokeGameCatalog.maybeAutoSpawn(it) }
    }
  }

  fun clearBanner() {
    _statusBanner.value = null
  }

  fun setPreviewSize(size: WidgetSizePreview) {
    _previewSize.value = size
  }

  fun refreshAllTelemetry() {
    refreshBattery()
    refreshHealth()
    refreshMedia()
  }

  fun pinWidgetToHomeScreen(receiverClass: Class<*>, displayName: String) {
    val manager = AppWidgetManager.getInstance(appContext)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && manager.isRequestPinAppWidgetSupported) {
      val provider = ComponentName(appContext, receiverClass)
      val requested = manager.requestPinAppWidget(provider, null, null)
      _statusBanner.value =
        if (requested) {
          "Запрос на добавление «$displayName» отправлен лаунчеру Pixel"
        } else {
          "Добавьте «$displayName» через меню виджетов рабочего стола"
        }
    } else {
      _statusBanner.value = "Удерживайте палец на рабочем столе → Виджеты → $displayName"
    }
  }

  // --- Photo Frame Actions ---

  fun importGalleryPhotos(uris: List<Uri>, sourceType: PhotoSourceType) {
    if (uris.isEmpty()) return
    viewModelScope.launch {
      _isBusy.value = true
      val imported = uris.mapNotNull { photoCloudSync.importFromUri(it, sourceType) }
      if (imported.isNotEmpty()) {
        repository.updatePhotoFrame { prev ->
          val merged = prev.photos + imported
          prev.copy(
            photos = merged,
            currentIndex = prev.photos.size,
            cloudSyncStatus = "Добавлено фото: ${imported.size}",
          )
        }
        WidgetUpdateCoordinator.updatePhotoFrameWidget(appContext)
        _statusBanner.value = "Добавлено ${imported.size} фото в фоторамку"
      } else {
        _statusBanner.value = "Не удалось импортировать выбранные изображения"
      }
      _isBusy.value = false
    }
  }

  fun importCloudUrl(url: String, title: String) {
    viewModelScope.launch {
      _isBusy.value = true
      val result = photoCloudSync.importFromCloudUrl(url, title)
      result.onSuccess { entry ->
        repository.updatePhotoFrame { prev ->
          val updated = prev.photos + entry
          prev.copy(
            photos = updated,
            currentIndex = updated.lastIndex,
            cloudSyncStatus = "Облако подключено",
          )
        }
        WidgetUpdateCoordinator.updatePhotoFrameWidget(appContext)
        _statusBanner.value = "Облачное фото «${entry.title}» загружено"
      }.onFailure { err ->
        _statusBanner.value = err.message ?: "Ошибка загрузки облачного фото"
      }
      _isBusy.value = false
    }
  }

  fun syncCloudPhotosNow() {
    viewModelScope.launch {
      _isBusy.value = true
      val current = repository.getPhotoFrameState()
      val count = photoCloudSync.refreshCloudPhotos(current.photos)
      repository.updatePhotoFrame {
        it.copy(cloudSyncStatus = if (count > 0) "Обновлено $count из облака" else "Все облачные фото актуальны")
      }
      WidgetUpdateCoordinator.updatePhotoFrameWidget(appContext)
      _statusBanner.value = if (count > 0) "Синхронизировано $count облачных фото" else "Облачные фото актуальны"
      _isBusy.value = false
    }
  }

  fun stepPhoto(delta: Int) {
    viewModelScope.launch {
      repository.updatePhotoFrame { state ->
        if (state.photos.isEmpty()) return@updatePhotoFrame state
        val next = (state.currentIndex + delta + state.photos.size) % state.photos.size
        state.copy(currentIndex = next, lastRotatedAt = System.currentTimeMillis())
      }
      WidgetUpdateCoordinator.updatePhotoFrameWidget(appContext)
    }
  }

  fun selectPhotoIndex(index: Int) {
    viewModelScope.launch {
      repository.updatePhotoFrame { state ->
        if (index !in state.photos.indices) return@updatePhotoFrame state
        state.copy(currentIndex = index, lastRotatedAt = System.currentTimeMillis())
      }
      WidgetUpdateCoordinator.updatePhotoFrameWidget(appContext)
    }
  }

  fun removePhoto(entry: PhotoEntry) {
    viewModelScope.launch {
      photoCloudSync.deleteCachedFile(entry)
      repository.updatePhotoFrame { state ->
        val remaining = state.photos.filterNot { it.id == entry.id }
        val safeIdx = if (remaining.isEmpty()) 0 else state.currentIndex.coerceIn(0, remaining.lastIndex)
        state.copy(photos = remaining, currentIndex = safeIdx)
      }
      WidgetUpdateCoordinator.updatePhotoFrameWidget(appContext)
    }
  }

  fun setRotationInterval(interval: RotationInterval) {
    viewModelScope.launch {
      repository.updatePhotoFrame { it.copy(interval = interval) }
      WidgetWorkScheduler.schedulePhotoRotation(appContext, interval)
      WidgetUpdateCoordinator.updatePhotoFrameWidget(appContext)
      _statusBanner.value = "Расписание смены: ${interval.label}"
    }
  }

  fun setShuffle(enabled: Boolean) {
    viewModelScope.launch {
      repository.updatePhotoFrame { it.copy(shuffle = enabled) }
      WidgetUpdateCoordinator.updatePhotoFrameWidget(appContext)
    }
  }

  fun setFrameStyle(style: FrameStyle) {
    viewModelScope.launch {
      repository.updatePhotoFrame { it.copy(frameStyle = style) }
      WidgetUpdateCoordinator.updatePhotoFrameWidget(appContext)
    }
  }

  // --- Battery Actions ---

  fun refreshBattery() {
    viewModelScope.launch {
      val snapshot = batteryReader.readAllDevices()
      repository.mergeBatteryDevices(
        freshDevices = snapshot.devices,
        bluetoothGranted = snapshot.bluetoothGranted,
        phoneTempCelsius = snapshot.phoneTempCelsius,
      )
      WidgetUpdateCoordinator.updateBatteryWidget(appContext)
    }
  }

  fun toggleDevicePinned(deviceId: String) {
    viewModelScope.launch {
      repository.updateBatterySuite { prev ->
        prev.copy(
          devices =
            prev.devices.map { d ->
              if (d.id == deviceId) d.copy(pinnedToWidget = !d.pinnedToWidget) else d
            }
        )
      }
      WidgetUpdateCoordinator.updateBatteryWidget(appContext)
    }
  }

  fun updateDeviceCategory(deviceId: String, category: DeviceCategory) {
    viewModelScope.launch {
      repository.updateBatterySuite { prev ->
        prev.copy(
          devices =
            prev.devices.map { d ->
              if (d.id == deviceId) d.copy(category = category) else d
            }
        )
      }
      WidgetUpdateCoordinator.updateBatteryWidget(appContext)
    }
  }

  // --- Media & Spotify Actions ---

  fun refreshMedia() {
    viewModelScope.launch {
      mediaBridge.syncActiveMediaSession()
    }
  }

  fun mediaPlayPause() {
    viewModelScope.launch { mediaBridge.togglePlayPause() }
  }

  fun mediaNext() {
    viewModelScope.launch { mediaBridge.skipNext() }
  }

  fun mediaPrevious() {
    viewModelScope.launch { mediaBridge.skipPrevious() }
  }

  fun openNotificationAccessSettings() {
    val intent =
      Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
    runCatching { appContext.startActivity(intent) }
  }

  fun addSpotifyPlaylist(urlOrUri: String) {
    viewModelScope.launch {
      _isBusy.value = true
      val res = mediaBridge.addSpotifyPlaylistByUrl(urlOrUri)
      res.onSuccess { item ->
        _statusBanner.value = "Плейлист «${item.title}» добавлен"
      }.onFailure { err ->
        _statusBanner.value = err.message ?: "Не удалось распознать ссылку Spotify"
      }
      _isBusy.value = false
    }
  }

  fun launchSpotifyPlaylist(item: SpotifyPlaylistItem) {
    viewModelScope.launch {
      repository.updateMediaSuite { prev ->
        prev.copy(playback = prev.playback.copy(activePlaylistId = item.id))
      }
      mediaBridge.launchSpotifyPlaylist(item)
      WidgetUpdateCoordinator.updateMediaWidget(appContext)
    }
  }

  fun togglePlaylistPinned(playlistId: String) {
    viewModelScope.launch {
      repository.updateMediaSuite { prev ->
        prev.copy(
          playlists =
            prev.playlists.map { p ->
              if (p.id == playlistId) p.copy(isPinned = !p.isPinned) else p
            }
        )
      }
      WidgetUpdateCoordinator.updateMediaWidget(appContext)
    }
  }

  // --- Health Connect & Fitbit Actions ---

  fun refreshHealth() {
    viewModelScope.launch {
      val metrics = healthBridge.readFitbitAndHealthMetrics()
      repository.updateHealthMetrics { metrics }
      WidgetUpdateCoordinator.updateHealthWidget(appContext)
    }
  }

  fun openFitbitApp() = healthBridge.openFitbitOrInstall()

  fun openHealthConnect() = healthBridge.openHealthConnectSettings()

  // --- Gen-1 Pokemon Fair Random 1-Tap Catch & Animated Screensaver Actions ---

  fun pokeCatchWild() {
    viewModelScope.launch {
      val updated = repository.updatePokeGame { PokeGameCatalog.catchWildPokemon(it) }
      val caughtDex = updated.justCaughtDexNumber ?: return@launch
      pokemonSpriteService.ensureSpriteCached(caughtDex)
      val p = PokeGameCatalog.findByDex(caughtDex)
      _statusBanner.value = "Пойман #${caughtDex.toString().padStart(3, '0')} ${p.nameRu}!"
      WidgetUpdateCoordinator.updatePokeWidget(appContext)

      delay(2_200L)
      val restored =
        repository.updatePokeGame { cur ->
          if (cur.justCaughtDexNumber == caughtDex) PokeGameCatalog.acknowledgeCaught(cur) else cur
        }
      pokemonSpriteService.ensureSpriteCached(restored.screensaverDexNumber)
      WidgetUpdateCoordinator.updatePokeWidget(appContext)
    }
  }

  fun pokeAcknowledgeCaught() {
    viewModelScope.launch {
      repository.updatePokeGame { PokeGameCatalog.acknowledgeCaught(it) }
      WidgetUpdateCoordinator.updatePokeWidget(appContext)
    }
  }

  fun pokeWidgetTap() {
    val cur = pokeState.value
    when {
      cur.wildSpawnDexNumber != null -> pokeCatchWild()
      cur.justCaughtDexNumber != null -> pokeAcknowledgeCaught()
      else -> {
        val nextMin = ((cur.nextSpawnAtMillis - System.currentTimeMillis()) / 60_000L).coerceAtLeast(1L)
        _statusBanner.value =
          if (cur.nextSpawnAtMillis > System.currentTimeMillis()) {
            "Дикий покемон появится случайно примерно через $nextMin мин."
          } else {
            "Сканирование травы в фоне..."
          }
      }
    }
  }

  fun pokeSetScreensaver(dexNumber: Int) {
    viewModelScope.launch {
      repository.setScreensaverPokemon(dexNumber)
      pokemonSpriteService.ensureSpriteCached(dexNumber)
      WidgetUpdateCoordinator.updatePokeWidget(appContext)
      val name = PokeGameCatalog.findByDex(dexNumber).nameRu
      _statusBanner.value = "$name установлен на живой скринсейвер!"
    }
  }

  fun pokeSetHabitat(theme: HabitatTheme) {
    viewModelScope.launch {
      repository.setHabitatTheme(theme)
      WidgetUpdateCoordinator.updatePokeWidget(appContext)
    }
  }

  // --- Nothing OS Extra Widgets Actions ---

  fun toggleNothingNote(noteId: String) {
    viewModelScope.launch {
      repository.updateNothingNotes { prev ->
        prev.copy(
          notes = prev.notes.map { n -> if (n.id == noteId) n.copy(isDone = !n.isDone) else n }
        )
      }
      WidgetUpdateCoordinator.updateNothingNotesWidget(appContext)
    }
  }

  fun addNothingNote(text: String) {
    val trimmed = text.trim()
    if (trimmed.isEmpty()) return
    viewModelScope.launch {
      repository.updateNothingNotes { prev ->
        prev.copy(
          notes = listOf(NothingNoteItem(id = UUID.randomUUID().toString().take(8), text = trimmed, isDone = false)) + prev.notes
        )
      }
      WidgetUpdateCoordinator.updateNothingNotesWidget(appContext)
    }
  }

  fun deleteNothingNote(noteId: String) {
    viewModelScope.launch {
      repository.updateNothingNotes { prev ->
        prev.copy(notes = prev.notes.filterNot { it.id == noteId })
      }
      WidgetUpdateCoordinator.updateNothingNotesWidget(appContext)
    }
  }

  fun setNothingProgressMode(mode: NothingProgressMode) {
    viewModelScope.launch {
      repository.updateNothingProgress { it.copy(mode = mode) }
      WidgetUpdateCoordinator.updateNothingProgressWidget(appContext)
    }
  }

  fun cycleNothingProgressMode() {
    viewModelScope.launch {
      repository.updateNothingProgress { prev ->
        val modes = NothingProgressMode.entries
        val next = modes[(modes.indexOf(prev.mode) + 1) % modes.size]
        prev.copy(mode = next)
      }
      WidgetUpdateCoordinator.updateNothingProgressWidget(appContext)
    }
  }

  fun updateCustomProgress(label: String, current: Int, target: Int) {
    viewModelScope.launch {
      repository.updateNothingProgress { prev ->
        prev.copy(
          customLabel = label.ifBlank { prev.customLabel },
          customCurrent = current.coerceAtLeast(0),
          customTarget = target.coerceAtLeast(1),
        )
      }
      WidgetUpdateCoordinator.updateNothingProgressWidget(appContext)
    }
  }

  fun toggleQuickAction(action: NothingQuickActionType) {
    viewModelScope.launch {
      repository.updateNothingQuick { prev ->
        val current = prev.enabledActions
        val next =
          if (current.contains(action)) {
            if (current.size <= 1) current else current - action
          } else {
            current + action
          }
        prev.copy(enabledActions = next)
      }
      WidgetUpdateCoordinator.updateNothingQuickWidget(appContext)
    }
  }

  fun updateClockSettings(cityLabel: String, showDateLine: Boolean) {
    viewModelScope.launch {
      repository.updateNothingClock { prev ->
        prev.copy(
          cityLabel = cityLabel.trim().ifBlank { "LOCAL" }.uppercase(),
          showDateLine = showDateLine,
        )
      }
      WidgetUpdateCoordinator.updateNothingClockWidget(appContext)
    }
  }
}
