package com.supernova.launcher.ui.settings

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import androidx.core.view.isVisible
import com.supernova.launcher.R
import com.supernova.launcher.data.Pref
import com.supernova.launcher.data.PrefWrite
import com.supernova.launcher.databinding.SheetStylePickerBinding
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.PressScale
import com.supernova.launcher.ui.Steppers
import com.supernova.launcher.ui.dp
import com.supernova.launcher.ui.textSizeOf
import com.supernova.launcher.ui.theme.AccentTheme
import com.supernova.launcher.ui.theme.AccentColor
import com.supernova.launcher.ui.theme.AccentColorCodec
import com.supernova.launcher.ui.theme.ColorSpec
import com.supernova.launcher.ui.theme.CustomAccent
import com.supernova.launcher.ui.theme.PaletteFactory
import com.supernova.launcher.ui.theme.PaletteRole
import com.supernova.launcher.ui.theme.PaletteSourceMode
import com.supernova.launcher.ui.theme.StyleConfig
import com.supernova.launcher.ui.theme.Styles
import com.supernova.launcher.ui.theme.SurfaceId
import com.supernova.launcher.ui.theme.SurfaceShapes
import com.supernova.launcher.ui.theme.ToneRamp

// Per-surface style editor: Surface/Text/Accent color slots picked from the
// active tonal palette, fixed swatches or any color, plus opacity.
// Every change persists through prefs.styleConfig immediately; the strip at
// the top re-resolves from a prefs copy so it always shows the real result.
object StylePickerSheet {

    // The palette's rows. SECONDARY has none: only the themed icons and the
    // search bars tinted to match use it.
    private val ROLE_ROWS = listOf(
        PaletteRole.PRIMARY to R.string.style_role_primary,
        PaletteRole.NEUTRAL to R.string.style_role_neutral,
        PaletteRole.NEUTRAL_VARIANT to R.string.style_role_neutral_variant
    )

    // Mirrors the curated list in SettingsActivity's color picker, minus the
    // Default entry - clearing a slot is the Default chip's job here.
    private val FIXED = listOf(
        "#FFFFFFFF", "#FF000000", "#FFE53935", "#FFFB8C00", "#FFFDD835",
        "#FF43A047", "#FF00ACC1", "#FF1E88E5", "#FF8E24AA"
    )

    private enum class Slot { SURFACE, TEXT, ACCENT }

    // The home bar's opacity is on its own page, with its radius.
    private val OPACITY_SURFACES = setOf(
        SurfaceId.DRAWER, SurfaceId.DOCK, SurfaceId.FOLDER, SurfaceId.DRAWER_SEARCH_BAR, SurfaceId.HOME,
        SurfaceId.CARDS
    )

    private val BAR_SURFACES = setOf(SurfaceId.SEARCH_BAR, SurfaceId.DRAWER_SEARCH_BAR)

    private fun barGlassOn(surfaceId: SurfaceId, prefs: com.supernova.launcher.data.LauncherPrefs): Boolean {
        val bars = com.supernova.launcher.ui.SearchBarConfig.decode(prefs.searchBarConfig)
        val glass = when (surfaceId) {
            SurfaceId.SEARCH_BAR -> bars.desktop.glass
            SurfaceId.DRAWER_SEARCH_BAR -> bars.drawer.glass
            else -> return false
        }
        return com.supernova.launcher.data.IconGlass.fromName(glass) != com.supernova.launcher.data.IconGlass.OFF
    }

    fun show(context: Context, viewModel: LauncherViewModel, surfaceId: SurfaceId, onDismiss: () -> Unit = {}) {
        val binding = SheetStylePickerBinding.inflate(LayoutInflater.from(context))
        val dialog = com.supernova.launcher.ui.Sheets.open(context)
        dialog.setContentView(binding.root)

        val prefs = viewModel.state.value.prefs
        styleSettingsSheet(dialog, context, prefs)
        val fallbackSeed = AccentTheme.color(context, prefs)
        val palette = PaletteFactory.resolve(
            context, prefs.paletteSource, prefs.paletteSeed, fallbackSeed
        )
        val density = context.resources.displayMetrics.density

        var config = StyleConfig.decode(prefs.styleConfig)
        var style = config.styleFor(surfaceId)
        var slot = Slot.SURFACE

        binding.styleTitle.setText(EnumLabels.of(surfaceId))

        val stripDot = GradientDrawable().apply { shape = GradientDrawable.OVAL }
        binding.stripAccent.background = stripDot

        fun persist() {
            config = config.with(surfaceId, style)
            viewModel.set(Pref.styleConfig, config.encode())
        }

        // A slider drag saves once it settles, not on every step.
        val persistLater = Runnable { persist() }
        fun persistSoon() {
            binding.root.removeCallbacks(persistLater)
            binding.root.postDelayed(persistLater, CUSTOM_SAVE_DELAY_MS)
        }

        fun activeSpec(): ColorSpec = when (slot) {
            Slot.SURFACE -> style.surface
            Slot.TEXT -> style.text
            Slot.ACCENT -> style.accent
        }

        fun setActiveSpec(spec: ColorSpec) {
            style = when (slot) {
                Slot.SURFACE -> style.copy(surface = spec)
                Slot.TEXT -> style.copy(text = spec)
                Slot.ACCENT -> style.copy(accent = spec)
            }
        }

        // Styles memoizes on the config string, so resolving a candidate
        // copy is how the strip previews the edit end to end.
        // The Dock's and drawer's opacity is a pref, not the style: the
        // bar's position stands in for the write still on its way.
        fun resolvedNow(): com.supernova.launcher.ui.theme.ResolvedSurface {
            val base = if (SurfaceOpacity.handles(surfaceId)) {
                SurfaceOpacity.preview(prefs, surfaceId, binding.opacitySeek.progress)
            } else {
                prefs
            }
            return Styles.resolve(
                context, base.copy(styleConfig = config.with(surfaceId, style).encode())
            ).of(surfaceId)
        }

        fun renderStrip() {
            val resolved = resolvedNow()
            binding.stripSurface.background = SurfaceShapes.background(
                resolved.surface,
                resolved.cornerRadiiDp?.let { dpArr -> FloatArray(4) { dpArr[it] * density } },
                context.dp(14).toFloat()
            )
            binding.stripText.setTextColor(resolved.text)
            stripDot.setColor(resolved.accent)
        }

        lateinit var renderSwatches: () -> Unit
        lateinit var custom: CustomColorRows

        // The any-color rows start from the slot's color as drawn.
        fun showCustom() {
            val resolved = resolvedNow()
            val color = when (slot) {
                Slot.SURFACE -> resolved.surface
                Slot.TEXT -> resolved.text
                Slot.ACCENT -> resolved.accent
            }
            custom.show(color or OPAQUE)
        }

        fun onPick(spec: ColorSpec, fromCustom: Boolean = false) {
            setActiveSpec(spec)
            if (fromCustom) {
                // The strip resolves the copy, so it can run ahead of the save.
                config = config.with(surfaceId, style)
                persistSoon()
            } else {
                binding.root.removeCallbacks(persistLater)
                persist()
            }
            renderStrip()
            renderSwatches()
            // The home background is transparent by default and the drawer's
            // field a faint tint (solid to match themed icons), and a color
            // picked without an opacity is drawn solid: the slider shows which.
            if ((surfaceId == SurfaceId.HOME || surfaceId == SurfaceId.DRAWER_SEARCH_BAR) && style.alpha == null) {
                val shown = (resolvedNow().surface ushr ALPHA_SHIFT) * FULL_OPACITY / ALPHA_MAX
                binding.opacitySeek.progress = shown
                binding.opacityValue.text = context.getString(R.string.opacity_percent, shown)
            }
            if (!fromCustom) showCustom()
        }

        renderSwatches = {
            val spec = activeSpec()
            fillSwatches(context, binding, palette, { candidate ->
                if (candidate.fixed != null) {
                    candidate.fixed.equals(spec.fixed, ignoreCase = true)
                } else {
                    spec.fixed == null && spec.role == candidate.role &&
                        spec.tone != null && ToneRamp.indexOfTone(spec.tone) == ToneRamp.indexOfTone(candidate.tone!!)
                }
            }, { onPick(it) })
        }

        fun slotButtonId(target: Slot): Int = when (target) {
            Slot.SURFACE -> R.id.slotSurface
            Slot.TEXT -> R.id.slotText
            Slot.ACCENT -> R.id.slotAccent
        }

        fun renderSlotButtons() {
            val id = slotButtonId(slot)
            if (binding.slotGroup.checkedButtonId != id) binding.slotGroup.check(id)
        }

        // Minimum contrast: 0 to 60 tones in steps of 5, 0 being off.
        fun renderContrast() {
            binding.contrastRow.visibility =
                if (slot == Slot.TEXT) android.view.View.VISIBLE else android.view.View.GONE
            val value = style.minContrast ?: 0
            binding.contrastValue.text = if (value == 0) {
                context.getString(R.string.mode_off)
            } else {
                context.getString(R.string.style_min_contrast_value, value)
            }
            binding.contrastSeek.progress = value / CONTRAST_STEP
        }
        binding.contrastSeek.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar, progress: Int, fromUser: Boolean) {
                if (!fromUser) return
                style = style.copy(minContrast = (progress * CONTRAST_STEP).takeIf { it > 0 })
                persist()
                renderContrast()
                renderStrip()
            }

            override fun onStartTrackingTouch(seekBar: SeekBar) = Unit
            override fun onStopTrackingTouch(seekBar: SeekBar) = Unit
        })

        // The bar's minus and plus: a tone at a time, held to run on, and
        // the write waits for the press to end.
        fun stepContrast(delta: Int): Boolean {
            val current = style.minContrast ?: 0
            val target = (current + delta).coerceIn(0, binding.contrastSeek.max * CONTRAST_STEP)
            if (target == current) return false
            style = style.copy(minContrast = target.takeIf { it > 0 })
            renderContrast()
            renderStrip()
            return true
        }
        nameSteppers(context, binding.contrastDown, binding.contrastUp, R.string.style_min_contrast)
        Steppers.hold(binding.contrastDown, { stepContrast(-CONTRAST_STEP) }, { persist() })
        Steppers.hold(binding.contrastUp, { stepContrast(CONTRAST_STEP) }, { persist() })

        fun selectSlot(target: Slot) {
            slot = target
            renderSlotButtons()
            renderSwatches()
            renderContrast()
            showCustom()
        }

        binding.slotGroup.addOnButtonCheckedListener { _, checkedId, isChecked ->
            if (!isChecked) return@addOnButtonCheckedListener
            val target = Slot.entries.first { slotButtonId(it) == checkedId }
            if (target != slot) selectSlot(target)
        }
        // Default puts back what the slot's page shows besides the colour:
        // the opacity on Surface (#298), the minimum contrast on Text (#349).
        binding.styleDefault.setOnClickListener {
            val surfaceSlot = slot == Slot.SURFACE
            if (slot == Slot.TEXT) style = style.copy(minContrast = null)
            if (surfaceSlot) {
                style = style.copy(alpha = null)
                if (SurfaceOpacity.handles(surfaceId)) {
                    val percent = SurfaceOpacity.defaultPercent(surfaceId)
                    SurfaceOpacity.setPref(viewModel, surfaceId, percent)
                    binding.opacitySeek.progress = percent
                }
            }
            onPick(ColorSpec())
            renderContrast()
            if (surfaceSlot && binding.opacityRow.isVisible) {
                val shown = if (SurfaceOpacity.handles(surfaceId)) {
                    binding.opacitySeek.progress
                } else {
                    (resolvedNow().surface ushr ALPHA_SHIFT) * FULL_OPACITY / ALPHA_MAX
                }
                binding.opacitySeek.progress = shown
                binding.opacityValue.text = context.getString(R.string.opacity_percent, shown)
            }
        }

        fun applyOpacity(percent: Int) {
            if (SurfaceOpacity.handles(surfaceId)) {
                // The page's own slider holds it; one stored here
                // before goes, or it would override that for good.
                SurfaceOpacity.setPref(viewModel, surfaceId, percent)
                style = style.copy(alpha = null)
            } else {
                style = style.copy(alpha = percent / 100f)
            }
            persist()
            renderStrip()
        }

        // A color from the sliders or the hex field goes in as a fixed one;
        // an AARRGGBB hex sets the surface's opacity as well.
        custom = CustomColorRows(context, binding.customRows) { rgb, alpha ->
            onPick(ColorSpec(fixed = String.format(java.util.Locale.ROOT, "#%08X", rgb or OPAQUE)), fromCustom = true)
            if (alpha != null && slot == Slot.SURFACE && binding.opacityRow.isVisible) {
                val percent = (alpha * 100 / 255).coerceAtLeast(binding.opacitySeek.min)
                binding.opacitySeek.progress = percent
                binding.opacityValue.text = context.getString(R.string.opacity_percent, percent)
                applyOpacity(percent)
            }
        }
        dialog.setOnDismissListener {
            if (binding.root.removeCallbacks(persistLater)) persist()
            custom.remember()
            onDismiss()
        }

        if (surfaceId in OPACITY_SURFACES) {
            // The resolved surface's alpha channel already folds style.alpha
            // over the legacy per-surface opacity default.
            val shared = SurfaceOpacity.handles(surfaceId)
            val initial = if (shared) {
                SurfaceOpacity.effective(prefs, surfaceId)
            } else {
                (Styles.resolve(context, prefs).of(surfaceId).surface ushr 24) * 100 / 255
            }
            binding.opacitySeek.min = 0
            binding.opacitySeek.progress = initial
            binding.opacityValue.text = context.getString(R.string.opacity_percent, initial)
            binding.opacitySeek.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seekBar: SeekBar, progress: Int, fromUser: Boolean) {
                    binding.opacityValue.text = context.getString(R.string.opacity_percent, progress)
                }

                override fun onStartTrackingTouch(seekBar: SeekBar) = Unit

                override fun onStopTrackingTouch(seekBar: SeekBar) = applyOpacity(seekBar.progress)
            })
            // A percent a tap, or held; the bar's own listener keeps the
            // label, and the write waits for the press to end.
            nameSteppers(context, binding.opacityDown, binding.opacityUp, R.string.style_opacity)
            val settleOpacity = { applyOpacity(binding.opacitySeek.progress) }
            Steppers.bar(binding.opacityDown, binding.opacitySeek, -1, settleOpacity) { renderStrip() }
            Steppers.bar(binding.opacityUp, binding.opacitySeek, 1, settleOpacity) { renderStrip() }
        } else {
            binding.opacityRow.visibility = android.view.View.GONE
        }

        if (surfaceId == SurfaceId.HOME) {
            // A background behind the icons: a color and how much of the
            // wallpaper it hides, and nothing that needs text.
            listOf(
                binding.slotGroup, binding.stripText, binding.stripAccent, binding.contrastRow
            ).forEach { it.visibility = android.view.View.GONE }
        }
        if (surfaceId == SurfaceId.DOCK) {
            // The dock's Text colours its labels on a plate; nothing on it
            // takes an accent.
            listOf(binding.slotAccent, binding.stripAccent).forEach { it.visibility = android.view.View.GONE }
        }
        if (surfaceId in BAR_SURFACES) {
            if (barGlassOn(surfaceId, prefs)) {
                binding.styleGlassNote.visibility = android.view.View.VISIBLE
                binding.opacityRow.visibility = android.view.View.GONE
            }
        }
        renderSlotButtons()
        renderSwatches()
        renderContrast()
        renderStrip()
        showCustom()
        dialog.show()
    }

    // The accent as a page, in the same sheet the surfaces use: the curated
    // accents under "Fixed colors", then any colour. A pick writes the
    // curated accent (the nearest one, for a custom colour) and the custom
    // value in one store edit; a slider drag waits for it to settle.
    fun showAccent(context: Context, viewModel: LauncherViewModel, onDismiss: () -> Unit = {}) {
        val binding = SheetStylePickerBinding.inflate(LayoutInflater.from(context))
        val dialog = com.supernova.launcher.ui.Sheets.open(context)
        dialog.setContentView(binding.root)
        val prefs = viewModel.state.value.prefs
        styleSettingsSheet(dialog, context, prefs)
        var curated = prefs.accentColor
        var customHex = prefs.accentCustom
        lateinit var renderSwatches: () -> Unit
        lateinit var custom: CustomColorRows
        var pending: List<PrefWrite<*>>? = null
        val writeLater = Runnable { pending?.let { viewModel.setAll(it) }; pending = null }
        fun write(writes: List<PrefWrite<*>>, soon: Boolean) {
            pending = writes
            binding.root.removeCallbacks(writeLater)
            if (soon) binding.root.postDelayed(writeLater, CUSTOM_SAVE_DELAY_MS) else writeLater.run()
        }
        fun accentNow() = AccentColorCodec.parse(customHex) ?: context.getColor(curated.colorRes)
        fun renderStrip() {
            val accent = accentNow()
            binding.stripSurface.background =
                SurfaceShapes.background(accent, null, context.dp(ACCENT_STRIP_RADIUS_DP).toFloat())
            // The sheet keeps the theme it opened with until it closes, and
            // Default is the one piece of chrome drawn in the accent: it
            // follows the pick now, like the strip does.
            binding.styleDefault.setTextColor(accent)
        }
        renderSwatches = {
            accentSwatches(context, binding, { AccentChoice.selected(it, curated, customHex) }) { entry ->
                curated = entry
                customHex = ""
                custom.show(context.getColor(entry.colorRes))
                renderStrip()
                renderSwatches()
                write(AccentChoice.preset(entry), soon = false)
            }
        }
        // The accent is opaque: the hex's alpha (AARRGGBB) is accepted and
        // ignored, as accentColors forces opaque.
        custom = CustomColorRows(context, binding.customRows) { rgb, _ ->
            val wasCustom = AccentChoice.isCustom(customHex)
            customHex = AccentColorCodec.hex(rgb)
            curated = CustomAccent.nearest(context, rgb)
            write(AccentChoice.custom(rgb, curated), soon = true)
            renderStrip()
            if (!wasCustom) renderSwatches()
        }
        binding.styleTitle.setText(R.string.accent_color)
        listOf(
            binding.slotGroup, binding.opacityRow, binding.contrastRow,
            binding.styleGlassNote, binding.stripText, binding.stripAccent
        ).forEach { it.visibility = android.view.View.GONE }
        binding.styleDefault.setOnClickListener {
            curated = AccentColor.BLUE
            customHex = ""
            custom.show(context.getColor(AccentColor.BLUE.colorRes))
            renderStrip()
            renderSwatches()
            write(AccentChoice.preset(AccentColor.BLUE), soon = false)
        }
        dialog.setOnDismissListener {
            binding.root.removeCallbacks(writeLater)
            writeLater.run()
            custom.remember()
            onDismiss()
        }
        renderSwatches()
        renderStrip()
        custom.show(accentNow())
        dialog.show()
    }

    // The curated accents, a check on the one in force, drawn as the
    // "Fixed colors" row of fillSwatches with the accents in its place.
    private fun accentSwatches(
        context: Context,
        binding: SheetStylePickerBinding,
        isSelected: (AccentColor) -> Boolean,
        onPick: (AccentColor) -> Unit
    ) {
        binding.swatchRows.removeAllViews()
        binding.swatchRows.addView(
            rowLabel(context, R.string.style_fixed_colors),
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = context.dp(ACCENT_LABEL_TOP_DP) }
        )
        val row = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, context.dp(ACCENT_ROW_TOP_DP), 0, context.dp(ACCENT_ROW_BOTTOM_DP))
        }
        val params = LinearLayout.LayoutParams(context.dp(SWATCH_DP), context.dp(SWATCH_DP)).apply {
            marginEnd = context.dp(ACCENT_SWATCH_GAP_DP)
        }
        AccentColor.entries.forEach { entry ->
            row.addView(
                swatch(
                    context,
                    context.getColor(entry.colorRes),
                    isSelected(entry),
                    context.getString(EnumLabels.of(entry))
                ) { onPick(entry) },
                params
            )
        }
        binding.swatchRows.addView(
            HorizontalScrollView(context).apply {
                isHorizontalScrollBarEnabled = false
                addView(row)
            },
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
            )
        )
    }

    // A stepper pair read out as the bar it belongs to.
    internal fun nameSteppers(
        context: Context,
        down: android.view.View,
        up: android.view.View,
        @androidx.annotation.StringRes label: Int
    ) {
        val name = context.getString(label)
        down.contentDescription = context.getString(R.string.a11y_decrease, name)
        up.contentDescription = context.getString(R.string.a11y_increase, name)
    }

    // The palette's tone rows and the fixed colors, a check on the selected one.
    internal fun fillSwatches(
        context: Context,
        binding: SheetStylePickerBinding,
        palette: com.supernova.launcher.ui.theme.TonalPalette,
        isSelected: (ColorSpec) -> Boolean,
        onPick: (ColorSpec) -> Unit
    ) {
        binding.swatchRows.removeAllViews()
        val swatchParams = LinearLayout.LayoutParams(context.dp(SWATCH_DP), context.dp(SWATCH_DP)).apply {
            marginEnd = context.dp(8)
        }
        val labelParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = context.dp(10) }

        fun addRow(labelRes: Int, fill: (LinearLayout) -> Unit) {
            binding.swatchRows.addView(rowLabel(context, labelRes), labelParams)
            val row = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(0, context.dp(6), 0, context.dp(2))
            }
            fill(row)
            val scroller = HorizontalScrollView(context).apply {
                isHorizontalScrollBarEnabled = false
                addView(row)
            }
            binding.swatchRows.addView(
                scroller,
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
                )
            )
        }

        for ((role, labelRes) in ROLE_ROWS) {
            addRow(labelRes) { row ->
                ToneRamp.TONES.forEach { tone ->
                    val spec = ColorSpec(role = role, tone = tone)
                    row.addView(
                        swatch(
                            context, palette.tone(role, tone), isSelected(spec),
                            context.getString(R.string.a11y_swatch_tone, context.getString(labelRes), tone)
                        ) { onPick(spec) },
                        swatchParams
                    )
                }
            }
        }
        addRow(R.string.style_fixed_colors) { row ->
            FIXED.forEach { hex ->
                val spec = ColorSpec(fixed = hex)
                row.addView(
                    swatch(context, Color.parseColor(hex), isSelected(spec), hex) { onPick(spec) },
                    swatchParams
                )
            }
        }
    }

    private fun swatch(
        context: Context,
        color: Int,
        selected: Boolean,
        name: String,
        onClick: () -> Unit
    ): ImageView {
        val view = ImageView(context)
        // Its colour by name for a screen reader, and whether it's the pick.
        view.contentDescription = name
        view.isSelected = selected
        view.background = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(color)
        }
        if (selected) {
            view.setImageResource(R.drawable.ic_check)
            // Check contrast follows the swatch, not the theme.
            val bright = Color.red(color) * 299 + Color.green(color) * 587 + Color.blue(color) * 114 > 160_000
            view.setColorFilter(if (bright) Color.BLACK else Color.WHITE)
            view.scaleType = ImageView.ScaleType.CENTER_INSIDE
            view.setPadding(context.dp(10), context.dp(10), context.dp(10), context.dp(10))
        }
        view.foreground = PressScale.ripple(PressScale.contrast(color), context.dp(SWATCH_DP) / 2f)
        PressScale.attach(view)
        view.setOnClickListener { onClick() }
        return view
    }

    private fun rowLabel(context: Context, textRes: Int): TextView = TextView(context).apply {
        setText(textRes)
        setTextColor(context.getColor(R.color.textSecondary))
        textSizeOf(R.dimen.text_secondary)
    }

    // The style pages belong to Settings: their plate is the SETTINGS
    // surface's, not the bottom sheet theme's raised one. The strip inside
    // still previews the surface being edited.
    private fun styleSettingsSheet(
        dialog: com.google.android.material.bottomsheet.BottomSheetDialog,
        context: Context,
        prefs: com.supernova.launcher.data.LauncherPrefs
    ) {
        val settings = Styles.resolve(context, prefs).of(SurfaceId.SETTINGS)
        val tint = android.content.res.ColorStateList.valueOf(settings.surface)
        dialog.setOnShowListener {
            val sheet = dialog.findViewById<View>(com.google.android.material.R.id.design_bottom_sheet)
            sheet?.backgroundTintList = tint
            (sheet?.background as? com.google.android.material.shape.MaterialShapeDrawable)?.fillColor = tint
            dialog.window?.let { window ->
                window.navigationBarColor = settings.surface
                androidx.core.view.WindowCompat.getInsetsController(window, sheet ?: window.decorView)
                    .isAppearanceLightNavigationBars =
                    androidx.core.graphics.ColorUtils.calculateLuminance(settings.surface or OPAQUE) > 0.5
            }
        }
    }

    private const val OPAQUE = 0xFF000000.toInt()
    private const val CUSTOM_SAVE_DELAY_MS = 300L
    private const val SWATCH_DP = 40
    private const val ACCENT_STRIP_RADIUS_DP = 14
    private const val ACCENT_LABEL_TOP_DP = 10
    private const val ACCENT_ROW_TOP_DP = 6
    private const val ACCENT_ROW_BOTTOM_DP = 2
    private const val ACCENT_SWATCH_GAP_DP = 8
    private const val CONTRAST_STEP = 5
    private const val FULL_OPACITY = 100
    private const val ALPHA_SHIFT = 24
    private const val ALPHA_MAX = 255
}
