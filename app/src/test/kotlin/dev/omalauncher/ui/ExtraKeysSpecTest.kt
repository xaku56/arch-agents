package dev.omalauncher.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExtraKeysSpecTest {
    @Test
    fun twoRowsMatchStandardTerminalLayout() {
        assertEquals(2, ExtraKeyRows.rows.size)
        assertEquals(listOf("esc", "/", "-", "home", "up", "end", "pgup"), ExtraKeyRows.rows[0].take(7).map { it.id })
        assertTrue(ExtraKeyRows.rows[1].any { it.latch == "ctrl" } && ExtraKeyRows.rows[1].any { it.latch == "alt" })
    }
}
