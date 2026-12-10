package com.nawawikids.app.ui.theme

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color

data class StorybookPalette(
    val skyLight: Color,
    val skySoft: Color,
    val creamBg: Color,
    val creamWarm: Color,
    val surfaceWhite: Color,
    val topBarSurface: Color,
    val subtleSurface: Color,
    val subtleBorder: Color,

    val goldLight: Color,
    val goldSoft: Color,
    val goldBorder: Color,
    val goldLip: Color,
    val goldMain: Color,
    val goldDark: Color,
    val goldDeep: Color,

    val tealSoft: Color,
    val tealBorder: Color,
    val tealMain: Color,
    val tealDark: Color,

    val coralSoft: Color,
    val coralBorder: Color,
    val coralMain: Color,
    val coralDark: Color,
    val coralDeep: Color,

    val violetSoft: Color,
    val violetBorder: Color,
    val violetMain: Color,
    val violetDark: Color,
    val violetDeep: Color,

    val skyAccent: Color,
    val skyDark: Color,

    val emeraldSoft: Color,
    val emeraldBorder: Color,
    val emeraldMain: Color,
    val emeraldDark: Color,

    val storyInk: Color,
    val storyNavy: Color,
    val storyMuted: Color,
    val lockedBg: Color,
    val lockedInk: Color,
    val lockedLip: Color,

    val activeWordBg: Color,
    val activeWordInk: Color,
    val bgTop: Color,
    val bgMidTop: Color,
    val matnTop: Color,
    val matnBottom: Color,
    val matnBorder: Color,
    val matnLip: Color
)

val LightStorybookPalette = StorybookPalette(
    skyLight = Color(0xFF7DD3FC),
    skySoft = Color(0xFFE0F4FF),
    creamBg = Color(0xFFF4F9FF),
    creamWarm = Color(0xFFFFFBF0),
    surfaceWhite = Color(0xFFFFFFFF),
    topBarSurface = Color(0xFAFFFFFF),
    subtleSurface = Color(0xFFF0F6FC),
    subtleBorder = Color(0xFFD6E6F5),

    goldLight = Color(0xFFFFEA61),
    goldSoft = Color(0xFFFFF5CC),
    goldBorder = Color(0xFFFFCF5C),
    goldLip = Color(0xFFE09200),
    goldMain = Color(0xFFFFB000),
    goldDark = Color(0xFFD97706),
    goldDeep = Color(0xFF7A3B00),

    tealSoft = Color(0xFFDCFBF6),
    tealBorder = Color(0xFF4BE8D2),
    tealMain = Color(0xFF00BFA5),
    tealDark = Color(0xFF007A6B),

    coralSoft = Color(0xFFFFE5EC),
    coralBorder = Color(0xFFFF8FAB),
    coralMain = Color(0xFFFF476F),
    coralDark = Color(0xFFD81B4A),
    coralDeep = Color(0xFF8C0D30),

    violetSoft = Color(0xFFF2E9FF),
    violetBorder = Color(0xFFC59FFF),
    violetMain = Color(0xFF8B46FF),
    violetDark = Color(0xFF6422D8),
    violetDeep = Color(0xFF3E108C),

    skyAccent = Color(0xFF0099FF),
    skyDark = Color(0xFF0066B8),

    emeraldSoft = Color(0xFFD9FCE5),
    emeraldBorder = Color(0xFF4CE88A),
    emeraldMain = Color(0xFF1CC85C),
    emeraldDark = Color(0xFF0E873C),

    storyInk = Color(0xFF172542),
    storyNavy = Color(0xFF112A56),
    storyMuted = Color(0xFF5A6E8C),
    lockedBg = Color(0xFFEDF2F8),
    lockedInk = Color(0xFF8A9AB5),
    lockedLip = Color(0xFFCBD8E8),

    activeWordBg = Color(0xFFFFE14D),
    activeWordInk = Color(0xFF172542),
    bgTop = Color(0xFFD6F0FF),
    bgMidTop = Color(0xFFECF7FF),
    matnTop = Color(0xFFFFFFFF),
    matnBottom = Color(0xFFFFFEFA),
    matnBorder = Color(0xFFFFC130),
    matnLip = Color(0xFFE5A424)
)

/**
 * Magical Starry-Night palette engineered for children's eyes at bedtime:
 * Deep indigo-navy night sky with rich, luminous saturated candy accents
 * and warm ivory reading surfaces.
 */
val NightStudyPalette = StorybookPalette(
    skyLight = Color(0xFF284366),
    skySoft = Color(0xFF172640),
    creamBg = Color(0xFF11192E),
    creamWarm = Color(0xFF15203B),
    surfaceWhite = Color(0xFF1B2744),
    topBarSurface = Color(0xFA131D35),
    subtleSurface = Color(0xFF243356),
    subtleBorder = Color(0xFF324670),

    goldLight = Color(0xFFFFE77A),
    goldSoft = Color(0xFF2D2719),
    goldBorder = Color(0xFF6B531D),
    goldLip = Color(0xFF0C1222),
    goldMain = Color(0xFFFFB82E),
    goldDark = Color(0xFFFFCC5C),
    goldDeep = Color(0xFFFFE599),

    tealSoft = Color(0xFF142E35),
    tealBorder = Color(0xFF24656C),
    tealMain = Color(0xFF12C7B0),
    tealDark = Color(0xFF6CF0DF),

    coralSoft = Color(0xFF311B28),
    coralBorder = Color(0xFF6E2E4A),
    coralMain = Color(0xFFFF5A7E),
    coralDark = Color(0xFFFF9BB0),
    coralDeep = Color(0xFFFFC7D4),

    violetSoft = Color(0xFF241D40),
    violetBorder = Color(0xFF4F3E8A),
    violetMain = Color(0xFF9C66FF),
    violetDark = Color(0xFFCBB0FF),
    violetDeep = Color(0xFFE4D6FF),

    skyAccent = Color(0xFF33B1FF),
    skyDark = Color(0xFF8CD6FF),

    emeraldSoft = Color(0xFF153026),
    emeraldBorder = Color(0xFF256B4E),
    emeraldMain = Color(0xFF2BD972),
    emeraldDark = Color(0xFF7CF0AA),

    storyInk = Color(0xFFF3F6FC),
    storyNavy = Color(0xFFEAF1FF),
    storyMuted = Color(0xFF9BAED0),
    lockedBg = Color(0xFF162038),
    lockedInk = Color(0xFF6E82A8),
    lockedLip = Color(0xFF0C1222),

    activeWordBg = Color(0xFFB36B00),
    activeWordInk = Color(0xFFFFFBEB),
    bgTop = Color(0xFF0D1529),
    bgMidTop = Color(0xFF111B33),
    matnTop = Color(0xFF1D2A4A),
    matnBottom = Color(0xFF17223D),
    matnBorder = Color(0xFF785C24),
    matnLip = Color(0xFF0B1120)
)

object StorybookColors {
    var isDarkMode by mutableStateOf(false)
        private set

    private var palette by mutableStateOf(LightStorybookPalette)

    fun applyTheme(dark: Boolean) {
        if (isDarkMode != dark) {
            isDarkMode = dark
            palette = if (dark) NightStudyPalette else LightStorybookPalette
        }
    }

    val SkyLight: Color get() = palette.skyLight
    val SkySoft: Color get() = palette.skySoft
    val CreamBg: Color get() = palette.creamBg
    val CreamWarm: Color get() = palette.creamWarm
    val SurfaceWhite: Color get() = palette.surfaceWhite
    val TopBarSurface: Color get() = palette.topBarSurface
    val SubtleSurface: Color get() = palette.subtleSurface
    val SubtleBorder: Color get() = palette.subtleBorder

    val GoldLight: Color get() = palette.goldLight
    val GoldSoft: Color get() = palette.goldSoft
    val GoldBorder: Color get() = palette.goldBorder
    val GoldLip: Color get() = palette.goldLip
    val GoldMain: Color get() = palette.goldMain
    val GoldDark: Color get() = palette.goldDark
    val GoldDeep: Color get() = palette.goldDeep

    val TealSoft: Color get() = palette.tealSoft
    val TealBorder: Color get() = palette.tealBorder
    val TealMain: Color get() = palette.tealMain
    val TealDark: Color get() = palette.tealDark

    val CoralSoft: Color get() = palette.coralSoft
    val CoralBorder: Color get() = palette.coralBorder
    val CoralMain: Color get() = palette.coralMain
    val CoralDark: Color get() = palette.coralDark
    val CoralDeep: Color get() = palette.coralDeep

    val VioletSoft: Color get() = palette.violetSoft
    val VioletBorder: Color get() = palette.violetBorder
    val VioletMain: Color get() = palette.violetMain
    val VioletDark: Color get() = palette.violetDark
    val VioletDeep: Color get() = palette.violetDeep

    val SkyAccent: Color get() = palette.skyAccent
    val SkyDark: Color get() = palette.skyDark

    val EmeraldSoft: Color get() = palette.emeraldSoft
    val EmeraldBorder: Color get() = palette.emeraldBorder
    val EmeraldMain: Color get() = palette.emeraldMain
    val EmeraldDark: Color get() = palette.emeraldDark

    val StoryInk: Color get() = palette.storyInk
    val StoryNavy: Color get() = palette.storyNavy
    val StoryMuted: Color get() = palette.storyMuted
    val LockedBg: Color get() = palette.lockedBg
    val LockedInk: Color get() = palette.lockedInk
    val LockedLip: Color get() = palette.lockedLip

    val ActiveWordBg: Color get() = palette.activeWordBg
    val ActiveWordInk: Color get() = palette.activeWordInk
    val BgTop: Color get() = palette.bgTop
    val BgMidTop: Color get() = palette.bgMidTop
    val MatnTop: Color get() = palette.matnTop
    val MatnBottom: Color get() = palette.matnBottom
    val MatnBorder: Color get() = palette.matnBorder
    val MatnLip: Color get() = palette.matnLip

    // Fixed button shade constants so CandyButton / RibbonBadge gradients always keep crisp white text contrast
    val TealButtonBottom = Color(0xFF0F766E)
    val TealButtonBorder = Color(0xFF115E59)
    val GoldButtonInk = Color(0xFF451A03)
}
