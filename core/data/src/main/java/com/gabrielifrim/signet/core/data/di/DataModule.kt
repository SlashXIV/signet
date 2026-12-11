package com.gabrielifrim.signet.core.data.di

import android.content.Context
import androidx.room.Room
import com.gabrielifrim.signet.core.data.database.BookmarkDao
import com.gabrielifrim.signet.core.data.database.MIGRATION_1_2
import com.gabrielifrim.signet.core.data.database.OpenTabDao
import com.gabrielifrim.signet.core.data.database.RecentDocumentDao
import com.gabrielifrim.signet.core.data.database.SignetDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DataModule {

    @Provides
    @Singleton
    fun provideSignetDatabase(@ApplicationContext context: Context): SignetDatabase =
        Room.databaseBuilder(
            context,
            SignetDatabase::class.java,
            "signet.db",
        )
            .addMigrations(MIGRATION_1_2)
            .build()

    @Provides
    fun provideRecentDocumentDao(db: SignetDatabase): RecentDocumentDao = db.recentDocumentDao()

    @Provides
    fun provideBookmarkDao(db: SignetDatabase): BookmarkDao = db.bookmarkDao()

    @Provides
    fun provideOpenTabDao(db: SignetDatabase): OpenTabDao = db.openTabDao()
}
