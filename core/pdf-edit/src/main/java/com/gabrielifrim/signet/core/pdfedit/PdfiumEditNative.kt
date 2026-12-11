package com.gabrielifrim.signet.core.pdfedit

import io.legere.pdfiumandroid.core.unlocked.PdfiumCoreU

/**
 * Pont vers `libsignetedit.so`, qui appelle les fonctions d'édition déjà présentes dans le
 * `libpdfium.so` de pdfiumandroid 2.0.3 (fusion, rotation, tracés) sans recompiler le wrapper.
 * PDFium n'est pas réentrant : chaque appel passe par le verrou global du wrapper, partagé avec le lecteur.
 */
internal object PdfiumEditNative {
    init {
        System.loadLibrary("signetedit")
    }

    /** [plan] : triplets (source, page, quarts de tour ajoutés). Retourne le nombre de pages ou un code < 0. */
    fun composeLocked(fds: IntArray, passwords: Array<String?>, plan: IntArray, outFd: Int): Int =
        PdfiumCoreU.lock.withLockBlocking { compose(fds, passwords, plan, outFd) }

    fun stampInkLocked(
        srcFd: Int,
        password: String?,
        pageIndex: Int,
        strokes: FloatArray,
        argb: Int,
        widthPt: Float,
        outFd: Int,
    ): Int = PdfiumCoreU.lock.withLockBlocking { stampInk(srcFd, password, pageIndex, strokes, argb, widthPt, outFd) }

    fun errorMessage(code: Int): String = when (code) {
        -1 -> "Moteur d’édition PDF indisponible."
        -2 -> "Un des PDF sources est illisible."
        -6 -> "Mot de passe requis ou incorrect."
        -3, -5 -> "PDFium n’a pas pu assembler les pages."
        -4 -> "Impossible d’écrire le PDF."
        else -> "Paramètres d’édition invalides."
    }

    private external fun compose(fds: IntArray, passwords: Array<String?>, plan: IntArray, outFd: Int): Int

    private external fun stampInk(
        srcFd: Int,
        password: String?,
        pageIndex: Int,
        strokes: FloatArray,
        argb: Int,
        widthPt: Float,
        outFd: Int,
    ): Int
}
