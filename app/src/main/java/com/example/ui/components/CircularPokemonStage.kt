package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.DayTimePhase
import com.example.data.model.Gen1Pokemon
import com.example.data.model.HabitatTheme
import com.example.data.model.PokemonConditionSnapshot
import com.example.data.model.ScreensaverMood
import com.example.data.model.WeatherCondition
import com.example.services.PokemonSpriteService
import com.example.services.WidgetBitmapHelper
import com.example.ui.theme.DotMatrixFontFamily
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
  isWild: Boolean,
  isJustCaught: Boolean,
  isExpanded2x2: Boolean,
  onTap: () -> Unit,
  modifier: Modifier = Modifier,
  onMoodChanged: ((ScreensaverMood) -> Unit)? = null,
) {
  val context = LocalContext.current
  val density = LocalDensity.current.density

  val spriteBmp by produceState<Bitmap?>(initialValue = null, key1 = pokemon.dexNumber) {
    value = PokemonSpriteService(context).ensureSpriteCached(pokemon.dexNumber)
  }

  val displayBmp =
    remember(pokemon.dexNumber, spriteBmp) {
      (spriteBmp ?: WidgetBitmapHelper.renderFallbackSpriteBitmap(pokemon, 120)).asImageBitmap()
    }

  var mood by remember(pokemon.dexNumber, isWild, isJustCaught, condition.isTapReactionActive, condition.lowBatteryCry, condition.isNightSleep) {
    mutableStateOf(
      when {
        isWild -> ScreensaverMood.JUMP
        isJustCaught -> ScreensaverMood.LOVE
        condition.isTapReactionActive -> ScreensaverMood.TAP_REACT
        condition.lowBatteryCry -> ScreensaverMood.CRY
        condition.isNightSleep -> ScreensaverMood.SLEEP
        else -> ScreensaverMood.IDLE
      }
    )
  }
  var phaseProgress by remember(pokemon.dexNumber, isWild) { mutableFloatStateOf(0f) }

  LaunchedEffect(
    pokemon.dexNumber,
    isWild,
    isJustCaught,
    condition.isTapReactionActive,
    condition.lowBatteryCry,
    condition.isNightSleep,
    condition.candidateMoods,
  ) {
    when {
      isWild -> {
        mood = ScreensaverMood.JUMP
        val start = System.currentTimeMillis()
        while (true) {
          withFrameMillis {
            phaseProgress = (((System.currentTimeMillis() - start) % 4_200L) / 4_200f).coerceIn(0f, 1f)
          }
        }
      }
      isJustCaught || condition.isTapReactionActive -> {
        mood = if (isJustCaught) ScreensaverMood.LOVE else ScreensaverMood.TAP_REACT
        val start = System.currentTimeMillis()
        while (true) {
          withFrameMillis {
            phaseProgress = (((System.currentTimeMillis() - start) % 3_200L) / 3_200f).coerceIn(0f, 1f)
          }
        }
      }
      condition.lowBatteryCry -> {
        mood = ScreensaverMood.CRY
        val start = System.currentTimeMillis()
        while (true) {
          withFrameMillis {
            phaseProgress = (((System.currentTimeMillis() - start) % 4_000L) / 4_000f).coerceIn(0f, 1f)
          }
        }
      }
      condition.isNightSleep -> {
        mood = ScreensaverMood.SLEEP
        val start = System.currentTimeMillis()
        while (true) {
          withFrameMillis {
            phaseProgress = (((System.currentTimeMillis() - start) % 5_200L) / 5_200f).coerceIn(0f, 1f)
          }
        }
      }
      else -> {
        var lastEmotion: ScreensaverMood? = null
        val pool = condition.candidateMoods.ifEmpty { listOf(ScreensaverMood.WALK, ScreensaverMood.PLAY) }
        while (true) {
          mood = ScreensaverMood.IDLE
          val idleDuration = Random.nextLong(3_200L, 6_200L)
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
              ScreensaverMood.SPIN -> 4_300L
              ScreensaverMood.WALK -> 4_200L
              ScreensaverMood.LOVE, ScreensaverMood.CHARGE, ScreensaverMood.TAP_REACT -> 3_800L
              else -> 3_600L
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

  if (isWild) {
    val hop = abs(sin(localT * 2f * PI)).toFloat()
    offsetY = -hop * 10f
    offsetX = sin(localT * 2f * PI).toFloat() * 4f
    sy = 0.96f + hop * 0.08f
    sx = 1.04f - hop * 0.06f
  } else {
    when (mood) {
      ScreensaverMood.IDLE -> {
        val breath = sin(localT * 2f * PI).toFloat()
        offsetY = breath * 1.6f
        sx = 1f + breath * 0.012f
        sy = 1f - breath * 0.018f
        showHearts = condition.heartBoost && localT in 0.40f..0.60f
      }
      ScreensaverMood.LOVE, ScreensaverMood.TAP_REACT -> {
        val hop = abs(sin(localT * 2f * PI)).toFloat()
        offsetY = -hop * 9f
        rotZ = sin(localT * 2f * PI).toFloat() * 6f
        showHearts = true
      }
      ScreensaverMood.CRY -> {
        offsetX = sin(localT * 6f * PI).toFloat() * 2f
        offsetY = 4f + abs(sin(localT * 2f * PI)).toFloat() * 1.5f
        sx = 1.04f
        sy = 0.92f
        rotZ = sin(localT * 2f * PI).toFloat() * 3f
        showTears = true
      }
      ScreensaverMood.CHARGE -> {
        val pulse = abs(sin(localT * 3f * PI)).toFloat()
        offsetY = -pulse * 7f
        sx = 1f + pulse * 0.05f
        sy = 1f - pulse * 0.04f
        showBolt = true
        showHearts = true
      }
      ScreensaverMood.SHIVER -> {
        offsetX = sin(localT * 8f * PI).toFloat() * 2.5f
        offsetY = 3f
        sx = 0.95f
        sy = 0.96f
      }
      ScreensaverMood.WALK -> {
        offsetX = sin(localT * 2f * PI).toFloat() * 9f
        offsetY = -abs(sin(localT * 4f * PI)).toFloat() * 4f
        rotZ = sin(localT * 4f * PI).toFloat() * 4f
      }
      ScreensaverMood.JUMP -> {
        val arc = sin(localT * 2f * PI).toFloat()
        if (arc >= 0f) {
          offsetY = -arc * 14f
          sx = 1f - arc * 0.06f
          sy = 1f + arc * 0.07f
        } else {
          offsetY = abs(arc) * 3f
          sx = 1.07f
          sy = 0.92f
        }
      }
      ScreensaverMood.SPIN -> {
        rotY = localT * 360f
        offsetY = -sin(localT * PI).toFloat() * 5f
      }
      ScreensaverMood.PLAY -> {
        rotZ = sin(localT * 3f * PI).toFloat() * 8f
        offsetY = -abs(sin(localT * 3f * PI)).toFloat() * 5f
        offsetX = sin(localT * 2f * PI).toFloat() * 4f
        if (condition.heartBoost) showHearts = true
      }
      ScreensaverMood.SLEEP -> {
        val breath = sin(localT * 2f * PI).toFloat()
        offsetY = 4f
        sx = 1.03f + breath * 0.025f
        sy = 0.92f - breath * 0.025f
        showSleepZ = true
      }
    }
  }

  val ringColor =
    when {
      isWild -> NothingRed
      condition.evolutionReadyCount > 0 -> Color(0xFFF5B400)
      condition.lowBatteryCry -> Color(0xFFE53935)
      condition.isCharging -> Color(0xFF00C896)
      condition.isTapReactionActive -> Color(0xFFFF4D54)
      habitat == HabitatTheme.NOTHING_PAPER -> Color(0x33111214)
      else -> Color(0x44F3F3F1)
    }

  val dotGridColor = if (habitat == HabitatTheme.NOTHING_PAPER) Color(0x22111214) else Color(0x1EFFFFFF)

  Box(
    modifier =
      modifier
        .clip(CircleShape)
        .background(Brush.verticalGradient(listOf(Color(habitat.bgTopHex), Color(habitat.bgBottomHex))))
        .border(BorderStroke(3.dp, ringColor), CircleShape)
        .clickable(onClick = onTap)
        .testTag("circular_poke_widget_stage"),
    contentAlignment = Alignment.Center,
  ) {
    // Atmospheric overlay, matrix grid, weather, shadow, and emotional particles
    Canvas(modifier = Modifier.fillMaxSize()) {
      val tint =
        when (condition.timePhase) {
          DayTimePhase.NIGHT -> Color(0x48070B1E)
          DayTimePhase.MORNING -> Color(0x1AFFAA55)
          DayTimePhase.EVENING -> Color(0x26291642)
          DayTimePhase.DAY -> Color.Transparent
        }
      if (tint != Color.Transparent) {
        drawCircle(color = tint)
      }

      val stepX = size.width / 8f
      val stepY = size.height / 8f
      var gy = stepY
      while (gy < size.height - stepY * 0.4f) {
        var gx = stepX
        while (gx < size.width - stepX * 0.4f) {
          drawCircle(color = dotGridColor, radius = 1.3f * density, center = Offset(gx, gy))
          gx += stepX
        }
        gy += stepY
      }

      if (condition.timePhase == DayTimePhase.NIGHT) {
        drawCircle(
          color = Color(0xCCFDE68A),
          radius = size.minDimension * 0.055f,
          center = Offset(size.width * 0.22f, size.height * 0.22f),
        )
        drawCircle(
          color = Color(0xFF0A0D1D),
          radius = size.minDimension * 0.048f,
          center = Offset(size.width * 0.245f, size.height * 0.205f),
        )
      } else if (condition.weather.condition == WeatherCondition.CLEAR) {
        drawCircle(
          color = Color(0x55FBBF24),
          radius = size.minDimension * 0.075f,
          center = Offset(size.width * 0.20f, size.height * 0.20f),
        )
      }

      when (condition.weather.condition) {
        WeatherCondition.RAIN, WeatherCondition.STORM -> {
          val phaseShift = localT * size.height
          for (i in 0 until 7) {
            val rx = ((i * 29f + phaseShift * 0.5f) % size.width)
            val ry = ((i * 37f + phaseShift) % size.height)
            drawLine(
              color = Color(0xAA60A5FA),
              start = Offset(rx, ry),
              end = Offset(rx - size.width * 0.04f, ry + size.height * 0.09f),
              strokeWidth = 1.8f * density,
            )
          }
        }
        WeatherCondition.SNOW -> {
          val phaseShift = localT * size.height
          for (i in 0 until 8) {
            val sxPos = ((i * 23f + phaseShift * 0.2f) % size.width)
            val syPos = ((i * 31f + phaseShift * 0.7f) % size.height)
            drawCircle(
              color = Color(0xDDF3F3F1),
              radius = 2f * density,
              center = Offset(sxPos, syPos),
            )
          }
        }
        else -> Unit
      }

      // Ground shadow
      val shadowScale = (1f + offsetY / 36f).coerceIn(0.60f, 1.15f)
      drawOval(
        color = if (isWild) Color(0x55D71921) else Color(0x44000000),
        topLeft =
          Offset(
            size.width * 0.5f + offsetX * density - size.width * 0.22f * shadowScale,
            size.height * 0.82f,
          ),
        size = Size(size.width * 0.44f * shadowScale, size.height * 0.08f * shadowScale),
      )

      // Pixel Tears when battery < 30%
      if (showTears) {
        val fall = (localT * size.height * 0.14f) % (size.height * 0.10f)
        drawCircle(
          color = Color(0xFF4FC3F7),
          radius = size.minDimension * 0.028f,
          center = Offset(size.width * 0.36f, size.height * 0.52f + fall),
        )
        drawCircle(
          color = Color(0xFF4FC3F7),
          radius = size.minDimension * 0.028f,
          center = Offset(size.width * 0.64f, size.height * 0.54f + fall),
        )
      }

      // Charging Lightning Bolt
      if (showBolt) {
        val cx = size.width * 0.76f
        val cy = size.height * 0.24f
        val sz = size.minDimension * 0.085f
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

    // Large Pokémon Sprite (~75% of circle diameter!)
    Image(
      bitmap = displayBmp,
      contentDescription = pokemon.nameRu,
      filterQuality = FilterQuality.None,
      modifier =
        Modifier
          .fillMaxSize(0.75f)
          .graphicsLayer {
            translationX = offsetX * density
            translationY = offsetY * density
            rotationY = rotY
            rotationZ = rotZ
            scaleX = sx
            scaleY = sy
            cameraDistance = 14f * density
          },
    )

    if (showSleepZ) {
      val zRise = (localT * 8f) % 8f
      val zStr =
        when (((localT * 3f).toInt()) % 3) {
          0 -> "z"
          1 -> "zZ"
          else -> "Zzz"
        }
      Text(
        text = zStr,
        fontFamily = DotMatrixFontFamily,
        fontSize = if (isExpanded2x2) 11.sp else 8.sp,
        color = if (habitat == HabitatTheme.NOTHING_PAPER && !condition.isNightSleep) NothingBlack else NothingChalk,
        modifier =
          Modifier
            .align(Alignment.TopEnd)
            .padding(top = if (isExpanded2x2) 16.dp else 8.dp, end = if (isExpanded2x2) 18.dp else 8.dp)
            .offset(y = (-zRise).dp),
      )
    }

    if (showHearts) {
      val hRise = (localT * 7f) % 7f
      Text(
        text = "♥",
        fontSize = if (isExpanded2x2) 15.sp else 11.sp,
        color = Color(0xFFFF3B5C),
        modifier =
          Modifier
            .align(Alignment.TopEnd)
            .padding(top = if (isExpanded2x2) 16.dp else 7.dp, end = if (isExpanded2x2) 18.dp else 7.dp)
            .offset(y = (-hRise).dp),
      )
    }

    if (isExpanded2x2) {
      Surface(
        shape = RoundedCornerShape(9.dp),
        color = Color(0xBB0B0C0E),
        modifier = Modifier.align(Alignment.TopCenter).padding(top = 7.dp),
      ) {
        Text(
          text = pokemon.nameRu.take(10).uppercase(),
          fontFamily = MonoFontFamily,
          fontSize = 8.sp,
          fontWeight = FontWeight.Bold,
          color = NothingChalk,
          modifier = Modifier.padding(horizontal = 7.dp, vertical = 1.dp),
        )
      }
    }

    val bottomBadge: String? =
      when {
        isWild -> "ЛОВИ!"
        isJustCaught -> "ПОЙМАН!"
        condition.isTapReactionActive -> "♥ ДРУЖБА"
        condition.evolutionReadyCount > 0 -> "ЭВО!"
        isExpanded2x2 -> "${condition.weather.condition.badge} ${condition.batteryPercent}%"
        else -> null
      }

    if (bottomBadge != null) {
      val bg =
        when {
          isWild -> NothingRed
          isJustCaught -> NothingChalk
          condition.evolutionReadyCount > 0 -> Color(0xFFF5B400)
          condition.isTapReactionActive -> Color(0xFFFF3B5C)
          else -> Color(0xCC0B0C0E)
        }
      val fg = if (isJustCaught || condition.evolutionReadyCount > 0) NothingBlack else NothingChalk
      Surface(
        shape = RoundedCornerShape(10.dp),
        color = bg,
        modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = if (isExpanded2x2) 8.dp else 4.dp),
      ) {
        Text(
          text = bottomBadge,
          fontFamily = MonoFontFamily,
          fontSize = if (isExpanded2x2) 9.sp else 7.sp,
          fontWeight = FontWeight.Bold,
          color = fg,
          modifier = Modifier.padding(horizontal = if (isExpanded2x2) 8.dp else 5.dp, vertical = 1.dp),
        )
      }
    }
  }
}
