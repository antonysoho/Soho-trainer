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
import androidx.glance.text.FontFamily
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
      WidgetBitmapHelper.renderDotMatrixRingBitmap(
        sizePx = 144,
        progress = if (state.status == HealthConnectionStatus.CONNECTED) progress else 0.08f,
        inactiveDotColor = 0xFF2B2D33.toInt(),
        activeDotColor = 0xFFF3F3F1.toInt(),
        headDotColor = 0xFFD71921.toInt(),
        centerText = stepsLabel,
        textColor = 0xFFF3F3F1.toInt(),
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
        setTextViewText(android.R.id.text1, "NOTHING // HEALTH & FITBIT")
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
  val sleepText = if (state.sleepMinutesLastNight > 0) "${sleepH}h${sleepM}m" else "--"
  val hrText = state.latestHeartRateBpm?.let { "$it BPM" } ?: "--"
  val kmText = String.format(Locale.US, "%.1f KM", state.distanceMeters / 1000.0)

  Column(
    modifier =
      GlanceModifier
        .fillMaxSize()
        .background(ColorProvider(Color(0xFF0E0F11)))
        .cornerRadius(24.dp)
        .padding(12.dp)
        .clickable(actionStartActivity(launchIntent)),
  ) {
    Row(
      modifier = GlanceModifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(modifier = GlanceModifier.size(7.dp).background(ColorProvider(Color(0xFFD71921))).cornerRadius(4.dp)) {}
      Spacer(modifier = GlanceModifier.width(6.dp))
      Text(
        text = if (state.fitbitSourceDetected) "FITBIT // HEALTH" else "HEALTH CONNECT",
        maxLines = 1,
        modifier = GlanceModifier.defaultWeight(),
        style = TextStyle(color = ColorProvider(Color(0xFFF3F3F1)), fontFamily = FontFamily.Monospace, fontSize = 11.sp, fontWeight = FontWeight.Bold),
      )
      Box(
        modifier =
          GlanceModifier
            .background(ColorProvider(Color(0xFF1D1E22)))
            .cornerRadius(12.dp)
            .padding(horizontal = 8.dp, vertical = 3.dp)
            .clickable(actionRunCallback<SyncHealthWidgetAction>()),
      ) {
        Text(
          text = "↻",
          style = TextStyle(color = ColorProvider(Color(0xFFF3F3F1)), fontFamily = FontFamily.Monospace, fontSize = 12.sp, fontWeight = FontWeight.Bold),
        )
      }
    }

    Spacer(modifier = GlanceModifier.height(8.dp))

    if (state.status != HealthConnectionStatus.CONNECTED) {
      Column(
        modifier =
          GlanceModifier
            .fillMaxSize()
            .background(ColorProvider(Color(0xFF191A1D)))
            .cornerRadius(16.dp)
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Text(
          text = "ПОДКЛЮЧИТЬ FITBIT",
          style = TextStyle(color = ColorProvider(Color(0xFFF3F3F1)), fontFamily = FontFamily.Monospace, fontSize = 12.sp, fontWeight = FontWeight.Bold),
        )
        Spacer(modifier = GlanceModifier.height(4.dp))
        Text(
          text = (state.errorNote ?: "HEALTH CONNECT").uppercase(),
          maxLines = 2,
          style = TextStyle(color = ColorProvider(Color(0xFF9A9CA2)), fontFamily = FontFamily.Monospace, fontSize = 9.sp),
        )
      }
    } else if (isCompact) {
      Row(
        modifier = GlanceModifier.fillMaxSize(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Image(provider = ImageProvider(stepsRing), contentDescription = "Шаги", modifier = GlanceModifier.size(52.dp))
        Spacer(modifier = GlanceModifier.width(8.dp))
        Column {
          Text(
            text = "${state.stepsToday}",
            style = TextStyle(color = ColorProvider(Color(0xFFF3F3F1)), fontFamily = FontFamily.Monospace, fontSize = 14.sp, fontWeight = FontWeight.Bold),
          )
          Text(
            text = hrText,
            style = TextStyle(color = ColorProvider(Color(0xFFD71921)), fontFamily = FontFamily.Monospace, fontSize = 10.sp, fontWeight = FontWeight.Bold),
          )
        }
      }
    } else {
      Row(
        modifier = GlanceModifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Image(provider = ImageProvider(stepsRing), contentDescription = "Шаги", modifier = GlanceModifier.size(54.dp))
        Spacer(modifier = GlanceModifier.width(10.dp))
        Column(modifier = GlanceModifier.defaultWeight()) {
          Text(
            text = "${state.stepsToday} STEPS",
            style = TextStyle(color = ColorProvider(Color(0xFFF3F3F1)), fontFamily = FontFamily.Monospace, fontSize = 15.sp, fontWeight = FontWeight.Bold),
          )
          Text(
            text = "GOAL ${state.stepsGoal} · $kmText",
            style = TextStyle(color = ColorProvider(Color(0xFF9A9CA2)), fontFamily = FontFamily.Monospace, fontSize = 10.sp),
          )
        }
      }

      if (isTall) {
        Spacer(modifier = GlanceModifier.height(8.dp))
        Row(modifier = GlanceModifier.fillMaxWidth()) {
          NothingHealthTile("PULSE", hrText, true, GlanceModifier.defaultWeight())
          Spacer(modifier = GlanceModifier.width(6.dp))
          NothingHealthTile("SLEEP", sleepText, false, GlanceModifier.defaultWeight())
          Spacer(modifier = GlanceModifier.width(6.dp))
          NothingHealthTile("KCAL", "${state.activeCaloriesKcal}", false, GlanceModifier.defaultWeight())
        }
      }

      if (isExpanded) {
        Spacer(modifier = GlanceModifier.height(8.dp))
        Box(
          modifier =
            GlanceModifier
              .fillMaxWidth()
              .background(ColorProvider(Color(0xFF191A1D)))
              .cornerRadius(12.dp)
              .padding(horizontal = 10.dp, vertical = 6.dp),
        ) {
          Text(
            text = "SOURCE: ${state.sourceAppLabel.uppercase()}",
            maxLines = 1,
            style = TextStyle(color = ColorProvider(Color(0xFF9A9CA2)), fontFamily = FontFamily.Monospace, fontSize = 10.sp),
          )
        }
      }
    }
  }
}

@Composable
private fun NothingHealthTile(
  label: String,
  value: String,
  isAccent: Boolean,
  modifier: GlanceModifier,
) {
  Column(
    modifier = modifier.background(ColorProvider(Color(0xFF191A1D))).cornerRadius(14.dp).padding(8.dp),
  ) {
    Text(
      text = label,
      style = TextStyle(
        color = ColorProvider(if (isAccent) Color(0xFFD71921) else Color(0xFF9A9CA2)),
        fontFamily = FontFamily.Monospace,
        fontSize = 9.sp,
        fontWeight = FontWeight.Bold,
      ),
    )
    Spacer(modifier = GlanceModifier.height(2.dp))
    Text(
      text = value,
      maxLines = 1,
      style = TextStyle(color = ColorProvider(Color(0xFFF3F3F1)), fontFamily = FontFamily.Monospace, fontSize = 12.sp, fontWeight = FontWeight.Bold),
    )
  }
}
