package dev.omalauncher.ui.settings

import android.content.Intent
import android.provider.Settings
import androidx.annotation.StringRes
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import dev.omalauncher.system.AppLanguage
import dev.omalauncher.BuildConfig
import dev.omalauncher.net.LocalNetwork
import dev.omalauncher.R
import dev.omalauncher.Runtime
import dev.omalauncher.linux.JobState
import dev.omalauncher.linux.LinuxState
import dev.omalauncher.ui.BelowAnchorEnd
import dev.omalauncher.ui.BracketAction
import dev.omalauncher.ui.ChoicePopup
import dev.omalauncher.ui.GroupedCard
import dev.omalauncher.ui.Icons
import dev.omalauncher.ui.JobLog
import dev.omalauncher.ui.LauncherStyle
import dev.omalauncher.ui.OverlayPanel
import dev.omalauncher.ui.ReadingWidth
import dev.omalauncher.ui.TonalAction
import dev.omalauncher.ui.card
import dev.omalauncher.ui.home.AnnouncementDialog
import dev.omalauncher.ui.home.gestureLabel
import dev.omalauncher.ui.passesKeys
import dev.omalauncher.ui.rememberAskPermission

@Composable
fun SettingsScreen(
    runtime: Runtime,
    onDismiss: () -> Unit,
    onStyle: () -> Unit,
    onPages: () -> Unit,
    onAgents: () -> Unit,
    onPackages: () -> Unit,
    onLinux: () -> Unit,
    onLicenses: () -> Unit,
    onGestures: () -> Unit,
    onPermissions: () -> Unit,
    onComputers: () -> Unit,
) {
    val context = LocalContext.current
    val linux by runtime.bootstrap.state.collectAsState()
    val installed = linux == LinuxState.Installed && !runtime.linuxStopped
    var localNetworkMissing by remember { mutableStateOf(LocalNetwork.missing(context)) }
    // Once Android won't show its dialog any more, the switch is in the app's own settings.
    val askLocalNetwork = rememberAskPermission(LocalNetwork.PERMISSION) { localNetworkMissing = !it }
    LifecycleResumeEffect(Unit) {
        localNetworkMissing = LocalNetwork.missing(context)
        onPauseOrDispose {}
    }
    LaunchedEffect(Unit) { runtime.announcements.check() }
    AnnouncementDialog(runtime)
    OverlayPanel(stringResource(R.string.settings_title), onDismiss, contentWidth = ReadingWidth) {
        val linuxStatus =
            when (val l = linux) {
                LinuxState.Installed -> stringResource(if (runtime.linuxStopped) R.string.settings_linux_stopped else R.string.settings_linux_installed)
                is LinuxState.Installing ->
                    l.progress?.let { stringResource(R.string.settings_linux_installing_percent, (it * 100).toInt(), stringResource(l.stage.label)) }
                        ?: stringResource(R.string.settings_linux_installing, stringResource(l.stage.label))
                is LinuxState.Failed -> stringResource(R.string.settings_linux_failed)
                LinuxState.Removing -> stringResource(R.string.settings_linux_removing)
                LinuxState.Checking -> stringResource(R.string.settings_checking)
                LinuxState.NotInstalled -> stringResource(R.string.settings_linux_not_installed)
            }
        val needsLinux = stringResource(R.string.settings_needs_linux)
        val styleSubtitle =
            if (LauncherStyle.usesSystemWallpaper) {
                stringResource(R.string.style_dynamic_color_name)
            } else {
                runtime.themes.current?.title ?: stringResource(R.string.settings_style_subtitle)
            }
        val rows =
            listOfNotNull(
                SettingsRow(R.string.settings_style, styleSubtitle, onStyle),
                languageRow(),
                SettingsRow(R.string.settings_linux, linuxStatus, onLinux),
                if (installed) {
                    SettingsRow(
                        R.string.settings_agents,
                        runtime.agents.default?.let { stringResource(R.string.settings_agents_default, it.name) } ?: stringResource(R.string.settings_agents_install),
                        onAgents,
                    )
                } else {
                    SettingsRow(R.string.settings_agents, needsLinux, onLinux)
                },
                SettingsRow(R.string.settings_packages, if (installed) stringResource(R.string.settings_packages_subtitle) else needsLinux, if (installed) onPackages else onLinux),
                SettingsRow(R.string.link_computers_title, linkedComputersStatus(runtime), onComputers),
                if (localNetworkMissing) {
                    SettingsRow(R.string.settings_local_network, stringResource(R.string.settings_local_network_subtitle)) {
                        askLocalNetwork()
                    }
                } else {
                    null
                },
                SettingsRow(R.string.settings_permissions, stringResource(R.string.settings_permissions_subtitle), onPermissions),
                SettingsRow(R.string.settings_android, stringResource(R.string.settings_android_subtitle)) {
                    context.startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                },
                SettingsRow(R.string.settings_licenses, stringResource(R.string.settings_licenses_subtitle), onLicenses),
            )
        Column(Modifier.verticalScroll(rememberScrollState())) {
            UpdatesBox(runtime, installed)
            if (installed) SetupUpdates(runtime)
            SettingsRows(rows)
        }
    }
}

private class SettingsRow(
    @StringRes val title: Int,
    val subtitle: String,
    val onClick: () -> Unit,
) {
    var menu: (@Composable (close: () -> Unit) -> Unit)? = null
}

@Composable
private fun languageRow(): SettingsRow {
    val context = LocalContext.current
    val picked by AppLanguage.language.collectAsState()
    val phone = stringResource(R.string.settings_language_phone)
    val label = { tag: String? -> tag?.let(AppLanguage::name) ?: phone }
    return SettingsRow(R.string.settings_language, label(picked)) {}.apply {
        menu = { close -> ChoicePopup(listOf(null) + AppLanguage.supported, picked, BelowAnchorEnd, onDismiss = close, onPick = { AppLanguage.pick(context, it) }, label = label) }
    }
}

@Composable
private fun SettingsRows(rows: List<SettingsRow>) {
    val next = remember { FocusRequester() }
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        rows.forEachIndexed { index, row ->
            key(row.title) {
                var open by remember { mutableStateOf(false) }
                GroupedCard(
                    index = index,
                    count = rows.size,
                    modifier =
                        when (row.title) {
                            R.string.settings_local_network -> Modifier.passesKeys(next)
                            R.string.settings_android -> Modifier.focusRequester(next)
                            else -> Modifier
                        },
                    onClick = { if (row.menu != null) open = !open else row.onClick() },
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(stringResource(row.title), color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleMedium)
                            Text(row.subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                        }
                        Box {
                            Icon(
                                if (row.menu == null) Icons.ChevronRight else if (open) Icons.Chevron else Icons.ChevronDown,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            if (open) row.menu?.invoke { open = false }
                        }
                    }
                }
            }
        }
    }
}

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
