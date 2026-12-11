package com.gabrielifrim.signet.core.data.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface RecentDocumentDao {

    @Query("SELECT * FROM recent_document ORDER BY last_opened_epoch_ms DESC LIMIT 60")
    fun observeRecents(): Flow<List<RecentDocumentEntity>>

    @Query("SELECT * FROM recent_document WHERE is_favorite = 1 ORDER BY last_opened_epoch_ms DESC")
    fun observeFavorites(): Flow<List<RecentDocumentEntity>>

    @Query("SELECT * FROM recent_document WHERE document_key = :documentKey LIMIT 1")
    suspend fun getByKey(documentKey: String): RecentDocumentEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: RecentDocumentEntity)

    @Query("UPDATE recent_document SET is_favorite = :favorite WHERE document_key = :documentKey")
    suspend fun setFavorite(documentKey: String, favorite: Boolean)

    @Query("DELETE FROM recent_document WHERE document_key = :documentKey")
    suspend fun deleteByKey(documentKey: String)
}

@Dao
interface BookmarkDao {

    @Query("SELECT * FROM bookmark WHERE document_key = :documentKey ORDER BY page_index ASC")
    fun observeForDocument(documentKey: String): Flow<List<BookmarkEntity>>

    @Query("SELECT * FROM bookmark WHERE document_key = :documentKey AND page_index = :pageIndex LIMIT 1")
    suspend fun find(documentKey: String, pageIndex: Int): BookmarkEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: BookmarkEntity): Long

    @Query("DELETE FROM bookmark WHERE document_key = :documentKey AND page_index = :pageIndex")
    suspend fun deleteAtPage(documentKey: String, pageIndex: Int)

    @Query("DELETE FROM bookmark WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface OpenTabDao {

    @Query("SELECT * FROM open_tab ORDER BY sort_order ASC, opened_at_epoch_ms ASC")
    fun observeTabs(): Flow<List<OpenTabEntity>>

    @Query("SELECT * FROM open_tab ORDER BY sort_order ASC, opened_at_epoch_ms ASC")
    suspend fun getAll(): List<OpenTabEntity>

    @Query("SELECT COALESCE(MAX(sort_order), -1) FROM open_tab")
    suspend fun maxSortOrder(): Int

    @Query("SELECT * FROM open_tab WHERE document_key = :documentKey LIMIT 1")
    suspend fun getByKey(documentKey: String): OpenTabEntity?

    @Query("UPDATE open_tab SET is_active = 0")
    suspend fun clearActive()

    @Query("UPDATE open_tab SET is_active = 1 WHERE document_key = :documentKey")
    suspend fun markActive(documentKey: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: OpenTabEntity)

    @Query("DELETE FROM open_tab WHERE document_key = :documentKey")
    suspend fun deleteByKey(documentKey: String)

    @Transaction
    suspend fun openOrActivate(documentKey: String, displayName: String, uriString: String, nowMs: Long) {
        clearActive()
        val existing = getByKey(documentKey)
        val order = existing?.sortOrder ?: (maxSortOrder() + 1)
        upsert(
            OpenTabEntity(
                documentKey = documentKey,
                displayName = displayName,
                uriString = uriString,
                sortOrder = order,
                isActive = true,
                openedAtEpochMs = existing?.openedAtEpochMs ?: nowMs,
            ),
        )
    }
}
