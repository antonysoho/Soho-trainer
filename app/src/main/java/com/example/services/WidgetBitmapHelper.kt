package com.example.services

import android.graphics.Bitmap
import android.graphics.Canvas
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
   * Computes the safe inner radius inside the luminous battery progress ring so zero effects,
   * sprites, hats, or weather particles ever intersect or overflow the ring.
   */
  fun computeSafeInnerRadius(sizePx: Float): Float {
    val strokeW = (sizePx * 0.032f).coerceAtLeast(3.2f)
    val inset = strokeW * 0.85f
    return ((sizePx / 2f) - inset - strokeW * 1.15f).coerceAtLeast(sizePx * 0.36f)
  }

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
   * Renders the razor-sharp RGB_565 static circular backdrop + radial spotlight +
   * time sky + outer battery progress ring once, keeping sky stars/moon strictly inside safe bounds.
   */
  fun renderStaticBackdropAndRing(
    habitat: HabitatTheme,
    condition: PokemonConditionSnapshot,
    isWild: Boolean,
    sizePx: Int = 160,
  ): Bitmap {
    val s = sizePx.coerceIn(140, 256)
    val radius = s / 2f
    val safeInner = computeSafeInnerRadius(s.toFloat())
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
            safeInner * 0.96f,
            intArrayOf(habitat.centerGlowHex.toInt(), 0x00000000),
            floatArrayOf(0f, 1f),
            Shader.TileMode.CLAMP,
          )
      }
    c.drawCircle(radius, s * 0.52f, safeInner * 0.96f, spotlightPaint)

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

    // Clip interior dot matrix & sky celestial motifs strictly inside battery ring inner boundary
    c.save()
    c.clipPath(Path().apply { addCircle(radius, radius, safeInner, Path.Direction.CW) })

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
      c.drawCircle(s * 0.67f, s * 0.25f, s * 0.012f, starPaint)
      c.drawCircle(s * 0.56f, s * 0.21f, s * 0.010f, starPaint)
      c.drawCircle(s * 0.37f, s * 0.26f, s * 0.011f, starPaint)

      val moonPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xEEFDE68A.toInt() }
      c.drawCircle(s * 0.27f, s * 0.27f, s * 0.046f, moonPaint)
      val cutPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF0A0D1E.toInt() }
      c.drawCircle(s * 0.292f, s * 0.258f, s * 0.040f, cutPaint)
    } else if (condition.weather.condition == WeatherCondition.CLEAR) {
      val sunPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x77FBBF24.toInt() }
      c.drawCircle(s * 0.26f, s * 0.26f, s * 0.056f, sunPaint)
    }
    c.restore()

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
   * Renders 8 transparent ARGB_8888 foreground frames strictly clipped inside [computeSafeInnerRadius],
   * enlarging the pixel companion for crisp 1x1 visibility while keeping hats, smoke aura, and particles inside the ring.
   */
  fun renderCircularPokemonFrames(
    pokemon: Gen1Pokemon,
    spriteBitmap: Bitmap?,
    habitat: HabitatTheme,
    condition: PokemonConditionSnapshot,
    aura: PokemonAura = PokemonAura.NONE,
    hat: PokemonHat = PokemonHat.NONE,
    isWild: Boolean = false,
    frameSizePx: Int = 84,
  ): List<Bitmap> {
    val s = frameSizePx.coerceIn(72, 112)
    val radius = s / 2f
    val safeInner = computeSafeInnerRadius(s.toFloat())
    val baseSprite = spriteBitmap ?: renderFallbackSpriteBitmap(pokemon, 128)
    val sleepingSprite by lazy(LazyThreadSafetyMode.NONE) {
      PokemonEyeSleepRenderer.createSleepingSpriteBitmap(pokemon, baseSprite)
    }

    val pixelPaint = Paint().apply { isFilterBitmap = false; isAntiAlias = false }
    val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    val zPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFFDE68A.toInt()
        textSize = s * 0.115f
        isFakeBoldText = true
      }
    val heartPaint = Paint().apply { color = 0xFFFF3B5C.toInt(); isAntiAlias = false }
    val tearPaint = Paint().apply { color = 0xFF38BDF8.toInt(); isAntiAlias = false }
    val rainPaint = Paint().apply {
      color = 0xCC60A5FA.toInt()
      strokeWidth = (s * 0.015f).coerceAtLeast(1.5f)
    }
    val snowPaint = Paint().apply { color = 0xEEF8FAFC.toInt(); isAntiAlias = false }
    val frostPaint = Paint().apply { color = 0xBB7DD3FC.toInt(); isAntiAlias = false }
    val boltPaint = Paint().apply { color = 0xFFFACC15.toInt(); isAntiAlias = false }
    val musicPaint1 = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = 0xFF22D3EE.toInt()
      textSize = s * 0.125f
      isFakeBoldText = true
    }
    val musicPaint2 = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = 0xFFF472B6.toInt()
      textSize = s * 0.115f
      isFakeBoldText = true
    }
    val accentPaint = Paint().apply { color = 0xFFD71921.toInt(); isAntiAlias = false }

    val chosenMood =
      condition.candidateMoods.let { list ->
        if (list.isEmpty()) ScreensaverMood.WALK else list[Random.nextInt(list.size)]
      }
    val totalFrames = 8
    val clipCircle = Path().apply { addCircle(radius, radius, safeInner, Path.Direction.CW) }

    return (0 until totalFrames).map { f ->
      val t = f / totalFrames.toFloat()
      val frame = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
      val canvas = Canvas(frame)

      // Strict hard clip inside the inner edge of the battery ring
      canvas.save()
      canvas.clipPath(clipCircle)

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
          dy = -hop * s * 0.06f
          dx = sin(t * 2f * PI).toFloat() * s * 0.035f
          scaleY = 0.96f + hop * 0.06f
          scaleX = 1.03f - hop * 0.04f
          showSparkle = hop > 0.68f
        }
        condition.isTapReactionActive -> {
          val hop = abs(sin(t * 3f * PI)).toFloat()
          dy = -hop * s * 0.07f
          rotDeg = sin(t * 3f * PI).toFloat() * 6.5f
          scaleX = 1.04f - hop * 0.04f
          scaleY = 0.97f + hop * 0.06f
          showHearts = (f % 2) + 1
          showSparkle = true
        }
        condition.lowBatteryCry -> {
          val intensity = if (condition.batteryPercent <= 15) 1.25f else 1f
          dx = sin(t * 6f * PI).toFloat() * s * 0.014f * intensity
          dy = s * 0.03f + abs(sin(t * 2f * PI)).toFloat() * s * 0.012f
          scaleX = 1.04f
          scaleY = 0.92f
          rotDeg = sin(t * 2f * PI).toFloat() * 3f
          showTears = 2
        }
        condition.isMusicPlaying -> {
          val beat = abs(sin(t * 4f * PI)).toFloat()
          val sway = sin(t * 2f * PI).toFloat()
          dx = sway * s * 0.045f
          dy = -beat * s * 0.055f
          rotDeg = sway * 7f
          scaleX = 1.02f - beat * 0.04f
          scaleY = 0.98f + beat * 0.05f
          showNotes = true
        }
        condition.isNightSleep -> {
          val breath = sin(t * 2f * PI).toFloat()
          dy = s * 0.035f
          scaleX = 1.03f + breath * 0.02f
          scaleY = 0.93f - breath * 0.02f
          showSleepZ = (f / 3) % 3 + 1
        }
        condition.isColdWeather && (chosenMood == ScreensaverMood.SHIVER || condition.weather.condition == WeatherCondition.SNOW) -> {
          dx = sin(t * 8f * PI).toFloat() * s * 0.02f
          dy = s * 0.02f
          scaleX = 0.95f
          scaleY = 0.96f
          showShiverLines = true
        }
        else -> {
          when (chosenMood) {
            ScreensaverMood.LOVE, ScreensaverMood.TAP_REACT -> {
              val hop = abs(sin(t * 2f * PI)).toFloat()
              dy = -hop * s * 0.06f
              rotDeg = sin(t * 2f * PI).toFloat() * 5f
              showHearts = (f % 2) + 1
              showSparkle = hop > 0.6f
            }
            ScreensaverMood.CHARGE -> {
              val pulse = abs(sin(t * 3f * PI)).toFloat()
              dy = -pulse * s * 0.05f
              scaleX = 1f + pulse * 0.04f
              scaleY = 1f - pulse * 0.03f
              showBolt = true
              showHearts = if (f % 2 == 0) 2 else 1
            }
            ScreensaverMood.DANCE -> {
              val beat = abs(sin(t * 4f * PI)).toFloat()
              val sway = sin(t * 2f * PI).toFloat()
              dx = sway * s * 0.042f
              dy = -beat * s * 0.055f
              rotDeg = sway * 7f
              showNotes = true
            }
            ScreensaverMood.SHIVER -> {
              dx = sin(t * 8f * PI).toFloat() * s * 0.02f
              dy = s * 0.02f
              scaleX = 0.95f
              scaleY = 0.96f
              showShiverLines = true
            }
            ScreensaverMood.WALK -> {
              dx = sin(t * 2f * PI).toFloat() * s * 0.06f
              dy = -abs(sin(t * 4f * PI)).toFloat() * s * 0.03f
              rotDeg = sin(t * 4f * PI).toFloat() * 3.5f
            }
            ScreensaverMood.BOUNCE -> {
              val arc = sin(t * 2f * PI).toFloat()
              if (arc >= 0f) {
                dy = -arc * s * 0.08f
                scaleX = 1f - arc * 0.05f
                scaleY = 1f + arc * 0.06f
              } else {
                dy = abs(arc) * s * 0.025f
                scaleX = 1.05f
                scaleY = 0.94f
              }
            }
            ScreensaverMood.SPIN -> {
              val cosTurn = cos(t * 2f * PI).toFloat()
              scaleX = if (abs(cosTurn) < 0.24f) (if (cosTurn >= 0f) 0.24f else -0.24f) else cosTurn
              dy = -sin(t * PI).toFloat() * s * 0.03f
              showSparkle = t in 0.35f..0.65f
            }
            ScreensaverMood.LOOK -> {
              scaleX = if (t < 0.5f) 1f else -1f
              val breath = sin(t * 4f * PI).toFloat()
              dy = breath * s * 0.015f
            }
            ScreensaverMood.SLEEP -> {
              val breath = sin(t * 2f * PI).toFloat()
              dy = s * 0.035f
              scaleX = 1.03f + breath * 0.02f
              scaleY = 0.93f - breath * 0.02f
              showSleepZ = (f / 3) % 3 + 1
            }
            else -> {
              val breath = sin(t * 2f * PI).toFloat()
              dy = breath * s * 0.015f
              scaleX = 1f + breath * 0.012f
              scaleY = 1f - breath * 0.015f
              if (condition.heartBoost && f % 5 == 0) showHearts = 1
            }
          }
        }
      }

      // Live weather particles strictly inside inner circle bounds
      val span = safeInner * 1.6f
      val minCoord = radius - safeInner * 0.8f
      when (condition.weather.condition) {
        WeatherCondition.RAIN, WeatherCondition.STORM -> {
          for (i in 0 until 7) {
            val rx = minCoord + ((i * 19 + f * 7) % span.toInt().coerceAtLeast(12)).toFloat()
            val ry = minCoord + ((i * 23 + f * 11) % span.toInt().coerceAtLeast(12)).toFloat()
            canvas.drawLine(rx, ry, rx - s * 0.035f, ry + s * 0.075f, rainPaint)
          }
          if (condition.weather.condition == WeatherCondition.STORM && f % 5 == 0) {
            drawPixelBolt(canvas, s * 0.72f, s * 0.29f, s * 0.068f, boltPaint)
          }
        }
        WeatherCondition.SNOW -> {
          val flk = (s * 0.024f).coerceAtLeast(2f)
          for (i in 0 until 8) {
            val sxPos = minCoord + ((i * 17 + f * 4) % span.toInt().coerceAtLeast(12)).toFloat()
            val syPos = minCoord + ((i * 21 + f * 6) % span.toInt().coerceAtLeast(12)).toFloat()
            canvas.drawRect(sxPos, syPos, sxPos + flk, syPos + flk, snowPaint)
          }
        }
        else -> Unit
      }

      // Dynamic ground shadow inside safe circle
      val shadowFactor = (1f + dy / (s * 0.35f)).coerceIn(0.65f, 1.12f)
      shadowPaint.color = if (isWild) 0x55D71921 else 0x44000000
      val shCx = radius + dx
      val shCy = s * 0.79f
      canvas.drawOval(
        RectF(
          shCx - s * 0.16f * shadowFactor,
          shCy - s * 0.032f * shadowFactor,
          shCx + s * 0.16f * shadowFactor,
          shCy + s * 0.032f * shadowFactor,
        ),
        shadowPaint,
      )

      // Crisp enlarged sprite + Smoke Aura + Individualized Pixel Hat comfortably inside the ring
      canvas.save()
      val hasHat = !isWild && hat != PokemonHat.NONE
      val cx = radius + dx
      val cy = (if (hasHat) s * 0.56f else s * 0.525f) + dy
      canvas.translate(cx, cy)
      canvas.rotate(rotDeg)
      canvas.scale(scaleX, scaleY)

      val halfBox = if (hasHat) s * 0.31f else s * 0.35f
      if (!isWild) {
        HatAndAuraRenderer.drawPokemonAura(canvas, 0f, 0f, s * 0.33f, aura, t)
      }
      val drawnSprite = if (showSleepZ > 0) sleepingSprite else baseSprite
      canvas.drawBitmap(drawnSprite, null, RectF(-halfBox, -halfBox, halfBox, halfBox), pixelPaint)

      if (hasHat) {
        HatAndAuraRenderer.drawIndividualPixelHat(
          canvas = canvas,
          pokemon = pokemon,
          spriteBitmap = baseSprite,
          drawBoxHalfSize = halfBox,
          hat = hat,
        )
      }
      canvas.restore()

      // Inner-safe pixel indicators (well clear of the battery ring!)
      if (showSleepZ > 0) {
        val zText = when (showSleepZ) {
          1 -> "z"
          2 -> "zZ"
          else -> "Zzz"
        }
        canvas.drawText(zText, s * 0.58f, s * (0.31f - showSleepZ * 0.018f), zPaint)
      }

      if (showNotes) {
        val rise = (f % 4) * s * 0.018f
        canvas.drawText("♪", s * 0.23f, s * (0.34f - rise), musicPaint1)
        canvas.drawText("♫", s * 0.67f, s * (0.31f - ((f + 2) % 4) * s * 0.018f), musicPaint2)
      }

      if (showShiverLines) {
        val brr = (f % 4) * s * 0.012f
        val fpx = (s * 0.032f).coerceAtLeast(2.5f)
        canvas.drawRect(s * 0.23f, s * (0.45f - brr), s * 0.23f + fpx, s * (0.45f - brr) + fpx, frostPaint)
        canvas.drawRect(s * 0.72f, s * (0.47f - brr), s * 0.72f + fpx, s * (0.47f - brr) + fpx, frostPaint)
      }

      if (showHearts > 0) {
        drawPixelHeart(canvas, s * 0.69f, s * (0.29f - (f % 3) * 0.018f), s * 0.085f, heartPaint)
        if (showHearts >= 2) {
          drawPixelHeart(canvas, s * 0.27f, s * (0.33f - ((f + 1) % 3) * 0.015f), s * 0.072f, heartPaint)
        }
      }

      if (showTears > 0) {
        val fall = (f % 4) * s * 0.022f
        drawPixelTear(canvas, s * 0.39f, s * 0.52f + fall, s * 0.045f, tearPaint)
        drawPixelTear(canvas, s * 0.61f, s * 0.54f + fall, s * 0.045f, tearPaint)
      }

      if (showBolt) {
        drawPixelBolt(canvas, s * 0.70f, s * 0.28f, s * 0.075f, boltPaint)
      }

      if (showSparkle) {
        val spx = (s * 0.032f).coerceAtLeast(2.5f)
        canvas.drawRect(s * 0.70f, s * 0.26f, s * 0.70f + spx, s * 0.26f + spx, accentPaint)
      }

      if (isWild) {
        val sz = if ((f / 2) % 2 == 0) s * 0.07f else s * 0.05f
        canvas.drawRect(s * 0.70f, s * 0.24f, s * 0.70f + sz, s * 0.24f + sz, accentPaint)
      }

      canvas.restore()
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
    val strokeW = (size * 0.032f).coerceAtLeast(3.2f)
    val inset = strokeW * 0.85f
    val arcRect = RectF(inset, inset, size - inset, size - inset)

    val trackPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = if (isLightTheme) 0x22111214 else 0x26FFFFFF
        style = Paint.Style.STROKE
        strokeWidth = strokeW * 0.9f
      }
    canvas.drawArc(arcRect, 0f, 360f, false, trackPaint)

    val arcColor =
      when {
        isWild -> 0xFFFF3B30.toInt()
        evolutionReady -> 0xFFFFD60A.toInt()
        isCharging -> 0xFF30D158.toInt()
        batteryPercent < 30 -> 0xFFFF453A.toInt()
        batteryPercent > 60 -> 0xFF22E58A.toInt()
        else -> 0xFF64D2FF.toInt()
      }

    val pct = batteryPercent.coerceIn(2, 100)
    val sweep = 360f * (pct / 100f)

    val outerGlowPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = (arcColor and 0x00FFFFFF) or 0x36000000
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeWidth = strokeW * 2.4f
      }
    canvas.drawArc(arcRect, -90f, sweep, false, outerGlowPaint)

    val innerGlowPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = (arcColor and 0x00FFFFFF) or 0x6A000000
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeWidth = strokeW * 1.45f
      }
    canvas.drawArc(arcRect, -90f, sweep, false, innerGlowPaint)

    val arcPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = arcColor
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeWidth = strokeW
      }
    canvas.drawArc(arcRect, -90f, sweep, false, arcPaint)
  }

  /**
   * Renders 8 animated transparent frames for Music & Weather Home Screen widgets and in-app previews.
   */
  fun renderCompanionBadgeFrames(
    pokemon: Gen1Pokemon,
    spriteBitmap: Bitmap?,
    aura: PokemonAura,
    hat: PokemonHat,
    weather: WeatherCondition? = null,
    isMusicActive: Boolean = false,
    isSleeping: Boolean = false,
    sizePx: Int = 72,
  ): List<Bitmap> {
    val s = sizePx.coerceIn(64, 144)
    val baseSprite = spriteBitmap ?: renderFallbackSpriteBitmap(pokemon, s)
    val drawnSprite =
      if (isSleeping) PokemonEyeSleepRenderer.createSleepingSpriteBitmap(pokemon, baseSprite)
      else baseSprite
    val pixelPaint = Paint().apply { isFilterBitmap = false; isAntiAlias = false }
    val rainPaint = Paint().apply {
      color = 0xCC60A5FA.toInt()
      strokeWidth = (s * 0.022f).coerceAtLeast(1.8f)
    }
    val snowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xEEF8FAFC.toInt() }
    val boltPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFACC15.toInt() }
    val notePaint1 = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = 0xFF22D3EE.toInt()
      textSize = s * 0.17f
      isFakeBoldText = true
    }
    val notePaint2 = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = 0xFFF472B6.toInt()
      textSize = s * 0.15f
      isFakeBoldText = true
    }
    val zPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = 0xFFFDE68A.toInt()
      textSize = s * 0.15f
      isFakeBoldText = true
    }

    val totalFrames = 8
    return (0 until totalFrames).map { f ->
      val t = f / totalFrames.toFloat()
      val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
      val canvas = Canvas(bmp)

      val dx: Float
      val dy: Float
      val rotDeg: Float
      val scaleX: Float
      val scaleY: Float
      when {
        isMusicActive -> {
          val beat = abs(sin(t * 4f * PI)).toFloat()
          val sway = sin(t * 2f * PI).toFloat()
          dx = sway * s * 0.045f
          dy = -beat * s * 0.06f
          rotDeg = sway * 6.5f
          scaleX = 1.02f - beat * 0.04f
          scaleY = 0.98f + beat * 0.05f
        }
        isSleeping -> {
          val breath = sin(t * 2f * PI).toFloat()
          dx = 0f
          dy = s * 0.025f
          rotDeg = 0f
          scaleX = 1.03f + breath * 0.02f
          scaleY = 0.94f - breath * 0.02f
        }
        weather == WeatherCondition.SNOW || weather == WeatherCondition.STORM -> {
          dx = sin(t * 8f * PI).toFloat() * s * 0.02f
          dy = -abs(sin(t * 2f * PI)).toFloat() * s * 0.02f
          rotDeg = 0f
          scaleX = 0.97f
          scaleY = 0.98f
        }
        else -> {
          val hop = abs(sin(t * 2f * PI)).toFloat()
          dx = sin(t * 2f * PI).toFloat() * s * 0.02f
          dy = -hop * s * 0.045f
          rotDeg = sin(t * 2f * PI).toFloat() * 3.5f
          scaleX = 1.01f - hop * 0.02f
          scaleY = 0.99f + hop * 0.03f
        }
      }

      if (aura != PokemonAura.NONE) {
        HatAndAuraRenderer.drawPokemonAura(canvas, s * 0.5f + dx, s * 0.54f + dy, s * 0.40f, aura, t)
      }

      canvas.save()
      canvas.translate(s * 0.5f + dx, s * 0.57f + dy)
      canvas.rotate(rotDeg)
      canvas.scale(scaleX, scaleY)
      val halfBox = if (hat != PokemonHat.NONE) s * 0.34f else s * 0.37f
      canvas.drawBitmap(drawnSprite, null, RectF(-halfBox, -halfBox, halfBox, halfBox), pixelPaint)
      if (hat != PokemonHat.NONE) {
        HatAndAuraRenderer.drawIndividualPixelHat(
          canvas = canvas,
          pokemon = pokemon,
          spriteBitmap = baseSprite,
          drawBoxHalfSize = halfBox,
          hat = hat,
        )
      }
      canvas.restore()

      if (isMusicActive) {
        val rise1 = (f % 4) * s * 0.022f
        val rise2 = ((f + 2) % 4) * s * 0.022f
        canvas.drawText("♪", s * 0.07f, s * (0.28f - rise1), notePaint1)
        canvas.drawText("♫", s * 0.74f, s * (0.26f - rise2), notePaint2)
      } else if (isSleeping) {
        val zStep = (f / 3) % 3 + 1
        val zText = when (zStep) {
          1 -> "z"
          2 -> "zZ"
          else -> "Zzz"
        }
        canvas.drawText(zText, s * 0.62f, s * (0.25f - zStep * 0.02f), zPaint)
      }

      when (weather) {
        WeatherCondition.RAIN, WeatherCondition.STORM -> {
          for (i in 0 until 5) {
            val rx = s * (0.14f + i * 0.17f)
            val ry = ((s * (0.10f + i * 0.22f) + f * s * 0.12f) % (s * 0.85f))
            canvas.drawLine(rx, ry, rx - s * 0.045f, ry + s * 0.10f, rainPaint)
          }
          if (weather == WeatherCondition.STORM && f % 4 == 0) {
            drawPixelBolt(canvas, s * 0.80f, s * 0.20f, s * 0.085f, boltPaint)
          }
        }
        WeatherCondition.SNOW -> {
          for (i in 0 until 6) {
            val sxPos = s * (0.12f + ((i * 19 + f * 4) % 76) / 100f)
            val syPos = ((s * (0.08f + i * 0.17f) + f * s * 0.08f) % (s * 0.88f))
            canvas.drawCircle(sxPos, syPos, s * 0.024f, snowPaint)
          }
        }
        WeatherCondition.CLEAR -> {
          val pulseSun = 0.88f + 0.14f * sin(t * 2f * PI).toFloat()
          val sunPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x99FFD60A.toInt() }
          canvas.drawCircle(s * 0.82f, s * 0.18f, s * 0.055f * pulseSun, sunPaint)
        }
        else -> Unit
      }

      bmp
    }
  }

  /**
   * Renders a sharp transparent portrait of the active companion for Music & Weather Home Screen widgets.
   */
  fun renderCompanionBadgeBitmap(
    pokemon: Gen1Pokemon,
    spriteBitmap: Bitmap?,
    aura: PokemonAura,
    hat: PokemonHat,
    weather: WeatherCondition? = null,
    isMusicActive: Boolean = false,
    sizePx: Int = 128,
  ): Bitmap =
    renderCompanionBadgeFrames(
      pokemon = pokemon,
      spriteBitmap = spriteBitmap,
      aura = aura,
      hat = hat,
      weather = weather,
      isMusicActive = isMusicActive,
      isSleeping = false,
      sizePx = sizePx,
    )[2]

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
