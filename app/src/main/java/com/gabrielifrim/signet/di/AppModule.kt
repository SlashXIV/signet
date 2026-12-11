package com.gabrielifrim.signet.di

import android.content.Context
import com.gabrielifrim.signet.core.pdfedit.PdfToolboxEngine
import com.gabrielifrim.signet.core.pdfrender.PdfEngine
import com.gabrielifrim.signet.core.pdfrender.PdfSourceOpener
import com.gabrielifrim.signet.core.pdfrender.PdfiumEngine
import com.gabrielifrim.signet.core.pdfrender.ThumbnailDiskCache
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun providePdfEngine(@ApplicationContext context: Context): PdfEngine =
        PdfiumEngine(context)

    @Provides
    @Singleton
    fun providePdfSourceOpener(@ApplicationContext context: Context): PdfSourceOpener =
        PdfSourceOpener(context)

    @Provides
    @Singleton
    fun provideThumbnailDiskCache(@ApplicationContext context: Context): ThumbnailDiskCache =
        ThumbnailDiskCache(context)

    @Provides
    @Singleton
    fun providePdfToolboxEngine(@ApplicationContext context: Context): PdfToolboxEngine =
        PdfToolboxEngine(context)
}
