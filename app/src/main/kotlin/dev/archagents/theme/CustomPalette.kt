package dev.archagents.theme

private val HEX6 = Regex("^#?[0-9a-fA-F]{6}$")

fun parsePaletteHex(input: String): Int? {
    val trimmed = input.trim()
    if (!HEX6.matches(trimmed)) return null
    val raw = trimmed.removePrefix("#")
    val rgb = raw.toLongOrNull(16) ?: return null
    return (0xFF000000L or rgb).toInt()
}

fun normalizePaletteHex(
    input: String,
    fallback: String,
): String {
    val trimmed = input.trim()
    if (!HEX6.matches(trimmed)) return fallback
    return "#" + trimmed.removePrefix("#").lowercase()
}

fun isLightHex(hex: String): Boolean {
    val argb = parsePaletteHex(hex) ?: return false
    val r = ((argb shr 16) and 0xFF) / 255.0
    val g = ((argb shr 8) and 0xFF) / 255.0
    val b = (argb and 0xFF) / 255.0
    val luma = 0.2126 * r + 0.7152 * g + 0.0722 * b
    return luma > 0.55
}

fun buildCustomThemeColors(
    bg: String,
    surface: String,
    fg: String,
    accent: String,
): Map<String, String> {
    val b = normalizePaletteHex(bg, "#1a1b26")
    val rawSurface = normalizePaletteHex(surface, "#24283b")
    val rawFg = normalizePaletteHex(fg, "#c0caf5")
    val a = normalizePaletteHex(accent, "#7aa2f7")
    val light = isLightHex(b)
    val s = if (isLightHex(rawSurface) != light) (if (light) "#ffffff" else "#1e2029") else rawSurface
    val f = if (isLightHex(rawFg) == light) (if (light) "#181c24" else "#e2e5f0") else rawFg
    return ThemeColors.resolve(
        mapOf(
            "mode" to if (light) "light" else "dark",
            "background" to b,
            "lighter_background" to s,
            "foreground" to f,
            "dark_foreground" to if (light) "#5a6270" else "#8a93b2",
            "accent" to a,
            "muted" to if (light) "#c7cdd9" else "#414868",
            "cursor" to a,
            "red" to if (light) "#c62828" else "#f7768e",
            "orange" to if (light) "#d97706" else "#ff9e64",
            "green" to if (light) "#2e7d32" else "#9ece6a",
            "yellow" to if (light) "#b26a00" else "#e0af68",
            "blue" to a,
            "magenta" to if (light) "#7b1fa2" else "#bb9af7",
            "cyan" to if (light) "#00838f" else "#7dcfff",
            "color8" to if (light) "#6b7280" else "#565f89",
        ),
    )
}
