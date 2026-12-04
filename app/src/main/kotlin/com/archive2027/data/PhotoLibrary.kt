package com.archive2027.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.util.LruCache
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class PhotoLibrary(private val context: Context) {
    private val directory = File(context.filesDir, "stamps")
    private val cache = object : LruCache<String, Bitmap>(24 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap) = value.allocationByteCount
    }

    suspend fun preview(uri: Uri): Bitmap = withContext(Dispatchers.IO) { decode(uri, 950) }

    suspend fun save(uri: Uri): String = withContext(Dispatchers.IO) {
        check(directory.isDirectory || directory.mkdirs()) { "Storage is unavailable." }
        val id = uuid()
        val bitmap = decode(uri, 2200)
        val longest = max(bitmap.width, bitmap.height)
        val thumb = Bitmap.createScaledBitmap(bitmap, (bitmap.width * 256 / longest).coerceAtLeast(1),
            (bitmap.height * 256 / longest).coerceAtLeast(1), true)
        try {
            write(bitmap, file(id, false), 91)
            write(thumb, file(id, true), 82)
            id
        } catch (failure: Exception) {
            file(id, false).delete()
            file(id, true).delete()
            throw failure
        } finally {
            if (thumb !== bitmap) thumb.recycle()
            bitmap.recycle()
        }
    }

    suspend fun get(id: String, small: Boolean): Bitmap? = withContext(Dispatchers.IO) {
        val key = "$id:$small"
        cache.get(key) ?: BitmapFactory.decodeFile(file(id, small).path)?.also { cache.put(key, it) }
    }

    suspend fun yearThumbnails(ids: Collection<String>): Map<String, Bitmap> = withContext(Dispatchers.IO) {
        val options = BitmapFactory.Options().apply { inSampleSize = 8 }
        ids.distinct().mapNotNull { id ->
            val key = "$id:year"
            val thumbnail = cache.get(key) ?: BitmapFactory.decodeFile(file(id, true).path, options)
                ?.also { cache.put(key, it) }
            thumbnail?.let { id to it }
        }.toMap()
    }

    suspend fun delete(id: String) = withContext(Dispatchers.IO) {
        cache.remove("$id:true")
        cache.remove("$id:false")
        cache.remove("$id:year")
        file(id, true).delete()
        file(id, false).delete()
    }

    private fun file(id: String, small: Boolean): File {
        require(id.matches(Regex("[a-f0-9-]{36}")))
        return File(directory, "$id${if (small) ".thumb" else ""}.jpg")
    }

    private fun decode(uri: Uri, limit: Int): Bitmap =
        ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri)) { decoder, info, _ ->
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            val longest = max(info.size.width, info.size.height)
            if (longest > limit) decoder.setTargetSize((info.size.width.toLong() * limit / longest).toInt().coerceAtLeast(1),
                (info.size.height.toLong() * limit / longest).toInt().coerceAtLeast(1))
        }

    private fun write(bitmap: Bitmap, target: File, quality: Int) {
        val temporary = File(target.parentFile, "${target.name}.tmp")
        try {
            FileOutputStream(temporary).use {
                check(bitmap.compress(Bitmap.CompressFormat.JPEG, quality, it))
                it.fd.sync()
            }
            check(temporary.renameTo(target)) { "The stamp could not be saved." }
        } finally {
            temporary.delete()
        }
    }
}
