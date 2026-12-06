package com.ultimatealarm.app.ui.challenge

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class BoxTransformTest {
    @Test
    fun portraitImageInSquareViewCropsTopAndBottom() {
        // 720×1280 upright image shown in a 360×360 square: width fits, height is cropped equally.
        val t = BoxTransform.fillCenter(720, 1280, 360f, 360f)
        assertThat(t.scale).isEqualTo(0.5f)
        assertThat(t.dx).isEqualTo(0f)
        assertThat(t.dy).isEqualTo(-140f)
        assertThat(t.map(360f, 640f)).isEqualTo(180f to 180f)
        assertThat(t.map(0f, 280f)).isEqualTo(0f to 0f)
    }

    @Test
    fun landscapeImageCropsLeftAndRight() {
        val t = BoxTransform.fillCenter(1280, 720, 360f, 360f)
        assertThat(t.scale).isEqualTo(0.5f)
        assertThat(t.dx).isEqualTo(-140f)
        assertThat(t.dy).isEqualTo(0f)
    }
}
