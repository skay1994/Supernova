package com.supernova.launcher.ui.settings

import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.Pref
import com.supernova.launcher.data.PrefWrite
import com.supernova.launcher.ui.theme.AccentColor
import com.supernova.launcher.ui.theme.AccentColorCodec

// The accent page's picks, as the two settings they write: the curated
// accent (so a build without the custom setting still lands somewhere
// sensible) and the custom "#RRGGBB" (empty = follow the curated one).
internal object AccentChoice {
    fun customColor(prefs: LauncherPrefs): Int? = AccentColorCodec.parse(prefs.accentCustom)

    fun isCustom(prefs: LauncherPrefs): Boolean = isCustom(prefs.accentCustom)

    fun isCustom(custom: String): Boolean = AccentColorCodec.parse(custom) != null

    fun selected(accent: AccentColor, prefs: LauncherPrefs): Boolean =
        selected(accent, prefs.accentColor, prefs.accentCustom)

    fun selected(accent: AccentColor, curated: AccentColor, custom: String): Boolean =
        !isCustom(custom) && curated == accent

    fun preset(accent: AccentColor): List<PrefWrite<*>> =
        listOf(PrefWrite(Pref.accentColor, accent), PrefWrite(Pref.accentCustom, ""))

    fun custom(rgb: Int, nearest: AccentColor): List<PrefWrite<*>> =
        listOf(PrefWrite(Pref.accentColor, nearest), PrefWrite(Pref.accentCustom, AccentColorCodec.hex(rgb)))
}
