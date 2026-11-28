package com.example.widgets

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.provider.AlarmClock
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
import androidx.glance.action.clickable
import androidx.glance.appwidget.AndroidRemoteViews
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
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
import com.example.R
import com.example.data.local.WidgetSuiteRepository
import com.example.data.model.NothingClockState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class NothingClockWidgetReceiver : GlanceAppWidgetReceiver() {
  override val glanceAppWidget: GlanceAppWidget = NothingClockWidget()
}

class NothingClockWidget : GlanceAppWidget() {

  override val sizeMode: SizeMode = SizeMode.Responsive(RESPONSIVE_BUCKETS)

  override suspend fun provideGlance(context: Context, id: GlanceId) {
    val state = WidgetSuiteRepository(context).getNothingClockState()
    provideContent {
      GlanceTheme {
        NothingClockContent(context = context, state = state)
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
        setTextViewText(android.R.id.text1, "NOTHING // CLOCK")
      }
    AppWidgetManager.getInstance(context).updateAppWidget(appWidgetId, fallback)
  }

  companion object {
    private val RESPONSIVE_BUCKETS =
      setOf(
        DpSize(58.dp, 58.dp),
        DpSize(110.dp, 110.dp),
        DpSize(240.dp, 110.dp),
      )
  }
}

@Composable
private fun NothingClockContent(
  context: Context,
  state: NothingClockState,
) {
  val size = LocalSize.current
  val isTiny = size.width < 100.dp
  val isWide = size.width >= 200.dp
  val dateStr =
    SimpleDateFormat("EEE, dd MMM", Locale.forLanguageTag("ru")).format(Date()).uppercase()

  val alarmIntent = Intent(AlarmClock.ACTION_SHOW_ALARMS)
  val clockRemoteViews = RemoteViews(context.packageName, R.layout.widget_nothing_clock_text)

  Column(
    modifier =
      GlanceModifier
        .fillMaxSize()
        .background(ColorProvider(Color(0xFF0E0F11)))
        .cornerRadius(24.dp)
        .padding(if (isTiny) 8.dp else 12.dp)
        .clickable(actionStartActivity(alarmIntent)),
    verticalAlignment = Alignment.CenterVertically,
    horizontalAlignment = if (isWide) Alignment.Start else Alignment.CenterHorizontally,
  ) {
    if (!isTiny) {
      Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Box(modifier = GlanceModifier.size(7.dp).background(ColorProvider(Color(0xFFD71921))).cornerRadius(4.dp)) {}
        Spacer(modifier = GlanceModifier.width(6.dp))
        Text(
          text = state.cityLabel.uppercase(),
          style = TextStyle(color = ColorProvider(Color(0xFF9A9CA2)), fontFamily = FontFamily.Monospace, fontSize = 10.sp, fontWeight = FontWeight.Bold),
        )
      }
      Spacer(modifier = GlanceModifier.height(4.dp))
    }

    AndroidRemoteViews(remoteViews = clockRemoteViews)

    if (!isTiny && state.showDateLine) {
      Spacer(modifier = GlanceModifier.height(2.dp))
      Text(
        text = dateStr,
        maxLines = 1,
        style = TextStyle(color = ColorProvider(Color(0xFFD71921)), fontFamily = FontFamily.Monospace, fontSize = 11.sp, fontWeight = FontWeight.Bold),
      )
    }
  }
}
