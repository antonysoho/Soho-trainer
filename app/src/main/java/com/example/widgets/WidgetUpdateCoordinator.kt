package com.example.widgets

import android.content.Context
import androidx.glance.appwidget.updateAll

object WidgetUpdateCoordinator {
  suspend fun updatePhotoFrameWidget(context: Context) {
    runCatching { PhotoFrameWidget().updateAll(context) }
  }

  suspend fun updateBatteryWidget(context: Context) {
    runCatching { BatteryWidget().updateAll(context) }
  }

  suspend fun updateMediaWidget(context: Context) {
    runCatching { MediaPlayerWidget().updateAll(context) }
  }

  suspend fun updateHealthWidget(context: Context) {
    runCatching { HealthFitbitWidget().updateAll(context) }
  }

  suspend fun updatePokeWidget(context: Context) {
    runCatching { PokeCatchWidget().updateAll(context) }
  }

  suspend fun updateAllWidgets(context: Context) {
    updatePhotoFrameWidget(context)
    updateBatteryWidget(context)
    updateMediaWidget(context)
    updateHealthWidget(context)
    updatePokeWidget(context)
  }
}
