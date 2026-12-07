package com.example.services

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import com.example.data.model.DayTimePhase
import com.example.data.model.Gen1Pokemon
import com.example.data.model.HabitatTheme
import com.example.data.model.PokemonAura
import com.example.data.model.PokemonConditionSnapshot
import com.example.data.model.PokemonHat
import com.example.data.model.ScreensaverMood
import com.example.data.model.WeatherCondition
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

object WidgetBitmapHelper {

  /**
   * High-contrast pixel fallback only used in rare offline-before-first-cache situations.
   */
  fun renderFallbackSpriteBitmap(pokemon: Gen1Pokemon, sizePx: Int = 128): Bitmap {
    val s = sizePx.coerceIn(64, 192)
    val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    val typeRgb = pokemon.type.colorHex.toInt()
    val pxPaint = Paint().apply { color = typeRgb; isAntiAlias = false }
    val darkPaint = Paint().apply { color = 0xFF111214.toInt(); isAntiAlias = false }
    val cell = s * 0.095f
    val startX = s * 0.12f
    val startY = s * 0.12f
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
    canvas.drawRect(startX + 2 * cell, startY + 3 * cell, startX + 3 * cell, startY + 4 * cell, darkPaint)
    canvas.drawRect(startX + 5 * cell, startY + 3 * cell, startX + 6 * cell, startY + 4 * cell, darkPaint)
    return bmp
  }

  /**
   * Renders the razor-sharp 220x220 RGB_565 static circular backdrop + radial spotlight +
   * time sky + outer battery progress ring once (~95 KB total), eliminating blurred edges!
   */
  fun renderStaticBackdropAndRing(
    habitat: HabitatTheme,
    condition: PokemonConditionSnapshot,
    isWild: Boolean,
    sizePx: Int = 220,
  ): Bitmap {
    val s = sizePx.coerceIn(160, 256)
    val radius = s / 2f
    val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.RGB_565)
    val c = Canvas(bmp)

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
    c.drawRect(0f, 0f, s.toFloat(), s.toFloat(), bgPaint)

    val spotlightPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader =
          RadialGradient(
            radius,
            s * 0.52f,
            s * 0.43f,
            intArrayOf(habitat.centerGlowHex.toInt(), 0x00000000),
            floatArrayOf(0f, 1f),
            Shader.TileMode.CLAMP,
          )
      }
    c.drawCircle(radius, s * 0.52f, s * 0.43f, spotlightPaint)

    val tintColor =
      when (condition.timePhase) {
        DayTimePhase.NIGHT -> 0x58070B22
        DayTimePhase.MORNING -> 0x16FFAA55
        DayTimePhase.EVENING -> 0x242A1748
        DayTimePhase.DAY -> 0x00000000
      }
    if (tintColor != 0) {
      c.drawColor(tintColor)
    }

    val isLightTheme = habitat.isLight && !condition.isNightSleep
    val dotPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = if (isLightTheme) 0x20111214 else 0x1EFFFFFF
      }
    val step = s / 8f
    var y = step
    while (y < s - step * 0.4f) {
      var x = step
      while (x < s - step * 0.4f) {
        c.drawCircle(x, y, s * 0.011f, dotPaint)
        x += step
      }
      y += step
    }

    if (condition.timePhase == DayTimePhase.NIGHT) {
      val starPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xDDFEF08A.toInt() }
      c.drawCircle(s * 0.72f, s * 0.21f, s * 0.014f, starPaint)
      c.drawCircle(s * 0.58f, s * 0.16f, s * 0.011f, starPaint)
      c.drawCircle(s * 0.34f, s * 0.24f, s * 0.012f, starPaint)

      val moonPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xEEFDE68A.toInt() }
      c.drawCircle(s * 0.22f, s * 0.22f, s * 0.062f, moonPaint)
      val cutPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF0A0D1E.toInt() }
      c.drawCircle(s * 0.248f, s * 0.205f, s * 0.054f, cutPaint)
    } else if (condition.weather.condition == WeatherCondition.CLEAR) {
      val sunPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x77FBBF24.toInt() }
      c.drawCircle(s * 0.20f, s * 0.20f, s * 0.078f, sunPaint)
    }

    drawBatteryProgressRing(
      canvas = c,
      size = s.toFloat(),
      batteryPercent = condition.batteryPercent,
      isCharging = condition.isCharging,
      isWild = isWild,
      evolutionReady = condition.evolutionReadyCount > 0,
      isLightTheme = isLightTheme,
    )

    return bmp
  }

  /**
   * Renders 14 high-resolution transparent ARGB_8888 foreground frames (116x116 -> ~736 KB total),
   * featuring Scale2x crisp Pokémon sprites, individualized per-species pixel hats, auras, and animations.
   */
  fun renderCircularPokemonFrames(
    pokemon: Gen1Pokemon,
    spriteBitmap: Bitmap?,
    habitat: HabitatTheme,
    condition: PokemonConditionSnapshot,
    aura: PokemonAura = PokemonAura.NONE,
    hat: PokemonHat = PokemonHat.NONE,
    isWild: Boolean = false,
    frameSizePx: Int = 116,
  ): List<Bitmap> {
    val s = frameSizePx.coerceIn(96, 128)
    val radius = s / 2f
    val baseSprite = spriteBitmap ?: renderFallbackSpriteBitmap(pokemon, 128)

    val pixelPaint = Paint().apply { isFilterBitmap = false; isAntiAlias = false }
    val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    val contrastTextColor =
      if (habitat.isLight && !condition.isNightSleep) 0xFF111214.toInt() else 0xFFF3F3F1.toInt()
    val zPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFFDE68A.toInt()
        textSize = s * 0.14f
        isFakeBoldText = true
      }
    val heartPaint = Paint().apply { color = 0xFFFF3B5C.toInt(); isAntiAlias = false }
    val tearPaint = Paint().apply { color = 0xFF38BDF8.toInt(); isAntiAlias = false }
    val rainPaint = Paint().apply {
      color = 0xCC60A5FA.toInt()
      strokeWidth = (s * 0.018f).coerceAtLeast(1.8f)
    }
    val snowPaint = Paint().apply { color = 0xEEF8FAFC.toInt(); isAntiAlias = false }
    val frostPaint = Paint().apply { color = 0xBB7DD3FC.toInt(); isAntiAlias = false }
    val boltPaint = Paint().apply { color = 0xFFFACC15.toInt(); isAntiAlias = false }
    val musicPaint1 = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = 0xFF22D3EE.toInt()
      textSize = s * 0.16f
      isFakeBoldText = true
    }
    val musicPaint2 = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = 0xFFF472B6.toInt()
      textSize = s * 0.145f
      isFakeBoldText = true
    }
    val sleepEyePaint = Paint().apply {
      color = contrastTextColor
      style = Paint.Style.STROKE
      strokeWidth = (s * 0.022f).coerceAtLeast(2f)
    }
    val accentPaint = Paint().apply { color = 0xFFD71921.toInt(); isAntiAlias = false }

    val chosenMood =
      condition.candidateMoods.let { list ->
        if (list.isEmpty()) ScreensaverMood.WALK else list[Random.nextInt(list.size)]
      }
    val totalFrames = 14

    return (0 until totalFrames).map { f ->
      val t = f / totalFrames.toFloat()
      val frame = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
      val canvas = Canvas(frame)

      var dx = 0f
      var dy = 0f
      var scaleX = 1f
      var scaleY = 1f
      var rotDeg = 0f
      var showSleepZ = 0
      var showHearts = 0
      var showTears = 0
      var showBolt = false
      var showNotes = false
      var showShiverLines = false
      var showSparkle = false

      when {
        isWild -> {
          val hop = abs(sin(t * 2f * PI)).toFloat()
          dy = -hop * s * 0.09f
          dx = sin(t * 2f * PI).toFloat() * s * 0.045f
          scaleY = 0.96f + hop * 0.08f
          scaleX = 1.04f - hop * 0.06f
          showSparkle = hop > 0.68f
        }
        condition.isTapReactionActive -> {
          val hop = abs(sin(t * 3f * PI)).toFloat()
          dy = -hop * s * 0.11f
          rotDeg = sin(t * 3f * PI).toFloat() * 7.5f
          scaleX = 1.05f - hop * 0.05f
          scaleY = 0.97f + hop * 0.08f
          showHearts = (f % 2) + 1
          showSparkle = true
        }
        condition.lowBatteryCry -> {
          val intensity = if (condition.batteryPercent <= 15) 1.35f else 1f
          dx = sin(t * 6f * PI).toFloat() * s * 0.018f * intensity
          dy = s * 0.045f + abs(sin(t * 2f * PI)).toFloat() * s * 0.014f
          scaleX = 1.05f
          scaleY = 0.90f
          rotDeg = sin(t * 2f * PI).toFloat() * 3.5f
          showTears = 2
        }
        condition.isMusicPlaying -> {
          val beat = abs(sin(t * 4f * PI)).toFloat()
          val sway = sin(t * 2f * PI).toFloat()
          dx = sway * s * 0.06f
          dy = -beat * s * 0.08f
          rotDeg = sway * 8.5f
          scaleX = 1.03f - beat * 0.05f
          scaleY = 0.97f + beat * 0.06f
          showNotes = true
        }
        condition.isNightSleep -> {
          val breath = sin(t * 2f * PI).toFloat()
          dy = s * 0.05f
          scaleX = 1.04f + breath * 0.025f
          scaleY = 0.91f - breath * 0.025f
          showSleepZ = (f / 3) % 3 + 1
        }
        condition.isColdWeather && (chosenMood == ScreensaverMood.SHIVER || condition.weather.condition == WeatherCondition.SNOW) -> {
          dx = sin(t * 8f * PI).toFloat() * s * 0.025f
          dy = s * 0.03f
          scaleX = 0.94f
          scaleY = 0.95f
          showShiverLines = true
        }
        else -> {
          when (chosenMood) {
            ScreensaverMood.LOVE, ScreensaverMood.TAP_REACT -> {
              val hop = abs(sin(t * 2f * PI)).toFloat()
              dy = -hop * s * 0.085f
              rotDeg = sin(t * 2f * PI).toFloat() * 6f
              showHearts = (f % 2) + 1
              showSparkle = hop > 0.6f
            }
            ScreensaverMood.CHARGE -> {
              val pulse = abs(sin(t * 3f * PI)).toFloat()
              dy = -pulse * s * 0.065f
              scaleX = 1f + pulse * 0.05f
              scaleY = 1f - pulse * 0.04f
              showBolt = true
              showHearts = if (f % 2 == 0) 2 else 1
            }
            ScreensaverMood.DANCE -> {
              val beat = abs(sin(t * 4f * PI)).toFloat()
              val sway = sin(t * 2f * PI).toFloat()
              dx = sway * s * 0.055f
              dy = -beat * s * 0.075f
              rotDeg = sway * 8f
              showNotes = true
            }
            ScreensaverMood.SHIVER -> {
              dx = sin(t * 8f * PI).toFloat() * s * 0.024f
              dy = s * 0.03f
              scaleX = 0.95f
              scaleY = 0.96f
              showShiverLines = true
            }
            ScreensaverMood.WALK -> {
              dx = sin(t * 2f * PI).toFloat() * s * 0.085f
              dy = -abs(sin(t * 4f * PI)).toFloat() * s * 0.04f
              rotDeg = sin(t * 4f * PI).toFloat() * 4f
            }
            ScreensaverMood.BOUNCE -> {
              val arc = sin(t * 2f * PI).toFloat()
              if (arc >= 0f) {
                dy = -arc * s * 0.12f
                scaleX = 1f - arc * 0.06f
                scaleY = 1f + arc * 0.07f
              } else {
                dy = abs(arc) * s * 0.03f
                scaleX = 1.07f
                scaleY = 0.92f
              }
            }
            ScreensaverMood.SPIN -> {
              val cosTurn = cos(t * 2f * PI).toFloat()
              scaleX = if (abs(cosTurn) < 0.22f) (if (cosTurn >= 0f) 0.22f else -0.22f) else cosTurn
              dy = -sin(t * PI).toFloat() * s * 0.04f
              showSparkle = t in 0.35f..0.65f
            }
            ScreensaverMood.LOOK -> {
              scaleX = if (t < 0.5f) 1f else -1f
              val breath = sin(t * 4f * PI).toFloat()
              dy = breath * s * 0.018f
            }
            else -> {
              val breath = sin(t * 2f * PI).toFloat()
              dy = breath * s * 0.018f
              scaleX = 1f + breath * 0.014f
              scaleY = 1f - breath * 0.018f
              if (condition.heartBoost && f % 5 == 0) showHearts = 1
            }
          }
        }
      }

      // Live weather particles
      when (condition.weather.condition) {
        WeatherCondition.RAIN, WeatherCondition.STORM -> {
          for (i in 0 until 7) {
            val rx = ((i * 23 + f * 9) % s).toFloat()
            val ry = ((i * 29 + f * 13) % s).toFloat()
            canvas.drawLine(rx, ry, rx - s * 0.045f, ry + s * 0.095f, rainPaint)
          }
          if (condition.weather.condition == WeatherCondition.STORM && f % 5 == 0) {
            drawPixelBolt(canvas, s * 0.78f, s * 0.23f, s * 0.09f, boltPaint)
          }
        }
        WeatherCondition.SNOW -> {
          val flk = (s * 0.028f).coerceAtLeast(2f)
          for (i in 0 until 9) {
            val sxPos = ((i * 21 + f * 5) % s).toFloat()
            val syPos = ((i * 27 + f * 7) % s).toFloat()
            canvas.drawRect(sxPos, syPos, sxPos + flk, syPos + flk, snowPaint)
          }
        }
        else -> Unit
      }

      // Dynamic ground shadow
      val shadowFactor = (1f + dy / (s * 0.35f)).coerceIn(0.60f, 1.15f)
      shadowPaint.color = if (isWild) 0x55D71921 else 0x44000000
      val shCx = radius + dx
      val shCy = s * 0.85f
      canvas.drawOval(
        RectF(
          shCx - s * 0.22f * shadowFactor,
          shCy - s * 0.04f * shadowFactor,
          shCx + s * 0.22f * shadowFactor,
          shCy + s * 0.04f * shadowFactor,
        ),
        shadowPaint,
      )

      // Crisp Pokémon sprite + Aura + Individualized Pixel-Art Hat
      canvas.save()
      val cx = radius + dx
      val cy = s * 0.54f + dy
      canvas.translate(cx, cy)
      canvas.rotate(rotDeg)
      canvas.scale(scaleX, scaleY)

      val halfBox = if (!isWild && hat != PokemonHat.NONE) s * 0.365f else s * 0.385f
      if (!isWild) {
        HatAndAuraRenderer.drawPokemonAura(canvas, 0f, 0f, s * 0.40f, aura, t)
      }
      canvas.drawBitmap(baseSprite, null, RectF(-halfBox, -halfBox, halfBox, halfBox), pixelPaint)

      if (!isWild && hat != PokemonHat.NONE) {
        HatAndAuraRenderer.drawIndividualPixelHat(
          canvas = canvas,
          pokemon = pokemon,
          spriteBitmap = baseSprite,
          drawBoxHalfSize = halfBox,
          hat = hat,
        )
      }

      if (showSleepZ > 0) {
        canvas.drawArc(
          RectF(-halfBox * 0.38f, -halfBox * 0.20f, -halfBox * 0.12f, 0f),
          15f,
          150f,
          false,
          sleepEyePaint,
        )
        canvas.drawArc(
          RectF(halfBox * 0.12f, -halfBox * 0.20f, halfBox * 0.38f, 0f),
          15f,
          150f,
          false,
          sleepEyePaint,
        )
      }
      canvas.restore()

      // Pixel indicators
      if (showSleepZ > 0) {
        val zText = when (showSleepZ) {
          1 -> "z"
          2 -> "zZ"
          else -> "Zzz"
        }
        canvas.drawText(zText, s * 0.60f, s * (0.28f - showSleepZ * 0.025f), zPaint)
      }

      if (showNotes) {
        val rise = (f % 5) * s * 0.022f
        canvas.drawText("♪", s * 0.16f, s * (0.31f - rise), musicPaint1)
        canvas.drawText("♫", s * 0.69f, s * (0.26f - ((f + 2) % 5) * s * 0.022f), musicPaint2)
      }

      if (showShiverLines) {
        val brr = (f % 4) * s * 0.015f
        val fpx = (s * 0.036f).coerceAtLeast(3f)
        canvas.drawRect(s * 0.20f, s * (0.42f - brr), s * 0.20f + fpx, s * (0.42f - brr) + fpx, frostPaint)
        canvas.drawRect(s * 0.77f, s * (0.45f - brr), s * 0.77f + fpx, s * (0.45f - brr) + fpx, frostPaint)
      }

      if (showHearts > 0) {
        drawPixelHeart(canvas, s * 0.74f, s * (0.25f - (f % 4) * 0.024f), s * 0.105f, heartPaint)
        if (showHearts >= 2) {
          drawPixelHeart(canvas, s * 0.24f, s * (0.31f - ((f + 2) % 4) * 0.02f), s * 0.085f, heartPaint)
        }
      }

      if (showTears > 0) {
        val fall = (f % 4) * s * 0.03f
        drawPixelTear(canvas, s * 0.36f, s * 0.50f + fall, s * 0.055f, tearPaint)
        drawPixelTear(canvas, s * 0.64f, s * 0.52f + fall, s * 0.055f, tearPaint)
      }

      if (showBolt) {
        drawPixelBolt(canvas, s * 0.75f, s * 0.23f, s * 0.095f, boltPaint)
      }

      if (showSparkle) {
        val spx = (s * 0.036f).coerceAtLeast(3f)
        canvas.drawRect(s * 0.75f, s * 0.21f, s * 0.75f + spx, s * 0.21f + spx, accentPaint)
      }

      if (isWild) {
        val sz = if ((f / 2) % 2 == 0) s * 0.09f else s * 0.06f
        canvas.drawRect(s * 0.76f, s * 0.19f, s * 0.76f + sz, s * 0.19f + sz, accentPaint)
      }

      frame
    }
  }

  private fun drawBatteryProgressRing(
    canvas: Canvas,
    size: Float,
    batteryPercent: Int,
    isCharging: Boolean,
    isWild: Boolean,
    evolutionReady: Boolean,
    isLightTheme: Boolean,
  ) {
    val strokeW = (size * 0.036f).coerceAtLeast(4f)
    val inset = strokeW * 0.55f
    val arcRect = RectF(inset, inset, size - inset, size - inset)

    val trackPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = if (isLightTheme) 0x24111214 else 0x2EFFFFFF
        style = Paint.Style.STROKE
        strokeWidth = strokeW
      }
    canvas.drawArc(arcRect, 0f, 360f, false, trackPaint)

    val arcColor =
      when {
        isWild -> 0xFFD71921.toInt()
        evolutionReady -> 0xFFF5B400.toInt()
        isCharging -> 0xFF00C896.toInt()
        batteryPercent < 30 -> 0xFFE53935.toInt()
        batteryPercent > 60 -> 0xFF4ADE80.toInt()
        else -> 0xFFF3F3F1.toInt()
      }

    val pct = batteryPercent.coerceIn(2, 100)
    val sweep = 360f * (pct / 100f)

    val arcPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = arcColor
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeWidth = strokeW
      }
    canvas.drawArc(arcRect, -90f, sweep, false, arcPaint)
  }

  private fun drawPixelHeart(canvas: Canvas, cx: Float, cy: Float, size: Float, paint: Paint) {
    val u = size / 5f
    val left = cx - size / 2f
    val top = cy - size / 2f
    val coords =
      listOf(
        1 to 0, 3 to 0,
        0 to 1, 1 to 1, 2 to 1, 3 to 1, 4 to 1,
        0 to 2, 1 to 2, 2 to 2, 3 to 2, 4 to 2,
        1 to 3, 2 to 3, 3 to 3,
        2 to 4,
      )
    coords.forEach { (gx, gy) ->
      canvas.drawRect(left + gx * u, top + gy * u, left + (gx + 1) * u, top + (gy + 1) * u, paint)
    }
  }

  private fun drawPixelTear(canvas: Canvas, cx: Float, cy: Float, size: Float, paint: Paint) {
    val u = (size / 3f).coerceAtLeast(1.5f)
    canvas.drawRect(cx - u * 0.5f, cy - u * 1.5f, cx + u * 0.5f, cy, paint)
    canvas.drawRect(cx - u, cy, cx + u, cy + u * 1.5f, paint)
  }

  private fun drawPixelBolt(canvas: Canvas, cx: Float, cy: Float, size: Float, paint: Paint) {
    val path = Path().apply {
      moveTo(cx + size * 0.1f, cy - size * 0.7f)
      lineTo(cx - size * 0.45f, cy + size * 0.05f)
      lineTo(cx, cy + size * 0.05f)
      lineTo(cx - size * 0.18f, cy + size * 0.7f)
      lineTo(cx + size * 0.45f, cy - size * 0.08f)
      lineTo(cx, cy - size * 0.08f)
      close()
    }
    canvas.drawPath(path, paint)
  }
}
