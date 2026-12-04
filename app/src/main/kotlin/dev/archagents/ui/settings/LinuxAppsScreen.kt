package dev.archagents.ui.settings

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.archagents.R
import dev.archagents.Runtime
import dev.archagents.linux.LinuxApp
import dev.archagents.ui.GroupedCard
import dev.archagents.ui.Icons
import dev.archagents.ui.SearchField
import dev.archagents.ui.TonalAction
import dev.archagents.ui.card
import kotlinx.coroutines.launch

internal fun filterLinuxApps(
    apps: List<LinuxApp>,
    query: String,
): List<LinuxApp> {
    val q = query.trim()
    if (q.isEmpty()) return apps
    return apps.filter { it.name.contains(q, ignoreCase = true) || it.id.contains(q, ignoreCase = true) }
}

@Composable
internal fun LinuxAppsListContent(
    runtime: Runtime,
    modifier: Modifier = Modifier,
) {
    val catalog = runtime.linuxApps
    val scope = rememberCoroutineScope()
    var query by remember { mutableStateOf("") }
    var refreshing by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        if (runtime.linuxRunning) catalog.refresh()
    }

    val shown by remember { derivedStateOf { filterLinuxApps(catalog.apps, query) } }

    Column(modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.weight(1f)) {
                SearchField(
                    query = query,
                    onChange = { query = it },
                    onGo = { shown.firstOrNull()?.let(runtime::launch) },
                    placeholder = stringResource(R.string.linux_apps_search_hint),
                )
            }
            IconButton(
                enabled = !refreshing,
                onClick = {
                    refreshing = true
                    scope.launch {
                        try {
                            runtime.refreshApps()
                        } finally {
                            refreshing = false
                        }
                    }
                },
            ) {
                Icon(Icons.Refresh, contentDescription = stringResource(R.string.linux_apps_refresh), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        if (shown.isEmpty()) {
            Column(Modifier.card(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    stringResource(if (query.isBlank()) R.string.linux_apps_empty_title else R.string.linux_apps_no_match),
                    color = MaterialTheme.colorScheme.onSurface,
                    style = MaterialTheme.typography.titleMedium,
                )
                if (query.isBlank()) {
                    Text(
                        stringResource(R.string.linux_apps_empty_body),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        } else {
            LazyColumn(
                Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                itemsIndexed(shown, key = { _, app -> app.id }) { index, app ->
                    val icon = catalog.icons[app.id]
                    GroupedCard(index = index, count = shown.size, onClick = { runtime.launch(app) }) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (icon != null) {
                                    Image(icon, contentDescription = null, modifier = Modifier.size(28.dp))
                                } else {
                                    Icon(
                                        if (app.terminal) Icons.Terminal else Icons.Layers,
                                        contentDescription = null,
                                        modifier = Modifier.size(20.dp),
                                        tint = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f).padding(end = 8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(app.name, color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(app.id, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            TonalAction(stringResource(R.string.agents_open)) { runtime.launch(app) }
                        }
                    }
                }
            }
        }
    }
}
