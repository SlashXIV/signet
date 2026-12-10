package com.gabrielifrim.signet.core.ui.theme

import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.invalidateDraw
import com.gabrielifrim.signet.core.domain.AppThemeMode
import com.gabrielifrim.signet.core.ui.motion.AmbianceMode
import com.gabrielifrim.signet.core.ui.motion.LocalHapticsEnabled
import com.gabrielifrim.signet.core.ui.motion.LocalMotionLevel
import com.gabrielifrim.signet.core.ui.motion.rememberMotionLevel
import kotlinx.coroutines.launch

val LocalSignetPalette = staticCompositionLocalOf { SignetPalettes.AtelierClair }
val LocalSignetTypography = staticCompositionLocalOf { signetTypography(isDark = false) }

object SignetTheme {
    val palette: SignetPalette
        @Composable get() = LocalSignetPalette.current

    val type: SignetTypography
        @Composable get() = LocalSignetTypography.current
}

/** Indication de pression maison sur compose.foundation (sans ripple Material). */
private class SignetPressIndication(private val color: Color) : IndicationNodeFactory {
    override fun create(interactionSource: InteractionSource): DelegatableNode =
        PressNode(interactionSource, color)

    override fun equals(other: Any?): Boolean =
        other is SignetPressIndication && other.color == color

    override fun hashCode(): Int = color.hashCode()

    private class PressNode(
        private val interactionSource: InteractionSource,
        private val color: Color,
    ) : Modifier.Node(), DrawModifierNode {
        private var isPressed = false

        override fun onAttach() {
            coroutineScope.launch {
                interactionSource.interactions.collect { interaction ->
                    val next = when (interaction) {
                        is PressInteraction.Press -> true
                        is PressInteraction.Release, is PressInteraction.Cancel -> false
                        else -> isPressed
                    }
                    if (next != isPressed) {
                        isPressed = next
                        invalidateDraw()
                    }
                }
            }
        }

        override fun ContentDrawScope.draw() {
            drawContent()
            if (isPressed) {
                drawRect(color = color.copy(alpha = 0.14f))
            }
        }
    }
}

@Composable
fun SignetTheme(
    themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    ambiance: AmbianceMode = AmbianceMode.EXPRESSIVE,
    hapticsEnabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    val dark = when (themeMode) {
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK -> true
    }
    val palette = if (dark) SignetPalettes.AtelierSombre else SignetPalettes.AtelierClair
    val typography = signetTypography(isDark = dark)
    val motionLevel = rememberMotionLevel(ambiance)
    val selectionColors = TextSelectionColors(
        handleColor = palette.accent,
        backgroundColor = palette.accent.copy(alpha = 0.25f),
    )

    CompositionLocalProvider(
        LocalSignetPalette provides palette,
        LocalSignetTypography provides typography,
        LocalMotionLevel provides motionLevel,
        LocalHapticsEnabled provides hapticsEnabled,
        LocalIndication provides SignetPressIndication(palette.accent),
        LocalTextSelectionColors provides selectionColors,
        content = content,
    )
}
