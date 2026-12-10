package com.gabrielifrim.signet.core.pdfrender

import android.graphics.Bitmap
import android.util.LruCache
import com.gabrielifrim.signet.core.domain.TileCoord

/**
 * Cache mémoire LRU borné pour les tuiles rendues (budget par défaut : 64 Mio)
 * et pour les aperçus basse définition de la passe 1 (budget : 16 Mio).
 */
class TileBitmapCache(
    maxTileBytes: Int = 64 * 1024 * 1024,
    maxBaseBytes: Int = 16 * 1024 * 1024,
) {
    private val tileCache = object : LruCache<TileCoord, Bitmap>(maxTileBytes) {
        override fun sizeOf(key: TileCoord, value: Bitmap): Int = value.allocationByteCount
    }

    private val baseCache = object : LruCache<Int, Bitmap>(maxBaseBytes) {
        override fun sizeOf(key: Int, value: Bitmap): Int = value.allocationByteCount
    }

    fun getTile(coord: TileCoord): Bitmap? = tileCache.get(coord)?.takeUnless { it.isRecycled }

    fun putTile(coord: TileCoord, bitmap: Bitmap) {
        tileCache.put(coord, bitmap)
    }

    fun getBasePage(pageIndex: Int): Bitmap? = baseCache.get(pageIndex)?.takeUnless { it.isRecycled }

    fun putBasePage(pageIndex: Int, bitmap: Bitmap) {
        baseCache.put(pageIndex, bitmap)
    }

    fun snapshotTilesFor(
        pageIndex: Int,
        targetWidthPx: Int,
        targetHeightPx: Int,
    ): Map<TileCoord, Bitmap> {
        return tileCache.snapshot().filter { (coord, bmp) ->
            coord.pageIndex == pageIndex &&
                coord.targetWidthPx == targetWidthPx &&
                coord.targetHeightPx == targetHeightPx &&
                !bmp.isRecycled
        }
    }

    fun clear() {
        tileCache.evictAll()
        baseCache.evictAll()
    }
}
