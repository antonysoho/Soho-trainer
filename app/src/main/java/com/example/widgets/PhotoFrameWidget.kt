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
        setTextViewText(android.R.id.text1, "Pixel Фоторамка: откройте приложение")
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
    SimpleDateFormat("HH:mm · d MMM", Locale.forLanguageTag("ru")).format(Date())

  val frameBg =
    if (state.frameStyle == FrameStyle.POLAROID) {
      ColorProvider(Color(0xFFF5F3EC))
    } else {
      GlanceTheme.colors.widgetBackground
    }

  Box(
    modifier =
      GlanceModifier
        .fillMaxSize()
        .background(frameBg)
        .cornerRadius(26.dp)
        .clickable(actionStartActivity(launchIntent)),
  ) {
    if (photoBitmap != null) {
      val imagePad = if (state.frameStyle == FrameStyle.POLAROID) 8.dp else 0.dp
      val bottomPad = if (state.frameStyle == FrameStyle.POLAROID && isTall) 38.dp else imagePad
      Box(
        modifier = GlanceModifier.fillMaxSize().padding(start = imagePad, top = imagePad, end = imagePad, bottom = bottomPad),
      ) {
        Image(
          provider = ImageProvider(photoBitmap),
          contentDescription = activePhoto?.title ?: "Фоторамка",
          contentScale = ContentScale.Crop,
          modifier = GlanceModifier.fillMaxSize().cornerRadius(22.dp),
        )
      }
    } else {
      Column(
        modifier = GlanceModifier.fillMaxSize().padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Text(
          text = "Нет фото",
          style = TextStyle(color = GlanceTheme.colors.onSurface, fontWeight = FontWeight.Bold, fontSize = 15.sp),
        )
        Text(
          text = "Добавьте фото или облачную ссылку",
          style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = 12.sp),
        )
      }
    }

    // Editorial / Clock pill overlay at top
    if (state.frameStyle != FrameStyle.MINIMAL && state.showClockPill) {
      Row(
        modifier = GlanceModifier.fillMaxWidth().padding(10.dp),
        horizontalAlignment = Alignment.Start,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Box(
          modifier =
            GlanceModifier
              .background(ColorProvider(Color(0xA6101514)))
              .cornerRadius(14.dp)
              .padding(horizontal = 10.dp, vertical = 4.dp),
        ) {
          Text(
            text = if (isCompact) timeLabel.substringBefore(" ·") else timeLabel,
            style = TextStyle(color = ColorProvider(Color.White), fontSize = 11.sp, fontWeight = FontWeight.Medium),
          )
        }
        Spacer(modifier = GlanceModifier.defaultWeight())
        if (!isCompact && activePhoto?.sourceType == PhotoSourceType.CLOUD_URL) {
          Box(
            modifier =
              GlanceModifier
                .background(ColorProvider(Color(0xB31E6091)))
                .cornerRadius(12.dp)
                .padding(horizontal = 8.dp, vertical = 4.dp),
          ) {
            Text(
              text = "Облако",
              style = TextStyle(color = ColorProvider(Color.White), fontSize = 10.sp, fontWeight = FontWeight.Bold),
            )
          }
        }
      }
    }

    // Bottom caption & manual next/prev pills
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
              if (state.frameStyle == FrameStyle.POLAROID) {
                ColorProvider(Color(0xFF1A1F1D))
              } else {
                ColorProvider(Color(0xAD101514))
              }
            val captionText =
              if (state.frameStyle == FrameStyle.POLAROID) {
                ColorProvider(Color(0xFFF5F3EC))
              } else {
                ColorProvider(Color.White)
              }
            Box(
              modifier =
                GlanceModifier
                  .defaultWeight()
                  .background(pillBg)
                  .cornerRadius(14.dp)
                  .padding(horizontal = 10.dp, vertical = 6.dp),
            ) {
              Column {
                Text(
                  text = activePhoto?.title ?: "Галерея",
                  maxLines = 1,
                  style = TextStyle(color = captionText, fontSize = 12.sp, fontWeight = FontWeight.Bold),
                )
                if (isTall && state.photos.isNotEmpty()) {
                  Text(
                    text = "${safeIndex + 1}/${state.photos.size} · ${state.interval.label}",
                    maxLines = 1,
                    style = TextStyle(color = captionText, fontSize = 10.sp),
                  )
                }
              }
            }
            Spacer(modifier = GlanceModifier.width(6.dp))
          } else {
            Spacer(modifier = GlanceModifier.defaultWeight())
          }

          // Prev & Next circular pills
          if (!isCompact) {
            Box(
              modifier =
                GlanceModifier
                  .size(32.dp)
                  .background(ColorProvider(Color(0xB3101514)))
                  .cornerRadius(16.dp)
                  .clickable(actionRunCallback<PhotoFrameStepAction>(actionParametersOf(PhotoFrameStepAction.KEY_DELTA to -1))),
              contentAlignment = Alignment.Center,
            ) {
              Text("‹", style = TextStyle(color = ColorProvider(Color.White), fontSize = 16.sp, fontWeight = FontWeight.Bold))
            }
            Spacer(modifier = GlanceModifier.width(4.dp))
          }
          Box(
            modifier =
              GlanceModifier
                .size(32.dp)
                .background(ColorProvider(Color(0xCC1F6B4E)))
                .cornerRadius(16.dp)
                .clickable(actionRunCallback<PhotoFrameStepAction>(actionParametersOf(PhotoFrameStepAction.KEY_DELTA to 1))),
            contentAlignment = Alignment.Center,
          ) {
            Text("›", style = TextStyle(color = ColorProvider(Color.White), fontSize = 16.sp, fontWeight = FontWeight.Bold))
          }
        }
      }
    }
  }
}
