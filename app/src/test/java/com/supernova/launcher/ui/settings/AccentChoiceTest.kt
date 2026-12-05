package com.supernova.launcher.ui.settings

import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.theme.AccentColor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AccentChoiceTest {
    @Test fun `a preset writes the curated accent and clears the custom one`() {
        val writes = AccentChoice.preset(AccentColor.RED)
        assertEquals(listOf("accent_color", "accent_custom"), writes.map { it.spec.key.name })
        assertEquals(AccentColor.RED, writes[0].value)
        assertEquals("", writes[1].value)
    }

    @Test fun `a custom color writes its hex and the nearest curated accent`() {
        val writes = AccentChoice.custom(0xFFA1B2C3.toInt(), AccentColor.TEAL)
        assertEquals(AccentColor.TEAL, writes[0].value)
        assertEquals("#A1B2C3", writes[1].value)
    }

    @Test fun `a preset is selected only while no custom is set`() {
        val curated = LauncherPrefs(accentColor = AccentColor.RED)
        assertTrue(AccentChoice.selected(AccentColor.RED, curated))
        assertFalse(AccentChoice.selected(AccentColor.RED, curated.copy(accentCustom = "#A1B2C3")))
    }

    @Test fun `the page's local state selects by the same rule`() {
        assertTrue(AccentChoice.selected(AccentColor.RED, AccentColor.RED, ""))
        assertFalse(AccentChoice.selected(AccentColor.RED, AccentColor.RED, "#A1B2C3"))
        assertTrue(AccentChoice.isCustom("#A1B2C3"))
        assertFalse(AccentChoice.isCustom(""))
    }
}
