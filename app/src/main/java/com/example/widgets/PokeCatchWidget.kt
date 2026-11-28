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
import com.example.R
import com.example.data.local.WidgetSuiteRepository
import com.example.data.model.PokeGameCatalog
import com.example.data.model.PokeGameState
import com.example.services.PokemonSpriteService
import com.example.services.WidgetBitmapHelper
import kotlinx.coroutines.delay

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
    val spriteService = PokemonSpriteService(context)

    val before = repo.getPokeGameState()
    if (mode == "pin_caught" && before.justCaughtDexNumber != null) {
      val pinned = repo.updatePokeGame { PokeGameCatalog.setScreensaverPokemon(it, it.justCaughtDexNumber ?: it.screensaverDexNumber) }
      spriteService.ensureSpriteCached(pinned.screensaverDexNumber)
      WidgetUpdateCoordinator.updatePokeWidget(context)
      return
    }

    if (before.wildSpawnDexNumber != null) {
      // Catch in 1 tap -> show caught banner briefly -> auto return to animated screensaver!
      val caughtState = repo.updatePokeGame { PokeGameCatalog.catchWildPokemon(it) }
      caughtState.justCaughtDexNumber?.let { spriteService.ensureSpriteCached(it) }
      WidgetUpdateCoordinator.updatePokeWidget(context)

      delay(2_200L)
      val restored =
        repo.updatePokeGame { cur ->
          if (cur.justCaughtDexNumber == caughtState.justCaughtDexNumber) {
            PokeGameCatalog.acknowledgeCaught(cur)
          } else {
            cur
          }
        }
      spriteService.ensureSpriteCached(restored.screensaverDexNumber)
      WidgetUpdateCoordinator.updatePokeWidget(context)
    } else if (before.justCaughtDexNumber != null) {
      val restored = repo.updatePokeGame { PokeGameCatalog.acknowledgeCaught(it) }
      spriteService.ensureSpriteCached(restored.screensaverDexNumber)
      WidgetUpdateCoordinator.updatePokeWidget(context)
    } else {
      repo.updatePokeGame { PokeGameCatalog.maybeAutoSpawn(it) }
      WidgetUpdateCoordinator.updatePokeWidget(context)
    }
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

    val frames: List<Bitmap> =
      WidgetBitmapHelper.renderPokemonAnimationFrames(
        pokemon = pokemon,
        spriteBitmap = spriteBmp,
        habitat = state.habitatTheme,
        isWild = state.wildSpawnDexNumber != null,
        frameSizePx = 96,
      )

    val stageRemoteViews =
      RemoteViews(context.packageName, R.layout.widget_poke_animated_stage).apply {
        FRAME_VIEW_IDS.forEachIndexed { idx, viewId ->
          val bmp = frames.getOrNull(idx) ?: frames.first()
          setImageViewBitmap(viewId, bmp)
        }
      }

    provideContent {
      GlanceTheme {
        PokeCatchWidgetContent(
          context = context,
          state = state,
          activeDex = activeDex,
          stageRemoteViews = stageRemoteViews,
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

    private val FRAME_VIEW_IDS =
      intArrayOf(
        R.id.poke_frame_0,
        R.id.poke_frame_1,
        R.id.poke_frame_2,
        R.id.poke_frame_3,
        R.id.poke_frame_4,
        R.id.poke_frame_5,
        R.id.poke_frame_6,
        R.id.poke_frame_7,
        R.id.poke_frame_8,
        R.id.poke_frame_9,
        R.id.poke_frame_10,
        R.id.poke_frame_11,
        R.id.poke_frame_12,
        R.id.poke_frame_13,
        R.id.poke_frame_14,
        R.id.poke_frame_15,
        R.id.poke_frame_16,
        R.id.poke_frame_17,
        R.id.poke_frame_18,
        R.id.poke_frame_19,
        R.id.poke_frame_20,
        R.id.poke_frame_21,
        R.id.poke_frame_22,
        R.id.poke_frame_23,
      )
  }
}

@Composable
private fun PokeCatchWidgetContent(
  context: Context,
  state: PokeGameState,
  activeDex: Int,
  stageRemoteViews: RemoteViews,
) {
  val size = LocalSize.current
  val isTiny1x1 = size.width < 100.dp && size.height < 100.dp
  val isCompact2x2 = !isTiny1x1 && size.width < 200.dp
  val pokemon = PokeGameCatalog.findByDex(activeDex)
  val isWild = state.wildSpawnDexNumber != null
  val isJustCaught = state.justCaughtDexNumber != null

  val launchAppIntent =
    Intent(context, MainActivity::class.java).apply { putExtra("open_tab", "poke") }

  // Wild/justCaught taps execute catch & return to screensaver; screensaver taps open Pokédex
  val rootAction =
    if (isWild || isJustCaught) {
      actionRunCallback<PokeTapWidgetAction>(actionParametersOf(PokeTapWidgetAction.KEY_MODE to "tap"))
    } else {
      actionStartActivity(launchAppIntent)
    }

  if (isTiny1x1) {
    Box(
      modifier =
        GlanceModifier
          .fillMaxSize()
          .background(ColorProvider(Color(0xFF0E0F11)))
          .cornerRadius(22.dp)
          .clickable(rootAction),
      contentAlignment = Alignment.Center,
    ) {
      Box(modifier = GlanceModifier.fillMaxSize().padding(3.dp)) {
        AndroidRemoteViews(remoteViews = stageRemoteViews, modifier = GlanceModifier.fillMaxSize())
      }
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
      Box(
        modifier = GlanceModifier.size(if (isCompact2x2) 64.dp else 82.dp).cornerRadius(16.dp),
      ) {
        AndroidRemoteViews(remoteViews = stageRemoteViews, modifier = GlanceModifier.fillMaxSize())
      }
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
                isJustCaught -> "ПОЙМАН! ВОЗВРАТ..."
                else -> "ЖИВОЙ СКРИНСЕЙВЕР · LV.${state.trainerLevel}"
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
  }
}
