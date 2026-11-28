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
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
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
import com.example.data.model.FrameStyle
import com.example.data.model.PhotoEntry
import com.example.data.model.PhotoFrameState
import com.example.data.model.PhotoSourceType
import com.example.services.WidgetBitmapHelper
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.random.Random

class PhotoFrameWidgetReceiver : GlanceAppWidgetReceiver() {
  override val glanceAppWidget: GlanceAppWidget = PhotoFrameWidget()
}

class PhotoFrameStepAction : ActionCallback {
  override suspend fun onAction(
    context: Context,
    glanceId: GlanceId,
    parameters: ActionParameters,
  ) {
    val delta = parameters[KEY_DELTA] ?: 1
    val repo = WidgetSuiteRepository(context)
    repo.updatePhotoFrame { state ->
      if (state.photos.isEmpty()) return@updatePhotoFrame state
      val nextIndex =
        if (state.shuffle && state.photos.size > 1) {
          val pool = state.photos.indices.filter { it != state.currentIndex }
          pool[Random.nextInt(pool.size)]
        } else {
          (state.currentIndex + delta + state.photos.size) % state.photos.size
        }
      state.copy(currentIndex = nextIndex, lastRotatedAt = System.currentTimeMillis())
    }
    PhotoFrameWidget().update(context, glanceId)
  }

  companion object {
    val KEY_DELTA = ActionParameters.Key<Int>("photo_delta")
  }
}

class PhotoFrameWidget : GlanceAppWidget() {

  override val sizeMode: SizeMode = SizeMode.Responsive(RESPONSIVE_BUCKETS)

  override suspend fun provideGlance(context: Context, id: GlanceId) {
    val state = WidgetSuiteRepository(context).getPhotoFrameState()
    val safeIndex =
      if (state.photos.isEmpty()) 0 else state.currentIndex.coerceIn(0, state.photos.lastIndex)
    val activePhoto: PhotoEntry? = state.photos.getOrNull(safeIndex)
    val decodedPhoto: Bitmap? =
      WidgetBitmapHelper.decodePhotoEntryBitmap(
        context = context,
        photo = activePhoto,
        maxWidthDp = 320,
        maxHeightDp = 280,
        distinctImageCount = 1,
      )

    provideContent {
      GlanceTheme {
        PhotoFrameContent(
          context = context,
          state = state,
          activePhoto = activePhoto,
          photoBitmap = decodedPhoto,
          safeIndex = safeIndex,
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
        setTextViewText(android.R.id.text1, "NOTHING // ФОТОРАМКА")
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
private fun PhotoFrameContent(
  context: Context,
  state: PhotoFrameState,
  activePhoto: PhotoEntry?,
  photoBitmap: Bitmap?,
  safeIndex: Int,
) {
  val size = LocalSize.current
  val isCompact = size.width < 200.dp && size.height < 170.dp
  val isTall = size.height >= 180.dp
  val launchIntent =
    Intent(context, MainActivity::class.java).apply { putExtra("open_tab", "photos") }

  val timeLabel =
    SimpleDateFormat("HH:mm · dd MMM", Locale.forLanguageTag("ru")).format(Date()).uppercase()

  val frameBg =
    if (state.frameStyle == FrameStyle.POLAROID) {
      ColorProvider(Color(0xFFEAE8E1))
    } else {
      ColorProvider(Color(0xFF0E0F11))
    }

  Box(
    modifier =
      GlanceModifier
        .fillMaxSize()
        .background(frameBg)
        .cornerRadius(24.dp)
        .clickable(actionStartActivity(launchIntent)),
  ) {
    if (photoBitmap != null) {
      val imagePad = if (state.frameStyle == FrameStyle.POLAROID) 8.dp else 4.dp
      val bottomPad = if (state.frameStyle == FrameStyle.POLAROID && isTall) 38.dp else imagePad
      Box(
        modifier = GlanceModifier.fillMaxSize().padding(start = imagePad, top = imagePad, end = imagePad, bottom = bottomPad),
      ) {
        Image(
          provider = ImageProvider(photoBitmap),
          contentDescription = activePhoto?.title ?: "Фоторамка",
          contentScale = ContentScale.Crop,
          modifier = GlanceModifier.fillMaxSize().cornerRadius(20.dp),
        )
      }
    } else {
      Column(
        modifier = GlanceModifier.fillMaxSize().padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Text(
          text = "НЕТ ФОТО",
          style = TextStyle(color = ColorProvider(Color(0xFFF3F3F1)), fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 14.sp),
        )
      }
    }

    if (state.frameStyle != FrameStyle.MINIMAL && state.showClockPill) {
      Row(
        modifier = GlanceModifier.fillMaxWidth().padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          modifier =
            GlanceModifier
              .background(ColorProvider(Color(0xCC0E0F11)))
              .cornerRadius(12.dp)
              .padding(horizontal = 8.dp, vertical = 4.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Box(modifier = GlanceModifier.size(6.dp).background(ColorProvider(Color(0xFFD71921))).cornerRadius(3.dp)) {}
          Spacer(modifier = GlanceModifier.width(5.dp))
          Text(
            text = if (isCompact) timeLabel.substringBefore(" ·") else timeLabel,
            style = TextStyle(color = ColorProvider(Color(0xFFF3F3F1)), fontFamily = FontFamily.Monospace, fontSize = 10.sp, fontWeight = FontWeight.Bold),
          )
        }
        Spacer(modifier = GlanceModifier.defaultWeight())
        if (!isCompact && activePhoto?.sourceType == PhotoSourceType.CLOUD_URL) {
          Box(
            modifier =
              GlanceModifier
                .background(ColorProvider(Color(0xFFD71921)))
                .cornerRadius(10.dp)
                .padding(horizontal = 7.dp, vertical = 3.dp),
          ) {
            Text(
              text = "CLOUD",
              style = TextStyle(color = ColorProvider(Color(0xFFF3F3F1)), fontFamily = FontFamily.Monospace, fontSize = 9.sp, fontWeight = FontWeight.Bold),
            )
          }
        }
      }
    }

    if (state.frameStyle != FrameStyle.MINIMAL) {
      Column(
        modifier = GlanceModifier.fillMaxSize().padding(10.dp),
        verticalAlignment = Alignment.Bottom,
      ) {
        Row(
          modifier = GlanceModifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          if (!isCompact) {
            val pillBg =
              if (state.frameStyle == FrameStyle.POLAROID) ColorProvider(Color(0xFF151619)) else ColorProvider(Color(0xCC0E0F11))
            Box(
              modifier =
                GlanceModifier
                  .defaultWeight()
                  .background(pillBg)
                  .cornerRadius(12.dp)
                  .padding(horizontal = 10.dp, vertical = 6.dp),
            ) {
              Column {
                Text(
                  text = (activePhoto?.title ?: "ГАЛЕРЕЯ").uppercase(),
                  maxLines = 1,
                  style = TextStyle(color = ColorProvider(Color(0xFFF3F3F1)), fontFamily = FontFamily.Monospace, fontSize = 11.sp, fontWeight = FontWeight.Bold),
                )
                if (isTall && state.photos.isNotEmpty()) {
                  Text(
                    text = "${safeIndex + 1}/${state.photos.size} · ${state.interval.label.uppercase()}",
                    maxLines = 1,
                    style = TextStyle(color = ColorProvider(Color(0xFF9A9CA2)), fontFamily = FontFamily.Monospace, fontSize = 9.sp),
                  )
                }
              }
            }
            Spacer(modifier = GlanceModifier.width(6.dp))
            Box(
              modifier =
                GlanceModifier
                  .size(30.dp)
                  .background(ColorProvider(Color(0xCC151619)))
                  .cornerRadius(15.dp)
                  .clickable(actionRunCallback<PhotoFrameStepAction>(actionParametersOf(PhotoFrameStepAction.KEY_DELTA to -1))),
              contentAlignment = Alignment.Center,
            ) {
              Text("‹", style = TextStyle(color = ColorProvider(Color(0xFFF3F3F1)), fontSize = 15.sp, fontWeight = FontWeight.Bold))
            }
            Spacer(modifier = GlanceModifier.width(4.dp))
          } else {
            Spacer(modifier = GlanceModifier.defaultWeight())
          }

          Box(
            modifier =
              GlanceModifier
                .size(30.dp)
                .background(ColorProvider(Color(0xFFD71921)))
                .cornerRadius(15.dp)
                .clickable(actionRunCallback<PhotoFrameStepAction>(actionParametersOf(PhotoFrameStepAction.KEY_DELTA to 1))),
            contentAlignment = Alignment.Center,
          ) {
            Text("›", style = TextStyle(color = ColorProvider(Color(0xFFF3F3F1)), fontSize = 15.sp, fontWeight = FontWeight.Bold))
          }
        }
      }
    }
  }
}
