package com.example.widgets

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.AlarmClock
import android.provider.MediaStore
import android.provider.Settings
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
import com.example.data.local.WidgetSuiteRepository
import com.example.data.model.NothingQuickActionType
import com.example.data.model.NothingQuickPanelState

class NothingQuickWidgetReceiver : GlanceAppWidgetReceiver() {
  override val glanceAppWidget: GlanceAppWidget = NothingQuickWidget()
}

class NothingQuickWidget : GlanceAppWidget() {

  override val sizeMode: SizeMode = SizeMode.Responsive(RESPONSIVE_BUCKETS)

  override suspend fun provideGlance(context: Context, id: GlanceId) {
    val state = WidgetSuiteRepository(context).getNothingQuickState()
    provideContent {
      GlanceTheme {
        NothingQuickContent(context = context, state = state)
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
        setTextViewText(android.R.id.text1, "NOTHING // ПЛИТКИ")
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
private fun NothingQuickContent(
  context: Context,
  state: NothingQuickPanelState,
) {
  val size = LocalSize.current
  val isTiny = size.width < 100.dp
  val isWide = size.width >= 200.dp
  val actions = state.enabledActions.take(if (isTiny) 1 else if (isWide) 6 else 4)

  Column(
    modifier =
      GlanceModifier
        .fillMaxSize()
        .background(ColorProvider(Color(0xFF0E0F11)))
        .cornerRadius(24.dp)
        .padding(if (isTiny) 6.dp else 10.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    if (isTiny) {
      val item = actions.first()
      QuickTileCircle(context = context, item = item, isAccent = true, modifier = GlanceModifier.fillMaxSize())
    } else if (isWide) {
      Row(modifier = GlanceModifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
        actions.forEachIndexed { idx, act ->
          if (idx > 0) Spacer(modifier = GlanceModifier.width(6.dp))
          QuickTileCircle(
            context = context,
            item = act,
            isAccent = act == NothingQuickActionType.SPOTIFY,
            modifier = GlanceModifier.defaultWeight().height(54.dp),
          )
        }
      }
    } else {
      val rows = actions.chunked(2)
      rows.forEachIndexed { rIdx, pair ->
        if (rIdx > 0) Spacer(modifier = GlanceModifier.height(6.dp))
        Row(modifier = GlanceModifier.fillMaxWidth().defaultWeight()) {
          pair.forEachIndexed { cIdx, act ->
            if (cIdx > 0) Spacer(modifier = GlanceModifier.width(6.dp))
            QuickTileCircle(
              context = context,
              item = act,
              isAccent = act == NothingQuickActionType.SPOTIFY,
              modifier = GlanceModifier.defaultWeight().fillMaxSize(),
            )
          }
        }
      }
    }
  }
}

@Composable
private fun QuickTileCircle(
  context: Context,
  item: NothingQuickActionType,
  isAccent: Boolean,
  modifier: GlanceModifier,
) {
  val intent =
    when (item) {
      NothingQuickActionType.WIFI -> Intent(Settings.ACTION_WIFI_SETTINGS)
      NothingQuickActionType.BLUETOOTH -> Intent(Settings.ACTION_BLUETOOTH_SETTINGS)
      NothingQuickActionType.SPOTIFY ->
        context.packageManager.getLaunchIntentForPackage("com.spotify.music")
          ?: Intent(Intent.ACTION_VIEW, Uri.parse("https://open.spotify.com"))
      NothingQuickActionType.ALARM -> Intent(AlarmClock.ACTION_SHOW_ALARMS)
      NothingQuickActionType.CAMERA -> Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA)
      NothingQuickActionType.SETTINGS -> Intent(Settings.ACTION_SETTINGS)
    }

  Box(
    modifier =
      modifier
        .background(ColorProvider(if (isAccent) Color(0xFFD71921) else Color(0xFF1D1E22)))
        .cornerRadius(20.dp)
        .clickable(actionStartActivity(intent)),
    contentAlignment = Alignment.Center,
  ) {
    Text(
      text = item.shortCode,
      style = TextStyle(color = ColorProvider(Color(0xFFF3F3F1)), fontFamily = FontFamily.Monospace, fontSize = 11.sp, fontWeight = FontWeight.Bold),
    )
  }
}
