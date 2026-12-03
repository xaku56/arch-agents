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
}
