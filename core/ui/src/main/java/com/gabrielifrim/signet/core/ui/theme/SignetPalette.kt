package com.gabrielifrim.signet.core.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/**
 * Registre des palettes de Signet (aligné sur docs/j0/planche.html et check_palettes.py).
 * En mode Original pur, la page PDF reste toujours #FFFFFF : la DA vit autour.
 */
@Immutable
data class SignetPalette(
    val id: String,
    val isDark: Boolean,
    val background: Color,
    val surface: Color,
    val pdfPage: Color,
    val text: Color,
    val textSecondary: Color,
    val accent: Color,
    val onAccent: Color,
    val accentSecondary: Color,
    val search: Color,
    val border: Color,
    val rule: Color,
    val accentTint: Color,
    val secondaryTint: Color,
)

object SignetPalettes {
    val IconBackground: Color = Color(0xFF6B248C)

    val AtelierClair: SignetPalette = SignetPalette(
        id = "atelier_clair",
        isDark = false,
        background = Color(0xFFEFECE7),
        surface = Color(0xFFF8F6F2),
        pdfPage = Color(0xFFFFFFFF),
        text = Color(0xFF19151E),
        textSecondary = Color(0xFF4E4656),
        accent = Color(0xFF743496),
        onAccent = Color(0xFFFFFFFF),
        accentSecondary = Color(0xFF533F0D),
        search = Color(0xFF885677),
        border = Color(0xFF7A7284),
        rule = Color(0xFFDCD5E0),
        accentTint = Color(0xFFEFE4F5),
        secondaryTint = Color(0xFFECE5D4),
    )

    val AtelierSombre: SignetPalette = SignetPalette(
        id = "atelier_sombre",
        isDark = true,
        background = Color(0xFF121016),
        surface = Color(0xFF1C1822),
        pdfPage = Color(0xFFFFFFFF),
        text = Color(0xFFF0ECF4),
        textSecondary = Color(0xFFAFA6BA),
        accent = Color(0xFFDF96EE),
        onAccent = Color(0xFF1B0D24),
        accentSecondary = Color(0xFFACA490),
        search = Color(0xFFD14BCA),
        border = Color(0xFF6F667A),
        rule = Color(0xFF2F2838),
        accentTint = Color(0xFF30203D),
        secondaryTint = Color(0xFF2A261F),
    )

    val all: List<SignetPalette> = listOf(AtelierClair, AtelierSombre)
}
