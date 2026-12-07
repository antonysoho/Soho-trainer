package com.example.services

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import com.example.data.model.PokemonAura
import com.example.data.model.PokemonHat
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Pure Android Canvas renderer for collectible Auras and equippable Hats.
 * Used identically by both the circular home-screen widget (24-frame RemoteViews bitmaps)
 * and the in-app circular/preview renders.
 */
object HatAndAuraRenderer {

  fun drawPokemonAura(
    canvas: Canvas,
    cx: Float,
    cy: Float,
    radius: Float,
    aura: PokemonAura,
    phase: Float,
  ) {
    if (aura == PokemonAura.NONE) return

    val primary = aura.primaryHex.toInt()
    val secondary = aura.secondaryHex.toInt()
    val pulse = 0.88f + 0.16f * sin(phase * 2f * PI).toFloat()

    // Soft radial aura glow behind sprite
    val glowPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader =
          RadialGradient(
            cx,
            cy,
            radius * 1.18f * pulse,
            intArrayOf(withAlpha(primary, 130), withAlpha(secondary, 65), 0x00000000),
            floatArrayOf(0.25f, 0.68f, 1.0f),
            Shader.TileMode.CLAMP,
          )
      }
    canvas.drawCircle(cx, cy, radius * 1.18f * pulse, glowPaint)

    // Crisp outer rotating energy ring
    val ringPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = withAlpha(primary, 200)
        style = Paint.Style.STROKE
        strokeWidth = (radius * 0.08f).coerceAtLeast(1.4f)
      }
    val ringRadius = radius * (0.90f + 0.05f * sin(phase * 2f * PI).toFloat())
    canvas.drawCircle(cx, cy, ringRadius, ringPaint)

    // Orbiting energy sparkles (4 points)
    val sparkPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    val count = if (aura == PokemonAura.SHINY_PRISM) 6 else 4
    for (i in 0 until count) {
      val angle = phase * 2f * PI.toFloat() + (i * 2f * PI.toFloat() / count)
      val sx = cx + cos(angle) * ringRadius
      val sy = cy + sin(angle) * ringRadius
      sparkPaint.color = if (i % 2 == 0) secondary else primary
      val starSize = radius * (0.09f + 0.04f * sin((phase + i * 0.25f) * 2f * PI).toFloat())
      drawFourPointStar(canvas, sx, sy, starSize, sparkPaint)
    }
  }

  /**
   * Draws the selected hat centered on top of the Pokémon sprite head
   * inside the sprite's translated/rotated/scaled Canvas coordinate system.
   */
  fun drawPokemonHat(
    canvas: Canvas,
    headX: Float,
    headY: Float,
    hatWidth: Float,
    hat: PokemonHat,
  ) {
    if (hat == PokemonHat.NONE) return
    val p = Paint(Paint.ANTI_ALIAS_FLAG)
    val stroke =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF101114.toInt()
        style = Paint.Style.STROKE
        strokeWidth = (hatWidth * 0.055f).coerceAtLeast(1f)
      }

    when (hat) {
      PokemonHat.NONE -> Unit

      PokemonHat.TRAINER_CAP -> {
        val h = hatWidth * 0.46f
        // Red crown dome
        p.color = 0xFFD71921.toInt()
        val dome = RectF(headX - hatWidth * 0.48f, headY - h * 0.9f, headX + hatWidth * 0.48f, headY + h * 0.35f)
        canvas.drawArc(dome, 180f, 180f, true, p)
        // White front panel
        p.color = 0xFFF3F3F1.toInt()
        val front = RectF(headX - hatWidth * 0.24f, headY - h * 0.72f, headX + hatWidth * 0.24f, headY - h * 0.02f)
        canvas.drawArc(front, 180f, 180f, true, p)
        // Visor brim
        p.color = 0xFFB01218.toInt()
        canvas.drawRoundRect(
          RectF(headX - hatWidth * 0.56f, headY - h * 0.14f, headX + hatWidth * 0.50f, headY + h * 0.08f),
          hatWidth * 0.08f,
          hatWidth * 0.08f,
          p,
        )
        // Tiny green Kanto Pokéball emblem
        p.color = 0xFF22C55E.toInt()
        canvas.drawArc(
          RectF(headX - hatWidth * 0.10f, headY - h * 0.44f, headX + hatWidth * 0.10f, headY - h * 0.24f),
          180f,
          180f,
          true,
          p,
        )
      }

      PokemonHat.CLOWN_HAT -> {
        val h = hatWidth * 0.68f
        // Left yellow lobe
        p.color = 0xFFFACC15.toInt()
        val leftPath = Path().apply {
          moveTo(headX - hatWidth * 0.45f, headY)
          lineTo(headX - hatWidth * 0.28f, headY - h * 0.72f)
          lineTo(headX, headY - h * 0.18f)
          close()
        }
        canvas.drawPath(leftPath, p)
        canvas.drawPath(leftPath, stroke)

        // Right cyan lobe
        p.color = 0xFF38BDF8.toInt()
        val rightPath = Path().apply {
          moveTo(headX + hatWidth * 0.45f, headY)
          lineTo(headX + hatWidth * 0.28f, headY - h * 0.72f)
          lineTo(headX, headY - h * 0.18f)
          close()
        }
        canvas.drawPath(rightPath, p)
        canvas.drawPath(rightPath, stroke)

        // Center crimson cone
        p.color = 0xFFD71921.toInt()
        val midPath = Path().apply {
          moveTo(headX - hatWidth * 0.26f, headY)
          lineTo(headX, headY - h)
          lineTo(headX + hatWidth * 0.26f, headY)
          close()
        }
        canvas.drawPath(midPath, p)
        canvas.drawPath(midPath, stroke)

        // Fluffy pompoms
        p.color = 0xFFF3F3F1.toInt()
        canvas.drawCircle(headX, headY - h, hatWidth * 0.10f, p)
        canvas.drawCircle(headX - hatWidth * 0.28f, headY - h * 0.74f, hatWidth * 0.08f, p)
        canvas.drawCircle(headX + hatWidth * 0.28f, headY - h * 0.74f, hatWidth * 0.08f, p)
      }

      PokemonHat.HEADPHONES -> {
        val archPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
          color = 0xFF2B2D33.toInt()
          style = Paint.Style.STROKE
          strokeWidth = (hatWidth * 0.14f).coerceAtLeast(2f)
        }
        val archRect = RectF(
          headX - hatWidth * 0.56f,
          headY - hatWidth * 0.38f,
          headX + hatWidth * 0.56f,
          headY + hatWidth * 0.60f,
        )
        canvas.drawArc(archRect, 195f, 150f, false, archPaint)

        // Ear cups (left and right)
        p.color = 0xFF17181C.toInt()
        val cupW = hatWidth * 0.20f
        val cupH = hatWidth * 0.34f
        canvas.drawRoundRect(
          RectF(headX - hatWidth * 0.65f, headY + hatWidth * 0.04f, headX - hatWidth * 0.45f, headY + hatWidth * 0.04f + cupH),
          cupW * 0.4f,
          cupW * 0.4f,
          p,
        )
        canvas.drawRoundRect(
          RectF(headX + hatWidth * 0.45f, headY + hatWidth * 0.04f, headX + hatWidth * 0.65f, headY + hatWidth * 0.04f + cupH),
          cupW * 0.4f,
          cupW * 0.4f,
          p,
        )
        // Signature Nothing Red dot on ear cups
        p.color = 0xFFD71921.toInt()
        canvas.drawCircle(headX - hatWidth * 0.55f, headY + hatWidth * 0.20f, hatWidth * 0.055f, p)
        canvas.drawCircle(headX + hatWidth * 0.55f, headY + hatWidth * 0.20f, hatWidth * 0.055f, p)
      }

      PokemonHat.SANTA_HAT -> {
        val h = hatWidth * 0.62f
        p.color = 0xFFD71921.toInt()
        val cone = Path().apply {
          moveTo(headX - hatWidth * 0.44f, headY - h * 0.08f)
          quadTo(headX - hatWidth * 0.05f, headY - h * 1.05f, headX + hatWidth * 0.48f, headY - h * 0.58f)
          lineTo(headX + hatWidth * 0.38f, headY - h * 0.08f)
          close()
        }
        canvas.drawPath(cone, p)
        // White fur trim
        p.color = 0xFFF3F3F1.toInt()
        canvas.drawRoundRect(
          RectF(headX - hatWidth * 0.48f, headY - h * 0.16f, headX + hatWidth * 0.46f, headY + h * 0.08f),
          hatWidth * 0.10f,
          hatWidth * 0.10f,
          p,
        )
        // White pompom
        canvas.drawCircle(headX + hatWidth * 0.48f, headY - h * 0.56f, hatWidth * 0.11f, p)
      }

      PokemonHat.HARD_HAT -> {
        val h = hatWidth * 0.48f
        p.color = 0xFFFACC15.toInt()
        val dome = RectF(headX - hatWidth * 0.48f, headY - h * 0.92f, headX + hatWidth * 0.48f, headY + h * 0.28f)
        canvas.drawArc(dome, 180f, 180f, true, p)
        // Safety ridge
        p.color = 0xFFEAB308.toInt()
        canvas.drawRoundRect(
          RectF(headX - hatWidth * 0.10f, headY - h * 0.96f, headX + hatWidth * 0.10f, headY - h * 0.10f),
          hatWidth * 0.05f,
          hatWidth * 0.05f,
          p,
        )
        // Wide brim
        p.color = 0xFFFDE047.toInt()
        canvas.drawRoundRect(
          RectF(headX - hatWidth * 0.56f, headY - h * 0.15f, headX + hatWidth * 0.56f, headY + h * 0.07f),
          hatWidth * 0.06f,
          hatWidth * 0.06f,
          p,
        )
      }

      PokemonHat.BEANIE -> {
        val h = hatWidth * 0.48f
        p.color = 0xFF38BDF8.toInt()
        val dome = RectF(headX - hatWidth * 0.44f, headY - h * 0.88f, headX + hatWidth * 0.44f, headY + h * 0.25f)
        canvas.drawArc(dome, 180f, 180f, true, p)
        // Ribbed cuff
        p.color = 0xFF0284C7.toInt()
        canvas.drawRoundRect(
          RectF(headX - hatWidth * 0.47f, headY - h * 0.24f, headX + hatWidth * 0.47f, headY + h * 0.08f),
          hatWidth * 0.09f,
          hatWidth * 0.09f,
          p,
        )
        // Pompom on top
        p.color = 0xFFF3F3F1.toInt()
        canvas.drawCircle(headX, headY - h * 0.92f, hatWidth * 0.10f, p)
      }

      PokemonHat.WIZARD_HAT -> {
        val h = hatWidth * 0.72f
        p.color = 0xFF4F46E5.toInt()
        val cone = Path().apply {
          moveTo(headX - hatWidth * 0.36f, headY - h * 0.05f)
          lineTo(headX - hatWidth * 0.06f, headY - h)
          lineTo(headX + hatWidth * 0.34f, headY - h * 0.05f)
          close()
        }
        canvas.drawPath(cone, p)
        // Brim
        p.color = 0xFF3730A3.toInt()
        canvas.drawOval(
          RectF(headX - hatWidth * 0.58f, headY - h * 0.14f, headX + hatWidth * 0.58f, headY + h * 0.08f),
          p,
        )
        // Gold star
        p.color = 0xFFFBBF24.toInt()
        drawFourPointStar(canvas, headX, headY - h * 0.48f, hatWidth * 0.11f, p)
      }

      PokemonHat.CROWN -> {
        val h = hatWidth * 0.42f
        p.color = 0xFFFBBF24.toInt()
        val crown = Path().apply {
          moveTo(headX - hatWidth * 0.42f, headY)
          lineTo(headX - hatWidth * 0.46f, headY - h * 0.92f)
          lineTo(headX - hatWidth * 0.20f, headY - h * 0.42f)
          lineTo(headX, headY - h * 1.05f)
          lineTo(headX + hatWidth * 0.20f, headY - h * 0.42f)
          lineTo(headX + hatWidth * 0.46f, headY - h * 0.92f)
          lineTo(headX + hatWidth * 0.42f, headY)
          close()
        }
        canvas.drawPath(crown, p)
        canvas.drawPath(crown, stroke)
        // Ruby center gem
        p.color = 0xFFD71921.toInt()
        canvas.drawCircle(headX, headY - h * 0.30f, hatWidth * 0.075f, p)
      }
    }
  }

  private fun drawFourPointStar(canvas: Canvas, cx: Float, cy: Float, r: Float, paint: Paint) {
    val path = Path().apply {
      moveTo(cx, cy - r)
      lineTo(cx + r * 0.30f, cy - r * 0.30f)
      lineTo(cx + r, cy)
      lineTo(cx + r * 0.30f, cy + r * 0.30f)
      lineTo(cx, cy + r)
      lineTo(cx - r * 0.30f, cy + r * 0.30f)
      lineTo(cx - r, cy)
      lineTo(cx - r * 0.30f, cy - r * 0.30f)
      close()
    }
    canvas.drawPath(path, paint)
  }

  private fun withAlpha(color: Int, alpha: Int): Int =
    (color and 0x00FFFFFF) or ((alpha.coerceIn(0, 255)) shl 24)
}
