package dev.archagents.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CustomPaletteTest {
    @Test
    fun parsesValidHexAndRejectsInvalid() {
        assertEquals(0xFF7AA2F7.toInt(), parsePaletteHex("#7AA2F7"))
        assertEquals(0xFF1A1B26.toInt(), parsePaletteHex("1a1b26"))
        assertNull(parsePaletteHex("not-hex"))
        assertNull(parsePaletteHex("#12345"))
    }

    @Test
    fun derivesLightAndDarkCustomThemeModes() {
        val dark = buildCustomThemeColors("#1a1b26", "#24283b", "#c0caf5", "#7aa2f7")
        assertEquals("dark", dark["mode"])
        assertEquals("#7aa2f7", dark["accent"])
        assertFalse(isLightHex("#1a1b26"))

        val light = buildCustomThemeColors("#f5f7fa", "#ffffff", "#1c2128", "#2563eb")
        assertEquals("light", light["mode"])
        assertTrue(isLightHex("#f5f7fa"))

        val autoLight = buildCustomThemeColors("#ffffff", "#1e2029", "#e2e5f0", "#7aa2f7")
        assertEquals("light", autoLight["mode"])
        assertFalse(isLightHex(autoLight.getValue("foreground")))
        assertTrue(isLightHex(autoLight.getValue("lighter_background")))
    }

    @Test
    fun resolvesAllFootTemplateTokens() {
        val tpl =
            """
            [colors-dark]
            background={{ background_strip }}
            foreground={{ foreground_strip }}
            cursor={{ background_strip }} {{ bright_foreground_strip }}
            selection-background={{ selection_background_strip }}
            selection-foreground={{ selection_foreground_strip }}
            regular0={{ background_strip }}
            regular1={{ red_strip }}
            regular2={{ green_strip }}
            regular3={{ yellow_strip }}
            regular4={{ blue_strip }}
            regular5={{ purple_strip }}
            regular6={{ cyan_strip }}
            regular7={{ foreground_strip }}
            bright0={{ muted_strip }}
            bright1={{ bright_red_strip }}
            bright2={{ bright_green_strip }}
            bright3={{ bright_yellow_strip }}
            bright4={{ bright_blue_strip }}
            bright5={{ bright_magenta_strip }}
            bright6={{ bright_cyan_strip }}
            bright7={{ bright_foreground_strip }}
            """.trimIndent()

        val colors = buildCustomThemeColors("#1a1b26", "#24283b", "#c0caf5", "#7aa2f7")
        val rendered = Templates.render(tpl, colors)
        assertFalse("unexpanded placeholder in:\n$rendered", rendered.contains("{{"))
        assertFalse("unexpanded placeholder in:\n$rendered", rendered.contains("}}"))
        assertTrue(rendered.contains("regular5=bb9af7"))
        assertTrue(rendered.contains("bright7=c0caf5"))
        assertEquals("dark", colors["theme_type"])
        assertTrue(parsePaletteHex(colors.getValue("orange")) != null)
        assertTrue(parsePaletteHex(colors.getValue("brown")) != null)
        for (i in 0..15) {
            assertTrue("missing color$i", parsePaletteHex(colors.getValue("color$i")) != null)
        }
    }
}
