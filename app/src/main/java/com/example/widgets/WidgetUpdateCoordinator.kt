package com.example.widgets

import android.content.Context
import android.util.Log
import androidx.glance.appwidget.updateAll

object WidgetUpdateCoordinator {
  private const val TAG = "WidgetUpdateCoord"

  suspend fun updatePokeWidget(context: Context) {
    runCatching { PokeCatchWidget().updateAll(context) }
      .onFailure { Log.w(TAG, "Failed updating PokeCatchWidget", it) }
  }

  suspend fun updateMusicWidget(context: Context) {
    runCatching { MusicWidget().updateAll(context) }
      .onFailure { Log.w(TAG, "Failed updating MusicWidget", it) }
  }

  suspend fun updateWeatherWidget(context: Context) {
    runCatching { WeatherPokemonWidget().updateAll(context) }
      .onFailure { Log.w(TAG, "Failed updating WeatherPokemonWidget", it) }
  }

  suspend fun updateAllWidgets(context: Context) {
    updatePokeWidget(context)
    updateMusicWidget(context)
    updateWeatherWidget(context)
  }
}
