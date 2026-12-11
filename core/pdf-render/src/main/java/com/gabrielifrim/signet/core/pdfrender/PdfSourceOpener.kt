package com.gabrielifrim.signet.core.pdfrender

import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import com.gabrielifrim.signet.core.domain.DocumentFingerprint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.RandomAccessFile

/**
 * Ouvre proprement un PDF depuis un URI content:// (Cale FileProvider, SAF,
 * messageries) ou file://, calcule son empreinte stable SHA-256 pour la reprise
 * exacte, et retombe sur une copie temporaire privée si le flux n'est pas seekable.
 */
class PdfSourceOpener(private val context: Context) {

    suspend fun openSource(
        uri: Uri,
        takePersistablePermission: Boolean = false,
    ): Result<OpenedPdfSource> = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = context.contentResolver
            val persistable = if (uri.scheme == ContentResolver.SCHEME_FILE) {
                true
            } else if (takePersistablePermission) {
                runCatching {
                    resolver.takePersistableUriPermission(
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION,
                    )
                    true
                }.getOrDefault(false)
            } else {
                resolver.persistedUriPermissions.any { it.uri == uri && it.isReadPermission }
            }

            val displayName = OpenedPdfSource.safeDisplayName(uri, queryDisplayName(resolver, uri))

            val directPfd = runCatching { resolver.openFileDescriptor(uri, "r") }.getOrNull()
            if (directPfd != null && directPfd.statSize > 0L && isSeekable(directPfd)) {
                val fingerprint = computeFingerprintFromPfd(directPfd)
                OpenedPdfSource(
                    pfd = directPfd,
                    documentKey = fingerprint,
                    displayName = displayName,
                    uriString = uri.toString(),
                    isPersistableUri = persistable,
                )
            } else {
                directPfd?.close()
                val tempFile = copyToPrivateTempFile(resolver, uri)
                val fingerprint = computeFingerprintFromFile(tempFile)
                val tempPfd = ParcelFileDescriptor.open(tempFile, ParcelFileDescriptor.MODE_READ_ONLY)
                OpenedPdfSource(
                    pfd = tempPfd,
                    documentKey = fingerprint,
                    displayName = displayName,
                    uriString = uri.toString(),
                    isPersistableUri = persistable,
                    tempFilePath = tempFile.absolutePath,
                )
            }
        }
    }

    private fun queryDisplayName(resolver: ContentResolver, uri: Uri): String? {
        if (uri.scheme == ContentResolver.SCHEME_FILE) {
            return uri.path?.let { File(it).name }
        }
        return runCatching {
            resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) cursor.getString(idx) else null
                } else {
                    null
                }
            }
        }.getOrNull()
    }

    private fun isSeekable(pfd: ParcelFileDescriptor): Boolean {
        return runCatching {
            FileInputStream(pfd.fileDescriptor).channel.use { ch ->
                val pos = ch.position()
                ch.position(0L)
                ch.position(pos)
                true
            }
        }.getOrDefault(false)
    }

    private fun computeFingerprintFromPfd(pfd: ParcelFileDescriptor): String {
        val dup = pfd.dup()
        return dup.use { duplicated ->
            val size = duplicated.statSize.coerceAtLeast(0L)
            FileInputStream(duplicated.fileDescriptor).use { fis ->
                val ch = fis.channel
                val sampleLen = minOf(size, DocumentFingerprint.SAMPLE_SIZE_BYTES.toLong()).toInt()
                val head = ByteArray(sampleLen)
                ch.position(0L)
                readFully(fis, head)

                val tail = if (size > sampleLen) {
                    val tailLen = minOf(size, DocumentFingerprint.SAMPLE_SIZE_BYTES.toLong()).toInt()
                    val buf = ByteArray(tailLen)
                    ch.position((size - tailLen).coerceAtLeast(0L))
                    readFully(fis, buf)
                    buf
                } else {
                    head
                }
                DocumentFingerprint.compute(size, head, tail)
            }
        }
    }

    private fun computeFingerprintFromFile(file: File): String {
        val size = file.length()
        val sampleLen = minOf(size, DocumentFingerprint.SAMPLE_SIZE_BYTES.toLong()).toInt()
        val head = ByteArray(sampleLen)
        val tail = ByteArray(sampleLen)
        RandomAccessFile(file, "r").use { raf ->
            raf.seek(0L)
            raf.readFully(head)
            raf.seek((size - sampleLen).coerceAtLeast(0L))
            raf.readFully(tail)
        }
        return DocumentFingerprint.compute(size, head, tail)
    }

    private fun readFully(fis: FileInputStream, buffer: ByteArray) {
        var offset = 0
        while (offset < buffer.size) {
            val read = fis.read(buffer, offset, buffer.size - offset)
            if (read <= 0) break
            offset += read
        }
    }

    private fun copyToPrivateTempFile(resolver: ContentResolver, uri: Uri): File {
        val dir = File(context.cacheDir, "opened").apply { mkdirs() }
        // Nettoie les anciennes copies temporaires au-delà de 3 fichiers
        dir.listFiles()
            ?.sortedByDescending { it.lastModified() }
            ?.drop(3)
            ?.forEach { runCatching { it.delete() } }

        val target = File(dir, "doc_${System.currentTimeMillis()}.pdf")
        val tmp = File(dir, "${target.name}.tmp")
        val input = resolver.openInputStream(uri)
            ?: throw IllegalStateException("Impossible d'ouvrir le flux PDF : $uri")
        input.use { src ->
            FileOutputStream(tmp).use { dst ->
                src.copyTo(dst, bufferSize = 64 * 1024)
                dst.fd.sync()
            }
        }
        if (!tmp.renameTo(target)) {
            tmp.copyTo(target, overwrite = true)
            tmp.delete()
        }
        return target
    }
}
