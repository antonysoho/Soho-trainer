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
import com.example.data.model.PokeGameCatalog
import com.example.data.model.PokeGameState
import com.example.services.PokemonSpriteService
import com.example.services.WidgetBitmapHelper

class PokeCatchWidgetReceiver : GlanceAppWidgetReceiver() {
  override val glanceAppWidget: GlanceAppWidget = PokeCatchWidget()
}

class PokeTapWidgetAction : ActionCallback {
  override suspend fun onAction(
    context: Context,
    glanceId: GlanceId,
    parameters: ActionParameters,
  ) {
    val mode = parameters[KEY_MODE] ?: "tap"
    val repo = WidgetSuiteRepository(context)
    val updated =
      repo.updatePokeGame { state ->
        when {
          mode == "pin_caught" && state.justCaughtDexNumber != null ->
            PokeGameCatalog.setScreensaverPokemon(state, state.justCaughtDexNumber)
          state.wildSpawnDexNumber != null ->
            PokeGameCatalog.catchWildPokemon(state)
          state.justCaughtDexNumber != null ->
            PokeGameCatalog.acknowledgeCaught(state)
          else ->
            PokeGameCatalog.maybeAutoSpawn(state)
        }
      }
    val nextDex = updated.wildSpawnDexNumber ?: updated.justCaughtDexNumber ?: updated.screensaverDexNumber
    PokemonSpriteService(context).ensureSpriteCached(nextDex)
    PokeCatchWidget().update(context, glanceId)
  }

  companion object {
    val KEY_MODE = ActionParameters.Key<String>("poke_tap_mode")
  }
}

class PokeCatchWidget : GlanceAppWidget() {

  override val sizeMode: SizeMode = SizeMode.Responsive(RESPONSIVE_BUCKETS)

  override suspend fun provideGlance(context: Context, id: GlanceId) {
    val repo = WidgetSuiteRepository(context)
    val state = repo.updatePokeGame { PokeGameCatalog.maybeAutoSpawn(it) }

    val activeDex =
      state.wildSpawnDexNumber
        ?: state.justCaughtDexNumber
        ?: state.screensaverDexNumber

    val pokemon = PokeGameCatalog.findByDex(activeDex)
    val spriteBmp = PokemonSpriteService(context).ensureSpriteCached(activeDex)

    val sceneBitmap: Bitmap =
      WidgetBitmapHelper.renderPokemonSceneBitmap(
        pokemon = pokemon,
        spriteBitmap = spriteBmp,
        habitat = state.habitatTheme,
        sizePx = 220,
        isWild = state.wildSpawnDexNumber != null,
      )

    provideContent {
      GlanceTheme {
        PokeCatchWidgetContent(
          context = context,
          state = state,
          activeDex = activeDex,
          sceneBitmap = sceneBitmap,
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
        setTextViewText(android.R.id.text1, "POKEDEX 151")
      }
    AppWidgetManager.getInstance(context).updateAppWidget(appWidgetId, fallback)
  }

  companion object {
    private val RESPONSIVE_BUCKETS =
      setOf(
        DpSize(58.dp, 58.dp),   // True 1x1 cell
        DpSize(110.dp, 110.dp), // 2x2
        DpSize(240.dp, 110.dp), // 4x2
        DpSize(240.dp, 200.dp), // 4x3+
      )
  }
}

@Composable
private fun PokeCatchWidgetContent(
  context: Context,
  state: PokeGameState,
  activeDex: Int,
  sceneBitmap: Bitmap,
) {
  val size = LocalSize.current
  val isTiny1x1 = size.width < 100.dp && size.height < 100.dp
  val isCompact2x2 = !isTiny1x1 && size.width < 200.dp
  val pokemon = PokeGameCatalog.findByDex(activeDex)
  val isWild = state.wildSpawnDexNumber != null
  val isJustCaught = state.justCaughtDexNumber != null

  val launchAppIntent =
    Intent(context, MainActivity::class.java).apply { putExtra("open_tab", "poke") }

  // If wild or just caught, tapping the widget catches / acknowledges directly in 1 tap!
  val rootAction =
    if (isWild || isJustCaught) {
      actionRunCallback<PokeTapWidgetAction>(actionParametersOf(PokeTapWidgetAction.KEY_MODE to "tap"))
    } else {
      actionStartActivity(launchAppIntent)
    }

  if (isTiny1x1) {
    // Pure 1x1 Nothing OS Pixel Sprite Tile
    Box(
      modifier =
        GlanceModifier
          .fillMaxSize()
          .background(ColorProvider(Color(0xFF0E0F11)))
          .cornerRadius(22.dp)
          .clickable(rootAction),
      contentAlignment = Alignment.Center,
    ) {
      Image(
        provider = ImageProvider(sceneBitmap),
        contentDescription = pokemon.nameRu,
        modifier = GlanceModifier.fillMaxSize().padding(4.dp).cornerRadius(18.dp),
      )
      if (isWild) {
        Box(
          modifier = GlanceModifier.fillMaxSize().padding(6.dp),
          contentAlignment = Alignment.BottomCenter,
        ) {
          Box(
            modifier =
              GlanceModifier
                .background(ColorProvider(Color(0xFFD71921)))
                .cornerRadius(8.dp)
                .padding(horizontal = 5.dp, vertical = 1.dp),
          ) {
            Text(
              text = "ЛОВИ!",
              style = TextStyle(color = ColorProvider(Color(0xFFF3F3F1)), fontFamily = FontFamily.Monospace, fontSize = 8.sp, fontWeight = FontWeight.Bold),
            )
          }
        }
      } else if (isJustCaught) {
        Box(
          modifier = GlanceModifier.fillMaxSize().padding(6.dp),
          contentAlignment = Alignment.BottomCenter,
        ) {
          Box(
            modifier =
              GlanceModifier
                .background(ColorProvider(Color(0xFFF3F3F1)))
                .cornerRadius(8.dp)
                .padding(horizontal = 5.dp, vertical = 1.dp),
          ) {
            Text(
              text = "ПОЙМАН!",
              style = TextStyle(color = ColorProvider(Color(0xFF0E0F11)), fontFamily = FontFamily.Monospace, fontSize = 8.sp, fontWeight = FontWeight.Bold),
            )
          }
        }
      }
    }
    return
  }

  Column(
    modifier =
      GlanceModifier
        .fillMaxSize()
        .background(ColorProvider(Color(0xFF0E0F11)))
        .cornerRadius(24.dp)
        .padding(10.dp)
        .clickable(rootAction),
  ) {
    Row(
      modifier = GlanceModifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(
        modifier =
          GlanceModifier
            .size(7.dp)
            .background(ColorProvider(if (isWild) Color(0xFFD71921) else Color(0xFFF3F3F1)))
            .cornerRadius(4.dp),
      ) {}
      Spacer(modifier = GlanceModifier.width(5.dp))
      Text(
        text =
          when {
            isWild -> "WILD #${pokemon.dexNumber.toString().padStart(3, '0')}"
            isJustCaught -> "CAUGHT!"
            else -> "DEX ${state.caughtEntries.size}/151"
          },
        maxLines = 1,
        modifier = GlanceModifier.defaultWeight(),
        style = TextStyle(
          color = ColorProvider(if (isWild) Color(0xFFD71921) else Color(0xFF9A9CA2)),
          fontFamily = FontFamily.Monospace,
          fontSize = 10.sp,
          fontWeight = FontWeight.Bold,
        ),
      )
    }

    Spacer(modifier = GlanceModifier.height(6.dp))

    Row(
      modifier = GlanceModifier.fillMaxWidth().defaultWeight(),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Image(
        provider = ImageProvider(sceneBitmap),
        contentDescription = pokemon.nameRu,
        modifier = GlanceModifier.size(if (isCompact2x2) 64.dp else 82.dp).cornerRadius(16.dp),
      )
      if (!isCompact2x2) {
        Spacer(modifier = GlanceModifier.width(10.dp))
        Column(modifier = GlanceModifier.defaultWeight()) {
          Text(
            text = pokemon.nameRu.uppercase(),
            maxLines = 1,
            style = TextStyle(color = ColorProvider(Color(0xFFF3F3F1)), fontFamily = FontFamily.Monospace, fontSize = 14.sp, fontWeight = FontWeight.Bold),
          )
          Text(
            text = "#${pokemon.dexNumber.toString().padStart(3, '0')} · ${pokemon.type.label.uppercase()}",
            maxLines = 1,
            style = TextStyle(color = ColorProvider(Color(0xFF9A9CA2)), fontFamily = FontFamily.Monospace, fontSize = 10.sp),
          )
          Spacer(modifier = GlanceModifier.height(4.dp))
          Text(
            text =
              when {
                isWild -> "НАЖМИ, ЧТОБЫ ПОЙМАТЬ"
                isJustCaught -> "ДОБАВЛЕН В ПОКЕДЕКС!"
                else -> "СКРИНСЕЙВЕР · LV.${state.trainerLevel}"
              },
            maxLines = 2,
            style = TextStyle(
              color = ColorProvider(if (isWild) Color(0xFFD71921) else Color(0xFFF3F3F1)),
              fontFamily = FontFamily.Monospace,
              fontSize = 10.sp,
              fontWeight = FontWeight.Bold,
            ),
          )
        }
      }
    }

    if (isJustCaught && !isCompact2x2) {
      Spacer(modifier = GlanceModifier.height(6.dp))
      Box(
        modifier =
          GlanceModifier
            .fillMaxWidth()
            .background(ColorProvider(Color(0xFF1D1E22)))
            .cornerRadius(12.dp)
            .padding(vertical = 5.dp)
            .clickable(actionRunCallback<PokeTapWidgetAction>(actionParametersOf(PokeTapWidgetAction.KEY_MODE to "pin_caught"))),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = "★ НА СКРИНСЕЙВЕР",
          style = TextStyle(color = ColorProvider(Color(0xFFF3F3F1)), fontFamily = FontFamily.Monospace, fontSize = 10.sp, fontWeight = FontWeight.Bold),
        )
      }
    }
  }
}
