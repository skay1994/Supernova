package com.supernova.launcher.ui

import android.view.Gravity
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.SearchProviderAlign
import com.supernova.launcher.search.SearchChip
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchMarksTest {
    @Test fun `the marks default to the right`() {
        assertEquals(Gravity.RIGHT, SearchMarks.gravityOf(LauncherPrefs()))
    }

    @Test fun `the alignment setting places the marks`() {
        assertEquals(
            Gravity.LEFT,
            SearchMarks.gravityOf(LauncherPrefs(searchProviderAlign = SearchProviderAlign.LEFT))
        )
        assertEquals(
            Gravity.CENTER_HORIZONTAL,
            SearchMarks.gravityOf(LauncherPrefs(searchProviderAlign = SearchProviderAlign.CENTER))
        )
    }

    @Test fun `the row is exactly the selected chips`() {
        val prefs = LauncherPrefs(searchChips = SearchChip.encode(listOf(SearchChip.PLAY_STORE)))
        assertEquals(listOf(SearchChip.PLAY_STORE), SearchMarks.chipsFor(prefs))
    }

    @Test fun `google is not added when it is not selected`() {
        val prefs = LauncherPrefs(searchChips = SearchChip.encode(listOf(SearchChip.MAPS)))
        assertFalse(SearchChip.GOOGLE in SearchMarks.chipsFor(prefs))
    }

    @Test fun `a selected google chip stays when web search is off`() {
        val prefs = LauncherPrefs(
            searchChips = SearchChip.encode(listOf(SearchChip.GOOGLE)),
            searchWeb = false
        )
        assertTrue(SearchChip.GOOGLE in SearchMarks.chipsFor(prefs))
        assertTrue(SearchMarks.hasProviders(prefs))
    }
}
