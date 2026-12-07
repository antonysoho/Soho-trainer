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
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.text.FontFamily
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.example.PixelWidgetsApp
import com.example.R
import com.example.data.local.WidgetSuiteRepository
import com.example.data.model.PokeGameCatalog
import com.example.data.model.PokeGameState
import com.example.data.model.PokemonAura
import com.example.data.model.PokemonConditionSnapshot
import com.example.services.DeviceBatteryReader
import com.example.services.EvolutionNotificationHelper
import com.example.services.PokemonSpriteService
import com.example.services.WidgetBitmapHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class PokeCatchWidgetReceiver : GlanceAppWidgetReceiver() {
  override val glanceAppWidget: GlanceAppWidget = PokeCatchWidget()

  override fun onReceive(context: Context, intent: Intent) {
    super.onReceive(context, intent)
    if (
      intent.action == Intent.ACTION_POWER_CONNECTED ||
        intent.action == Intent.ACTION_POWER_DISCONNECTED
    ) {
      val pending = goAsync()
      CoroutineScope(Dispatchers.IO).launch {
        runCatching { WidgetUpdateCoordinator.updatePokeWidget(context) }
        pending.finish()
      }
    }
  }
}

class PokeTapWidgetAction : ActionCallback {
  override suspend fun onAction(
    context: Context,
    glanceId: GlanceId,
    parameters: ActionParameters,
  ) {
    val repo = WidgetSuiteRepository(context)
    val spriteService = PokemonSpriteService(context)
    val before = repo.getPokeGameState()

    if (before.wildSpawnDexNumber != null) {
      val caughtState = repo.updatePokeGame { PokeGameCatalog.catchWildPokemon(it) }
      EvolutionNotificationHelper.dispatchPendingSystemNotifications(context, before, caughtState)
      spriteService.ensureSpriteCached(caughtState.screensaverDexNumber)
      WidgetUpdateCoordinator.updateAllWidgets(context)
    } else {
      val cachedPool = spriteService.cachedStage1DexPool()
      val reacted =
        repo.updatePokeGame { cur ->
          val reconciled = PokeGameCatalog.maybeAutoSpawn(cur, cachedDexPool = cachedPool)
          PokeGameCatalog.reactToWidgetTap(reconciled)
        }
      EvolutionNotificationHelper.dispatchPendingSystemNotifications(context, before, reacted)
      spriteService.ensureSpriteCached(reacted.wildSpawnDexNumber ?: reacted.screensaverDexNumber)
      WidgetUpdateCoordinator.updateAllWidgets(context)

      val tapStamp = reacted.lastTapReactionAtMillis
      delay(PokeGameCatalog.TAP_REACTION_DURATION_MS + 300L)
      val latest = repo.getPokeGameState()
      if (latest.lastTapReactionAtMillis == tapStamp) {
        WidgetUpdateCoordinator.updatePokeWidget(context)
      }
    }
  }
}

class PokeCatchWidget : GlanceAppWidget() {

  override val sizeMode: SizeMode = SizeMode.Responsive(RESPONSIVE_BUCKETS)

  override suspend fun provideGlance(context: Context, id: GlanceId) {
    val repo = WidgetSuiteRepository(context)
    val spriteService = PokemonSpriteService(context)
    val before = repo.getPokeGameState()
    val cachedPool = spriteService.cachedStage1DexPool()
    val state = repo.updatePokeGame { PokeGameCatalog.maybeAutoSpawn(it, cachedDexPool = cachedPool) }

    EvolutionNotificationHelper.dispatchPendingSystemNotifications(context, before, state)

    val battery = DeviceBatteryReader(context).readPhoneBattery()
    val isMusicPlaying = PixelWidgetsApp.isDeviceMusicPlaying(context)
    val condition =
      PokeGameCatalog.evaluateCondition(
        state = state,
        batteryPercent = battery.percent,
        isCharging = battery.isCharging,
        phoneTempCelsius = battery.tempCelsius,
        isMusicPlaying = isMusicPlaying,
      )

    val isWild = state.wildSpawnDexNumber != null
    val activeDex = state.wildSpawnDexNumber ?: state.screensaverDexNumber
    val pokemon = PokeGameCatalog.findByDex(activeDex)

    val spriteBmp = spriteService.ensureSpriteCached(activeDex)
    val aura =
      if (isWild) PokemonAura.NONE
      else state.caughtEntries[activeDex]?.specialAura ?: PokemonAura.NONE

    val backdropBmp =
      WidgetBitmapHelper.renderStaticBackdropAndRing(
        habitat = state.habitatTheme,
        condition = condition,
        isWild = isWild,
        sizePx = 220,
      )

    val frames: List<Bitmap> =
      WidgetBitmapHelper.renderCircularPokemonFrames(
        pokemon = pokemon,
        spriteBitmap = spriteBmp,
        habitat = state.habitatTheme,
        condition = condition,
        aura = aura,
        hat = state.equippedHat,
        isWild = isWild,
        frameSizePx = 116,
      )

    val stageRemoteViews =
      RemoteViews(context.packageName, R.layout.widget_poke_animated_stage).apply {
        setImageViewBitmap(R.id.poke_bg_and_ring, backdropBmp)
        FRAME_VIEW_IDS.forEachIndexed { idx, viewId ->
          val bmp = frames.getOrNull(idx) ?: frames.first()
          setImageViewBitmap(viewId, bmp)
        }
      }

    provideContent {
      GlanceTheme {
        PokeCatchWidgetContent(
          state = state,
          condition = condition,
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
        setTextViewText(android.R.id.text1, "SOHO TRAINER")
      }
    AppWidgetManager.getInstance(context).updateAppWidget(appWidgetId, fallback)
  }

  companion object {
    private val RESPONSIVE_BUCKETS =
      setOf(
        DpSize(58.dp, 58.dp),
        DpSize(110.dp, 58.dp),
        DpSize(58.dp, 110.dp),
        DpSize(110.dp, 110.dp),
        DpSize(170.dp, 170.dp),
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
      )
  }
}

@Composable
private fun PokeCatchWidgetContent(
  state: PokeGameState,
  condition: PokemonConditionSnapshot,
  stageRemoteViews: RemoteViews,
) {
  val size = LocalSize.current
  val circleSize = minOf(size.width, size.height)
  val isExpanded2x2 = circleSize >= 105.dp
  val lang = state.language
  val catchLabel = if (lang == com.example.data.model.AppLanguage.RU) "ЛОВИ!" else "CATCH!"
  val evoLabel = if (lang == com.example.data.model.AppLanguage.RU) "ЭВО!" else "EVO!"

  val isWild = state.wildSpawnDexNumber != null
  val tapReactionAction = actionRunCallback<PokeTapWidgetAction>()

  Box(
    modifier = GlanceModifier.fillMaxSize(),
    contentAlignment = Alignment.Center,
  ) {
    Box(
      modifier =
        GlanceModifier
          .size(circleSize)
          .cornerRadius(circleSize / 2)
          .clickable(tapReactionAction),
      contentAlignment = Alignment.Center,
    ) {
      AndroidRemoteViews(
        remoteViews = stageRemoteViews,
        modifier = GlanceModifier.fillMaxSize(),
      )

      val bottomPillText: String? =
        when {
          isWild -> catchLabel
          condition.evolutionReadyCount > 0 -> evoLabel
          condition.isMusicPlaying -> "♪ ${condition.batteryPercent}%"
          isExpanded2x2 -> "${condition.weather.condition.badge} ${condition.batteryPercent}%"
          else -> null
        }

      if (bottomPillText != null) {
        val pillBg =
          when {
            isWild -> Color(0xFFD71921)
            condition.evolutionReadyCount > 0 -> Color(0xFFF5B400)
            else -> Color(0xCC0B0C0E)
          }
        val pillFg =
          if (condition.evolutionReadyCount > 0) Color(0xFF0E0F11) else Color(0xFFF3F3F1)

        // Inset inside the bottom battery arc so pill never touches or crosses the ring
        Box(
          modifier = GlanceModifier.fillMaxSize().padding(bottom = if (isExpanded2x2) 16.dp else 9.dp),
          contentAlignment = Alignment.BottomCenter,
        ) {
          Box(
            modifier =
              GlanceModifier
                .background(ColorProvider(pillBg))
                .cornerRadius(10.dp)
                .padding(horizontal = if (isExpanded2x2) 7.dp else 4.dp, vertical = 1.dp),
          ) {
            Text(
              text = bottomPillText,
              maxLines = 1,
              style =
                TextStyle(
                  color = ColorProvider(pillFg),
                  fontFamily = FontFamily.Monospace,
                  fontSize = if (isExpanded2x2) 8.sp else 7.sp,
                  fontWeight = FontWeight.Bold,
                ),
            )
          }
        }
      }
    }
  }
}
