package dev.omalauncher.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import dev.omalauncher.widgets.WidgetEngine
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.stringResource
import dev.omalauncher.R
import dev.omalauncher.widgets.WidgetSpec
import dev.omalauncher.widgets.lang.text
import dev.omalauncher.widgets.render.WidgetContent
import dev.omalauncher.widgets.render.WidgetScreen
import androidx.compose.foundation.layout.fillMaxWidth
import dev.omalauncher.widgets.runtime.WidgetInstance
import dev.omalauncher.ui.BackTitle
import dev.omalauncher.ui.LauncherStyle
import dev.omalauncher.ui.LauncherDirection
import dev.omalauncher.ui.Mono
import dev.omalauncher.ui.OverlayPanel
import dev.omalauncher.ui.Palette
import dev.omalauncher.ui.PanelPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import dev.omalauncher.ui.TonalAction
import dev.omalauncher.ui.frame
import dev.omalauncher.ui.tile

@Composable
internal fun WidgetTile(
    spec: WidgetSpec,
    instance: WidgetInstance?,
    cells: Pair<Int, Int>?,
    focused: Boolean,
    modifier: Modifier,
    onTap: () -> Unit,
    needs: List<String>,
    install: WidgetEngine.Install?,
    onInstall: () -> Unit,
    onFix: (String) -> Unit,
    waitsForLinux: LinuxPhase? = null,
    onInstallLinux: () -> Unit = {},
    keyboard: Float = 0f,
) {
    val bare = spec.isFace && waitsForLinux == null && instance != null && needs.isEmpty()
    Box(
        modifier
            .then(
                when {
                    !bare -> Modifier.tile(focused)
                    focused -> Modifier.frame(LauncherStyle.focusWidth, LauncherStyle.focusBorder)
                    else -> Modifier
                },
            ).pointerInput(spec) { detectTapGestures(onTap = { onTap() }) },
    ) {
        if (waitsForLinux != null) {
            if (waitsForLinux != LinuxPhase.Checking && waitsForLinux != LinuxPhase.Installed) {
                LinuxPlaceholder(spec.name, waitsForLinux, onInstallLinux)
            }
        } else if (instance != null && needs.isNotEmpty()) {
            LauncherDirection {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(spec.name, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelLarge)
                Text(stringResource(R.string.home_widget_needs, needs.joinToString(", ")), color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.bodyMedium)
                when (install) {
                    WidgetEngine.Install.Running -> Text(stringResource(R.string.home_installing), color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge)
                    is WidgetEngine.Install.Failed -> {
                        Text(install.log.lines().lastOrNull { it.isNotBlank() }.orEmpty(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall, maxLines = 2)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TileButton(stringResource(R.string.home_retry), MaterialTheme.colorScheme.primary, onInstall)
                            TileButton(stringResource(R.string.home_fix_with_agent), MaterialTheme.colorScheme.onSurfaceVariant) { onFix(install.log) }
                        }
                    }
                    null -> TileButton(stringResource(R.string.home_install), MaterialTheme.colorScheme.primary, onInstall)
                }
            }
            }
        } else if (instance == null) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(spec.file.name, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.titleSmall)
                Text(spec.error.orEmpty(), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            }
        } else if (bare) {
            val top = if (instance.showsStatusBar()) WindowInsets.statusBars.union(WindowInsets.displayCutout) else WindowInsets.displayCutout
            val covered = top.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal).union(WindowInsets.navigationBars.only(WindowInsetsSides.Horizontal))
            WidgetContent(instance, Modifier.fillMaxSize(), cells, if (instance.program.edge) WindowInsets(0, 0, 0, 0) else covered)
            ScreenInset(instance, face = true, keyboard = keyboard)
            if (instance.program.edge) EdgeFaceInsets(instance, covered)
        } else {
            WidgetContent(instance, Modifier.fillMaxSize(), cells)
        }
    }
}

@Composable
private fun LinuxPlaceholder(
    name: String,
    phase: LinuxPhase,
    onInstall: () -> Unit,
) {
    val stopped = phase == LinuxPhase.Stopped
    LauncherDirection {
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(name, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelLarge, maxLines = 1)
        Spacer(Modifier.weight(1f))
        Text(
            stringResource(if (stopped) R.string.home_widget_linux_stopped else R.string.home_widget_needs_linux),
            color = MaterialTheme.colorScheme.primary,
            style = MaterialTheme.typography.titleMedium,
        )
        Text(
            stringResource(R.string.home_widget_needs_linux_text),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodySmall,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        val button =
            when (phase) {
                LinuxPhase.Stopped -> R.string.home_start_linux
                LinuxPhase.Installing -> R.string.home_installing
                else -> R.string.home_install
            }
        TileButton(stringResource(button), MaterialTheme.colorScheme.primary, onInstall)
    }
    }
}

@Composable
private fun TileButton(
    label: String,
    color: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit,
) {
    val primary = color == Palette.accent || color == MaterialTheme.colorScheme.primary
    TonalAction(
        label = label,
        containerColor = if (primary) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHighest,
        contentColor = if (primary) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
        onClick = onClick,
    )
}

@Composable
internal fun OwlAppWindow(
    spec: WidgetSpec,
    instance: WidgetInstance,
) {
    val title = instance.program.screenTitle?.let { instance.eval(it, instance.root, "title").text() } ?: spec.name
    val up: (() -> Unit)? = if (instance.canGoUp()) { { instance.goUp() } } else null
    val statusBar = instance.showsStatusBar()
    var sides = WindowInsetsSides.Horizontal
    if (!instance.program.edge) sides += WindowInsetsSides.Bottom
    if (statusBar) sides += WindowInsetsSides.Top
    val insets = WindowInsets.safeDrawing.only(sides).union(WindowInsets.ime)
    Column(Modifier.fillMaxSize().background(Palette.background).windowInsetsPadding(insets)) {
        if (title.isNotEmpty()) Box(Modifier.padding(horizontal = PanelPadding, vertical = 8.dp)) { BackTitle(title, up) }
        WidgetScreen(instance, Modifier.weight(1f).fillMaxWidth())
    }
    if (instance.program.edge) ScreenInset(instance)
    ScreenTop(instance, statusBar)
}

internal val LocalOffscreen = staticCompositionLocalOf { false }

@Composable
private fun EdgeFaceInsets(
    instance: WidgetInstance,
    covered: WindowInsets,
) {
    if (LocalOffscreen.current) return
    val density = LocalDensity.current
    val direction = LocalLayoutDirection.current
    val top = with(density) { covered.getTop(density).toDp().value.toDouble() }
    val left = with(density) { covered.getLeft(density, direction).toDp().value.toDouble() }
    val right = with(density) { covered.getRight(density, direction).toDp().value.toDouble() }
    SideEffect {
        instance.setScreenTop(top)
        instance.setScreenSides(left, right)
    }
}

@Composable
private fun ScreenTop(
    instance: WidgetInstance,
    statusBar: Boolean,
) {
    if (LocalOffscreen.current) return
    val density = LocalDensity.current
    val covered = if (statusBar) 0 else WindowInsets.displayCutout.getTop(density)
    val dp = with(density) { covered.toDp().value.toDouble() }
    SideEffect { instance.setScreenTop(dp) }
}

@Composable
private fun ScreenInset(
    instance: WidgetInstance,
    face: Boolean = false,
    keyboard: Float = 0f,
) {
    if (LocalOffscreen.current) return
    val density = LocalDensity.current
    val covered =
        if (face) {
            maxOf(WindowInsets.navigationBars.getBottom(density).toFloat(), keyboard)
        } else {
            (WindowInsets.safeDrawing.getBottom(density) - WindowInsets.ime.getBottom(density)).coerceAtLeast(0).toFloat()
        }
    val dp = with(density) { covered.toDp().value.toDouble() }
    SideEffect { instance.setScreenInset(dp) }
}

@Composable
internal fun WidgetScreenPanel(
    spec: WidgetSpec,
    instance: WidgetInstance,
    onDismiss: () -> Unit,
) {
    val title = instance.program.screenTitle?.let { instance.eval(it, instance.root, "title").text() } ?: spec.name
    OverlayPanel(title, onDismiss) {
        WidgetScreen(instance, Modifier.weight(1f).fillMaxWidth())
    }
}
