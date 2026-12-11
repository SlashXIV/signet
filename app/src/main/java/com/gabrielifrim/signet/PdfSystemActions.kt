package com.gabrielifrim.signet

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import androidx.core.content.FileProvider
import androidx.core.net.toUri
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

/**
 * Actions système hors ligne : copie presse-papiers, partage de PDF,
 * impression système Android et ouverture déléguée d'un lien externe
 * (aucune permission INTERNET dans Signet).
 */
object PdfSystemActions {

    fun copyToClipboard(context: Context, label: String, text: String) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
        cm.setPrimaryClip(ClipData.newPlainText(label, text))
    }

    fun openExternalUrl(context: Context, url: String) {
        val uri = runCatching { url.trim().toUri() }.getOrNull() ?: return
        val scheme = uri.scheme?.lowercase()
        if (scheme != "http" && scheme != "https" && scheme != "mailto") return
        val intent = Intent(Intent.ACTION_VIEW, uri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun sharePdf(
        context: Context,
        uriString: String,
        tempFilePath: String?,
        displayName: String,
        chooserTitle: String,
    ) {
        val shareUri = resolveShareableUri(context, uriString, tempFilePath, displayName) ?: return
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, shareUri)
            putExtra(Intent.EXTRA_TITLE, displayName)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            clipData = ClipData.newUri(context.contentResolver, displayName, shareUri)
        }
        runCatching {
            context.startActivity(Intent.createChooser(send, chooserTitle))
        }
    }

    fun shareLocalFile(
        context: Context,
        file: File,
        mimeType: String,
        chooserTitle: String,
    ) {
        if (!file.isFile) return
        val uri = runCatching {
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        }.getOrNull() ?: return
        val send = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TITLE, file.name)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            clipData = ClipData.newUri(context.contentResolver, file.name, uri)
        }
        runCatching { context.startActivity(Intent.createChooser(send, chooserTitle)) }
    }

    fun shareLocalFiles(
        context: Context,
        files: List<File>,
        mimeType: String,
        chooserTitle: String,
    ) {
        val valid = files.filter { it.isFile }
        if (valid.isEmpty()) return
        if (valid.size == 1) {
            shareLocalFile(context, valid.first(), mimeType, chooserTitle)
            return
        }
        val uris = ArrayList<Uri>(valid.size)
        valid.forEach { file ->
            runCatching {
                FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            }.getOrNull()?.let { uris += it }
        }
        if (uris.isEmpty()) return
        val send = Intent(Intent.ACTION_SEND_MULTIPLE).apply {
            type = mimeType
            putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            val clip = ClipData.newUri(context.contentResolver, valid.first().name, uris.first())
            for (i in 1 until uris.size) {
                clip.addItem(ClipData.Item(uris[i]))
            }
            clipData = clip
        }
        runCatching { context.startActivity(Intent.createChooser(send, chooserTitle)) }
    }

    fun copyLocalFileToSafUri(context: Context, sourceFile: File, destUri: Uri): Boolean {
        if (!sourceFile.isFile) return false
        return runCatching {
            FileInputStream(sourceFile).use { input ->
                context.contentResolver.openOutputStream(destUri)?.use { output ->
                    input.copyTo(output, bufferSize = 64 * 1024)
                    output.flush()
                } ?: return false
            }
            true
        }.getOrDefault(false)
    }

    fun fileProviderUri(context: Context, file: File): Uri? =
        runCatching {
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        }.getOrNull()

    fun printPdf(
        context: Context,
        uriString: String,
        tempFilePath: String?,
        displayName: String,
    ) {
        val manager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
        val adapter = object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback,
                extras: Bundle?,
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback.onLayoutCancelled()
                    return
                }
                val info = PrintDocumentInfo.Builder(displayName)
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .setPageCount(PrintDocumentInfo.PAGE_COUNT_UNKNOWN)
                    .build()
                callback.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>?,
                destination: ParcelFileDescriptor,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback,
            ) {
                try {
                    val input = openInputStream(context, uriString, tempFilePath)
                        ?: throw IllegalStateException("Flux PDF indisponible pour impression.")
                    input.use { src ->
                        FileOutputStream(destination.fileDescriptor).use { dst ->
                            val buf = ByteArray(32 * 1024)
                            while (true) {
                                if (cancellationSignal?.isCanceled == true) {
                                    callback.onWriteCancelled()
                                    return
                                }
                                val read = src.read(buf)
                                if (read <= 0) break
                                dst.write(buf, 0, read)
                            }
                            dst.flush()
                        }
                    }
                    callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (t: Throwable) {
                    callback.onWriteFailed(t.message)
                }
            }
        }
        runCatching { manager.print(displayName, adapter, null) }
    }

    private fun resolveShareableUri(
        context: Context,
        uriString: String,
        tempFilePath: String?,
        displayName: String,
    ): Uri? {
        if (!tempFilePath.isNullOrBlank()) {
            val f = File(tempFilePath)
            if (f.isFile) {
                return runCatching {
                    FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", f)
                }.getOrNull()
            }
        }
        val parsed = runCatching { uriString.toUri() }.getOrNull() ?: return null
        if (parsed.scheme == "content") {
            // Copie dans cache/shared pour garantir la permission de lecture vers toute app cible
            val dir = File(context.cacheDir, "shared").apply { mkdirs() }
            dir.listFiles()?.sortedByDescending { it.lastModified() }?.drop(2)?.forEach { it.delete() }
            val safeName = displayName.replace(Regex("[^A-Za-z0-9._-]"), "_").ifBlank { "document.pdf" }
            val dst = File(dir, safeName)
            val tmp = File(dir, "$safeName.tmp")
            return runCatching {
                context.contentResolver.openInputStream(parsed)?.use { src ->
                    FileOutputStream(tmp).use { out ->
                        src.copyTo(out)
                        out.fd.sync()
                    }
                } ?: return parsed
                if (!tmp.renameTo(dst)) {
                    tmp.copyTo(dst, overwrite = true)
                    tmp.delete()
                }
                FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", dst)
            }.getOrDefault(parsed)
        }
        return null
    }

    private fun openInputStream(
        context: Context,
        uriString: String,
        tempFilePath: String?,
    ): java.io.InputStream? {
        if (!tempFilePath.isNullOrBlank()) {
            val f = File(tempFilePath)
            if (f.isFile) return FileInputStream(f)
        }
        val parsed = runCatching { uriString.toUri() }.getOrNull() ?: return null
        return context.contentResolver.openInputStream(parsed)
    }
}
