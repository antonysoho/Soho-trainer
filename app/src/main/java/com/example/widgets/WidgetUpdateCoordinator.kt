package com.example.widgets

import android.content.Context
import androidx.glance.appwidget.updateAll

object WidgetUpdateCoordinator {
  suspend fun updatePokeWidget(context: Context) {
    runCatching { PokeCatchWidget().updateAll(context) }
  }

  suspend fun updateMusicWidget(context: Context) {
    runCatching { MusicWidget().updateAll(context) }
  }

  suspend fun updateWeatherWidget(context: Context) {
    runCatching { WeatherPokemonWidget().updateAll(context) }
  }

  suspend fun updateAllWidgets(context: Context) {
    updatePokeWidget(context)
    updateMusicWidget(context)
    updateWeatherWidget(context)
  }
}
