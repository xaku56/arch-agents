package dev.archagents.ui.widget

import android.content.Context
import android.util.Log
import androidx.compose.runtime.snapshotFlow
import androidx.glance.appwidget.updateAll
import dev.archagents.Runtime
import dev.archagents.ui.LauncherStyle
import dev.archagents.ui.Palette
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

class WidgetUpdater(
    private val context: Context,
    private val runtime: Runtime,
    private val scope: CoroutineScope,
) {
    private var watchJob: Job? = null

    fun start() {
        if (watchJob != null) return
        watchJob =
            scope.launch {
                val uiState =
                    snapshotFlow {
                        runtime.terminalWindows.openVersion
                        runtime.wm.appWindows.size
                        runtime.agents.installed.size
                        runtime.agents.default?.bin
                        runtime.linuxRunning
                        runtime.linuxStopped
                        runtime.voiceStateOrNull()
                        Palette.current
                        LauncherStyle.usesSystemWallpaper
                        buildLiveWidgetSnapshot(runtime)
                    }
                combine(uiState, runtime.bootstrap.state) { _, _ ->
                    buildLiveWidgetSnapshot(runtime)
                }
                    .distinctUntilChanged()
                    .collectLatest { snapshot ->
                        delay(150L)
                        push(snapshot)
                    }
            }
    }

    private suspend fun push(snapshot: AgentWidgetSnapshot) {
        runCatching {
            WidgetSnapshotBus.publish(snapshot)
            WidgetSnapshotStore.save(context, snapshot)
            AgentsStatusWidget().updateAll(context)
            AgentShortcutWidget().updateAll(context)
        }.onFailure { e ->
            Log.w(TAG, "widget update failed", e)
        }
    }

    private companion object {
        const val TAG = "WidgetUpdater"
    }
}
