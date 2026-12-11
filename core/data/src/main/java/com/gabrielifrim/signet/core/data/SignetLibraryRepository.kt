package com.gabrielifrim.signet.core.data

import com.gabrielifrim.signet.core.data.database.BookmarkDao
import com.gabrielifrim.signet.core.data.database.BookmarkEntity
import com.gabrielifrim.signet.core.data.database.RecentDocumentDao
import com.gabrielifrim.signet.core.data.database.RecentDocumentEntity
import com.gabrielifrim.signet.core.domain.BookmarkEntry
import com.gabrielifrim.signet.core.domain.ReadingPosition
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SignetLibraryRepository @Inject constructor(
    private val recentDao: RecentDocumentDao,
    private val bookmarkDao: BookmarkDao,
) {
    val recentsFlow: Flow<List<ReadingPosition>> = recentDao.observeRecents()
        .map { list -> list.map { it.toDomain() } }

    val favoritesFlow: Flow<List<ReadingPosition>> = recentDao.observeFavorites()
        .map { list -> list.map { it.toDomain() } }

    suspend fun getPosition(documentKey: String): ReadingPosition? =
        recentDao.getByKey(documentKey)?.toDomain()

    suspend fun savePosition(position: ReadingPosition) {
        val existingFav = recentDao.getByKey(position.documentKey)?.isFavorite ?: position.isFavorite
        recentDao.upsert(
            RecentDocumentEntity.fromDomain(position.copy(isFavorite = existingFav)),
        )
    }

    suspend fun setFavorite(documentKey: String, favorite: Boolean) {
        recentDao.setFavorite(documentKey, favorite)
    }

    fun observeBookmarks(documentKey: String): Flow<List<BookmarkEntry>> =
        bookmarkDao.observeForDocument(documentKey)
            .map { list -> list.map { it.toDomain() } }

    suspend fun toggleBookmark(
        documentKey: String,
        pageIndex: Int,
        defaultLabel: String,
    ): Boolean {
        val existing = bookmarkDao.find(documentKey, pageIndex)
        return if (existing != null) {
            bookmarkDao.deleteAtPage(documentKey, pageIndex)
            false
        } else {
            bookmarkDao.upsert(
                BookmarkEntity(
                    documentKey = documentKey,
                    pageIndex = pageIndex,
                    label = defaultLabel,
                    createdAtEpochMs = System.currentTimeMillis(),
                ),
            )
            true
        }
    }

    suspend fun deleteBookmark(id: Long) {
        bookmarkDao.deleteById(id)
    }
}
