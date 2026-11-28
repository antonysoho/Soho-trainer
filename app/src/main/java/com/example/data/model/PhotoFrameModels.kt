package com.example.data.model

import kotlinx.serialization.Serializable

@Serializable
enum class PhotoSourceType {
  BUNDLED,
  LOCAL_GALLERY,
  CLOUD_URL,
  CLOUD_DOCUMENT,
}

@Serializable
enum class RotationInterval(val label: String, val minutes: Long) {
  MANUAL("Вручную", 0L),
  FIFTEEN_MIN("15 мин", 15L),
  THIRTY_MIN("30 мин", 30L),
  ONE_HOUR("1 час", 60L),
  SIX_HOURS("6 часов", 360L),
  DAILY("24 часа", 1440L),
}

@Serializable
enum class FrameStyle(val label: String) {
  EDITORIAL("Pixel Glass"),
  POLAROID("Полароид"),
  MINIMAL("Чистый кадр"),
}

@Serializable
data class PhotoEntry(
  val id: String,
  val title: String,
  val sourceType: PhotoSourceType,
  val localPath: String? = null,
  val drawableName: String? = null,
  val cloudUrl: String? = null,
  val addedAtMillis: Long = System.currentTimeMillis(),
)

@Serializable
data class PhotoFrameState(
  val photos: List<PhotoEntry> = emptyList(),
  val currentIndex: Int = 0,
  val interval: RotationInterval = RotationInterval.ONE_HOUR,
  val shuffle: Boolean = false,
  val frameStyle: FrameStyle = FrameStyle.EDITORIAL,
  val showClockPill: Boolean = true,
  val lastRotatedAt: Long = System.currentTimeMillis(),
  val cloudSyncStatus: String = "Готово",
)
