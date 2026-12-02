package dev.omalauncher.ui

import android.os.Build
import androidx.activity.enableEdgeToEdge
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import dev.omalauncher.widgets.render.frost
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import dev.omalauncher.system.AppLanguage
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.omalauncher.R
import dev.omalauncher.theme.ColorSpec
import dev.omalauncher.theme.Style

fun hexColor(hex: String?): Color? {
    val h = hex?.trim()?.removePrefix("#") ?: return null
    val v = h.toLongOrNull(16) ?: return null
    return when (h.length) {
        6 -> Color(0xFF000000 or v)
        8 -> Color(v)
        else -> null
    }
}

private fun contrast(
    a: Color,
    b: Color,
): Float {
    val (light, dark) = listOf(a.luminance(), b.luminance()).sortedDescending()
    return (light + 0.05f) / (dark + 0.05f)
}

@Immutable
class ThemePalette(
    colors: Map<String, String>,
) {
    val named: Map<String, Color> = colors.mapNotNull { (k, v) -> hexColor(v)?.let { k to it } }.toMap()

    private fun color(
        key: String,
        fallback: Long,
    ) = named[key] ?: Color(fallback)

    val isLight = colors["mode"] == "light"
    val background = color("background", 0xFF1A1B26)
    val surface = color("lighter_background", 0xFF24283B)
    val overlay = background.copy(alpha = 0.9f)
    val foreground = color("foreground", 0xFFC0CAF5)
    val muted =
        color("dark_foreground", 0xFF565F89).let { m ->
            // Omarchy's White theme: its dark_foreground is its lighter_background too.
            if (contrast(m, surface) < 1.2f) lerp(foreground, background, 0.5f) else m
        }
    val accent = color("accent", 0xFF7AA2F7)
    val border = color("muted", 0xFF414868)
    val red = color("red", 0xFFF7768E)
    val green = color("green", 0xFF9ECE6A)
    val mono = TextStyle(fontFamily = FontFamily.Monospace, fontSize = TextSize.Body, color = foreground)
}

/** The defaults above match Tokyo Night. */
object Palette {
    private var dynamicActive = false
    private var lastDynamicScheme: ColorScheme? = null

    var omarchy by mutableStateOf(ThemePalette(emptyMap()))
        private set

    var current by mutableStateOf(omarchy)
        private set

    fun apply(theme: Map<String, String>) {
        omarchy = ThemePalette(theme)
        if (!dynamicActive) current = omarchy
    }

    fun applyColorScheme(
        scheme: ColorScheme,
        isLight: Boolean,
    ) {
        if (dynamicActive && lastDynamicScheme == scheme && current.isLight == isLight) return
        dynamicActive = true
        lastDynamicScheme = scheme
        current = themePaletteFromColorScheme(scheme, isLight)
    }

    fun clearDynamic() {
        if (!dynamicActive) return
        dynamicActive = false
        lastDynamicScheme = null
        current = omarchy
    }

    fun restore(palette: ThemePalette) {
        dynamicActive = false
        lastDynamicScheme = null
        omarchy = palette
        current = palette
    }

    fun named(name: String): Color? = current.named[name]

    val isLight get() = current.isLight
    val background get() = current.background
    val surface get() = current.surface
    val overlay get() = current.overlay
    val foreground get() = current.foreground
    val muted get() = current.muted
    val accent get() = current.accent
    val border get() = current.border
    val red get() = current.red
    val green get() = current.green

    val glass get() = background.copy(alpha = LauncherStyle.style[Style.TILE_OPACITY].toFloat())
}

private fun Color.toHex6(): String = "#%06x".format(toArgb() and 0xFFFFFF)

internal fun themePaletteFromColorScheme(
    scheme: ColorScheme,
    isLight: Boolean,
): ThemePalette {
    val bg = scheme.surfaceContainerLowest
    val surf = scheme.surfaceContainerHigh
    val fg = scheme.onSurface
    val muted = scheme.onSurfaceVariant
    val accent = scheme.primary
    val secondary = scheme.secondary
    val tertiary = scheme.tertiary
    val err = scheme.error
    val outline = scheme.outlineVariant
    val yellow = if (isLight) Color(0xFFB36B00) else Color(0xFFE5C07B)
    val cyan = lerp(accent, tertiary, 0.5f)
    val magenta = lerp(accent, err, 0.45f)
    val orange = lerp(err, yellow, 0.5f)
    val map =
        mapOf(
            "mode" to if (isLight) "light" else "dark",
            "background" to bg.toHex6(),
            "lighter_background" to surf.toHex6(),
            "dark_background" to scheme.background.toHex6(),
            "darker_background" to scheme.surfaceDim.toHex6(),
            "foreground" to fg.toHex6(),
            "light_foreground" to fg.toHex6(),
            "bright_foreground" to fg.toHex6(),
            "dark_foreground" to muted.toHex6(),
            "accent" to accent.toHex6(),
            "cursor" to accent.toHex6(),
            "muted" to outline.toHex6(),
            "selection" to scheme.primaryContainer.toHex6(),
            "selection_background" to scheme.primaryContainer.toHex6(),
            "selection_foreground" to scheme.onPrimaryContainer.toHex6(),
            "red" to err.toHex6(),
            "bright_red" to err.toHex6(),
            "green" to tertiary.toHex6(),
            "bright_green" to tertiary.toHex6(),
            "yellow" to yellow.toHex6(),
            "bright_yellow" to yellow.toHex6(),
            "blue" to accent.toHex6(),
            "bright_blue" to accent.toHex6(),
            "magenta" to magenta.toHex6(),
            "bright_magenta" to magenta.toHex6(),
            "purple" to secondary.toHex6(),
            "bright_purple" to secondary.toHex6(),
            "cyan" to cyan.toHex6(),
            "bright_cyan" to cyan.toHex6(),
            "orange" to orange.toHex6(),
            "brown" to yellow.toHex6(),
            "color0" to bg.toHex6(),
            "color1" to err.toHex6(),
            "color2" to tertiary.toHex6(),
            "color3" to yellow.toHex6(),
            "color4" to accent.toHex6(),
            "color5" to magenta.toHex6(),
            "color6" to cyan.toHex6(),
            "color7" to fg.toHex6(),
            "color8" to muted.toHex6(),
            "color9" to err.toHex6(),
            "color10" to tertiary.toHex6(),
            "color11" to yellow.toHex6(),
            "color12" to accent.toHex6(),
            "color13" to magenta.toHex6(),
            "color14" to cyan.toHex6(),
            "color15" to fg.toHex6(),
        )
    return ThemePalette(map)
}

private fun contrastingOn(
    container: Color,
    preferred: Color,
): Color =
    when {
        contrast(container, preferred) >= 4.5f -> preferred
        contrast(container, Color.Black) >= 4.5f -> Color.Black
        else -> Color.White
    }

internal fun omarchyColorScheme(palette: ThemePalette): ColorScheme {
    val base = if (palette.isLight) lightColorScheme() else darkColorScheme()
    val onPrimary = contrastingOn(palette.accent, palette.background)
    val primaryContainer = lerp(palette.surface, palette.accent, if (palette.isLight) 0.22f else 0.28f)
    val secondary = palette.named["cyan"] ?: palette.named["magenta"] ?: lerp(palette.accent, palette.green, 0.4f)
    val secondaryContainer = lerp(palette.surface, secondary, if (palette.isLight) 0.20f else 0.24f)
    val tertiaryContainer = lerp(palette.surface, palette.green, if (palette.isLight) 0.20f else 0.24f)
    val errorContainer = lerp(palette.surface, palette.red, if (palette.isLight) 0.20f else 0.28f)
    val containerLowest = palette.background
    val containerLow = lerp(palette.background, palette.surface, 0.45f)
    val container = lerp(palette.background, palette.surface, 0.72f)
    val containerHigh = palette.surface
    val containerHighest = lerp(palette.surface, palette.foreground, if (palette.isLight) 0.08f else 0.10f)
    return base.copy(
        primary = palette.accent,
        onPrimary = onPrimary,
        primaryContainer = primaryContainer,
        onPrimaryContainer = contrastingOn(primaryContainer, palette.foreground),
        secondary = secondary,
        onSecondary = contrastingOn(secondary, palette.background),
        secondaryContainer = secondaryContainer,
        onSecondaryContainer = contrastingOn(secondaryContainer, palette.foreground),
        tertiary = palette.green,
        onTertiary = contrastingOn(palette.green, palette.background),
        tertiaryContainer = tertiaryContainer,
        onTertiaryContainer = contrastingOn(tertiaryContainer, palette.foreground),
        background = palette.background,
        onBackground = palette.foreground,
        surface = palette.background,
        onSurface = palette.foreground,
        surfaceVariant = containerHigh,
        onSurfaceVariant = if (contrast(palette.muted, containerHigh) >= 3.5f) palette.muted else lerp(palette.foreground, palette.surface, 0.28f),
        surfaceContainerLowest = containerLowest,
        surfaceContainerLow = containerLow,
        surfaceContainer = container,
        surfaceContainerHigh = containerHigh,
        surfaceContainerHighest = containerHighest,
        outline = lerp(palette.border, palette.foreground, 0.25f),
        outlineVariant = palette.border,
        error = palette.red,
        onError = contrastingOn(palette.red, palette.background),
        errorContainer = errorContainer,
        onErrorContainer = contrastingOn(errorContainer, palette.foreground),
    )
}

internal fun expressiveTypography(font: FontFamily?): Typography {
    val base = Typography()
    val family = font ?: FontFamily.Default
    return base.copy(
        displayLarge = base.displayLarge.copy(fontFamily = family, fontWeight = FontWeight.SemiBold),
        displayMedium = base.displayMedium.copy(fontFamily = family, fontWeight = FontWeight.SemiBold),
        displaySmall = base.displaySmall.copy(fontFamily = family, fontWeight = FontWeight.SemiBold),
        headlineLarge = base.headlineLarge.copy(fontFamily = family, fontWeight = FontWeight.SemiBold),
        headlineMedium = base.headlineMedium.copy(fontFamily = family, fontWeight = FontWeight.SemiBold),
        headlineSmall = base.headlineSmall.copy(fontFamily = family, fontWeight = FontWeight.SemiBold),
        titleLarge = base.titleLarge.copy(fontFamily = family, fontWeight = FontWeight.Medium),
        titleMedium = base.titleMedium.copy(fontFamily = family, fontWeight = FontWeight.Medium),
        titleSmall = base.titleSmall.copy(fontFamily = family, fontWeight = FontWeight.Medium),
        bodyLarge = base.bodyLarge.copy(fontFamily = family),
        bodyMedium = base.bodyMedium.copy(fontFamily = family),
        bodySmall = base.bodySmall.copy(fontFamily = family),
        labelLarge = base.labelLarge.copy(fontFamily = family, fontWeight = FontWeight.Medium),
        labelMedium = base.labelMedium.copy(fontFamily = family, fontWeight = FontWeight.Medium),
        labelSmall = base.labelSmall.copy(fontFamily = family, fontWeight = FontWeight.Medium),
    )
}

internal fun usesSystemWallpaper(
    sdkInt: Int,
    dynamicColor: Boolean,
): Boolean = sdkInt >= Build.VERSION_CODES.S && dynamicColor

@Composable
fun LauncherMaterialTheme(content: @Composable () -> Unit) {
    val dynamic = LauncherStyle.usesSystemWallpaper
    val dark = isSystemInDarkTheme()
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val omarchy = Palette.omarchy
    val colors =
        remember(dynamic, dark, configuration, omarchy) {
            if (dynamic && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            } else {
                omarchyColorScheme(omarchy)
            }
        }
    SideEffect {
        if (dynamic && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Palette.applyColorScheme(colors, isLight = !dark)
        } else {
            Palette.clearDynamic()
        }
    }
    val customFont = LauncherStyle.uiFont.takeIf { LauncherStyle.style[Style.FONT] != Style.SYSTEM_FONT }
    val typography = remember(customFont) { expressiveTypography(customFont) }
    MaterialTheme(colorScheme = colors, typography = typography, content = content)
}

object LauncherStyle {
    var style by mutableStateOf(Style())

    var font by mutableStateOf<FontFamily>(FontFamily.Monospace)

    var monoFont by mutableStateOf<FontFamily>(FontFamily.Monospace)

    var uiFont by mutableStateOf<FontFamily>(FontFamily.Default)

    val dynamicColor get() = style[Style.DYNAMIC_COLOR]

    val usesSystemWallpaper get() = usesSystemWallpaper(Build.VERSION.SDK_INT, dynamicColor)

    val monochromeIcons get() = style[Style.MONOCHROME_ICONS]

    val bareAppIcons get() = !style[Style.APP_TILES]

    val recentApps get() = style[Style.RECENT_APPS]

    val emptyPageLeft get() = style[Style.EMPTY_PAGE_LEFT]

    val emptyPageRight get() = style[Style.EMPTY_PAGE_RIGHT]

    val homePage get() = style[Style.HOME_PAGE]

    val forceSinglePage get() = style[Style.FORCE_SINGLE_PAGE]

    /** A foldable's cover screen's window is wider than tall while the phone stands upright. */
    val coverScreen get() = style[Style.COVER_SCREEN]

    val unfoldedLayout get() = style[Style.UNFOLDED_LAYOUT]

    val tileBorder: Color get() = color(style[Style.TILE_BORDER], Palette.border)

    val focusBorder: Color get() = color(style[Style.TILE_BORDER_FOCUSED], Palette.accent)

    val borderWidth: Dp get() = style[Style.TILE_BORDER_WIDTH].toFloat().dp

    val panelBorderWidth: Dp get() = style[Style.SCREEN_BORDER_WIDTH].toFloat().dp

    val focusWidth: Dp get() = maxOf(borderWidth, 2.dp)

    val cornerScale get() = style[Style.CORNER_SCALE].toFloat()

    fun shape(radius: Dp = 16.dp): Shape = cornerScale.let { if (it == 0f) RectangleShape else RoundedCornerShape(radius * it) }

    fun barFill(bar: Style.Bar): Color? {
        if (!style[bar.framed]) return null
        return color(style[bar.background], Palette.background).copy(alpha = style[bar.opacity].toFloat())
    }

    fun barLineWidth(bar: Style.Bar): Dp = style[bar.borderWidth].toFloat().dp

    fun barLine(bar: Style.Bar): Color? =
        when (val spec = style[bar.border]) {
            ColorSpec.NONE -> null
            ColorSpec.THEME -> tileBorder
            else -> color(spec, Palette.border)
        }

    private fun color(
        spec: String,
        theme: Color,
    ): Color =
        when {
            spec == ColorSpec.THEME -> theme
            spec.startsWith("#") -> hexColor(spec) ?: theme
            else -> Palette.named(spec) ?: theme
        }
}

enum class Corners(
    /** What launchers before style.toml saved. */
    val id: String,
    @StringRes val label: Int,
    val scale: Float,
) {
    Edge("edge", R.string.style_corners_edge, 0f),
    Soft("soft", R.string.style_corners_soft, 0.5f),
    Round("round", R.string.style_corners_round, 1f),
    Expressive("expressive", R.string.style_corners_expressive, 1.5f),
    ;

    companion object {
        /** Also takes the enum names ("Round") launchers before versioning saved. */
        fun of(id: String?) = entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: Expressive
    }
}

fun Modifier.frame(
    width: Dp,
    color: Color,
    fill: Color = Color.Transparent,
    radius: Dp = 16.dp,
): Modifier {
    val shape = LauncherStyle.shape(radius)
    // 0.dp is Compose's hairline, which border() still draws.
    return clip(shape).background(fill, shape).then(if (width > 0.dp) Modifier.border(width, color, shape) else Modifier)
}

/** Omarchy's gaps, like Hyprland's gaps_in and gaps_out, from style.toml. */
val HomeGap: Dp get() = LauncherStyle.style[Style.GAPS_IN].toFloat().dp

val EdgeGap: Dp get() = LauncherStyle.style[Style.GAPS_OUT].toFloat().dp

val PanelGap: Dp get() = LauncherStyle.style[Style.SCREEN_GAPS_OUT].toFloat().dp

val ReadingWidth = 640.dp

@Composable
fun Modifier.tile(focused: Boolean = false): Modifier =
    frost(if (LauncherStyle.style[Style.TILE_FROST]) Style.TILE_FROST_DP else 0.0) { 16f * LauncherStyle.cornerScale }.frame(
        if (focused) LauncherStyle.focusWidth else LauncherStyle.borderWidth,
        if (focused) LauncherStyle.focusBorder else LauncherStyle.tileBorder,
        Palette.glass,
    )

/**
 * Where the launcher runs right to left, Compose would write all text right to left, and a file called .config would
 * show as "config.".
 */
val Mono: TextStyle
    get() {
        val palette = Palette.current
        val font = LauncherStyle.font
        val rtl = AppLanguage.rightToLeft
        monoCache?.let { if (it.palette === palette && it.font === font && it.rtl == rtl) return it.style }
        val style = if (rtl) palette.mono.copy(fontFamily = font, textDirection = TextDirection.Content, textAlign = TextAlign.Right) else palette.mono.copy(fontFamily = font)
        return style.also { monoCache = MonoCache(palette, font, rtl, it) }
    }

val MonoLtr: TextStyle get() = if (AppLanguage.rightToLeft) Mono.copy(textDirection = TextDirection.Ltr, textAlign = TextAlign.Left) else Mono

val TextAlignEnd: TextAlign get() = if (AppLanguage.rightToLeft) TextAlign.Left else TextAlign.End

private var monoCache: MonoCache? = null

private class MonoCache(
    val palette: ThemePalette,
    val font: FontFamily,
    val rtl: Boolean,
    val style: TextStyle,
)

object TextSize {
    val Small = 12.sp

    val Body = 14.sp

    val Item = 15.sp

    val Large = 16.sp

    val Title = 18.sp
}

/**
 * The few Nerd Font glyphs omarchy uses that Android lacks: weather (U+E300–E3E3, see
 * weatherIcon()) plus the launcher's own [Glyph]s. A subset of Symbols Nerd Font 3.5.1, made
 * with pyftsubset; Weather Icons by Erik Flowers, SIL OFL 1.1; Material Design Icons, Apache 2.0.
 */
val NerdSymbols = FontFamily(Font(R.font.nerd_symbols))

object Glyph {
    /** nf-md-check 󰄬 */
    const val Check = "\uDB80\uDD2C"

    /** nf-md-close 󰅖 */
    const val Close = "\uDB80\uDD56"

    /** nf-md-chevron_down 󰅀 */
    const val ChevronDown = "\uDB80\uDD40"

    /** nf-md-chevron_right 󰅂 */
    const val ChevronRight = "\uDB80\uDD42"

    /** nf-md-chevron_up 󰅃 */
    const val ChevronUp = "\uDB80\uDD43"
}

fun applySystemBars(
    activity: androidx.activity.ComponentActivity,
    light: Boolean,
) {
    val transparent = android.graphics.Color.TRANSPARENT
    val style =
        if (light) {
            androidx.activity.SystemBarStyle.light(transparent, transparent)
        } else {
            androidx.activity.SystemBarStyle.dark(transparent)
        }
    activity.enableEdgeToEdge(style, style)
}

/** A fold puts the bars back as the window had them at the start: white icons on a theme that had turned light since. */
@Composable
fun SystemBarsEffect(activity: androidx.activity.ComponentActivity) {
    val configuration = LocalConfiguration.current
    LaunchedEffect(Palette.isLight, configuration) { applySystemBars(activity, Palette.isLight) }
}

/** A swipe down from the top edge still brings a hidden status bar back for a moment, and the shade. */
fun showStatusBar(
    activity: android.app.Activity,
    shown: Boolean,
) {
    val bars = androidx.core.view.WindowCompat.getInsetsController(activity.window, activity.window.decorView)
    val status = androidx.core.view.WindowInsetsCompat.Type.statusBars()
    if (shown) {
        bars.show(status)
    } else {
        bars.systemBarsBehavior = androidx.core.view.WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        bars.hide(status)
    }
}
