package com.gabrielifrim.signet.core.ui.motion

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class MotionLevelTest {

    @Test
    fun systemRemoveAnimationsAlwaysWins() {
        assertThat(SignetMotion.resolveMotionLevel(AmbianceMode.EXPRESSIVE, 0f))
            .isEqualTo(MotionLevel.NONE)
        assertThat(SignetMotion.resolveMotionLevel(AmbianceMode.SUBTLE, 0f))
            .isEqualTo(MotionLevel.NONE)
    }

    @Test
    fun ambianceControlsFullAndReducedWhenSystemAllowsAnimations() {
        assertThat(SignetMotion.resolveMotionLevel(AmbianceMode.EXPRESSIVE, 1f))
            .isEqualTo(MotionLevel.FULL)
        assertThat(SignetMotion.resolveMotionLevel(AmbianceMode.SUBTLE, 1f))
            .isEqualTo(MotionLevel.REDUCED)
    }
}
