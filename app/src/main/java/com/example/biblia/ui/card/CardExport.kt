package com.example.biblia.ui.card

import android.content.ClipData
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Verse-card export: PNG to the cache for the share sheet (FileProvider), and
 * "Save image" to Pictures/BibliaKo through MediaStore on Android 10+, or to a
 * user-picked document (SAF) below 10 — the app asks for no storage permission.
 */
object CardExport {

    /** Gallery folder under Pictures. */
    const val FOLDER = "BibliaKo"

    /** Share-sheet file name inside the cache "cards" directory. */
    const val CACHE_NAME = "verse-card.png"

    /** "biblia-ko-20260101-153000.png". */
    fun fileName(now: Long = System.currentTimeMillis()): String {
        val stamp = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date(now))
        return "biblia-ko-$stamp.png"
    }

    /** Writes the PNG to cacheDir/cards for sharing; null on failure. */
    suspend fun writeCachePng(
        context: Context,
        bitmap: Bitmap,
        name: String = CACHE_NAME,
    ): File? = withContext(Dispatchers.IO) {
        runCatching {
            val dir = File(context.cacheDir, "cards").apply { mkdirs() }
            val file = File(dir, name)
            FileOutputStream(file).use { out ->
                if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)) error("PNG encode failed")
            }
            file
        }.getOrNull()
    }

    /** Share sheet for a cached PNG (read-only grant to the chosen app). */
    fun share(context: Context, file: File): Boolean = runCatching {
        val uri = FileProvider.getUriForFile(context, context.packageName + ".fileprovider", file)
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            clipData = ClipData.newUri(context.contentResolver, "verse-card", uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(send, null))
    }.isSuccess

    /** Android 10+: saves to Pictures/BibliaKo with MediaStore — no permission needed. */
    suspend fun saveToGallery(
        context: Context,
        bitmap: Bitmap,
        name: String = fileName(),
    ): Boolean = withContext(Dispatchers.IO) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return@withContext false
        runCatching {
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, name)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/" + FOLDER)
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: error("MediaStore insert failed")
            try {
                resolver.openOutputStream(uri).use { out ->
                    if (out == null || !bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)) {
                        error("PNG write failed")
                    }
                }
                resolver.update(
                    uri,
                    ContentValues().apply { put(MediaStore.Images.Media.IS_PENDING, 0) },
                    null, null,
                )
            } catch (t: Throwable) {
                runCatching { resolver.delete(uri, null, null) }
                throw t
            }
            true
        }.getOrDefault(false)
    }

    /** Android 7–9: writes the PNG into the document the user picked (SAF). */
    suspend fun writeToUri(context: Context, bitmap: Bitmap, uri: Uri): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            context.contentResolver.openOutputStream(uri)?.use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            } ?: false
        }.getOrDefault(false)
    }
}
