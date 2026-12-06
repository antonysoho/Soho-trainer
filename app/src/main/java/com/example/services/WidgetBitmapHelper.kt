package com.example.services

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import com.example.data.model.DayTimePhase
import com.example.data.model.Gen1Pokemon
import com.example.data.model.HabitatTheme
import com.example.data.model.PokemonConditionSnapshot
import com.example.data.model.ScreensaverMood
import com.example.data.model.WeatherCondition
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

object WidgetBitmapHelper {

  /**
   * Renders a large pixel-dot fallback emblem if a PokeAPI sprite hasn't finished caching yet.
   */
  fun renderFallbackSpriteBitmap(pokemon: Gen1Pokemon, sizePx: Int = 96): Bitmap {
    val s = sizePx.coerceIn(64, 160)
    val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    val typeRgb = pokemon.type.colorHex.toInt()
    val pxPaint = Paint().apply { color = typeRgb }
    val darkPaint = Paint().apply { color = 0xFF111214.toInt() }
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
   * Renders 18 circular ARGB_8888 animation frames (88x88 -> ~544KB total for IPC safety)
   * reacting directly to time of day (23:00-07:00 sleep), phone battery (<30% cry, >60% hearts),
   * charging sparks, live weather particles, ready evolutions, and interactive user taps.
   */
  fun renderCircularPokemonFrames(
    pokemon: Gen1Pokemon,
    spriteBitmap: Bitmap?,
    habitat: HabitatTheme,
    condition: PokemonConditionSnapshot,
    isWild: Boolean = false,
    isJustCaught: Boolean = false,
    frameSizePx: Int = 88,
  ): List<Bitmap> {
    val s = frameSizePx.coerceIn(72, 108)
    val radius = s / 2f
    val baseSprite = spriteBitmap ?: renderFallbackSpriteBitmap(pokemon, 96)

    // Pre-render the circular backdrop once with transparent corners
    val backdrop = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
    val circleClip = Path().apply { addCircle(radius, radius, radius - 1f, Path.Direction.CW) }
    run {
      val c = Canvas(backdrop)
      c.drawColor(Color.TRANSPARENT)
      c.save()
      c.clipPath(circleClip)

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
      c.drawCircle(radius, radius, radius, bgPaint)

      // Atmospheric time-of-day tint
      val tintColor =
        when (condition.timePhase) {
          DayTimePhase.NIGHT -> 0x48070B1E
          DayTimePhase.MORNING -> 0x1AFFAA55
          DayTimePhase.EVENING -> 0x26291642
          DayTimePhase.DAY -> 0x00000000
        }
      if (tintColor != 0) {
        c.drawColor(tintColor)
      }

      // Subtle Nothing OS dot matrix grid inside circle
      val dotPaint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
          color = if (habitat == HabitatTheme.NOTHING_PAPER) 0x22111214 else 0x1EFFFFFF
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

      // Time sky indicator (crescent moon at night, sun glow on clear day)
      if (condition.timePhase == DayTimePhase.NIGHT) {
        val moonPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xCCFDE68A.toInt() }
        c.drawCircle(s * 0.22f, s * 0.22f, s * 0.055f, moonPaint)
        val cutPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF0A0D1D.toInt() }
        c.drawCircle(s * 0.245f, s * 0.205f, s * 0.048f, cutPaint)
      } else if (condition.weather.condition == WeatherCondition.CLEAR) {
        val sunPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x55FBBF24.toInt() }
        c.drawCircle(s * 0.20f, s * 0.20f, s * 0.075f, sunPaint)
      }

      c.restore()
    }

    val ringColor =
      when {
        isWild -> 0xFFD71921.toInt()
        condition.evolutionReadyCount > 0 -> 0xFFF5B400.toInt()
        condition.lowBatteryCry -> 0xFFE53935.toInt()
        condition.isCharging -> 0xFF00C896.toInt()
        condition.isTapReactionActive -> 0xFFFF4D54.toInt()
        habitat == HabitatTheme.NOTHING_PAPER -> 0x33111214
        else -> 0x44F3F3F1
      }
    val ringPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ringColor
        style = Paint.Style.STROKE
        strokeWidth = (s * 0.032f).coerceAtLeast(2.2f)
      }

    val pixelPaint = Paint().apply { isFilterBitmap = false }
    val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    val zPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = if (habitat == HabitatTheme.NOTHING_PAPER && !condition.isNightSleep) 0xFF111214.toInt() else 0xFFF3F3F1.toInt()
        textSize = s * 0.135f
        isFakeBoldText = true
      }
    val heartPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFF3B5C.toInt() }
    val tearPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF4FC3F7.toInt() }
    val rainPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = 0xAA60A5FA.toInt()
      strokeWidth = (s * 0.018f).coerceAtLeast(1.4f)
    }
    val snowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xDDF3F3F1.toInt() }
    val boltPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFACC15.toInt() }
    val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFD71921.toInt() }

    val chosenMood =
      condition.candidateMoods.let { list ->
        if (list.isEmpty()) ScreensaverMood.WALK else list[Random.nextInt(list.size)]
      }
    val totalFrames = 18

    return (0 until totalFrames).map { f ->
      val frame = backdrop.copy(Bitmap.Config.ARGB_8888, true)
      val canvas = Canvas(frame)
      canvas.save()
      canvas.clipPath(circleClip)

      var dx = 0f
      var dy = 0f
      var scaleX = 1f
      var scaleY = 1f
      var rotDeg = 0f
      var showSleepZ = 0
      var showHearts = 0
      var showTears = 0
      var showBolt = false
      var showSparkle = false

      when {
        isWild -> {
          val t = f / totalFrames.toFloat()
          val hop = abs(sin(t * 2f * PI)).toFloat()
          dy = -hop * s * 0.10f
          dx = sin(t * 2f * PI).toFloat() * s * 0.04f
          scaleY = 0.96f + hop * 0.08f
          scaleX = 1.04f - hop * 0.06f
          showSparkle = hop > 0.7f
        }
        isJustCaught -> {
          val t = f / totalFrames.toFloat()
          dy = -abs(sin(t * 2f * PI)).toFloat() * s * 0.12f
          rotDeg = sin(t * 2f * PI).toFloat() * 8f
          showHearts = 2
          showSparkle = true
        }
        condition.isTapReactionActive -> {
          val t = f / totalFrames.toFloat()
          val hop = abs(sin(t * 3f * PI)).toFloat()
          dy = -hop * s * 0.11f
          rotDeg = sin(t * 3f * PI).toFloat() * 7f
          scaleX = 1.04f - hop * 0.05f
          scaleY = 0.97f + hop * 0.07f
          showHearts = (f % 3) + 1
          showSparkle = true
        }
        condition.lowBatteryCry -> {
          // Trembling & crying pixel tears when battery < 30%
          val t = f / totalFrames.toFloat()
          dx = sin(t * 6f * PI).toFloat() * s * 0.018f
          dy = s * 0.045f + abs(sin(t * 2f * PI)).toFloat() * s * 0.015f
          scaleX = 1.04f
          scaleY = 0.92f
          rotDeg = sin(t * 2f * PI).toFloat() * 3f
          showTears = (f % 3) + 1
        }
        condition.isNightSleep && chosenMood == ScreensaverMood.SLEEP -> {
          // Peaceful overnight sleep 23:00 - 07:00
          val t = f / totalFrames.toFloat()
          val breath = sin(t * 2f * PI).toFloat()
          dy = s * 0.05f
          scaleX = 1.03f + breath * 0.025f
          scaleY = 0.92f - breath * 0.025f
          showSleepZ = (f / 4) % 3 + 1
        }
        f in 4..13 -> {
          // Active lifelike emotion phase (middle 10 frames = ~3.6s)
          val localT = (f - 4) / 9f
          when (chosenMood) {
            ScreensaverMood.LOVE, ScreensaverMood.TAP_REACT -> {
              val hop = abs(sin(localT * 2f * PI)).toFloat()
              dy = -hop * s * 0.09f
              rotDeg = sin(localT * 2f * PI).toFloat() * 6f
              showHearts = ((f - 4) % 3) + 1
              showSparkle = hop > 0.6f
            }
            ScreensaverMood.CHARGE -> {
              val pulse = abs(sin(localT * 3f * PI)).toFloat()
              dy = -pulse * s * 0.07f
              scaleX = 1f + pulse * 0.05f
              scaleY = 1f - pulse * 0.04f
              showBolt = true
              showHearts = if (f % 2 == 0) 2 else 1
            }
            ScreensaverMood.SHIVER -> {
              dx = sin(localT * 8f * PI).toFloat() * s * 0.024f
              dy = s * 0.03f
              scaleX = 0.95f
              scaleY = 0.96f
            }
            ScreensaverMood.CRY -> {
              dx = sin(localT * 6f * PI).toFloat() * s * 0.018f
              dy = s * 0.04f
              scaleY = 0.93f
              showTears = (f % 3) + 1
            }
            ScreensaverMood.WALK -> {
              dx = sin(localT * 2f * PI).toFloat() * s * 0.09f
              dy = -abs(sin(localT * 4f * PI)).toFloat() * s * 0.04f
              rotDeg = sin(localT * 4f * PI).toFloat() * 4f
            }
            ScreensaverMood.JUMP -> {
              val arc = sin(localT * 2f * PI).toFloat()
              if (arc >= 0f) {
                dy = -arc * s * 0.13f
                scaleX = 1f - arc * 0.06f
                scaleY = 1f + arc * 0.07f
                showSparkle = arc > 0.75f
              } else {
                dy = abs(arc) * s * 0.03f
                scaleX = 1.07f
                scaleY = 0.92f
              }
            }
            ScreensaverMood.SPIN -> {
              val cosTurn = cos(localT * 2f * PI).toFloat()
              scaleX = if (abs(cosTurn) < 0.22f) (if (cosTurn >= 0f) 0.22f else -0.22f) else cosTurn
              dy = -sin(localT * PI).toFloat() * s * 0.04f
              showSparkle = localT in 0.35f..0.65f
            }
            ScreensaverMood.PLAY -> {
              rotDeg = sin(localT * 3f * PI).toFloat() * 8f
              dy = -abs(sin(localT * 3f * PI)).toFloat() * s * 0.05f
              dx = sin(localT * 2f * PI).toFloat() * s * 0.04f
              showSparkle = f % 2 == 0
              if (condition.heartBoost) showHearts = 1
            }
            ScreensaverMood.SLEEP -> {
              val breath = sin(localT * 2f * PI).toFloat()
              dy = s * 0.045f
              scaleX = 1.03f + breath * 0.02f
              scaleY = 0.92f - breath * 0.02f
              showSleepZ = ((f - 4) / 3) % 3 + 1
            }
            ScreensaverMood.IDLE -> {
              val breath = sin(localT * 2f * PI).toFloat()
              dy = breath * s * 0.015f
              scaleY = 1f - breath * 0.018f
            }
          }
        }
        else -> {
          // Relaxed IDLE breathing pause
          val idleIdx = if (f < 4) f + 4 else f - 14
          val idleT = idleIdx / 8f
          val breath = sin(idleT * 2f * PI).toFloat()
          dy = breath * s * 0.014f
          scaleX = 1f + breath * 0.012f
          scaleY = 1f - breath * 0.016f
          if (condition.heartBoost && f % 6 == 0) showHearts = 1
        }
      }

      // Live weather particles behind/around the Pokémon
      when (condition.weather.condition) {
        WeatherCondition.RAIN, WeatherCondition.STORM -> {
          for (i in 0 until 6) {
            val rx = ((i * 19 + f * 7) % s).toFloat()
            val ry = ((i * 23 + f * 11) % s).toFloat()
            canvas.drawLine(rx, ry, rx - s * 0.04f, ry + s * 0.09f, rainPaint)
          }
          if (condition.weather.condition == WeatherCondition.STORM && f % 6 == 0) {
            drawPixelBolt(canvas, s * 0.78f, s * 0.24f, s * 0.09f, boltPaint)
          }
        }
        WeatherCondition.SNOW -> {
          for (i in 0 until 7) {
            val sxPos = ((i * 17 + f * 4) % s).toFloat()
            val syPos = ((i * 21 + f * 6) % s).toFloat()
            canvas.drawCircle(sxPos, syPos, (s * 0.018f).coerceAtLeast(1.4f), snowPaint)
          }
        }
        else -> Unit
      }

      // Dynamic shadow inside bottom arc of circle
      val shadowFactor = (1f + dy / (s * 0.35f)).coerceIn(0.60f, 1.15f)
      shadowPaint.color = if (isWild) 0x55D71921 else 0x44000000
      val shCx = radius + dx
      val shCy = s * 0.84f
      canvas.drawOval(
        RectF(
          shCx - s * 0.22f * shadowFactor,
          shCy - s * 0.04f * shadowFactor,
          shCx + s * 0.22f * shadowFactor,
          shCy + s * 0.04f * shadowFactor,
        ),
        shadowPaint,
      )

      // Large, bold Pokémon sprite (fills ~74% of the circle diameter!)
      canvas.save()
      val cx = radius + dx
      val cy = s * 0.51f + dy
      canvas.translate(cx, cy)
      canvas.rotate(rotDeg)
      canvas.scale(scaleX, scaleY)
      val halfBox = s * 0.37f
      canvas.drawBitmap(baseSprite, null, RectF(-halfBox, -halfBox, halfBox, halfBox), pixelPaint)
      canvas.restore()

      // Emotional indicators
      if (showSleepZ > 0) {
        val zText = when (showSleepZ) {
          1 -> "z"
          2 -> "zZ"
          else -> "Zzz"
        }
        canvas.drawText(zText, s * 0.62f, s * (0.28f - showSleepZ * 0.025f), zPaint)
      }

      if (showHearts > 0) {
        drawPixelHeart(canvas, s * 0.74f, s * (0.27f - (f % 3) * 0.03f), s * 0.10f, heartPaint)
        if (showHearts >= 2) {
          drawPixelHeart(canvas, s * 0.24f, s * (0.32f - ((f + 1) % 3) * 0.025f), s * 0.08f, heartPaint)
        }
      }

      if (showTears > 0) {
        val fall = (f % 3) * s * 0.04f
        drawPixelTear(canvas, s * 0.36f, s * 0.50f + fall, s * 0.055f, tearPaint)
        drawPixelTear(canvas, s * 0.64f, s * 0.52f + fall, s * 0.055f, tearPaint)
      }

      if (showBolt) {
        drawPixelBolt(canvas, s * 0.75f, s * 0.23f, s * 0.095f, boltPaint)
      }

      if (showSparkle) {
        canvas.drawCircle(s * 0.77f, s * 0.22f, s * 0.032f, accentPaint)
      }

      if (isWild) {
        val r = if ((f / 3) % 2 == 0) s * 0.065f else s * 0.042f
        canvas.drawCircle(s * 0.80f, s * 0.22f, r, accentPaint)
      }

      canvas.restore()

      // Crisp circular outer status ring
      canvas.drawCircle(radius, radius, radius - ringPaint.strokeWidth * 0.6f, ringPaint)

      frame
    }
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
    canvas.drawCircle(cx, cy + size * 0.3f, size * 0.5f, paint)
    val path = Path().apply {
      moveTo(cx, cy - size * 0.7f)
      lineTo(cx - size * 0.48f, cy + size * 0.25f)
      lineTo(cx + size * 0.48f, cy + size * 0.25f)
      close()
    }
    canvas.drawPath(path, paint)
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
