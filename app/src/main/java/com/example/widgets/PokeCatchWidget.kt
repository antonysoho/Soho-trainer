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
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.padding
import androidx.glance.layout.size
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

    when {
      before.wildSpawnDexNumber != null -> {
        // 1-tap wild catch directly on the circular widget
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
      }

      before.justCaughtDexNumber != null -> {
        val restored = repo.updatePokeGame { PokeGameCatalog.acknowledgeCaught(it) }
        spriteService.ensureSpriteCached(restored.screensaverDexNumber)
        WidgetUpdateCoordinator.updatePokeWidget(context)
      }

      else -> {
        // Interactive pet / tap reaction directly on the widget!
        val reacted =
          repo.updatePokeGame { cur ->
            val reconciled = PokeGameCatalog.maybeAutoSpawn(cur)
            PokeGameCatalog.reactToTapOrPet(reconciled)
          }
        spriteService.ensureSpriteCached(reacted.screensaverDexNumber)
        WidgetUpdateCoordinator.updatePokeWidget(context)

        // Return cleanly from temporary tap-reaction boost after 5.5s
        val tapStamp = reacted.lastTapReactionAtMillis
        delay(PokeGameCatalog.TAP_REACTION_DURATION_MS + 300L)
        val latest = repo.getPokeGameState()
        if (latest.lastTapReactionAtMillis == tapStamp) {
          WidgetUpdateCoordinator.updatePokeWidget(context)
        }
      }
    }
  }
}

class PokeCatchWidget : GlanceAppWidget() {

  override val sizeMode: SizeMode = SizeMode.Responsive(RESPONSIVE_BUCKETS)

  override suspend fun provideGlance(context: Context, id: GlanceId) {
    val repo = WidgetSuiteRepository(context)
    val before = repo.getPokeGameState()
    val state = repo.updatePokeGame { PokeGameCatalog.maybeAutoSpawn(it) }

    // Notify if a 24h evolution finished while idle
    val oldIds = before.notifications.map { it.id }.toSet()
    state.notifications
      .filter { it.kind == "EVOLUTION" && !oldIds.contains(it.id) }
      .forEach { note ->
        EvolutionNotificationHelper.postEvolutionUnlockedNotification(
          context = context,
          title = note.title,
          message = note.message,
          dexNumber = note.dexNumber,
        )
      }

    val battery = DeviceBatteryReader(context).readPhoneBattery()
    val condition =
      PokeGameCatalog.evaluateCondition(
        state = state,
        batteryPercent = battery.percent,
        isCharging = battery.isCharging,
        phoneTempCelsius = battery.tempCelsius,
      )

    val activeDex =
      state.wildSpawnDexNumber
        ?: state.justCaughtDexNumber
        ?: state.screensaverDexNumber

    val pokemon = PokeGameCatalog.findByDex(activeDex)
    val spriteBmp = PokemonSpriteService(context).ensureSpriteCached(activeDex)

    val frames: List<Bitmap> =
      WidgetBitmapHelper.renderCircularPokemonFrames(
        pokemon = pokemon,
        spriteBitmap = spriteBmp,
        habitat = state.habitatTheme,
        condition = condition,
        isWild = state.wildSpawnDexNumber != null,
        isJustCaught = state.justCaughtDexNumber != null,
        frameSizePx = 88,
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
          condition = condition,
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
        setTextViewText(android.R.id.text1, "SOHO POKE")
      }
    AppWidgetManager.getInstance(context).updateAppWidget(appWidgetId, fallback)
  }

  companion object {
    // Strictly resizable from 1x1 up to 2x2
    private val RESPONSIVE_BUCKETS =
      setOf(
        DpSize(58.dp, 58.dp),   // 1x1
        DpSize(110.dp, 58.dp),  // 2x1
        DpSize(58.dp, 110.dp),  // 1x2
        DpSize(110.dp, 110.dp), // 2x2 compact
        DpSize(170.dp, 170.dp), // 2x2 full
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
      )
  }
}

@Composable
private fun PokeCatchWidgetContent(
  context: Context,
  state: PokeGameState,
  condition: PokemonConditionSnapshot,
  activeDex: Int,
  stageRemoteViews: RemoteViews,
) {
  val size = LocalSize.current
  val circleSize = minOf(size.width, size.height)
  val isExpanded2x2 = circleSize >= 105.dp

  val pokemon = PokeGameCatalog.findByDex(activeDex)
  val isWild = state.wildSpawnDexNumber != null
  val isJustCaught = state.justCaughtDexNumber != null

  val launchAppIntent =
    Intent(context, MainActivity::class.java).apply {
      putExtra("open_tab", if (condition.evolutionReadyCount > 0) "evolution" else "companion")
    }

  val tapReactionAction = actionRunCallback<PokeTapWidgetAction>()

  // Always a centered perfect circle from 1x1 to 2x2!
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

      // Minimal bottom rim badge for wild catch, caught confirm, tap reaction, or ready evolution
      val bottomPillText: String? =
        when {
          isWild -> "ЛОВИ!"
          isJustCaught -> "ПОЙМАН!"
          condition.isTapReactionActive -> "♥ ДРУЖБА"
          condition.evolutionReadyCount > 0 -> "ЭВО!"
          isExpanded2x2 -> "${condition.weather.condition.badge} ${condition.batteryPercent}%"
          else -> null
        }

      if (bottomPillText != null) {
        val pillBg =
          when {
            isWild -> Color(0xFFD71921)
            isJustCaught -> Color(0xFFF3F3F1)
            condition.evolutionReadyCount > 0 -> Color(0xFFF5B400)
            condition.isTapReactionActive -> Color(0xFFFF3B5C)
            else -> Color(0xCC0B0C0E)
          }
        val pillFg =
          when {
            isJustCaught || condition.evolutionReadyCount > 0 -> Color(0xFF0E0F11)
            else -> Color(0xFFF3F3F1)
          }

        Box(
          modifier = GlanceModifier.fillMaxSize().padding(bottom = if (isExpanded2x2) 8.dp else 4.dp),
          contentAlignment = Alignment.BottomCenter,
        ) {
          Box(
            modifier =
              GlanceModifier
                .background(ColorProvider(pillBg))
                .cornerRadius(10.dp)
                .padding(horizontal = if (isExpanded2x2) 8.dp else 5.dp, vertical = 2.dp),
          ) {
            Text(
              text = bottomPillText,
              maxLines = 1,
              style =
                TextStyle(
                  color = ColorProvider(pillFg),
                  fontFamily = FontFamily.Monospace,
                  fontSize = if (isExpanded2x2) 9.sp else 8.sp,
                  fontWeight = FontWeight.Bold,
                ),
            )
          }
        }
      }

      // On 2x2 circular widget, also provide a small top-rim Pokédex shortcut without hurting tap reaction
      if (isExpanded2x2) {
        Box(
          modifier = GlanceModifier.fillMaxSize().padding(top = 7.dp),
          contentAlignment = Alignment.TopCenter,
        ) {
          Box(
            modifier =
              GlanceModifier
                .background(ColorProvider(Color(0xBB0B0C0E)))
                .cornerRadius(9.dp)
                .padding(horizontal = 7.dp, vertical = 1.dp)
                .clickable(actionStartActivity(launchAppIntent)),
          ) {
            Text(
              text = pokemon.nameRu.take(10).uppercase(),
              maxLines = 1,
              style =
                TextStyle(
                  color = ColorProvider(Color(0xFFF3F3F1)),
                  fontFamily = FontFamily.Monospace,
                  fontSize = 8.sp,
                  fontWeight = FontWeight.Bold,
                ),
            )
          }
        }
      }
    }
  }
}
