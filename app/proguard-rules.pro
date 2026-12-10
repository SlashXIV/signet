# Règles R8 / ProGuard de Signet
# Conserve les classes et méthodes appelées depuis le pont JNI de pdfiumandroid.
-keep class io.legere.pdfiumandroid.** { *; }
-keep interface io.legere.pdfiumandroid.** { *; }

# Conserve les modèles kotlinx.serialization utilisés pour la reprise exacte.
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
