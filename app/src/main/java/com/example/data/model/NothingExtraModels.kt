package com.example.data.model

import kotlinx.serialization.Serializable

@Serializable
data class NothingNoteItem(
  val id: String,
  val text: String,
  val isDone: Boolean = false,
)

@Serializable
data class NothingNotesState(
  val title: String = "ЗАМЕТКИ",
  val notes: List<NothingNoteItem> =
    listOf(
      NothingNoteItem("n1", "Проверить заряд Pixel Buds", false),
      NothingNoteItem("n2", "Синхронизировать Fitbit вечером", false),
      NothingNoteItem("n3", "Поймать дикого покемона на виджете", true),
    ),
)

@Serializable
enum class NothingProgressMode(val label: String) {
  DAY_PROGRESS("День"),
  YEAR_PROGRESS("Год"),
  CUSTOM_COUNTER("Цель"),
}

@Serializable
data class NothingProgressState(
  val mode: NothingProgressMode = NothingProgressMode.DAY_PROGRESS,
  val customLabel: String = "ЦЕЛЬ ШАГОВ",
  val customCurrent: Int = 42,
  val customTarget: Int = 100,
)

@Serializable
enum class NothingQuickActionType(val label: String, val shortCode: String) {
  WIFI("Wi-Fi", "WI-FI"),
  BLUETOOTH("Bluetooth", "BT"),
  SPOTIFY("Spotify", "SPT"),
  ALARM("Будильник", "ALM"),
  CAMERA("Камера", "CAM"),
  SETTINGS("Настройки", "SET"),
}

@Serializable
data class NothingQuickPanelState(
  val enabledActions: List<NothingQuickActionType> =
    listOf(
      NothingQuickActionType.WIFI,
      NothingQuickActionType.BLUETOOTH,
      NothingQuickActionType.SPOTIFY,
      NothingQuickActionType.ALARM,
      NothingQuickActionType.CAMERA,
      NothingQuickActionType.SETTINGS,
    ),
)

@Serializable
data class NothingClockState(
  val cityLabel: String = "LOCAL",
  val showSecondsDot: Boolean = true,
  val showDateLine: Boolean = true,
)
