package dev.omalauncher.ui.settings

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.omalauncher.Runtime
import dev.omalauncher.R
import dev.omalauncher.linux.AGENTS
import dev.omalauncher.linux.JobState
import dev.omalauncher.linux.LinuxState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.nio.file.FileVisitResult
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.SimpleFileVisitor
import java.nio.file.attribute.BasicFileAttributes
import dev.omalauncher.system.hasPermission
import dev.omalauncher.ui.BracketAction
import dev.omalauncher.ui.GroupedCard
import dev.omalauncher.ui.Icons
import dev.omalauncher.ui.JobLog
import dev.omalauncher.ui.OverlayPanel
import dev.omalauncher.ui.ReadingWidth
import dev.omalauncher.ui.TonalAction
import dev.omalauncher.ui.card
import dev.omalauncher.ui.passesKeys
import dev.omalauncher.ui.takesPassedKeys

@Composable
fun LinuxScreen(
    runtime: Runtime,
    onDismiss: () -> Unit,
) {
    OverlayPanel(stringResource(R.string.linux_title), onDismiss, contentWidth = ReadingWidth) {
        LinuxScreenContent(runtime, Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 4.dp))
    }
}

@Composable
internal fun LinuxScreenContent(
    runtime: Runtime,
    modifier: Modifier = Modifier,
) {
    val state by runtime.bootstrap.state.collectAsState()
    Column(modifier) {
        when (val s = state) {
            LinuxState.Checking -> Text(stringResource(R.string.settings_checking), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
            LinuxState.NotInstalled -> InstallOffer(runtime)
            is LinuxState.Installing, is LinuxState.Failed -> LinuxProgress(s, runtime.bootstrap.chosenAgents, runtime::retryLinux, runtime::cancelLinux.takeIf { runtime.bootstrap.cancellable })
            LinuxState.Installed -> Installed(runtime)
            LinuxState.Removing -> Text(stringResource(R.string.linux_removing), color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

/**
 * Android 13+ asks to post notifications. Its answer may never come back: on the welcome screen, becoming the home app
 * moves home to a new task, away from the dialog.
 */
@Composable
fun rememberLinuxInstall(runtime: Runtime): (List<String>) -> Unit {
    val context = LocalContext.current
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    return { bins ->
        runtime.installLinux(AGENTS.filter { it.bin in bins })
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !context.hasPermission(Manifest.permission.POST_NOTIFICATIONS)
        ) {
            ask.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}

@Composable
private fun InstallOffer(runtime: Runtime) {
    var picked by rememberSaveable { mutableStateOf(listOf(AGENTS.first().bin)) }
    val install = rememberLinuxInstall(runtime)
    Text(stringResource(R.string.linux_offer_title), color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleLarge)
    Spacer(Modifier.height(6.dp))
    Text(
        stringResource(R.string.linux_offer_body),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        style = MaterialTheme.typography.bodyMedium,
    )
    Spacer(Modifier.height(16.dp))
    PrimaryButton(if (picked.isEmpty()) stringResource(R.string.linux_install) else pluralStringResource(R.plurals.linux_install_with_agents, picked.size, picked.size), Modifier.takesPassedKeys().passesKeys()) {
        install(picked)
    }
    Spacer(Modifier.height(24.dp))
    AgentPicker(picked) { bin -> picked = if (bin in picked) picked - bin else picked + bin }
}

@Composable
private fun Installed(runtime: Runtime) {
    var size by remember { mutableStateOf<Long?>(null) }
    LaunchedEffect(Unit) { size = withContext(Dispatchers.IO) { diskUsage(runtime.proot.rootfs) } }
    var confirm by remember { mutableStateOf(false) }
    val hasGpu = runtime.gpu.supported && !runtime.linuxStopped
    val groupCount = if (hasGpu) 4 else 3
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        GroupedCard(0, groupCount) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Layers, contentDescription = null, modifier = Modifier.size(22.dp), tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(stringResource(R.string.linux_arch), color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleMedium)
                    Text(
                        stringResource(R.string.linux_installed_size, size?.let(::formatSize) ?: stringResource(R.string.linux_measuring)),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }
        RunningRow(runtime, index = 1, count = groupCount)
        if (hasGpu) GpuRow(runtime, index = 2, count = groupCount)
        CpuPinningRow(runtime, index = groupCount - 1, count = groupCount)
    }
    Spacer(Modifier.height(16.dp))
    val ask = remember { FocusRequester() }
    val cancel = remember { FocusRequester() }
    AnimatedVisibility(
        visible = !confirm,
        enter = expandVertically() + fadeIn(),
        exit = shrinkVertically() + fadeOut(),
    ) {
        FilledTonalButton(
            onClick = { confirm = true },
            modifier = Modifier.fillMaxWidth().focusRequester(ask).passesKeys(cancel),
            shape = CircleShape,
            colors = ButtonDefaults.filledTonalButtonColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                contentColor = MaterialTheme.colorScheme.error,
            ),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
        ) {
            Icon(Icons.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.linux_remove), style = MaterialTheme.typography.labelLarge)
        }
    }
    AnimatedVisibility(
        visible = confirm,
        enter = expandVertically() + fadeIn(),
        exit = shrinkVertically() + fadeOut(),
    ) {
        Column(
            Modifier.card(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(stringResource(R.string.linux_remove_ask), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.titleMedium)
            Text(
                stringResource(R.string.linux_remove_body),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                TonalAction(
                    stringResource(R.string.linux_remove_confirm),
                    Modifier.passesKeys(),
                    containerColor = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.onErrorContainer,
                    onClick = runtime::removeLinux,
                )
                BracketAction(stringResource(R.string.linux_cancel), MaterialTheme.colorScheme.onSurfaceVariant, Modifier.focusRequester(cancel).passesKeys(ask)) { confirm = false }
            }
        }
    }
}

@Composable
private fun RunningRow(
    runtime: Runtime,
    index: Int,
    count: Int,
) {
    val stopped = runtime.linuxStopped
    val running = runtime.linuxRunning
    var asked by remember { mutableStateOf(false) }
    val confirm = asked && running && !stopped
    GroupedCard(index, count) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f).padding(end = 10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(stringResource(R.string.linux_session_title), color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleMedium)
                    val status =
                        when {
                            stopped -> R.string.linux_session_stopped
                            running -> R.string.linux_session_running
                            else -> R.string.linux_session_starting
                        }
                    Text(
                        stringResource(status),
                        color = if (running) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                val passed = Modifier.takesPassedKeys().passesKeys()
                when {
                    stopped -> TonalAction(stringResource(R.string.linux_start), passed, onClick = runtime::startLinux)
                    running && !confirm ->
                        TonalAction(
                            stringResource(R.string.linux_stop),
                            passed,
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                            contentColor = MaterialTheme.colorScheme.error,
                        ) { asked = true }
                }
            }
            AnimatedVisibility(
                visible = confirm,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.linux_stop_ask), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.titleSmall)
                    Text(
                        stringResource(R.string.linux_stop_body),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        TonalAction(
                            stringResource(R.string.linux_stop_confirm),
                            Modifier.takesPassedKeys().passesKeys(),
                            containerColor = MaterialTheme.colorScheme.errorContainer,
                            contentColor = MaterialTheme.colorScheme.onErrorContainer,
                        ) {
                            asked = false
                            runtime.stopLinux()
                        }
                        BracketAction(stringResource(R.string.linux_cancel), MaterialTheme.colorScheme.onSurfaceVariant, Modifier.passesKeys()) { asked = false }
                    }
                }
            }
        }
    }
}

@Composable
private fun GpuRow(
    runtime: Runtime,
    index: Int,
    count: Int,
) {
    val gpu = runtime.gpu
    val state = gpu.state
    val status =
        when {
            state is JobState.Working -> stringResource(R.string.linux_job_working, stringResource(state.action))
            gpu.active -> stringResource(R.string.linux_gpu_on, gpu.device ?: "GPU")
            gpu.wanted && state is JobState.Failed -> stringResource(R.string.linux_gpu_off_failed)
            gpu.wanted -> stringResource(R.string.linux_gpu_waiting)
            state is JobState.Failed -> stringResource(R.string.linux_gpu_failed)
            else -> stringResource(R.string.linux_gpu_offer, gpu.driverLabel)
        }
    GroupedCard(index, count) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f).padding(end = 10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(stringResource(R.string.linux_gpu_title), color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleMedium)
                Text(
                    status,
                    color = if (gpu.active) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            val passed = Modifier.takesPassedKeys().passesKeys()
            when {
                state is JobState.Working -> {}
                gpu.wanted -> {
                    if (state is JobState.Failed) TonalAction(stringResource(R.string.linux_retry), passed) { runtime.setGpu(true) }
                    TonalAction(
                        stringResource(R.string.linux_gpu_turn_off),
                        passed,
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                        contentColor = MaterialTheme.colorScheme.error,
                    ) { runtime.setGpu(false) }
                }
                else -> TonalAction(stringResource(R.string.linux_gpu_turn_on), passed) { runtime.setGpu(true) }
            }
        }
        JobLog(state)
    }
}

@Composable
private fun CpuPinningRow(
    runtime: Runtime,
    index: Int,
    count: Int,
) {
    val proot = runtime.proot
    val on = proot.cpuPinning
    GroupedCard(index, count, onClick = { proot.changeCpuPinning(!on) }) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f).padding(end = 12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(stringResource(R.string.linux_cpu_pinning_title), color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleMedium)
                Text(
                    stringResource(if (on) R.string.linux_cpu_pinning_on else R.string.linux_cpu_pinning_off),
                    color = if (on) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            Switch(checked = on, onCheckedChange = { proot.changeCpuPinning(it) })
        }
    }
}

/** The rootfs is full of absolute guest links. */
private fun diskUsage(dir: File): Long {
    var total = 0L
    runCatching {
        Files.walkFileTree(
            dir.toPath(),
            object : SimpleFileVisitor<Path>() {
                override fun visitFile(
                    file: Path,
                    attrs: BasicFileAttributes,
                ): FileVisitResult {
                    if (attrs.isRegularFile) total += attrs.size()
                    return FileVisitResult.CONTINUE
                }

                override fun visitFileFailed(
                    file: Path,
                    exc: IOException,
                ) = FileVisitResult.CONTINUE
            },
        )
    }
    return total
}

private fun formatSize(bytes: Long): String =
    if (bytes >= 1L shl 30) "%.1f GB".format(bytes / (1L shl 30).toDouble()) else "${bytes shr 20} MB"
