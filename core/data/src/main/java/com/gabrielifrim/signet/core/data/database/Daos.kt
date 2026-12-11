package com.gabrielifrim.signet.core.data.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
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
