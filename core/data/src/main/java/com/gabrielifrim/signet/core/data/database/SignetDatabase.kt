package com.gabrielifrim.signet.core.data.database

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [
        RecentDocumentEntity::class,
        BookmarkEntity::class,
        OpenTabEntity::class,
    ],
    version = 2,
    exportSchema = true,
)
abstract class SignetDatabase : RoomDatabase() {
    abstract fun recentDocumentDao(): RecentDocumentDao
    abstract fun bookmarkDao(): BookmarkDao
    abstract fun openTabDao(): OpenTabDao
}
