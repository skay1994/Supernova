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
    fun apply(
        activity: Activity,
        prefs: LauncherPrefs,
        extra: Map<Int, Int> = emptyMap(),
        reapply: Int = R.style.Theme_Supernova
    ) {
        val rgb = AccentColorCodec.parse(prefs.accentCustom)
        if (rgb == null) {
            if (extra.isNotEmpty()) ThemeEngine.overrideColors(activity, extra)
            ThemeEngine.applyAccent(activity, prefs.accentColor)
            return
        }
        val colors = extra + CustomAccent.accentColors(activity, rgb)
        val overlay = if (ThemeEngine.overrideColors(activity, colors, reapply)) {
            R.style.ThemeOverlay_Supernova_Custom
        } else {
            CustomAccent.nearest(activity, rgb).overlayRes
        }
        activity.theme.applyStyle(overlay, true)
    }

    fun color(context: Context, prefs: LauncherPrefs): Int =
        AccentColorCodec.parse(prefs.accentCustom) ?: context.getColor(prefs.accentColor.colorRes)
}
