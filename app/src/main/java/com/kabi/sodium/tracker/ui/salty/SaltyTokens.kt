package com.kabi.sodium.tracker.ui.salty

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.kabi.sodium.tracker.data.PalettePick
import com.kabi.sodium.tracker.ui.PinchPalette
import com.kabi.sodium.tracker.ui.PinchPalettes

/**
 * The Salty dashboard's own token set, verbatim from the design prototype
 * (`Salty Dashboard - standalone.html`). The `SALTY` palette resolves to the
 * design's exact hexes; every other palette maps its own roles onto the same
 * slots so the screen stays themeable.
 *
 * Mirror of `SaltyTokens.swift` — values must stay identical across platforms.
 * Spec: docs/superpowers/specs/2026-08-09-salty-dashboard-design.md §4
 */
@Immutable
data class SaltyTokens(
    val isDark: Boolean,
    // Surfaces
    val screenBg: Color,
    val card: Color,
    val disc: Color,
    val track: Color,
    // Ink
    val ink: Color,
    val inkBody: Color,
    val ink2: Color,
    val ink3: Color,
    val inkFaint: Color,
    val inkCenterSub: Color,
    val dottedUnderline: Color,
    // Blue family
    val blue: Color,
    val blueSoft: Color,
    val fitsBg: Color,
    // Amber family
    val amberArc: Color,
    val amberText: Color,
    val amberBadge: Color,
    val amberStreak: Color,
    val amberSoft: Color,
    val star: Color,
    // Accents
    val sparkle2: Color,
    val alertRed: Color,
    val mascotBody: Color,
    val mascotStroke: Color,
    /** Facial features. Fixed dark in BOTH themes — the mascot body stays white,
     * so following the theme ink would erase the face in dark mode. */
    val mascotInk: Color,
    val blush: Color,
    val sweat: Color,
    val capHole: Color,
    // Chrome
    val tabInactive: Color,
    val tabBarBg: Color,
    val tabBarLine: Color,
    val scrim: Color,
    val shadowTint: Color,
) {
    /** Sparkle burst palette, cycled by index. */
    val sparkleColors: List<Color> get() = listOf(star, sparkle2, blue)
}

private fun c(hex: Long) = Color(hex)

object SaltyTokenSets {

    /** Design default — every value verbatim from the prototype. */
    val saltyLight = SaltyTokens(
        isDark = false,
        screenBg = c(0xFFEDF1F6), card = c(0xFFFFFFFF), disc = c(0xFFDFE8F3), track = c(0xFFC7D3E3),
        ink = c(0xFF1F3A5C), inkBody = c(0xFF33465F), ink2 = c(0xFF5B6B82), ink3 = c(0xFF7C8AA0),
        inkFaint = c(0xFFA6B0C0), inkCenterSub = c(0xFF8B96A8), dottedUnderline = c(0xFFB9C3D2),
        blue = c(0xFF2E6FBD), blueSoft = c(0xFFE3ECF7), fitsBg = c(0xFFE1EDF9),
        amberArc = c(0xFFDFA32B), amberText = c(0xFFC4841D), amberBadge = c(0xFFB0821F),
        amberStreak = c(0xFFA8761C), amberSoft = c(0xFFF5E4C0), star = c(0xFFD9A126),
        sparkle2 = c(0xFFE8B84B), alertRed = c(0xFFE5484D),
        mascotBody = c(0xFFFFFFFF), mascotStroke = c(0xFFE3E9F2), mascotInk = c(0xFF1F3A5C),
        blush = c(0xFFF2A9B8), sweat = c(0xFF6FA8E0), capHole = c(0xFFEDF1F6),
        tabInactive = c(0xFF93A1B5), tabBarBg = c(0xFFF7F9FC), tabBarLine = c(0x0D1F3A5C),
        // Deeper than the design's flat 16% navy: Android has no material
        // backdrop, so the scrim carries the separation on its own (spec §15.13).
        scrim = c(0x8A1F3A5C), shadowTint = c(0xFF1F3A5C),
    )

    /**
     * Dark extension of the design (spec §4.2). The mascot keeps its identity
     * colors in both themes — only the cap holes follow the card surface.
     */
    val saltyDark = SaltyTokens(
        isDark = true,
        screenBg = c(0xFF0C1420), card = c(0xFF16202E), disc = c(0xFF17263A), track = c(0xFF2C3D53),
        ink = c(0xFFE8EEF6), inkBody = c(0xFFC7D3E2), ink2 = c(0xFFA9B7C9), ink3 = c(0xFF8595AB),
        inkFaint = c(0xFF5E7089), inkCenterSub = c(0xFF8CA0B8), dottedUnderline = c(0xFF3C4E66),
        blue = c(0xFF5C9BE0), blueSoft = c(0xFF1B3450), fitsBg = c(0xFF173250),
        amberArc = c(0xFFDFA32B), amberText = c(0xFFE3B54E), amberBadge = c(0xFFE3B54E),
        amberStreak = c(0xFFE0B04A), amberSoft = c(0xFF3A2F14), star = c(0xFFD9A126),
        sparkle2 = c(0xFFE8B84B), alertRed = c(0xFFE5484D),
        mascotBody = c(0xFFFFFFFF), mascotStroke = c(0xFFE3E9F2), mascotInk = c(0xFF1F3A5C),
        blush = c(0xFFF2A9B8), sweat = c(0xFF6FA8E0), capHole = c(0xFF16202E),
        tabInactive = c(0xFF5E7089), tabBarBg = c(0xFF101824), tabBarLine = c(0x0FFFFFFF),
        scrim = c(0x73000000), shadowTint = c(0xFF000000),
    )

    /** Role mapping so ocean / sage / iris keep working on the Salty screen. */
    fun mapped(p: PinchPalette) = SaltyTokens(
        isDark = p.isDark,
        screenBg = p.bg, card = p.card, disc = p.chip, track = p.grain,
        ink = p.ink, inkBody = p.ink2, ink2 = p.ink2, ink3 = p.ink3,
        inkFaint = p.ink3, inkCenterSub = p.ink2, dottedUnderline = p.grain,
        blue = p.brand, blueSoft = p.brandSoft, fitsBg = p.brandSoft,
        amberArc = p.amber, amberText = p.amber, amberBadge = p.amber,
        amberStreak = p.amber, amberSoft = p.amberSoft, star = p.amber,
        sparkle2 = p.amber, alertRed = p.coral,
        mascotBody = p.shaker, mascotStroke = p.shakerLine, mascotInk = p.pinchInk,
        blush = c(0xFFF2A9B8), sweat = c(0xFF6FA8E0), capHole = p.capHole,
        // Opaque: Android has no backdrop blur, so a translucent bar just lets
        // the scrolling log show through it (spec §15.7).
        tabInactive = p.ink3, tabBarBg = p.dock.copy(alpha = 1f), tabBarLine = p.line,
        // PinchPalette has no dedicated shadow tint; ink is its darkest hue.
        scrim = p.scrim, shadowTint = if (p.isDark) Color.Black else p.ink,
    )

    fun resolve(pick: PalettePick, dark: Boolean): SaltyTokens = when (pick) {
        PalettePick.SALTY -> if (dark) saltyDark else saltyLight
        else -> mapped(PinchPalettes.resolve(pick, dark))
    }
}

val LocalSalty = staticCompositionLocalOf { SaltyTokenSets.saltyLight }
