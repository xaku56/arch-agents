package dev.omalauncher.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.omalauncher.R
import dev.omalauncher.Runtime
import dev.omalauncher.linux.AGENTS
import dev.omalauncher.linux.Agent
import dev.omalauncher.linux.JobState
import dev.omalauncher.ui.ActionsRow
import dev.omalauncher.ui.BracketAction
import dev.omalauncher.ui.GroupedCard
import dev.omalauncher.ui.JobLog
import dev.omalauncher.ui.OverlayPanel
import dev.omalauncher.ui.ReadingWidth
import dev.omalauncher.ui.TonalAction
import dev.omalauncher.ui.app.AgentAvatar
import dev.omalauncher.ui.home.SearchField
import dev.omalauncher.ui.passesKeys
import dev.omalauncher.ui.takesPassedKeys
import kotlinx.coroutines.launch

@Composable
fun AgentsScreen(
    runtime: Runtime,
    onDismiss: () -> Unit,
    onOpen: (Agent) -> Unit,
) {
    OverlayPanel(stringResource(R.string.agents_title), onDismiss, contentWidth = ReadingWidth) {
        AgentsListContent(runtime, onOpen = onOpen)
    }
}

@Composable
internal fun AgentsListContent(
    runtime: Runtime,
    onOpen: (Agent) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(bottom = 16.dp),
) {
    val store = runtime.agents
    val scope = rememberCoroutineScope()
    var query by remember { mutableStateOf("") }
    val filtered =
        remember(query, store.installed) {
            val q = query.trim().lowercase()
            if (q.isEmpty()) AGENTS else AGENTS.filter { q in it.name.lowercase() || q in it.bin.lowercase() }
        }
    Column(modifier) {
        SearchField(query, onChange = { query = it }, onGo = {}, placeholder = stringResource(R.string.agents_search))
        Text(
            stringResource(R.string.agents_intro),
            Modifier.padding(top = 10.dp, bottom = 12.dp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodySmall,
        )
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(2.dp),
            contentPadding = contentPadding,
        ) {
            itemsIndexed(filtered, key = { _, it -> it.bin }) { index, agent ->
                val installed = agent in store.installed
                AgentRow(
                    agent = agent,
                    index = index,
                    count = filtered.size,
                    installed = installed,
                    isDefault = installed && store.default?.bin == agent.bin,
                    state = store.states[agent.bin] ?: JobState.Idle,
                    onInstall = { scope.launch { store.install(agent) } },
                    onRemove = { scope.launch { store.remove(agent) } },
                    onMakeDefault = { store.choose(agent) },
                    onOpen = { onOpen(agent) },
                )
            }
        }
    }
}

@Composable
private fun AgentRow(
    agent: Agent,
    index: Int,
    count: Int,
    installed: Boolean,
    isDefault: Boolean,
    state: JobState,
    onInstall: () -> Unit,
    onRemove: () -> Unit,
    onMakeDefault: () -> Unit,
    onOpen: () -> Unit,
) {
    GroupedCard(
        index = index,
        count = count,
        onClick = if (installed && !isDefault) onMakeDefault else null,
    ) {
        ActionsRow(
            actions = {
                when {
                    state is JobState.Working -> Text("${stringResource(state.action)}…", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge)
                    installed -> {
                        TonalAction(stringResource(R.string.agents_open), Modifier.takesPassedKeys(), onClick = onOpen)
                        BracketAction(stringResource(R.string.agents_remove), MaterialTheme.colorScheme.error, Modifier.passesKeys(), onRemove)
                    }
                    else -> TonalAction(stringResource(R.string.agents_install), Modifier.takesPassedKeys().passesKeys(), onClick = onInstall)
                }
            },
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AgentAvatar(agent, 38.dp)
                Spacer(Modifier.width(12.dp))
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(agent.name, color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleMedium)
                        if (isDefault) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer,
                            ) {
                                Text(
                                    stringResource(R.string.agents_default_badge),
                                    Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    style = MaterialTheme.typography.labelSmall,
                                )
                            }
                        }
                    }
                    Text(stringResource(agent.description), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        JobLog(state)
    }
}
