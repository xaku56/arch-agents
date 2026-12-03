package dev.omalauncher.ui.settings

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.omalauncher.R
import dev.omalauncher.Runtime
import dev.omalauncher.linux.JobState
import dev.omalauncher.linux.Package
import dev.omalauncher.ui.BracketAction
import dev.omalauncher.ui.GroupedCard
import dev.omalauncher.ui.JobLog
import dev.omalauncher.ui.OverlayPanel
import dev.omalauncher.ui.ReadingWidth
import dev.omalauncher.ui.TonalAction
import dev.omalauncher.ui.home.SearchField
import dev.omalauncher.ui.passesKeys
import dev.omalauncher.ui.takesPassedKeys
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun PackagesScreen(
    runtime: Runtime,
    onDismiss: () -> Unit,
) {
    OverlayPanel(stringResource(R.string.packages_title), onDismiss, contentWidth = ReadingWidth) {
        PackagesListContent(runtime)
    }
}

@Composable
internal fun PackagesListContent(
    runtime: Runtime,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(bottom = 16.dp),
) {
    val pacman = runtime.pacman
    val scope = rememberCoroutineScope()
    var query by remember { mutableStateOf("") }
    val revision = pacman.revision.intValue
    val loaded by produceState<Pair<String, List<Package>>?>(null, query, revision) {
        val q = query.trim()
        if (q.isNotEmpty()) delay(350)
        value = q to (if (q.isEmpty()) pacman.installed() else pacman.search(q))
    }
    val searching = loaded?.first != query.trim()

    fun act(block: suspend () -> Boolean) {
        scope.launch { if (block()) runtime.refreshApps() }
    }

    Column(modifier) {
        SearchField(query, onChange = { query = it }, onGo = {}, placeholder = stringResource(R.string.packages_search))
        Text(
            stringResource(R.string.packages_intro),
            Modifier.padding(vertical = 8.dp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodySmall,
        )
        val list = loaded?.second.orEmpty()
        val status =
            when {
                searching -> stringResource(if (query.isBlank()) R.string.packages_loading else R.string.packages_searching)
                query.isBlank() -> stringResource(R.string.packages_installed, list.size)
                list.isEmpty() -> stringResource(R.string.packages_none)
                else -> pluralStringResource(R.plurals.packages_results, list.size, list.size)
            }
        Text(status, Modifier.padding(bottom = 8.dp), color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge)
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(2.dp),
            contentPadding = contentPadding,
        ) {
            // pacman lists a package in two repos (one the user added) twice.
            itemsIndexed(list, key = { _, it -> "${it.repo}/${it.name}" }) { index, pkg ->
                PackageRow(
                    pkg = pkg,
                    index = index,
                    count = list.size,
                    core = pkg.name in pacman.core,
                    state = pacman.states[pkg.name] ?: JobState.Idle,
                    onInstall = { act { pacman.install(pkg) } },
                    onRemove = { act { pacman.remove(pkg.name) } },
                )
            }
        }
    }
}

@Composable
private fun PackageRow(
    pkg: Package,
    index: Int,
    count: Int,
    core: Boolean,
    state: JobState,
    onInstall: () -> Unit,
    onRemove: () -> Unit,
) {
    var confirming by remember(pkg.name, pkg.installed) { mutableStateOf(false) }
    GroupedCard(index = index, count = count, padding = 14.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f).padding(end = 8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(pkg.name, color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.padding(start = 8.dp))
                    Text(
                        listOfNotNull(pkg.repo, pkg.version).joinToString(" "),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                    )
                }
                if (pkg.description.isNotEmpty()) {
                    Text(pkg.description, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall, maxLines = 2)
                }
            }
            val confirm = remember { FocusRequester() }
            var lastAction by remember { mutableStateOf(0) }
            if (state is JobState.Working) lastAction = state.action
            val actionPhase =
                when {
                    state is JobState.Working -> 0
                    pkg.installed && core -> 1
                    pkg.installed && confirming -> 2
                    pkg.installed -> 3
                    else -> 4
                }
            AnimatedContent(
                targetState = actionPhase,
                transitionSpec = { (fadeIn() + scaleIn(initialScale = 0.9f)).togetherWith(fadeOut() + scaleOut(targetScale = 0.9f)) },
                label = "packageAction",
            ) { phase ->
                when (phase) {
                    0 -> if (lastAction != 0) Text(stringResource(R.string.linux_job_working, stringResource(lastAction)), color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge)
                    1 ->
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerHighest,
                        ) {
                            Text(
                                stringResource(R.string.packages_required),
                                Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                style = MaterialTheme.typography.labelMedium,
                            )
                        }
                    2 -> TonalAction(
                        stringResource(R.string.packages_confirm),
                        Modifier.focusRequester(confirm).passesKeys(),
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer,
                        onClick = onRemove,
                    )
                    3 -> BracketAction(stringResource(R.string.packages_remove), MaterialTheme.colorScheme.error, Modifier.takesPassedKeys().passesKeys(confirm)) { confirming = true }
                    else -> TonalAction(stringResource(R.string.packages_install), Modifier.takesPassedKeys().passesKeys(), onClick = onInstall)
                }
            }
        }
        JobLog(state)
    }
}
