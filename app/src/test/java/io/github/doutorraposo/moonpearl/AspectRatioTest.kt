package io.github.doutorraposo.moonpearl

import org.junit.Assert.assertEquals
import org.junit.Test

class AspectRatioTest {
    @Test
    fun forScreenRatioCapsVeryWideDisplaysAtEighteenNine() {
        val ratio = AspectRatio.forScreenRatio(243f / 112f)

        assertEquals(2f, ratio.ratio, 0.0001f)
        assertEquals("18:9", ratio.iniValue)
    }

    @Test
    fun toIniReplacesLegacyCustomRatioAndPreservesModifiers() {
        val result = AspectRatio.toIni("extend_y, 243:112, unchanged_sprites", AspectRatio.WIDE_18_9)

        assertEquals("extend_y, 18:9, unchanged_sprites", result)
    }

    @Test
    fun fromIniDoesNotAcceptLegacyCustomRatio() {
        assertEquals(AspectRatio.STANDARD, AspectRatio.fromIni("243:112"))
    }
}
