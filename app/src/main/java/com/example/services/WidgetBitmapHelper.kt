package com.example.services

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import com.example.R
import com.example.data.model.Gen1Pokemon
import com.example.data.model.HabitatTheme
import com.example.data.model.PhotoEntry
import com.example.data.model.PhotoSourceType
import java.io.File
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

object WidgetBitmapHelper {

  fun calculateWidgetMemoryCapBytes(context: Context): Long {
    val dm = context.resources.displayMetrics
    return (dm.widthPixels.toLong() * dm.heightPixels.toLong() * 6L) / 2L
  }

  fun decodePhotoEntryBitmap(
    context: Context,
    photo: PhotoEntry?,
    maxWidthDp: Int = 260,
    maxHeightDp: Int = 200,
    distinctImageCount: Int = 1,
  ): Bitmap? {
    if (photo == null) return null
    val density = context.resources.displayMetrics.density
    val reqW = (maxWidthDp * density).toInt().coerceIn(96, 900)
    val reqH = (maxHeightDp * density).toInt().coerceIn(96, 700)
    val capBytes = calculateWidgetMemoryCapBytes(context) / max(1, distinctImageCount)

    return when (photo.sourceType) {
      PhotoSourceType.BUNDLED -> {
        val resId =
          when (photo.drawableName) {
            "img_frame_alpine" -> R.drawable.img_frame_alpine
            "img_frame_botanical" -> R.drawable.img_frame_botanical
            "img_frame_cosmos" -> R.drawable.img_frame_cosmos
            else -> R.drawable.img_frame_alpine
          }
        decodeResourceDownsampled(context, resId, reqW, reqH, capBytes)
      }
      PhotoSourceType.LOCAL_GALLERY,
      PhotoSourceType.CLOUD_URL,
      PhotoSourceType.CLOUD_DOCUMENT -> {
        val path = photo.localPath ?: return null
        val file = File(path)
        if (!file.exists()) return null
        decodeFileDownsampled(file, reqW, reqH, capBytes)
      }
    }
  }

  fun decodeFileDownsampled(
    file: File,
    reqWidth: Int,
    reqHeight: Int,
    maxBytes: Long,
  ): Bitmap? {
    if (!file.exists()) return null
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(file.absolutePath, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

    var sampleSize = computeInSampleSize(bounds.outWidth, bounds.outHeight, reqWidth, reqHeight)
    while (
      (bounds.outWidth / sampleSize).toLong() * (bounds.outHeight / sampleSize).toLong() * 2L >
        maxBytes && sampleSize < 32
    ) {
      sampleSize *= 2
    }
    val opts =
      BitmapFactory.Options().apply {
        inSampleSize = sampleSize
        inPreferredConfig = Bitmap.Config.RGB_565
      }
    return runCatching { BitmapFactory.decodeFile(file.absolutePath, opts) }.getOrNull()
  }

  private fun decodeResourceDownsampled(
    context: Context,
    resId: Int,
    reqWidth: Int,
    reqHeight: Int,
    maxBytes: Long,
  ): Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeResource(context.resources, resId, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

    var sampleSize = computeInSampleSize(bounds.outWidth, bounds.outHeight, reqWidth, reqHeight)
    while (
      (bounds.outWidth / sampleSize).toLong() * (bounds.outHeight / sampleSize).toLong() * 2L >
        maxBytes && sampleSize < 32
    ) {
      sampleSize *= 2
    }
    val opts =
      BitmapFactory.Options().apply {
        inSampleSize = sampleSize
        inPreferredConfig = Bitmap.Config.RGB_565
      }
    return runCatching { BitmapFactory.decodeResource(context.resources, resId, opts) }.getOrNull()
  }

  private fun computeInSampleSize(
    rawWidth: Int,
    rawHeight: Int,
    reqWidth: Int,
    reqHeight: Int,
  ): Int {
    var inSampleSize = 1
    if (rawHeight > reqHeight || rawWidth > reqWidth) {
      val halfHeight = rawHeight / 2
      val halfWidth = rawWidth / 2
      while (halfHeight / inSampleSize >= reqHeight && halfWidth / inSampleSize >= reqWidth) {
        inSampleSize *= 2
      }
    }
    return max(1, inSampleSize)
  }

  /**
   * Nothing OS signature segmented dot-matrix ring gauge for Battery and Health Connect widgets.
   */
  fun renderDotMatrixRingBitmap(
    sizePx: Int = 144,
    progress: Float,
    inactiveDotColor: Int = 0xFF2D2F36.toInt(),
    activeDotColor: Int = 0xFFF3F3F1.toInt(),
    headDotColor: Int = 0xFFD71921.toInt(),
    centerText: String,
    textColor: Int = 0xFFF3F3F1.toInt(),
  ): Bitmap {
    val s = sizePx.coerceIn(72, 240)
    val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    val cx = s / 2f
    val cy = s / 2f
    val radius = s * 0.40f
    val dotCount = 24
    val dotR = s * 0.042f
    val activeDots = (progress.coerceIn(0f, 1f) * dotCount).toInt()

    val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    for (i in 0 until dotCount) {
      val angleRad = Math.toRadians((-90.0 + (360.0 / dotCount) * i))
      val dx = cx + (cos(angleRad) * radius).toFloat()
      val dy = cy + (sin(angleRad) * radius).toFloat()
      dotPaint.color =
        when {
          activeDots > 0 && i == activeDots - 1 -> headDotColor
          i < activeDots -> activeDotColor
          else -> inactiveDotColor
        }
      canvas.drawCircle(dx, dy, dotR, dotPaint)
    }

    val textPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = textColor
        textAlign = Paint.Align.CENTER
        textSize = s * 0.22f
        isFakeBoldText = true
      }
    val yPos = cy - (textPaint.descent() + textPaint.ascent()) / 2f
    canvas.drawText(centerText, cx, yPos, textPaint)
    return bmp
  }

  /**
   * Nothing OS signature 10x10 dot-matrix progress grid (for Day/Year/Goal Progress widget).
   */
  fun renderDotMatrixGridBitmap(
    widthPx: Int = 220,
    heightPx: Int = 140,
    percent: Float,
  ): Bitmap {
    val w = widthPx.coerceIn(100, 340)
    val h = heightPx.coerceIn(72, 220)
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    val cols = 12
    val rows = 6
    val totalDots = cols * rows
    val filledCount = ((percent.coerceIn(0f, 1f)) * totalDots).toInt()

    val padX = w * 0.06f
    val padY = h * 0.10f
    val cellW = (w - 2 * padX) / cols
    val cellH = (h - 2 * padY) / rows
    val dotR = (minOf(cellW, cellH) * 0.30f).coerceAtLeast(2.5f)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    var idx = 0
    for (r in 0 until rows) {
      for (c in 0 until cols) {
        val cx = padX + c * cellW + cellW / 2f
        val cy = padY + r * cellH + cellH / 2f
        paint.color =
          when {
            idx == filledCount && filledCount < totalDots -> 0xFFD71921.toInt()
            idx < filledCount -> 0xFFF3F3F1.toInt()
            else -> 0xFF2B2D33.toInt()
          }
        canvas.drawCircle(cx, cy, dotR, paint)
        idx++
      }
    }
    return bmp
  }

  /**
   * Renders a Nothing OS habitat scene containing either the real cached PokeAPI sprite
   * or a crisp pixel-dot fallback sprite if offline.
   */
  fun renderPokemonSceneBitmap(
    pokemon: Gen1Pokemon,
    spriteBitmap: Bitmap?,
    habitat: HabitatTheme?,
    sizePx: Int = 220,
    isWild: Boolean = false,
  ): Bitmap {
    val s = sizePx.coerceIn(96, 360)
    val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)

    if (habitat != null) {
      val bgPaint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
          shader =
            LinearGradient(
              0f,
              0f,
              0f,
              s.toFloat(),
              habitat.bgTopHex.toInt(),
              habitat.bgBottomHex.toInt(),
              Shader.TileMode.CLAMP,
            )
        }
      canvas.drawRoundRect(RectF(0f, 0f, s.toFloat(), s.toFloat()), s * 0.16f, s * 0.16f, bgPaint)

      // Subtle Nothing dot-matrix backdrop grid
      val gridDotPaint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
          color = if (habitat == HabitatTheme.NOTHING_PAPER) 0x22111214 else 0x1EFFFFFF
        }
      val step = s / 10f
      var y = step
      while (y < s - step * 0.5f) {
        var x = step
        while (x < s - step * 0.5f) {
          canvas.drawCircle(x, y, s * 0.008f, gridDotPaint)
          x += step
        }
        y += step
      }
    }

    // Subtle platform ring
    val ringPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = if (isWild) 0x55D71921 else 0x33FFFFFF
        style = Paint.Style.STROKE
        strokeWidth = s * 0.02f
      }
    canvas.drawOval(RectF(s * 0.22f, s * 0.72f, s * 0.78f, s * 0.86f), ringPaint)

    if (spriteBitmap != null) {
      // Nearest-neighbor crisp pixel art scaling!
      val pixelPaint = Paint().apply { isFilterBitmap = false }
      val margin = (s * 0.08f).toInt()
      val dest = Rect(margin, margin, s - margin, s - margin)
      canvas.drawBitmap(spriteBitmap, null, dest, pixelPaint)
    } else {
      // Deterministic crisp 8x8 pixel-art emblem fallback when sprite isn't downloaded yet
      val typeRgb = pokemon.type.colorHex.toInt()
      val pxPaint = Paint().apply { color = typeRgb }
      val darkPaint = Paint().apply { color = 0xFF111214.toInt() }
      val cell = s * 0.065f
      val startX = s * 0.24f
      val startY = s * 0.22f
      val seed = pokemon.dexNumber * 73 + 17
      for (row in 0 until 8) {
        for (col in 0 until 4) {
          val filled = ((seed shr ((row * 4 + col) % 24)) and 1) == 1 || (row in 2..5 && col in 1..3)
          if (filled) {
            val l = startX + col * cell
            val r = startX + (7 - col) * cell
            val t = startY + row * cell
            canvas.drawRect(l, t, l + cell - 1f, t + cell - 1f, pxPaint)
            canvas.drawRect(r, t, r + cell - 1f, t + cell - 1f, pxPaint)
          }
        }
      }
      // Pixel eyes
      canvas.drawRect(startX + 2 * cell, startY + 3 * cell, startX + 3 * cell, startY + 4 * cell, darkPaint)
      canvas.drawRect(startX + 5 * cell, startY + 3 * cell, startX + 6 * cell, startY + 4 * cell, darkPaint)
    }

    // Wild indicator crimson pulse dot in corner
    if (isWild) {
      val redDot = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFD71921.toInt() }
      canvas.drawCircle(s * 0.85f, s * 0.15f, s * 0.06f, redDot)
    }

    return bmp
  }
}
