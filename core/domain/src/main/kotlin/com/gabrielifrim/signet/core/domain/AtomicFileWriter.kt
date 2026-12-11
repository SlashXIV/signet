package com.gabrielifrim.signet.core.domain

import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.util.UUID

/**
 * Écriture atomique sur disque (`.tmp` → `flush` → `fd.sync()` → `rename`).
 *
 * Garantit qu'aucun fichier cible n'est jamais corrompu en cas d'annulation ou
 * d'erreur d'entrée/sortie, et qu'aucun fichier `.tmp` résiduel ne subsiste.
 */
object AtomicFileWriter {

    const val TEMP_SUFFIX = ".signet.tmp"

    fun writeAtomically(
        targetFile: File,
        writeBlock: (output: FileOutputStream) -> Unit,
    ): File {
        val parent = targetFile.parentFile
            ?: throw IOException("Répertoire parent absent pour ${targetFile.path}")
        if (!parent.exists() && !parent.mkdirs()) {
            throw IOException("Impossible de créer le répertoire ${parent.path}")
        }

        val tempFile = File(parent, "${targetFile.name}.${UUID.randomUUID()}$TEMP_SUFFIX")
        var moved = false
        try {
            FileOutputStream(tempFile).use { fos ->
                writeBlock(fos)
                fos.flush()
                fos.fd.sync()
            }
            moveAtomically(tempFile, targetFile)
            moved = true
            return targetFile
        } finally {
            if (!moved && tempFile.exists()) {
                tempFile.delete()
            }
        }
    }

    /** Supprime tout fichier temporaire `.signet.tmp` orphelin dans [directory]. */
    fun cleanupTempFiles(directory: File): Int {
        val files = directory.listFiles() ?: return 0
        var deleted = 0
        for (f in files) {
            if (f.isFile && f.name.endsWith(TEMP_SUFFIX) && f.delete()) {
                deleted++
            }
        }
        return deleted
    }

    private fun moveAtomically(source: File, destination: File) {
        try {
            Files.move(
                source.toPath(),
                destination.toPath(),
                StandardCopyOption.ATOMIC_MOVE,
                StandardCopyOption.REPLACE_EXISTING,
            )
        } catch (_: UnsupportedOperationException) {
            replaceWithFallback(source, destination)
        } catch (_: IOException) {
            replaceWithFallback(source, destination)
        }
    }

    private fun replaceWithFallback(source: File, destination: File) {
        if (source.renameTo(destination)) return
        if (destination.exists() && !destination.delete()) {
            throw IOException("Impossible de remplacer ${destination.path}")
        }
        if (!source.renameTo(destination)) {
            throw IOException("Impossible de renommer ${source.path} vers ${destination.path}")
        }
    }
}
