package com.example.services

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Shader
import com.example.data.model.Gen1Pokemon
import com.example.data.model.PokemonAura
import com.example.data.model.PokemonHat
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Pure pixel-art Android Canvas renderer for collectible Auras and per-Pokémon customized pixel Hats.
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
    val smokePaint = Paint(Paint.ANTI_ALIAS_FLAG)
    val phaseRad = phase * 2f * PI.toFloat()

    // Soft ambient low-alpha vapor glow behind companion (zero hard ring outline)
    val baseR = radius * 1.18f
    smokePaint.shader =
      RadialGradient(
        cx,
        cy,
        baseR,
        intArrayOf(withAlpha(primary, 42), withAlpha(secondary, 18), 0x00000000),
        floatArrayOf(0.15f, 0.62f, 1.0f),
        Shader.TileMode.CLAMP,
      )
    canvas.drawCircle(cx, cy, baseR, smokePaint)
    smokePaint.shader = null

    // Drifting multi-layered smoke wisps orbiting & rising gently around the companion
    val puffCount = if (aura == PokemonAura.SHINY_PRISM) 7 else 6
    for (i in 0 until puffCount) {
      val baseAngle = (i * 2f * PI.toFloat() / puffCount) + phaseRad * 0.45f
      val drift = (phase + i * 0.19f) % 1f
      val rise = (drift - 0.5f) * radius * 0.34f
      val px = cx + cos(baseAngle) * radius * (0.64f + 0.18f * sin(phaseRad + i))
      val py = cy + sin(baseAngle) * radius * 0.52f - rise
      val puffR = radius * (0.28f + 0.14f * sin(drift * PI.toFloat()))
      val puffColor = if (i % 2 == 0) primary else secondary
      val coreAlpha = (38f * sin(drift * PI.toFloat())).roundToInt().coerceIn(8, 42)
      smokePaint.shader =
        RadialGradient(
          px,
          py,
          puffR.coerceAtLeast(3f),
          intArrayOf(withAlpha(puffColor, coreAlpha), withAlpha(puffColor, coreAlpha / 3), 0x00000000),
          floatArrayOf(0f, 0.55f, 1f),
          Shader.TileMode.CLAMP,
        )
      canvas.drawCircle(px, py, puffR, smokePaint)
    }
    smokePaint.shader = null

    // Subtle tiny fading pixel wisps inside smoke
    val sparkPaint = Paint().apply { isAntiAlias = false }
    val pxSize = (radius * 0.036f).coerceAtLeast(1.2f)
    for (i in 0 until 3) {
      val drift = (phase + i * 0.33f) % 1f
      val a = phaseRad + i * 2.1f
      val sx = cx + cos(a) * radius * 0.78f
      val sy = cy + sin(a) * radius * 0.60f - drift * radius * 0.2f
      val alpha = (95f * sin(drift * PI.toFloat())).roundToInt().coerceIn(20, 95)
      sparkPaint.color = withAlpha(if (i % 2 == 0) secondary else primary, alpha)
      drawPixelCrossSpark(canvas, sx, sy, pxSize, sparkPaint)
    }
  }

  /**
   * Draws an authentic pixel-art hat tailored individually for [pokemon]:
   * snapped to its exact head surface, rotated along its head tilt, scaled to its skull/ear width,
   * and accented with its own Pokémon type color!
   */
  fun drawIndividualPixelHat(
    canvas: Canvas,
    pokemon: Gen1Pokemon,
    spriteBitmap: Bitmap,
    drawBoxHalfSize: Float,
    hat: PokemonHat,
  ) {
    if (hat == PokemonHat.NONE) return

    val fit = PokemonHeadAnatomy.resolveAnchoredHead(pokemon, spriteBitmap, drawBoxHalfSize)
    val accent = fit.typeAccentRgb
    val accentLight = lightenColor(accent, 0.35f)
    val accentDark = darkenColor(accent, 0.32f)

    canvas.save()
    canvas.translate(fit.centerX, fit.surfaceY)
    canvas.rotate(fit.tiltDeg)

    when (hat) {
      PokemonHat.NONE -> Unit

      PokemonHat.HEADPHONES -> {
        drawPixelHeadphones(canvas, fit, accent, accentLight)
      }

      PokemonHat.TRAINER_CAP -> {
        // Kanto Trainer Cap with species-tinted stripe & front emblem
        val grid =
          if (fit.hasTallEars) {
            // Ear-slotted compact front cap so tall ears frame the cap cleanly
            listOf(
              "....KKKKKKK.....",
              "...KRRWWWRRK....",
              "..KRRWAWWWRRK...",
              "..KRRWAAWWRDK...",
              ".KRRRRRRRRDDDK..",
              ".KKKKKKKKKKKKKK.",
              "KKKKKKKKKDDDDKK.",
              "................",
            )
          } else {
            listOf(
              ".....KKKKKK.....",
              "...KKRRRRRRKK...",
              "..KRRRWWWWRRRK..",
              "..KRRWWAAWWRDK..",
              ".KRRRRWWWWDDDRK.",
              ".KAAAAAAAAAAAAK.",
              "KKKKKKKKKKKKKKK.",
              "KKKKKKKKDDDDDKK.",
            )
          }
        renderPixelMatrix(
          canvas = canvas,
          rows = grid,
          targetWidthPx = fit.hatWidthPx * 1.06f,
          anchorBottomOverlapRows = 1.6f,
          accent = accent,
          accentLight = accentLight,
          accentDark = accentDark,
        )
      }

      PokemonHat.CLOWN_HAT -> {
        val grid =
          listOf(
            ".KWK........KWK.",
            ".KAK..KKKK..KBK.",
            "..KY..KRRK..KB..",
            ".KYYK.KRAK.KBBK.",
            ".KYYKKRAAKKBBK..",
            "KYYYYRRAAARBBBK.",
            "KOOYYRRRRRBBNNK.",
            "KKKKKKKKKKKKKKK.",
          )
        renderPixelMatrix(
          canvas = canvas,
          rows = grid,
          targetWidthPx = fit.hatWidthPx * 1.10f,
          anchorBottomOverlapRows = 1.5f,
          accent = accent,
          accentLight = accentLight,
          accentDark = accentDark,
        )
      }

      PokemonHat.SANTA_HAT -> {
        val grid =
          listOf(
            "...........KKK..",
            "....KKKKK..KWK..",
            "...KRRRRRKKWWK..",
            "..KRRRRRRKKK....",
            ".KRRRRDRRRK.....",
            ".KRRRDDRRRK.....",
            "KWWWWWWWWWWK....",
            "KSSSSSSSSSSK....",
            "KKKKKKKKKKKK....",
          )
        renderPixelMatrix(
          canvas = canvas,
          rows = grid,
          targetWidthPx = fit.hatWidthPx * 1.08f,
          anchorBottomOverlapRows = 1.8f,
          accent = accent,
          accentLight = accentLight,
          accentDark = accentDark,
        )
      }

      PokemonHat.HARD_HAT -> {
        val grid =
          listOf(
            ".....KKKKKK.....",
            "...KKYYOOYYKK...",
            "..KYYYYOOYYYYK..",
            "..KYYAYOOYAYYK..",
            ".KYYYYYOOYYYYYK.",
            ".KOOOOOOOOOOOOK.",
            "KYYYYYYYYYYYYYYK",
            "KKKKKKKKKKKKKKKK",
          )
        renderPixelMatrix(
          canvas = canvas,
          rows = grid,
          targetWidthPx = fit.hatWidthPx * 1.12f,
          anchorBottomOverlapRows = 1.6f,
          accent = accent,
          accentLight = accentLight,
          accentDark = accentDark,
        )
      }

      PokemonHat.BEANIE -> {
        // Warm knit pixel beanie accented with Pokémon type stripe
        val grid =
          listOf(
            "......KKKK......",
            ".....KWWWWK.....",
            "....KKBBBBKK....",
            "...KBBBBBBBBK...",
            "..KBBALLLLBBBK..",
            "..KBAAAAAAAAAK..",
            ".KBBBBBBBBBBBBK.",
            ".KNNNNNNNNNNNNK.",
            ".KKKKKKKKKKKKKK.",
          )
        renderPixelMatrix(
          canvas = canvas,
          rows = grid,
          targetWidthPx = fit.hatWidthPx * 1.02f,
          anchorBottomOverlapRows = 1.7f,
          accent = accent,
          accentLight = accentLight,
          accentDark = accentDark,
        )
      }

      PokemonHat.WIZARD_HAT -> {
        val grid =
          listOf(
            ".......KK.......",
            "......KNNK......",
            ".....KNNNNK.....",
            ".....KNNYNK.....",
            "....KNNYYYNK....",
            "....KNKNNNNK....",
            "...KAAAAAAAAK...",
            ".KKNNNNNNNNNNKK.",
            "KNNNNNNNNNNNNNNK",
            "KKKKKKKKKKKKKKKK",
          )
        renderPixelMatrix(
          canvas = canvas,
          rows = grid,
          targetWidthPx = fit.hatWidthPx * 1.14f,
          anchorBottomOverlapRows = 1.8f,
          accent = accent,
          accentLight = accentLight,
          accentDark = accentDark,
        )
      }

      PokemonHat.BERET -> {
        renderPixelMatrix(
          canvas = canvas,
          rows = gridForHat(hat, fit.hasTallEars),
          targetWidthPx = fit.hatWidthPx * 1.06f,
          anchorBottomOverlapRows = 1.6f,
          accent = accent,
          accentLight = accentLight,
          accentDark = accentDark,
        )
      }

      PokemonHat.PARTY_HAT -> {
        renderPixelMatrix(
          canvas = canvas,
          rows = gridForHat(hat, fit.hasTallEars),
          targetWidthPx = fit.hatWidthPx * 0.94f,
          anchorBottomOverlapRows = 1.5f,
          accent = accent,
          accentLight = accentLight,
          accentDark = accentDark,
        )
      }

      PokemonHat.COWBOY_HAT -> {
        renderPixelMatrix(
          canvas = canvas,
          rows = gridForHat(hat, fit.hasTallEars),
          targetWidthPx = fit.hatWidthPx * 1.24f,
          anchorBottomOverlapRows = 1.8f,
          accent = accent,
          accentLight = accentLight,
          accentDark = accentDark,
        )
      }

      PokemonHat.PIRATE_HAT -> {
        renderPixelMatrix(
          canvas = canvas,
          rows = gridForHat(hat, fit.hasTallEars),
          targetWidthPx = fit.hatWidthPx * 1.20f,
          anchorBottomOverlapRows = 1.7f,
          accent = accent,
          accentLight = accentLight,
          accentDark = accentDark,
        )
      }

      PokemonHat.VIKING_HELM -> {
        renderPixelMatrix(
          canvas = canvas,
          rows = gridForHat(hat, fit.hasTallEars),
          targetWidthPx = fit.hatWidthPx * 1.22f,
          anchorBottomOverlapRows = 1.9f,
          accent = accent,
          accentLight = accentLight,
          accentDark = accentDark,
        )
      }

      PokemonHat.HALO -> {
        renderPixelMatrix(
          canvas = canvas,
          rows = gridForHat(hat, fit.hasTallEars),
          targetWidthPx = fit.hatWidthPx * 0.98f,
          anchorBottomOverlapRows = -2.2f,
          accent = accent,
          accentLight = accentLight,
          accentDark = accentDark,
        )
      }

      PokemonHat.TOP_HAT -> {
        renderPixelMatrix(
          canvas = canvas,
          rows = gridForHat(hat, fit.hasTallEars),
          targetWidthPx = fit.hatWidthPx * 1.08f,
          anchorBottomOverlapRows = 1.6f,
          accent = accent,
          accentLight = accentLight,
          accentDark = accentDark,
        )
      }

      PokemonHat.CROWN -> {
        // Indigo League Crown with central gemstone colored to the Pokémon's element!
        val grid =
          listOf(
            "KK....KKKK....KK",
            "KYK..KYYYYK..KYK",
            "KYYKKYYLLYYKKYYK",
            "KYYYYYYAAYYYYYYK",
            "KYYOYYYAAYYYOYYK",
            "KYYYYYYYYYYYYYYK",
            "KOOOOOOOOOOOOOOK",
            "KKKKKKKKKKKKKKKK",
          )
        renderPixelMatrix(
          canvas = canvas,
          rows = grid,
          targetWidthPx = fit.hatWidthPx * 0.96f,
          anchorBottomOverlapRows = 1.5f,
          accent = accent,
          accentLight = accentLight,
          accentDark = accentDark,
        )
      }
    }

    canvas.restore()
  }

  private fun gridForHat(hat: PokemonHat, hasTallEars: Boolean = false): List<String> =
    when (hat) {
      PokemonHat.BERET ->
        listOf(
          "......KKK.......",
          "....KKDDDK......",
          "..KKRRRRRRKKK...",
          ".KRRRRRRRRRRRK..",
          ".KRRRAARRRRRDK..",
          "..KRRRRDDDDDDK..",
          "...KKKKKKKKKK...",
          "................",
        )
      PokemonHat.PARTY_HAT ->
        listOf(
          "......KWK.......",
          "......KYK.......",
          ".....KBBBK......",
          "....KRRRRRK.....",
          "....KYYYYYK.....",
          "...KBBBBBBBK....",
          "...KRRRRRRRK....",
          "..KAAAAAAAAAK...",
          "..KKKKKKKKKKK...",
        )
      PokemonHat.COWBOY_HAT ->
        listOf(
          "....KKKKKKKK....",
          "...KTTTTTTTTK...",
          "...KTTKKKKTTK...",
          "...KTRRRRRRTK...",
          ".KKTTTTTTTTTTKK.",
          "KTTTOOOOOOOOTTTK",
          ".KKKKKKKKKKKKKK.",
          "................",
        )
      PokemonHat.PIRATE_HAT ->
        listOf(
          ".....KKKKKK.....",
          "...KKMMMMMMKK...",
          "..KMMMYYYYMMMK..",
          ".KMMMMYWWYMMMMK.",
          "KMMMMMYYYYMMMMMK",
          "KYYYYMMMMMMMMYYK",
          ".KKKKKKKKKKKKKK.",
          "................",
        )
      PokemonHat.VIKING_HELM ->
        listOf(
          ".KK..........KK.",
          "KWK..KKKKKK..KWK",
          "KWCKKMMMMMMKKCWK",
          ".KKCMMMMMMMMCKK.",
          "..KMMMAYYAMMMK..",
          "..KCCCCCCCCCCK..",
          "..KKKKKKKKKKKK..",
          "................",
        )
      PokemonHat.HALO ->
        listOf(
          "...KKKKKKKKKK...",
          ".KKYYYYYYYYYYKK.",
          "KYYKK......KKYYK",
          "KYYK........KYYK",
          ".KKYYYYYYYYYYKK.",
          "...KKKKKKKKKK...",
          "................",
          "................",
        )
      PokemonHat.TOP_HAT ->
        listOf(
          "...KKKKKKKKKK...",
          "...KMMMMMMMMK...",
          "...KMMCMMMMMK...",
          "...KMMMMMMMMK...",
          "...KRRRRRRRRK...",
          ".KKMMMMMMMMMMKK.",
          "KMMMMMMMMMMMMMMK",
          ".KKKKKKKKKKKKKK.",
        )
      else -> emptyList()
    }

  /**
   * Pixel-art Soho Headphones whose headband & ear cups stretch/hug to each species' earSpanPx!
   */
  private fun drawPixelHeadphones(
    canvas: Canvas,
    fit: ResolvedHeadFit,
    accent: Int,
    accentLight: Int,
  ) {
    val cols = 16
    val cell = (fit.earSpanPx / 12f).coerceAtLeast(1.2f)
    val bandWidthPx = fit.earSpanPx * 1.18f
    val halfW = bandWidthPx / 2f
    val outline = Paint().apply { color = 0xFF121316.toInt(); isAntiAlias = false }
    val frame = Paint().apply { color = 0xFF2D3039.toInt(); isAntiAlias = false }
    val pad = Paint().apply { color = 0xFF4B5563.toInt(); isAntiAlias = false }
    val led = Paint().apply { color = 0xFFD71921.toInt(); isAntiAlias = false }
    val tint = Paint().apply { color = accent; isAntiAlias = false }
    val hi = Paint().apply { color = accentLight; isAntiAlias = false }

    val startY = -cell * 3.8f
    // Pixel headband arch across top of skull
    for (c in 2 until cols - 2) {
      val t = (c - 2) / (cols - 5f)
      val arcY =
        if (t in 0.25f..0.75f) startY
        else if (t in 0.1f..0.9f) startY + cell
        else startY + cell * 2f
      val x = -halfW + (c / cols.toFloat()) * bandWidthPx
      canvas.drawRect(x, arcY - cell * 0.7f, x + cell + 0.5f, arcY + cell * 1.1f, outline)
      canvas.drawRect(x + 0.4f, arcY, x + cell + 0.1f, arcY + cell * 0.8f, if (c in 6..9) tint else frame)
    }

    // Left and right pixel ear-cups resting beside the Pokémon's head/cheeks
    val cupTop = startY + cell * 2.4f
    val cupW = cell * 2.8f
    val cupH = cell * 4.8f
    listOf(-halfW - cupW * 0.2f, halfW - cupW * 0.8f).forEachIndexed { side, cxLeft ->
      val rectLeft = floor(cxLeft)
      canvas.drawRect(rectLeft - cell * 0.5f, cupTop - cell * 0.5f, rectLeft + cupW + cell * 0.5f, cupTop + cupH + cell * 0.5f, outline)
      canvas.drawRect(rectLeft, cupTop, rectLeft + cupW, cupTop + cupH, frame)
      // Inner ear cushion facing the head
      val cushionX = if (side == 0) rectLeft + cupW * 0.65f else rectLeft
      canvas.drawRect(cushionX, cupTop + cell * 0.6f, cushionX + cupW * 0.35f, cupTop + cupH - cell * 0.6f, pad)
      // Red Soho dot + species type accent stripe on outer shell
      val shellX = if (side == 0) rectLeft + cell * 0.4f else rectLeft + cupW * 0.35f
      canvas.drawRect(shellX, cupTop + cupH * 0.32f, shellX + cell * 1.2f, cupTop + cupH * 0.58f, led)
      canvas.drawRect(shellX, cupTop + cell * 0.5f, shellX + cell * 1.0f, cupTop + cell * 1.3f, hi)
    }
  }

  private fun renderPixelMatrix(
    canvas: Canvas,
    rows: List<String>,
    targetWidthPx: Float,
    anchorBottomOverlapRows: Float,
    accent: Int,
    accentLight: Int,
    accentDark: Int,
  ) {
    if (rows.isEmpty()) return
    val colCount = rows.maxOf { it.length }
    val rowCount = rows.size
    val pxSize = (targetWidthPx / colCount).coerceAtLeast(1.1f)
    val totalW = colCount * pxSize
    val totalH = rowCount * pxSize
    val left = -totalW / 2f
    val top = -totalH + anchorBottomOverlapRows * pxSize

    val paint = Paint().apply { isAntiAlias = false }

    for (r in 0 until rowCount) {
      val row = rows[r]
      for (c in 0 until row.length) {
        val ch = row[c]
        if (ch == '.') continue
        paint.color =
          when (ch) {
            'K' -> 0xFF141519.toInt()
            'W' -> 0xFFF5F5F4.toInt()
            'S' -> 0xFFCBD5E1.toInt()
            'R' -> 0xFFD71921.toInt()
            'D' -> 0xFF991B1B.toInt()
            'Y' -> 0xFFFACC15.toInt()
            'O' -> 0xFFD97706.toInt()
            'B' -> 0xFF38BDF8.toInt()
            'N' -> 0xFF312E81.toInt()
            'G' -> 0xFF22C55E.toInt()
            'M' -> 0xFF334155.toInt()
            'C' -> 0xFF94A3B8.toInt()
            'T' -> 0xFF92400E.toInt()
            'A' -> accent
            'L' -> accentLight
            'Z' -> accentDark
            else -> continue
          }
        val x1 = (left + c * pxSize).roundToInt().toFloat()
        val y1 = (top + r * pxSize).roundToInt().toFloat()
        val x2 = (left + (c + 1) * pxSize).roundToInt().toFloat().coerceAtLeast(x1 + 1f)
        val y2 = (top + (r + 1) * pxSize).roundToInt().toFloat().coerceAtLeast(y1 + 1f)
        canvas.drawRect(x1, y1, x2, y2, paint)
      }
    }
  }

  /**
   * Renders a centered pixel-art hat icon bitmap for the Apple-style Hat Wardrobe selector tiles.
   */
  fun renderHatThumbnailBitmap(
    hat: PokemonHat,
    accentRgb: Int = 0xFF78C850.toInt(),
    sizePx: Int = 80,
  ): Bitmap {
    val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    val accentLight = lightenColor(accentRgb, 0.35f)
    val accentDark = darkenColor(accentRgb, 0.32f)

    if (hat == PokemonHat.NONE) {
      val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF9898A2.toInt()
        style = Paint.Style.STROKE
        strokeWidth = sizePx * 0.06f
      }
      canvas.drawCircle(sizePx / 2f, sizePx / 2f, sizePx * 0.25f, ring)
      canvas.drawLine(sizePx * 0.32f, sizePx * 0.68f, sizePx * 0.68f, sizePx * 0.32f, ring)
      return bmp
    }

    canvas.save()
    if (hat == PokemonHat.HEADPHONES) {
      canvas.translate(sizePx * 0.5f, sizePx * 0.42f)
      val dummyFit = ResolvedHeadFit(
        centerX = 0f,
        surfaceY = 0f,
        hatWidthPx = sizePx * 0.62f,
        tiltDeg = 0f,
        earSpanPx = sizePx * 0.56f,
        hasTallEars = false,
        typeAccentRgb = accentRgb,
      )
      drawPixelHeadphones(canvas, dummyFit, accentRgb, accentLight)
      canvas.restore()
      return bmp
    }

    canvas.translate(sizePx * 0.5f, sizePx * 0.72f)
    val grid =
      when (hat) {
        PokemonHat.TRAINER_CAP ->
          listOf(
            ".....KKKKKK.....",
            "...KKRRRRRRKK...",
            "..KRRRWWWWRRRK..",
            "..KRRWWAAWWRDK..",
            ".KRRRRWWWWDDDRK.",
            ".KAAAAAAAAAAAAK.",
            "KKKKKKKKKKKKKKK.",
            "KKKKKKKKDDDDDKK.",
          )
        PokemonHat.CLOWN_HAT ->
          listOf(
            ".KWK........KWK.",
            ".KAK..KKKK..KBK.",
            "..KY..KRRK..KB..",
            ".KYYK.KRAK.KBBK.",
            ".KYYKKRAAKKBBK..",
            "KYYYYRRAAARBBBK.",
            "KOOYYRRRRRBBNNK.",
            "KKKKKKKKKKKKKKK.",
          )
        PokemonHat.SANTA_HAT ->
          listOf(
            "...........KKK..",
            "....KKKKK..KWK..",
            "...KRRRRRKKWWK..",
            "..KRRRRRRKKK....",
            ".KRRRRDRRRK.....",
            ".KRRRDDRRRK.....",
            "KWWWWWWWWWWK....",
            "KSSSSSSSSSSK....",
            "KKKKKKKKKKKK....",
          )
        PokemonHat.HARD_HAT ->
          listOf(
            ".....KKKKKK.....",
            "...KKYYOOYYKK...",
            "..KYYYYOOYYYYK..",
            "..KYYAYOOYAYYK..",
            ".KYYYYYOOYYYYYK.",
            ".KOOOOOOOOOOOOK.",
            "KYYYYYYYYYYYYYYK",
            "KKKKKKKKKKKKKKKK",
          )
        PokemonHat.BEANIE ->
          listOf(
            "......KKKK......",
            ".....KWWWWK.....",
            "....KKBBBBKK....",
            "...KBBBBBBBBK...",
            "..KBBALLLLBBBK..",
            "..KBAAAAAAAAAK..",
            ".KBBBBBBBBBBBBK.",
            ".KNNNNNNNNNNNNK.",
            ".KKKKKKKKKKKKKK.",
          )
        PokemonHat.WIZARD_HAT ->
          listOf(
            ".......KK.......",
            "......KNNK......",
            ".....KNNNNK.....",
            ".....KNNYNK.....",
            "....KNNYYYNK....",
            "....KNKNNNNK....",
            "...KAAAAAAAAK...",
            ".KKNNNNNNNNNNKK.",
            "KNNNNNNNNNNNNNNK",
            "KKKKKKKKKKKKKKKK",
          )
        PokemonHat.CROWN ->
          listOf(
            "KK....KKKK....KK",
            "KYK..KYYYYK..KYK",
            "KYYKKYYLLYYKKYYK",
            "KYYYYYYAAYYYYYYK",
            "KYYOYYYAAYYYOYYK",
            "KYYYYYYYYYYYYYYK",
            "KOOOOOOOOOOOOOOK",
            "KKKKKKKKKKKKKKKK",
          )
        PokemonHat.BERET,
        PokemonHat.PARTY_HAT,
        PokemonHat.COWBOY_HAT,
        PokemonHat.PIRATE_HAT,
        PokemonHat.VIKING_HELM,
        PokemonHat.HALO,
        PokemonHat.TOP_HAT, -> gridForHat(hat)
        PokemonHat.NONE, PokemonHat.HEADPHONES -> emptyList()
      }

    renderPixelMatrix(
      canvas = canvas,
      rows = grid,
      targetWidthPx = sizePx * 0.72f,
      anchorBottomOverlapRows = 0.2f,
      accent = accentRgb,
      accentLight = accentLight,
      accentDark = accentDark,
    )
    canvas.restore()
    return bmp
  }

  private fun drawPixelCrossSpark(canvas: Canvas, cx: Float, cy: Float, px: Float, paint: Paint) {
    canvas.drawRect(cx - px * 0.5f, cy - px * 1.5f, cx + px * 0.5f, cy + px * 1.5f, paint)
    canvas.drawRect(cx - px * 1.5f, cy - px * 0.5f, cx + px * 1.5f, cy + px * 0.5f, paint)
  }

  private fun lightenColor(rgb: Int, factor: Float): Int {
    val r = ((Color.red(rgb) + (255 - Color.red(rgb)) * factor).toInt()).coerceIn(0, 255)
    val g = ((Color.green(rgb) + (255 - Color.green(rgb)) * factor).toInt()).coerceIn(0, 255)
    val b = ((Color.blue(rgb) + (255 - Color.blue(rgb)) * factor).toInt()).coerceIn(0, 255)
    return Color.rgb(r, g, b)
  }

  private fun darkenColor(rgb: Int, factor: Float): Int {
    val r = (Color.red(rgb) * (1f - factor)).toInt().coerceIn(0, 255)
    val g = (Color.green(rgb) * (1f - factor)).toInt().coerceIn(0, 255)
    val b = (Color.blue(rgb) * (1f - factor)).toInt().coerceIn(0, 255)
    return Color.rgb(r, g, b)
  }

  private fun withAlpha(color: Int, alpha: Int): Int =
    (color and 0x00FFFFFF) or ((alpha.coerceIn(0, 255)) shl 24)
}
