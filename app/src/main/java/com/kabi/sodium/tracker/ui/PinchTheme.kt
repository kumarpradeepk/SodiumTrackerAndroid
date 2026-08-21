package com.kabi.sodium.tracker.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.kabi.sodium.tracker.R
import com.kabi.sodium.tracker.data.PalettePick
import com.kabi.sodium.tracker.ui.salty.LocalSalty
import com.kabi.sodium.tracker.ui.salty.SaltyTokenSets

@Immutable
data class PinchPalette(
    val isDark: Boolean,
    val page: Color,
    val bg: Color,
    val card: Color,
    val sunk: Color,
    val chip: Color,
    val dock: Color,
    val scrim: Color,
    val ink: Color,
    val ink2: Color,
    val ink3: Color,
    val line: Color,
    val brand: Color,
    val brandDeep: Color,
    val brandSoft: Color,
    val onBrand: Color,
    val coral: Color,
    val coralSoft: Color,
    val amber: Color,
    val amberSoft: Color,
    val shaker: Color,
    val shakerLine: Color,
    val grain: Color,
    val capHole: Color,
    val pinchInk: Color,
    val knob: Color,
    val barNowTop: Color,
    val barNowBottom: Color,
    val barUnderTop: Color,
    val barUnderBottom: Color,
    val barOverTop: Color,
    val barOverBottom: Color,
) {
    fun tone(mg: Int) = when {
        mg >= 700 -> coral
        mg >= 300 -> amber
        else -> brand
    }
    fun ring(percent: Double) = when {
        percent >= 100 -> coral
        percent >= 78 -> amber
        else -> brand
    }
    fun remaining(remain: Int, percent: Double) = when {
        remain < 0 -> coral
        percent >= 78 -> amber
        else -> brand
    }
}

private fun c(hex: Long) = Color(hex)

object PinchPalettes {
    val oceanLight = PinchPalette(
        false, c(0xFFEDF0F3), c(0xFFF6F8F9), Color.White, c(0xFFE7EBEE), c(0xFFEFF2F4), c(0xE0FFFFFF), c(0x6B0F1A22),
        c(0xFF0F1E26), c(0xFF4E6270), c(0xFF8FA1AC), c(0x1C0F1E26), c(0xFF1668A8), c(0xFF0F5288), c(0xFFE1EDF6), c(0xFFF7FBFE),
        c(0xFFD96545), c(0xFFF8E6DE), c(0xFFC08A1E), c(0xFFF5EBD3), c(0xFFFDFDFB), c(0xFFDFE4E4), c(0xFFCFD8DC), c(0xFF0C3A5C), c(0xFF14242E), Color.White,
        c(0xFF3D8FC9), c(0xFF1668A8), c(0xFFA6C8E0), c(0xFF7FAFD2), c(0xFFEFB39B), c(0xFFE28E68),
    )
    val oceanDark = PinchPalette(
        true, c(0xFF05090D), c(0xFF0A1118), c(0xFF131C25), c(0xFF0D141B), c(0xFF16212B), c(0xE00F171F), c(0x94000000),
        c(0xFFEAF0F4), c(0xFFA2B3BF), c(0xFF677985), c(0x1AEAF0F4), c(0xFF5CB3E8), c(0xFF83C7F0), c(0x225CB3E8), c(0xFF04121C),
        c(0xFFFF8B64), c(0x24FF8B64), c(0xFFE8B44C), c(0x1FE8B44C), c(0xFFE9EDEF), c(0xFFC2CBD1), c(0xFF24333F), c(0xFF17537F), c(0xFF1A2A34), c(0xFFE6ECF0),
        c(0xFF79C6F2), c(0xFF4AA3DC), c(0xFF28455C), c(0xFF1F3749), c(0xFF8A4C38), c(0xFF6F3A29),
    )
    val sageLight = PinchPalette(
        false, c(0xFFEDEFE8), c(0xFFF6F7F2), Color.White, c(0xFFE7EAE0), c(0xFFEFF1EA), c(0xE0FFFFFF), c(0x6B121C16),
        c(0xFF16211A), c(0xFF526057), c(0xFF909D94), c(0x1C16211A), c(0xFF35705A), c(0xFF285944), c(0xFFE2EDE5), c(0xFFF6FBF7),
        c(0xFFC4643F), c(0xFFF6E4DA), c(0xFFAD852A), c(0xFFF2ECD6), c(0xFFFCFCF9), c(0xFFDFE3DB), c(0xFFCBD3C9), c(0xFF1B4534), c(0xFF16211A), Color.White,
        c(0xFF5C977E), c(0xFF35705A), c(0xFFB3CDBB), c(0xFF8CB49A), c(0xFFE8B49A), c(0xFFD9926B),
    )
    val sageDark = PinchPalette(
        true, c(0xFF060907), c(0xFF0B100D), c(0xFF141A16), c(0xFF0E1410), c(0xFF171E19), c(0xE0111814), c(0x94000000),
        c(0xFFECF1EC), c(0xFFA7B4AA), c(0xFF6C7A70), c(0x1AECF1EC), c(0xFF8CC3A6), c(0xFFA8D4BC), c(0x228CC3A6), c(0xFF0A1D14),
        c(0xFFF2925F), c(0x24F2925F), c(0xFFDDB258), c(0x1FDDB258), c(0xFFE9EDE8), c(0xFFC3CBC2), c(0xFF273229), c(0xFF35604A), c(0xFF1A241D), c(0xFFE7ECE7),
        c(0xFFA5D4BB), c(0xFF7BB799), c(0xFF33473A), c(0xFF28382E), c(0xFF7E4A32), c(0xFF653823),
    )
    val irisLight = PinchPalette(
        false, c(0xFFEFEEF4), c(0xFFF7F6FA), Color.White, c(0xFFE9E7F0), c(0xFFF1F0F6), c(0xE0FFFFFF), c(0x6B181628),
        c(0xFF1B1A2B), c(0xFF565471), c(0xFF9795A8), c(0x1C1B1A2B), c(0xFF5A52C4), c(0xFF4740A4), c(0xFFE7E5F8), c(0xFFF9F8FE),
        c(0xFFC95877), c(0xFFF7E1E7), c(0xFFB98A1E), c(0xFFF4EAD1), c(0xFFFDFCFC), c(0xFFE2E0E8), c(0xFFCFCCDC), c(0xFF322C7A), c(0xFF1E1C30), Color.White,
        c(0xFF7B74D8), c(0xFF5A52C4), c(0xFFBEBAE8), c(0xFF9C96DC), c(0xFFEAB3C2), c(0xFFDB8FA4),
    )
    val irisDark = PinchPalette(
        true, c(0xFF070610), c(0xFF0C0B16), c(0xFF16151F), c(0xFF100F1A), c(0xFF191824), c(0xE014131E), c(0x99000000),
        c(0xFFEDECF4), c(0xFFA9A7BC), c(0xFF6E6C82), c(0x1AEDECF4), c(0xFFA29BEE), c(0xFFBCB6F4), c(0x22A29BEE), c(0xFF14113A),
        c(0xFFF585A3), c(0x24F585A3), c(0xFFE3B75C), c(0x1FE3B75C), c(0xFFEBEAEF), c(0xFFC6C4CE), c(0xFF2A2838), c(0xFF4A4390), c(0xFF201E32), c(0xFFE9E8EF),
        c(0xFFB7B1F2), c(0xFF8F88E4), c(0xFF3B3854), c(0xFF2E2B42), c(0xFF7C3F51), c(0xFF622F3F),
    )

    /// Salty — the dashboard design's own scheme, and the default look.
    val saltyLight = PinchPalette(
        false, c(0xFFE2E7EF), c(0xFFEDF1F6), Color.White, c(0xFFE4EAF2), c(0xFFE7EDF5), c(0xE6FAFBFD), c(0x291F3A5C),
        c(0xFF1F3A5C), c(0xFF5B6B82), c(0xFF7C8AA0), c(0x1C1F3A5C), c(0xFF2E6FBD), c(0xFF24578F), c(0xFFE3ECF7), c(0xFFFFFFFF),
        c(0xFFE5484D), c(0xFFFBE0E1), c(0xFFC4841D), c(0xFFF5E4C0), c(0xFFFFFFFF), c(0xFFE3E9F2), c(0xFFC7D3E3), c(0xFF24578F), c(0xFF1F3A5C), Color.White,
        c(0xFF5A93D4), c(0xFF2E6FBD), c(0xFFA9C7E8), c(0xFF7FA9D6), c(0xFFECC271), c(0xFFDFA32B),
    )
    val saltyDark = PinchPalette(
        true, c(0xFF070C14), c(0xFF0C1420), c(0xFF16202E), c(0xFF111A27), c(0xFF1B2637), c(0xE6101824), c(0x73000000),
        c(0xFFE8EEF6), c(0xFFA9B7C9), c(0xFF8595AB), c(0x1AE8EEF6), c(0xFF5C9BE0), c(0xFF7FB4E8), c(0x225C9BE0), c(0xFF08131F),
        c(0xFFF2656A), c(0x24F2656A), c(0xFFE3B54E), c(0x1FE3B54E), c(0xFFFFFFFF), c(0xFFE3E9F2), c(0xFF2C3D53), c(0xFF16202E), c(0xFF1F3A5C), Color.White,
        c(0xFF7FB4E8), c(0xFF4A86C9), c(0xFF2A4666), c(0xFF1F3852), c(0xFF6B5324), c(0xFF4E3C19),
    )

    fun resolve(pick: PalettePick, dark: Boolean): PinchPalette = when (pick) {
        PalettePick.SALTY -> if (dark) saltyDark else saltyLight
        PalettePick.OCEAN -> if (dark) oceanDark else oceanLight
        PalettePick.SAGE -> if (dark) sageDark else sageLight
        PalettePick.IRIS -> if (dark) irisDark else irisLight
    }
}

val LocalPinchPalette = staticCompositionLocalOf { PinchPalettes.oceanLight }
val PinchDisplayFont = FontFamily(Font(R.font.bricolage_grotesque, FontWeight.Normal))
val PinchBodyFont = FontFamily(Font(R.font.instrument_sans, FontWeight.Normal))

private val PinchTypography = Typography(
    displayLarge = TextStyle(fontFamily = PinchDisplayFont, fontWeight = FontWeight.ExtraBold, fontSize = 39.sp),
    headlineLarge = TextStyle(fontFamily = PinchDisplayFont, fontWeight = FontWeight.Bold, fontSize = 28.sp),
    headlineMedium = TextStyle(fontFamily = PinchDisplayFont, fontWeight = FontWeight.Bold, fontSize = 22.sp),
    titleLarge = TextStyle(fontFamily = PinchDisplayFont, fontWeight = FontWeight.Bold, fontSize = 18.5.sp),
    bodyLarge = TextStyle(fontFamily = PinchBodyFont, fontSize = 14.sp),
    bodyMedium = TextStyle(fontFamily = PinchBodyFont, fontSize = 12.sp),
    bodySmall = TextStyle(fontFamily = PinchBodyFont, fontSize = 10.sp),
    labelLarge = TextStyle(fontFamily = PinchBodyFont, fontWeight = FontWeight.Bold, fontSize = 12.sp),
)

@Composable
fun PinchTheme(pick: PalettePick, dark: Boolean, content: @Composable () -> Unit) {
    val p = PinchPalettes.resolve(pick, dark)
    val colors = if (dark) darkColorScheme(
        primary = p.brand, onPrimary = p.onBrand, background = p.bg, onBackground = p.ink,
        surface = p.card, onSurface = p.ink, error = p.coral,
    ) else lightColorScheme(
        primary = p.brand, onPrimary = p.onBrand, background = p.bg, onBackground = p.ink,
        surface = p.card, onSurface = p.ink, error = p.coral,
    )
    // Both locals must be provided together — the Salty screen and tab bar read
    // LocalSalty, so leaving it unprovided pins them to the light default and
    // the theme only appears to half-apply.
    androidx.compose.runtime.CompositionLocalProvider(
        LocalPinchPalette provides p,
        LocalSalty provides SaltyTokenSets.resolve(pick, dark),
    ) {
        MaterialTheme(colorScheme = colors, typography = PinchTypography, content = content)
    }
}
