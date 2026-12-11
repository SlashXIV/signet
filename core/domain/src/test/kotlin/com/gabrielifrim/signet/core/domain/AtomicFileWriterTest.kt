package com.gabrielifrim.signet.core.domain

import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.io.IOException
import java.util.concurrent.CancellationException

class AtomicFileWriterTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun writesFileAtomicallyAndLeavesNoTempFile() {
        val dir = tempFolder.newFolder("atomic_ok")
        val target = File(dir, "extrait.pdf")

        AtomicFileWriter.writeAtomically(target) { fos ->
            fos.write("%PDF-1.4\nTEST\n%%EOF\n".toByteArray())
        }

        assertThat(target.exists()).isTrue()
        assertThat(target.readText()).contains("%PDF-1.4")
        val leftovers = dir.listFiles().orEmpty().filter { it.name.endsWith(AtomicFileWriter.TEMP_SUFFIX) }
        assertThat(leftovers).isEmpty()
    }

    @Test
    fun cancellationMidWriteDeletesTempAndPreservesExistingTarget() {
        val dir = tempFolder.newFolder("atomic_cancel")
        val target = File(dir, "original.pdf")
        val originalContent = "CONTENU_ORIGINAL_INTACT"
        target.writeText(originalContent)

        var caughtCancel = false
        try {
            AtomicFileWriter.writeAtomically(target) { fos ->
                fos.write("PARTIEL_CORROMPU".toByteArray())
                throw CancellationException("Annulation simulée par l'utilisateur")
            }
        } catch (_: CancellationException) {
            caughtCancel = true
        }

        assertThat(caughtCancel).isTrue()
        assertThat(target.readText()).isEqualTo(originalContent)
        val leftovers = dir.listFiles().orEmpty().filter { it.name.endsWith(AtomicFileWriter.TEMP_SUFFIX) }
        assertThat(leftovers).isEmpty()
    }

    @Test
    fun ioFailureOnNewFileLeavesNeitherTargetNorTemp() {
        val dir = tempFolder.newFolder("atomic_io_err")
        val target = File(dir, "nouveau.pdf")

        var caughtIo = false
        try {
            AtomicFileWriter.writeAtomically(target) { fos ->
                fos.write("DEBUT".toByteArray())
                throw IOException("Disque plein simulé")
            }
        } catch (_: IOException) {
            caughtIo = true
        }

        assertThat(caughtIo).isTrue()
        assertThat(target.exists()).isFalse()
        assertThat(dir.listFiles().orEmpty()).isEmpty()
    }
}
