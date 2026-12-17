package com.example.ourdraft.platform

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

/**
 * Menyimpan dan mengompres gambar lampiran dari galeri ke penyimpanan internal aplikasi
 * agar tampil cepat dan tetap tersimpan permanen saat aplikasi ditutup.
 */
object ImageStorageHelper {

    suspend fun saveCompressedImage(context: Context, sourceUri: Uri): String? =
        withContext(Dispatchers.IO) {
            runCatching {
                val inputStream = context.contentResolver.openInputStream(sourceUri) ?: return@runCatching null
                val original = inputStream.use { BitmapFactory.decodeStream(it) } ?: return@runCatching null

                val maxDim = 720f
                val scale = minOf(1f, maxDim / maxOf(original.width, original.height))
                val targetW = (original.width * scale).toInt().coerceAtLeast(1)
                val targetH = (original.height * scale).toInt().coerceAtLeast(1)
                val resized = if (scale < 1f) {
                    Bitmap.createScaledBitmap(original, targetW, targetH, true)
                } else {
                    original
                }

                val dir = File(context.filesDir, "note_images").apply { mkdirs() }
                val outFile = File(dir, "img_${UUID.randomUUID()}.jpg")
                FileOutputStream(outFile).use { fos ->
                    resized.compress(Bitmap.CompressFormat.JPEG, 82, fos)
                }
                if (resized !== original) resized.recycle()
                original.recycle()
                outFile.absolutePath
            }.getOrNull()
        }
}
