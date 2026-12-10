package com.example.widgets

import android.content.Context
import android.view.KeyEvent
import android.widget.RemoteViews
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.LocalSize
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.AndroidRemoteViews
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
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
import com.example.R
import com.example.data.local.WidgetSuiteRepository
import com.example.data.model.AppLanguage
import com.example.data.model.DayTimePhase
import com.example.data.model.PokeGameCatalog
import com.example.data.model.PokemonAura
import com.example.services.MusicPlayerHelper
import com.example.services.PokemonSpriteService
import com.example.services.WidgetBitmapHelper
import java.util.Calendar
import kotlinx.coroutines.delay

class MusicWidgetReceiver : GlanceAppWidgetReceiver() {
  override val glanceAppWidget: GlanceAppWidget = MusicWidget()
}

private val KEY_MEDIA_CODE = ActionParameters.Key<Int>("media_key_code")
private val KEY_OPEN_PLAYER = ActionParameters.Key<Boolean>("open_player")
private val KEY_OPEN_TRACK_ACCESS = ActionParameters.Key<Boolean>("open_track_access")

class MusicWidgetControlAction : ActionCallback {
  override suspend fun onAction(
    context: Context,
    glanceId: GlanceId,
    parameters: ActionParameters,
  ) {
    if (parameters[KEY_OPEN_TRACK_ACCESS] == true) {
      MusicPlayerHelper.openTrackAccessSettings(context)
      return
    }
    if (parameters[KEY_OPEN_PLAYER] == true) {
      MusicPlayerHelper.openSystemMusicApp(context)
      return
    }
    val code = parameters[KEY_MEDIA_CODE] ?: KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE
    MusicPlayerHelper.sendMediaKey(context, code)
    delay(280L)
    WidgetUpdateCoordinator.updateAllWidgets(context)
  }
}

class MusicWidget : GlanceAppWidget() {

  override val sizeMode: SizeMode = SizeMode.Exact

  override suspend fun provideGlance(context: Context, id: GlanceId) {
    val repo = WidgetSuiteRepository(context)
    val spriteService = PokemonSpriteService(context)
    val state = repo.updatePokeGame { PokeGameCatalog.syncScreensaverProgress(it) }
    val lang = state.language
    val music = MusicPlayerHelper.readSnapshot(context, lang)

    val dex = state.screensaverDexNumber
    val poke = PokeGameCatalog.findByDex(dex)
    val entry = state.caughtEntries[dex]
    val aura = entry?.specialAura ?: PokemonAura.NONE
    val spriteBmp =
      kotlinx.coroutines.withTimeoutOrNull(1_600L) {
        spriteService.ensureSpriteCached(dex)
      } ?: spriteService.loadCachedSpriteBitmap(dex)

    val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    val isNight = (hour >= 23 || hour < 7) && !music.isPlaying

    val frames =
      WidgetBitmapHelper.renderCompanionBadgeFrames(
        pokemon = poke,
        spriteBitmap = spriteBmp,
        aura = aura,
        hat = state.equippedHat,
        weather = null,
        isMusicActive = music.isPlaying,
        isSleeping = isNight,
        sizePx = 72,
      )

    val companionRemoteViews =
      RemoteViews(context.packageName, R.layout.widget_companion_flipper).apply {
        FRAME_VIEW_IDS.forEachIndexed { idx, viewId ->
          setImageViewBitmap(viewId, frames.getOrNull(idx) ?: frames.first())
        }
      }

    provideContent {
      GlanceTheme {
        val widgetSize = LocalSize.current
        val pad = if (widgetSize.width < 150.dp || widgetSize.height < 120.dp) 10.dp else 14.dp
        val availWidth = (widgetSize.width - pad * 2).coerceAtLeast(88.dp)
        val isCompactHeight = widgetSize.height < 126.dp

        val basePlay = if (isCompactHeight) 34.dp else 40.dp
        val baseSide = if (isCompactHeight) 30.dp else 34.dp
        val gap = if (availWidth < 130.dp) 6.dp else 10.dp
        val maxButtonsSum = (availWidth - gap * 2).coerceAtLeast(66.dp)
        val totalWanted = basePlay + baseSide * 2
        val scale = if (totalWanted > maxButtonsSum) (maxButtonsSum.value / totalWanted.value).coerceIn(0.65f, 1f) else 1f
        val playSize = (basePlay.value * scale).toInt().coerceAtLeast(24).dp
        val sideSize = (baseSide.value * scale).toInt().coerceAtLeast(22).dp
        val spriteSize = if (isCompactHeight) 40.dp else 48.dp

        Box(
          modifier =
            GlanceModifier
              .fillMaxSize()
              .background(ColorProvider(Color(0xFF16181E)))
              .cornerRadius(24.dp)
              .padding(pad),
        ) {
          Column(
            modifier = GlanceModifier.fillMaxSize(),
            verticalAlignment = Alignment.Vertical.CenterVertically,
          ) {
            val pokeName = poke.displayName(lang)
            val needsTrackAccess = !music.hasTrackAccess
            val headerClickAction =
              if (needsTrackAccess) {
                actionRunCallback<MusicWidgetControlAction>(actionParametersOf(KEY_OPEN_TRACK_ACCESS to true))
              } else {
                actionRunCallback<MusicWidgetControlAction>(actionParametersOf(KEY_OPEN_PLAYER to true))
              }

            Row(
              modifier = GlanceModifier.fillMaxWidth().clickable(headerClickAction),
              verticalAlignment = Alignment.Vertical.CenterVertically,
            ) {
              Box(modifier = GlanceModifier.size(spriteSize)) {
                AndroidRemoteViews(
                  remoteViews = companionRemoteViews,
                  modifier = GlanceModifier.fillMaxSize(),
                )
              }
              Spacer(modifier = GlanceModifier.width(if (availWidth < 140.dp) 6.dp else 10.dp))
              Column(modifier = GlanceModifier.defaultWeight()) {
                Text(
                  text =
                    when {
                      music.isPlaying && lang == AppLanguage.RU -> "♪ $pokeName танцует"
                      music.isPlaying -> "♪ $pokeName dancing"
                      else -> "SOHO MUSIC"
                    },
                  maxLines = 1,
                  style = TextStyle(
                    color = ColorProvider(if (music.isPlaying) Color(0xFF22D3EE) else Color(0xFF9A9CA2)),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                  ),
                )
                Text(
                  text = music.trackTitle,
                  maxLines = 1,
                  style = TextStyle(
                    color = ColorProvider(Color(0xFFF5F5F7)),
                    fontSize = if (isCompactHeight) 13.sp else 14.sp,
                    fontWeight = FontWeight.Bold,
                  ),
                )
                Text(
                  text =
                    if (needsTrackAccess) {
                      if (lang == AppLanguage.RU) "Вкл. названия треков →" else "Enable track titles →"
                    } else {
                      music.artistName
                    },
                  maxLines = 1,
                  style = TextStyle(
                    color = ColorProvider(if (needsTrackAccess) Color(0xFFFBBF24) else Color(0xFFA1A1AA)),
                    fontSize = 11.sp,
                  ),
                )
              }
            }

            Spacer(modifier = GlanceModifier.height(if (isCompactHeight) 6.dp else 10.dp))

            Row(
              modifier = GlanceModifier.fillMaxWidth(),
              horizontalAlignment = Alignment.Horizontal.CenterHorizontally,
              verticalAlignment = Alignment.Vertical.CenterVertically,
            ) {
              Box(
                modifier =
                  GlanceModifier
                    .size(sideSize)
                    .cornerRadius(sideSize / 2)
                    .background(ColorProvider(Color(0xFF23262F)))
                    .clickable(
                      actionRunCallback<MusicWidgetControlAction>(
                        actionParametersOf(KEY_MEDIA_CODE to KeyEvent.KEYCODE_MEDIA_PREVIOUS)
                      )
                    ),
                contentAlignment = Alignment.Center,
              ) {
                Text("⏮", style = TextStyle(color = ColorProvider(Color(0xFFF5F5F7)), fontSize = 12.sp))
              }

              Spacer(modifier = GlanceModifier.width(gap))

              Box(
                modifier =
                  GlanceModifier
                    .size(playSize)
                    .cornerRadius(playSize / 2)
                    .background(ColorProvider(if (music.isPlaying) Color(0xFFD71921) else Color(0xFFF5F5F7)))
                    .clickable(
                      actionRunCallback<MusicWidgetControlAction>(
                        actionParametersOf(KEY_MEDIA_CODE to KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
                      )
                    ),
                contentAlignment = Alignment.Center,
              ) {
                Text(
                  text = if (music.isPlaying) "⏸" else "▶",
                  style = TextStyle(
                    color = ColorProvider(if (music.isPlaying) Color(0xFFFFFFFF) else Color(0xFF111214)),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                  ),
                )
              }

              Spacer(modifier = GlanceModifier.width(gap))

              Box(
                modifier =
                  GlanceModifier
                    .size(sideSize)
                    .cornerRadius(sideSize / 2)
                    .background(ColorProvider(Color(0xFF23262F)))
                    .clickable(
                      actionRunCallback<MusicWidgetControlAction>(
                        actionParametersOf(KEY_MEDIA_CODE to KeyEvent.KEYCODE_MEDIA_NEXT)
                      )
                    ),
                contentAlignment = Alignment.Center,
              ) {
                Text("⏭", style = TextStyle(color = ColorProvider(Color(0xFFF5F5F7)), fontSize = 12.sp))
              }
            }
          }
        }
      }
    }
  }

  companion object {
    private val FRAME_VIEW_IDS =
      intArrayOf(
        R.id.comp_frame_0,
        R.id.comp_frame_1,
        R.id.comp_frame_2,
        R.id.comp_frame_3,
        R.id.comp_frame_4,
        R.id.comp_frame_5,
        R.id.comp_frame_6,
        R.id.comp_frame_7,
      )
  }
}
