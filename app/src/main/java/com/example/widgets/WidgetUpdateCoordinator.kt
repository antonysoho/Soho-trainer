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

  suspend fun updateNothingClockWidget(context: Context) {
    runCatching { NothingClockWidget().updateAll(context) }
  }

  suspend fun updateNothingNotesWidget(context: Context) {
    runCatching { NothingNotesWidget().updateAll(context) }
  }

  suspend fun updateNothingProgressWidget(context: Context) {
    runCatching { NothingProgressWidget().updateAll(context) }
  }

  suspend fun updateNothingQuickWidget(context: Context) {
    runCatching { NothingQuickWidget().updateAll(context) }
  }

  suspend fun updateAllWidgets(context: Context) {
    updatePhotoFrameWidget(context)
    updateBatteryWidget(context)
    updateMediaWidget(context)
    updateHealthWidget(context)
    updatePokeWidget(context)
    updateNothingClockWidget(context)
    updateNothingNotesWidget(context)
    updateNothingProgressWidget(context)
    updateNothingQuickWidget(context)
  }
}
