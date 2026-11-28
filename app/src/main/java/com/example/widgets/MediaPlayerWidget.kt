package com.example.widgets

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.widget.RemoteViews
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalSize
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontFamily
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.example.MainActivity
import com.example.data.local.WidgetSuiteRepository
import com.example.data.model.MediaSuiteState
import com.example.data.model.SpotifyPlaylistItem
import com.example.services.MediaControlBridge
import com.example.services.WidgetBitmapHelper
import java.io.File

class MediaPlayerWidgetReceiver : GlanceAppWidgetReceiver() {
  override val glanceAppWidget: GlanceAppWidget = MediaPlayerWidget()
}

class MediaTransportAction : ActionCallback {
  override suspend fun onAction(
    context: Context,
    glanceId: GlanceId,
    parameters: ActionParameters,
  ) {
    val cmd = parameters[KEY_CMD] ?: "play_pause"
    val bridge = MediaControlBridge(context)
    when (cmd) {
      "prev" -> bridge.skipPrevious()
      "next" -> bridge.skipNext()
      else -> bridge.togglePlayPause()
    }
    MediaPlayerWidget().update(context, glanceId)
  }

  companion object {
    val KEY_CMD = ActionParameters.Key<String>("media_cmd")
  }
}

class OpenSpotifyPlaylistAction : ActionCallback {
  override suspend fun onAction(
    context: Context,
    glanceId: GlanceId,
    parameters: ActionParameters,
  ) {
    val playlistId = parameters[KEY_PLAYLIST_ID] ?: return
    val repo = WidgetSuiteRepository(context)
    val state = repo.getMediaSuiteState()
    val playlist = state.playlists.firstOrNull { it.id == playlistId } ?: return
    repo.updateMediaSuite { prev ->
      prev.copy(playback = prev.playback.copy(activePlaylistId = playlist.id))
    }
    MediaControlBridge(context).launchSpotifyPlaylist(playlist)
    MediaPlayerWidget().update(context, glanceId)
  }

  companion object {
    val KEY_PLAYLIST_ID = ActionParameters.Key<String>("playlist_id")
  }
}

class MediaPlayerWidget : GlanceAppWidget() {

  override val sizeMode: SizeMode = SizeMode.Responsive(RESPONSIVE_BUCKETS)

  override suspend fun provideGlance(context: Context, id: GlanceId) {
    // Do NOT overwrite fresh listener state if listener already pushed; only sync if needed
    val bridge = MediaControlBridge(context)
    if (bridge.hasNotificationAccess()) {
      bridge.syncActiveMediaSession()
    }
    val state = WidgetSuiteRepository(context).getMediaSuiteState()

    val artBitmap: Bitmap? =
      state.playback.artLocalPath?.let { path ->
        WidgetBitmapHelper.decodeFileDownsampled(
          file = File(path),
          reqWidth = 180,
          reqHeight = 180,
          maxBytes = WidgetBitmapHelper.calculateWidgetMemoryCapBytes(context) / 2L,
        )
      }

    provideContent {
      GlanceTheme {
        MediaPlayerWidgetContent(
          context = context,
          state = state,
          artBitmap = artBitmap,
        )
      }
    }
  }

  override fun onCompositionError(
    context: Context,
    glanceId: GlanceId,
    appWidgetId: Int,
    throwable: Throwable,
  ) {
    val fallback =
      RemoteViews(context.packageName, android.R.layout.simple_list_item_1).apply {
        setTextViewText(android.R.id.text1, "NOTHING // ПЛЕЕР")
      }
    AppWidgetManager.getInstance(context).updateAppWidget(appWidgetId, fallback)
  }

  companion object {
    private val RESPONSIVE_BUCKETS =
      setOf(
        DpSize(110.dp, 110.dp),
        DpSize(240.dp, 110.dp),
        DpSize(240.dp, 190.dp),
        DpSize(310.dp, 280.dp),
      )
  }
}

@Composable
private fun MediaPlayerWidgetContent(
  context: Context,
  state: MediaSuiteState,
  artBitmap: Bitmap?,
) {
  val size = LocalSize.current
  val isCompact = size.width < 200.dp && size.height < 170.dp
  val showPlaylists = size.height >= 175.dp

  val launchIntent =
    Intent(context, MainActivity::class.java).apply { putExtra("open_tab", "media") }
  val pb = state.playback
  val isSpotify = pb.packageName.contains("spotify", ignoreCase = true)

  Column(
    modifier =
      GlanceModifier
        .fillMaxSize()
        .background(ColorProvider(Color(0xFF0E0F11)))
        .cornerRadius(24.dp)
        .padding(12.dp)
        .clickable(actionStartActivity(launchIntent)),
  ) {
    Row(
      modifier = GlanceModifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      // Vinyl / Nothing Squircle Art
      Box(
        modifier =
          GlanceModifier
            .size(if (isCompact) 44.dp else 54.dp)
            .background(ColorProvider(Color(0xFF1D1E22)))
            .cornerRadius(if (pb.isPlaying) 27.dp else 14.dp),
        contentAlignment = Alignment.Center,
      ) {
        if (artBitmap != null) {
          Image(
            provider = ImageProvider(artBitmap),
            contentDescription = pb.trackTitle,
            contentScale = ContentScale.Crop,
            modifier = GlanceModifier.fillMaxSize().cornerRadius(if (pb.isPlaying) 27.dp else 14.dp),
          )
        } else {
          Text(
            text = "◉",
            style = TextStyle(color = ColorProvider(Color(0xFFD71921)), fontSize = 22.sp, fontWeight = FontWeight.Bold),
          )
        }
      }

      Spacer(modifier = GlanceModifier.width(10.dp))

      Column(modifier = GlanceModifier.defaultWeight()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Box(
            modifier = GlanceModifier.size(6.dp).background(ColorProvider(if (pb.isPlaying) Color(0xFFD71921) else Color(0xFF6B6D73))).cornerRadius(3.dp),
          ) {}
          Spacer(modifier = GlanceModifier.width(5.dp))
          Text(
            text = if (isSpotify) "SPOTIFY" else "MEDIA",
            style = TextStyle(color = ColorProvider(Color(0xFF9A9CA2)), fontFamily = FontFamily.Monospace, fontSize = 9.sp, fontWeight = FontWeight.Bold),
          )
        }
        Spacer(modifier = GlanceModifier.height(2.dp))
        Text(
          text = pb.trackTitle,
          maxLines = 1,
          style = TextStyle(color = ColorProvider(Color(0xFFF3F3F1)), fontFamily = FontFamily.Monospace, fontSize = 13.sp, fontWeight = FontWeight.Bold),
        )
        if (!isCompact) {
          Text(
            text = pb.artistName,
            maxLines = 1,
            style = TextStyle(color = ColorProvider(Color(0xFF9A9CA2)), fontFamily = FontFamily.Monospace, fontSize = 10.sp),
          )
        }
      }

      if (isCompact) {
        Spacer(modifier = GlanceModifier.width(4.dp))
        Box(
          modifier =
            GlanceModifier
              .size(36.dp)
              .background(ColorProvider(Color(0xFFD71921)))
              .cornerRadius(18.dp)
              .clickable(actionRunCallback<MediaTransportAction>(actionParametersOf(MediaTransportAction.KEY_CMD to "play_pause"))),
          contentAlignment = Alignment.Center,
        ) {
          Text(if (pb.isPlaying) "⏸" else "▶", style = TextStyle(color = ColorProvider(Color(0xFFF3F3F1)), fontSize = 14.sp, fontWeight = FontWeight.Bold))
        }
      }
    }

    if (!isCompact) {
      Spacer(modifier = GlanceModifier.height(10.dp))
      Row(
        modifier = GlanceModifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        NothingTransportPill("⏮", "prev", GlanceModifier.defaultWeight())
        Spacer(modifier = GlanceModifier.width(8.dp))
        Box(
          modifier =
            GlanceModifier
              .defaultWeight()
              .height(36.dp)
              .background(ColorProvider(Color(0xFFD71921)))
              .cornerRadius(18.dp)
              .clickable(actionRunCallback<MediaTransportAction>(actionParametersOf(MediaTransportAction.KEY_CMD to "play_pause"))),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = if (pb.isPlaying) "PAUSE" else "PLAY",
            style = TextStyle(color = ColorProvider(Color(0xFFF3F3F1)), fontFamily = FontFamily.Monospace, fontSize = 11.sp, fontWeight = FontWeight.Bold),
          )
        }
        Spacer(modifier = GlanceModifier.width(8.dp))
        NothingTransportPill("⏭", "next", GlanceModifier.defaultWeight())
      }
    }

    if (showPlaylists) {
      Spacer(modifier = GlanceModifier.height(10.dp))
      Text(
        text = "SPOTIFY // PLAYLISTS",
        style = TextStyle(color = ColorProvider(Color(0xFF9A9CA2)), fontFamily = FontFamily.Monospace, fontSize = 10.sp),
      )
      Spacer(modifier = GlanceModifier.height(6.dp))
      val maxRows = if (size.height >= 260.dp) 3 else 2
      state.playlists.filter { it.isPinned }.ifEmpty { state.playlists }.take(maxRows).forEach { playlist ->
        NothingPlaylistRow(playlist = playlist, isActive = pb.activePlaylistId == playlist.id)
        Spacer(modifier = GlanceModifier.height(5.dp))
      }
    }
  }
}

@Composable
private fun NothingTransportPill(label: String, cmd: String, modifier: GlanceModifier) {
  Box(
    modifier =
      modifier
        .height(36.dp)
        .background(ColorProvider(Color(0xFF1D1E22)))
        .cornerRadius(18.dp)
        .clickable(actionRunCallback<MediaTransportAction>(actionParametersOf(MediaTransportAction.KEY_CMD to cmd))),
    contentAlignment = Alignment.Center,
  ) {
    Text(label, style = TextStyle(color = ColorProvider(Color(0xFFF3F3F1)), fontSize = 14.sp, fontWeight = FontWeight.Bold))
  }
}

@Composable
private fun NothingPlaylistRow(playlist: SpotifyPlaylistItem, isActive: Boolean) {
  Row(
    modifier =
      GlanceModifier
        .fillMaxWidth()
        .background(ColorProvider(if (isActive) Color(0xFF2B1417) else Color(0xFF191A1D)))
        .cornerRadius(12.dp)
        .padding(horizontal = 10.dp, vertical = 6.dp)
        .clickable(actionRunCallback<OpenSpotifyPlaylistAction>(actionParametersOf(OpenSpotifyPlaylistAction.KEY_PLAYLIST_ID to playlist.id))),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Box(modifier = GlanceModifier.size(7.dp).background(ColorProvider(if (isActive) Color(0xFFD71921) else Color(0xFFF3F3F1))).cornerRadius(4.dp)) {}
    Spacer(modifier = GlanceModifier.width(8.dp))
    Text(
      text = playlist.title.uppercase(),
      maxLines = 1,
      modifier = GlanceModifier.defaultWeight(),
      style = TextStyle(color = ColorProvider(Color(0xFFF3F3F1)), fontFamily = FontFamily.Monospace, fontSize = 11.sp),
    )
    Text(
      text = "↗",
      style = TextStyle(color = ColorProvider(Color(0xFFD71921)), fontFamily = FontFamily.Monospace, fontSize = 12.sp, fontWeight = FontWeight.Bold),
    )
  }
}
