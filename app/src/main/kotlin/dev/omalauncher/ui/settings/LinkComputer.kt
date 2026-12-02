package dev.omalauncher.ui.settings

import android.view.WindowManager
import java.text.DateFormat
import java.util.Date
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.ui.draw.clip
import dev.omalauncher.ui.Icons
import dev.omalauncher.ui.TonalAction
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.omalauncher.R
import dev.omalauncher.Runtime
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import dev.omalauncher.ui.store.QrCode
import dev.omalauncher.ui.store.qrCode
import dev.omalauncher.linux.ComputerLink
import dev.omalauncher.linux.DeviceSync
import dev.omalauncher.widgets.lang.OwlKind
import kotlinx.coroutines.launch
import dev.omalauncher.net.LocalNetwork
import dev.omalauncher.ui.BracketAction
import dev.omalauncher.ui.Mono
import dev.omalauncher.ui.OverlayPanel
import dev.omalauncher.ui.Palette
import dev.omalauncher.ui.ReadingWidth
import dev.omalauncher.ui.TextSize
import dev.omalauncher.ui.card
import dev.omalauncher.ui.frame
import dev.omalauncher.ui.home.LinuxPhase
import dev.omalauncher.ui.home.linuxPhase
import dev.omalauncher.ui.rememberAskPermission

/** The code the computer's screen shows, to compare, since a link sent by someone else looks the same. Linked only on the user's tap. */
@Composable
fun LinkComputerScreen(
    runtime: Runtime,
    link: String,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val invite = remember(link) { ComputerLink.Invite.parse(link) }
    var done by remember(link) { mutableStateOf(false) }
    val linkIt = {
        invite?.let(runtime.computerLink::link)
        done = true
    }
    // Android 17 keeps incoming connections from the local network out without it.
    val askLocalNetwork = rememberAskPermission(LocalNetwork.PERMISSION) { linkIt() }
    val noLinux = linuxPhase(runtime) == LinuxPhase.Absent
    OverlayPanel(stringResource(R.string.link_title), onDismiss, contentWidth = ReadingWidth) {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            when {
                invite == null -> Text(stringResource(R.string.link_unreadable), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
                done -> {
                    Text(stringResource(R.string.link_done, invite.name), color = MaterialTheme.colorScheme.tertiary, style = MaterialTheme.typography.bodyMedium)
                    TonalAction(stringResource(R.string.link_close), onClick = onDismiss)
                }
                noLinux -> Text(stringResource(R.string.link_needs_linux), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
                else -> {
                    Text(stringResource(R.string.link_ask, invite.name), color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleLarge)
                    Text(stringResource(R.string.link_what), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
                    Text(stringResource(R.string.link_compare, invite.name), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
                    Text(invite.code, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.headlineMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        TonalAction(stringResource(R.string.link_confirm)) {
                            if (LocalNetwork.missing(context)) askLocalNetwork() else linkIt()
                        }
                        BracketAction(stringResource(R.string.linux_cancel), MaterialTheme.colorScheme.onSurfaceVariant, onClick = onDismiss)
                    }
                }
            }
        }
    }
}

@Composable
fun LinkedComputersScreen(
    runtime: Runtime,
    onDismiss: () -> Unit,
    onLinux: () -> Unit,
) {
    val link = runtime.computerLink
    val computers = link.computers
    val phase = linuxPhase(runtime)
    OverlayPanel(stringResource(R.string.link_computers_title), onDismiss, contentWidth = ReadingWidth) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(stringResource(R.string.link_computers_about), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
            if (phase == LinuxPhase.Absent) {
                Text(stringResource(R.string.link_needs_linux), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
                TonalAction(stringResource(R.string.settings_linux), onClick = onLinux)
                return@Column
            }
            if (link.paused) {
                Column(Modifier.card(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.link_paused), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
                    TonalAction(stringResource(R.string.link_resume)) { link.pause(false) }
                }
            } else {
                Column(Modifier.card(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.link_computers_how), color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleMedium)
                    Text(stringResource(R.string.link_computers_how_body), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                    ShowCode(runtime)
                }
            }
            val following = runtime.deviceSync.devices
            if (computers.isNotEmpty() || following.isNotEmpty()) {
                Column(Modifier.card(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (!link.paused) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                if (computers.isEmpty()) "" else stringResource(if (link.listening) R.string.link_computers_listening else R.string.link_computers_waiting, ComputerLink.PORT),
                                Modifier.weight(1f),
                                color = if (link.listening) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                                style = MaterialTheme.typography.bodySmall,
                            )
                            BracketAction(stringResource(R.string.link_pause), MaterialTheme.colorScheme.onSurfaceVariant) { link.pause(true) }
                        }
                    }
                    for (c in computers) {
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(c.name, Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleMedium)
                                BracketAction(stringResource(R.string.link_unlink), MaterialTheme.colorScheme.error) { link.unlink(c.id) }
                            }
                            SyncRow(R.string.link_sync_theme, c.syncTheme) { link.setSyncTheme(c.id, it) }
                            SyncRow(R.string.link_sync_background, c.syncBackground) { link.setSyncBackground(c.id, it) }
                            WidgetPicker(runtime, c.id, c.widgets) { file, on -> link.setSyncWidget(c.id, file, on) }
                        }
                    }
                    for (d in following) {
                        val sync = runtime.deviceSync
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(d.name, Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleMedium)
                                BracketAction(stringResource(R.string.link_unlink), MaterialTheme.colorScheme.error) { sync.disconnect(d.id) }
                            }
                            val s = d.sync
                            if (s == null) {
                                if (!link.paused) Text(stringResource(R.string.link_device_asking), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                            } else {
                                SyncRow(R.string.link_sync_theme, s.optBoolean("theme")) { sync.setSync(d.id, "theme", it) }
                                SyncRow(R.string.link_sync_background, s.optBoolean("background")) { sync.setSync(d.id, "background", it) }
                                WidgetPicker(runtime, "device-" + d.id, DeviceSync.widgetsOf(s)) { file, on -> sync.setWidget(d.id, file, on) }
                            }
                        }
                    }
                }
            }
            if (computers.isNotEmpty() || following.isNotEmpty() || link.activity.isNotEmpty()) ActivityList(link.activity)
        }
    }
}

@Composable
private fun ActivityList(activity: List<ComputerLink.Activity>) {
    var open by remember { mutableStateOf(false) }
    Column(Modifier.card(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(Modifier.fillMaxWidth().clickable { open = !open }, verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.link_activity), Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleMedium)
            Icon(if (open) Icons.Chevron else Icons.ChevronDown, contentDescription = null, modifier = Modifier.size(20.dp), tint = MaterialTheme.colorScheme.primary)
        }
        if (!open) return@Column
        if (activity.isEmpty()) Text(stringResource(R.string.link_activity_none), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        val format = remember { DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT) }
        for (a in activity) {
            Column {
                Text(format.format(Date(a.at)) + " · " + a.device, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall)
                // English, as the requests are named: a log's lines.
                Text(a.what, color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
private fun WidgetPicker(
    runtime: Runtime,
    key: String,
    synced: List<String>,
    onSet: (file: String, on: Boolean) -> Unit,
) {
    var open by remember(key) { mutableStateOf(false) }
    val specs = runtime.widgets.specs.filter { ComputerLink.validName(it.file.name) }.associateBy { it.file.name }
    fun title(file: String) = specs[file]?.name?.ifEmpty { null } ?: file.removeSuffix(".owl")
    val names = (specs.keys + synced).distinct().sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { title(it) })
    Row(Modifier.fillMaxWidth().padding(top = 6.dp).clickable { open = !open }, verticalAlignment = Alignment.CenterVertically) {
        Text(stringResource(R.string.link_sync_widgets), Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
        Text(
            pluralStringResource(R.plurals.link_sync_widgets_count, synced.size, synced.size),
            color = MaterialTheme.colorScheme.primary,
            style = MaterialTheme.typography.labelLarge,
        )
        Icon(if (open) Icons.Chevron else Icons.ChevronDown, contentDescription = null, modifier = Modifier.padding(start = 4.dp).size(18.dp), tint = MaterialTheme.colorScheme.primary)
    }
    if (!open) return
    for (file in names) {
        val on = file in synced
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { onSet(file, !on) }.padding(vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Checkbox(checked = on, onCheckedChange = null)
            Text(title(file), Modifier.weight(1f, fill = false), color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.bodyMedium, maxLines = 1)
            val kind =
                when (specs[file]?.kind) {
                    OwlKind.App -> stringResource(R.string.store_kind_app)
                    OwlKind.Face -> stringResource(R.string.store_kind_face)
                    else -> null
                }
            if (kind != null) Text(" · $kind", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall, maxLines = 1)
        }
    }
}

@Composable
private fun ShowCode(runtime: Runtime) {
    val sync = runtime.deviceSync
    val scope = rememberCoroutineScope()
    var step by remember { mutableStateOf("") }
    var invite by remember { mutableStateOf<DeviceSync.Invite?>(null) }
    var connected by remember { mutableStateOf<String?>(null) }
    DisposableEffect(Unit) { onDispose { if (step == "waiting") sync.cancel() } }
    val context = LocalContext.current
    val start = {
        step = "making"
        scope.launch {
            val made = sync.invite()
            invite = made
            if (made == null) {
                step = "failed"
                return@launch
            }
            step = "waiting"
            connected = sync.await()
            step = if (connected != null) "done" else "failed"
        }
        Unit
    }
    // Android 17 keeps connecting out to the local network off without it.
    val askLocalNetwork = rememberAskPermission(LocalNetwork.PERMISSION) { start() }
    LaunchedEffect(sync.showCode) {
        if (sync.showCode && step == "") {
            sync.showCode = false
            if (LocalNetwork.missing(context)) askLocalNetwork() else start()
        }
    }
    when (step) {
        "" ->
            TonalAction(stringResource(R.string.link_show_code)) {
                if (LocalNetwork.missing(context)) askLocalNetwork() else start()
            }
        "making" -> Text(stringResource(R.string.link_code_making), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
        "waiting" -> {
            val code = invite ?: return
            val matrix = remember(code) { qrCode(code.link) }
            // The code holds the secret that proves this phone: kept out of screenshots, recordings and the recents picture.
            val window = LocalActivity.current?.window
            DisposableEffect(window) {
                window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                onDispose { window?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE) }
            }
            // Black on white whatever the theme: what cameras read best.
            QrCode(matrix, Modifier.fillMaxWidth(0.8f).aspectRatio(1f))
            Text(stringResource(R.string.link_code_scan), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
            Text(code.code, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.headlineSmall)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.link_code_waiting), Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                BracketAction(stringResource(R.string.linux_cancel), MaterialTheme.colorScheme.onSurfaceVariant) {
                    sync.cancel()
                    step = ""
                }
            }
        }
        "done" -> {
            Text(stringResource(R.string.link_code_done, connected.orEmpty()), color = MaterialTheme.colorScheme.tertiary, style = MaterialTheme.typography.bodyMedium)
            TonalAction(stringResource(R.string.link_close)) { step = "" }
        }
        else -> {
            Text(stringResource(R.string.link_code_failed), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
            TonalAction(stringResource(R.string.link_show_code)) { step = "" }
        }
    }
}

@Composable
private fun SyncRow(
    label: Int,
    on: Boolean,
    set: (Boolean) -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().clickable { set(!on) }.padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(stringResource(label), Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
        Switch(checked = on, onCheckedChange = set)
    }
}

@Composable
fun linkedComputersStatus(runtime: Runtime): String {
    val n = runtime.computerLink.computers.size
    return if (n == 0) stringResource(R.string.link_computers_none) else pluralStringResource(R.plurals.link_computers_count, n, n)
}
