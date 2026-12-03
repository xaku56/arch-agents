package dev.archagents.ui.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.archagents.BuildConfig
import dev.archagents.R
import dev.archagents.Runtime
import dev.archagents.linux.JobState
import dev.archagents.ui.JobLog
import dev.archagents.ui.TonalAction
import dev.archagents.ui.card

@Composable
internal fun SetupUpdates(runtime: Runtime) {
    val state by runtime.bootstrap.updates.collectAsState()
    val failed = state as? JobState.Failed
    val working = state as? JobState.Working
    if (failed == null && working == null) return
    Column(
        Modifier.padding(bottom = 10.dp).card(),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                if (working != null) stringResource(R.string.settings_system_updating, stringResource(working.action).lowercase()) else stringResource(R.string.settings_system_update_failed),
                Modifier.weight(1f),
                color = if (failed != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.titleSmall,
            )
            if (failed != null) TonalAction(stringResource(R.string.settings_retry), onClick = runtime::retryUpdates)
        }
        JobLog(state)
    }
}

@Composable
internal fun UpdatesBox(
    runtime: Runtime,
    linux: Boolean,
) {
    val updates = runtime.updates
    val launcher = runtime.launcherUpdates
    // Out here: Play's screen answers after the launcher section may have gone.
    val playScreen = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { launcher.onResult(it.resultCode) }
    if (linux) LaunchedEffect(Unit) { updates.check() }
    LaunchedEffect(Unit) { launcher.check() }
    val pending = updates.pending
    val working = updates.job is JobState.Working
    val linuxPending = linux && !working && !updates.checking && (pending?.count ?: 0) > 0
    val busy = working || updates.checking || launcher.checking
    val launcherShown = launcher.available || launcher.failed
    if (!linux && !launcherShown) return
    val linuxSummary =
        when {
            !linux || linuxPending -> null
            working -> stringResource(R.string.settings_updating)
            updates.checking -> stringResource(R.string.settings_checking)
            pending == null -> stringResource(R.string.settings_not_checked)
            pending.error != null -> stringResource(pending.error)
            else -> stringResource(R.string.settings_up_to_date, ago(pending.checkedAt))
        }
    Column(
        Modifier.padding(bottom = 10.dp).card().animateContentSize(spring(stiffness = Spring.StiffnessMediumLow)),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            val title = if (linux) R.string.settings_system_updates else R.string.settings_launcher_updates
            Column(Modifier.weight(1f).padding(end = 10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(stringResource(title), color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleMedium)
                if (linuxSummary != null) {
                    Text(linuxSummary, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                }
            }
            when {
                busy -> {}
                linuxPending || launcher.available -> {}
                // A composition scope would cancel the check: this branch leaves composition as soon as checking starts.
                else ->
                    TonalAction(stringResource(R.string.settings_check)) {
                        runtime.checkUpdates()
                    }
            }
        }
        if (linux) LinuxUpdatesRows(runtime, linuxPending)
        if (launcherShown && linux) Text(stringResource(R.string.settings_launcher_updates), Modifier.padding(top = 8.dp), color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleMedium)
        if (launcherShown) {
            // Play restarts the launcher, which would cut a running system or widget update off halfway.
            val launcherReady = launcher.available && !busy
            val line = launcher.version?.let { stringResource(R.string.settings_launcher_update_github, BuildConfig.VERSION_NAME, it) } ?: stringResource(R.string.settings_launcher_update_available)
            if (launcher.available) UpdateLines(listOf(line), launcherReady) { launcher.start(playScreen) }
            if (launcher.failed) Text(stringResource(R.string.settings_launcher_update_failed), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun LinuxUpdatesRows(
    runtime: Runtime,
    ready: Boolean,
) {
    val updates = runtime.updates
    val pending = updates.pending
    val job = updates.job
    if (ready && pending != null) {
        val lines = pending.tools.map { "${it.name} ${it.current} → ${it.latest}" } + pending.packages
        UpdateLines(lines, ready = true) { runtime.updateSystem() }
    }
    JobLog(job)
}

@Composable
private fun UpdateLines(
    lines: List<String>,
    ready: Boolean,
    onUpdate: () -> Unit,
) {
    val shown = if (lines.size > MAX_LINES) lines.take(MAX_LINES - 1) + stringResource(R.string.settings_more_lines, lines.size - MAX_LINES + 1) else lines
    val color = if (ready) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).padding(top = 4.dp)) {
            for (line in shown) Text(line, color = color, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (ready) TonalAction(stringResource(R.string.settings_update), onClick = onUpdate)
    }
}

private const val MAX_LINES = 10

@Composable
private fun ago(millis: Long): String {
    val minutes = (System.currentTimeMillis() - millis) / 60_000
    return when {
        minutes < 1 -> stringResource(R.string.settings_just_now)
        minutes < 60 -> stringResource(R.string.settings_minutes_ago, minutes)
        minutes < 48 * 60 -> stringResource(R.string.settings_hours_ago, minutes / 60)
        else -> stringResource(R.string.settings_days_ago, minutes / (24 * 60))
    }
}
