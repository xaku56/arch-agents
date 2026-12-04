package dev.archagents.ui.widget

import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import dev.archagents.voice.VoiceSession
import org.junit.Assert.assertEquals
import org.junit.Test

class WidgetResponsiveLayoutTest {
    @Test
    fun selectsExpectedLayoutModeAndHandlesMissingAgent() {
        assertEquals(PanelLayoutTier.Compact, panelTierFor(DpSize(120.dp, 48.dp)))
        assertEquals(PanelLayoutTier.Compact, panelTierFor(DpSize(180.dp, 120.dp)))
        assertEquals(PanelLayoutTier.Medium, panelTierFor(DpSize(260.dp, 48.dp)))
        assertEquals(PanelLayoutTier.Expanded, panelTierFor(DpSize(260.dp, 120.dp)))

        assertEquals(ShortcutLayoutTier.IconOnly, shortcutTierFor(DpSize(48.dp, 48.dp)))
        assertEquals(ShortcutLayoutTier.Tile, shortcutTierFor(DpSize(80.dp, 80.dp)))
        assertEquals(ShortcutLayoutTier.WideCard, shortcutTierFor(DpSize(160.dp, 80.dp)))

        assertEquals(SHORTCUT_DEFAULT, resolveShortcutTarget(configuredId = "removed-agent", installedIds = listOf("claude", "codex")))
        assertEquals("claude", resolveShortcutTarget(configuredId = "claude", installedIds = listOf("claude", "codex")))
        assertEquals(WidgetActions.TERMINAL, resolveShortcutTarget(configuredId = WidgetActions.TERMINAL, installedIds = emptyList()))
        assertEquals(WidgetActions.VOICE, resolveShortcutTarget(configuredId = WidgetActions.VOICE, installedIds = emptyList()))
    }

    @Test
    fun resolvesPerAgentShortcutStatusAcrossVoiceAndSessions() {
        val workingVoice =
            AgentWidgetSnapshot(
                linuxState = WidgetLinuxState.Ready,
                voicePhase = VoiceSession.Phase.Working,
                voiceAgentBin = "claude",
                openAgentBins = setOf("codex"),
            )
        assertEquals(ShortcutStatus.Working, resolveShortcutStatus("claude", "claude", workingVoice))
        assertEquals(ShortcutStatus.Open, resolveShortcutStatus("codex", "codex", workingVoice))
        assertEquals(ShortcutStatus.Ready, resolveShortcutStatus("agy", "agy", workingVoice))
        assertEquals(ShortcutStatus.Working, resolveShortcutStatus(WidgetActions.VOICE, null, workingVoice))
        assertEquals(ShortcutStatus.Ready, resolveShortcutStatus(WidgetActions.TERMINAL, null, workingVoice))

        val approvalVoice = workingVoice.copy(voicePhase = VoiceSession.Phase.Approval)
        assertEquals(ShortcutStatus.Approval, resolveShortcutStatus("claude", "claude", approvalVoice))

        val stopped = AgentWidgetSnapshot(linuxState = WidgetLinuxState.Stopped)
        assertEquals(ShortcutStatus.Stopped, resolveShortcutStatus("claude", "claude", stopped))

        val setup = AgentWidgetSnapshot(linuxState = WidgetLinuxState.NotInstalled)
        assertEquals(ShortcutStatus.Setup, resolveShortcutStatus("claude", "claude", setup))
    }
}
