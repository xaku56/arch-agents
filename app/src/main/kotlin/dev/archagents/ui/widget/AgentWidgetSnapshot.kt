package dev.archagents.ui.widget

import android.content.Context
import androidx.compose.ui.graphics.toArgb
import dev.archagents.Runtime
import dev.archagents.linux.LinuxState
import dev.archagents.ui.LauncherStyle
import dev.archagents.ui.Palette
import dev.archagents.voice.VoiceSession
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

enum class WidgetLinuxState {
    NotInstalled,
    Installing,
    Ready,
    Stopped,
}

enum class WidgetHeadlineKind {
    Approval,
    Working,
    Thinking,
    ActiveSession,
    Installing,
    Ready,
    Stopped,
    NotInstalled,
}

data class AgentWidgetItem(
    val bin: String,
    val name: String,
    val isDefault: Boolean,
    val active: Boolean,
)

data class WidgetHeadline(
    val kind: WidgetHeadlineKind,
    val subject: String? = null,
    val count: Int = 0,
)

data class WidgetThemeSpec(
    val useDynamic: Boolean = false,
    val isLight: Boolean = false,
    val backgroundArgb: Int = 0xFF142620.toInt(),
    val surfaceArgb: Int = 0xFF203B31.toInt(),
    val foregroundArgb: Int = 0xFFDFEDE5.toInt(),
    val mutedArgb: Int = 0xFF91AD9F.toInt(),
    val accentArgb: Int = 0xFF8BCBB1.toInt(),
)

enum class WidgetHeaderKind {
    Approval,
    SingleAgentWorking,
    MultiAgentsWorking,
    TerminalActive,
    Installing,
    Ready,
    Stopped,
    NotInstalled,
}

data class WidgetPanelHeader(
    val kind: WidgetHeaderKind,
    val agentName: String? = null,
    val activeAgentCount: Int = 0,
)

data class AgentWidgetSnapshot(
    val linuxState: WidgetLinuxState,
    val voicePhase: VoiceSession.Phase = VoiceSession.Phase.Off,
    val voiceAgentBin: String? = null,
    val voiceAgentName: String? = null,
    val openSessionCount: Int = 0,
    val hasOpenTerminal: Boolean = false,
    val singleOpenAgentName: String? = null,
    val openAgentBins: Set<String> = emptySet(),
    val installedAgents: List<AgentWidgetItem> = emptyList(),
    val theme: WidgetThemeSpec = WidgetThemeSpec(),
)

sealed interface WidgetTapDecision {
    data object OpenVoice : WidgetTapDecision

    data object OpenSetup : WidgetTapDecision

    data object OpenHub : WidgetTapDecision

    data class FocusExisting(
        val action: String,
        val agentBin: String?,
    ) : WidgetTapDecision

    data class AutoBootAndLaunch(
        val action: String,
        val agentBin: String?,
    ) : WidgetTapDecision
}

fun resolvePanelHeader(snapshot: AgentWidgetSnapshot): WidgetPanelHeader {
    val activeAgents = snapshot.installedAgents.filter { it.active || it.bin in snapshot.openAgentBins }
    val activeCount = maxOf(snapshot.openAgentBins.size, activeAgents.size)
    return when {
        snapshot.voicePhase == VoiceSession.Phase.Approval ->
            WidgetPanelHeader(WidgetHeaderKind.Approval, agentName = snapshot.voiceAgentName)
        activeCount >= 2 ->
            WidgetPanelHeader(WidgetHeaderKind.MultiAgentsWorking, activeAgentCount = activeCount)
        snapshot.voicePhase in setOf(VoiceSession.Phase.Working, VoiceSession.Phase.Thinking, VoiceSession.Phase.Starting) ->
            WidgetPanelHeader(WidgetHeaderKind.SingleAgentWorking, agentName = snapshot.voiceAgentName)
        activeCount == 1 ->
            WidgetPanelHeader(
                WidgetHeaderKind.SingleAgentWorking,
                agentName = snapshot.singleOpenAgentName ?: activeAgents.firstOrNull()?.name,
                activeAgentCount = 1,
            )
        snapshot.openSessionCount > 0 ->
            WidgetPanelHeader(WidgetHeaderKind.TerminalActive)
        snapshot.linuxState == WidgetLinuxState.Installing ->
            WidgetPanelHeader(WidgetHeaderKind.Installing)
        snapshot.linuxState == WidgetLinuxState.Ready ->
            WidgetPanelHeader(WidgetHeaderKind.Ready)
        snapshot.linuxState == WidgetLinuxState.Stopped ->
            WidgetPanelHeader(WidgetHeaderKind.Stopped)
        else ->
            WidgetPanelHeader(WidgetHeaderKind.NotInstalled)
    }
}

fun resolveStatusHeadline(snapshot: AgentWidgetSnapshot): WidgetHeadline {
    val voiceName = snapshot.voiceAgentName
    return when {
        snapshot.voicePhase == VoiceSession.Phase.Approval ->
            WidgetHeadline(WidgetHeadlineKind.Approval, subject = voiceName)
        snapshot.voicePhase == VoiceSession.Phase.Working ->
            WidgetHeadline(WidgetHeadlineKind.Working, subject = voiceName)
        snapshot.voicePhase == VoiceSession.Phase.Thinking || snapshot.voicePhase == VoiceSession.Phase.Starting ->
            WidgetHeadline(WidgetHeadlineKind.Thinking, subject = voiceName)
        snapshot.openSessionCount > 0 ->
            WidgetHeadline(
                WidgetHeadlineKind.ActiveSession,
                subject = if (snapshot.openSessionCount == 1) snapshot.singleOpenAgentName else null,
                count = snapshot.openSessionCount,
            )
        snapshot.linuxState == WidgetLinuxState.Installing ->
            WidgetHeadline(WidgetHeadlineKind.Installing)
        snapshot.linuxState == WidgetLinuxState.Ready ->
            WidgetHeadline(WidgetHeadlineKind.Ready)
        snapshot.linuxState == WidgetLinuxState.Stopped ->
            WidgetHeadline(WidgetHeadlineKind.Stopped)
        else ->
            WidgetHeadline(WidgetHeadlineKind.NotInstalled)
    }
}

fun decideWidgetTapAction(
    action: String,
    agentBin: String?,
    snapshot: AgentWidgetSnapshot,
): WidgetTapDecision {
    if (action == WidgetActions.HUB) return WidgetTapDecision.OpenHub
    if (snapshot.linuxState == WidgetLinuxState.NotInstalled) return WidgetTapDecision.OpenSetup
    if (action == WidgetActions.VOICE) {
        return if (snapshot.linuxState == WidgetLinuxState.Ready) {
            WidgetTapDecision.OpenVoice
        } else {
            WidgetTapDecision.AutoBootAndLaunch(action, null)
        }
    }
    if (action == WidgetActions.AGENT && agentBin != null && agentBin in snapshot.openAgentBins) {
        return WidgetTapDecision.FocusExisting(action, agentBin)
    }
    if (action == WidgetActions.TERMINAL && snapshot.hasOpenTerminal) {
        return WidgetTapDecision.FocusExisting(action, null)
    }
    return WidgetTapDecision.AutoBootAndLaunch(action, agentBin)
}

object WidgetActions {
    const val AGENT = "agent"
    const val AGENTS = "agents"
    const val TERMINAL = "terminal"
    const val VOICE = "voice"
    const val HUB = "hub"
}

fun buildLiveWidgetSnapshot(runtime: Runtime): AgentWidgetSnapshot {
    val bootState = runtime.bootstrap.state.value
    val linuxState =
        when {
            !runtime.bootstrap.wanted || bootState == LinuxState.NotInstalled || bootState == LinuxState.Removing ->
                WidgetLinuxState.NotInstalled
            bootState is LinuxState.Installing ->
                WidgetLinuxState.Installing
            runtime.linuxStopped ->
                WidgetLinuxState.Stopped
            bootState == LinuxState.Installed && runtime.linuxRunning ->
                WidgetLinuxState.Ready
            bootState == LinuxState.Installed ->
                WidgetLinuxState.Stopped
            else ->
                WidgetLinuxState.Stopped
        }
    val voiceInfo = runtime.voiceStateOrNull()
    val voicePhase = voiceInfo?.first ?: VoiceSession.Phase.Off
    val voiceAgent = voiceInfo?.second
    val activeBins = runtime.activeAgentBins().toMutableSet()
    if (voicePhase in setOf(VoiceSession.Phase.Working, VoiceSession.Phase.Thinking, VoiceSession.Phase.Approval, VoiceSession.Phase.Starting)) {
        voiceAgent?.bin?.let(activeBins::add)
    }
    val defaultBin = runtime.agents.default?.bin
    val installed =
        runtime.agents.installed
            .sortedByDescending { it.bin == defaultBin }
            .map { agent ->
                AgentWidgetItem(
                    bin = agent.bin,
                    name = agent.name,
                    isDefault = agent.bin == defaultBin,
                    active = agent.bin in activeBins,
                )
            }
    val palette = Palette.current
    val theme =
        WidgetThemeSpec(
            useDynamic = LauncherStyle.usesSystemWallpaper,
            isLight = palette.isLight,
            backgroundArgb = palette.background.toArgb(),
            surfaceArgb = palette.surface.toArgb(),
            foregroundArgb = palette.foreground.toArgb(),
            mutedArgb = palette.muted.toArgb(),
            accentArgb = palette.accent.toArgb(),
        )
    return AgentWidgetSnapshot(
        linuxState = linuxState,
        voicePhase = voicePhase,
        voiceAgentBin = voiceAgent?.bin,
        voiceAgentName = voiceAgent?.name,
        openSessionCount = runtime.openSessionCount(),
        hasOpenTerminal = runtime.hasOpenTerminal(),
        singleOpenAgentName = runtime.singleOpenAgentName(),
        openAgentBins = activeBins,
        installedAgents = installed,
        theme = theme,
    )
}

object WidgetSnapshotCodec {
    fun encode(snapshot: AgentWidgetSnapshot): String {
        val agents = JSONArray()
        for (item in snapshot.installedAgents) {
            agents.put(
                JSONObject()
                    .put("bin", item.bin)
                    .put("name", item.name)
                    .put("default", item.isDefault),
            )
        }
        val persistedState =
            when (snapshot.linuxState) {
                WidgetLinuxState.NotInstalled -> WidgetLinuxState.NotInstalled.name
                WidgetLinuxState.Installing -> WidgetLinuxState.Installing.name
                WidgetLinuxState.Ready, WidgetLinuxState.Stopped -> WidgetLinuxState.Stopped.name
            }
        val themeObj =
            JSONObject()
                .put("dynamic", snapshot.theme.useDynamic)
                .put("light", snapshot.theme.isLight)
                .put("bg", snapshot.theme.backgroundArgb)
                .put("surface", snapshot.theme.surfaceArgb)
                .put("fg", snapshot.theme.foregroundArgb)
                .put("muted", snapshot.theme.mutedArgb)
                .put("accent", snapshot.theme.accentArgb)
        return JSONObject()
            .put("linuxState", persistedState)
            .put("agents", agents)
            .put("theme", themeObj)
            .toString()
    }

    fun decodeCold(raw: String?): AgentWidgetSnapshot {
        if (raw.isNullOrBlank()) return AgentWidgetSnapshot(WidgetLinuxState.NotInstalled)
        return runCatching {
            val obj = JSONObject(raw)
            val state =
                runCatching { WidgetLinuxState.valueOf(obj.optString("linuxState", WidgetLinuxState.NotInstalled.name)) }
                    .getOrDefault(WidgetLinuxState.NotInstalled)
            val arr = obj.optJSONArray("agents") ?: JSONArray()
            val list =
                (0 until arr.length()).mapNotNull { idx ->
                    val a = arr.optJSONObject(idx) ?: return@mapNotNull null
                    val bin = a.optString("bin").takeIf { it.isNotBlank() } ?: return@mapNotNull null
                    val name = a.optString("name").ifBlank { bin }
                    AgentWidgetItem(
                        bin = bin,
                        name = name,
                        isDefault = a.optBoolean("default", false),
                        active = false,
                    )
                }
            val defaults = WidgetThemeSpec()
            val t = obj.optJSONObject("theme")
            val theme =
                if (t != null) {
                    WidgetThemeSpec(
                        useDynamic = t.optBoolean("dynamic", defaults.useDynamic),
                        isLight = t.optBoolean("light", defaults.isLight),
                        backgroundArgb = t.optInt("bg", defaults.backgroundArgb),
                        surfaceArgb = t.optInt("surface", defaults.surfaceArgb),
                        foregroundArgb = t.optInt("fg", defaults.foregroundArgb),
                        mutedArgb = t.optInt("muted", defaults.mutedArgb),
                        accentArgb = t.optInt("accent", defaults.accentArgb),
                    )
                } else {
                    defaults
                }
            AgentWidgetSnapshot(
                linuxState = if (state == WidgetLinuxState.Ready) WidgetLinuxState.Stopped else state,
                voicePhase = VoiceSession.Phase.Off,
                openSessionCount = 0,
                openAgentBins = emptySet(),
                installedAgents = list,
                theme = theme,
            )
        }.getOrElse { AgentWidgetSnapshot(WidgetLinuxState.NotInstalled) }
    }
}

object WidgetSnapshotBus {
    private val state = MutableStateFlow<AgentWidgetSnapshot?>(null)

    fun publish(snapshot: AgentWidgetSnapshot) {
        state.value = snapshot
    }

    fun flow(context: Context): StateFlow<AgentWidgetSnapshot?> {
        if (state.value == null) {
            state.value = loadWidgetSnapshot(context)
        }
        return state.asStateFlow()
    }
}

object WidgetSnapshotStore {
    private const val PREFS = "archagents_widget_snapshot"
    private const val KEY_JSON = "snapshot_json"

    fun save(
        context: Context,
        snapshot: AgentWidgetSnapshot,
    ) {
        context
            .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_JSON, WidgetSnapshotCodec.encode(snapshot))
            .apply()
    }

    fun loadCold(context: Context): AgentWidgetSnapshot {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_JSON, null)
        return WidgetSnapshotCodec.decodeCold(raw)
    }
}
