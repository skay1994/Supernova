package com.supernova.launcher.data

import androidx.datastore.preferences.core.mutablePreferencesOf
import androidx.datastore.preferences.core.stringPreferencesKey
import com.supernova.launcher.ui.theme.AccentColor
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test

class AccentPrefTest {
    @Test fun `the custom accent is stored and read back`() {
        val stored = mutablePreferencesOf(stringPreferencesKey("accent_custom") to "#A1B2C3")
        assertEquals("#A1B2C3", LauncherPreferences.decode(stored).accentCustom)
        val written = mutablePreferencesOf()
        LauncherPreferences.writeAll(written, LauncherPrefs(accentCustom = "#A1B2C3"))
        assertEquals("#A1B2C3", written[stringPreferencesKey("accent_custom")])
    }

    @Test fun `a backup from before the custom accent reads it as unset`() {
        val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
        val restored = json.decodeFromString(LauncherPrefs.serializer(), """{"accentColor":"RED"}""")
        assertEquals("", restored.accentCustom)
        assertEquals(AccentColor.RED, restored.accentColor)
    }

    @Test fun `a backup with a custom accent keeps both values`() {
        val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
        val encoded = json.encodeToString(
            LauncherPrefs.serializer(),
            LauncherPrefs(accentColor = AccentColor.TEAL, accentCustom = "#A1B2C3")
        )
        val restored = json.decodeFromString(LauncherPrefs.serializer(), encoded)
        assertEquals(AccentColor.TEAL, restored.accentColor)
        assertEquals("#A1B2C3", restored.accentCustom)
    }
}
