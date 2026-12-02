package dev.omalauncher.ui

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import dev.omalauncher.theme.Style
import dev.omalauncher.widgets.render.resolveBaseWidgetFont
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeMaterialTest {
    @Test fun dynamicColorRestoresOmarchyPalette() {
        val omarchy = mapOf("background" to "#112233", "accent" to "#445566", "foreground" to "#ddeeff")
        Palette.apply(omarchy)
        assertEquals(Color(0xFF112233), Palette.background)
        assertEquals(Color(0xFF445566), Palette.accent)

        val dynamic = darkColorScheme(primary = Color(0xFFAA11BB), surfaceContainerLowest = Color(0xFF101014))
        Palette.applyColorScheme(dynamic, isLight = false)
        assertEquals(Color(0xFFAA11BB), Palette.accent)
        assertEquals(Color(0xFF101014), Palette.background)

        Palette.clearDynamic()
        assertEquals(Color(0xFF112233), Palette.background)
        assertEquals(Color(0xFF445566), Palette.accent)
    }

    @Test fun usesSystemWallpaperRequiresApi31() {
        assertFalse(usesSystemWallpaper(sdkInt = 30, dynamicColor = true))
        assertTrue(usesSystemWallpaper(sdkInt = 31, dynamicColor = true))
        assertFalse(usesSystemWallpaper(sdkInt = 31, dynamicColor = false))
    }

    @Test fun freshInstallKeepsExpressiveDefaults() {
        val style = Style()
        assertEquals(1.5, style[Style.CORNER_SCALE], 0.0)
        assertEquals(0.0, style[Style.TILE_BORDER_WIDTH], 0.0)
        assertEquals(0.0, style[Style.SCREEN_BORDER_WIDTH], 0.0)
        assertEquals(0.0, style[Style.SCREEN_GAPS_OUT], 0.0)
        assertTrue(style[Style.DYNAMIC_COLOR])
        assertEquals(Corners.Expressive, Corners.of(null))
    }

    @Test fun widgetFontSplitsUiAndMono() {
        LauncherStyle.uiFont = FontFamily.Default
        LauncherStyle.monoFont = FontFamily.Monospace
        assertEquals(FontFamily.Default, resolveBaseWidgetFont(null))
        assertEquals(FontFamily.Monospace, resolveBaseWidgetFont("mono"))
        assertEquals(FontFamily.SansSerif, resolveBaseWidgetFont("sans"))
    }

    @Test fun omarchyColorSchemeProvidesDistinctTonalContainers() {
        val dark = omarchyColorScheme(ThemePalette(emptyMap()))
        assertNotEquals(dark.surfaceContainerLowest, dark.surfaceContainerHigh)
        assertNotEquals(dark.primary, dark.onPrimary)

        val light = omarchyColorScheme(ThemePalette(mapOf("mode" to "light", "background" to "#ffffff", "lighter_background" to "#f0f0f0", "foreground" to "#111111", "accent" to "#2255cc")))
        assertNotEquals(light.surfaceContainerLowest, light.surfaceContainerHighest)
        assertNotEquals(light.primary, light.onPrimary)

        val lightPalette = themePaletteFromColorScheme(lightColorScheme(), isLight = true)
        assertTrue(lightPalette.isLight)
    }
}
