package com.example

import android.app.Application
import androidx.work.Configuration
import androidx.work.WorkManager
import com.example.data.local.WidgetSuiteRepository
import com.example.services.WidgetWorkScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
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
        val photoState = WidgetSuiteRepository(this@PixelWidgetsApp).photoFrameFlow.first()
        WidgetWorkScheduler.schedulePhotoRotation(this@PixelWidgetsApp, photoState.interval)
      }
    }
  }
}
