package com.example.services

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request

class PokemonSpriteService(private val context: Context) {

  private val client = OkHttpClient()

  private fun spriteDir(): File = File(context.filesDir, "poke_sprites").apply { mkdirs() }

  fun spriteFile(dexNumber: Int): File = File(spriteDir(), "pokemon_$dexNumber.png")

  fun loadCachedSpriteBitmap(dexNumber: Int): Bitmap? {
    val file = spriteFile(dexNumber)
    if (!file.exists() || file.length() < 64L) return null
    val raw = runCatching { BitmapFactory.decodeFile(file.absolutePath) }.getOrNull() ?: return null
    return trimTransparentBounds(raw)
  }

  suspend fun ensureSpriteCached(dexNumber: Int): Bitmap? =
    withContext(Dispatchers.IO) {
      loadCachedSpriteBitmap(dexNumber)?.let { return@withContext it }

      val url =
        "https://raw.githubusercontent.com/PokeAPI/sprites/master/sprites/pokemon/$dexNumber.png"
      val req = Request.Builder().url(url).header("User-Agent", "SohoPokemonTrainer/1.0").build()
      runCatching {
        client.newCall(req).execute().use { resp ->
          if (!resp.isSuccessful) return@runCatching null
          val bytes = resp.body?.bytes() ?: return@runCatching null
          val raw = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return@runCatching null
          val outFile = spriteFile(dexNumber)
          FileOutputStream(outFile).use { fos ->
            raw.compress(Bitmap.CompressFormat.PNG, 100, fos)
          }
          trimTransparentBounds(raw)
        }
      }.getOrNull()
    }

  companion object {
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
      val paddedHalf = ((side * 1.08f) / 2f).toInt().coerceAtLeast(8)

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
