package com.gabrielifrim.signet.core.data

import com.gabrielifrim.signet.core.data.database.BookmarkDao
import com.gabrielifrim.signet.core.data.database.BookmarkEntity
import com.gabrielifrim.signet.core.data.database.OpenTabDao
import com.gabrielifrim.signet.core.data.database.RecentDocumentDao
import com.gabrielifrim.signet.core.data.database.RecentDocumentEntity
import com.gabrielifrim.signet.core.domain.BookmarkEntry
import com.gabrielifrim.signet.core.domain.OpenTabEntry
import com.gabrielifrim.signet.core.domain.ReadingPosition
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SignetLibraryRepository @Inject constructor(
    private val recentDao: RecentDocumentDao,
    private val bookmarkDao: BookmarkDao,
    private val openTabDao: OpenTabDao,
) {
    val recentsFlow: Flow<List<ReadingPosition>> = recentDao.observeRecents()
        .map { list -> list.map { it.toDomain() } }

    val favoritesFlow: Flow<List<ReadingPosition>> = recentDao.observeFavorites()
        .map { list -> list.map { it.toDomain() } }

    val openTabsFlow: Flow<List<OpenTabEntry>> = openTabDao.observeTabs()
        .map { list -> list.map { it.toDomain() } }

    suspend fun getOpenTabs(): List<OpenTabEntry> =
        openTabDao.getAll().map { it.toDomain() }

    suspend fun openOrActivateTab(documentKey: String, displayName: String, uriString: String) {
        openTabDao.openOrActivate(
            documentKey = documentKey,
            displayName = displayName,
            uriString = uriString,
            nowMs = System.currentTimeMillis(),
        )
    }

    suspend fun deactivateAllTabs() {
        openTabDao.clearActive()
    }

    suspend fun closeTab(documentKey: String): OpenTabEntry? {
        openTabDao.deleteByKey(documentKey)
        val remaining = openTabDao.getAll()
        if (remaining.isEmpty()) return null
        val active = remaining.firstOrNull { it.isActive } ?: remaining.last().also {
            openTabDao.markActive(it.documentKey)
        }
        return active.toDomain()
    }

    suspend fun getPosition(documentKey: String): ReadingPosition? =
        recentDao.getByKey(documentKey)?.toDomain()

    suspend fun savePosition(position: ReadingPosition) {
        val existing = recentDao.getByKey(position.documentKey)
        val existingFav = existing?.isFavorite ?: position.isFavorite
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
