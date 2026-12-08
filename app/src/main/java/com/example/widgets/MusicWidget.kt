package com.example.widgets

import android.content.Context
import android.view.KeyEvent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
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
import com.example.data.local.WidgetSuiteRepository
import com.example.data.model.AppLanguage
import com.example.data.model.PokeGameCatalog
import com.example.data.model.PokemonAura
import com.example.services.MusicPlayerHelper
import com.example.services.PokemonSpriteService
import com.example.services.WidgetBitmapHelper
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
    val spriteBmp = spriteService.ensureSpriteCached(dex)

    val companionBmp =
      WidgetBitmapHelper.renderCompanionBadgeBitmap(
        pokemon = poke,
        spriteBitmap = spriteBmp,
        aura = aura,
        hat = state.equippedHat,
        weather = null,
        isMusicActive = music.isPlaying,
        sizePx = 120,
      )

    provideContent {
      GlanceTheme {
        Box(
          modifier =
            GlanceModifier
              .fillMaxSize()
              .background(ColorProvider(Color(0xFF16181E)))
              .cornerRadius(24.dp)
              .padding(14.dp),
        ) {
          Column(
            modifier = GlanceModifier.fillMaxSize(),
            verticalAlignment = Alignment.Vertical.CenterVertically,
          ) {
            val pokeName = poke.displayName(lang)
            val needsTrackAccess = music.isPlaying && !music.hasKnownTrack && !music.hasTrackAccess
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
              Image(
                provider = ImageProvider(companionBmp),
                contentDescription = pokeName,
                modifier = GlanceModifier.size(48.dp),
              )
              Spacer(modifier = GlanceModifier.width(10.dp))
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
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                  ),
                )
                Text(
                  text =
                    if (needsTrackAccess) {
                      if (lang == AppLanguage.RU) "Разрешить названия →" else "Enable track names →"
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

            Spacer(modifier = GlanceModifier.height(10.dp))

            Row(
              modifier = GlanceModifier.fillMaxWidth(),
              horizontalAlignment = Alignment.Horizontal.CenterHorizontally,
              verticalAlignment = Alignment.Vertical.CenterVertically,
            ) {
              Box(
                modifier =
                  GlanceModifier
                    .size(40.dp)
                    .cornerRadius(20.dp)
                    .background(ColorProvider(Color(0xFF23262F)))
                    .clickable(
                      actionRunCallback<MusicWidgetControlAction>(
                        actionParametersOf(KEY_MEDIA_CODE to KeyEvent.KEYCODE_MEDIA_PREVIOUS)
                      )
                    ),
                contentAlignment = Alignment.Center,
              ) {
                Text("⏮", style = TextStyle(color = ColorProvider(Color(0xFFF5F5F7)), fontSize = 14.sp))
              }

              Spacer(modifier = GlanceModifier.width(12.dp))

              Box(
                modifier =
                  GlanceModifier
                    .size(46.dp)
                    .cornerRadius(23.dp)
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
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                  ),
                )
              }

              Spacer(modifier = GlanceModifier.width(12.dp))

              Box(
                modifier =
                  GlanceModifier
                    .size(40.dp)
                    .cornerRadius(20.dp)
                    .background(ColorProvider(Color(0xFF23262F)))
                    .clickable(
                      actionRunCallback<MusicWidgetControlAction>(
                        actionParametersOf(KEY_MEDIA_CODE to KeyEvent.KEYCODE_MEDIA_NEXT)
                      )
                    ),
                contentAlignment = Alignment.Center,
              ) {
                Text("⏭", style = TextStyle(color = ColorProvider(Color(0xFFF5F5F7)), fontSize = 14.sp))
              }
            }
          }
        }
      }
    }
  }
}
