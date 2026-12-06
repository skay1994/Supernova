package com.supernova.launcher.data

import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.mutablePreferencesOf
import kotlinx.serialization.json.Json
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchWebPrefTest {
    @Test fun `the web search setting is stored and read back`() {
        val written = mutablePreferencesOf()
        LauncherPreferences.writeAll(written, LauncherPrefs(searchWeb = false))
        assertFalse(written[booleanPreferencesKey("search_web")] ?: true)
        assertFalse(LauncherPreferences.decode(written).searchWeb)
    }

    @Test fun `a backup from before the setting keeps web search on`() {
        val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
        val restored = json.decodeFromString(LauncherPrefs.serializer(), """{"searchCalculator":true}""")
        assertTrue(restored.searchWeb)
    }
}
