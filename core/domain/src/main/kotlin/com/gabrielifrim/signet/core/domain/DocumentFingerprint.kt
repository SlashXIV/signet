package com.gabrielifrim.signet.core.domain

import java.nio.ByteBuffer
import java.security.MessageDigest

/**
 * Empreinte stable d'un PDF (taille + 64 Kio de tête + 64 Kio de fin en SHA-256).
 * Permet de retrouver la position exacte même lorsque le document est rouvert
 * via un URI temporaire non persistant (ex. FileProvider de Cale).
 */
object DocumentFingerprint {
    const val SAMPLE_SIZE_BYTES: Int = 65_536

    fun compute(fileSize: Long, head: ByteArray, tail: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val sizeBytes = ByteBuffer.allocate(java.lang.Long.BYTES).putLong(fileSize).array()
        digest.update(sizeBytes)
        digest.update(head)
        digest.update(tail)
        return digest.digest().joinToString(separator = "") { b -> "%02x".format(b) }
    }
}
