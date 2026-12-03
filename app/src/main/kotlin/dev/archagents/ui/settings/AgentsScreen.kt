package dev.archagents.ui.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.archagents.R
import dev.archagents.Runtime
import dev.archagents.linux.AGENTS
import dev.archagents.linux.Agent
import dev.archagents.linux.JobState
import dev.archagents.ui.BracketAction
import dev.archagents.ui.GroupedCard
import dev.archagents.ui.Icons
import dev.archagents.ui.widget.canPinAgentWidget
import dev.archagents.ui.widget.requestPinAgentWidget
import dev.archagents.ui.JobLog
import dev.archagents.ui.OverlayPanel
import dev.archagents.ui.ReadingWidth
import dev.archagents.ui.TonalAction
import dev.archagents.ui.app.AgentAvatar
import dev.archagents.ui.SearchField
import dev.archagents.ui.passesKeys
import dev.archagents.ui.takesPassedKeys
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

@OptIn(ExperimentalLayoutApi::class)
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
    var confirmingRemove by remember(installed, state) { mutableStateOf(false) }
    GroupedCard(
        index = index,
        count = count,
        onClick = if (installed && !isDefault) onMakeDefault else null,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AgentAvatar(agent, 38.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f).padding(end = 8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    itemVerticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(agent.name, color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleMedium)
                    if (isDefault) {
                        Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer) {
                            Text(
                                stringResource(R.string.agents_default_badge),
                                Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                }
                Text(
                    stringResource(agent.description),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            when {
                state is JobState.Working ->
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                        Text("${stringResource(state.action)}…", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge)
                    }
                installed -> {
                    val context = LocalContext.current
                    val canPin = remember(context) { canPinAgentWidget(context) }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        TonalAction(stringResource(R.string.agents_open), Modifier.takesPassedKeys(), onClick = onOpen)
                        if (canPin) {
                            IconButton(onClick = { requestPinAgentWidget(context, agent.bin) }, modifier = Modifier.size(36.dp)) {
                                Icon(Icons.Plus, contentDescription = stringResource(R.string.widget_pin_button), modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        IconButton(onClick = { confirmingRemove = !confirmingRemove }, modifier = Modifier.size(36.dp)) {
                            Icon(Icons.Delete, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                else -> TonalAction(stringResource(R.string.agents_install), Modifier.takesPassedKeys().passesKeys(), onClick = onInstall)
            }
        }
        AnimatedVisibility(
            visible = confirmingRemove && installed && state !is JobState.Working,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
        ) {
            Row(
                Modifier.fillMaxWidth().padding(top = 10.dp),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BracketAction(stringResource(R.string.linux_cancel), MaterialTheme.colorScheme.onSurfaceVariant) { confirmingRemove = false }
                Spacer(Modifier.width(6.dp))
                TonalAction(
                    stringResource(R.string.agents_remove),
                    containerColor = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.onErrorContainer,
                    onClick = {
                        confirmingRemove = false
                        onRemove()
                    },
                )
            }
        }
        JobLog(state)
    }
}
