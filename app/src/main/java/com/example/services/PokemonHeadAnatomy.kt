package com.example.services

import android.graphics.Bitmap
import com.example.data.model.Gen1Pokemon
import com.example.data.model.PokemonType
import kotlin.math.atan2

/**
 * Individualized head geometry per Gen-1 species in normalized [-0.5 .. +0.5] sprite coordinates.
 * Combines species anatomy presets with live pixel-contour scanning so pixel hats hug each Pokémon's
 * actual head instead of floating blindly at the top of the bounding box.
 */
data class HeadAnchor(
  val normX: Float = -0.04f,
  val fallbackNormY: Float = -0.34f,
  val hatWidthRatio: Float = 0.44f,
  val tiltDeg: Float = 0f,
  val earSpanRatio: Float = 0.48f,
  val hasTallEars: Boolean = false,
  val scanMinY: Float = -0.49f,
  val scanMaxY: Float = 0.12f,
)

data class ResolvedHeadFit(
  val centerX: Float,
  val surfaceY: Float,
  val hatWidthPx: Float,
  val tiltDeg: Float,
  val earSpanPx: Float,
  val hasTallEars: Boolean,
  val typeAccentRgb: Int,
)

object PokemonHeadAnatomy {

  // Detailed species-level anchors tailored to PokeAPI Gen-1 front-left pixel sprites
  private val exactAnchors: Map<Int, HeadAnchor> =
    mapOf(
      // Bulbasaur line (head lower-left, giant bulb/flower high-right!)
      1 to HeadAnchor(normX = -0.18f, fallbackNormY = -0.14f, hatWidthRatio = 0.42f, tiltDeg = -8f, earSpanRatio = 0.42f, scanMinY = -0.32f, scanMaxY = 0.14f),
      2 to HeadAnchor(normX = -0.16f, fallbackNormY = -0.10f, hatWidthRatio = 0.38f, tiltDeg = -7f, earSpanRatio = 0.38f, scanMinY = -0.26f, scanMaxY = 0.16f),
      3 to HeadAnchor(normX = -0.15f, fallbackNormY = -0.06f, hatWidthRatio = 0.34f, tiltDeg = -6f, earSpanRatio = 0.35f, scanMinY = -0.22f, scanMaxY = 0.20f),

      // Charmander line
      4 to HeadAnchor(normX = -0.08f, fallbackNormY = -0.38f, hatWidthRatio = 0.40f, tiltDeg = -5f, earSpanRatio = 0.38f, scanMinY = -0.48f, scanMaxY = -0.05f),
      5 to HeadAnchor(normX = -0.08f, fallbackNormY = -0.34f, hatWidthRatio = 0.36f, tiltDeg = -5f, earSpanRatio = 0.35f, scanMinY = -0.46f, scanMaxY = -0.05f),
      6 to HeadAnchor(normX = -0.04f, fallbackNormY = -0.28f, hatWidthRatio = 0.28f, tiltDeg = -4f, earSpanRatio = 0.28f, hasTallEars = true, scanMinY = -0.44f, scanMaxY = -0.02f),

      // Squirtle line
      7 to HeadAnchor(normX = -0.09f, fallbackNormY = -0.36f, hatWidthRatio = 0.44f, tiltDeg = -4f, earSpanRatio = 0.42f, scanMinY = -0.49f, scanMaxY = -0.05f),
      8 to HeadAnchor(normX = -0.08f, fallbackNormY = -0.34f, hatWidthRatio = 0.40f, tiltDeg = -4f, earSpanRatio = 0.40f, hasTallEars = true, scanMinY = -0.48f, scanMaxY = -0.04f),
      9 to HeadAnchor(normX = -0.08f, fallbackNormY = -0.28f, hatWidthRatio = 0.34f, tiltDeg = -3f, earSpanRatio = 0.34f, scanMinY = -0.42f, scanMaxY = 0.02f),

      // Caterpie / Butterfree / Weedle / Beedrill
      10 to HeadAnchor(normX = -0.14f, fallbackNormY = -0.30f, hatWidthRatio = 0.38f, tiltDeg = -8f, earSpanRatio = 0.38f, scanMinY = -0.46f, scanMaxY = 0.02f),
      11 to HeadAnchor(normX = -0.04f, fallbackNormY = -0.40f, hatWidthRatio = 0.40f, tiltDeg = -3f, earSpanRatio = 0.38f),
      12 to HeadAnchor(normX = -0.04f, fallbackNormY = -0.24f, hatWidthRatio = 0.34f, tiltDeg = 0f, earSpanRatio = 0.34f, scanMinY = -0.38f, scanMaxY = 0.05f),
      13 to HeadAnchor(normX = -0.15f, fallbackNormY = -0.32f, hatWidthRatio = 0.36f, tiltDeg = -6f, earSpanRatio = 0.36f),
      14 to HeadAnchor(normX = -0.02f, fallbackNormY = -0.42f, hatWidthRatio = 0.40f, tiltDeg = 0f, earSpanRatio = 0.38f),
      15 to HeadAnchor(normX = -0.06f, fallbackNormY = -0.26f, hatWidthRatio = 0.32f, tiltDeg = -4f, earSpanRatio = 0.32f, scanMinY = -0.40f, scanMaxY = 0.04f),

      // Pidgey line & Spearow / Fearow
      16 to HeadAnchor(normX = -0.10f, fallbackNormY = -0.38f, hatWidthRatio = 0.40f, tiltDeg = -6f, earSpanRatio = 0.38f),
      17 to HeadAnchor(normX = -0.08f, fallbackNormY = -0.34f, hatWidthRatio = 0.36f, tiltDeg = -5f, earSpanRatio = 0.34f),
      18 to HeadAnchor(normX = -0.06f, fallbackNormY = -0.32f, hatWidthRatio = 0.32f, tiltDeg = -5f, earSpanRatio = 0.30f),
      21 to HeadAnchor(normX = -0.10f, fallbackNormY = -0.36f, hatWidthRatio = 0.38f, tiltDeg = -6f, earSpanRatio = 0.36f),
      22 to HeadAnchor(normX = -0.14f, fallbackNormY = -0.30f, hatWidthRatio = 0.30f, tiltDeg = -8f, earSpanRatio = 0.28f, scanMinY = -0.44f, scanMaxY = 0.04f),

      // Rattata / Ekans / Pikachu / Sandshrew / Nidorans
      19 to HeadAnchor(normX = -0.14f, fallbackNormY = -0.24f, hatWidthRatio = 0.38f, tiltDeg = -8f, earSpanRatio = 0.38f, hasTallEars = true, scanMinY = -0.40f, scanMaxY = 0.08f),
      20 to HeadAnchor(normX = -0.16f, fallbackNormY = -0.22f, hatWidthRatio = 0.38f, tiltDeg = -8f, earSpanRatio = 0.38f, hasTallEars = true, scanMinY = -0.38f, scanMaxY = 0.10f),
      23 to HeadAnchor(normX = -0.16f, fallbackNormY = -0.28f, hatWidthRatio = 0.34f, tiltDeg = -6f, earSpanRatio = 0.32f, scanMinY = -0.44f, scanMaxY = 0.05f),
      24 to HeadAnchor(normX = -0.10f, fallbackNormY = -0.36f, hatWidthRatio = 0.34f, tiltDeg = -5f, earSpanRatio = 0.32f),
      25 to HeadAnchor(normX = -0.06f, fallbackNormY = -0.22f, hatWidthRatio = 0.42f, tiltDeg = -4f, earSpanRatio = 0.44f, hasTallEars = true, scanMinY = -0.34f, scanMaxY = 0.06f),
      26 to HeadAnchor(normX = -0.06f, fallbackNormY = -0.24f, hatWidthRatio = 0.38f, tiltDeg = -4f, earSpanRatio = 0.40f, hasTallEars = true, scanMinY = -0.36f, scanMaxY = 0.05f),

      // Clefairy & Jigglypuff (rounded dome heads with side ears!)
      35 to HeadAnchor(normX = -0.04f, fallbackNormY = -0.34f, hatWidthRatio = 0.46f, tiltDeg = -3f, earSpanRatio = 0.50f, hasTallEars = true, scanMinY = -0.46f, scanMaxY = 0.02f),
      36 to HeadAnchor(normX = -0.04f, fallbackNormY = -0.30f, hatWidthRatio = 0.40f, tiltDeg = -2f, earSpanRatio = 0.44f, hasTallEars = true, scanMinY = -0.42f, scanMaxY = 0.04f),
      37 to HeadAnchor(normX = -0.14f, fallbackNormY = -0.24f, hatWidthRatio = 0.38f, tiltDeg = -7f, earSpanRatio = 0.38f, hasTallEars = true, scanMinY = -0.38f, scanMaxY = 0.06f),
      38 to HeadAnchor(normX = -0.16f, fallbackNormY = -0.26f, hatWidthRatio = 0.32f, tiltDeg = -8f, earSpanRatio = 0.32f, hasTallEars = true),
      39 to HeadAnchor(normX = -0.02f, fallbackNormY = -0.32f, hatWidthRatio = 0.48f, tiltDeg = -2f, earSpanRatio = 0.56f, hasTallEars = true, scanMinY = -0.44f, scanMaxY = 0.02f),
      40 to HeadAnchor(normX = -0.02f, fallbackNormY = -0.22f, hatWidthRatio = 0.42f, tiltDeg = 0f, earSpanRatio = 0.48f, hasTallEars = true, scanMinY = -0.34f, scanMaxY = 0.08f),

      // Zubat / Golbat / Oddish / Diglett / Meowth / Psyduck
      41 to HeadAnchor(normX = 0f, fallbackNormY = -0.24f, hatWidthRatio = 0.36f, tiltDeg = 0f, earSpanRatio = 0.36f, hasTallEars = true, scanMinY = -0.38f, scanMaxY = 0.06f),
      42 to HeadAnchor(normX = 0f, fallbackNormY = -0.30f, hatWidthRatio = 0.42f, tiltDeg = 0f, earSpanRatio = 0.44f, hasTallEars = true, scanMinY = -0.44f, scanMaxY = 0.04f),
      43 to HeadAnchor(normX = -0.02f, fallbackNormY = -0.08f, hatWidthRatio = 0.42f, tiltDeg = -3f, earSpanRatio = 0.46f, scanMinY = -0.22f, scanMaxY = 0.18f),
      50 to HeadAnchor(normX = 0f, fallbackNormY = -0.36f, hatWidthRatio = 0.52f, tiltDeg = 0f, earSpanRatio = 0.54f),
      51 to HeadAnchor(normX = -0.02f, fallbackNormY = -0.38f, hatWidthRatio = 0.38f, tiltDeg = -2f, earSpanRatio = 0.38f),
      52 to HeadAnchor(normX = -0.04f, fallbackNormY = -0.32f, hatWidthRatio = 0.42f, tiltDeg = -4f, earSpanRatio = 0.46f, hasTallEars = true, scanMinY = -0.44f, scanMaxY = 0.02f),
      54 to HeadAnchor(normX = -0.06f, fallbackNormY = -0.36f, hatWidthRatio = 0.44f, tiltDeg = -4f, earSpanRatio = 0.44f),

      // Growlithe / Arcanine / Poliwag / Abra / Machop / Ponyta / Slowpoke
      58 to HeadAnchor(normX = -0.16f, fallbackNormY = -0.26f, hatWidthRatio = 0.38f, tiltDeg = -7f, earSpanRatio = 0.38f, hasTallEars = true, scanMinY = -0.42f, scanMaxY = 0.05f),
      59 to HeadAnchor(normX = -0.16f, fallbackNormY = -0.24f, hatWidthRatio = 0.34f, tiltDeg = -7f, earSpanRatio = 0.34f, scanMinY = -0.40f, scanMaxY = 0.08f),
      60 to HeadAnchor(normX = -0.02f, fallbackNormY = -0.36f, hatWidthRatio = 0.50f, tiltDeg = 0f, earSpanRatio = 0.54f),
      63 to HeadAnchor(normX = -0.08f, fallbackNormY = -0.32f, hatWidthRatio = 0.38f, tiltDeg = -5f, earSpanRatio = 0.40f, hasTallEars = true),
      66 to HeadAnchor(normX = -0.04f, fallbackNormY = -0.38f, hatWidthRatio = 0.40f, tiltDeg = -4f, earSpanRatio = 0.38f),
      77 to HeadAnchor(normX = -0.18f, fallbackNormY = -0.28f, hatWidthRatio = 0.34f, tiltDeg = -8f, earSpanRatio = 0.34f, scanMinY = -0.42f, scanMaxY = 0.06f),
      78 to HeadAnchor(normX = -0.18f, fallbackNormY = -0.28f, hatWidthRatio = 0.32f, tiltDeg = -8f, earSpanRatio = 0.30f, scanMinY = -0.42f, scanMaxY = 0.06f),
      79 to HeadAnchor(normX = -0.18f, fallbackNormY = -0.18f, hatWidthRatio = 0.40f, tiltDeg = -7f, earSpanRatio = 0.40f, scanMinY = -0.36f, scanMaxY = 0.14f),
      80 to HeadAnchor(normX = -0.10f, fallbackNormY = -0.34f, hatWidthRatio = 0.38f, tiltDeg = -5f, earSpanRatio = 0.38f),

      // Magnemite / Doduo / Gastly / Haunter / Gengar / Onix
      81 to HeadAnchor(normX = 0f, fallbackNormY = -0.28f, hatWidthRatio = 0.44f, tiltDeg = 0f, earSpanRatio = 0.46f),
      82 to HeadAnchor(normX = 0f, fallbackNormY = -0.38f, hatWidthRatio = 0.36f, tiltDeg = 0f, earSpanRatio = 0.36f),
      84 to HeadAnchor(normX = -0.14f, fallbackNormY = -0.36f, hatWidthRatio = 0.32f, tiltDeg = -6f, earSpanRatio = 0.30f),
      85 to HeadAnchor(normX = 0f, fallbackNormY = -0.38f, hatWidthRatio = 0.32f, tiltDeg = 0f, earSpanRatio = 0.30f),
      92 to HeadAnchor(normX = 0f, fallbackNormY = -0.30f, hatWidthRatio = 0.46f, tiltDeg = 0f, earSpanRatio = 0.50f, scanMinY = -0.40f, scanMaxY = 0.05f),
      93 to HeadAnchor(normX = -0.02f, fallbackNormY = -0.32f, hatWidthRatio = 0.42f, tiltDeg = -3f, earSpanRatio = 0.44f),
      94 to HeadAnchor(normX = -0.02f, fallbackNormY = -0.34f, hatWidthRatio = 0.46f, tiltDeg = -2f, earSpanRatio = 0.50f, hasTallEars = true, scanMinY = -0.44f, scanMaxY = 0.02f),
      95 to HeadAnchor(normX = -0.18f, fallbackNormY = -0.34f, hatWidthRatio = 0.32f, tiltDeg = -8f, earSpanRatio = 0.32f),

      // Voltorb / Electrode / Exeggcute / Exeggutor / Cubone / Koffing / Chansey
      100 to HeadAnchor(normX = 0f, fallbackNormY = -0.38f, hatWidthRatio = 0.54f, tiltDeg = 0f, earSpanRatio = 0.60f),
      101 to HeadAnchor(normX = 0f, fallbackNormY = -0.38f, hatWidthRatio = 0.54f, tiltDeg = 0f, earSpanRatio = 0.60f),
      103 to HeadAnchor(normX = -0.06f, fallbackNormY = -0.05f, hatWidthRatio = 0.34f, tiltDeg = -4f, earSpanRatio = 0.34f, scanMinY = -0.22f, scanMaxY = 0.22f),
      104 to HeadAnchor(normX = -0.08f, fallbackNormY = -0.32f, hatWidthRatio = 0.42f, tiltDeg = -5f, earSpanRatio = 0.42f),
      109 to HeadAnchor(normX = -0.04f, fallbackNormY = -0.34f, hatWidthRatio = 0.46f, tiltDeg = -4f, earSpanRatio = 0.50f),
      113 to HeadAnchor(normX = -0.02f, fallbackNormY = -0.36f, hatWidthRatio = 0.48f, tiltDeg = 0f, earSpanRatio = 0.52f),

      // Magikarp / Gyarados / Lapras / Ditto / Eevee line / Porygon / Snorlax / Birds / Dragonite / Mewtwo / Mew
      129 to HeadAnchor(normX = -0.14f, fallbackNormY = -0.26f, hatWidthRatio = 0.36f, tiltDeg = -8f, earSpanRatio = 0.36f),
      130 to HeadAnchor(normX = -0.18f, fallbackNormY = -0.32f, hatWidthRatio = 0.30f, tiltDeg = -8f, earSpanRatio = 0.30f),
      131 to HeadAnchor(normX = -0.18f, fallbackNormY = -0.36f, hatWidthRatio = 0.34f, tiltDeg = -7f, earSpanRatio = 0.32f),
      132 to HeadAnchor(normX = 0f, fallbackNormY = -0.32f, hatWidthRatio = 0.50f, tiltDeg = 0f, earSpanRatio = 0.56f),
      133 to HeadAnchor(normX = -0.12f, fallbackNormY = -0.24f, hatWidthRatio = 0.40f, tiltDeg = -6f, earSpanRatio = 0.42f, hasTallEars = true, scanMinY = -0.38f, scanMaxY = 0.06f),
      134 to HeadAnchor(normX = -0.12f, fallbackNormY = -0.26f, hatWidthRatio = 0.38f, tiltDeg = -6f, earSpanRatio = 0.40f, hasTallEars = true),
      135 to HeadAnchor(normX = -0.12f, fallbackNormY = -0.24f, hatWidthRatio = 0.38f, tiltDeg = -6f, earSpanRatio = 0.40f, hasTallEars = true),
      136 to HeadAnchor(normX = -0.12f, fallbackNormY = -0.24f, hatWidthRatio = 0.38f, tiltDeg = -6f, earSpanRatio = 0.40f, hasTallEars = true),
      137 to HeadAnchor(normX = -0.10f, fallbackNormY = -0.32f, hatWidthRatio = 0.42f, tiltDeg = -6f, earSpanRatio = 0.42f),
      143 to HeadAnchor(normX = -0.02f, fallbackNormY = -0.34f, hatWidthRatio = 0.46f, tiltDeg = 0f, earSpanRatio = 0.50f, hasTallEars = true),
      144 to HeadAnchor(normX = -0.08f, fallbackNormY = -0.32f, hatWidthRatio = 0.30f, tiltDeg = -6f, earSpanRatio = 0.28f),
      145 to HeadAnchor(normX = -0.06f, fallbackNormY = -0.28f, hatWidthRatio = 0.32f, tiltDeg = -5f, earSpanRatio = 0.30f),
      146 to HeadAnchor(normX = -0.08f, fallbackNormY = -0.28f, hatWidthRatio = 0.30f, tiltDeg = -6f, earSpanRatio = 0.28f),
      147 to HeadAnchor(normX = -0.12f, fallbackNormY = -0.32f, hatWidthRatio = 0.38f, tiltDeg = -6f, earSpanRatio = 0.38f),
      148 to HeadAnchor(normX = -0.08f, fallbackNormY = -0.36f, hatWidthRatio = 0.34f, tiltDeg = -5f, earSpanRatio = 0.34f),
      149 to HeadAnchor(normX = -0.06f, fallbackNormY = -0.34f, hatWidthRatio = 0.34f, tiltDeg = -4f, earSpanRatio = 0.34f),
      150 to HeadAnchor(normX = -0.06f, fallbackNormY = -0.34f, hatWidthRatio = 0.34f, tiltDeg = -4f, earSpanRatio = 0.34f, hasTallEars = true),
      151 to HeadAnchor(normX = -0.06f, fallbackNormY = -0.30f, hatWidthRatio = 0.38f, tiltDeg = -5f, earSpanRatio = 0.40f, hasTallEars = true),
    )

  fun anchorFor(pokemon: Gen1Pokemon): HeadAnchor {
    exactAnchors[pokemon.dexNumber]?.let { return it }

    // Sensible individualized defaults by Pokémon type silhouette for remaining Gen-1 entries
    return when (pokemon.type) {
      PokemonType.BUG, PokemonType.FLYING ->
        HeadAnchor(normX = -0.08f, fallbackNormY = -0.30f, hatWidthRatio = 0.36f, tiltDeg = -5f, earSpanRatio = 0.36f)
      PokemonType.WATER, PokemonType.ICE ->
        HeadAnchor(normX = -0.10f, fallbackNormY = -0.32f, hatWidthRatio = 0.42f, tiltDeg = -5f, earSpanRatio = 0.42f)
      PokemonType.FIRE, PokemonType.GROUND, PokemonType.ROCK ->
        HeadAnchor(normX = -0.10f, fallbackNormY = -0.30f, hatWidthRatio = 0.38f, tiltDeg = -6f, earSpanRatio = 0.38f)
      PokemonType.FAIRY, PokemonType.PSYCHIC ->
        HeadAnchor(normX = -0.04f, fallbackNormY = -0.32f, hatWidthRatio = 0.44f, tiltDeg = -3f, earSpanRatio = 0.46f, hasTallEars = true)
      else ->
        HeadAnchor(normX = -0.06f, fallbackNormY = -0.32f, hatWidthRatio = 0.42f, tiltDeg = -4f, earSpanRatio = 0.42f)
    }
  }

  /**
   * Scans the actual Pokémon sprite bitmap around [anchor.normX] to snap the hat right onto
   * the top opaque surface of THAT Pokémon's head and subtly refine its slope.
   */
  fun resolveAnchoredHead(
    pokemon: Gen1Pokemon,
    spriteBitmap: Bitmap,
    drawBoxHalfSize: Float,
  ): ResolvedHeadFit {
    val anchor = anchorFor(pokemon)
    val boxSize = drawBoxHalfSize * 2f
    val bw = spriteBitmap.width
    val bh = spriteBitmap.height

    var surfaceNormY = anchor.fallbackNormY
    var slopeDeg = anchor.tiltDeg

    if (bw >= 12 && bh >= 12) {
      val leftRatio = (anchor.normX + 0.5f - anchor.hatWidthRatio * 0.24f).coerceIn(0.05f, 0.90f)
      val rightRatio = (anchor.normX + 0.5f + anchor.hatWidthRatio * 0.24f).coerceIn(leftRatio + 0.04f, 0.95f)
      val xStart = (leftRatio * (bw - 1)).toInt()
      val xEnd = (rightRatio * (bw - 1)).toInt()
      val yStart = ((anchor.scanMinY + 0.5f).coerceIn(0f, 0.85f) * (bh - 1)).toInt()
      val yEnd = ((anchor.scanMaxY + 0.5f).coerceIn(0.15f, 0.95f) * (bh - 1)).toInt()

      val samples = mutableListOf<Pair<Int, Int>>()
      val stepX = ((xEnd - xStart) / 6).coerceAtLeast(1)
      var sx = xStart
      while (sx <= xEnd) {
        for (sy in yStart..yEnd) {
          val alpha = (spriteBitmap.getPixel(sx, sy) ushr 24) and 0xFF
          if (alpha > 48) {
            samples.add(sx to sy)
            break
          }
        }
        sx += stepX
      }

      if (samples.size >= 2) {
        // Use upper-quartile median Y so single stray horn/antenna pixels don't float the hat
        val sortedYs = samples.map { it.second }.sorted()
        val chosenY = sortedYs[sortedYs.size / 3]
        surfaceNormY = (chosenY.toFloat() / bh) - 0.5f

        val first = samples.first()
        val last = samples.last()
        if (last.first > first.first) {
          val rawAngle = Math.toDegrees(atan2((last.second - first.second).toDouble(), (last.first - first.first).toDouble())).toFloat()
          slopeDeg = (anchor.tiltDeg * 0.55f + rawAngle.coerceIn(-12f, 12f) * 0.45f).coerceIn(-14f, 14f)
        }
      }
    }

    return ResolvedHeadFit(
      centerX = anchor.normX * boxSize,
      surfaceY = surfaceNormY * boxSize,
      hatWidthPx = anchor.hatWidthRatio * boxSize,
      tiltDeg = slopeDeg,
      earSpanPx = anchor.earSpanRatio * boxSize,
      hasTallEars = anchor.hasTallEars,
      typeAccentRgb = pokemon.type.colorHex.toInt(),
    )
  }
}
