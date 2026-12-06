package com.example.ui

import android.app.Application
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.os.Build
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.WidgetSuiteRepository
import com.example.data.model.HabitatTheme
import com.example.data.model.PokeGameCatalog
import com.example.data.model.PokeGameState
import com.example.data.model.PokemonConditionSnapshot
import com.example.services.DeviceBatteryReader
import com.example.services.EvolutionNotificationHelper
import com.example.services.PhoneBatteryStatus
import com.example.services.PokemonSpriteService
import com.example.services.WeatherService
import com.example.widgets.PokeCatchWidgetReceiver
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

  private val _clockTickMillis = MutableStateFlow(System.currentTimeMillis())

  val conditionSnapshot: StateFlow<PokemonConditionSnapshot> =
    combine(pokeState, _batteryStatus, _clockTickMillis) { state, bat, now ->
      PokeGameCatalog.evaluateCondition(
        state = state,
        batteryPercent = bat.percent,
        isCharging = bat.isCharging,
        phoneTempCelsius = bat.tempCelsius,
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
      while (true) {
        delay(2_000L)
        _clockTickMillis.value = System.currentTimeMillis()
        _batteryStatus.value = batteryReader.readPhoneBattery()
      }
    }
  }

  fun clearBanner() {
    _statusBanner.value = null
  }

  fun refreshNotificationPermissionState() {
    _hasNotificationPermission.value = EvolutionNotificationHelper.hasNotificationPermission(appContext)
  }

  fun refreshAll() {
    _batteryStatus.value = batteryReader.readPhoneBattery()
    _clockTickMillis.value = System.currentTimeMillis()
    reconcileEvolutionsAndSpawns()
    refreshWeather(silent = true)
  }

  fun reconcileEvolutionsAndSpawns() {
    viewModelScope.launch {
      val before = repository.getPokeGameState()
      val updated = repository.updatePokeGame { PokeGameCatalog.maybeAutoSpawn(it) }
      spriteService.ensureSpriteCached(updated.screensaverDexNumber)
      updated.wildSpawnDexNumber?.let { spriteService.ensureSpriteCached(it) }
      updated.pendingEvolutionRevealDex?.let { spriteService.ensureSpriteCached(it) }

      val oldNotifIds = before.notifications.map { it.id }.toSet()
      val newEvos = updated.notifications.filter { it.kind == "EVOLUTION" && !oldNotifIds.contains(it.id) }
      newEvos.forEach { note ->
        EvolutionNotificationHelper.postEvolutionUnlockedNotification(
          context = appContext,
          title = note.title,
          message = note.message,
          dexNumber = note.dexNumber,
        )
      }
      if (newEvos.isNotEmpty() || before.wildSpawnDexNumber != updated.wildSpawnDexNumber) {
        WidgetUpdateCoordinator.updatePokeWidget(appContext)
      }
    }
  }

  fun tapCompanionOrCatch() {
    viewModelScope.launch {
      val current = repository.getPokeGameState()
      when {
        current.wildSpawnDexNumber != null -> {
          val caught = repository.updatePokeGame { PokeGameCatalog.catchWildPokemon(it) }
          val dex = caught.justCaughtDexNumber ?: return@launch
          spriteService.ensureSpriteCached(dex)
          val poke = PokeGameCatalog.findByDex(dex)
          _statusBanner.value = "Пойман #${dex.toString().padStart(3, '0')} ${poke.nameRu} (+конфеты)!"
          WidgetUpdateCoordinator.updatePokeWidget(appContext)

          delay(2_200L)
          val restored =
            repository.updatePokeGame { cur ->
              if (cur.justCaughtDexNumber == dex) PokeGameCatalog.acknowledgeCaught(cur) else cur
            }
          spriteService.ensureSpriteCached(restored.screensaverDexNumber)
          WidgetUpdateCoordinator.updatePokeWidget(appContext)
        }

        current.justCaughtDexNumber != null -> {
          repository.updatePokeGame { PokeGameCatalog.acknowledgeCaught(it) }
          WidgetUpdateCoordinator.updatePokeWidget(appContext)
        }

        else -> {
          val reacted = repository.updatePokeGame { PokeGameCatalog.reactToTapOrPet(it) }
          _clockTickMillis.value = System.currentTimeMillis()
          WidgetUpdateCoordinator.updatePokeWidget(appContext)
          val tapStamp = reacted.lastTapReactionAtMillis
          delay(PokeGameCatalog.TAP_REACTION_DURATION_MS + 250L)
          if (repository.getPokeGameState().lastTapReactionAtMillis == tapStamp) {
            _clockTickMillis.value = System.currentTimeMillis()
            WidgetUpdateCoordinator.updatePokeWidget(appContext)
          }
        }
      }
    }
  }

  fun feedBerry(useRazz: Boolean) {
    viewModelScope.launch {
      val current = repository.getPokeGameState()
      val res = PokeGameCatalog.feedBerry(current, useRazz)
      res.onSuccess { next ->
        repository.updatePokeGame { PokeGameCatalog.feedBerry(it, useRazz).getOrDefault(it) }
        _clockTickMillis.value = System.currentTimeMillis()
        _statusBanner.value =
          if (useRazz) "Ягода Малина дана! +10 дружбы и выше шанс редкого спавна"
          else "Ягода Пинап дана! +10 дружбы и +1 конфета напарника"
        WidgetUpdateCoordinator.updatePokeWidget(appContext)
      }.onFailure { err ->
        _statusBanner.value = err.message
      }
    }
  }

  fun setScreensaver(dexNumber: Int) {
    viewModelScope.launch {
      val updated = repository.setScreensaverPokemon(dexNumber)
      spriteService.ensureSpriteCached(dexNumber)
      WidgetUpdateCoordinator.updatePokeWidget(appContext)
      val name = PokeGameCatalog.findByDex(dexNumber).nameRu
      _statusBanner.value = "$name установлен на круглый скринсейвер!"
      if (updated.pendingEvolutionRevealDex == dexNumber) {
        repository.updatePokeGame { PokeGameCatalog.dismissEvolutionReveal(it) }
      }
    }
  }

  fun setHabitat(theme: HabitatTheme) {
    viewModelScope.launch {
      repository.setHabitatTheme(theme)
      WidgetUpdateCoordinator.updatePokeWidget(appContext)
    }
  }

  fun startEvolution(fromDex: Int, toDex: Int) {
    viewModelScope.launch {
      var errorMsg: String? = null
      repository.updatePokeGame { cur ->
        val res = PokeGameCatalog.startEvolution(cur, fromDex, toDex)
        res.onFailure { errorMsg = it.message }
        res.getOrDefault(cur)
      }
      if (errorMsg != null) {
        _statusBanner.value = errorMsg
      } else {
        spriteService.ensureSpriteCached(toDex)
        val fromName = PokeGameCatalog.findByDex(fromDex).nameRu
        val toName = PokeGameCatalog.findByDex(toDex).nameRu
        _statusBanner.value = "Запущена 24ч эволюция: $fromName → $toName!"
        WidgetUpdateCoordinator.updatePokeWidget(appContext)
      }
    }
  }

  fun accelerateEvolution(taskId: String) {
    viewModelScope.launch {
      var errorMsg: String? = null
      val updated =
        repository.updatePokeGame { cur ->
          val res = PokeGameCatalog.accelerateEvolutionWithRareCandy(cur, taskId)
          res.onFailure { errorMsg = it.message }
          res.getOrDefault(cur)
        }
      if (errorMsg != null) {
        _statusBanner.value = errorMsg
      } else {
        _statusBanner.value =
          if (updated.pendingEvolutionRevealDex != null) {
            "Эволюция завершена досрочно!"
          } else {
            "Редкая конфета ускорила эволюцию на 2 часа!"
          }
        WidgetUpdateCoordinator.updatePokeWidget(appContext)
      }
    }
  }

  fun dismissEvolutionReveal() {
    viewModelScope.launch {
      repository.updatePokeGame { PokeGameCatalog.dismissEvolutionReveal(it) }
    }
  }

  fun claimQuest(questId: String) {
    viewModelScope.launch {
      repository.updatePokeGame { PokeGameCatalog.claimDailyQuest(it, questId) }
      _statusBanner.value = "Награда за квест получена!"
    }
  }

  fun markAllNotificationsRead() {
    viewModelScope.launch {
      repository.updatePokeGame { PokeGameCatalog.markAllNotificationsRead(it) }
    }
  }

  fun refreshWeather(silent: Boolean = false) {
    viewModelScope.launch {
      if (!silent) _isBusy.value = true
      val curWeather = repository.getPokeGameState().weather
      val fresh = weatherService.refreshWeather(curWeather)
      repository.updatePokeGame { it.copy(weather = fresh) }
      WidgetUpdateCoordinator.updatePokeWidget(appContext)
      if (!silent) {
        _statusBanner.value = "Погода обновлена: ${fresh.cityName} ${fresh.tempCelsius.toInt()}°C"
      }
      _isBusy.value = false
    }
  }

  fun searchCityWeather(cityQuery: String) {
    viewModelScope.launch {
      _isBusy.value = true
      weatherService.searchCityAndFetchWeather(cityQuery)
        .onSuccess { snapshot ->
          repository.updatePokeGame { it.copy(weather = snapshot) }
          WidgetUpdateCoordinator.updatePokeWidget(appContext)
          _statusBanner.value = "Погода: ${snapshot.cityName}, ${snapshot.tempCelsius.toInt()}°C (${snapshot.condition.label})"
        }
        .onFailure { err ->
          _statusBanner.value = err.message ?: "Не удалось загрузить погоду"
        }
      _isBusy.value = false
    }
  }

  fun fetchWeatherByGps() {
    viewModelScope.launch {
      _isBusy.value = true
      weatherService.fetchWeatherByDeviceLocation()
        .onSuccess { snapshot ->
          repository.updatePokeGame { it.copy(weather = snapshot) }
          WidgetUpdateCoordinator.updatePokeWidget(appContext)
          _statusBanner.value = "Погода по геолокации: ${snapshot.tempCelsius.toInt()}°C (${snapshot.condition.label})"
        }
        .onFailure { err ->
          _statusBanner.value = err.message ?: "Не удалось определить погоду по GPS"
        }
      _isBusy.value = false
    }
  }

  fun pinCircularWidgetToHomeScreen() {
    val manager = AppWidgetManager.getInstance(appContext)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && manager.isRequestPinAppWidgetSupported) {
      val provider = ComponentName(appContext, PokeCatchWidgetReceiver::class.java)
      val requested = manager.requestPinAppWidget(provider, null, null)
      _statusBanner.value =
        if (requested) "Запрос на добавление круглого поке-виджета отправлен"
        else "Добавьте «Soho Poké-Виджет» через меню виджетов рабочего стола"
    } else {
      _statusBanner.value = "Удерживайте палец на рабочем столе → Виджеты → Soho Poké-Виджет"
    }
  }
}
