package com.example

import android.app.Application
import androidx.work.Configuration
import androidx.work.WorkManager
import com.example.services.WidgetWorkScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class PixelWidgetsApp : Application(), Configuration.Provider {
  private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

  override val workManagerConfiguration: Configuration
    get() = Configuration.Builder().build()

  override fun onCreate() {
    super.onCreate()
    appScope.launch {
      runCatching {
        if (!WorkManager.isInitialized()) {
          WorkManager.initialize(this@PixelWidgetsApp, workManagerConfiguration)
        }
        WidgetWorkScheduler.ensureTelemetrySync(this@PixelWidgetsApp)
      }
    }
  }
}
