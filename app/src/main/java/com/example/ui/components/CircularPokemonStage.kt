package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AppLanguage
import com.example.data.model.DayTimePhase
import com.example.data.model.Gen1Pokemon
import com.example.data.model.HabitatTheme
import com.example.data.model.PokemonAura
import com.example.data.model.PokemonConditionSnapshot
import com.example.data.model.PokemonHat
import com.example.data.model.ScreensaverMood
import com.example.data.model.WeatherCondition
import com.example.services.HatAndAuraRenderer
import com.example.services.PokemonSpriteService
import com.example.services.WidgetBitmapHelper
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.NothingBlack
import com.example.ui.theme.NothingChalk
import com.example.ui.theme.NothingRed
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun CircularPokemonStage(
  pokemon: Gen1Pokemon,
  habitat: HabitatTheme,
  condition: PokemonConditionSnapshot,
  aura: PokemonAura = PokemonAura.NONE,
  hat: PokemonHat = PokemonHat.NONE,
  isWild: Boolean,
  isExpanded2x2: Boolean,
  onTap: () -> Unit,
  modifier: Modifier = Modifier,
  onMoodChanged: ((ScreensaverMood) -> Unit)? = null,
) {
  val context = LocalContext.current
  val density = LocalDensity.current.density
  val strings = LocalAppStrings.current

  val initialCached = remember(pokemon.dexNumber) { PokemonSpriteService(context).loadCachedSpriteBitmap(pokemon.dexNumber) }
  val spriteBmp by produceState<Bitmap?>(initialValue = initialCached, key1 = pokemon.dexNumber) {
    value = PokemonSpriteService(context).ensureSpriteCached(pokemon.dexNumber)
  }

  val resolvedBmp =
    remember(pokemon.dexNumber, spriteBmp) {
      spriteBmp ?: WidgetBitmapHelper.renderFallbackSpriteBitmap(pokemon, 128)
    }
  val displayBmp = remember(resolvedBmp) { resolvedBmp.asImageBitmap() }

  var mood by remember(
    pokemon.dexNumber,
    isWild,
    condition.isTapReactionActive,
    condition.lowBatteryCry,
    condition.isMusicPlaying,
    condition.isNightSleep,
    condition.isColdWeather,
  ) {
    mutableStateOf(
      when {
        isWild -> ScreensaverMood.BOUNCE
        condition.isTapReactionActive -> ScreensaverMood.TAP_REACT
        condition.lowBatteryCry -> ScreensaverMood.CRY
        condition.isMusicPlaying -> ScreensaverMood.DANCE
        condition.isNightSleep -> ScreensaverMood.SLEEP
        condition.isColdWeather -> ScreensaverMood.SHIVER
        else -> ScreensaverMood.IDLE
      }
    )
  }
  var phaseProgress by remember(pokemon.dexNumber, isWild) { mutableFloatStateOf(0f) }

  LaunchedEffect(
    pokemon.dexNumber,
    isWild,
    condition.isTapReactionActive,
    condition.lowBatteryCry,
    condition.isMusicPlaying,
    condition.isNightSleep,
    condition.isColdWeather,
    condition.candidateMoods,
  ) {
    when {
      isWild -> {
        mood = ScreensaverMood.BOUNCE
        val start = System.currentTimeMillis()
        while (true) {
          withFrameMillis {
            phaseProgress = (((System.currentTimeMillis() - start) % 3_600L) / 3_600f).coerceIn(0f, 1f)
          }
        }
      }
      condition.isTapReactionActive -> {
        mood = ScreensaverMood.TAP_REACT
        val start = System.currentTimeMillis()
        while (true) {
          withFrameMillis {
            phaseProgress = (((System.currentTimeMillis() - start) % 2_800L) / 2_800f).coerceIn(0f, 1f)
          }
        }
      }
      condition.lowBatteryCry -> {
        mood = ScreensaverMood.CRY
        val start = System.currentTimeMillis()
        while (true) {
          withFrameMillis {
            phaseProgress = (((System.currentTimeMillis() - start) % 3_600L) / 3_600f).coerceIn(0f, 1f)
          }
        }
      }
      condition.isMusicPlaying -> {
        mood = ScreensaverMood.DANCE
        val start = System.currentTimeMillis()
        while (true) {
          withFrameMillis {
            phaseProgress = (((System.currentTimeMillis() - start) % 2_400L) / 2_400f).coerceIn(0f, 1f)
          }
        }
      }
      condition.isNightSleep -> {
        mood = ScreensaverMood.SLEEP
        val start = System.currentTimeMillis()
        while (true) {
          withFrameMillis {
            phaseProgress = (((System.currentTimeMillis() - start) % 5_000L) / 5_000f).coerceIn(0f, 1f)
          }
        }
      }
      else -> {
        var lastEmotion: ScreensaverMood? = null
        val pool = condition.candidateMoods.ifEmpty { listOf(ScreensaverMood.WALK, ScreensaverMood.BOUNCE, ScreensaverMood.LOOK) }
        while (true) {
          mood = ScreensaverMood.IDLE
          val idleDuration = Random.nextLong(2_600L, 4_800L)
          val idleStart = System.currentTimeMillis()
          while (true) {
            val elapsed = System.currentTimeMillis() - idleStart
            if (elapsed >= idleDuration) break
            withFrameMillis { phaseProgress = (elapsed / idleDuration.toFloat()).coerceIn(0f, 1f) }
          }

          val filtered = pool.filter { it != lastEmotion }.ifEmpty { pool }
          val nextMood = filtered[Random.nextInt(filtered.size)]
          lastEmotion = nextMood
          mood = nextMood
          val actionDuration =
            when (nextMood) {
              ScreensaverMood.SLEEP -> 4_800L
              ScreensaverMood.SPIN -> 4_000L
              ScreensaverMood.WALK -> 4_200L
              ScreensaverMood.DANCE -> 3_600L
              else -> 3_400L
            }
          val actionStart = System.currentTimeMillis()
          while (true) {
            val elapsed = System.currentTimeMillis() - actionStart
            if (elapsed >= actionDuration) break
            withFrameMillis { phaseProgress = (elapsed / actionDuration.toFloat()).coerceIn(0f, 1f) }
          }
        }
      }
    }
  }

  LaunchedEffect(mood) {
    onMoodChanged?.invoke(mood)
  }

  val localT = phaseProgress
  var offsetX = 0f
  var offsetY = 0f
  var rotY = 0f
  var rotZ = 0f
  var sx = 1f
  var sy = 1f
  var showSleepZ = false
  var showHearts = false
  var showTears = false
  var showBolt = false
  var showNotes = false
  var showFrost = false

  if (isWild) {
    val hop = abs(sin(localT * 2f * PI)).toFloat()
    offsetY = -hop * 6.5f
    offsetX = sin(localT * 2f * PI).toFloat() * 3.5f
    sy = 0.97f + hop * 0.06f
    sx = 1.03f - hop * 0.04f
  } else {
    when (mood) {
      ScreensaverMood.IDLE -> {
        val breath = sin(localT * 2f * PI).toFloat()
        offsetY = breath * 1.3f
        sx = 1f + breath * 0.012f
        sy = 1f - breath * 0.015f
        showHearts = condition.heartBoost && localT in 0.35f..0.65f
      }
      ScreensaverMood.LOVE, ScreensaverMood.TAP_REACT -> {
        val hop = abs(sin(localT * 2f * PI)).toFloat()
        offsetY = -hop * 6.5f
        rotZ = sin(localT * 2f * PI).toFloat() * 5f
        showHearts = true
      }
      ScreensaverMood.DANCE -> {
        val beat = abs(sin(localT * 4f * PI)).toFloat()
        val sway = sin(localT * 2f * PI).toFloat()
        offsetX = sway * 5f
        offsetY = -beat * 6f
        rotZ = sway * 7f
        sx = 1.02f - beat * 0.04f
        sy = 0.98f + beat * 0.05f
        showNotes = true
      }
      ScreensaverMood.CRY -> {
        offsetX = sin(localT * 8f * PI).toFloat() * 1.8f
        offsetY = 3.2f + abs(sin(localT * 2f * PI)).toFloat() * 1.2f
        sx = 1.04f
        sy = 0.92f
        rotZ = sin(localT * 2f * PI).toFloat() * 3f
        showTears = true
      }
      ScreensaverMood.CHARGE -> {
        val pulse = abs(sin(localT * 3f * PI)).toFloat()
        offsetY = -pulse * 5.5f
        sx = 1f + pulse * 0.04f
        sy = 1f - pulse * 0.03f
        showBolt = true
        showHearts = true
      }
      ScreensaverMood.SHIVER -> {
        offsetX = sin(localT * 12f * PI).toFloat() * 2.2f
        offsetY = 2.2f
        sx = 0.95f
        sy = 0.96f
        showFrost = true
      }
      ScreensaverMood.WALK -> {
        offsetX = sin(localT * 2f * PI).toFloat() * 6.5f
        offsetY = -abs(sin(localT * 4f * PI)).toFloat() * 3f
        rotZ = sin(localT * 4f * PI).toFloat() * 3.5f
      }
      ScreensaverMood.BOUNCE -> {
        val arc = sin(localT * 2f * PI).toFloat()
        if (arc >= 0f) {
          offsetY = -arc * 8.5f
          sx = 1f - arc * 0.05f
          sy = 1f + arc * 0.06f
        } else {
          offsetY = abs(arc) * 2.5f
          sx = 1.05f
          sy = 0.94f
        }
      }
      ScreensaverMood.SPIN -> {
        rotY = localT * 360f
        offsetY = -sin(localT * PI).toFloat() * 3.5f
      }
      ScreensaverMood.LOOK -> {
        sx = if (localT < 0.5f) 1f else -1f
        val breath = sin(localT * 4f * PI).toFloat()
        offsetY = breath * 1.5f
      }
      ScreensaverMood.SLEEP -> {
        val breath = sin(localT * 2f * PI).toFloat()
        offsetY = 3.5f
        sx = 1.03f + breath * 0.02f
        sy = 0.93f - breath * 0.02f
        showSleepZ = true
      }
    }
  }

  val isLightOnDark = habitat.isLight && !condition.isNightSleep
  val dotGridColor = if (isLightOnDark) Color(0x20111214) else Color(0x1EFFFFFF)

  Box(
    modifier =
      modifier
        .clip(CircleShape)
        .background(Brush.verticalGradient(listOf(Color(habitat.bgTopHex), Color(habitat.bgBottomHex))))
        .clickable(onClick = onTap)
        .testTag("circular_poke_widget_stage"),
    contentAlignment = Alignment.Center,
  ) {
    // 1. Strict inner clipped stage (77% diameter -> completely inside battery charge halo)
    Box(
      modifier =
        Modifier
          .fillMaxSize(0.77f)
          .clip(CircleShape),
      contentAlignment = Alignment.Center,
    ) {
      Canvas(modifier = Modifier.fillMaxSize()) {
        drawCircle(
          brush =
            Brush.radialGradient(
              colors = listOf(Color(habitat.centerGlowHex), Color.Transparent),
              center = Offset(size.width / 2f, size.height * 0.52f),
              radius = size.minDimension * 0.48f,
            ),
        )

        val tint =
          when (condition.timePhase) {
            DayTimePhase.NIGHT -> Color(0x58070B22)
            DayTimePhase.MORNING -> Color(0x16FFAA55)
            DayTimePhase.EVENING -> Color(0x242A1748)
            DayTimePhase.DAY -> Color.Transparent
          }
        if (tint != Color.Transparent) {
          drawCircle(color = tint)
        }

        val stepX = size.width / 7f
        val stepY = size.height / 7f
        var gy = stepY
        while (gy < size.height - stepY * 0.4f) {
          var gx = stepX
          while (gx < size.width - stepX * 0.4f) {
            drawCircle(color = dotGridColor, radius = 1.15f * density, center = Offset(gx, gy))
            gx += stepX
          }
          gy += stepY
        }

        if (condition.timePhase == DayTimePhase.NIGHT) {
          drawCircle(Color(0xDDFEF08A), size.minDimension * 0.016f, Offset(size.width * 0.72f, size.height * 0.21f))
          drawCircle(Color(0xDDFEF08A), size.minDimension * 0.012f, Offset(size.width * 0.56f, size.height * 0.16f))
          drawCircle(Color(0xCCFDE68A), size.minDimension * 0.062f, Offset(size.width * 0.24f, size.height * 0.22f))
          drawCircle(Color(0xFF0A0D1E), size.minDimension * 0.054f, Offset(size.width * 0.27f, size.height * 0.205f))
        } else if (condition.weather.condition == WeatherCondition.CLEAR) {
          drawCircle(Color(0x77FBBF24), size.minDimension * 0.072f, Offset(size.width * 0.22f, size.height * 0.20f))
        }

        when (condition.weather.condition) {
          WeatherCondition.RAIN, WeatherCondition.STORM -> {
            val phaseShift = localT * size.height
            for (i in 0 until 7) {
              val rx = ((i * 29f + phaseShift * 0.5f) % size.width)
              val ry = ((i * 37f + phaseShift) % size.height)
              drawLine(
                color = Color(0xCC60A5FA),
                start = Offset(rx, ry),
                end = Offset(rx - size.width * 0.045f, ry + size.height * 0.10f),
                strokeWidth = 1.7f * density,
              )
            }
          }
          WeatherCondition.SNOW -> {
            val phaseShift = localT * size.height
            for (i in 0 until 8) {
              val sxPos = ((i * 23f + phaseShift * 0.2f) % size.width)
              val syPos = ((i * 31f + phaseShift * 0.7f) % size.height)
              drawCircle(
                color = Color(0xEEF8FAFC),
                radius = 1.9f * density,
                center = Offset(sxPos, syPos),
              )
            }
          }
          else -> Unit
        }

        val shadowScale = (1f + offsetY / 36f).coerceIn(0.65f, 1.12f)
        drawOval(
          color = if (isWild) Color(0x55D71921) else Color(0x44000000),
          topLeft =
            Offset(
              size.width * 0.5f + offsetX * density - size.width * 0.21f * shadowScale,
              size.height * 0.80f,
            ),
          size = Size(size.width * 0.42f * shadowScale, size.height * 0.08f * shadowScale),
        )

        if (!isWild && aura != PokemonAura.NONE) {
          drawIntoCanvas { canvas ->
            HatAndAuraRenderer.drawPokemonAura(
              canvas = canvas.nativeCanvas,
              cx = size.width * 0.5f + offsetX * density,
              cy = size.height * 0.54f + offsetY * density,
              radius = size.minDimension * 0.40f,
              aura = aura,
              phase = localT,
            )
          }
        }

        if (showTears) {
          val fall = (localT * size.height * 0.14f) % (size.height * 0.10f)
          drawCircle(Color(0xFF38BDF8), size.minDimension * 0.030f, Offset(size.width * 0.36f, size.height * 0.52f + fall))
          drawCircle(Color(0xFF38BDF8), size.minDimension * 0.030f, Offset(size.width * 0.64f, size.height * 0.54f + fall))
        }

        if (showFrost) {
          val brr = (localT * size.height * 0.06f) % (size.height * 0.05f)
          drawCircle(Color(0xBB7DD3FC), size.minDimension * 0.025f, Offset(size.width * 0.20f, size.height * 0.44f - brr))
          drawCircle(Color(0xBB7DD3FC), size.minDimension * 0.025f, Offset(size.width * 0.80f, size.height * 0.46f - brr))
        }

        if (showBolt) {
          val cx = size.width * 0.78f
          val cy = size.height * 0.24f
          val sz = size.minDimension * 0.09f
          val bolt =
            Path().apply {
              moveTo(cx + sz * 0.1f, cy - sz * 0.7f)
              lineTo(cx - sz * 0.45f, cy + sz * 0.05f)
              lineTo(cx, cy + sz * 0.05f)
              lineTo(cx - sz * 0.18f, cy + sz * 0.7f)
              lineTo(cx + sz * 0.45f, cy - sz * 0.08f)
              lineTo(cx, cy - sz * 0.08f)
              close()
            }
          drawPath(bolt, Color(0xFFFACC15))
        }
      }

      // Slightly smaller companion box so head + hats stay well inside ring clearance
      val boxFraction = if (!isWild && hat != PokemonHat.NONE) 0.68f else 0.72f
      val hatShiftY = if (!isWild && hat != PokemonHat.NONE) 5f * density else 0f
      Box(
        modifier =
          Modifier
            .fillMaxSize(boxFraction)
            .graphicsLayer {
              translationX = offsetX * density
              translationY = offsetY * density + hatShiftY
              rotationY = rotY
              rotationZ = rotZ
              scaleX = sx
              scaleY = sy
              cameraDistance = 14f * density
            },
        contentAlignment = Alignment.Center,
      ) {
        Image(
          bitmap = displayBmp,
          contentDescription = pokemon.displayName(strings.lang),
          filterQuality = FilterQuality.None,
          modifier = Modifier.fillMaxSize(),
        )

        if ((!isWild && hat != PokemonHat.NONE) || showSleepZ) {
          Canvas(modifier = Modifier.fillMaxSize()) {
            val halfBox = size.minDimension * 0.5f
            if (!isWild && hat != PokemonHat.NONE) {
              drawIntoCanvas { canvas ->
                canvas.nativeCanvas.save()
                canvas.nativeCanvas.translate(size.width * 0.5f, size.height * 0.5f)
                HatAndAuraRenderer.drawIndividualPixelHat(
                  canvas = canvas.nativeCanvas,
                  pokemon = pokemon,
                  spriteBitmap = resolvedBmp,
                  drawBoxHalfSize = halfBox,
                  hat = hat,
                )
                canvas.nativeCanvas.restore()
              }
            }
            if (showSleepZ) {
              val eyeColor = if (isLightOnDark) NothingBlack else NothingChalk
              drawArc(
                color = eyeColor,
                startAngle = 15f,
                sweepAngle = 150f,
                useCenter = false,
                topLeft = Offset(size.width * 0.5f - halfBox * 0.38f, size.height * 0.5f - halfBox * 0.22f),
                size = Size(halfBox * 0.26f, halfBox * 0.18f),
                style = Stroke(width = 2.0f * density),
              )
              drawArc(
                color = eyeColor,
                startAngle = 15f,
                sweepAngle = 150f,
                useCenter = false,
                topLeft = Offset(size.width * 0.5f + halfBox * 0.12f, size.height * 0.5f - halfBox * 0.22f),
                size = Size(halfBox * 0.26f, halfBox * 0.18f),
                style = Stroke(width = 2.0f * density),
              )
            }
          }
        }
      }

      if (showSleepZ) {
        val zRise = (localT * 6f) % 6f
        val zStr =
          when (((localT * 3f).toInt()) % 3) {
            0 -> "z"
            1 -> "zZ"
            else -> "Zzz"
          }
        Text(
          text = zStr,
          fontFamily = MonoFontFamily,
          fontWeight = FontWeight.Bold,
          fontSize = if (isExpanded2x2) 11.sp else 8.sp,
          color = Color(0xFFFDE68A),
          modifier =
            Modifier
              .align(Alignment.TopEnd)
              .padding(top = if (isExpanded2x2) 10.dp else 4.dp, end = if (isExpanded2x2) 12.dp else 5.dp)
              .offset(y = (-zRise).dp),
        )
      }

      if (showNotes) {
        val noteRise = (localT * 7f) % 7f
        Text(
          text = "♪",
          fontSize = if (isExpanded2x2) 13.sp else 9.sp,
          color = Color(0xFF22D3EE),
          modifier =
            Modifier
              .align(Alignment.TopStart)
              .padding(top = if (isExpanded2x2) 10.dp else 4.dp, start = if (isExpanded2x2) 12.dp else 5.dp)
              .offset(y = (-noteRise).dp),
        )
        Text(
          text = "♫",
          fontSize = if (isExpanded2x2) 12.sp else 8.sp,
          color = Color(0xFFF472B6),
          modifier =
            Modifier
              .align(Alignment.TopEnd)
              .padding(top = if (isExpanded2x2) 10.dp else 4.dp, end = if (isExpanded2x2) 12.dp else 5.dp)
              .offset(y = (-(7f - noteRise)).dp),
        )
      }

      if (showHearts) {
        val hRise = (localT * 5f) % 5f
        Text(
          text = "♥",
          fontSize = if (isExpanded2x2) 12.sp else 9.sp,
          color = Color(0xFFFF3B5C),
          modifier =
            Modifier
              .align(Alignment.TopEnd)
              .padding(top = if (isExpanded2x2) 10.dp else 4.dp, end = if (isExpanded2x2) 12.dp else 5.dp)
              .offset(y = (-hRise).dp),
        )
      }

      val bottomBadge: String? =
        when {
          isWild -> strings.wildBadgeShort
          condition.evolutionReadyCount > 0 -> strings.evoBadgeShort
          condition.isMusicPlaying -> "♪ ${condition.batteryPercent}%"
          isExpanded2x2 -> "${condition.weather.condition.badge} ${condition.batteryPercent}%"
          else -> null
        }

      if (bottomBadge != null) {
        val bg =
          when {
            isWild -> NothingRed
            condition.evolutionReadyCount > 0 -> Color(0xFFF5B400)
            else -> Color(0xCC0B0C0E)
          }
        val fg = if (condition.evolutionReadyCount > 0) NothingBlack else NothingChalk
        Surface(
          shape = RoundedCornerShape(10.dp),
          color = bg,
          modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = if (isExpanded2x2) 3.dp else 1.dp),
        ) {
          Text(
            text = bottomBadge,
            fontFamily = MonoFontFamily,
            fontSize = if (isExpanded2x2) 8.sp else 6.sp,
            fontWeight = FontWeight.Bold,
            color = fg,
            modifier = Modifier.padding(horizontal = if (isExpanded2x2) 7.dp else 4.dp, vertical = 1.dp),
          )
        }
      }
    }

    // 2. Outer Luminous Battery Charge Progress Ring (unobstructed & never touched by effects)
    Canvas(modifier = Modifier.fillMaxSize()) {
      val strokeW = (size.minDimension * 0.038f).coerceAtLeast(3.2.dp.toPx())
      val inset = strokeW * 1.35f
      val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
      drawArc(
        color = if (isLightOnDark) Color(0x22111214) else Color(0x26FFFFFF),
        startAngle = 0f,
        sweepAngle = 360f,
        useCenter = false,
        topLeft = Offset(inset, inset),
        size = arcSize,
        style = Stroke(width = strokeW * 0.9f),
      )

      val arcColor =
        when {
          isWild -> Color(0xFFFF3B30)
          condition.evolutionReadyCount > 0 -> Color(0xFFFFD60A)
          condition.isCharging -> Color(0xFF30D158)
          condition.batteryPercent < 30 -> Color(0xFFFF453A)
          condition.batteryPercent > 60 -> Color(0xFF22E58A)
          else -> Color(0xFF64D2FF)
        }
      val sweep = 360f * (condition.batteryPercent.coerceIn(2, 100) / 100f)
      drawArc(
        color = arcColor.copy(alpha = 0.22f),
        startAngle = -90f,
        sweepAngle = sweep,
        useCenter = false,
        topLeft = Offset(inset, inset),
        size = arcSize,
        style = Stroke(width = strokeW * 2.4f, cap = StrokeCap.Round),
      )
      drawArc(
        color = arcColor.copy(alpha = 0.44f),
        startAngle = -90f,
        sweepAngle = sweep,
        useCenter = false,
        topLeft = Offset(inset, inset),
        size = arcSize,
        style = Stroke(width = strokeW * 1.45f, cap = StrokeCap.Round),
      )
      drawArc(
        color = arcColor,
        startAngle = -90f,
        sweepAngle = sweep,
        useCenter = false,
        topLeft = Offset(inset, inset),
        size = arcSize,
        style = Stroke(width = strokeW, cap = StrokeCap.Round),
      )
    }
  }
}
