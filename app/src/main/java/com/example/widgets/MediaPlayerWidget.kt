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
    val bridge = MediaControlBridge(context)
    bridge.syncActiveMediaSession()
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
        setTextViewText(android.R.id.text1, "Медиа-плеер & Spotify: открыть")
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
        .background(GlanceTheme.colors.widgetBackground)
        .cornerRadius(26.dp)
        .padding(12.dp)
        .clickable(actionStartActivity(launchIntent)),
  ) {
    // Top player card
    Row(
      modifier = GlanceModifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      // Album art squircle
      Box(
        modifier =
          GlanceModifier
            .size(if (isCompact) 44.dp else 54.dp)
            .background(ColorProvider(Color(0xFF1DB954)))
            .cornerRadius(16.dp),
        contentAlignment = Alignment.Center,
      ) {
        if (artBitmap != null) {
          Image(
            provider = ImageProvider(artBitmap),
            contentDescription = pb.trackTitle,
            contentScale = ContentScale.Crop,
            modifier = GlanceModifier.fillMaxSize().cornerRadius(16.dp),
          )
        } else {
          Text(
            text = "♫",
            style = TextStyle(color = ColorProvider(Color.White), fontSize = 22.sp, fontWeight = FontWeight.Bold),
          )
        }
      }

      Spacer(modifier = GlanceModifier.width(10.dp))

      Column(modifier = GlanceModifier.defaultWeight()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Box(
            modifier =
              GlanceModifier
                .background(
                  if (isSpotify) ColorProvider(Color(0xFF1DB954)) else GlanceTheme.colors.secondaryContainer
                )
                .cornerRadius(8.dp)
                .padding(horizontal = 6.dp, vertical = 2.dp),
          ) {
            Text(
              text = if (isSpotify) "Spotify" else "Медиа",
              style =
                TextStyle(
                  color = if (isSpotify) ColorProvider(Color.Black) else GlanceTheme.colors.onSecondaryContainer,
                  fontSize = 9.sp,
                  fontWeight = FontWeight.Bold,
                ),
            )
          }
        }
        Spacer(modifier = GlanceModifier.height(2.dp))
        Text(
          text = pb.trackTitle,
          maxLines = 1,
          style = TextStyle(color = GlanceTheme.colors.onSurface, fontSize = 14.sp, fontWeight = FontWeight.Bold),
        )
        if (!isCompact) {
          Text(
            text = pb.artistName,
            maxLines = 1,
            style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = 11.sp),
          )
        }
      }

      if (isCompact) {
        Spacer(modifier = GlanceModifier.width(4.dp))
        PlayPausePill(isPlaying = pb.isPlaying)
      }
    }

    // Transport controls bar (for wide, medium, expanded)
    if (!isCompact) {
      Spacer(modifier = GlanceModifier.height(10.dp))
      Row(
        modifier = GlanceModifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        TransportPillButton(
          label = "⏮",
          onClick = actionRunCallback<MediaTransportAction>(actionParametersOf(MediaTransportAction.KEY_CMD to "prev")),
          modifier = GlanceModifier.defaultWeight(),
        )
        Spacer(modifier = GlanceModifier.width(8.dp))
        Box(
          modifier =
            GlanceModifier
              .defaultWeight()
              .height(38.dp)
              .background(ColorProvider(Color(0xFF1DB954)))
              .cornerRadius(19.dp)
              .clickable(
                actionRunCallback<MediaTransportAction>(
                  actionParametersOf(MediaTransportAction.KEY_CMD to "play_pause")
                )
              ),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = if (pb.isPlaying) "⏸ Пауза" else "▶ Играть",
            style = TextStyle(color = ColorProvider(Color.Black), fontSize = 12.sp, fontWeight = FontWeight.Bold),
          )
        }
        Spacer(modifier = GlanceModifier.width(8.dp))
        TransportPillButton(
          label = "⏭",
          onClick = actionRunCallback<MediaTransportAction>(actionParametersOf(MediaTransportAction.KEY_CMD to "next")),
          modifier = GlanceModifier.defaultWeight(),
        )
      }
    }

    // Spotify Playlists Shelf on Medium / Expanded
    if (showPlaylists) {
      Spacer(modifier = GlanceModifier.height(10.dp))
      Text(
        text = "Плейлисты Spotify",
        style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = 11.sp, fontWeight = FontWeight.Medium),
      )
      Spacer(modifier = GlanceModifier.height(6.dp))
      val maxRows = if (size.height >= 260.dp) 3 else 2
      state.playlists.filter { it.isPinned }.ifEmpty { state.playlists }.take(maxRows).forEach { playlist ->
        SpotifyPlaylistRow(playlist = playlist, isActive = pb.activePlaylistId == playlist.id)
        Spacer(modifier = GlanceModifier.height(5.dp))
      }
    }
  }
}

@Composable
private fun PlayPausePill(isPlaying: Boolean) {
  Box(
    modifier =
      GlanceModifier
        .size(38.dp)
        .background(ColorProvider(Color(0xFF1DB954)))
        .cornerRadius(19.dp)
        .clickable(
          actionRunCallback<MediaTransportAction>(
            actionParametersOf(MediaTransportAction.KEY_CMD to "play_pause")
          )
        ),
    contentAlignment = Alignment.Center,
  ) {
    Text(
      text = if (isPlaying) "⏸" else "▶",
      style = TextStyle(color = ColorProvider(Color.Black), fontSize = 15.sp, fontWeight = FontWeight.Bold),
    )
  }
}

@Composable
private fun TransportPillButton(
  label: String,
  onClick: androidx.glance.action.Action,
  modifier: GlanceModifier = GlanceModifier,
) {
  Box(
    modifier =
      modifier
        .height(38.dp)
        .background(GlanceTheme.colors.surfaceVariant)
        .cornerRadius(19.dp)
        .clickable(onClick),
    contentAlignment = Alignment.Center,
  ) {
    Text(
      text = label,
      style = TextStyle(color = GlanceTheme.colors.onSurface, fontSize = 15.sp, fontWeight = FontWeight.Bold),
    )
  }
}

@Composable
private fun SpotifyPlaylistRow(
  playlist: SpotifyPlaylistItem,
  isActive: Boolean,
) {
  Row(
    modifier =
      GlanceModifier
        .fillMaxWidth()
        .background(
          if (isActive) GlanceTheme.colors.primaryContainer else GlanceTheme.colors.surfaceVariant
        )
        .cornerRadius(14.dp)
        .padding(horizontal = 10.dp, vertical = 6.dp)
        .clickable(
          actionRunCallback<OpenSpotifyPlaylistAction>(
            actionParametersOf(OpenSpotifyPlaylistAction.KEY_PLAYLIST_ID to playlist.id)
          )
        ),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Box(
      modifier = GlanceModifier.size(10.dp).background(ColorProvider(Color(playlist.accentHex))).cornerRadius(5.dp),
    ) {}
    Spacer(modifier = GlanceModifier.width(8.dp))
    Text(
      text = playlist.title,
      maxLines = 1,
      modifier = GlanceModifier.defaultWeight(),
      style = TextStyle(color = GlanceTheme.colors.onSurface, fontSize = 12.sp, fontWeight = FontWeight.Medium),
    )
    Text(
      text = "Открыть ↗",
      style = TextStyle(color = ColorProvider(Color(0xFF1DB954)), fontSize = 11.sp, fontWeight = FontWeight.Bold),
    )
  }
}
