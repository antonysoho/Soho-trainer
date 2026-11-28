package com.example.data.model

import kotlinx.serialization.Serializable

@Serializable
enum class DeviceCategory(val label: String) {
  PHONE("Смартфон"),
  EARBUDS("Наушники"),
  WATCH("Часы"),
  FITNESS_BAND("Браслет"),
  TABLET("Планшет"),
}

@Serializable
data class TrackedDeviceBattery(
  val id: String,
  val name: String,
  val category: DeviceCategory,
  val batteryPercent: Int?, // null = connected/paired without battery telemetry
  val isCharging: Boolean = false,
  val isConnected: Boolean = false,
  val isPhoneSelf: Boolean = false,
  val pinnedToWidget: Boolean = true,
  val updatedAtMillis: Long = System.currentTimeMillis(),
)

@Serializable
data class BatterySuiteState(
  val devices: List<TrackedDeviceBattery> = emptyList(),
  val bluetoothPermissionGranted: Boolean = false,
  val phoneTempCelsius: Float = 0f,
  val lastUpdatedMillis: Long = System.currentTimeMillis(),
)
