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
import com.example.data.model.BatterySuiteState
import com.example.data.model.DeviceCategory
import com.example.data.model.TrackedDeviceBattery
import com.example.services.DeviceBatteryReader
import com.example.services.WidgetBitmapHelper

class BatteryWidgetReceiver : GlanceAppWidgetReceiver() {
  override val glanceAppWidget: GlanceAppWidget = BatteryWidget()
}

class RefreshBatteryWidgetAction : ActionCallback {
  override suspend fun onAction(
    context: Context,
    glanceId: GlanceId,
    parameters: ActionParameters,
  ) {
    val snapshot = DeviceBatteryReader(context).readAllDevices()
    WidgetSuiteRepository(context).mergeBatteryDevices(
      freshDevices = snapshot.devices,
      bluetoothGranted = snapshot.bluetoothGranted,
      phoneTempCelsius = snapshot.phoneTempCelsius,
    )
    BatteryWidget().update(context, glanceId)
  }
}

class BatteryWidget : GlanceAppWidget() {

  override val sizeMode: SizeMode = SizeMode.Responsive(RESPONSIVE_BUCKETS)

  override suspend fun provideGlance(context: Context, id: GlanceId) {
    val repo = WidgetSuiteRepository(context)
    val fresh = DeviceBatteryReader(context).readAllDevices()
    val state =
      repo.mergeBatteryDevices(
        freshDevices = fresh.devices,
        bluetoothGranted = fresh.bluetoothGranted,
        phoneTempCelsius = fresh.phoneTempCelsius,
      )

    val pinnedDevices = state.devices.filter { it.pinnedToWidget }.ifEmpty { state.devices }.take(4)

    val ringBitmaps: Map<String, Bitmap> =
      pinnedDevices.associate { dev ->
        val pct = dev.batteryPercent
        val progress = (pct ?: 0) / 100f
        val activeColor =
          when {
            pct == null -> 0xFF6B6D73.toInt()
            pct <= 20 -> 0xFFD71921.toInt()
            else -> 0xFFF3F3F1.toInt()
          }
        val label = if (pct != null) "$pct%" else "BT"
        dev.id to
          WidgetBitmapHelper.renderDotMatrixRingBitmap(
            sizePx = 128,
            progress = if (pct != null) progress else 0.16f,
            inactiveDotColor = 0xFF2B2D33.toInt(),
            activeDotColor = activeColor,
            headDotColor = 0xFFD71921.toInt(),
            centerText = label,
            textColor = 0xFFF3F3F1.toInt(),
          )
      }

    provideContent {
      GlanceTheme {
        BatteryWidgetContent(
          context = context,
          state = state,
          devices = pinnedDevices,
          ringBitmaps = ringBitmaps,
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
        setTextViewText(android.R.id.text1, "NOTHING // БАТАРЕИ")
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
private fun BatteryWidgetContent(
  context: Context,
  state: BatterySuiteState,
  devices: List<TrackedDeviceBattery>,
  ringBitmaps: Map<String, Bitmap>,
) {
  val size = LocalSize.current
  val isCompact = size.width < 200.dp && size.height < 170.dp
  val isWideStrip = size.width >= 200.dp && size.height < 170.dp
  val isExpanded = size.height >= 240.dp

  val launchIntent =
    Intent(context, MainActivity::class.java).apply { putExtra("open_tab", "battery") }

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
        text = if (isCompact) "PWR" else "BATTERY // DEVICES",
        style = TextStyle(color = ColorProvider(Color(0xFFF3F3F1)), fontFamily = FontFamily.Monospace, fontSize = 11.sp, fontWeight = FontWeight.Bold),
        modifier = GlanceModifier.defaultWeight(),
        maxLines = 1,
      )
      Box(
        modifier =
          GlanceModifier
            .background(ColorProvider(Color(0xFF1D1E22)))
            .cornerRadius(12.dp)
            .padding(horizontal = 8.dp, vertical = 3.dp)
            .clickable(actionRunCallback<RefreshBatteryWidgetAction>()),
      ) {
        Text(
          text = "↻",
          style = TextStyle(color = ColorProvider(Color(0xFFF3F3F1)), fontFamily = FontFamily.Monospace, fontSize = 12.sp, fontWeight = FontWeight.Bold),
        )
      }
    }

    Spacer(modifier = GlanceModifier.height(8.dp))

    if (isCompact) {
      val shown = devices.take(2)
      Row(
        modifier = GlanceModifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        shown.forEachIndexed { index, dev ->
          if (index > 0) Spacer(modifier = GlanceModifier.width(6.dp))
          NothingDeviceTile(dev = dev, ring = ringBitmaps[dev.id], modifier = GlanceModifier.defaultWeight())
        }
      }
    } else if (isWideStrip) {
      Row(
        modifier = GlanceModifier.fillMaxSize(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        devices.take(4).forEachIndexed { idx, dev ->
          if (idx > 0) Spacer(modifier = GlanceModifier.width(6.dp))
          NothingDeviceTile(dev = dev, ring = ringBitmaps[dev.id], modifier = GlanceModifier.defaultWeight())
        }
      }
    } else {
      Column(modifier = GlanceModifier.fillMaxSize()) {
        devices.take(if (isExpanded) 4 else 3).forEach { dev ->
          NothingDeviceRow(dev = dev, ring = ringBitmaps[dev.id])
          Spacer(modifier = GlanceModifier.height(6.dp))
        }
        if (isExpanded && !state.bluetoothPermissionGranted) {
          Spacer(modifier = GlanceModifier.defaultWeight())
          Box(
            modifier =
              GlanceModifier
                .fillMaxWidth()
                .background(ColorProvider(Color(0xFF3E1215)))
                .cornerRadius(12.dp)
                .padding(8.dp),
          ) {
            Text(
              text = "НАЖМИТЕ ДЛЯ ДОСТУПА К BLUETOOTH",
              style = TextStyle(color = ColorProvider(Color(0xFFF3F3F1)), fontFamily = FontFamily.Monospace, fontSize = 10.sp),
              maxLines = 1,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun NothingDeviceTile(
  dev: TrackedDeviceBattery,
  ring: Bitmap?,
  modifier: GlanceModifier = GlanceModifier,
) {
  Column(
    modifier =
      modifier
        .background(ColorProvider(Color(0xFF191A1D)))
        .cornerRadius(18.dp)
        .padding(6.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    if (ring != null) {
      Image(provider = ImageProvider(ring), contentDescription = dev.name, modifier = GlanceModifier.size(44.dp))
    }
    Spacer(modifier = GlanceModifier.height(3.dp))
    Text(
      text = "${shortTag(dev.category)} ${dev.name.take(7).uppercase()}",
      maxLines = 1,
      style = TextStyle(color = ColorProvider(Color(0xFF9A9CA2)), fontFamily = FontFamily.Monospace, fontSize = 9.sp),
    )
  }
}

@Composable
private fun NothingDeviceRow(
  dev: TrackedDeviceBattery,
  ring: Bitmap?,
) {
  Row(
    modifier =
      GlanceModifier
        .fillMaxWidth()
        .background(ColorProvider(Color(0xFF191A1D)))
        .cornerRadius(16.dp)
        .padding(horizontal = 10.dp, vertical = 6.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    if (ring != null) {
      Image(provider = ImageProvider(ring), contentDescription = dev.name, modifier = GlanceModifier.size(34.dp))
      Spacer(modifier = GlanceModifier.width(10.dp))
    }
    Column(modifier = GlanceModifier.defaultWeight()) {
      Text(
        text = dev.name.uppercase(),
        maxLines = 1,
        style = TextStyle(color = ColorProvider(Color(0xFFF3F3F1)), fontFamily = FontFamily.Monospace, fontSize = 12.sp, fontWeight = FontWeight.Bold),
      )
      val sub =
        buildString {
          append(dev.category.label.uppercase())
          if (dev.isCharging) append(" · CHG")
          else if (dev.isConnected) append(" · ON")
          else append(" · OFF")
        }
      Text(
        text = sub,
        maxLines = 1,
        style = TextStyle(color = ColorProvider(Color(0xFF9A9CA2)), fontFamily = FontFamily.Monospace, fontSize = 10.sp),
      )
    }
    val pctText = dev.batteryPercent?.let { "$it%" } ?: "--"
    val badgeColor =
      if (dev.batteryPercent != null && dev.batteryPercent <= 20) ColorProvider(Color(0xFFD71921)) else ColorProvider(Color(0xFFF3F3F1))
    Text(
      text = pctText,
      style = TextStyle(color = badgeColor, fontFamily = FontFamily.Monospace, fontSize = 14.sp, fontWeight = FontWeight.Bold),
    )
  }
}

private fun shortTag(cat: DeviceCategory): String =
  when (cat) {
    DeviceCategory.PHONE -> "PH"
    DeviceCategory.EARBUDS -> "EB"
    DeviceCategory.WATCH -> "WT"
    DeviceCategory.FITNESS_BAND -> "FB"
    DeviceCategory.TABLET -> "TB"
  }
