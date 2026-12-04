package com.archive2027.data

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

class ArchiveBackup(
    private val context: Context,
    private val store: ArchiveStore,
    private val photos: File = File(context.filesDir, "stamps")
) {

    suspend fun exportTo(uri: Uri) = withContext(Dispatchers.IO) {
        val backup = store.backupSnapshot()
        val files = photoNames(backup)
        check(files.all { File(photos, it).isFile }) { "A stamp image is missing from this archive." }
        val destination = checkNotNull(context.contentResolver.openOutputStream(uri, "wt")) { "This location is unavailable." }
        ZipOutputStream(destination.buffered()).use { zip ->
            zip.putNextEntry(ZipEntry(METADATA))
            zip.write(backup.toString().toByteArray(Charsets.UTF_8))
            zip.closeEntry()
            files.forEach { name ->
                zip.putNextEntry(ZipEntry("stamps/$name"))
                File(photos, name).inputStream().use { it.copyTo(zip) }
                zip.closeEntry()
            }
        }
    }

    suspend fun restoreFrom(uri: Uri) = withContext(Dispatchers.IO) {
        val folder = File(context.cacheDir, "restore-${uuid()}")
        check(folder.mkdirs()) { "There is no space to stage this backup." }
        try {
            val backup = stage(uri, folder)
            val incoming = photoNames(backup)
            check(folder.list().orEmpty().toSet() == incoming) { "The backup is missing one or more stamp images." }
            check(incoming.isEmpty() || photos.isDirectory || photos.mkdirs()) { "Stamp storage is unavailable." }
            val installed = mutableListOf<File>()
            try {
                incoming.forEach { name ->
                    val candidate = File(folder, name)
                    validatePhoto(candidate)
                    val target = File(photos, name)
                    if (target.exists()) {
                        check(target.length() == candidate.length() && target.sameBytes(candidate)) {
                            "A stamp image conflicts with this backup."
                        }
                    } else {
                        check(candidate.renameTo(target)) { "A stamp image could not be restored." }
                        installed += target
                    }
                }
                store.restoreSnapshot(backup)
            } catch (failure: Exception) {
                installed.forEach(File::delete)
                throw failure
            }
            photos.listFiles().orEmpty().filter { PICTURE.matches(it.name) && it.name !in incoming }.forEach(File::delete)
        } finally {
            folder.deleteRecursively()
        }
    }

    private fun stage(uri: Uri, folder: File): JSONObject {
        val input = checkNotNull(context.contentResolver.openInputStream(uri)) { "The backup file is unavailable." }
        return ZipInputStream(input.buffered()).use { zip ->
            check(zip.nextEntry?.name == METADATA) { "Choose a 2027 archive backup." }
            val bytes = java.io.ByteArrayOutputStream()
            copyBounded(zip, bytes, 64L * 1024 * 1024)
            val backup = JSONObject(bytes.toString(Charsets.UTF_8.name()))
            check(backup.optString("format") == "2027.archive" && backup.optInt("version") == 1) { "This backup format is unsupported." }
            val expected = photoNames(backup)
            val received = HashSet<String>()
            var total = 0L
            while (true) {
                val item = zip.nextEntry ?: break
                val name = item.name.removePrefix("stamps/")
                check(item.name == "stamps/$name" && name in expected && received.add(name)) {
                    "The backup contains an unexpected file."
                }
                val target = File(folder, name)
                total += target.outputStream().buffered().use { copyBounded(zip, it, 15L * 1024 * 1024) }
                check(total <= 8L * 1024 * 1024 * 1024) { "The backup is too large for a single restore." }
            }
            backup
        }
    }

    private fun photoNames(backup: JSONObject): Set<String> {
        val days = backup.getJSONObject("tables").getJSONArray("days")
        return buildSet {
            repeat(days.length()) { i ->
                val row = days.getJSONObject(i)
                if (!row.isNull("photo")) {
                    val id = row.getString("photo")
                    check(UUID.fromString(id).toString() == id) { "The backup contains an invalid image identifier." }
                    add("$id.jpg")
                    add("$id.thumb.jpg")
                }
            }
        }
    }

    private fun validatePhoto(file: File) {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.path, bounds)
        val limit = if (file.name.endsWith(".thumb.jpg")) 256 else 2200
        check(bounds.outMimeType == "image/jpeg" && bounds.outWidth in 1..limit && bounds.outHeight in 1..limit) {
            "The backup contains an invalid stamp image."
        }
    }

    private fun File.sameBytes(other: File): Boolean =
        java.io.DataInputStream(inputStream().buffered()).use { a ->
            java.io.DataInputStream(other.inputStream().buffered()).use { b ->
                val left = ByteArray(8192)
                val right = ByteArray(8192)
                var remaining = length()
                while (remaining > 0) {
                    val count = minOf(remaining, left.size.toLong()).toInt()
                    a.readFully(left, 0, count)
                    b.readFully(right, 0, count)
                    if ((0 until count).any { left[it] != right[it] }) return false
                    remaining -= count
                }
                true
            }
        }

    private fun copyBounded(input: InputStream, output: OutputStream, limit: Long): Long {
        val data = ByteArray(8192)
        var total = 0L
        while (true) {
            val count = input.read(data)
            if (count == -1) return total
            total += count
            check(total <= limit) { "The backup contains an oversized entry." }
            output.write(data, 0, count)
        }
    }

    companion object {
        private const val METADATA = "archive.json"
        private val PICTURE = Regex("[0-9a-f-]{36}(\\.thumb)?\\.jpg")
    }
}
