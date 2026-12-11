package com.gabrielifrim.signet.core.data.database

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.gabrielifrim.signet.core.domain.BookmarkEntry
import com.gabrielifrim.signet.core.domain.CropMargins
import com.gabrielifrim.signet.core.domain.CropMode
import com.gabrielifrim.signet.core.domain.OpenTabEntry
import com.gabrielifrim.signet.core.domain.PageTheme
import com.gabrielifrim.signet.core.domain.ReadingPosition
import com.gabrielifrim.signet.core.domain.ScanEnhancement
import com.gabrielifrim.signet.core.domain.ScrollMode

/**
 * Document récemment ouvert et sa position exacte de reprise.
 * Les énumérations sont stockées par nom (ANDROID.md § 4).
 */
@Entity(tableName = "recent_document")
data class RecentDocumentEntity(
    @PrimaryKey
    @ColumnInfo(name = "document_key")
    val documentKey: String,
    @ColumnInfo(name = "display_name")
    val displayName: String,
    @ColumnInfo(name = "uri_string")
    val uriString: String,
    @ColumnInfo(name = "is_uri_persistable", defaultValue = "1")
    val isUriPersistable: Boolean = true,
    @ColumnInfo(name = "page_index")
    val pageIndex: Int,
    @ColumnInfo(name = "page_count")
    val pageCount: Int,
    @ColumnInfo(name = "zoom_scale")
    val zoomScale: Float,
    @ColumnInfo(name = "normalized_offset_x")
    val normalizedOffsetX: Float,
    @ColumnInfo(name = "normalized_offset_y")
    val normalizedOffsetY: Float,
    @ColumnInfo(name = "page_theme")
    val pageTheme: String,
    @ColumnInfo(name = "scroll_mode")
    val scrollMode: String,
    @ColumnInfo(name = "auto_crop_enabled")
    val autoCropEnabled: Boolean,
    @ColumnInfo(name = "crop_mode", defaultValue = "'NONE'")
    val cropMode: String = CropMode.NONE.name,
    @ColumnInfo(name = "manual_crop_left", defaultValue = "0.0")
    val manualCropLeft: Float = 0f,
    @ColumnInfo(name = "manual_crop_top", defaultValue = "0.0")
    val manualCropTop: Float = 0f,
    @ColumnInfo(name = "manual_crop_right", defaultValue = "0.0")
    val manualCropRight: Float = 0f,
    @ColumnInfo(name = "manual_crop_bottom", defaultValue = "0.0")
    val manualCropBottom: Float = 0f,
    @ColumnInfo(name = "horizontal_lock_enabled")
    val horizontalLockEnabled: Boolean,
    @ColumnInfo(name = "cover_page_alone", defaultValue = "1")
    val coverPageAlone: Boolean = true,
    @ColumnInfo(name = "contrast_gain", defaultValue = "1.0")
    val contrastGain: Float = 1.0f,
    @ColumnInfo(name = "gamma_value", defaultValue = "1.0")
    val gammaValue: Float = 1.0f,
    @ColumnInfo(name = "is_favorite")
    val isFavorite: Boolean,
    @ColumnInfo(name = "last_opened_epoch_ms")
    val lastOpenedEpochMs: Long,
) {
    fun toDomain(): ReadingPosition {
        val parsedCropMode = CropMode.entries.firstOrNull { it.name == cropMode }
            ?: if (autoCropEnabled) CropMode.AUTO_UNIFORM else CropMode.NONE
        return ReadingPosition(
            documentKey = documentKey,
            displayName = displayName,
            uriString = uriString,
            isUriPersistable = isUriPersistable,
            pageIndex = pageIndex,
            pageCount = pageCount,
            zoomScale = zoomScale,
            normalizedOffsetX = normalizedOffsetX,
            normalizedOffsetY = normalizedOffsetY,
            pageTheme = PageTheme.entries.firstOrNull { it.name == pageTheme } ?: PageTheme.ORIGINAL,
            scrollMode = ScrollMode.entries.firstOrNull { it.name == scrollMode }
                ?: ScrollMode.CONTINUOUS_VERTICAL,
            autoCropEnabled = parsedCropMode != CropMode.NONE,
            cropMode = parsedCropMode,
            manualCrop = CropMargins(
                left = manualCropLeft,
                top = manualCropTop,
                right = manualCropRight,
                bottom = manualCropBottom,
            ),
            horizontalLockEnabled = horizontalLockEnabled,
            coverPageAlone = coverPageAlone,
            scanEnhancement = ScanEnhancement(
                contrast = contrastGain,
                gamma = gammaValue,
            ),
            isFavorite = isFavorite,
            lastOpenedEpochMs = lastOpenedEpochMs,
        )
    }

    companion object {
        fun fromDomain(pos: ReadingPosition): RecentDocumentEntity = RecentDocumentEntity(
            documentKey = pos.documentKey,
            displayName = pos.displayName,
            uriString = pos.uriString,
            isUriPersistable = pos.isUriPersistable,
            pageIndex = pos.pageIndex,
            pageCount = pos.pageCount,
            zoomScale = pos.zoomScale,
            normalizedOffsetX = pos.normalizedOffsetX,
            normalizedOffsetY = pos.normalizedOffsetY,
            pageTheme = pos.pageTheme.name,
            scrollMode = pos.scrollMode.name,
            autoCropEnabled = pos.cropMode != CropMode.NONE || pos.autoCropEnabled,
            cropMode = pos.cropMode.name,
            manualCropLeft = pos.manualCrop.left,
            manualCropTop = pos.manualCrop.top,
            manualCropRight = pos.manualCrop.right,
            manualCropBottom = pos.manualCrop.bottom,
            horizontalLockEnabled = pos.horizontalLockEnabled,
            coverPageAlone = pos.coverPageAlone,
            contrastGain = pos.scanEnhancement.contrast,
            gammaValue = pos.scanEnhancement.gamma,
            isFavorite = pos.isFavorite,
            lastOpenedEpochMs = pos.lastOpenedEpochMs,
        )
    }
}

/** Signet personnel posé sur une page précise d'un document. */
@Entity(
    tableName = "bookmark",
    indices = [
        Index(value = ["document_key", "page_index"], unique = true),
    ],
)
data class BookmarkEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    val id: Long = 0L,
    @ColumnInfo(name = "document_key")
    val documentKey: String,
    @ColumnInfo(name = "page_index")
    val pageIndex: Int,
    @ColumnInfo(name = "label")
    val label: String,
    @ColumnInfo(name = "created_at_epoch_ms")
    val createdAtEpochMs: Long,
) {
    fun toDomain(): BookmarkEntry = BookmarkEntry(
        id = id,
        documentKey = documentKey,
        pageIndex = pageIndex,
        label = label,
        createdAtEpochMs = createdAtEpochMs,
    )
}

/** Onglet de document ouvert persisté entre deux sessions (J3 multi-documents). */
@Entity(tableName = "open_tab")
data class OpenTabEntity(
    @PrimaryKey
    @ColumnInfo(name = "document_key")
    val documentKey: String,
    @ColumnInfo(name = "display_name")
    val displayName: String,
    @ColumnInfo(name = "uri_string")
    val uriString: String,
    @ColumnInfo(name = "sort_order")
    val sortOrder: Int,
    @ColumnInfo(name = "is_active")
    val isActive: Boolean,
    @ColumnInfo(name = "opened_at_epoch_ms")
    val openedAtEpochMs: Long,
) {
    fun toDomain(): OpenTabEntry = OpenTabEntry(
        documentKey = documentKey,
        displayName = displayName,
        uriString = uriString,
        sortOrder = sortOrder,
        isActive = isActive,
        openedAtEpochMs = openedAtEpochMs,
    )
}
