package dev.archagents.ui.widget

import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Test

class WidgetResponsiveLayoutTest {
    @Test
    fun selectsExpectedLayoutModeAndHandlesMissingAgent() {
        assertEquals(PanelLayoutTier.Compact, panelTierFor(DpSize(120.dp, 48.dp)))
        assertEquals(PanelLayoutTier.Compact, panelTierFor(DpSize(180.dp, 120.dp)))
        assertEquals(PanelLayoutTier.Medium, panelTierFor(DpSize(260.dp, 48.dp)))
        assertEquals(PanelLayoutTier.Expanded, panelTierFor(DpSize(260.dp, 120.dp)))

        assertEquals(SHORTCUT_DEFAULT, resolveShortcutTarget(configuredId = "removed-agent", installedIds = listOf("claude", "codex")))
        assertEquals("claude", resolveShortcutTarget(configuredId = "claude", installedIds = listOf("claude", "codex")))
        assertEquals(WidgetActions.TERMINAL, resolveShortcutTarget(configuredId = WidgetActions.TERMINAL, installedIds = emptyList()))
        assertEquals(WidgetActions.VOICE, resolveShortcutTarget(configuredId = WidgetActions.VOICE, installedIds = emptyList()))
    }
}
