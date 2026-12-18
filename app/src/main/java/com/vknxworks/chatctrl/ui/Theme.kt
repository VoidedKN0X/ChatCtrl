package com.vknxworks.chatctrl.ui

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.vknxworks.chatctrl.R

/** One Ctrl palette ("Signal" dark or "Signal Light"). Components read the current one through [CtrlColors]. */
@Immutable
data class CtrlPalette(
    val isDark: Boolean,
    /** Accent for text and icons on this palette's backgrounds (the fill accent is [CtrlColors.Accent] in both). */
    val accentText: Color,
    val background: Color,
    val surface: Color,
    val raised: Color,
    val border: Color,
    val controlBorder: Color,
    val divider: Color,
    val text: Color,
    val muted: Color,
    val disabled: Color,
    val switchTrackOff: Color,
    val switchKnobOff: Color,
    val progressTrack: Color,
    val progressFill: Color,
    val pinEmpty: Color,
    val error: Color,
    val onError: Color,
    val errorContainer: Color,
    val onErrorContainer: Color,
    /** Highlighted (jumped-to) message background. */
    val highlight: Color,
)

/**
 * The "Ctrl / Signal" colours shared by every Ctrl app, in a dark and a light palette that follow the device theme.
 * The accent lives in one place ([Accent]) so it can be changed for the whole app at once. The other colours are
 * read from the current palette ([LocalCtrlColors]), so they must be used from composable code.
 */
object CtrlColors {
    /** ChatCtrl's accent fill (hero cards, primary buttons, the selected tab, switch tracks, PIN dots, your bubbles). */
    val Accent get() = PulseAccent.fill(Color(0xFFA78BFA))
    /** Text and icons on accent fills, in both palettes. */
    val OnAccent = Color(0xFF000000)

    /** The app's own colour: the seed of every tone when wallpaper colours are off or unavailable. */
    private val TonalSeed = Color(0xFFA78BFA)

    /** Ctrl Tonal: the palettes below with their tones from the wallpaper (or [TonalSeed]). */
    val Dark: CtrlPalette get() = BaseDark.withTonal(PulseAccent.tonal(TonalSeed, true))

    val Light: CtrlPalette get() = BaseLight.withTonal(PulseAccent.tonal(TonalSeed, false))

    private val BaseDark get() = CtrlPalette(
        isDark = true,
        accentText = Accent,
        background = Color(0xFF000000),
        surface = Color(0xFF111215),
        raised = Color(0xFF1A1B1F),
        border = Color(0xFF111215),
        controlBorder = Color(0xFF1F2025),
        divider = Color(0xFF1C1D22),
        text = Color(0xFFF4F5F7),
        muted = Color(0xFF8E929B),
        disabled = Color(0xFF7A7E87),
        switchTrackOff = Color(0xFF26272D),
        switchKnobOff = Color(0xFF7A7E87),
        progressTrack = Color(0xFF1F2025),
        progressFill = Color(0xFFF4F5F7),
        pinEmpty = Color(0xFF2E2F35),
        error = Color(0xFFFB7185),
        onError = Color(0xFF000000),
        errorContainer = Color(0xFF3A1719),
        onErrorContainer = Color(0xFFFFD2D2),
        highlight = Color(0xFF2B2240),
    )

    private val BaseLight get() = CtrlPalette(
        isDark = false,
        // #B48CFF is too pale for text on white.
        accentText = PulseAccent.ink(Color(0xFF6D28D9)),
        background = Color(0xFFF3F4F7),
        surface = Color(0xFFFFFFFF),
        raised = Color(0xFFE9EBEF),
        border = Color(0xFFFFFFFF),
        controlBorder = Color(0xFFD9DCE2),
        divider = Color(0xFFECEEF1),
        text = Color(0xFF111216),
        muted = Color(0xFF5E626C),
        disabled = Color(0xFF747882),
        switchTrackOff = Color(0xFFDADDE3),
        switchKnobOff = Color(0xFF747882),
        progressTrack = Color(0xFFE3E6EA),
        progressFill = Color(0xFF111216),
        pinEmpty = Color(0xFFCDD1D8),
        error = Color(0xFFD12B4A),
        onError = Color(0xFFFFFFFF),
        errorContainer = Color(0xFFFBE3E3),
        onErrorContainer = Color(0xFF5C1010),
        highlight = Color(0xFFEDE4FF),
    )

    /** The palette in use (follows the device's dark/light setting). */
    val current: CtrlPalette @Composable @ReadOnlyComposable get() = LocalCtrlColors.current

    val AccentText: Color @Composable @ReadOnlyComposable get() = LocalCtrlColors.current.accentText
    val Background: Color @Composable @ReadOnlyComposable get() = LocalCtrlColors.current.background
    val Surface: Color @Composable @ReadOnlyComposable get() = LocalCtrlColors.current.surface
    val Raised: Color @Composable @ReadOnlyComposable get() = LocalCtrlColors.current.raised
    /** 1 dp borders around cards and bubbles. */
    val Border: Color @Composable @ReadOnlyComposable get() = LocalCtrlColors.current.border
    /** 1 dp borders around controls: buttons, fields, the profile picture, the tab bar. */
    val ControlBorder: Color @Composable @ReadOnlyComposable get() = LocalCtrlColors.current.controlBorder
    val Divider: Color @Composable @ReadOnlyComposable get() = LocalCtrlColors.current.divider
    val Text: Color @Composable @ReadOnlyComposable get() = LocalCtrlColors.current.text
    val Muted: Color @Composable @ReadOnlyComposable get() = LocalCtrlColors.current.muted
    /** Disabled and stopped states. */
    val Disabled: Color @Composable @ReadOnlyComposable get() = LocalCtrlColors.current.disabled
    val SwitchTrackOff: Color @Composable @ReadOnlyComposable get() = LocalCtrlColors.current.switchTrackOff
    val SwitchKnobOff: Color @Composable @ReadOnlyComposable get() = LocalCtrlColors.current.switchKnobOff
    val ProgressTrack: Color @Composable @ReadOnlyComposable get() = LocalCtrlColors.current.progressTrack
    val ProgressFill: Color @Composable @ReadOnlyComposable get() = LocalCtrlColors.current.progressFill
    val PinEmpty: Color @Composable @ReadOnlyComposable get() = LocalCtrlColors.current.pinEmpty
    val Error: Color @Composable @ReadOnlyComposable get() = LocalCtrlColors.current.error
}

/** The current Ctrl palette, provided by [ChatCtrlTheme]. */
val LocalCtrlColors = staticCompositionLocalOf { CtrlColors.Dark }

/** ChatCtrl's accent (kept for older call sites). */
val ElementAccent = CtrlColors.Accent

private fun scheme(p: CtrlPalette) = (if (p.isDark) darkColorScheme() else lightColorScheme()).copy(
    // Material's primary is used for text, icons and outlines (text buttons, radio buttons, progress), so it's the
    // readable accent. Accent fills use CtrlColors.Accent / primaryContainer directly.
    primary = p.accentText,
    onPrimary = if (p.isDark) CtrlColors.OnAccent else Color.White,
    primaryContainer = CtrlColors.Accent,
    onPrimaryContainer = CtrlColors.OnAccent,
    inversePrimary = if (p.isDark) CtrlColors.Light.accentText else CtrlColors.Accent,
    secondary = p.text,
    onSecondary = p.background,
    secondaryContainer = p.raised,
    onSecondaryContainer = p.text,
    tertiary = p.accentText,
    onTertiary = if (p.isDark) CtrlColors.OnAccent else Color.White,
    tertiaryContainer = p.highlight,
    onTertiaryContainer = p.text,
    background = p.background,
    onBackground = p.text,
    surface = p.surface,
    onSurface = p.text,
    surfaceVariant = p.raised,
    onSurfaceVariant = p.muted,
    surfaceTint = Color.Transparent,
    surfaceBright = p.raised,
    surfaceDim = p.background,
    surfaceContainerLowest = p.background,
    surfaceContainerLow = p.surface,
    surfaceContainer = p.surface,
    surfaceContainerHigh = p.raised,
    surfaceContainerHighest = p.switchTrackOff,
    inverseSurface = if (p.isDark) CtrlColors.Light.background else CtrlColors.Dark.raised,
    inverseOnSurface = if (p.isDark) CtrlColors.Light.text else CtrlColors.Dark.text,
    outline = p.border,
    outlineVariant = p.divider,
    scrim = Color(0xCC000000),
    error = p.error,
    onError = p.onError,
    errorContainer = p.errorContainer,
    onErrorContainer = p.onErrorContainer,
)

private val CtrlDarkScheme = scheme(CtrlColors.Dark)
private val CtrlLightScheme = scheme(CtrlColors.Light)

/** The phone's own system font (Roboto, or the manufacturer's): all UI text and headings. */
val SystemSans: FontFamily = FontFamily.Default

/** The phone's own monospace font: only for code-like text (addresses, rules, IDs). No fonts are bundled. */
val JetBrainsMono: FontFamily = FontFamily.Monospace

private fun style(size: Int, line: Int, weight: Int, tracking: Double = 0.0) = TextStyle(
    fontFamily = SystemSans,
    fontSize = size.sp,
    lineHeight = line.sp,
    fontWeight = FontWeight(weight),
    letterSpacing = tracking.em,
)

private val AppTypography = Typography(
    displayLarge = style(56, 56, 700, -0.04),
    displayMedium = style(48, 50, 700, -0.04),
    displaySmall = style(36, 40, 700, -0.035),
    headlineLarge = style(40, 42, 700, -0.035),
    headlineMedium = style(28, 32, 700, -0.025),
    headlineSmall = style(24, 30, 700, -0.02),
    titleLarge = style(18, 24, 600),
    titleMedium = style(16, 22, 600),
    titleSmall = style(14, 20, 600),
    bodyLarge = style(16, 24, 400),
    bodyMedium = style(14, 21, 400),
    bodySmall = style(12, 17, 400),
    labelLarge = style(14, 20, 600),
    labelMedium = style(12, 16, 500),
    labelSmall = style(11, 14, 500),
)

/** Mono and big-number styles that don't fit Material's type scale. */
object CtrlType {
    /** Section labels: JetBrains Mono 11sp, upper case (call .uppercase() on the text), wide tracking. */
    val Label = TextStyle(fontFamily = SystemSans, fontSize = 11.sp, lineHeight = 14.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.em)
    /** The "ChatCtrl" wordmark. */
    val Wordmark = TextStyle(fontFamily = SystemSans, fontSize = 13.sp, lineHeight = 16.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.em)
    /** Small mono readouts: times, server addresses, IDs. */
    val Meta = TextStyle(fontFamily = SystemSans, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Normal)
    /** Trailing mono status in lists. */
    val Status = TextStyle(fontFamily = SystemSans, fontSize = 11.sp, lineHeight = 14.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.em)
    /** Hero / display headline. */
    val Display = TextStyle(fontFamily = SystemSans, fontSize = 56.sp, lineHeight = 54.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.04).em)
    /** Giant numeric readout on hero cards. */
    val Number = TextStyle(fontFamily = SystemSans, fontSize = 64.sp, lineHeight = 56.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.05).em)
    /** Lock screen keys. */
    val Key = TextStyle(fontFamily = SystemSans, fontSize = 26.sp, lineHeight = 30.sp, fontWeight = FontWeight.Medium)
}

/** Corner radii of the Ctrl series. */
object CtrlShapes {
    val Card = RoundedCornerShape(22.dp)
    val Hero = RoundedCornerShape(30.dp)
    val Control = RoundedCornerShape(16.dp)
    val Button = RoundedCornerShape(percent = 50)
    val Cta = RoundedCornerShape(18.dp)
    val Field = RoundedCornerShape(16.dp)
    val Square = RoundedCornerShape(14.dp)
    val Badge = RoundedCornerShape(9.dp)
    val Dot = RoundedCornerShape(percent = 50)
    val Dialog = RoundedCornerShape(30.dp)
    val Bubble = 18.dp
}

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(26.dp),
)

/** Horizontal page margin used everywhere, as in the other Ctrl apps. */
val Gutter = 20.dp

/** Colours behind initials of people without a picture, chosen from the user ID so each person keeps theirs. */
val SenderColors = listOf(
    Color(0xFF4FD1A5), Color(0xFF6AA8FF), Color(0xFFD08CFF), Color(0xFFFF7FA3),
    Color(0xFFFFA45C), Color(0xFF4FD8DB), Color(0xFF8F8BFF), Color(0xFF9BE15D),
)

/** Darker versions of [SenderColors] for names on light backgrounds. */
private val SenderNameColorsLight = listOf(
    Color(0xFF0E8A64), Color(0xFF2F6FC2), Color(0xFF9A3FCF), Color(0xFFC93E68),
    Color(0xFFB45F14), Color(0xFF13878A), Color(0xFF5A55D6), Color(0xFF4E8F1E),
)

private fun senderIndex(userId: String) = (userId.hashCode() and 0x7fffffff) % SenderColors.size

/** Avatar background for [userId] (initials are drawn in #08080A on it, in both themes). */
fun senderColor(userId: String): Color = SenderColors[senderIndex(userId)]

/** Name colour for [userId], readable on the current palette. */
@Composable
@ReadOnlyComposable
fun senderNameColor(userId: String): Color =
    if (LocalCtrlColors.current.isDark) SenderColors[senderIndex(userId)] else SenderNameColorsLight[senderIndex(userId)]

/** True while the dark palette is in use (it follows the device's dark/light setting). */
@Composable
@ReadOnlyComposable
fun isDarkTheme(): Boolean = LocalCtrlColors.current.isDark

/**
 * The Ctrl look, following the device's dark/light setting (no in-app theme choice and no wallpaper colours).
 * [forceDark] keeps a screen dark in both modes (the call screen, which is mostly video).
 */
@Composable
fun ChatCtrlTheme(forceDark: Boolean = false, content: @Composable () -> Unit) {
    val pulseContext = androidx.compose.ui.platform.LocalContext.current
    androidx.compose.runtime.remember(pulseContext.resources.configuration) { PulseAccent.load(pulseContext); 0 }
    val dark = forceDark || isSystemInDarkTheme()
    val palette = if (dark) CtrlColors.Dark else CtrlColors.Light
    CompositionLocalProvider(LocalCtrlColors provides palette) {
        MaterialTheme(colorScheme = if (dark) CtrlDarkScheme else CtrlLightScheme, typography = AppTypography, shapes = AppShapes, content = { NoKeyboardLearning(content) })
    }
}

/** Ctrl Tonal: a palette with its backgrounds, text, accent text and controls taken from [t]. */
private fun CtrlPalette.withTonal(t: Tonal) = copy(
    accentText = t.primary,
    background = t.background,
    surface = t.surface,
    raised = t.raised,
    divider = t.raised,
    text = t.text,
    muted = t.muted,
    switchTrackOff = t.highest,
    progressTrack = t.raised,
    pinEmpty = t.highest,
)

/**
 * Asks the keyboard not to learn from anything typed in the app (EditorInfo's "no personalised learning" flag on
 * every text field): what you type here don't come back later as suggestions in
 * other apps and aren't synced by the keyboard's maker. Words the keyboard already knows are still suggested.
 * It is a request: a keyboard can ignore it.
 */
@OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
@Composable
private fun NoKeyboardLearning(content: @Composable () -> Unit) {
    androidx.compose.ui.platform.InterceptPlatformTextInput(
        interceptor = { request, next ->
            next.startInputMethod(
                androidx.compose.ui.platform.PlatformTextInputMethodRequest { info ->
                    request.createInputConnection(info).also {
                        info.imeOptions = info.imeOptions or android.view.inputmethod.EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING
                    }
                },
            )
        },
        content = content,
    )
}
