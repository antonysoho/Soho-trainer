package com.example.services

import android.graphics.Bitmap
import android.graphics.Color
import com.example.data.model.Gen1Pokemon
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Generates an authentic sleeping variant of a Pokémon's pixel-art sprite by detecting
 * the species' eye clusters inside its anatomical head region ([PokemonHeadAnatomy]),
 * filling open sclera/pupil pixels with locally sampled eyelid skin, and drawing crisp
 * pixel-snapped closed eyelids directly onto the Pokémon's face.
 */
object PokemonEyeSleepRenderer {

  // Species whose standard Gen-1 sprites already depict permanently closed eyes
  private val naturallyClosedEyeDex = setOf(63, 143) // Abra, Snorlax

  private data class EyePixel(val x: Int, val y: Int)

  private data class EyeCluster(
    val pixels: Set<EyePixel>,
    val minX: Int,
    val maxX: Int,
    val minY: Int,
    val maxY: Int,
    val hasWhiteOrIris: Boolean,
    val hasDarkPupil: Boolean,
    val score: Float,
  ) {
    val centerX: Float get() = (minX + maxX) * 0.5f
    val centerY: Float get() = (minY + maxY) * 0.5f
    val width: Int get() = maxX - minX + 1
    val height: Int get() = maxY - minY + 1
  }

  fun createSleepingSpriteBitmap(
    pokemon: Gen1Pokemon,
    awakeBitmap: Bitmap,
  ): Bitmap {
    val w = awakeBitmap.width
    val h = awakeBitmap.height
    if (w < 16 || h < 16 || pokemon.dexNumber in naturallyClosedEyeDex) {
      return awakeBitmap
    }

    val block = detectPixelBlockSize(awakeBitmap)
    val gw = (w / block).coerceAtLeast(12)
    val gh = (h / block).coerceAtLeast(12)

    val grid = Array(gh) { gy ->
      val sy = (gy * block + block / 2).coerceIn(0, h - 1)
      IntArray(gw) { gx ->
        val sx = (gx * block + block / 2).coerceIn(0, w - 1)
        awakeBitmap.getPixel(sx, sy)
      }
    }

    val fit = PokemonHeadAnatomy.resolveAnchoredHead(pokemon, awakeBitmap, drawBoxHalfSize = 0.5f)
    val headCxG = (fit.centerX + 0.5f) * gw
    val skullTopGy = (fit.surfaceY + 0.5f) * gh
    val headW = (fit.hatWidthPx * gw).coerceIn(8f, gw * 0.75f)

    val eyeLeft = (headCxG - headW * 0.62f).toInt().coerceIn(1, gw - 3)
    val eyeRight = (headCxG + headW * 0.52f).toInt().coerceIn(eyeLeft + 2, gw - 2)
    val eyeTop = (skullTopGy + headW * 0.14f).toInt().coerceIn(1, gh - 4)
    val eyeBottom = (skullTopGy + headW * 0.74f).toInt().coerceIn(eyeTop + 2, gh - 2)

    val headSkinColor = estimateHeadSkinColor(grid, gw, gh, eyeLeft, eyeRight, skullTopGy.toInt().coerceIn(0, gh - 2), eyeBottom, pokemon)
    val outlineColor = estimateOutlineColor(grid, gw, gh, eyeLeft, eyeRight, eyeTop, eyeBottom)
    val isWhiteSkinned = isBrightNeutral(headSkinColor)

    val clusters =
      findEyeClusters(
        grid = grid,
        gw = gw,
        gh = gh,
        eyeLeft = eyeLeft,
        eyeRight = eyeRight,
        eyeTop = eyeTop,
        eyeBottom = eyeBottom,
        headCxG = headCxG,
        skullTopGy = skullTopGy,
        headW = headW,
        skinColor = headSkinColor,
        isWhiteSkinned = isWhiteSkinned,
      )

    val chosenEyes = selectBestEyes(clusters, headCxG, skullTopGy, headW)
    val out = awakeBitmap.copy(Bitmap.Config.ARGB_8888, true)

    if (chosenEyes.isNotEmpty()) {
      for (eye in chosenEyes) {
        val localSkin = sampleLocalEyelidColor(grid, gw, gh, eye, headSkinColor)
        val browShade = blendColor(localSkin, outlineColor, 0.14f)
        val lidRow = if (eye.height >= 2) (eye.minY + eye.maxY * 2) / 3 else eye.minY

        // Fill original eye interior pixels with surrounding face skin color
        for (p in eye.pixels) {
          val fill = if (p.y < lidRow) browShade else localSkin
          paintLogicalBlock(out, p.x, p.y, block, fill)
        }

        // Draw crisp pixel closed-eye crease anchored directly across the closed socket
        val span = eye.width
        for (x in eye.minX..eye.maxX) {
          val rel = x - eye.minX
          val curveY =
            if (span >= 4 && rel in 1 until (span - 1)) {
              min(eye.maxY, lidRow + 1)
            } else {
              lidRow
            }
          if (!isTransparent(grid[curveY][x])) {
            paintLogicalBlock(out, x, curveY, block, outlineColor)
          }
        }
      }
    } else {
      // Anatomical head-anchored pixel fallback for atypical silhouettes (never widget center!)
      drawAnatomicalPixelFallback(
        out = out,
        grid = grid,
        gw = gw,
        gh = gh,
        block = block,
        headCxG = headCxG,
        skullTopGy = skullTopGy,
        headW = headW,
        tiltDeg = fit.tiltDeg,
        fallbackSkin = headSkinColor,
        outlineColor = outlineColor,
      )
    }

    return out
  }

  private fun detectPixelBlockSize(bmp: Bitmap): Int {
    val w = bmp.width
    val h = bmp.height
    if (w <= 48 && h <= 48) return 1

    for (candidate in intArrayOf(4, 3, 2)) {
      if (w % candidate == 0 && h % candidate == 0 && w / candidate in 16..64) {
        var matches = 0
        var checks = 0
        val stepG = max(1, (w / candidate) / 6)
        var gy = 1
        while (gy < (h / candidate) - 1) {
          var gx = 1
          while (gx < (w / candidate) - 1) {
            val px = gx * candidate
            val py = gy * candidate
            val c0 = bmp.getPixel(px, py)
            val c1 = bmp.getPixel(px + candidate - 1, py + candidate - 1)
            if (c0 == c1) matches++
            checks++
            gx += stepG
          }
          gy += stepG
        }
        if (checks > 0 && matches >= (checks * 85) / 100) {
          return candidate
        }
      }
    }
    return (max(w, h) / 42).coerceIn(1, 6)
  }

  private fun estimateHeadSkinColor(
    grid: Array<IntArray>,
    gw: Int,
    gh: Int,
    left: Int,
    right: Int,
    top: Int,
    bottom: Int,
    pokemon: Gen1Pokemon,
  ): Int {
    val samples = mutableListOf<Int>()
    val paleSamples = mutableListOf<Int>()
    for (y in top.coerceIn(0, gh - 1)..bottom.coerceIn(0, gh - 1)) {
      for (x in left.coerceIn(0, gw - 1)..right.coerceIn(0, gw - 1)) {
        val c = grid[y][x]
        if (isTransparent(c) || isOutline(c)) continue
        if (isBrightNeutral(c)) {
          paleSamples.add(c)
        } else {
          samples.add(c)
        }
      }
    }
    if (samples.size >= 6 || samples.size >= paleSamples.size) {
      return averageColor(samples.ifEmpty { listOf(pokemon.type.colorHex.toInt()) })
    }
    return averageColor(paleSamples.ifEmpty { listOf(pokemon.type.colorHex.toInt()) })
  }

  private fun estimateOutlineColor(
    grid: Array<IntArray>,
    gw: Int,
    gh: Int,
    left: Int,
    right: Int,
    top: Int,
    bottom: Int,
  ): Int {
    val darks = mutableListOf<Int>()
    for (y in top.coerceIn(0, gh - 1)..bottom.coerceIn(0, gh - 1)) {
      for (x in left.coerceIn(0, gw - 1)..right.coerceIn(0, gw - 1)) {
        val c = grid[y][x]
        if (!isTransparent(c) && luminance(c) < 62f) {
          darks.add(c)
        }
      }
    }
    return if (darks.isNotEmpty()) averageColor(darks) else 0xFF14181F.toInt()
  }

  private fun findEyeClusters(
    grid: Array<IntArray>,
    gw: Int,
    gh: Int,
    eyeLeft: Int,
    eyeRight: Int,
    eyeTop: Int,
    eyeBottom: Int,
    headCxG: Float,
    skullTopGy: Float,
    headW: Float,
    skinColor: Int,
    isWhiteSkinned: Boolean,
  ): List<EyeCluster> {
    val maxW = (headW * 0.42f).toInt().coerceIn(5, 9)
    val maxH = (headW * 0.40f).toInt().coerceIn(5, 9)
    val maxArea = (headW * headW * 0.16f).toInt().coerceIn(16, 40)
    val idealEyeY = skullTopGy + headW * 0.42f

    val visited = HashSet<EyePixel>()
    val candidates = mutableListOf<EyeCluster>()

    // Seed selector depends on whether the Pokémon's face skin itself is white/cream or colored
    fun isEyeSeed(x: Int, y: Int): Boolean {
      val c = grid[y][x]
      if (isTransparent(c)) return false
      if (isAdjacentToTransparent(grid, gw, gh, x, y)) return false
      return if (isWhiteSkinned) {
        isOutline(c) && hasSkinSurround(grid, gw, gh, x, y, skinColor)
      } else {
        isBrightNeutral(c) || isEyeDarkBead(grid, gw, gh, x, y, skinColor)
      }
    }

    for (sy in eyeTop..eyeBottom) {
      for (sx in eyeLeft..eyeRight) {
        val start = EyePixel(sx, sy)
        if (start in visited || !isEyeSeed(sx, sy)) continue

        // 1. Flood-fill compact seed pixels (white sclera OR dark pupil dot)
        val seedCluster = linkedSetOf<EyePixel>()
        val queue = ArrayDeque<EyePixel>()
        queue.add(start)
        visited.add(start)

        var aborted = false
        while (queue.isNotEmpty()) {
          val cur = queue.removeFirst()
          if (isAdjacentToTransparent(grid, gw, gh, cur.x, cur.y)) {
            aborted = true
            break
          }
          seedCluster.add(cur)
          if (seedCluster.size > maxArea) {
            aborted = true
            break
          }

          val neighbors = arrayOf(
            EyePixel(cur.x - 1, cur.y),
            EyePixel(cur.x + 1, cur.y),
            EyePixel(cur.x, cur.y - 1),
            EyePixel(cur.x, cur.y + 1),
          )
          for (nb in neighbors) {
            if (nb.x !in eyeLeft..eyeRight || nb.y !in eyeTop..eyeBottom) continue
            if (nb in visited || nb in seedCluster) continue
            val nc = grid[nb.y][nb.x]
            if (isTransparent(nc)) continue
            val sameSeedKind =
              if (isWhiteSkinned) {
                isOutline(nc)
              } else {
                isBrightNeutral(nc) || (isDark(nc) && isDark(grid[cur.y][cur.x]) && !isSkinLike(nc, skinColor))
              }
            if (sameSeedKind) {
              visited.add(nb)
              queue.add(nb)
            }
          }
        }

        if (aborted || seedCluster.isEmpty()) continue

        // 2. For sclera-seeded eyes, attach directly adjacent iris/pupil pixels inside socket
        val fullPixels = linkedSetOf<EyePixel>().apply { addAll(seedCluster) }
        var hasWhiteOrIris = seedCluster.any { isBrightNeutral(grid[it.y][it.x]) }
        var hasDarkPupil = seedCluster.any { isDark(grid[it.y][it.x]) }

        if (!isWhiteSkinned && hasWhiteOrIris) {
          val frontier = seedCluster.toList()
          for (sp in frontier) {
            val adj = arrayOf(
              EyePixel(sp.x - 1, sp.y),
              EyePixel(sp.x + 1, sp.y),
              EyePixel(sp.x, sp.y - 1),
              EyePixel(sp.x, sp.y + 1),
            )
            for (nb in adj) {
              if (nb in fullPixels) continue
              if (nb.x !in eyeLeft..eyeRight || nb.y !in eyeTop..eyeBottom) continue
              if (isAdjacentToTransparent(grid, gw, gh, nb.x, nb.y)) continue
              val nc = grid[nb.y][nb.x]
              if (isTransparent(nc) || isSkinLike(nc, skinColor)) continue
              val isVividIris = !isSkinLike(nc, skinColor) && colorDistance(nc, skinColor) > 78f && saturation(nc) >= 0.35f
              val isInteriorPupil = isDark(nc) && countEyeOrSkinNeighbors(grid, gw, gh, nb.x, nb.y, skinColor) >= 3
              if (isVividIris || isInteriorPupil) {
                // Ensure socket stays compact
                val nextMinX = min(fullPixels.minOf { it.x }, nb.x)
                val nextMaxX = max(fullPixels.maxOf { it.x }, nb.x)
                val nextMinY = min(fullPixels.minOf { it.y }, nb.y)
                val nextMaxY = max(fullPixels.maxOf { it.y }, nb.y)
                if (nextMaxX - nextMinX + 1 <= maxW && nextMaxY - nextMinY + 1 <= maxH) {
                  fullPixels.add(nb)
                  if (isVividIris) hasWhiteOrIris = true
                  if (isDark(nc)) hasDarkPupil = true
                }
              }
            }
          }
        }

        val minX = fullPixels.minOf { it.x }
        val maxX = fullPixels.maxOf { it.x }
        val minY = fullPixels.minOf { it.y }
        val maxY = fullPixels.maxOf { it.y }
        val cw = maxX - minX + 1
        val ch = maxY - minY + 1
        if (cw > maxW || ch > maxH || fullPixels.size > maxArea) continue

        // Require at least 2 pixels or clear contrast + interior skin surround
        val hasSurround = hasColoredSkinNeighborhood(grid, gw, gh, minX, maxX, minY, maxY, skinColor)
        if (!hasSurround) continue
        if (fullPixels.size == 1 && !hasDarkPupil && !isBrightNeutral(grid[minY][minX])) continue

        val cy = (minY + maxY) * 0.5f
        val cx = (minX + maxX) * 0.5f
        var score = 10f
        if (hasWhiteOrIris && hasDarkPupil) score += 12f
        if (fullPixels.size in 2..18) score += 4f
        score -= abs(cy - idealEyeY) * 0.9f
        score -= abs(cx - headCxG) * 0.2f

        candidates.add(
          EyeCluster(
            pixels = fullPixels,
            minX = minX,
            maxX = maxX,
            minY = minY,
            maxY = maxY,
            hasWhiteOrIris = hasWhiteOrIris,
            hasDarkPupil = hasDarkPupil,
            score = score,
          )
        )
      }
    }

    return candidates
  }

  private fun selectBestEyes(
    clusters: List<EyeCluster>,
    headCxG: Float,
    skullTopGy: Float,
    headW: Float,
  ): List<EyeCluster> {
    if (clusters.isEmpty()) return emptyList()
    if (clusters.size == 1) {
      val single = clusters.first()
      return if (single.score >= 8f) listOf(single) else emptyList()
    }

    val minSepX = max(3f, headW * 0.18f)
    val maxDiffY = max(3f, headW * 0.30f)

    var bestPair: Pair<EyeCluster, EyeCluster>? = null
    var bestPairScore = Float.NEGATIVE_INFINITY

    for (i in clusters.indices) {
      for (j in i + 1 until clusters.size) {
        val a = clusters[i]
        val b = clusters[j]
        val dx = abs(a.centerX - b.centerX)
        val dy = abs(a.centerY - b.centerY)
        if (dx < minSepX || dy > maxDiffY) continue

        val left = if (a.centerX <= b.centerX) a else b
        val right = if (a.centerX <= b.centerX) b else a
        val bracketsHead = left.centerX <= headCxG + 1.5f && right.centerX >= headCxG - headW * 0.18f
        val midY = (left.centerY + right.centerY) * 0.5f
        val idealY = skullTopGy + headW * 0.42f

        val pairScore =
          left.score +
            right.score +
            (if (bracketsHead) 8f else 0f) -
            dy * 2.2f -
            abs(midY - idealY) * 1.1f

        if (pairScore > bestPairScore) {
          bestPairScore = pairScore
          bestPair = left to right
        }
      }
    }

    if (bestPair != null && bestPairScore >= 14f) {
      return listOf(bestPair.first, bestPair.second)
    }

    val bestSingle = clusters.maxByOrNull { it.score }
    return if (bestSingle != null && bestSingle.score >= 10f) listOf(bestSingle) else emptyList()
  }

  private fun sampleLocalEyelidColor(
    grid: Array<IntArray>,
    gw: Int,
    gh: Int,
    eye: EyeCluster,
    fallbackSkin: Int,
  ): Int {
    val samples = mutableListOf<Int>()
    // Prefer brow skin 1-2 rows directly above the eye, then side cheeks
    val rowCandidates = listOf(eye.minY - 1, eye.minY - 2, eye.maxY + 1)
    for (ry in rowCandidates) {
      if (ry !in 0 until gh) continue
      for (rx in (eye.minX - 1).coerceIn(0, gw - 1)..(eye.maxX + 1).coerceIn(0, gw - 1)) {
        if (EyePixel(rx, ry) in eye.pixels) continue
        val c = grid[ry][rx]
        if (!isTransparent(c) && !isOutline(c) && !isBrightNeutral(c)) {
          samples.add(c)
        }
      }
      if (samples.size >= 2) break
    }
    if (samples.isEmpty()) {
      for (ry in eye.minY..eye.maxY) {
        for (rx in listOf(eye.minX - 1, eye.maxX + 1)) {
          if (rx !in 0 until gw || ry !in 0 until gh) continue
          val c = grid[ry][rx]
          if (!isTransparent(c) && !isOutline(c) && !isBrightNeutral(c)) {
            samples.add(c)
          }
        }
      }
    }
    return if (samples.isNotEmpty()) averageColor(samples) else fallbackSkin
  }

  private fun drawAnatomicalPixelFallback(
    out: Bitmap,
    grid: Array<IntArray>,
    gw: Int,
    gh: Int,
    block: Int,
    headCxG: Float,
    skullTopGy: Float,
    headW: Float,
    tiltDeg: Float,
    fallbackSkin: Int,
    outlineColor: Int,
  ) {
    val baseY = skullTopGy + headW * 0.44f
    val halfSep = (headW * 0.22f).coerceIn(2f, 6f)
    val rad = Math.toRadians(tiltDeg.toDouble())
    val cosA = cos(rad).toFloat()
    val sinA = sin(rad).toFloat()
    val eyeSpan = max(2, (headW * 0.16f).roundToInt())

    listOf(-halfSep, halfSep * 0.65f).forEach { ox ->
      val cx = (headCxG + ox * cosA).roundToInt().coerceIn(2, gw - 3)
      val cy = (baseY + ox * sinA).roundToInt().coerceIn(2, gh - 3)
      for (dx in -(eyeSpan / 2)..(eyeSpan / 2)) {
        val px = (cx + dx).coerceIn(1, gw - 2)
        if (!isTransparent(grid[cy][px])) {
          if (cy - 1 >= 1 && !isTransparent(grid[cy - 1][px]) && !isOutline(grid[cy - 1][px])) {
            paintLogicalBlock(out, px, cy - 1, block, fallbackSkin)
          }
          paintLogicalBlock(out, px, cy, block, outlineColor)
        }
      }
    }
  }

  private fun paintLogicalBlock(bmp: Bitmap, gx: Int, gy: Int, block: Int, color: Int) {
    val startX = gx * block
    val startY = gy * block
    val endX = min(bmp.width, startX + block)
    val endY = min(bmp.height, startY + block)
    for (py in startY until endY) {
      for (px in startX until endX) {
        bmp.setPixel(px, py, color)
      }
    }
  }

  private fun isEyeDarkBead(
    grid: Array<IntArray>,
    gw: Int,
    gh: Int,
    x: Int,
    y: Int,
    skinColor: Int,
  ): Boolean {
    val c = grid[y][x]
    if (!isDark(c)) return false
    if (isSkinLike(c, skinColor)) return false
    // Must be tucked inside skin, NOT part of an outer silhouette line
    var skinNeighbors = 0
    var shineNeighbor = false
    for (dy in -1..1) {
      for (dx in -1..1) {
        if (dx == 0 && dy == 0) continue
        val nx = x + dx
        val ny = y + dy
        if (nx !in 0 until gw || ny !in 0 until gh) return false
        val nc = grid[ny][nx]
        if (isTransparent(nc)) return false
        if (isSkinLike(nc, skinColor)) skinNeighbors++
        if (isBrightNeutral(nc)) shineNeighbor = true
      }
    }
    return shineNeighbor || skinNeighbors >= 4
  }

  private fun hasSkinSurround(
    grid: Array<IntArray>,
    gw: Int,
    gh: Int,
    x: Int,
    y: Int,
    skinColor: Int,
  ): Boolean {
    var count = 0
    for (dy in -1..1) {
      for (dx in -1..1) {
        if (dx == 0 && dy == 0) continue
        val nx = x + dx
        val ny = y + dy
        if (nx in 0 until gw && ny in 0 until gh) {
          val nc = grid[ny][nx]
          if (!isTransparent(nc) && !isOutline(nc) && isSkinLike(nc, skinColor)) count++
        }
      }
    }
    return count >= 2
  }

  private fun countEyeOrSkinNeighbors(
    grid: Array<IntArray>,
    gw: Int,
    gh: Int,
    x: Int,
    y: Int,
    skinColor: Int,
  ): Int {
    var count = 0
    for (dy in -1..1) {
      for (dx in -1..1) {
        if (dx == 0 && dy == 0) continue
        val nx = x + dx
        val ny = y + dy
        if (nx in 0 until gw && ny in 0 until gh) {
          val nc = grid[ny][nx]
          if (!isTransparent(nc) && (isBrightNeutral(nc) || isSkinLike(nc, skinColor))) count++
        }
      }
    }
    return count
  }

  private fun hasColoredSkinNeighborhood(
    grid: Array<IntArray>,
    gw: Int,
    gh: Int,
    minX: Int,
    maxX: Int,
    minY: Int,
    maxY: Int,
    skinColor: Int,
  ): Boolean {
    var ok = 0
    for (y in (minY - 1).coerceIn(0, gh - 1)..(maxY + 1).coerceIn(0, gh - 1)) {
      for (x in (minX - 1).coerceIn(0, gw - 1)..(maxX + 1).coerceIn(0, gw - 1)) {
        if (x in minX..maxX && y in minY..maxY) continue
        val c = grid[y][x]
        if (!isTransparent(c) && !isOutline(c)) {
          if (colorDistance(c, skinColor) < 110f || !isBrightNeutral(c)) ok++
        }
      }
    }
    return ok >= 2
  }

  private fun isAdjacentToTransparent(grid: Array<IntArray>, gw: Int, gh: Int, x: Int, y: Int): Boolean {
    if (x <= 0 || y <= 0 || x >= gw - 1 || y >= gh - 1) return true
    return isTransparent(grid[y - 1][x]) ||
      isTransparent(grid[y + 1][x]) ||
      isTransparent(grid[y][x - 1]) ||
      isTransparent(grid[y][x + 1])
  }

  private fun isTransparent(color: Int): Boolean = Color.alpha(color) < 64

  private fun luminance(color: Int): Float =
    0.299f * Color.red(color) + 0.587f * Color.green(color) + 0.114f * Color.blue(color)

  private fun saturation(color: Int): Float {
    val r = Color.red(color)
    val g = Color.green(color)
    val b = Color.blue(color)
    val mx = max(r, max(g, b))
    val mn = min(r, min(g, b))
    return if (mx <= 0) 0f else (mx - mn) / mx.toFloat()
  }

  private fun isOutline(color: Int): Boolean = !isTransparent(color) && luminance(color) < 62f

  private fun isDark(color: Int): Boolean = !isTransparent(color) && luminance(color) < 74f

  private fun isBrightNeutral(color: Int): Boolean =
    !isTransparent(color) && luminance(color) >= 186f && saturation(color) <= 0.30f &&
      min(Color.red(color), min(Color.green(color), Color.blue(color))) >= 152

  private fun colorDistance(a: Int, b: Int): Float {
    val dr = Color.red(a) - Color.red(b)
    val dg = Color.green(a) - Color.green(b)
    val db = Color.blue(a) - Color.blue(b)
    return kotlin.math.sqrt((dr * dr + dg * dg + db * db).toFloat())
  }

  private fun isSkinLike(c: Int, skin: Int): Boolean =
    !isTransparent(c) && !isDark(c) && colorDistance(c, skin) < 68f

  private fun averageColor(colors: List<Int>): Int {
    if (colors.isEmpty()) return 0xFF5FB09C.toInt()
    var r = 0L
    var g = 0L
    var b = 0L
    for (c in colors) {
      r += Color.red(c)
      g += Color.green(c)
      b += Color.blue(c)
    }
    val n = colors.size.toLong()
    return Color.rgb((r / n).toInt(), (g / n).toInt(), (b / n).toInt())
  }

  private fun blendColor(a: Int, b: Int, ratioB: Float): Int {
    val rA = 1f - ratioB
    val r = (Color.red(a) * rA + Color.red(b) * ratioB).toInt().coerceIn(0, 255)
    val g = (Color.green(a) * rA + Color.green(b) * ratioB).toInt().coerceIn(0, 255)
    val bl = (Color.blue(a) * rA + Color.blue(b) * ratioB).toInt().coerceIn(0, 255)
    return Color.rgb(r, g, bl)
  }
}
