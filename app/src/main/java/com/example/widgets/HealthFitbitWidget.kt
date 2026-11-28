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
import com.example.data.model.HealthConnectionStatus
import com.example.data.model.HealthMetricsState
import com.example.services.HealthConnectBridge
import com.example.services.WidgetBitmapHelper
import java.util.Locale

class HealthFitbitWidgetReceiver : GlanceAppWidgetReceiver() {
  override val glanceAppWidget: GlanceAppWidget = HealthFitbitWidget()
}

class SyncHealthWidgetAction : ActionCallback {
  override suspend fun onAction(
    context: Context,
    glanceId: GlanceId,
    parameters: ActionParameters,
  ) {
    val metrics = HealthConnectBridge(context).readFitbitAndHealthMetrics()
    WidgetSuiteRepository(context).updateHealthMetrics { metrics }
    HealthFitbitWidget().update(context, glanceId)
  }
}

class HealthFitbitWidget : GlanceAppWidget() {

  override val sizeMode: SizeMode = SizeMode.Responsive(RESPONSIVE_BUCKETS)

  override suspend fun provideGlance(context: Context, id: GlanceId) {
    val fresh = HealthConnectBridge(context).readFitbitAndHealthMetrics()
    val state = WidgetSuiteRepository(context).updateHealthMetrics { fresh }

    val progress = (state.stepsToday.toFloat() / state.stepsGoal.coerceAtLeast(1L)).coerceIn(0f, 1f)
    val stepsLabel =
      if (state.stepsToday >= 1000L) {
        String.format(Locale.US, "%.1fk", state.stepsToday / 1000f)
      } else {
        state.stepsToday.toString()
      }
    val stepsRingBitmap: Bitmap =
      WidgetBitmapHelper.renderProgressRingBitmap(
        sizePx = 144,
        progress = if (state.status == HealthConnectionStatus.CONNECTED) progress else 0.08f,
        trackColor = 0x3300B0B9,
        progressColor = 0xFF00B0B9.toInt(),
        centerText = stepsLabel,
        textColor = 0xFFE3EAE5.toInt(),
      )

    provideContent {
      GlanceTheme {
        HealthFitbitWidgetContent(
          context = context,
          state = state,
          stepsRing = stepsRingBitmap,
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
        setTextViewText(android.R.id.text1, "Health & Fitbit: нажмите для подключения")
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
private fun HealthFitbitWidgetContent(
  context: Context,
  state: HealthMetricsState,
  stepsRing: Bitmap,
) {
  val size = LocalSize.current
  val isCompact = size.width < 200.dp && size.height < 170.dp
  val isTall = size.height >= 180.dp
  val isExpanded = size.height >= 250.dp

  val launchIntent =
    Intent(context, MainActivity::class.java).apply { putExtra("open_tab", "health") }

  val sleepH = state.sleepMinutesLastNight / 60
  val sleepM = state.sleepMinutesLastNight % 60
  val sleepText = if (state.sleepMinutesLastNight > 0) "${sleepH}ч ${sleepM}м" else "—"
  val hrText = state.latestHeartRateBpm?.let { "$it уд/м" } ?: "—"
  val kmText = String.format(Locale.US, "%.1f км", state.distanceMeters / 1000.0)

  Column(
    modifier =
      GlanceModifier
        .fillMaxSize()
        .background(GlanceTheme.colors.widgetBackground)
        .cornerRadius(26.dp)
        .padding(12.dp)
        .clickable(actionStartActivity(launchIntent)),
  ) {
    // Header
    Row(
      modifier = GlanceModifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(
        modifier =
          GlanceModifier
            .background(ColorProvider(Color(0xFF00B0B9)))
            .cornerRadius(10.dp)
            .padding(horizontal = 7.dp, vertical = 3.dp),
      ) {
        Text(
          text = if (state.fitbitSourceDetected) "Fitbit" else "Health",
          style = TextStyle(color = ColorProvider(Color.Black), fontSize = 10.sp, fontWeight = FontWeight.Bold),
        )
      }
      Spacer(modifier = GlanceModifier.width(6.dp))
      Text(
        text = if (isCompact) "Пульс/Шаги" else "Health Connect",
        maxLines = 1,
        modifier = GlanceModifier.defaultWeight(),
        style = TextStyle(color = GlanceTheme.colors.onSurface, fontSize = 13.sp, fontWeight = FontWeight.Bold),
      )
      Box(
        modifier =
          GlanceModifier
            .background(GlanceTheme.colors.primaryContainer)
            .cornerRadius(12.dp)
            .padding(horizontal = 8.dp, vertical = 4.dp)
            .clickable(actionRunCallback<SyncHealthWidgetAction>()),
      ) {
        Text(
          text = "↻",
          style = TextStyle(color = GlanceTheme.colors.onPrimaryContainer, fontSize = 12.sp, fontWeight = FontWeight.Bold),
        )
      }
    }

    Spacer(modifier = GlanceModifier.height(8.dp))

    if (state.status != HealthConnectionStatus.CONNECTED) {
      Column(
        modifier =
          GlanceModifier
            .fillMaxSize()
            .background(GlanceTheme.colors.surfaceVariant)
            .cornerRadius(18.dp)
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Text(
          text = "Подключить Fitbit",
          style = TextStyle(color = GlanceTheme.colors.onSurface, fontSize = 13.sp, fontWeight = FontWeight.Bold),
        )
        Spacer(modifier = GlanceModifier.height(4.dp))
        Text(
          text = state.errorNote ?: "Нажмите для доступа к Health Connect",
          maxLines = 2,
          style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = 11.sp),
        )
      }
    } else if (isCompact) {
      Row(
        modifier = GlanceModifier.fillMaxSize(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Image(
          provider = ImageProvider(stepsRing),
          contentDescription = "Шаги",
          modifier = GlanceModifier.size(54.dp),
        )
        Spacer(modifier = GlanceModifier.width(8.dp))
        Column {
          Text(
            text = "${state.stepsToday}",
            style = TextStyle(color = GlanceTheme.colors.onSurface, fontSize = 15.sp, fontWeight = FontWeight.Bold),
          )
          Text(
            text = "❤️ $hrText",
            style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = 11.sp),
          )
        }
      }
    } else {
      // Wide / Medium / Expanded Layout
      Row(
        modifier = GlanceModifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Image(
          provider = ImageProvider(stepsRing),
          contentDescription = "Шаги",
          modifier = GlanceModifier.size(56.dp),
        )
        Spacer(modifier = GlanceModifier.width(10.dp))
        Column(modifier = GlanceModifier.defaultWeight()) {
          Text(
            text = "${state.stepsToday} шагов",
            style = TextStyle(color = GlanceTheme.colors.onSurface, fontSize = 16.sp, fontWeight = FontWeight.Bold),
          )
          Text(
            text = "Цель ${state.stepsGoal} · $kmText",
            style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = 11.sp),
          )
        }
      }

      if (isTall) {
        Spacer(modifier = GlanceModifier.height(8.dp))
        Row(modifier = GlanceModifier.fillMaxWidth()) {
          HealthMetricTile(
            label = "Пульс",
            value = hrText,
            accent = Color(0xFFFF6E6E),
            modifier = GlanceModifier.defaultWeight(),
          )
          Spacer(modifier = GlanceModifier.width(6.dp))
          HealthMetricTile(
            label = "Сон",
            value = sleepText,
            accent = Color(0xFF9C8CFF),
            modifier = GlanceModifier.defaultWeight(),
          )
          Spacer(modifier = GlanceModifier.width(6.dp))
          HealthMetricTile(
            label = "Калории",
            value = "${state.activeCaloriesKcal} ккал",
            accent = Color(0xFFFFB74D),
            modifier = GlanceModifier.defaultWeight(),
          )
        }
      }

      if (isExpanded) {
        Spacer(modifier = GlanceModifier.height(8.dp))
        Box(
          modifier =
            GlanceModifier
              .fillMaxWidth()
              .background(GlanceTheme.colors.secondaryContainer)
              .cornerRadius(14.dp)
              .padding(horizontal = 10.dp, vertical = 6.dp),
        ) {
          Text(
            text = "Источник: ${state.sourceAppLabel}",
            maxLines = 1,
            style = TextStyle(color = GlanceTheme.colors.onSecondaryContainer, fontSize = 11.sp, fontWeight = FontWeight.Medium),
          )
        }
      }
    }
  }
}

@Composable
private fun HealthMetricTile(
  label: String,
  value: String,
  accent: Color,
  modifier: GlanceModifier = GlanceModifier,
) {
  Column(
    modifier =
      modifier
        .background(GlanceTheme.colors.surfaceVariant)
        .cornerRadius(16.dp)
        .padding(8.dp),
  ) {
    Text(
      text = label,
      style = TextStyle(color = ColorProvider(accent), fontSize = 10.sp, fontWeight = FontWeight.Bold),
    )
    Spacer(modifier = GlanceModifier.height(2.dp))
    Text(
      text = value,
      maxLines = 1,
      style = TextStyle(color = GlanceTheme.colors.onSurface, fontSize = 13.sp, fontWeight = FontWeight.Bold),
    )
  }
}
