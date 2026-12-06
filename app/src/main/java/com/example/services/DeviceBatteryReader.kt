package com.example.services

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager

data class PhoneBatteryStatus(
  val percent: Int,
  val isCharging: Boolean,
  val tempCelsius: Float,
)

class DeviceBatteryReader(private val context: Context) {

  fun readPhoneBattery(): PhoneBatteryStatus {
    val bm = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
    val batteryIntent =
      context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))

    val levelFromIntent =
      batteryIntent?.let { intent ->
        val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
        if (level >= 0 && scale > 0) (level * 100) / scale else null
      }

    val capacity =
      bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)?.takeIf { it in 0..100 }
        ?: levelFromIntent
        ?: 80

    val status = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
    val isCharging =
      status == BatteryManager.BATTERY_STATUS_CHARGING ||
        status == BatteryManager.BATTERY_STATUS_FULL

    val tempTenths = batteryIntent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 280) ?: 280
    return PhoneBatteryStatus(
      percent = capacity.coerceIn(0, 100),
      isCharging = isCharging,
      tempCelsius = tempTenths / 10f,
    )
  }
}
