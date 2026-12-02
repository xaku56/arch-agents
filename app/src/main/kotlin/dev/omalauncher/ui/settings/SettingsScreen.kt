package dev.omalauncher.ui.settings

import android.app.role.RoleManager
import android.content.Intent
import android.provider.Settings
import androidx.annotation.StringRes
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.text.BasicText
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
import dev.omalauncher.widgets.Market
import dev.omalauncher.widgets.WidgetEngine
import dev.omalauncher.widgets.market.CatalogEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import dev.omalauncher.ui.BelowAnchorEnd
import dev.omalauncher.ui.BracketAction
import dev.omalauncher.ui.ChoicePopup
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
    val roles = remember { context.getSystemService(RoleManager::class.java) }
    val homeRoleMissing = { roles.isRoleAvailable(RoleManager.ROLE_HOME) && !roles.isRoleHeld(RoleManager.ROLE_HOME) }
    var notHome by remember { mutableStateOf(homeRoleMissing()) }
    LifecycleResumeEffect(Unit) {
        notHome = homeRoleMissing()
        localNetworkMissing = LocalNetwork.missing(context)
        onPauseOrDispose {}
    }
    val askHome =
        rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
            notHome = homeRoleMissing()
            // Android stops asking after earlier refusals: the choice is then in its home app settings.
            if (notHome) context.startActivity(Intent(Settings.ACTION_HOME_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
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
                SettingsRow(R.string.settings_pages, pluralStringResource(R.plurals.settings_pages_subtitle, runtime.widgets.pages.size, runtime.widgets.pages.size), onPages),
                SettingsRow(
                    R.string.settings_gestures,
                    stringResource(R.string.settings_gestures_subtitle, runtime.gestureLabel(runtime.gestures.swipeUp), runtime.gestureLabel(runtime.gestures.swipeDown)),
                    onGestures,
                ),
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
                if (notHome) {
                    SettingsRow(R.string.settings_home_app, stringResource(R.string.settings_home_app_subtitle)) {
                        askHome.launch(roles.createRequestRoleIntent(RoleManager.ROLE_HOME))
                    }
                } else {
                    null
                },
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
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        for (row in rows) {
            key(row.title) {
                var open by remember { mutableStateOf(false) }
                Row(
                    when (row.title) {
                        R.string.settings_home_app, R.string.settings_local_network -> Modifier.passesKeys(next)
                        R.string.settings_android -> Modifier.focusRequester(next)
                        else -> Modifier
                    }.card(onClick = { if (row.menu != null) open = !open else row.onClick() }),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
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

@Composable
private fun SetupUpdates(runtime: Runtime) {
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
private fun UpdatesBox(
    runtime: Runtime,
    linux: Boolean,
) {
    val updates = runtime.updates
    val engine = runtime.widgets
    val markets = engine.markets
    val launcher = runtime.launcherUpdates
    // Out here: Play's screen answers after the launcher section may have gone.
    val playScreen = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { launcher.onResult(it.resultCode) }
    if (linux) LaunchedEffect(Unit) { updates.check() }
    LaunchedEffect(Unit) { launcher.check() }
    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) { markets.forEach { it.load() } }
        markets.forEach { it.refreshIfStale() }
    }
    val linuxPending = linux && (updates.pending?.count ?: 0) > 0
    val pending = markets.flatMap { m -> m.updates.map { m to it } }
    val (held, ready) = pending.partition { (m, e) -> m.edited(e) }
    val busy = updates.job is JobState.Working || updates.checking || engine.updating || markets.any { it.loading } || launcher.checking
    val widgets = pending.isNotEmpty() || engine.updating || engine.updateError != null
    val launcherShown = launcher.available || launcher.failed
    if (!linux && !widgets && !launcherShown) return
    Column(
        Modifier.padding(bottom = 8.dp).card(),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            val title =
                when {
                    linux -> R.string.settings_system_updates
                    widgets -> R.string.settings_widget_updates
                    else -> R.string.settings_launcher_updates
                }
            Text(stringResource(title), Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleMedium)
            when {
                busy -> {}
                linuxPending && ready.isNotEmpty() ->
                    TonalAction(stringResource(R.string.settings_update_all)) {
                        runtime.updateSystem()
                        engine.updateAll()
                    }
                linuxPending || ready.isNotEmpty() || launcher.available -> {}
                // A composition scope would cancel the check: this branch leaves composition as soon as checking starts.
                else ->
                    BracketAction(stringResource(R.string.settings_check), MaterialTheme.colorScheme.primary) {
                        runtime.checkUpdates()
                        engine.checkUpdates()
                    }
            }
        }
        if (linux) LinuxUpdatesRows(runtime)
        if (linux && widgets) Text(stringResource(R.string.settings_widget_updates), Modifier.padding(top = 8.dp), color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleMedium)
        if (widgets) WidgetUpdatesRows(engine, markets, ready, held)
        if (launcherShown && (linux || widgets)) Text(stringResource(R.string.settings_launcher_updates), Modifier.padding(top = 8.dp), color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleMedium)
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
private fun LinuxUpdatesRows(runtime: Runtime) {
    val updates = runtime.updates
    val pending = updates.pending
    val job = updates.job
    val working = job is JobState.Working
    val lines =
        when {
            working -> listOf(stringResource(R.string.settings_updating))
            updates.checking -> listOf(stringResource(R.string.settings_checking))
            pending == null -> listOf(stringResource(R.string.settings_not_checked))
            pending.error != null -> listOf(stringResource(pending.error))
            pending.count == 0 -> listOf(stringResource(R.string.settings_up_to_date, ago(pending.checkedAt)))
            else -> pending.tools.map { "${it.name} ${it.current} → ${it.latest}" } + pending.packages
        }
    val ready = (pending?.count ?: 0) > 0 && !working && !updates.checking
    UpdateLines(lines, ready) { runtime.updateSystem() }
    JobLog(job)
}

@Composable
private fun WidgetUpdatesRows(
    engine: WidgetEngine,
    markets: List<Market>,
    ready: List<Pair<Market, CatalogEntry>>,
    held: List<Pair<Market, CatalogEntry>>,
) {
    val checking = markets.any { it.loading }
    val lines =
        when {
            engine.updating -> listOf(stringResource(R.string.settings_updating))
            checking -> listOf(stringResource(R.string.settings_checking))
            ready.isNotEmpty() || held.isNotEmpty() -> ready.map { (m, e) -> "${e.name} ${m.installedVersion(e)?.version} → ${e.version}" }
            markets.any { it.error != null } -> listOf(stringResource(R.string.settings_store_unreachable))
            markets.any { it.refreshedAt == 0L } -> listOf(stringResource(R.string.settings_not_checked))
            else -> listOf(stringResource(R.string.settings_up_to_date, ago(markets.minOf { it.refreshedAt })))
        }
    UpdateLines(lines, ready.isNotEmpty() && !engine.updating && !checking, engine::updateAll)
    if (!engine.updating && !checking && held.isNotEmpty()) {
        val names = held.joinToString { (m, e) -> "${e.name} ${m.installedVersion(e)?.version} → ${e.version}" }
        Text(stringResource(R.string.settings_updates_held, names), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
    }
    engine.updateError?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall, maxLines = 3) }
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
