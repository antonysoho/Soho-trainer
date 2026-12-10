package com.example.ui

import android.app.Application
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.net.Uri
import android.os.Build
import android.view.KeyEvent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.WidgetSuiteRepository
import com.example.data.model.AppLanguage
import com.example.data.model.HabitatTheme
import com.example.data.model.PokeGameCatalog
import com.example.data.model.PokeGameState
import com.example.data.model.PokemonAura
import com.example.data.model.PokemonConditionSnapshot
import com.example.data.model.PokemonHat
import com.example.services.DeviceBatteryReader
import com.example.services.EvolutionNotificationHelper
import com.example.services.MusicPlayerHelper
import com.example.services.MusicSnapshot
import com.example.services.PhoneBatteryStatus
import com.example.services.PokemonSpriteService
import com.example.services.WeatherService
import com.example.widgets.MusicWidgetReceiver
import com.example.widgets.PokeCatchWidgetReceiver
import com.example.widgets.WeatherPokemonWidgetReceiver
import com.example.widgets.WidgetUpdateCoordinator
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class PixelWidgetsViewModel(application: Application) : AndroidViewModel(application) {

  private val appContext = application.applicationContext
  private val repository = WidgetSuiteRepository(appContext)
  private val batteryReader = DeviceBatteryReader(appContext)
  private val weatherService = WeatherService(appContext)
  private val spriteService = PokemonSpriteService(appContext)

  val pokeState: StateFlow<PokeGameState> =
    repository.pokeGameFlow.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue = PokeGameState(),
    )

  private val _batteryStatus = MutableStateFlow(batteryReader.readPhoneBattery())
  val batteryStatus: StateFlow<PhoneBatteryStatus> = _batteryStatus.asStateFlow()

  private val _musicSnapshot = MutableStateFlow(MusicPlayerHelper.readSnapshot(appContext, pokeState.value.language))
  val musicSnapshot: StateFlow<MusicSnapshot> = _musicSnapshot.asStateFlow()

  private val _clockTickMillis = MutableStateFlow(System.currentTimeMillis())

  val conditionSnapshot: StateFlow<PokemonConditionSnapshot> =
    combine(pokeState, _batteryStatus, _musicSnapshot, _clockTickMillis) { state, bat, music, now ->
      PokeGameCatalog.evaluateCondition(
        state = state,
        batteryPercent = bat.percent,
        isCharging = bat.isCharging,
        phoneTempCelsius = bat.tempCelsius,
        isMusicPlaying = music.isPlaying,
        nowMillis = now,
      )
    }.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue =
        PokeGameCatalog.evaluateCondition(
          state = PokeGameState(),
          batteryPercent = 80,
          isCharging = false,
          phoneTempCelsius = 28f,
          isMusicPlaying = false,
        ),
    )

  private val _statusBanner = MutableStateFlow<String?>(null)
  val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

  private val _isBusy = MutableStateFlow(false)
  val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

  private val _hasNotificationPermission =
    MutableStateFlow(EvolutionNotificationHelper.hasNotificationPermission(appContext))
  val hasNotificationPermission: StateFlow<Boolean> = _hasNotificationPermission.asStateFlow()

  init {
    refreshAll()
    viewModelScope.launch {
      var prevMusicSnap = _musicSnapshot.value
      var ticks = 0
      while (true) {
        delay(1_500L)
        ticks += 1
        _clockTickMillis.value = System.currentTimeMillis()
        _batteryStatus.value = batteryReader.readPhoneBattery()
        val snap = MusicPlayerHelper.readSnapshot(appContext, pokeState.value.language)
        _musicSnapshot.value = snap

        if (snap.isPlaying != prevMusicSnap.isPlaying || snap.trackTitle != prevMusicSnap.trackTitle) {
          val startedPlaying = snap.isPlaying && !prevMusicSnap.isPlaying
          prevMusicSnap = snap
          if (startedPlaying) {
            val before = repository.getPokeGameState()
            val after =
              repository.updatePokeGame { cur ->
                PokeGameCatalog.evaluateAchievements(
                  cur.copy(musicDanceSeenCount = cur.musicDanceSeenCount + 1)
                )
              }
            EvolutionNotificationHelper.dispatchPendingSystemNotifications(appContext, before, after)
          }
          WidgetUpdateCoordinator.updateAllWidgets(appContext)
        }

        // Periodically credit screensaver Lv.1-99 XP while app is open (~every 15 seconds)
        if (ticks % 10 == 0) {
          val before = repository.getPokeGameState()
          val after = repository.updatePokeGame { PokeGameCatalog.syncScreensaverProgress(it) }
          EvolutionNotificationHelper.dispatchPendingSystemNotifications(appContext, before, after)
          if (after.screensaverDexNumber.let { after.caughtEntries[it]?.level != before.caughtEntries[it]?.level }) {
            WidgetUpdateCoordinator.updateAllWidgets(appContext)
          }
        }
      }
    }
  }

  fun clearBanner() {
    _statusBanner.value = null
  }

  fun setLanguage(lang: AppLanguage) {
    viewModelScope.launch {
      repository.setLanguage(lang)
      _clockTickMillis.value = System.currentTimeMillis()
      WidgetUpdateCoordinator.updateAllWidgets(appContext)
    }
  }

  fun refreshNotificationPermissionState() {
    _hasNotificationPermission.value = EvolutionNotificationHelper.hasNotificationPermission(appContext)
  }

  fun refreshAll() {
    _batteryStatus.value = batteryReader.readPhoneBattery()
    _musicSnapshot.value = MusicPlayerHelper.readSnapshot(appContext, pokeState.value.language)
    _clockTickMillis.value = System.currentTimeMillis()
    reconcileEvolutionsAndSpawns()
    refreshWeather(silent = true)
  }

  fun reconcileEvolutionsAndSpawns() {
    viewModelScope.launch {
      spriteService.ensureSpriteCached(1)
      val cachedPool = spriteService.cachedStage1DexPool()
      val before = repository.getPokeGameState()
      val updated = repository.updatePokeGame { PokeGameCatalog.maybeAutoSpawn(it, cachedDexPool = cachedPool) }
      spriteService.ensureSpriteCached(updated.screensaverDexNumber)
      updated.wildSpawnDexNumber?.let { spriteService.ensureSpriteCached(it) }
      updated.pendingEvolutionRevealDex?.let { spriteService.ensureSpriteCached(it) }

      EvolutionNotificationHelper.dispatchPendingSystemNotifications(appContext, before, updated)
      val newNotifCount = updated.notifications.size - before.notifications.size
      if (newNotifCount > 0 || before.wildSpawnDexNumber != updated.wildSpawnDexNumber) {
        WidgetUpdateCoordinator.updateAllWidgets(appContext)
      }
    }
  }

  fun tapCompanionOrCatch() {
    viewModelScope.launch {
      val before = repository.getPokeGameState()
      val lang = before.language
      if (before.wildSpawnDexNumber != null) {
        val caughtDex = before.wildSpawnDexNumber
        val after = repository.updatePokeGame { PokeGameCatalog.catchWildPokemon(it) }
        EvolutionNotificationHelper.dispatchPendingSystemNotifications(appContext, before, after)
        spriteService.ensureSpriteCached(after.screensaverDexNumber)
        val poke = PokeGameCatalog.findByDex(caughtDex)
        val num = caughtDex.toString().padStart(3, '0')
        _statusBanner.value =
          if (lang == AppLanguage.RU) "Пойман #$num ${poke.displayName(lang)}!"
          else "Caught #$num ${poke.displayName(lang)}!"
        WidgetUpdateCoordinator.updateAllWidgets(appContext)
      } else {
        val reacted = repository.updatePokeGame { PokeGameCatalog.reactToWidgetTap(it) }
        EvolutionNotificationHelper.dispatchPendingSystemNotifications(appContext, before, reacted)
        _clockTickMillis.value = System.currentTimeMillis()
        WidgetUpdateCoordinator.updateAllWidgets(appContext)
        val tapStamp = reacted.lastTapReactionAtMillis
        delay(PokeGameCatalog.TAP_REACTION_DURATION_MS + 250L)
        if (repository.getPokeGameState().lastTapReactionAtMillis == tapStamp) {
          _clockTickMillis.value = System.currentTimeMillis()
          WidgetUpdateCoordinator.updatePokeWidget(appContext)
        }
      }
    }
  }

  fun setScreensaver(dexNumber: Int) {
    viewModelScope.launch {
      val before = repository.getPokeGameState()
      val lang = before.language
      val updated = repository.setScreensaverPokemon(dexNumber)
      EvolutionNotificationHelper.dispatchPendingSystemNotifications(appContext, before, updated)
      spriteService.ensureSpriteCached(dexNumber)
      WidgetUpdateCoordinator.updateAllWidgets(appContext)
      val name = PokeGameCatalog.findByDex(dexNumber).displayName(lang)
      _statusBanner.value =
        if (lang == AppLanguage.RU) "$name установлен на круглый скринсейвер!"
        else "$name set as your circular screensaver!"
      if (updated.pendingEvolutionRevealDex == dexNumber) {
        repository.updatePokeGame { PokeGameCatalog.dismissEvolutionReveal(it) }
      }
    }
  }

  fun setHabitat(theme: HabitatTheme) {
    viewModelScope.launch {
      repository.setHabitatTheme(theme)
      WidgetUpdateCoordinator.updateAllWidgets(appContext)
    }
  }

  fun equipHat(hat: PokemonHat) {
    viewModelScope.launch {
      val lang = repository.getPokeGameState().language
      repository.setEquippedHat(hat)
      WidgetUpdateCoordinator.updateAllWidgets(appContext)
      _statusBanner.value =
        if (hat == PokemonHat.NONE) {
          if (lang == AppLanguage.RU) "Шапка снята" else "Hat removed"
        } else {
          if (lang == AppLanguage.RU) "Надета шапка: ${hat.localizedLabel(lang)}"
          else "Equipped hat: ${hat.localizedLabel(lang)}"
        }
    }
  }

  fun applySpecialAura(dexNumber: Int, aura: PokemonAura) {
    viewModelScope.launch {
      var errorMsg: String? = null
      val before = repository.getPokeGameState()
      val lang = before.language
      val after =
        repository.updatePokeGame { cur ->
          val res = PokeGameCatalog.applySpecialAuraToPokemon(cur, dexNumber, aura)
          res.onFailure { errorMsg = it.message }
          res.getOrDefault(cur)
        }
      if (errorMsg != null) {
        _statusBanner.value = errorMsg
      } else {
        EvolutionNotificationHelper.dispatchPendingSystemNotifications(appContext, before, after)
        val name = PokeGameCatalog.findByDex(dexNumber).displayName(lang)
        _statusBanner.value =
          if (aura == PokemonAura.NONE) {
            if (lang == AppLanguage.RU) "$name: аура снята" else "$name: aura removed"
          } else {
            if (lang == AppLanguage.RU) "$name получил особую ауру: ${aura.localizedLabel(lang)}!"
            else "$name unlocked special aura: ${aura.localizedLabel(lang)}!"
          }
        WidgetUpdateCoordinator.updateAllWidgets(appContext)
      }
    }
  }

  fun startEvolution(fromDex: Int, toDex: Int) {
    viewModelScope.launch {
      var errorMsg: String? = null
      val lang = repository.getPokeGameState().language
      repository.updatePokeGame { cur ->
        val res = PokeGameCatalog.startEvolution(cur, fromDex, toDex)
        res.onFailure { errorMsg = it.message }
        res.getOrDefault(cur)
      }
      if (errorMsg != null) {
        _statusBanner.value = errorMsg
      } else {
        spriteService.ensureSpriteCached(toDex)
        val fromName = PokeGameCatalog.findByDex(fromDex).displayName(lang)
        val toName = PokeGameCatalog.findByDex(toDex).displayName(lang)
        _statusBanner.value =
          if (lang == AppLanguage.RU) "Запущена 24ч эволюция: $fromName → $toName!"
          else "Started 24h evolution: $fromName → $toName!"
        WidgetUpdateCoordinator.updateAllWidgets(appContext)
      }
    }
  }

  fun dismissEvolutionReveal() {
    viewModelScope.launch {
      repository.updatePokeGame { PokeGameCatalog.dismissEvolutionReveal(it) }
    }
  }

  fun markAllNotificationsRead() {
    viewModelScope.launch {
      repository.updatePokeGame { PokeGameCatalog.markAllNotificationsRead(it) }
    }
  }

  fun exportBackup(uri: Uri) {
    viewModelScope.launch {
      val lang = repository.getPokeGameState().language
      repository.exportBackupToUri(uri)
        .onSuccess { count ->
          _statusBanner.value =
            if (lang == AppLanguage.RU) "Бэкап сохранён! Записано форм: $count"
            else "Backup saved! Entries exported: $count"
        }
        .onFailure { err ->
          _statusBanner.value =
            err.message ?: if (lang == AppLanguage.RU) "Ошибка сохранения бэкапа" else "Backup export error"
        }
    }
  }

  fun importBackup(uri: Uri) {
    viewModelScope.launch {
      val lang = repository.getPokeGameState().language
      repository.importBackupFromUri(uri)
        .onSuccess { restored ->
          spriteService.ensureSpriteCached(restored.screensaverDexNumber)
          WidgetUpdateCoordinator.updateAllWidgets(appContext)
          _statusBanner.value =
            if (lang == AppLanguage.RU) "Прогресс восстановлен! Открыто в Бестиарии: ${restored.caughtEntries.size}"
            else "Progress restored! Bestiary entries: ${restored.caughtEntries.size}"
        }
        .onFailure { err ->
          _statusBanner.value =
            err.message ?: if (lang == AppLanguage.RU) "Ошибка чтения файла бэкапа" else "Backup import error"
        }
    }
  }

  fun refreshWeather(silent: Boolean = false) {
    viewModelScope.launch {
      if (!silent) _isBusy.value = true
      val state = repository.getPokeGameState()
      val lang = state.language
      val fresh = weatherService.refreshWeather(state.weather)
      repository.updatePokeGame { it.copy(weather = fresh) }
      WidgetUpdateCoordinator.updateAllWidgets(appContext)
      if (!silent) {
        _statusBanner.value =
          if (lang == AppLanguage.RU) "Погода обновлена: ${fresh.cityName} ${fresh.tempCelsius.toInt()}°C"
          else "Weather updated: ${fresh.cityName} ${fresh.tempCelsius.toInt()}°C"
      }
      _isBusy.value = false
    }
  }

  fun searchCityWeather(cityQuery: String) {
    viewModelScope.launch {
      _isBusy.value = true
      val lang = repository.getPokeGameState().language
      weatherService.searchCityAndFetchWeather(cityQuery)
        .onSuccess { snapshot ->
          repository.updatePokeGame { it.copy(weather = snapshot) }
          WidgetUpdateCoordinator.updateAllWidgets(appContext)
          _statusBanner.value =
            if (lang == AppLanguage.RU) {
              "Погода: ${snapshot.cityName}, ${snapshot.tempCelsius.toInt()}°C (${snapshot.condition.localizedLabel(lang)})"
            } else {
              "Weather: ${snapshot.cityName}, ${snapshot.tempCelsius.toInt()}°C (${snapshot.condition.localizedLabel(lang)})"
            }
        }
        .onFailure { err ->
          _statusBanner.value =
            err.message ?: if (lang == AppLanguage.RU) "Не удалось загрузить погоду" else "Could not fetch weather"
        }
      _isBusy.value = false
    }
  }

  fun fetchWeatherByGps() {
    viewModelScope.launch {
      _isBusy.value = true
      val lang = repository.getPokeGameState().language
      weatherService.fetchWeatherByDeviceLocation()
        .onSuccess { snapshot ->
          repository.updatePokeGame { it.copy(weather = snapshot) }
          WidgetUpdateCoordinator.updateAllWidgets(appContext)
          _statusBanner.value =
            if (lang == AppLanguage.RU) {
              "Погода по геолокации: ${snapshot.tempCelsius.toInt()}°C (${snapshot.condition.localizedLabel(lang)})"
            } else {
              "GPS weather: ${snapshot.tempCelsius.toInt()}°C (${snapshot.condition.localizedLabel(lang)})"
            }
        }
        .onFailure { err ->
          _statusBanner.value =
            err.message ?: if (lang == AppLanguage.RU) "Не удалось определить погоду по GPS" else "GPS weather unavailable"
        }
      _isBusy.value = false
    }
  }

  fun toggleMusicPlayPause() {
    sendMediaCommandAndRefresh(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
  }

  fun nextMusicTrack() {
    sendMediaCommandAndRefresh(KeyEvent.KEYCODE_MEDIA_NEXT)
  }

  fun previousMusicTrack() {
    sendMediaCommandAndRefresh(KeyEvent.KEYCODE_MEDIA_PREVIOUS)
  }

  fun openMusicPlayerApp() {
    val snap = _musicSnapshot.value
    if (!snap.hasTrackAccess) {
      MusicPlayerHelper.openTrackAccessSettings(appContext)
    } else {
      MusicPlayerHelper.openSystemMusicApp(appContext)
    }
  }

  private fun sendMediaCommandAndRefresh(keyCode: Int) {
    viewModelScope.launch {
      MusicPlayerHelper.sendMediaKey(appContext, keyCode)
      delay(260L)
      _musicSnapshot.value = MusicPlayerHelper.readSnapshot(appContext, pokeState.value.language)
      _clockTickMillis.value = System.currentTimeMillis()
      WidgetUpdateCoordinator.updateAllWidgets(appContext)
    }
  }

  fun pinCircularWidgetToHomeScreen() {
    val lang = pokeState.value.language
    val label = if (lang == AppLanguage.RU) "Soho Скринсейвер" else "Soho Screensaver"
    pinWidgetComponent(PokeCatchWidgetReceiver::class.java, label, lang)
  }

  fun pinMusicWidgetToHomeScreen() {
    val lang = pokeState.value.language
    val label = if (lang == AppLanguage.RU) "Soho Музыка + Компаньон" else "Soho Music + Companion"
    pinWidgetComponent(MusicWidgetReceiver::class.java, label, lang)
  }

  fun pinWeatherWidgetToHomeScreen() {
    val lang = pokeState.value.language
    val label = if (lang == AppLanguage.RU) "Soho Погода + Компаньон" else "Soho Weather + Companion"
    pinWidgetComponent(WeatherPokemonWidgetReceiver::class.java, label, lang)
  }

  private fun pinWidgetComponent(receiverClass: Class<*>, label: String, lang: AppLanguage) {
    val manager = AppWidgetManager.getInstance(appContext)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && manager.isRequestPinAppWidgetSupported) {
      val provider = ComponentName(appContext, receiverClass)
      val requested = manager.requestPinAppWidget(provider, null, null)
      _statusBanner.value =
        if (lang == AppLanguage.RU) {
          if (requested) "Запрос на добавление виджета «$label» отправлен"
          else "Добавьте «$label» через меню виджетов рабочего стола"
        } else {
          if (requested) "Pin request sent for “$label”"
          else "Add “$label” from your home screen widgets menu"
        }
    } else {
      _statusBanner.value =
        if (lang == AppLanguage.RU) "Удерживайте палец на рабочем столе → Виджеты → $label"
        else "Long press Home Screen → Widgets → $label"
    }
  }
}
