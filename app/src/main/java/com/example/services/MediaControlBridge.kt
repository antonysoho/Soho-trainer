package com.example.services

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.media.AudioManager
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.net.Uri
import android.os.SystemClock
import android.view.KeyEvent
import com.example.data.local.WidgetSuiteRepository
import com.example.data.model.MediaPlaybackState
import com.example.data.model.SpotifyPlaylistItem
import com.example.media.PixelMediaNotificationListener
import com.example.widgets.WidgetUpdateCoordinator
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.net.URLEncoder
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject

class MediaControlBridge(private val context: Context) {

  private val repository = WidgetSuiteRepository(context)
  private val httpClient = OkHttpClient()

  private fun artDir(): File = File(context.filesDir, "media_art").apply { mkdirs() }

  fun hasNotificationAccess(): Boolean = PixelMediaNotificationListener.isEnabled(context)

  private fun getActiveController(): MediaController? {
    if (!hasNotificationAccess()) return null
    return runCatching {
      val msm = context.getSystemService(Context.MEDIA_SESSION_SERVICE) as MediaSessionManager
      val listenerComponent = ComponentName(context, PixelMediaNotificationListener::class.java)
      val controllers = msm.getActiveSessions(listenerComponent)
      controllers.firstOrNull { it.packageName == "com.spotify.music" }
        ?: controllers.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PLAYING }
        ?: controllers.firstOrNull()
    }.getOrNull()
  }

  suspend fun syncActiveMediaSession() {
    syncFromController(getActiveController())
  }

  suspend fun syncFromController(controller: MediaController?) {
    withContext(Dispatchers.IO) {
      val hasAccess = hasNotificationAccess()
      val prevState = repository.getMediaSuiteState().playback

      if (controller == null) {
        repository.updateMediaSuite { prev ->
          prev.copy(
            playback =
              prev.playback.copy(
                hasNotificationAccess = hasAccess,
                updatedAtMillis = System.currentTimeMillis(),
              )
          )
        }
        WidgetUpdateCoordinator.updateMediaWidget(context)
        return@withContext
      }

      val meta = controller.metadata
      val pb = controller.playbackState
      val title =
        meta?.getString(MediaMetadata.METADATA_KEY_TITLE)
          ?: meta?.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)
          ?: prevState.trackTitle.takeIf { it != "Нет активного трека" }
          ?: "Без названия"
      val artist =
        meta?.getString(MediaMetadata.METADATA_KEY_ARTIST)
          ?: meta?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
          ?: controller.packageName
      val album = meta?.getString(MediaMetadata.METADATA_KEY_ALBUM) ?: ""
      val duration = meta?.getLong(MediaMetadata.METADATA_KEY_DURATION) ?: 0L
      val isPlaying = pb?.state == PlaybackState.STATE_PLAYING
      val pos = pb?.position ?: 0L

      val artBitmap =
        meta?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
          ?: meta?.getBitmap(MediaMetadata.METADATA_KEY_ART)
          ?: meta?.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)

      val signature = "${title}_${artist}_${album}_${artBitmap?.width ?: 0}_${artBitmap?.height ?: 0}"
      val nextRev = prevState.revision + 1L

      var newArtPath = prevState.artLocalPath
      if (artBitmap != null) {
        val baos = ByteArrayOutputStream()
        artBitmap.compress(Bitmap.CompressFormat.JPEG, 86, baos)
        val bytes = baos.toByteArray()
        val artSig = "${signature}_${bytes.size}_${bytes.contentHashCode()}"
        if (artSig != prevState.artSignature || prevState.artLocalPath == null) {
          // Delete stale cached covers so Glance/RemoteViews always loads the fresh cover
          artDir().listFiles()?.filter { it.name.startsWith("art_rev_") }?.forEach { runCatching { it.delete() } }
          val file = File(artDir(), "art_rev_${nextRev}.jpg")
          runCatching {
            FileOutputStream(file).use { it.write(bytes) }
            newArtPath = file.absolutePath
          }
          repository.updateMediaSuite { prev ->
            prev.copy(
              playback =
                MediaPlaybackState(
                  trackTitle = title,
                  artistName = artist,
                  albumName = album,
                  packageName = controller.packageName,
                  isPlaying = isPlaying,
                  positionMs = pos,
                  durationMs = duration,
                  artLocalPath = newArtPath,
                  artSignature = artSig,
                  hasNotificationAccess = hasAccess,
                  activePlaylistId = prev.playback.activePlaylistId,
                  revision = nextRev,
                  updatedAtMillis = System.currentTimeMillis(),
                )
            )
          }
          WidgetUpdateCoordinator.updateMediaWidget(context)
          return@withContext
        }
      } else if (title != prevState.trackTitle || artist != prevState.artistName) {
        // Track changed without embedded bitmap yet (rare mid-transition); clear stale cover if album changed
        if (album != prevState.albumName) {
          newArtPath = null
        }
      }

      repository.updateMediaSuite { prev ->
        prev.copy(
          playback =
            MediaPlaybackState(
              trackTitle = title,
              artistName = artist,
              albumName = album,
              packageName = controller.packageName,
              isPlaying = isPlaying,
              positionMs = pos,
              durationMs = duration,
              artLocalPath = newArtPath,
              artSignature = prev.playback.artSignature,
              hasNotificationAccess = hasAccess,
              activePlaylistId = prev.playback.activePlaylistId,
              revision = nextRev,
              updatedAtMillis = System.currentTimeMillis(),
            )
        )
      }
      WidgetUpdateCoordinator.updateMediaWidget(context)
    }
  }

  suspend fun togglePlayPause() {
    withContext(Dispatchers.IO) {
      val controller = getActiveController()
      if (controller != null) {
        val isPlaying = controller.playbackState?.state == PlaybackState.STATE_PLAYING
        if (isPlaying) {
          controller.transportControls.pause()
        } else {
          controller.transportControls.play()
        }
        repository.updateMediaSuite { prev ->
          prev.copy(playback = prev.playback.copy(isPlaying = !isPlaying, revision = prev.playback.revision + 1))
        }
        WidgetUpdateCoordinator.updateMediaWidget(context)
        delay(180)
        syncFromController(getActiveController())
      } else {
        dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
        repository.updateMediaSuite { prev ->
          prev.copy(playback = prev.playback.copy(isPlaying = !prev.playback.isPlaying, revision = prev.playback.revision + 1))
        }
        WidgetUpdateCoordinator.updateMediaWidget(context)
      }
    }
  }

  suspend fun skipNext() {
    withContext(Dispatchers.IO) {
      val controller = getActiveController()
      if (controller != null) {
        controller.transportControls.skipToNext()
      } else {
        dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_NEXT)
      }
      delay(250)
      syncFromController(getActiveController())
    }
  }

  suspend fun skipPrevious() {
    withContext(Dispatchers.IO) {
      val controller = getActiveController()
      if (controller != null) {
        controller.transportControls.skipToPrevious()
      } else {
        dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_PREVIOUS)
      }
      delay(250)
      syncFromController(getActiveController())
    }
  }

  private fun dispatchMediaKey(keyCode: Int) {
    val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
    val now = SystemClock.uptimeMillis()
    audioManager.dispatchMediaKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, keyCode, 0))
    audioManager.dispatchMediaKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_UP, keyCode, 0))
  }

  fun launchSpotifyPlaylist(playlist: SpotifyPlaylistItem) {
    val spotifyIntent =
      Intent(Intent.ACTION_VIEW, Uri.parse(playlist.spotifyUri)).apply {
        setPackage("com.spotify.music")
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
    val startedSpotify =
      runCatching {
        context.startActivity(spotifyIntent)
        true
      }.getOrDefault(false)

    if (!startedSpotify) {
      val browserIntent =
        Intent(Intent.ACTION_VIEW, Uri.parse(playlist.webUrl)).apply {
          addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
      runCatching { context.startActivity(browserIntent) }
    }
  }

  suspend fun addSpotifyPlaylistByUrl(rawInput: String): Result<SpotifyPlaylistItem> =
    withContext(Dispatchers.IO) {
      runCatching {
        val trimmed = rawInput.trim()
        val webUrl = normalizeSpotifyUrl(trimmed)
        val spotifyUri = toSpotifyUri(webUrl)

        val encoded = URLEncoder.encode(webUrl, "UTF-8")
        val oembedReq =
          Request.Builder()
            .url("https://open.spotify.com/oembed?url=$encoded")
            .header("User-Agent", "PixelWidgets/1.0")
            .build()

        var title = "Spotify Плейлист"
        var coverPath: String? = null
        val id = "sp_${UUID.randomUUID().toString().take(8)}"

        httpClient.newCall(oembedReq).execute().use { resp ->
          if (resp.isSuccessful) {
            val body = resp.body?.string()
            if (!body.isNullOrBlank()) {
              val json = JSONObject(body)
              title = json.optString("title").takeIf { it.isNotBlank() } ?: title
              val thumbUrl = json.optString("thumbnail_url")
              if (thumbUrl.isNotBlank()) {
                coverPath = downloadCover(thumbUrl, File(artDir(), "$id.jpg"))
              }
            }
          }
        }

        val item =
          SpotifyPlaylistItem(
            id = id,
            title = title,
            subtitle = "Spotify · Добавлен вручную",
            spotifyUri = spotifyUri,
            webUrl = webUrl,
            coverLocalPath = coverPath,
            accentHex = 0xFFD71921L,
            isPinned = true,
          )

        repository.updateMediaSuite { prev ->
          prev.copy(
            playlists = listOf(item) + prev.playlists,
            playlistMessage = "Добавлен: $title",
          )
        }
        WidgetUpdateCoordinator.updateMediaWidget(context)
        item
      }
    }

  private fun downloadCover(url: String, outFile: File): String? {
    return runCatching {
      val req = Request.Builder().url(url).build()
      httpClient.newCall(req).execute().use { resp ->
        if (!resp.isSuccessful) return null
        val bytes = resp.body?.bytes() ?: return null
        FileOutputStream(outFile).use { it.write(bytes) }
        outFile.absolutePath
      }
    }.getOrNull()
  }

  private fun normalizeSpotifyUrl(input: String): String {
    if (input.startsWith("https://open.spotify.com/")) return input.substringBefore("?")
    if (input.startsWith("spotify:playlist:")) {
      val id = input.removePrefix("spotify:playlist:")
      return "https://open.spotify.com/playlist/$id"
    }
    if (input.startsWith("spotify:album:")) {
      val id = input.removePrefix("spotify:album:")
      return "https://open.spotify.com/album/$id"
    }
    error("Укажите ссылку вида open.spotify.com/playlist/... или spotify:playlist:...")
  }

  private fun toSpotifyUri(webUrl: String): String {
    val uri = Uri.parse(webUrl)
    val segments = uri.pathSegments
    return if (segments.size >= 2) {
      "spotify:${segments[0]}:${segments[1]}"
    } else {
      webUrl
    }
  }
}
