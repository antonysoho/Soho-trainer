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
import com.example.data.model.NothingProgressMode
import com.example.data.model.NothingProgressState
import com.example.services.WidgetBitmapHelper
import java.util.Calendar
import kotlin.math.roundToInt

class NothingProgressWidgetReceiver : GlanceAppWidgetReceiver() {
  override val glanceAppWidget: GlanceAppWidget = NothingProgressWidget()
}

class CycleProgressModeAction : ActionCallback {
  override suspend fun onAction(
    context: Context,
    glanceId: GlanceId,
    parameters: ActionParameters,
  ) {
    WidgetSuiteRepository(context).updateNothingProgress { prev ->
      val modes = NothingProgressMode.entries
      val next = modes[(modes.indexOf(prev.mode) + 1) % modes.size]
      prev.copy(mode = next)
    }
    NothingProgressWidget().update(context, glanceId)
  }
}

class NothingProgressWidget : GlanceAppWidget() {

  override val sizeMode: SizeMode = SizeMode.Responsive(RESPONSIVE_BUCKETS)

  override suspend fun provideGlance(context: Context, id: GlanceId) {
    val state = WidgetSuiteRepository(context).getNothingProgressState()
    val (label, fraction) = computeProgress(state)
    val matrixBitmap: Bitmap =
      WidgetBitmapHelper.renderDotMatrixGridBitmap(
        widthPx = 240,
        heightPx = 120,
        percent = fraction,
      )

    provideContent {
      GlanceTheme {
        NothingProgressContent(
          context = context,
          label = label,
          fraction = fraction,
          matrixBitmap = matrixBitmap,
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
        setTextViewText(android.R.id.text1, "NOTHING // ПРОГРЕСС")
      }
    AppWidgetManager.getInstance(context).updateAppWidget(appWidgetId, fallback)
  }

  companion object {
    private val RESPONSIVE_BUCKETS =
      setOf(
        DpSize(58.dp, 58.dp),
        DpSize(110.dp, 110.dp),
        DpSize(240.dp, 130.dp),
      )

    fun computeProgress(state: NothingProgressState): Pair<String, Float> {
      val cal = Calendar.getInstance()
      return when (state.mode) {
        NothingProgressMode.DAY_PROGRESS -> {
          val mins = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
          "DAY" to (mins / 1440f).coerceIn(0f, 1f)
        }
        NothingProgressMode.YEAR_PROGRESS -> {
          val day = cal.get(Calendar.DAY_OF_YEAR)
          val maxDays = cal.getActualMaximum(Calendar.DAY_OF_YEAR).coerceAtLeast(365)
          "YEAR ${cal.get(Calendar.YEAR)}" to (day.toFloat() / maxDays).coerceIn(0f, 1f)
        }
        NothingProgressMode.CUSTOM_COUNTER -> {
          val frac = state.customCurrent.toFloat() / state.customTarget.coerceAtLeast(1)
          state.customLabel.uppercase() to frac.coerceIn(0f, 1f)
        }
      }
    }
  }
}

@Composable
private fun NothingProgressContent(
  context: Context,
  label: String,
  fraction: Float,
  matrixBitmap: Bitmap,
) {
  val size = LocalSize.current
  val isTiny = size.width < 100.dp
  val pct = (fraction * 100f).roundToInt()
  val launchIntent =
    Intent(context, MainActivity::class.java).apply { putExtra("open_tab", "nothing") }

  Column(
    modifier =
      GlanceModifier
        .fillMaxSize()
        .background(ColorProvider(Color(0xFF0E0F11)))
        .cornerRadius(24.dp)
        .padding(if (isTiny) 8.dp else 12.dp)
        .clickable(actionStartActivity(launchIntent)),
  ) {
    Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
      Box(
        modifier =
          GlanceModifier
            .size(7.dp)
            .background(ColorProvider(Color(0xFFD71921)))
            .cornerRadius(4.dp)
            .clickable(actionRunCallback<CycleProgressModeAction>()),
      ) {}
      Spacer(modifier = GlanceModifier.width(5.dp))
      Text(
        text = if (isTiny) "$pct%" else label,
        maxLines = 1,
        modifier = GlanceModifier.defaultWeight().clickable(actionRunCallback<CycleProgressModeAction>()),
        style = TextStyle(color = ColorProvider(Color(0xFF9A9CA2)), fontFamily = FontFamily.Monospace, fontSize = 10.sp, fontWeight = FontWeight.Bold),
      )
      if (!isTiny) {
        Text(
          text = "$pct%",
          style = TextStyle(color = ColorProvider(Color(0xFFF3F3F1)), fontFamily = FontFamily.Monospace, fontSize = 14.sp, fontWeight = FontWeight.Bold),
        )
      }
    }

    Spacer(modifier = GlanceModifier.height(6.dp))
    Image(
      provider = ImageProvider(matrixBitmap),
      contentDescription = "$label $pct%",
      modifier = GlanceModifier.fillMaxWidth().defaultWeight().clickable(actionRunCallback<CycleProgressModeAction>()),
    )
  }
}
