package com.gabrielifrim.signet.core.data.database

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.gabrielifrim.signet.core.domain.BookmarkEntry
import com.gabrielifrim.signet.core.domain.PageTheme
import com.gabrielifrim.signet.core.domain.ReadingPosition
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
    @ColumnInfo(name = "horizontal_lock_enabled")
    val horizontalLockEnabled: Boolean,
    @ColumnInfo(name = "is_favorite")
    val isFavorite: Boolean,
    @ColumnInfo(name = "last_opened_epoch_ms")
    val lastOpenedEpochMs: Long,
) {
    fun toDomain(): ReadingPosition = ReadingPosition(
        documentKey = documentKey,
        displayName = displayName,
        uriString = uriString,
        pageIndex = pageIndex,
        pageCount = pageCount,
        zoomScale = zoomScale,
        normalizedOffsetX = normalizedOffsetX,
        normalizedOffsetY = normalizedOffsetY,
        pageTheme = PageTheme.entries.firstOrNull { it.name == pageTheme } ?: PageTheme.ORIGINAL,
        scrollMode = ScrollMode.entries.firstOrNull { it.name == scrollMode }
            ?: ScrollMode.CONTINUOUS_VERTICAL,
        autoCropEnabled = autoCropEnabled,
        horizontalLockEnabled = horizontalLockEnabled,
        isFavorite = isFavorite,
        lastOpenedEpochMs = lastOpenedEpochMs,
    )

    companion object {
        fun fromDomain(pos: ReadingPosition): RecentDocumentEntity = RecentDocumentEntity(
            documentKey = pos.documentKey,
            displayName = pos.displayName,
            uriString = pos.uriString,
            pageIndex = pos.pageIndex,
            pageCount = pos.pageCount,
            zoomScale = pos.zoomScale,
            normalizedOffsetX = pos.normalizedOffsetX,
            normalizedOffsetY = pos.normalizedOffsetY,
            pageTheme = pos.pageTheme.name,
            scrollMode = pos.scrollMode.name,
            autoCropEnabled = pos.autoCropEnabled,
            horizontalLockEnabled = pos.horizontalLockEnabled,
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
