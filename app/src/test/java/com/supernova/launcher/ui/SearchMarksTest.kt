package com.supernova.launcher.ui

import android.view.Gravity
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.SearchProviderAlign
import org.junit.Assert.assertEquals
import org.junit.Test

class SearchMarksTest {
    @Test fun `the marks default to the right`() {
        assertEquals(Gravity.END, SearchMarks.gravityOf(LauncherPrefs()))
    }

    @Test fun `the alignment setting places the marks`() {
        assertEquals(
            Gravity.START,
            SearchMarks.gravityOf(LauncherPrefs(searchProviderAlign = SearchProviderAlign.LEFT))
        )
        assertEquals(
            Gravity.CENTER_HORIZONTAL,
            SearchMarks.gravityOf(LauncherPrefs(searchProviderAlign = SearchProviderAlign.CENTER))
        )
    }
}
