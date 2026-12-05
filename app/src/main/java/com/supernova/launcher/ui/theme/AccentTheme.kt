package com.supernova.launcher.ui.theme

import android.app.Activity
import android.content.Context
import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPrefs

// The accent as the settings resolve it: the custom colour when one is
// stored, else the curated one. A custom colour takes the same overlay and
// resource override the Settings surface uses; where the override isn't
// available (before Android 11) the nearest curated overlay stands in.
object AccentTheme {

    // Call before setContentView. extra is any other colour resources the
    // screen overrides (the Settings surface's text), applied in the same
    // pass: the override is one map per activity.
    // overlayTheme puts a screen's own theme back over the app theme the
    // override reapplies (a window that must stay black or wallpaper-less).
    fun apply(
        activity: Activity,
        prefs: LauncherPrefs,
        extra: Map<Int, Int> = emptyMap(),
        overlayTheme: Int = 0
    ) {
        val rgb = AccentColorCodec.parse(prefs.accentCustom)
        if (rgb == null) {
            if (extra.isNotEmpty()) {
                val applied = ThemeEngine.overrideColors(activity, extra)
                if (applied && overlayTheme != 0) activity.theme.applyStyle(overlayTheme, true)
            }
            ThemeEngine.applyAccent(activity, prefs.accentColor)
            return
        }
        val colors = extra + CustomAccent.accentColors(activity, rgb)
        val overlay = if (ThemeEngine.overrideColors(activity, colors)) {
            if (overlayTheme != 0) activity.theme.applyStyle(overlayTheme, true)
            R.style.ThemeOverlay_Supernova_Custom
        } else {
            CustomAccent.nearest(activity, rgb).overlayRes
        }
        activity.theme.applyStyle(overlay, true)
    }

    fun color(context: Context, prefs: LauncherPrefs): Int =
        AccentColorCodec.parse(prefs.accentCustom) ?: context.getColor(prefs.accentColor.colorRes)
}
