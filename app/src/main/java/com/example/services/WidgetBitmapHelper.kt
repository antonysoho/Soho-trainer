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

  /**
   * Generates a 20-frame organic life-cycle animation for the home-screen ViewFlipper widget:
   *  - Frames 0..3:   Walking / moving across the habitat
   *  - Frames 4..7:   Jumping / hopping with squash & stretch
   *  - Frames 8..13:  Smooth 360-degree spin around its vertical axis
   *  - Frames 14..16: Playful sway & sparkle
   *  - Frames 17..19: Resting / sleeping with rising Zzz
   * Uses RGB_565 (104x104 -> ~430KB total for all 20 frames) to stay well within AppWidget IPC limits.
   */
  fun renderPokemonAnimationFrames(
    pokemon: Gen1Pokemon,
    spriteBitmap: Bitmap?,
    habitat: HabitatTheme,
    isWild: Boolean = false,
    frameSizePx: Int = 104,
  ): List<Bitmap> {
    val s = frameSizePx.coerceIn(72, 128)
    val baseSprite =
      spriteBitmap ?: renderPokemonSceneBitmap(
        pokemon = pokemon,
        spriteBitmap = null,
        habitat = null,
        sizePx = 96,
        isWild = false,
      )

    // Pre-render the static habitat backdrop once so per-frame drawing is instant
    val backdrop = Bitmap.createBitmap(s, s, Bitmap.Config.RGB_565)
    run {
      val c = Canvas(backdrop)
      c.drawColor(0xFF0E0F11.toInt())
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
      c.drawRoundRect(RectF(0f, 0f, s.toFloat(), s.toFloat()), s * 0.18f, s * 0.18f, bgPaint)

      val dotPaint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
          color = if (habitat == HabitatTheme.NOTHING_PAPER) 0x22111214 else 0x1EFFFFFF
        }
      val step = s / 8f
      var y = step
      while (y < s - step * 0.5f) {
        var x = step
        while (x < s - step * 0.5f) {
          c.drawCircle(x, y, s * 0.012f, dotPaint)
          x += step
        }
        y += step
      }
    }

    val pixelPaint = Paint().apply { isFilterBitmap = false }
    val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    val zPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = if (habitat == HabitatTheme.NOTHING_PAPER) 0xFF111214.toInt() else 0xFFF3F3F1.toInt()
        textSize = s * 0.15f
        isFakeBoldText = true
      }
    val accentPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFD71921.toInt()
      }

    return (0 until 20).map { f ->
      val frame = backdrop.copy(Bitmap.Config.RGB_565, true)
      val canvas = Canvas(frame)

      var dx = 0f
      var dy = 0f
      var scaleX = 1f
      var scaleY = 1f
      var rotDeg = 0f
      var showSleepZ = 0
      var showSparkle = false

      if (isWild) {
        // Excited wild encounter hop & pulse
        val phase = f % 4
        dy = when (phase) {
          0 -> 0f
          1 -> -s * 0.10f
          2 -> -s * 0.04f
          else -> s * 0.02f
        }
        scaleX = if (phase == 3) 1.08f else if (phase == 1) 0.94f else 1f
        scaleY = if (phase == 3) 0.92f else if (phase == 1) 1.06f else 1f
        dx = sin(f * 0.8) .toFloat() * s * 0.05f
      } else {
        when (f) {
          // 0..3: Walk / Patrol
          0 -> { dx = -s * 0.09f; dy = 0f }
          1 -> { dx = -s * 0.03f; dy = -s * 0.05f; rotDeg = -4f }
          2 -> { dx = s * 0.07f; dy = 0f; rotDeg = 3f }
          3 -> { dx = s * 0.03f; dy = -s * 0.04f; rotDeg = -2f }
          // 4..7: Squat -> High Jump -> Land
          4 -> { dy = s * 0.05f; scaleX = 1.12f; scaleY = 0.86f }
          5 -> { dy = -s * 0.16f; scaleX = 0.92f; scaleY = 1.08f; showSparkle = true }
          6 -> { dy = -s * 0.11f; scaleX = 0.96f; scaleY = 1.04f }
          7 -> { dy = s * 0.04f; scaleX = 1.10f; scaleY = 0.88f }
          // 8..13: Organic 360° spin around vertical axis
          8 -> { scaleX = 0.72f; dy = -s * 0.04f }
          9 -> { scaleX = 0.24f; dy = -s * 0.06f }
          10 -> { scaleX = -0.68f; dy = -s * 0.06f }
          11 -> { scaleX = -1.0f; dy = -s * 0.04f; showSparkle = true }
          12 -> { scaleX = -0.32f; dy = -s * 0.05f }
          13 -> { scaleX = 0.65f; dy = -s * 0.02f }
          // 14..16: Playful sway & dance
          14 -> { rotDeg = -9f; dx = -s * 0.04f; showSparkle = true }
          15 -> { rotDeg = 9f; dx = s * 0.04f; dy = -s * 0.04f }
          16 -> { rotDeg = -5f; showSparkle = true }
          // 17..19: Rest / Sleep with rising Zzz
          17 -> { dy = s * 0.06f; scaleX = 1.05f; scaleY = 0.90f; showSleepZ = 1 }
          18 -> { dy = s * 0.07f; scaleX = 1.07f; scaleY = 0.87f; showSleepZ = 2 }
          else -> { dy = s * 0.05f; scaleX = 1.03f; scaleY = 0.92f; showSleepZ = 3 }
        }
      }

      // Ground shadow under Pokemon (shrinks when jumping)
      val shadowFactor = (1f + dy / (s * 0.35f)).coerceIn(0.55f, 1.15f)
      shadowPaint.color = if (isWild) 0x55D71921 else 0x44000000
      val shCx = s / 2f + dx
      val shCy = s * 0.82f
      canvas.drawOval(
        RectF(
          shCx - s * 0.24f * shadowFactor,
          shCy - s * 0.05f * shadowFactor,
          shCx + s * 0.24f * shadowFactor,
          shCy + s * 0.05f * shadowFactor,
        ),
        shadowPaint,
      )

      // Draw transformed Pokemon sprite
      canvas.save()
      val cx = s / 2f + dx
      val cy = s * 0.50f + dy
      canvas.translate(cx, cy)
      canvas.rotate(rotDeg)
      canvas.scale(scaleX, scaleY)
      val halfBox = s * 0.38f
      val dest = RectF(-halfBox, -halfBox, halfBox, halfBox)
      canvas.drawBitmap(baseSprite, null, dest, pixelPaint)
      canvas.restore()

      // Sleep Zzz indicator
      if (showSleepZ > 0) {
        val zText = when (showSleepZ) {
          1 -> "z"
          2 -> "zZ"
          else -> "Zzz"
        }
        canvas.drawText(zText, s * 0.64f, s * (0.28f - showSleepZ * 0.03f), zPaint)
      }

      // Playful crimson dot sparkle
      if (showSparkle) {
        canvas.drawCircle(s * 0.78f, s * 0.22f, s * 0.035f, accentPaint)
        canvas.drawCircle(s * 0.20f, s * 0.26f, s * 0.025f, accentPaint)
      }

      // Wild encounter pulsing corner indicator
      if (isWild) {
        val r = if (f % 2 == 0) s * 0.075f else s * 0.05f
        canvas.drawCircle(s * 0.84f, s * 0.16f, r, accentPaint)
      }

      frame
    }
  }
}
