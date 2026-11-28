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
import com.example.data.model.BatterySuiteState
import com.example.data.model.DeviceCategory
import com.example.data.model.TrackedDeviceBattery
import com.example.services.DeviceBatteryReader
import com.example.services.WidgetBitmapHelper

class BatteryWidgetReceiver : GlanceAppWidgetReceiver() {
  override val glanceAppWidget: GlanceAppWidget = BatteryWidget()

  override fun onReceive(context: Context, intent: Intent) {
    super.onReceive(context, intent)
    if (
      intent.action == "android.bluetooth.device.action.BATTERY_LEVEL_CHANGED" ||
        intent.action == "android.bluetooth.adapter.action.CONNECTION_STATE_CHANGED"
    ) {
      // Trigger async refresh via WorkManager or next update; Glance receiver handles APPWIDGET_UPDATE cleanly
    }
  }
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

    // Pre-render battery ring bitmaps ONCE before provideContent
    val ringBitmaps: Map<String, Bitmap> =
      pinnedDevices.associate { dev ->
        val pct = dev.batteryPercent
        val progress = (pct ?: 0) / 100f
        val arcColor =
          when {
            pct == null -> 0xFF78909C.toInt()
            pct <= 20 -> 0xFFEA4335.toInt()
            pct <= 45 -> 0xFFFBBC04.toInt()
            else -> 0xFF34A853.toInt()
          }
        val label = if (pct != null) "$pct%" else "BT"
        dev.id to
          WidgetBitmapHelper.renderProgressRingBitmap(
            sizePx = 128,
            progress = if (pct != null) progress else 0.15f,
            trackColor = 0x33808B86,
            progressColor = arcColor,
            centerText = label,
            textColor = 0xFFE3EAE5.toInt(),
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
        setTextViewText(android.R.id.text1, "Заряд устройств: нажмите для настройки")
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
      Text(
        text = if (isCompact) "Заряд" else "Батареи устройств",
        style = TextStyle(color = GlanceTheme.colors.onSurface, fontSize = 14.sp, fontWeight = FontWeight.Bold),
        modifier = GlanceModifier.defaultWeight(),
        maxLines = 1,
      )
      Box(
        modifier =
          GlanceModifier
            .background(GlanceTheme.colors.primaryContainer)
            .cornerRadius(12.dp)
            .padding(horizontal = 8.dp, vertical = 4.dp)
            .clickable(actionRunCallback<RefreshBatteryWidgetAction>()),
      ) {
        Text(
          text = "↻",
          style = TextStyle(color = GlanceTheme.colors.onPrimaryContainer, fontSize = 12.sp, fontWeight = FontWeight.Bold),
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
          if (index > 0) Spacer(modifier = GlanceModifier.width(8.dp))
          DeviceRingTile(dev = dev, ring = ringBitmaps[dev.id], compact = true, modifier = GlanceModifier.defaultWeight())
        }
      }
    } else if (isWideStrip) {
      Row(
        modifier = GlanceModifier.fillMaxSize(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        devices.take(4).forEachIndexed { idx, dev ->
          if (idx > 0) Spacer(modifier = GlanceModifier.width(6.dp))
          DeviceRingTile(dev = dev, ring = ringBitmaps[dev.id], compact = true, modifier = GlanceModifier.defaultWeight())
        }
      }
    } else {
      // Medium / Expanded vertical cards with status & temperature
      Column(modifier = GlanceModifier.fillMaxSize()) {
        val visible = devices.take(if (isExpanded) 4 else 3)
        visible.forEach { dev ->
          DeviceBarRow(dev = dev, ring = ringBitmaps[dev.id])
          Spacer(modifier = GlanceModifier.height(6.dp))
        }
        if (isExpanded && !state.bluetoothPermissionGranted) {
          Spacer(modifier = GlanceModifier.defaultWeight())
          Box(
            modifier =
              GlanceModifier
                .fillMaxWidth()
                .background(GlanceTheme.colors.secondaryContainer)
                .cornerRadius(14.dp)
                .padding(8.dp),
          ) {
            Text(
              text = "Нажмите, чтобы разрешить Bluetooth для наушников и часов",
              style = TextStyle(color = GlanceTheme.colors.onSecondaryContainer, fontSize = 11.sp),
              maxLines = 2,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun DeviceRingTile(
  dev: TrackedDeviceBattery,
  ring: Bitmap?,
  compact: Boolean,
  modifier: GlanceModifier = GlanceModifier,
) {
  Column(
    modifier =
      modifier
        .background(GlanceTheme.colors.surfaceVariant)
        .cornerRadius(18.dp)
        .padding(6.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    if (ring != null) {
      Image(
        provider = ImageProvider(ring),
        contentDescription = dev.name,
        modifier = GlanceModifier.size(if (compact) 42.dp else 48.dp),
      )
    }
    Spacer(modifier = GlanceModifier.height(2.dp))
    Text(
      text = "${categoryEmoji(dev.category)} ${dev.name.take(9)}",
      maxLines = 1,
      style = TextStyle(color = GlanceTheme.colors.onSurface, fontSize = 10.sp, fontWeight = FontWeight.Medium),
    )
  }
}

@Composable
private fun DeviceBarRow(
  dev: TrackedDeviceBattery,
  ring: Bitmap?,
) {
  Row(
    modifier =
      GlanceModifier
        .fillMaxWidth()
        .background(GlanceTheme.colors.surfaceVariant)
        .cornerRadius(16.dp)
        .padding(horizontal = 10.dp, vertical = 6.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    if (ring != null) {
      Image(
        provider = ImageProvider(ring),
        contentDescription = dev.name,
        modifier = GlanceModifier.size(34.dp),
      )
      Spacer(modifier = GlanceModifier.width(10.dp))
    }
    Column(modifier = GlanceModifier.defaultWeight()) {
      Text(
        text = "${categoryEmoji(dev.category)} ${dev.name}",
        maxLines = 1,
        style = TextStyle(color = GlanceTheme.colors.onSurface, fontSize = 13.sp, fontWeight = FontWeight.Bold),
      )
      val sub =
        buildString {
          append(dev.category.label)
          if (dev.isCharging) append(" · ⚡ Зарядка")
          else if (dev.isConnected) append(" · Подключено")
          else append(" · Не в сети")
        }
      Text(
        text = sub,
        maxLines = 1,
        style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = 11.sp),
      )
    }
    val pctText = dev.batteryPercent?.let { "$it%" } ?: "—"
    val badgeColor =
      when {
        dev.batteryPercent == null -> ColorProvider(Color(0xFF78909C))
        dev.batteryPercent <= 20 -> ColorProvider(Color(0xFFEA4335))
        dev.batteryPercent <= 45 -> ColorProvider(Color(0xFFFBBC04))
        else -> ColorProvider(Color(0xFF34A853))
      }
    Text(
      text = pctText,
      style = TextStyle(color = badgeColor, fontSize = 14.sp, fontWeight = FontWeight.Bold),
    )
  }
}

private fun categoryEmoji(cat: DeviceCategory): String =
  when (cat) {
    DeviceCategory.PHONE -> "📱"
    DeviceCategory.EARBUDS -> "🎧"
    DeviceCategory.WATCH -> "⌚"
    DeviceCategory.FITNESS_BAND -> "🏃"
    DeviceCategory.TABLET -> "📲"
  }
