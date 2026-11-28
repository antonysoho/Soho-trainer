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
import com.example.data.model.ScreensaverMood
import java.io.File
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin
import kotlin.random.Random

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
   * Generates a 24-frame calm, lifelike animation for the home-screen ViewFlipper widget (at 360ms/frame):
   *  - Frames 0..5 & 18..23 (~4.3s total): Calm IDLE breathing so the companion looks relaxed
   *  - Frames 6..17 (~4.3s): One randomly chosen emotion (WALK, JUMP, SPIN, PLAY, or SLEEP)
   *    instead of cycling every emotion back-to-back in a rigid order.
   * Uses RGB_565 (96x96 -> ~442KB total for all 24 frames) to stay safely under AppWidget Binder IPC limits.
   */
  fun renderPokemonAnimationFrames(
    pokemon: Gen1Pokemon,
    spriteBitmap: Bitmap?,
    habitat: HabitatTheme,
    isWild: Boolean = false,
    frameSizePx: Int = 96,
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

    val availableMoods =
      listOf(
        ScreensaverMood.WALK,
        ScreensaverMood.JUMP,
        ScreensaverMood.SPIN,
        ScreensaverMood.PLAY,
        ScreensaverMood.SLEEP,
      )
    val chosenMood = availableMoods[Random.nextInt(availableMoods.size)]
    val totalFrames = 24

    return (0 until totalFrames).map { f ->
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
        // Calm-but-alert wild encounter: two smooth hops across 24 frames
        val t = f / totalFrames.toFloat()
        val hop = abs(sin(t * 2f * PI)).toFloat()
        dy = -hop * s * 0.11f
        dx = sin(t * 2f * PI).toFloat() * s * 0.04f
        scaleY = 0.96f + hop * 0.08f
        scaleX = 1.04f - hop * 0.06f
        showSparkle = hop > 0.72f
      } else if (f in 6..17) {
        // Middle 12 frames (~4.3s): perform ONE randomly selected lifelike emotion smoothly
        val localT = (f - 6) / 11f
        when (chosenMood) {
          ScreensaverMood.WALK -> {
            dx = sin(localT * 2f * PI).toFloat() * s * 0.10f
            val step = abs(sin(localT * 4f * PI)).toFloat()
            dy = -step * s * 0.045f
            rotDeg = sin(localT * 4f * PI).toFloat() * 4f
          }
          ScreensaverMood.JUMP -> {
            // Smooth crouch -> leap -> soft landing
            val jumpWave = sin(localT * 2f * PI).toFloat()
            if (jumpWave >= 0f) {
              dy = -jumpWave * s * 0.15f
              scaleX = 1f - jumpWave * 0.07f
              scaleY = 1f + jumpWave * 0.08f
              showSparkle = jumpWave > 0.78f
            } else {
              dy = abs(jumpWave) * s * 0.04f
              scaleX = 1.08f
              scaleY = 0.91f
            }
          }
          ScreensaverMood.SPIN -> {
            // Graceful horizontal 360° axis turn (using signed cosine for foreshortening without vanishing)
            val cosTurn = cos(localT * 2f * PI).toFloat()
            scaleX = if (abs(cosTurn) < 0.20f) (if (cosTurn >= 0f) 0.20f else -0.20f) else cosTurn
            dy = -sin(localT * PI).toFloat() * s * 0.05f
            showSparkle = localT in 0.40f..0.60f
          }
          ScreensaverMood.PLAY -> {
            rotDeg = sin(localT * 3f * PI).toFloat() * 8f
            dy = -abs(sin(localT * 3f * PI)).toFloat() * s * 0.05f
            dx = sin(localT * 2f * PI).toFloat() * s * 0.045f
            showSparkle = f % 3 == 0
          }
          ScreensaverMood.SLEEP -> {
            val breath = sin(localT * 2f * PI).toFloat()
            dy = s * 0.05f
            scaleX = 1.04f + breath * 0.025f
            scaleY = 0.91f - breath * 0.025f
            showSleepZ = ((f - 6) / 3) % 3 + 1
          }
          ScreensaverMood.IDLE -> {
            val breath = sin(localT * 2f * PI).toFloat()
            dy = breath * s * 0.015f
            scaleY = 1f - breath * 0.018f
          }
        }
      } else {
        // Frames 0..5 & 18..23: Relaxed IDLE breathing pause matching in-app idle cadence
        val idleIndex = if (f < 6) f + 6 else f - 18
        val idleT = idleIndex / 12f
        val breath = sin(idleT * 2f * PI).toFloat()
        dy = breath * s * 0.015f
        scaleX = 1f + breath * 0.012f
        scaleY = 1f - breath * 0.018f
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
        canvas.drawCircle(s * 0.78f, s * 0.22f, s * 0.032f, accentPaint)
        canvas.drawCircle(s * 0.20f, s * 0.26f, s * 0.022f, accentPaint)
      }

      // Wild encounter pulsing corner indicator
      if (isWild) {
        val r = if ((f / 3) % 2 == 0) s * 0.075f else s * 0.05f
        canvas.drawCircle(s * 0.84f, s * 0.16f, r, accentPaint)
      }

      frame
    }
  }
}
