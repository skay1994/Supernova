package com.supernova.launcher.data

import androidx.datastore.preferences.core.mutablePreferencesOf
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test

class SearchProviderAlignPrefTest {
    @Test fun `the alignment setting is stored and read back`() {
        val written = mutablePreferencesOf()
        LauncherPreferences.writeAll(written, LauncherPrefs(searchProviderAlign = SearchProviderAlign.LEFT))
        assertEquals("LEFT", written[stringPreferencesKey("search_provider_align")])
        assertEquals(SearchProviderAlign.LEFT, LauncherPreferences.decode(written).searchProviderAlign)
    }

    @Test fun `a backup from before the setting keeps the marks on the right`() {
        val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
        val restored = json.decodeFromString(LauncherPrefs.serializer(), """{"searchCalculator":true}""")
        assertEquals(SearchProviderAlign.RIGHT, restored.searchProviderAlign)
    }
}
