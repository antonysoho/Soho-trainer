package com.example.data.model

import kotlinx.serialization.Serializable

@Serializable
data class SpotifyPlaylistItem(
  val id: String,
  val title: String,
  val subtitle: String,
  val spotifyUri: String,
  val webUrl: String,
  val coverLocalPath: String? = null,
  val accentHex: Long = 0xFFD71921L,
  val isPinned: Boolean = true,
)

@Serializable
data class MediaPlaybackState(
  val trackTitle: String = "Нет активного трека",
  val artistName: String = "Запустите Spotify или плеер",
  val albumName: String = "",
  val packageName: String = "",
  val isPlaying: Boolean = false,
  val positionMs: Long = 0L,
  val durationMs: Long = 0L,
  val artLocalPath: String? = null,
  val artSignature: String = "",
  val hasNotificationAccess: Boolean = false,
  val activePlaylistId: String? = null,
  val revision: Long = 0L,
  val updatedAtMillis: Long = System.currentTimeMillis(),
)

@Serializable
data class MediaSuiteState(
  val playback: MediaPlaybackState = MediaPlaybackState(),
  val playlists: List<SpotifyPlaylistItem> = emptyList(),
  val isFetchingPlaylist: Boolean = false,
  val playlistMessage: String? = null,
)
