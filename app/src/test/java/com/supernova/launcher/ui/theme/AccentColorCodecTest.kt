package com.supernova.launcher.ui.theme

import com.supernova.launcher.data.LauncherPrefs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AccentColorCodecTest {
    @Test fun `a six digit hex reads as an opaque color`() {
        assertEquals(0xFF112233.toInt(), AccentColorCodec.parse("#112233"))
    }

    @Test fun `an eight digit hex keeps its rgb and drops the alpha`() {
        assertEquals(0xFF112233.toInt(), AccentColorCodec.parse("#00112233"))
    }

    @Test fun `empty or malformed text is no color`() {
        assertNull(AccentColorCodec.parse(""))
        assertNull(AccentColorCodec.parse("#1122334"))
        assertNull(AccentColorCodec.parse("#GGGGGG"))
    }

    @Test fun `a color is written as six digits`() {
        assertEquals("#112233", AccentColorCodec.hex(0xFF112233.toInt()))
    }

    @Test fun `two customs with the same nearest curated still sign differently`() {
        val a = LauncherPrefs(accentColor = AccentColor.TEAL, accentCustom = "#A1B2C3")
        val b = LauncherPrefs(accentColor = AccentColor.TEAL, accentCustom = "#A1B2C4")
        assertNotEquals(AccentColorCodec.signature(a), AccentColorCodec.signature(b))
    }
}
