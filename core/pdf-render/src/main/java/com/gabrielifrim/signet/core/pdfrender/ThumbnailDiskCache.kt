package com.gabrielifrim.signet.core.pdfrender

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

/**
 * Cache de miniatures hybride (mémoire LRU + disque LRU borné avec écriture
 * atomique .tmp -> sync -> rename, audit 01 § 5).
 */
class ThumbnailDiskCache(
    context: Context,
    private val maxDiskBytes: Long = 48L * 1024L * 1024L,
    maxMemoryBytes: Int = 12 * 1024 * 1024,
) {
    private val rootDir = File(context.cacheDir, "thumbnails").apply { mkdirs() }

    private val memoryCache = object : LruCache<String, Bitmap>(maxMemoryBytes) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.allocationByteCount
    }

    suspend fun getOrRender(
        documentKey: String,
        pageIndex: Int,
        widthPx: Int,
        heightPx: Int,
        render: suspend () -> Bitmap?,
    ): Bitmap? {
        val key = "${documentKey.take(16)}_p${pageIndex}_${widthPx}"
        memoryCache.get(key)?.takeUnless { it.isRecycled }?.let { return it }

        val file = fileFor(documentKey, pageIndex, widthPx)
        val fromDisk = withContext(Dispatchers.IO) {
            if (file.isFile && file.length() > 0L) {
                runCatching {
                    file.setLastModified(System.currentTimeMillis())
                    BitmapFactory.decodeFile(file.absolutePath)
                }.getOrNull()
            } else {
                null
            }
        }
        if (fromDisk != null) {
            memoryCache.put(key, fromDisk)
            return fromDisk
        }

        val rendered = render() ?: return null
        memoryCache.put(key, rendered)
        withContext(Dispatchers.IO) {
            writeAtomic(file, rendered)
            evictDiskIfNeeded()
        }
        return rendered
    }

    private fun fileFor(documentKey: String, pageIndex: Int, widthPx: Int): File {
        val docDir = File(rootDir, documentKey.take(16)).apply { mkdirs() }
        return File(docDir, "p_${pageIndex}_w$widthPx.webp")
    }

    private fun writeAtomic(target: File, bitmap: Bitmap) {
        val tmp = File(target.parentFile, "${target.name}.tmp")
        runCatching {
            FileOutputStream(tmp).use { out ->
                val format = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    Bitmap.CompressFormat.WEBP_LOSSY
                } else {
                    @Suppress("DEPRECATION")
                    Bitmap.CompressFormat.WEBP
                }
                bitmap.compress(format, 82, out)
                out.flush()
                out.fd.sync()
            }
            if (!tmp.renameTo(target)) {
                tmp.copyTo(target, overwrite = true)
                tmp.delete()
            }
        }.onFailure {
            runCatching { tmp.delete() }
        }
    }

    private fun evictDiskIfNeeded() {
        val files = rootDir.walkTopDown()
            .filter { it.isFile && !it.name.endsWith(".tmp") }
            .toList()
        var total = files.sumOf { it.length() }
        if (total <= maxDiskBytes) return
        val targetBytes = (maxDiskBytes * 3) / 4
        for (file in files.sortedBy { it.lastModified() }) {
            if (total <= targetBytes) break
            val len = file.length()
            if (file.delete()) {
                total -= len
            }
        }
    }
}
