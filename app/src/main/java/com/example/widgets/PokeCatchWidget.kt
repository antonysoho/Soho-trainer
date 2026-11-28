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
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.example.MainActivity
import com.example.data.local.WidgetSuiteRepository
import com.example.data.model.EncounterStatus
import com.example.data.model.PokeGameCatalog
import com.example.data.model.PokeGameState
import com.example.services.WidgetBitmapHelper
import kotlin.math.roundToInt

class PokeCatchWidgetReceiver : GlanceAppWidgetReceiver() {
  override val glanceAppWidget: GlanceAppWidget = PokeCatchWidget()
}

class PokeGameAction : ActionCallback {
  override suspend fun onAction(
    context: Context,
    glanceId: GlanceId,
    parameters: ActionParameters,
  ) {
    val action = parameters[KEY_ACTION] ?: return
    val repo = WidgetSuiteRepository(context)
    repo.updatePokeGame { state ->
      when (action) {
        "scan" -> PokeGameCatalog.startWildEncounter(state)
        "throw" -> PokeGameCatalog.throwBall(state)
        "berry" -> PokeGameCatalog.applyBerry(state)
        "cycle_ball" -> PokeGameCatalog.cycleBall(state)
        "flee", "screensaver" -> PokeGameCatalog.returnToScreensaver(state)
        "pin_caught" -> {
          val id = state.activeEncounter?.speciesId ?: state.screensaverSpeciesId
          PokeGameCatalog.setScreensaverCreature(state, id)
        }
        "supply" -> PokeGameCatalog.claimSupplyDrop(state)
        else -> state
      }
    }
    PokeCatchWidget().update(context, glanceId)
  }

  companion object {
    val KEY_ACTION = ActionParameters.Key<String>("poke_action")
  }
}

class PokeCatchWidget : GlanceAppWidget() {

  override val sizeMode: SizeMode = SizeMode.Responsive(RESPONSIVE_BUCKETS)

  override suspend fun provideGlance(context: Context, id: GlanceId) {
    val state = WidgetSuiteRepository(context).getPokeGameState()
    val isEncounter = state.status != EncounterStatus.SCREENSAVER && state.activeEncounter != null
    val displayedSpeciesId =
      if (isEncounter) state.activeEncounter!!.speciesId else state.screensaverSpeciesId
    val species = PokeGameCatalog.findById(displayedSpeciesId)

    // Pre-render creature scene & selected Pokeball bitmaps ONCE before provideContent
    val creatureBitmap: Bitmap =
      WidgetBitmapHelper.renderCreatureArtwork(
        species = species,
        habitat = state.habitatTheme,
        sizePx = 220,
        isWildEncounter = isEncounter,
      )
    val ballBitmap: Bitmap =
      WidgetBitmapHelper.renderPokeballBitmap(
        ballType = state.selectedBall,
        sizePx = 72,
      )

    provideContent {
      GlanceTheme {
        PokeCatchWidgetContent(
          context = context,
          state = state,
          creatureBitmap = creatureBitmap,
          ballBitmap = ballBitmap,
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
        setTextViewText(android.R.id.text1, "Поке-Ловец: нажмите чтобы открыть")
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
private fun PokeCatchWidgetContent(
  context: Context,
  state: PokeGameState,
  creatureBitmap: Bitmap,
  ballBitmap: Bitmap,
) {
  val size = LocalSize.current
  val isCompact = size.width < 200.dp && size.height < 170.dp
  val isTall = size.height >= 175.dp
  val launchIntent =
    Intent(context, MainActivity::class.java).apply { putExtra("open_tab", "poke") }

  val enc = state.activeEncounter
  val inBattle =
    (state.status == EncounterStatus.WILD_APPEARED || state.status == EncounterStatus.BROKE_FREE) &&
      enc != null
  val activeSpecies =
    PokeGameCatalog.findById(
      if (state.status != EncounterStatus.SCREENSAVER && enc != null) {
        enc.speciesId
      } else {
        state.screensaverSpeciesId
      }
    )

  val dexCount = state.caughtEntries.size
  val totalDex = PokeGameCatalog.speciesList.size

  Column(
    modifier =
      GlanceModifier
        .fillMaxSize()
        .background(GlanceTheme.colors.widgetBackground)
        .cornerRadius(26.dp)
        .padding(10.dp)
        .clickable(actionStartActivity(launchIntent)),
  ) {
    // Top Status Strip
    Row(
      modifier = GlanceModifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(
        modifier =
          GlanceModifier
            .background(ColorProvider(Color(activeSpecies.element.colorHex)))
            .cornerRadius(10.dp)
            .padding(horizontal = 7.dp, vertical = 2.dp),
      ) {
        Text(
          text = if (state.status == EncounterStatus.SCREENSAVER) "Скринсейвер" else activeSpecies.element.label,
          style = TextStyle(color = ColorProvider(Color.Black), fontSize = 10.sp, fontWeight = FontWeight.Bold),
        )
      }
      Spacer(modifier = GlanceModifier.width(6.dp))
      Text(
        text = "Ур.${state.trainerLevel} · Декс $dexCount/$totalDex",
        maxLines = 1,
        modifier = GlanceModifier.defaultWeight(),
        style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = 11.sp, fontWeight = FontWeight.Medium),
      )
    }

    Spacer(modifier = GlanceModifier.height(6.dp))

    // Creature Stage Row
    Row(
      modifier = GlanceModifier.fillMaxWidth().defaultWeight(),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Image(
        provider = ImageProvider(creatureBitmap),
        contentDescription = activeSpecies.name,
        modifier = GlanceModifier.size(if (isCompact) 58.dp else if (isTall) 92.dp else 68.dp).cornerRadius(18.dp),
      )
      if (!isCompact) {
        Spacer(modifier = GlanceModifier.width(10.dp))
        Column(modifier = GlanceModifier.defaultWeight()) {
          Text(
            text = activeSpecies.name,
            maxLines = 1,
            style = TextStyle(color = GlanceTheme.colors.onSurface, fontSize = 16.sp, fontWeight = FontWeight.Bold),
          )
          when (state.status) {
            EncounterStatus.SCREENSAVER -> {
              val entry = state.caughtEntries[activeSpecies.id]
              Text(
                text = "CP ${entry?.bestCp ?: activeSpecies.minCp} · ❤ ${entry?.friendshipLevel ?: 1}",
                style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = 12.sp),
              )
              Text(
                text = "${activeSpecies.rarity.label} · Серия ${state.catchStreak}",
                maxLines = 1,
                style = TextStyle(color = GlanceTheme.colors.primary, fontSize = 11.sp, fontWeight = FontWeight.Medium),
              )
            }
            EncounterStatus.WILD_APPEARED, EncounterStatus.BROKE_FREE -> {
              val e = enc!!
              val pct =
                (PokeGameCatalog.computeCatchChance(
                  species = activeSpecies,
                  ball = state.selectedBall,
                  berryApplied = e.berryApplied,
                  trainerLevel = state.trainerLevel,
                ) * 100).roundToInt()
              Text(
                text = "CP ${e.cp} · Шанс $pct%",
                style = TextStyle(color = ColorProvider(Color(0xFFFFD54F)), fontSize = 12.sp, fontWeight = FontWeight.Bold),
              )
              Text(
                text = e.statusMessage,
                maxLines = 2,
                style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = 11.sp),
              )
            }
            EncounterStatus.CAUGHT -> {
              Text(
                text = enc?.statusMessage ?: "Пойман!",
                maxLines = 2,
                style = TextStyle(color = ColorProvider(Color(0xFF66BB6A)), fontSize = 12.sp, fontWeight = FontWeight.Bold),
              )
            }
            EncounterStatus.FLED -> {
              Text(
                text = enc?.statusMessage ?: "Сбежал!",
                maxLines = 2,
                style = TextStyle(color = ColorProvider(Color(0xFFEF5350)), fontSize = 12.sp, fontWeight = FontWeight.Medium),
              )
            }
          }
        }
      }
    }

    Spacer(modifier = GlanceModifier.height(6.dp))

    // Action Bar depending on current game phase
    when {
      state.status == EncounterStatus.SCREENSAVER -> {
        Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
          Box(
            modifier =
              GlanceModifier
                .defaultWeight()
                .height(34.dp)
                .background(GlanceTheme.colors.primary)
                .cornerRadius(17.dp)
                .clickable(actionRunCallback<PokeGameAction>(actionParametersOf(PokeGameAction.KEY_ACTION to "scan"))),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = if (isCompact) "Поиск!" else "🔍 Искать покемона",
              style = TextStyle(color = GlanceTheme.colors.onPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold),
            )
          }
          if (!isCompact && PokeGameCatalog.ballCount(state, state.selectedBall) == 0) {
            Spacer(modifier = GlanceModifier.width(6.dp))
            Box(
              modifier =
                GlanceModifier
                  .height(34.dp)
                  .background(GlanceTheme.colors.secondaryContainer)
                  .cornerRadius(17.dp)
                  .padding(horizontal = 10.dp)
                  .clickable(actionRunCallback<PokeGameAction>(actionParametersOf(PokeGameAction.KEY_ACTION to "supply"))),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = "+Шар",
                style = TextStyle(color = GlanceTheme.colors.onSecondaryContainer, fontSize = 11.sp, fontWeight = FontWeight.Bold),
              )
            }
          }
        }
      }

      inBattle -> {
        val ballCount = PokeGameCatalog.ballCount(state, state.selectedBall)
        Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
          // Ball switcher pill
          Row(
            modifier =
              GlanceModifier
                .height(34.dp)
                .background(GlanceTheme.colors.surfaceVariant)
                .cornerRadius(17.dp)
                .padding(horizontal = 8.dp)
                .clickable(actionRunCallback<PokeGameAction>(actionParametersOf(PokeGameAction.KEY_ACTION to "cycle_ball"))),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Image(provider = ImageProvider(ballBitmap), contentDescription = state.selectedBall.label, modifier = GlanceModifier.size(18.dp))
            Spacer(modifier = GlanceModifier.width(4.dp))
            Text(
              text = "$ballCount",
              style = TextStyle(color = GlanceTheme.colors.onSurface, fontSize = 11.sp, fontWeight = FontWeight.Bold),
            )
          }

          if (!isCompact && state.berries > 0 && enc?.berryApplied == false) {
            Spacer(modifier = GlanceModifier.width(5.dp))
            Box(
              modifier =
                GlanceModifier
                  .height(34.dp)
                  .background(ColorProvider(Color(0xFF4A2535)))
                  .cornerRadius(17.dp)
                  .padding(horizontal = 8.dp)
                  .clickable(actionRunCallback<PokeGameAction>(actionParametersOf(PokeGameAction.KEY_ACTION to "berry"))),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = "🍓${state.berries}",
                style = TextStyle(color = ColorProvider(Color(0xFFFFB3B4)), fontSize = 11.sp, fontWeight = FontWeight.Bold),
              )
            }
          }

          Spacer(modifier = GlanceModifier.width(5.dp))

          // Throw Ball Primary Button
          Box(
            modifier =
              GlanceModifier
                .defaultWeight()
                .height(34.dp)
                .background(ColorProvider(Color(state.selectedBall.accentHex)))
                .cornerRadius(17.dp)
                .clickable(actionRunCallback<PokeGameAction>(actionParametersOf(PokeGameAction.KEY_ACTION to "throw"))),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = if (isCompact) "Бросок" else "Бросить шар!",
              style = TextStyle(color = ColorProvider(Color.Black), fontSize = 12.sp, fontWeight = FontWeight.Bold),
            )
          }

          if (!isCompact) {
            Spacer(modifier = GlanceModifier.width(5.dp))
            Box(
              modifier =
                GlanceModifier
                  .size(34.dp)
                  .background(GlanceTheme.colors.surfaceVariant)
                  .cornerRadius(17.dp)
                  .clickable(actionRunCallback<PokeGameAction>(actionParametersOf(PokeGameAction.KEY_ACTION to "flee"))),
              contentAlignment = Alignment.Center,
            ) {
              Text("✕", style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = 13.sp, fontWeight = FontWeight.Bold))
            }
          }
        }
      }

      state.status == EncounterStatus.CAUGHT -> {
        Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
          Box(
            modifier =
              GlanceModifier
                .defaultWeight()
                .height(34.dp)
                .background(GlanceTheme.colors.secondaryContainer)
                .cornerRadius(17.dp)
                .clickable(actionRunCallback<PokeGameAction>(actionParametersOf(PokeGameAction.KEY_ACTION to "pin_caught"))),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = if (isCompact) "На экран" else "⭐ На скринсейвер",
              style = TextStyle(color = GlanceTheme.colors.onSecondaryContainer, fontSize = 11.sp, fontWeight = FontWeight.Bold),
            )
          }
          Spacer(modifier = GlanceModifier.width(6.dp))
          Box(
            modifier =
              GlanceModifier
                .height(34.dp)
                .background(GlanceTheme.colors.primary)
                .cornerRadius(17.dp)
                .padding(horizontal = 12.dp)
                .clickable(actionRunCallback<PokeGameAction>(actionParametersOf(PokeGameAction.KEY_ACTION to "scan"))),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = "Ещё",
              style = TextStyle(color = GlanceTheme.colors.onPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold),
            )
          }
        }
      }

      else -> {
        // FLED
        Row(modifier = GlanceModifier.fillMaxWidth()) {
          Box(
            modifier =
              GlanceModifier
                .defaultWeight()
                .height(34.dp)
                .background(GlanceTheme.colors.primary)
                .cornerRadius(17.dp)
                .clickable(actionRunCallback<PokeGameAction>(actionParametersOf(PokeGameAction.KEY_ACTION to "scan"))),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = "Искать снова",
              style = TextStyle(color = GlanceTheme.colors.onPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold),
            )
          }
          Spacer(modifier = GlanceModifier.width(6.dp))
          Box(
            modifier =
              GlanceModifier
                .height(34.dp)
                .background(GlanceTheme.colors.surfaceVariant)
                .cornerRadius(17.dp)
                .padding(horizontal = 10.dp)
                .clickable(actionRunCallback<PokeGameAction>(actionParametersOf(PokeGameAction.KEY_ACTION to "screensaver"))),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = "Домой",
              style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = 11.sp),
            )
          }
        }
      }
    }
  }
}
