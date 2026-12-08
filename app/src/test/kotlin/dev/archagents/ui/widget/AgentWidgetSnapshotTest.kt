package dev.archagents.ui.widget

import dev.archagents.voice.VoiceSession
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AgentWidgetSnapshotTest {
    @Test
    fun headlinePrioritizesApprovalThenWorkingThenSessionsThenLinuxState() {
        val approval =
            resolveStatusHeadline(
                AgentWidgetSnapshot(
                    linuxState = WidgetLinuxState.Ready,
                    voicePhase = VoiceSession.Phase.Approval,
                    voiceAgentName = "Claude",
                    openSessionCount = 2,
                ),
            )
        assertEquals(WidgetHeadlineKind.Approval, approval.kind)
        assertEquals("Claude", approval.subject)

        val working =
            resolveStatusHeadline(
                AgentWidgetSnapshot(
                    linuxState = WidgetLinuxState.Ready,
                    voicePhase = VoiceSession.Phase.Working,
                    voiceAgentName = "Codex",
                    openSessionCount = 1,
                ),
            )
        assertEquals(WidgetHeadlineKind.Working, working.kind)
        assertEquals("Codex", working.subject)

        val singleSession =
            resolveStatusHeadline(
                AgentWidgetSnapshot(
                    linuxState = WidgetLinuxState.Ready,
                    voicePhase = VoiceSession.Phase.Off,
                    openSessionCount = 1,
                    singleOpenAgentName = "Antigravity",
                    openAgentBins = setOf("agy"),
                ),
            )
        assertEquals(WidgetHeadlineKind.ActiveSession, singleSession.kind)
        assertEquals("Antigravity", singleSession.subject)
        assertEquals(1, singleSession.count)

        val multiSession =
            resolveStatusHeadline(
                AgentWidgetSnapshot(
                    linuxState = WidgetLinuxState.Ready,
                    openSessionCount = 3,
                    openAgentBins = setOf("claude", "codex"),
                ),
            )
        assertEquals(WidgetHeadlineKind.ActiveSession, multiSession.kind)
        assertEquals(null, multiSession.subject)
        assertEquals(3, multiSession.count)

        assertEquals(WidgetHeadlineKind.Stopped, resolveStatusHeadline(AgentWidgetSnapshot(WidgetLinuxState.Stopped)).kind)
        assertEquals(WidgetHeadlineKind.NotInstalled, resolveStatusHeadline(AgentWidgetSnapshot(WidgetLinuxState.NotInstalled)).kind)
    }

    @Test
    fun coldCodecPreservesInstalledAgentsAndClearsTransientSessions() {
        val live =
            AgentWidgetSnapshot(
                linuxState = WidgetLinuxState.Ready,
                voicePhase = VoiceSession.Phase.Working,
                voiceAgentBin = "claude",
                voiceAgentName = "Claude",
                openSessionCount = 2,
                openAgentBins = setOf("claude", "codex"),
                installedAgents =
                    listOf(
                        AgentWidgetItem("claude", "Claude", isDefault = true, active = true),
                        AgentWidgetItem("codex", "Codex", isDefault = false, active = true),
                    ),
            )
        val decoded = WidgetSnapshotCodec.decodeCold(WidgetSnapshotCodec.encode(live))
        assertEquals(WidgetLinuxState.Stopped, decoded.linuxState)
        assertEquals(VoiceSession.Phase.Off, decoded.voicePhase)
        assertEquals(0, decoded.openSessionCount)
        assertTrue(decoded.openAgentBins.isEmpty())
        assertEquals(2, decoded.installedAgents.size)
        assertEquals("claude", decoded.installedAgents[0].bin)
        assertTrue(decoded.installedAgents[0].isDefault)
        assertFalse(decoded.installedAgents[0].active)
    }

    @Test
    fun tapDecisionFocusesActiveAgentAndAutoBootsWhenStopped() {
        val activeSnap =
            AgentWidgetSnapshot(
                linuxState = WidgetLinuxState.Ready,
                openSessionCount = 1,
                openAgentBins = setOf("claude"),
            )
        assertEquals(
            WidgetTapDecision.FocusExisting(WidgetActions.AGENT, "claude"),
            decideWidgetTapAction(WidgetActions.AGENT, "claude", activeSnap),
        )
        assertEquals(
            WidgetTapDecision.AutoBootAndLaunch(WidgetActions.AGENT, "codex"),
            decideWidgetTapAction(WidgetActions.AGENT, "codex", activeSnap),
        )
        assertEquals(
            WidgetTapDecision.OpenVoice,
            decideWidgetTapAction(WidgetActions.VOICE, null, activeSnap),
        )

        val stoppedSnap = AgentWidgetSnapshot(linuxState = WidgetLinuxState.Stopped)
        assertEquals(
            WidgetTapDecision.AutoBootAndLaunch(WidgetActions.AGENT, "claude"),
            decideWidgetTapAction(WidgetActions.AGENT, "claude", stoppedSnap),
        )
        assertEquals(
            WidgetTapDecision.AutoBootAndLaunch(WidgetActions.VOICE, null),
            decideWidgetTapAction(WidgetActions.VOICE, null, stoppedSnap),
        )

        val notInstalledSnap = AgentWidgetSnapshot(linuxState = WidgetLinuxState.NotInstalled)
        assertEquals(
            WidgetTapDecision.OpenSetup,
            decideWidgetTapAction(WidgetActions.TERMINAL, null, notInstalledSnap),
        )

        val twoSameAgentSessions =
            AgentWidgetSnapshot(
                linuxState = WidgetLinuxState.Ready,
                openSessionCount = 2,
                hasOpenTerminal = false,
                openAgentBins = setOf("claude"),
            )
        assertEquals(
            WidgetTapDecision.AutoBootAndLaunch(WidgetActions.TERMINAL, null),
            decideWidgetTapAction(WidgetActions.TERMINAL, null, twoSameAgentSessions),
        )

        val plainTerminalOpen = twoSameAgentSessions.copy(hasOpenTerminal = true)
        assertEquals(
            WidgetTapDecision.FocusExisting(WidgetActions.TERMINAL, null),
            decideWidgetTapAction(WidgetActions.TERMINAL, null, plainTerminalOpen),
        )
    }

    @Test
    fun panelHeaderPrioritizesApprovalThenMultiAgentsThenSingleAgentThenTerminal() {
        val approvalOverMulti =
            resolvePanelHeader(
                AgentWidgetSnapshot(
                    linuxState = WidgetLinuxState.Ready,
                    voicePhase = VoiceSession.Phase.Approval,
                    voiceAgentBin = "codex",
                    voiceAgentName = "Codex",
                    openSessionCount = 2,
                    openAgentBins = setOf("claude", "codex"),
                ),
            )
        assertEquals(WidgetHeaderKind.Approval, approvalOverMulti.kind)
        assertEquals("Codex", approvalOverMulti.agentName)

        val multi =
            resolvePanelHeader(
                AgentWidgetSnapshot(
                    linuxState = WidgetLinuxState.Ready,
                    openSessionCount = 2,
                    openAgentBins = setOf("claude", "codex"),
                ),
            )
        assertEquals(WidgetHeaderKind.MultiAgentsWorking, multi.kind)
        assertEquals(2, multi.activeAgentCount)

        val single =
            resolvePanelHeader(
                AgentWidgetSnapshot(
                    linuxState = WidgetLinuxState.Ready,
                    openSessionCount = 1,
                    singleOpenAgentName = "Claude Code",
                    openAgentBins = setOf("claude"),
                ),
            )
        assertEquals(WidgetHeaderKind.SingleAgentWorking, single.kind)
        assertEquals("Claude Code", single.agentName)

        val terminalOnly =
            resolvePanelHeader(
                AgentWidgetSnapshot(
                    linuxState = WidgetLinuxState.Ready,
                    openSessionCount = 1,
                    hasOpenTerminal = true,
                ),
            )
        assertEquals(WidgetHeaderKind.TerminalActive, terminalOnly.kind)
        assertEquals(WidgetHeaderKind.Ready, resolvePanelHeader(AgentWidgetSnapshot(WidgetLinuxState.Ready)).kind)
        assertEquals(WidgetHeaderKind.Stopped, resolvePanelHeader(AgentWidgetSnapshot(WidgetLinuxState.Stopped)).kind)
    }

    @Test
    fun coldCodecPreservesThemeSpecAndDefaultsForLegacySnapshots() {
        val customTheme =
            WidgetThemeSpec(
                useDynamic = true,
                isLight = true,
                backgroundArgb = 0xFFF1F6F3.toInt(),
                surfaceArgb = 0xFFE2ECE6.toInt(),
                foregroundArgb = 0xFF13221C.toInt(),
                mutedArgb = 0xFF4C6459.toInt(),
                accentArgb = 0xFF1B8A56.toInt(),
            )
        val encoded = WidgetSnapshotCodec.encode(AgentWidgetSnapshot(WidgetLinuxState.Ready, theme = customTheme))
        val decoded = WidgetSnapshotCodec.decodeCold(encoded)
        assertEquals(customTheme, decoded.theme)

        val legacy = WidgetSnapshotCodec.decodeCold("""{"linuxState":"Stopped","agents":[]}""")
        assertEquals(WidgetThemeSpec(), legacy.theme)
    }
}
