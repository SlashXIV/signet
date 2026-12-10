package com.gabrielifrim.signet.core.ui.motion

import android.provider.Settings
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset

/** Niveaux de mouvement communs à toute la famille (DESIGN.md § 5). */
enum class MotionLevel {
    FULL,
    REDUCED,
    NONE,
}

/** Réglage utilisateur « Ambiance ». */
enum class AmbianceMode {
    EXPRESSIVE,
    SUBTLE,
}

object SignetMotion {
    val Enter: Easing = CubicBezierEasing(0.2f, 0.7f, 0.2f, 1f)
    val Transition: Easing = CubicBezierEasing(0.65f, 0f, 0.35f, 1f)
    val Release: Easing = CubicBezierEasing(0.2f, 0.9f, 0.2f, 1.2f)

    const val ENTER_MS: Int = 500
    const val TRANSITION_MS: Int = 640
    const val RELEASE_MS: Int = 600
    const val CALM_MS: Int = 180

    /**
     * Le réglage Android « Supprimer les animations » (scale == 0f) donne NONE
     * et gagne toujours sur le réglage d'ambiance de l'application.
     */
    fun resolveMotionLevel(ambiance: AmbianceMode, animatorDurationScale: Float): MotionLevel {
        if (animatorDurationScale <= 0f) return MotionLevel.NONE
        return when (ambiance) {
            AmbianceMode.EXPRESSIVE -> MotionLevel.FULL
            AmbianceMode.SUBTLE -> MotionLevel.REDUCED
        }
    }

    fun panelFloatSpec(level: MotionLevel): FiniteAnimationSpec<Float> = when (level) {
        MotionLevel.FULL -> tween(durationMillis = CALM_MS + 60, easing = Enter)
        MotionLevel.REDUCED -> tween(durationMillis = CALM_MS, easing = Enter)
        MotionLevel.NONE -> snap()
    }

    fun panelIntOffsetSpec(level: MotionLevel): FiniteAnimationSpec<IntOffset> = when (level) {
        MotionLevel.FULL -> tween(durationMillis = CALM_MS + 60, easing = Enter)
        MotionLevel.REDUCED -> tween(durationMillis = CALM_MS, easing = Enter)
        MotionLevel.NONE -> snap()
    }
}

val LocalMotionLevel = staticCompositionLocalOf { MotionLevel.FULL }

@Composable
fun rememberMotionLevel(ambiance: AmbianceMode): MotionLevel {
    val context = LocalContext.current
    val scale = runCatching {
        Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f,
        )
    }.getOrDefault(1f)
    return SignetMotion.resolveMotionLevel(ambiance, scale)
}
