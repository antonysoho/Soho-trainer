package com.example.services

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothClass
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.BatteryManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.example.data.model.DeviceCategory
import com.example.data.model.TrackedDeviceBattery
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class BatterySnapshot(
  val devices: List<TrackedDeviceBattery>,
  val bluetoothGranted: Boolean,
  val phoneTempCelsius: Float,
)

class DeviceBatteryReader(private val context: Context) {

  fun hasBluetoothPermission(): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
      ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) ==
        PackageManager.PERMISSION_GRANTED
    } else {
      ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH) ==
        PackageManager.PERMISSION_GRANTED
    }
  }

  @SuppressLint("MissingPermission")
  suspend fun readAllDevices(): BatterySnapshot =
    withContext(Dispatchers.IO) {
      val devices = mutableListOf<TrackedDeviceBattery>()

      // 1. Real Pixel / Phone Battery via BatteryManager & Sticky Broadcast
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
      val status = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
      val isCharging =
        status == BatteryManager.BATTERY_STATUS_CHARGING ||
          status == BatteryManager.BATTERY_STATUS_FULL
      val tempTenths = batteryIntent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0
      val tempCelsius = tempTenths / 10f

      val modelName =
        Build.MODEL?.takeIf { it.isNotBlank() } ?: "Pixel"

      devices.add(
        TrackedDeviceBattery(
          id = "device_phone_self",
          name = modelName,
          category = DeviceCategory.PHONE,
          batteryPercent = capacity,
          isCharging = isCharging,
          isConnected = true,
          isPhoneSelf = true,
          pinnedToWidget = true,
        )
      )

      // 2. Real Bluetooth Audio / Wearable Devices
      val btGranted = hasBluetoothPermission()
      if (btGranted) {
        val btManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        val adapter: BluetoothAdapter? = btManager?.adapter
        val activeAudioNames = readActiveAudioDeviceAddressesOrNames()

        val bonded = runCatching { adapter?.bondedDevices.orEmpty() }.getOrDefault(emptySet())
        bonded.forEach { btDevice ->
          val name = runCatching { btDevice.name }.getOrNull()?.takeIf { it.isNotBlank() } ?: return@forEach
          val address = runCatching { btDevice.address }.getOrDefault(name)
          val batteryLevel = readBluetoothBatteryLevel(btDevice)
          val connected = isBluetoothDeviceConnected(btDevice) || activeAudioNames.contains(name)
          val category = inferCategory(btDevice, name)

          devices.add(
            TrackedDeviceBattery(
              id = "bt_$address",
              name = name,
              category = category,
              batteryPercent = batteryLevel,
              isCharging = false,
              isConnected = connected,
              isPhoneSelf = false,
              pinnedToWidget = connected || batteryLevel != null,
            )
          )
        }
      }

      // Sort: Phone first, then connected devices with known battery, then paired
      val sorted =
        devices.sortedWith(
          compareByDescending<TrackedDeviceBattery> { it.isPhoneSelf }
            .thenByDescending { it.isConnected }
            .thenByDescending { it.batteryPercent != null }
            .thenBy { it.name }
        )

      BatterySnapshot(
        devices = sorted,
        bluetoothGranted = btGranted,
        phoneTempCelsius = tempCelsius,
      )
    }

  private fun readActiveAudioDeviceAddressesOrNames(): Set<String> {
    val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return emptySet()
    return runCatching {
      audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
        .filter {
          it.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
            it.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO ||
            it.type == AudioDeviceInfo.TYPE_BLE_HEADSET ||
            it.type == AudioDeviceInfo.TYPE_BLE_SPEAKER
        }
        .mapNotNull { it.productName?.toString() }
        .toSet()
    }.getOrDefault(emptySet())
  }

  private fun readBluetoothBatteryLevel(device: BluetoothDevice): Int? {
    return runCatching {
      val method = device.javaClass.getMethod("getBatteryLevel")
      val value = method.invoke(device) as? Int ?: -1
      if (value in 0..100) value else null
    }.getOrNull()
  }

  private fun isBluetoothDeviceConnected(device: BluetoothDevice): Boolean {
    return runCatching {
      val method = device.javaClass.getMethod("isConnected")
      (method.invoke(device) as? Boolean) == true
    }.getOrDefault(false)
  }

  @SuppressLint("MissingPermission")
  private fun inferCategory(device: BluetoothDevice, name: String): DeviceCategory {
    val lower = name.lowercase()
    return when {
      lower.contains("fitbit") || lower.contains("band") || lower.contains("charge") || lower.contains("inspire") ->
        DeviceCategory.FITNESS_BAND
      lower.contains("watch") || lower.contains("wear") || lower.contains("garmin") ->
        DeviceCategory.WATCH
      lower.contains("buds") || lower.contains("airpods") || lower.contains("sony") ||
        lower.contains("wh-") || lower.contains("wf-") || lower.contains("head") || lower.contains("ear") ->
        DeviceCategory.EARBUDS
      lower.contains("tab") || lower.contains("pad") -> DeviceCategory.TABLET
      else -> {
        val major = runCatching { device.bluetoothClass?.majorDeviceClass }.getOrNull()
        when (major) {
          BluetoothClass.Device.Major.WEARABLE -> DeviceCategory.WATCH
          BluetoothClass.Device.Major.AUDIO_VIDEO -> DeviceCategory.EARBUDS
          else -> DeviceCategory.EARBUDS
        }
      }
    }
  }
}
