package com.supernova.launcher.ui.theme

import com.supernova.launcher.data.LauncherPrefs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CustomAccentTest {
    @Test fun `a six digit hex reads as an opaque color`() {
        assertEquals(0xFF112233.toInt(), CustomAccent.parse("#112233"))
    }

    @Test fun `an eight digit hex keeps its rgb and drops the alpha`() {
        assertEquals(0xFF112233.toInt(), CustomAccent.parse("#00112233"))
    }

    @Test fun `empty or malformed text is no color`() {
        assertNull(CustomAccent.parse(""))
        assertNull(CustomAccent.parse("#1122334"))
        assertNull(CustomAccent.parse("#GGGGGG"))
    }

    @Test fun `a color is written as six digits`() {
        assertEquals("#112233", CustomAccent.hex(0xFF112233.toInt()))
    }

    @Test fun `two customs with the same nearest curated still sign differently`() {
        val a = LauncherPrefs(accentColor = AccentColor.TEAL, accentCustom = "#A1B2C3")
        val b = LauncherPrefs(accentColor = AccentColor.TEAL, accentCustom = "#A1B2C4")
        assertNotEquals(CustomAccent.signature(a), CustomAccent.signature(b))
    }
}
