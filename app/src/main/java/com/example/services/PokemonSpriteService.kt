package com.example.services

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.example.data.model.PokeGameCatalog
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request

class PokemonSpriteService(private val context: Context) {

  private val client = OkHttpClient()

  private fun spriteDir(): File = File(context.filesDir, "poke_sprites").apply { mkdirs() }

  fun spriteFile(dexNumber: Int): File = File(spriteDir(), "pokemon_$dexNumber.png")

  fun isSpriteCached(dexNumber: Int): Boolean {
    val file = spriteFile(dexNumber)
    return file.exists() && file.length() >= 128L
  }

  fun cachedStage1DexPool(): Set<Int> =
    PokeGameCatalog.wildSpawnableList
      .asSequence()
      .map { it.dexNumber }
      .filter { isSpriteCached(it) }
      .toSet()

  fun loadCachedSpriteBitmap(dexNumber: Int): Bitmap? {
    upscaledCache[dexNumber]?.let { return it }
    val file = spriteFile(dexNumber)
    if (!file.exists() || file.length() < 64L) return null
    val raw = runCatching { BitmapFactory.decodeFile(file.absolutePath) }.getOrNull() ?: return null
    val enhanced = enhancePixelSprite(raw)
    upscaledCache[dexNumber] = enhanced
    return enhanced
  }

  suspend fun ensureSpriteCached(dexNumber: Int): Bitmap? =
    withContext(Dispatchers.IO) {
      loadCachedSpriteBitmap(dexNumber)?.let { return@withContext it }

      val candidateUrls =
        listOf(
          "https://raw.githubusercontent.com/PokeAPI/sprites/master/sprites/pokemon/$dexNumber.png",
          "https://raw.githubusercontent.com/PokeAPI/sprites/master/sprites/pokemon/versions/generation-v/black-white/$dexNumber.png",
          "https://raw.githubusercontent.com/PokeAPI/sprites/master/sprites/pokemon/other/official-artwork/$dexNumber.png",
        )

      for (url in candidateUrls) {
        val req = Request.Builder().url(url).header("User-Agent", "SohoPokemon/2.0").build()
        val fetched =
          runCatching {
            client.newCall(req).execute().use { resp ->
              if (!resp.isSuccessful) return@runCatching null
              val bytes = resp.body?.bytes() ?: return@runCatching null
              val raw = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return@runCatching null
              val outFile = spriteFile(dexNumber)
              FileOutputStream(outFile).use { fos ->
                raw.compress(Bitmap.CompressFormat.PNG, 100, fos)
              }
              val enhanced = enhancePixelSprite(raw)
              upscaledCache[dexNumber] = enhanced
              enhanced
            }
          }.getOrNull()
        if (fetched != null) {
          return@withContext fetched
        }
      }
      null
    }

  suspend fun precacheStage1Batch(limit: Int = 18) =
    withContext(Dispatchers.IO) {
      val missing =
        PokeGameCatalog.wildSpawnableList
          .map { it.dexNumber }
          .filterNot { isSpriteCached(it) }
          .shuffled()
          .take(limit)

      missing.forEach { dex ->
        ensureSpriteCached(dex)
      }
    }

  companion object {
    private val upscaledCache = ConcurrentHashMap<Int, Bitmap>()

    fun enhancePixelSprite(raw: Bitmap): Bitmap {
      val trimmed = trimTransparentBounds(raw)
      return if (maxOf(trimmed.width, trimmed.height) <= 128) {
        // Double Scale2x (4x resolution): refines pixel diagonals sharply without blur
        scale2x(scale2x(trimmed))
      } else {
        trimmed
      }
    }

    /**
     * AdvanceMAME Scale2x (EPX) algorithm for genuine pixel-art resolution doubling.
     * Turns 48px sprites into sharp 192px pixel sprites while preserving crisp 1px outlines.
     */
    fun scale2x(src: Bitmap): Bitmap {
      val w = src.width
      val h = src.height
      if (w < 2 || h < 2) return src

      val inPx = IntArray(w * h)
      src.getPixels(inPx, 0, w, 0, 0, w, h)

      val outW = w * 2
      val outH = h * 2
      val outPx = IntArray(outW * outH)

      for (y in 0 until h) {
        val yUp = if (y > 0) y - 1 else y
        val yDn = if (y < h - 1) y + 1 else y
        val row = y * w
        val rowUp = yUp * w
        val rowDn = yDn * w
        val outRow1 = (y * 2) * outW
        val outRow2 = (y * 2 + 1) * outW

        for (x in 0 until w) {
          val xLt = if (x > 0) x - 1 else x
          val xRt = if (x < w - 1) x + 1 else x

          val p = inPx[row + x]
          val a = inPx[rowUp + x]
          val b = inPx[row + xRt]
          val c = inPx[row + xLt]
          val d = inPx[rowDn + x]

          val p1 = if (c == a && c != d && a != b) a else p
          val p2 = if (a == b && a != c && b != d) b else p
          val p3 = if (d == c && d != b && c != a) c else p
          val p4 = if (b == d && b != a && d != c) d else p

          val ox = x * 2
          outPx[outRow1 + ox] = p1
          outPx[outRow1 + ox + 1] = p2
          outPx[outRow2 + ox] = p3
          outPx[outRow2 + ox + 1] = p4
        }
      }

      return Bitmap.createBitmap(outPx, outW, outH, Bitmap.Config.ARGB_8888)
    }

    /**
     * Crops away transparent outer padding of PokeAPI 96x96 sprites so the Pokémon fills
     * the circular widget boldly and is never tiny inside 1x1 or 2x2 cells.
     */
    fun trimTransparentBounds(src: Bitmap): Bitmap {
      val w = src.width
      val h = src.height
      if (w <= 8 || h <= 8) return src

      val pixels = IntArray(w * h)
      src.getPixels(pixels, 0, w, 0, 0, w, h)

      var minX = w
      var minY = h
      var maxX = -1
      var maxY = -1

      for (y in 0 until h) {
        val rowOffset = y * w
        for (x in 0 until w) {
          val alpha = (pixels[rowOffset + x] ushr 24) and 0xFF
          if (alpha > 16) {
            if (x < minX) minX = x
            if (x > maxX) maxX = x
            if (y < minY) minY = y
            if (y > maxY) maxY = y
          }
        }
      }

      if (maxX <= minX || maxY <= minY) return src

      val contentW = maxX - minX + 1
      val contentH = maxY - minY + 1
      val side = maxOf(contentW, contentH)
      val cx = (minX + maxX) / 2
      val cy = (minY + maxY) / 2
      val paddedHalf = ((side * 1.06f) / 2f).toInt().coerceAtLeast(8)

      val left = (cx - paddedHalf).coerceAtLeast(0)
      val top = (cy - paddedHalf).coerceAtLeast(0)
      val right = (cx + paddedHalf).coerceAtMost(w)
      val bottom = (cy + paddedHalf).coerceAtMost(h)
      val cropW = (right - left).coerceAtLeast(1)
      val cropH = (bottom - top).coerceAtLeast(1)

      return runCatching { Bitmap.createBitmap(src, left, top, cropW, cropH) }.getOrDefault(src)
    }
  }
}
