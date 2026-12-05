package com.supernova.launcher.ui.theme

import com.supernova.launcher.data.LauncherPrefs

// The custom accent's stored form: "#RRGGBB" (an "#AARRGGBB" keeps its rgb and
// is stored opaque), the text it is written as, and the signature both accent
// settings make for caches that must refresh when either one changes.
object AccentColorCodec {
    private const val RGB_DIGITS = 6
    private const val ARGB_DIGITS = 8
    private const val HEX_RADIX = 16
    private const val OPAQUE = 0xFF000000.toInt()
    private const val RGB = 0x00FFFFFF

    fun parse(stored: String): Int? = stored.trim().removePrefix("#")
        .takeIf { it.length == RGB_DIGITS || it.length == ARGB_DIGITS }
        ?.toLongOrNull(HEX_RADIX)
        ?.toInt()
        ?.or(OPAQUE)

    fun hex(rgb: Int): String = String.format(java.util.Locale.ROOT, "#%06X", rgb and RGB)

    fun signature(prefs: LauncherPrefs): String = "${prefs.accentColor.name}|${prefs.accentCustom}"
}
