package com.example.widgets

import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.ActionParameters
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
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.example.data.local.WidgetSuiteRepository
import com.example.data.model.PokeGameCatalog
import com.example.data.model.PokemonAura
import com.example.data.model.WeatherCondition
import com.example.services.PokemonSpriteService
import com.example.services.WeatherService
import com.example.services.WidgetBitmapHelper

class WeatherPokemonWidgetReceiver : GlanceAppWidgetReceiver() {
  override val glanceAppWidget: GlanceAppWidget = WeatherPokemonWidget()
}

class WeatherRefreshWidgetAction : ActionCallback {
  override suspend fun onAction(
    context: Context,
    glanceId: GlanceId,
    parameters: ActionParameters,
  ) {
    val repo = WidgetSuiteRepository(context)
    val cur = repo.getPokeGameState()
    val fresh = WeatherService(context).refreshWeather(cur.weather)
    repo.updatePokeGame { PokeGameCatalog.syncScreensaverProgress(it.copy(weather = fresh)) }
    WidgetUpdateCoordinator.updateAllWidgets(context)
  }
}

class WeatherPokemonWidget : GlanceAppWidget() {
  override suspend fun provideGlance(context: Context, id: GlanceId) {
    val repo = WidgetSuiteRepository(context)
    val spriteService = PokemonSpriteService(context)
    val state = repo.updatePokeGame { PokeGameCatalog.syncScreensaverProgress(it) }

    val dex = state.screensaverDexNumber
    val poke = PokeGameCatalog.findByDex(dex)
    val entry = state.caughtEntries[dex]
    val aura = entry?.specialAura ?: PokemonAura.NONE
    val lvl = entry?.level ?: 1
    val spriteBmp = spriteService.ensureSpriteCached(dex)

    val weather = state.weather
    val companionBmp =
      WidgetBitmapHelper.renderCompanionBadgeBitmap(
        pokemon = poke,
        spriteBitmap = spriteBmp,
        aura = aura,
        hat = state.equippedHat,
        weather = weather.condition,
        isMusicActive = false,
        sizePx = 140,
      )

    val cardBgColor =
      when (weather.condition) {
        WeatherCondition.CLEAR -> Color(0xFF1A2234)
        WeatherCondition.SNOW -> Color(0xFF1B2738)
        WeatherCondition.RAIN, WeatherCondition.STORM -> Color(0xFF151C28)
        else -> Color(0xFF16181E)
      }

    provideContent {
      GlanceTheme {
        Box(
          modifier =
            GlanceModifier
              .fillMaxSize()
              .background(ColorProvider(cardBgColor))
              .cornerRadius(24.dp)
              .clickable(actionRunCallback<WeatherRefreshWidgetAction>())
              .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
          Row(
            modifier = GlanceModifier.fillMaxSize(),
            verticalAlignment = Alignment.Vertical.CenterVertically,
          ) {
            val lang = state.language
            val pokeName = poke.displayName(lang)
            val lvPrefix = if (lang == com.example.data.model.AppLanguage.RU) "Ур." else "Lv."
            Column(
              modifier = GlanceModifier.defaultWeight(),
              verticalAlignment = Alignment.Vertical.CenterVertically,
            ) {
              Text(
                text = weather.cityName,
                maxLines = 1,
                style = TextStyle(
                  color = ColorProvider(Color(0xFFA1A1AA)),
                  fontSize = 12.sp,
                  fontWeight = FontWeight.Medium,
                ),
              )
              Spacer(modifier = GlanceModifier.height(2.dp))
              Text(
                text = "${weather.tempCelsius.toInt()}°",
                maxLines = 1,
                style = TextStyle(
                  color = ColorProvider(Color(0xFFF5F5F7)),
                  fontSize = 32.sp,
                  fontWeight = FontWeight.Bold,
                ),
              )
              Text(
                text = "${weather.condition.badge} ${weather.condition.localizedLabel(lang)}",
                maxLines = 1,
                style = TextStyle(
                  color = ColorProvider(Color(0xFF64D2FF)),
                  fontSize = 12.sp,
                  fontWeight = FontWeight.Medium,
                ),
              )
              Spacer(modifier = GlanceModifier.height(4.dp))
              Text(
                text = "$pokeName · $lvPrefix $lvl",
                maxLines = 1,
                style = TextStyle(
                  color = ColorProvider(Color(0xFF8E8E93)),
                  fontSize = 10.sp,
                ),
              )
            }

            Spacer(modifier = GlanceModifier.width(8.dp))

            Image(
              provider = ImageProvider(companionBmp),
              contentDescription = pokeName,
              modifier = GlanceModifier.size(76.dp),
            )
          }
        }
      }
    }
  }
}
