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
    return runCatching { BitmapFactory.decodeFile(file.absolutePath) }.getOrNull()
  }

  suspend fun ensureSpriteCached(dexNumber: Int): Bitmap? =
    withContext(Dispatchers.IO) {
      loadCachedSpriteBitmap(dexNumber)?.let { return@withContext it }

      val url =
        "https://raw.githubusercontent.com/PokeAPI/sprites/master/sprites/pokemon/$dexNumber.png"
      val req = Request.Builder().url(url).header("User-Agent", "PixelNothingWidgets/1.0").build()
      runCatching {
        client.newCall(req).execute().use { resp ->
          if (!resp.isSuccessful) return@runCatching null
          val bytes = resp.body?.bytes() ?: return@runCatching null
          val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return@runCatching null
          val outFile = spriteFile(dexNumber)
          FileOutputStream(outFile).use { fos ->
            bmp.compress(Bitmap.CompressFormat.PNG, 100, fos)
          }
          bmp
        }
      }.getOrNull()
    }
}
