package com.example.services

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import com.example.data.model.PhotoEntry
import com.example.data.model.PhotoSourceType
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request

class PhotoCloudSyncService(private val context: Context) {

  private val client = OkHttpClient()

  private fun cacheDir(): File = File(context.filesDir, "photo_cache").apply { mkdirs() }

  suspend fun importFromUri(
    uri: Uri,
    sourceType: PhotoSourceType,
  ): PhotoEntry? =
    withContext(Dispatchers.IO) {
      runCatching {
        val displayName = resolveDisplayName(uri) ?: "Фото ${System.currentTimeMillis() % 10000}"
        val id = "photo_${UUID.randomUUID().toString().take(8)}"
        val targetFile = File(cacheDir(), "$id.jpg")

        val rawBytes =
          context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return@withContext null
        val saved = decodeAndSaveCompressed(rawBytes, targetFile) ?: return@withContext null

        PhotoEntry(
          id = id,
          title = displayName.substringBeforeLast('.'),
          sourceType = sourceType,
          localPath = saved.absolutePath,
        )
      }.getOrNull()
    }

  suspend fun importFromCloudUrl(url: String, customTitle: String? = null): Result<PhotoEntry> =
    withContext(Dispatchers.IO) {
      runCatching {
        val normalizedUrl = url.trim()
        require(normalizedUrl.startsWith("https://") || normalizedUrl.startsWith("http://")) {
          "Ссылка должна начинаться с https:// или http://"
        }
        val request =
          Request.Builder()
            .url(normalizedUrl)
            .header("User-Agent", "PixelWidgets/1.0")
            .build()

        client.newCall(request).execute().use { response ->
          require(response.isSuccessful) { "Сервер ответил кодом ${response.code}" }
          val bytes = response.body?.bytes() ?: error("Пустой ответ от облачного хранилища")
          val id = "cloud_${UUID.randomUUID().toString().take(8)}"
          val targetFile = File(cacheDir(), "$id.jpg")
          val saved =
            decodeAndSaveCompressed(bytes, targetFile)
              ?: error("Файл по ссылке не является корректным изображением")

          val derivedTitle =
            customTitle?.takeIf { it.isNotBlank() }
              ?: Uri.parse(normalizedUrl).lastPathSegment?.substringBeforeLast('.')?.take(28)
              ?: "Облачное фото"

          PhotoEntry(
            id = id,
            title = derivedTitle,
            sourceType = PhotoSourceType.CLOUD_URL,
            localPath = saved.absolutePath,
            cloudUrl = normalizedUrl,
          )
        }
      }
    }

  suspend fun refreshCloudPhotos(photos: List<PhotoEntry>): Int =
    withContext(Dispatchers.IO) {
      var refreshed = 0
      photos
        .filter { it.sourceType == PhotoSourceType.CLOUD_URL && !it.cloudUrl.isNullOrBlank() }
        .forEach { entry ->
          val url = entry.cloudUrl ?: return@forEach
          val path = entry.localPath ?: return@forEach
          runCatching {
            val req = Request.Builder().url(url).build()
            client.newCall(req).execute().use { resp ->
              if (resp.isSuccessful) {
                val bytes = resp.body?.bytes()
                if (bytes != null && decodeAndSaveCompressed(bytes, File(path)) != null) {
                  refreshed++
                }
              }
            }
          }
        }
      refreshed
    }

  fun deleteCachedFile(entry: PhotoEntry) {
    entry.localPath?.let { path ->
      runCatching { File(path).delete() }
    }
  }

  private fun decodeAndSaveCompressed(bytes: ByteArray, outFile: File): File? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

    var sample = 1
    while (bounds.outWidth / sample > 1440 || bounds.outHeight / sample > 1440) {
      sample *= 2
    }
    val opts = BitmapFactory.Options().apply { inSampleSize = sample }
    val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts) ?: return null
    FileOutputStream(outFile).use { fos ->
      bmp.compress(Bitmap.CompressFormat.JPEG, 88, fos)
    }
    bmp.recycle()
    return outFile
  }

  private fun resolveDisplayName(uri: Uri): String? {
    return runCatching {
      context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
        ?.use { cursor ->
          if (cursor.moveToFirst()) {
            val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (idx >= 0) cursor.getString(idx) else null
          } else {
            null
          }
        }
    }.getOrNull()
  }
}
