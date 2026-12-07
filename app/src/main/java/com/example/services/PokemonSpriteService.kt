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
    pixelatedCache[dexNumber]?.let { return it }
    val file = spriteFile(dexNumber)
    if (!file.exists() || file.length() < 64L) return null
    val raw = runCatching { BitmapFactory.decodeFile(file.absolutePath) }.getOrNull() ?: return null
    val enhanced = enhancePixelSprite(raw)
    pixelatedCache[dexNumber] = enhanced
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
        val req = Request.Builder().url(url).header("User-Agent", "SohoTrainer/2.1").build()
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
              pixelatedCache[dexNumber] = enhanced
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
    private val pixelatedCache = ConcurrentHashMap<Int, Bitmap>()

    /**
     * Produces chunky, crisp square pixel-art sprites with zero diagonal smoothing or blur:
     * 1. Trims transparent borders tightly.
     * 2. Quantizes oversized textures down to a pure ~42px logical pixel grid via nearest-neighbor.
     * 3. Integer-upscales 4x via nearest-neighbor so every pixel is an exact sharp square block.
     */
    fun enhancePixelSprite(raw: Bitmap): Bitmap {
      val trimmed = trimTransparentBounds(raw)
      val maxDim = maxOf(trimmed.width, trimmed.height)
      val gridBase =
        if (maxDim > 48) {
          val scaleRatio = 42f / maxDim.toFloat()
          val gw = (trimmed.width * scaleRatio).toInt().coerceAtLeast(16)
          val gh = (trimmed.height * scaleRatio).toInt().coerceAtLeast(16)
          Bitmap.createScaledBitmap(trimmed, gw, gh, false)
        } else {
          trimmed
        }
      return integerPixelUpscale(gridBase, scale = 4)
    }

    /**
     * Exact integer nearest-neighbor pixel upscale so each source pixel maps to [scale] x [scale]
     * uniform square pixels without beveling or anti-aliasing.
     */
    fun integerPixelUpscale(src: Bitmap, scale: Int = 4): Bitmap {
      val s = scale.coerceIn(1, 8)
      if (s == 1) return src
      val w = src.width
      val h = src.height
      if (w < 1 || h < 1) return src

      val inPx = IntArray(w * h)
      src.getPixels(inPx, 0, w, 0, 0, w, h)

      val outW = w * s
      val outH = h * s
      val outPx = IntArray(outW * outH)

      for (y in 0 until h) {
        val inRow = y * w
        for (x in 0 until w) {
          val color = inPx[inRow + x]
          val outBaseX = x * s
          for (dy in 0 until s) {
            val outRow = (y * s + dy) * outW
            for (dx in 0 until s) {
              outPx[outRow + outBaseX + dx] = color
            }
          }
        }
      }

      return Bitmap.createBitmap(outPx, outW, outH, Bitmap.Config.ARGB_8888)
    }

    /**
     * Crops away transparent outer padding so the creature fills circular widgets & Bestiary cards boldly.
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
          if (alpha > 20) {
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
