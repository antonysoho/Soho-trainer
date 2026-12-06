package com.example.widgets

import android.content.Context
import androidx.glance.appwidget.updateAll

object WidgetUpdateCoordinator {
  suspend fun updatePokeWidget(context: Context) {
    runCatching { PokeCatchWidget().updateAll(context) }
  }
}
