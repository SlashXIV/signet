package com.gabrielifrim.signet.core.pdfedit

import java.io.File

enum class PageImageFormat(val extension: String, val mimeType: String) {
    PNG("png", "image/png"),
    WEBP("webp", "image/webp"),
}

data class EditProgress(
    val completedSteps: Int,
    val totalSteps: Int,
) {
    val fraction: Float
        get() = if (totalSteps > 0) (completedSteps.toFloat() / totalSteps).coerceIn(0f, 1f) else 0f
}

data class PdfEditOutput(
    val outputFile: File,
    val pageCount: Int,
    val sizeBytes: Long,
)

data class PdfSplitOutput(
    val files: List<PdfEditOutput>,
)

data class PageImagesExportOutput(
    val outputDir: File,
    val files: List<File>,
    val totalBytes: Long,
)

sealed interface PdfEditResult<out T> {
    data class Success<T>(val value: T) : PdfEditResult<T>
    data object Cancelled : PdfEditResult<Nothing>
    data class Failure(val message: String, val cause: Throwable? = null) : PdfEditResult<Nothing>
}

data class PdfSource(
    val uri: android.net.Uri,
    val password: String? = null,
)

/** Une page du document produit : page [page] de la source [source], tournée de [quarterTurns] × 90° en plus. */
data class PagePlanEntry(
    val source: Int,
    val page: Int,
    val quarterTurns: Int = 0,
)
