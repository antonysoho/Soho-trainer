package com.example.services

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import com.example.R
import com.example.data.model.BallType
import com.example.data.model.CreatureSpecies
import com.example.data.model.ElementType
import com.example.data.model.HabitatTheme
import com.example.data.model.PhotoEntry
import com.example.data.model.PhotoSourceType
import java.io.File
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

object WidgetBitmapHelper {

  fun calculateWidgetMemoryCapBytes(context: Context): Long {
    val dm = context.resources.displayMetrics
    // Android AppWidget RemoteViews transaction memory cap is 6 * screenW * screenH * 1.5 conservatively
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
   * Renders a crisp Material You progress ring bitmap for Battery or Steps widgets.
   */
  fun renderProgressRingBitmap(
    sizePx: Int = 144,
    progress: Float,
    trackColor: Int,
    progressColor: Int,
    centerText: String,
    textColor: Int,
    strokeRatio: Float = 0.14f,
  ): Bitmap {
    val safeSize = sizePx.coerceIn(64, 240)
    val bmp = Bitmap.createBitmap(safeSize, safeSize, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    val stroke = safeSize * strokeRatio
    val pad = stroke * 0.75f
    val rect = RectF(pad, pad, safeSize - pad, safeSize - pad)

    val trackPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = stroke
        color = trackColor
        strokeCap = Paint.Cap.ROUND
      }
    canvas.drawArc(rect, 0f, 360f, false, trackPaint)

    val arcPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = stroke
        color = progressColor
        strokeCap = Paint.Cap.ROUND
      }
    val sweep = (progress.coerceIn(0f, 1f) * 360f)
    canvas.drawArc(rect, -90f, sweep, false, arcPaint)

    val textPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = textColor
        textAlign = Paint.Align.CENTER
        textSize = safeSize * 0.24f
        isFakeBoldText = true
      }
    val yPos = safeSize / 2f - (textPaint.descent() + textPaint.ascent()) / 2f
    canvas.drawText(centerText, safeSize / 2f, yPos, textPaint)
    return bmp
  }

  /**
   * Renders a rich stylized Pokeball / Greatball / Ultraball bitmap.
   */
  fun renderPokeballBitmap(ballType: BallType, sizePx: Int = 96): Bitmap {
    val s = sizePx.coerceIn(48, 180)
    val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    val cx = s / 2f
    val cy = s / 2f
    val r = s * 0.43f

    val topColor =
      when (ballType) {
        BallType.POKEBALL -> 0xFFEF5350.toInt()
        BallType.GREATBALL -> 0xFF2979FF.toInt()
        BallType.ULTRABALL -> 0xFF263238.toInt()
      }

    val topPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = topColor }
    val bottomPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFF5F7FA.toInt() }
    val oval = RectF(cx - r, cy - r, cx + r, cy + r)
    canvas.drawArc(oval, 180f, 180f, true, topPaint)
    canvas.drawArc(oval, 0f, 180f, true, bottomPaint)

    if (ballType == BallType.GREATBALL) {
      val stripePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFF5252.toInt() }
      canvas.drawCircle(cx - r * 0.46f, cy - r * 0.45f, r * 0.18f, stripePaint)
      canvas.drawCircle(cx + r * 0.46f, cy - r * 0.45f, r * 0.18f, stripePaint)
    } else if (ballType == BallType.ULTRABALL) {
      val goldPaint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
          color = 0xFFFFCA28.toInt()
          style = Paint.Style.STROKE
          strokeWidth = r * 0.18f
        }
      canvas.drawArc(RectF(cx - r * 0.6f, cy - r * 0.8f, cx + r * 0.6f, cy + r * 0.1f), 205f, 130f, false, goldPaint)
    }

    val bandPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF1A1F24.toInt()
        style = Paint.Style.STROKE
        strokeWidth = s * 0.08f
      }
    canvas.drawCircle(cx, cy, r, bandPaint.apply { strokeWidth = s * 0.06f })
    canvas.drawLine(cx - r, cy, cx + r, cy, bandPaint.apply { strokeWidth = s * 0.09f })

    val buttonOuter = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF1A1F24.toInt() }
    val buttonInner = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFFFFFF.toInt() }
    canvas.drawCircle(cx, cy, r * 0.30f, buttonOuter)
    canvas.drawCircle(cx, cy, r * 0.18f, buttonInner)
    return bmp
  }

  /**
   * Renders a charming Material You stylized creature sprite inside a Habitat Scene or Transparent Badge.
   */
  fun renderCreatureArtwork(
    species: CreatureSpecies,
    habitat: HabitatTheme?,
    sizePx: Int = 240,
    isWildEncounter: Boolean = false,
  ): Bitmap {
    val s = sizePx.coerceIn(96, 360)
    val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)

    // 1. Optional habitat backdrop for Screensaver / Encounter stage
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

      // Subtle stars / ambient bokeh circles
      val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x26FFFFFF }
      canvas.drawCircle(s * 0.20f, s * 0.22f, s * 0.04f, glowPaint)
      canvas.drawCircle(s * 0.80f, s * 0.18f, s * 0.025f, glowPaint)
      canvas.drawCircle(s * 0.75f, s * 0.34f, s * 0.018f, glowPaint)

      // Cozy horizon hill
      val hillPaint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
          color =
            if (isWildEncounter) 0x33FFFFFF else 0x22A8F2CD
        }
      canvas.drawOval(RectF(-s * 0.1f, s * 0.70f, s * 1.1f, s * 1.15f), hillPaint)
    }

    val cx = s * 0.5f
    val cy = s * 0.56f
    val bodyR = s * 0.25f

    // 2. Elemental aura behind creature
    val elementRgb = species.element.colorHex.toInt()
    val auraPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = (elementRgb and 0x00FFFFFF) or 0x38000000
      }
    canvas.drawCircle(cx, cy, bodyR * 1.38f, auraPaint)

    // Ground shadow
    val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x3A000000 }
    canvas.drawOval(RectF(cx - bodyR * 0.8f, cy + bodyR * 0.85f, cx + bodyR * 0.8f, cy + bodyR * 1.05f), shadowPaint)

    val primaryColor =
      when (species.element) {
        ElementType.ELECTRIC -> 0xFFFFD54F.toInt()
        ElementType.FIRE -> 0xFFFF7043.toInt()
        ElementType.WATER -> 0xFF4FC3F7.toInt()
        ElementType.GRASS -> 0xFF81C784.toInt()
        ElementType.PSYCHIC -> 0xFFCE93D8.toInt()
        ElementType.COSMIC -> 0xFF7986CB.toInt()
      }
    val secondaryColor =
      when (species.element) {
        ElementType.ELECTRIC -> 0xFFFFF8E1.toInt()
        ElementType.FIRE -> 0xFFFFE082.toInt()
        ElementType.WATER -> 0xFFE1F5FE.toInt()
        ElementType.GRASS -> 0xFFE8F5E9.toInt()
        ElementType.PSYCHIC -> 0xFFF3E5F5.toInt()
        ElementType.COSMIC -> 0xFF283593.toInt()
      }

    val primaryPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = primaryColor }
    val secondaryPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = secondaryColor }
    val outlinePaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF15191E.toInt()
        style = Paint.Style.STROKE
        strokeWidth = s * 0.022f
        strokeJoin = Paint.Join.ROUND
      }

    // 3. Species-specific ears / wings / tail silhouettes
    when (species.dexNumber % 4) {
      1 -> {
        // Pointed electric / fox ears
        val leftEar =
          Path().apply {
            moveTo(cx - bodyR * 0.72f, cy - bodyR * 0.45f)
            lineTo(cx - bodyR * 1.05f, cy - bodyR * 1.40f)
            lineTo(cx - bodyR * 0.25f, cy - bodyR * 0.85f)
            close()
          }
        val rightEar =
          Path().apply {
            moveTo(cx + bodyR * 0.72f, cy - bodyR * 0.45f)
            lineTo(cx + bodyR * 1.05f, cy - bodyR * 1.40f)
            lineTo(cx + bodyR * 0.25f, cy - bodyR * 0.85f)
            close()
          }
        canvas.drawPath(leftEar, primaryPaint)
        canvas.drawPath(rightEar, primaryPaint)
        canvas.drawPath(leftEar, outlinePaint)
        canvas.drawPath(rightEar, outlinePaint)
      }
      2 -> {
        // Flame / crystal crest + fluffy tail
        val crest =
          Path().apply {
            moveTo(cx - bodyR * 0.35f, cy - bodyR * 0.82f)
            lineTo(cx, cy - bodyR * 1.48f)
            lineTo(cx + bodyR * 0.35f, cy - bodyR * 0.82f)
            close()
          }
        canvas.drawCircle(cx + bodyR * 0.92f, cy + bodyR * 0.25f, bodyR * 0.42f, secondaryPaint)
        canvas.drawPath(crest, secondaryPaint)
        canvas.drawPath(crest, outlinePaint)
      }
      3 -> {
        // Aquatic / Owl rounded fins or wings
        val leftWing =
          RectF(cx - bodyR * 1.38f, cy - bodyR * 0.45f, cx - bodyR * 0.55f, cy + bodyR * 0.45f)
        val rightWing =
          RectF(cx + bodyR * 0.55f, cy - bodyR * 0.45f, cx + bodyR * 1.38f, cy + bodyR * 0.45f)
        canvas.drawOval(leftWing, secondaryPaint)
        canvas.drawOval(rightWing, secondaryPaint)
        canvas.drawOval(leftWing, outlinePaint)
        canvas.drawOval(rightWing, outlinePaint)
      }
      else -> {
        // Sprout leaf / Cosmic halo horns
        val stemPaint =
          Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF2E7D32.toInt()
            style = Paint.Style.STROKE
            strokeWidth = s * 0.028f
            strokeCap = Paint.Cap.ROUND
          }
        canvas.drawLine(cx, cy - bodyR * 0.95f, cx + bodyR * 0.12f, cy - bodyR * 1.38f, stemPaint)
        val leafRect = RectF(cx + bodyR * 0.06f, cy - bodyR * 1.56f, cx + bodyR * 0.72f, cy - bodyR * 1.15f)
        canvas.drawOval(leafRect, secondaryPaint)
        canvas.drawOval(leafRect, outlinePaint)
      }
    }

    // 4. Main expressive rounded body
    val bodyOval = RectF(cx - bodyR, cy - bodyR * 0.92f, cx + bodyR, cy + bodyR * 0.92f)
    canvas.drawOval(bodyOval, primaryPaint)
    canvas.drawOval(bodyOval, outlinePaint)

    // Belly patch
    val bellyOval = RectF(cx - bodyR * 0.56f, cy + bodyR * 0.04f, cx + bodyR * 0.56f, cy + bodyR * 0.78f)
    canvas.drawOval(bellyOval, secondaryPaint)

    // Rosy / Elemental cheeks
    val cheekPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = elementRgb }
    canvas.drawCircle(cx - bodyR * 0.55f, cy + bodyR * 0.05f, bodyR * 0.16f, cheekPaint)
    canvas.drawCircle(cx + bodyR * 0.55f, cy + bodyR * 0.05f, bodyR * 0.16f, cheekPaint)

    // 5. Big lively eyes with specular highlight
    val eyePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF14181F.toInt() }
    val shinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFFFFFF.toInt() }
    val eyeOffsetX = bodyR * 0.36f
    val eyeY = cy - bodyR * 0.18f
    val eyeR = bodyR * 0.17f
    canvas.drawCircle(cx - eyeOffsetX, eyeY, eyeR, eyePaint)
    canvas.drawCircle(cx + eyeOffsetX, eyeY, eyeR, eyePaint)
    canvas.drawCircle(cx - eyeOffsetX - eyeR * 0.25f, eyeY - eyeR * 0.28f, eyeR * 0.36f, shinePaint)
    canvas.drawCircle(cx + eyeOffsetX - eyeR * 0.25f, eyeY - eyeR * 0.28f, eyeR * 0.36f, shinePaint)

    // Forehead gem for Psychic / Cosmic / Legendary
    if (species.element == ElementType.PSYCHIC || species.element == ElementType.COSMIC) {
      val gemPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF00E5FF.toInt() }
      canvas.drawCircle(cx, cy - bodyR * 0.55f, bodyR * 0.12f, gemPaint)
      canvas.drawCircle(cx, cy - bodyR * 0.55f, bodyR * 0.12f, outlinePaint)
    }

    // Friendly smile
    val smilePaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF14181F.toInt()
        style = Paint.Style.STROKE
        strokeWidth = s * 0.02f
        strokeCap = Paint.Cap.ROUND
      }
    canvas.drawArc(
      RectF(cx - bodyR * 0.18f, cy - bodyR * 0.10f, cx + bodyR * 0.18f, cy + bodyR * 0.12f),
      15f,
      150f,
      false,
      smilePaint,
    )

    // Rarity stars sparkle for Epic/Legendary
    if (species.rarity.stars >= 3) {
      val starPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFFD54F.toInt() }
      for (i in 0 until min(4, species.rarity.stars)) {
        val angle = (i * 1.3f) - 0.6f
        val sx = cx + cos(angle) * bodyR * 1.18f
        val sy = cy - bodyR * 0.55f + sin(angle) * bodyR * 0.6f
        canvas.drawCircle(sx, sy, s * 0.02f, starPaint)
      }
    }

    return bmp
  }
}
