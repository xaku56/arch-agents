package dev.archagents.ui.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.lifecycle.lifecycleScope
import dev.archagents.App
import dev.archagents.R
import dev.archagents.linux.AGENTS
import dev.archagents.system.AppLanguage
import dev.archagents.ui.GroupedCard
import dev.archagents.ui.Icons
import dev.archagents.ui.LauncherDirection
import dev.archagents.ui.LauncherMaterialTheme
import dev.archagents.ui.Palette
import dev.archagents.ui.app.AgentAvatar
import dev.archagents.ui.applySystemBars
import kotlinx.coroutines.launch

class AgentWidgetConfigActivity : ComponentActivity() {
    private var appWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(newBase)
        AppLanguage.applyTo(this)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setResult(RESULT_CANCELED)
        appWidgetId = intent?.extras?.getInt(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID) ?: AppWidgetManager.INVALID_APPWIDGET_ID
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }
        val app = application as? App
        val installed =
            if (app != null) {
                app.runtime.start()
                app.runtime.agents.installed.ifEmpty {
                    val cold = WidgetSnapshotStore.loadCold(this).installedAgents.map { it.bin }.toSet()
                    AGENTS.filter { it.bin in cold }
                }
            } else {
                emptyList()
            }
        applySystemBars(this, Palette.isLight)
        setContent {
            LauncherMaterialTheme {
                LauncherDirection {
                    WidgetConfigScreen(
                        installed = installed,
                        onPick = ::confirmTarget,
                    )
                }
            }
        }
    }

    private fun confirmTarget(target: String) {
        lifecycleScope.launch {
            runCatching {
                val glanceId = GlanceAppWidgetManager(this@AgentWidgetConfigActivity).getGlanceIdBy(appWidgetId)
                updateAppWidgetState(this@AgentWidgetConfigActivity, glanceId) { prefs ->
                    prefs[AgentShortcutWidget.KEY_TARGET] = target
                }
                AgentShortcutWidget().update(this@AgentWidgetConfigActivity, glanceId)
            }
            setResult(RESULT_OK, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId))
            finish()
        }
    }
}

@Composable
private fun WidgetConfigScreen(
    installed: List<dev.archagents.linux.Agent>,
    onPick: (String) -> Unit,
) {
    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            stringResource(R.string.widget_config_title),
            color = MaterialTheme.colorScheme.onSurface,
            style = MaterialTheme.typography.headlineSmall,
        )
        Text(
            stringResource(R.string.widget_config_tools),
            color = MaterialTheme.colorScheme.primary,
            style = MaterialTheme.typography.titleSmall,
        )
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            GroupedCard(0, 2, onClick = { onPick(WidgetActions.TERMINAL) }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Terminal, contentDescription = null, modifier = Modifier.size(24.dp), tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(12.dp))
                    Text(stringResource(R.string.widget_terminal_button), color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleMedium)
                }
            }
            GroupedCard(1, 2, onClick = { onPick(WidgetActions.VOICE) }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Agent, contentDescription = null, modifier = Modifier.size(24.dp), tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(12.dp))
                    Text(stringResource(R.string.widget_voice_button), color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleMedium)
                }
            }
        }
        val list = installed.ifEmpty { AGENTS }
        Text(
            stringResource(R.string.widget_config_agents),
            color = MaterialTheme.colorScheme.primary,
            style = MaterialTheme.typography.titleSmall,
        )
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            list.forEachIndexed { index, agent ->
                GroupedCard(index, list.size, onClick = { onPick(agent.bin) }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AgentAvatar(agent, 36.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(agent.name, color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleMedium)
                            Text(stringResource(agent.description), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall, maxLines = 2)
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
    }
}
