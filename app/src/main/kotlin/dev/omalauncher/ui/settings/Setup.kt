package dev.omalauncher.ui.settings

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.draw.clip
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import dev.omalauncher.R
import dev.omalauncher.linux.AGENTS
import dev.omalauncher.linux.Agent
import androidx.compose.runtime.rememberCoroutineScope
import dev.omalauncher.Runtime
import dev.omalauncher.linux.LinuxState
import dev.omalauncher.linux.Stage
import dev.omalauncher.theme.BundledTheme
import dev.omalauncher.theme.Style
import dev.omalauncher.theme.ThemeStore
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import dev.omalauncher.ui.BracketAction
import dev.omalauncher.ui.Icons
import dev.omalauncher.ui.LauncherStyle
import dev.omalauncher.ui.Mono
import dev.omalauncher.ui.Palette
import dev.omalauncher.ui.TextSize
import dev.omalauncher.ui.app.AgentAvatar
import dev.omalauncher.ui.bleed
import dev.omalauncher.ui.focusFromKey
import dev.omalauncher.ui.groupedItemShape
import dev.omalauncher.ui.hexColor
import dev.omalauncher.ui.holdsKeys
import dev.omalauncher.ui.passesKeys
import dev.omalauncher.ui.takesPassedKeys

@Composable
internal fun SetupScreen(runtime: Runtime) {
    val themes = runtime.themes
    var dynamic by rememberSaveable { mutableStateOf(Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && runtime.style.style[Style.DYNAMIC_COLOR]) }
    // Claude Code first, like Omarchy's default agent.
    var picked by rememberSaveable { mutableStateOf(listOf(AGENTS.first().bin)) }
    var started by remember { mutableStateOf(false) }
    val install = rememberLinuxInstall(runtime)
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    fun fetchTheme() {
        error = null
        scope.launch {
            error = themes.fetchPicked()
            if (error == null) runtime.finishWelcome()
        }
    }
    val pickedFocus = remember { FocusRequester() }
    Column(Modifier.fillMaxSize().safeDrawingPadding().holdsKeys(start = pickedFocus), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                Modifier.widthIn(max = 560.dp).fillMaxWidth().padding(horizontal = Gutter, vertical = 24.dp),
            ) {
                Wordmark()
                if (started) {
                    ThemeDownloadProgress(themes.choices.firstOrNull { it.name == themes.picked }?.title ?: themes.picked, error, onRetry = ::fetchTheme, onSkip = runtime::finishWelcome)
                } else {
                    Welcome(
                        themes = themes,
                        pickedFocus = pickedFocus,
                        dynamic = dynamic,
                        onPickDynamic = {
                            dynamic = true
                            runtime.style.update { it.with(Style.DYNAMIC_COLOR, true) }
                        },
                        onPickTheme = { theme ->
                            dynamic = false
                            runtime.style.update { it.with(Style.DYNAMIC_COLOR, false) }
                            themes.pick(theme)
                        },
                        picked = picked,
                    ) { bin -> picked = if (bin in picked) picked - bin else picked + bin }
                }
            }
        }
        if (!started) {
            Column(
                Modifier.widthIn(max = 560.dp).fillMaxWidth().padding(start = Gutter, end = Gutter, top = 8.dp, bottom = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Appear(3) {
                    StartButton(picked.size, onStart = {
                        install(picked)
                        if (dynamic) {
                            runtime.finishWelcome()
                        } else {
                            started = true
                            fetchTheme()
                        }
                    }, onSkip = runtime::finishWelcome)
                }
            }
        }
    }
}

@Composable
private fun Wordmark() {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(
            Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Terminal, contentDescription = null, modifier = Modifier.size(22.dp), tint = MaterialTheme.colorScheme.onPrimaryContainer)
        }
        Text(stringResource(R.string.app_name), color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.headlineSmall)
    }
}

@Composable
private fun Welcome(
    themes: ThemeStore,
    pickedFocus: FocusRequester,
    dynamic: Boolean,
    onPickDynamic: () -> Unit,
    onPickTheme: (BundledTheme) -> Unit,
    picked: List<String>,
    onToggle: (String) -> Unit,
) {
    Appear(0) {
        Column {
            Spacer(Modifier.height(14.dp))
            Text(stringResource(R.string.setup_title), color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.headlineSmall)
            Spacer(Modifier.height(6.dp))
            Text(
                stringResource(R.string.setup_subtitle),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
    Spacer(Modifier.height(20.dp))
    Appear(1) {
        AgentPicker(picked, onToggle)
    }
    Spacer(Modifier.height(24.dp))
    var first by remember { mutableStateOf(true) }
    LaunchedEffect(themes.picked, dynamic) {
        if (dynamic) return@LaunchedEffect
        if (!first) delay(PrefetchSettle)
        first = false
        themes.prefetch(themes.picked)
    }
    Appear(2) {
        ThemeStrip(
            themes = themes,
            onPick = onPickTheme,
            pickOnFocus = true,
            pickedFocus = pickedFocus,
            dynamicSelected = dynamic,
            onPickDynamic = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) onPickDynamic else null,
        )
    }
}

@Composable
internal fun AgentPicker(
    picked: List<String>,
    onToggle: (String) -> Unit,
) {
    Column {
        Label(stringResource(R.string.linux_agents_label))
        Text(
            stringResource(R.string.linux_agents_hint),
            Modifier.padding(top = 4.dp, bottom = 12.dp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodySmall,
        )
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            AGENTS.forEachIndexed { index, agent ->
                Choice(
                    title = agent.name,
                    description = stringResource(agent.description),
                    on = agent.bin in picked,
                    shape = groupedItemShape(index, AGENTS.size),
                    leading = { AgentAvatar(agent, 36.dp) },
                    onToggle = { onToggle(agent.bin) },
                )
            }
        }
    }
}

@Composable
private fun StartButton(
    agentCount: Int,
    onStart: () -> Unit,
    onSkip: () -> Unit,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        val label =
            if (agentCount == 0) {
                stringResource(R.string.linux_install)
            } else {
                pluralStringResource(R.plurals.linux_install_with_agents, agentCount, agentCount)
            }
        PrimaryButton(label, Modifier.passesKeys(), onStart)
        Text(
            stringResource(R.string.linux_welcome_start_linux_hint),
            Modifier.padding(top = 8.dp).fillMaxWidth(),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodySmall,
        )
        Spacer(Modifier.height(4.dp))
        BracketAction(stringResource(R.string.setup_skip), MaterialTheme.colorScheme.primary, onClick = onSkip)
    }
}

@Composable
private fun ThemeDownloadProgress(
    theme: String,
    error: String?,
    onRetry: () -> Unit,
    onSkip: () -> Unit,
) {
    Spacer(Modifier.height(10.dp))
    Text(
        if (error != null) stringResource(R.string.linux_welcome_theme_failed) else stringResource(R.string.linux_welcome_getting, theme),
        color = if (error != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
        style = MaterialTheme.typography.titleLarge,
    )
    Spacer(Modifier.height(28.dp))
    StageRow(
        label = stringResource(R.string.linux_welcome_wallpaper),
        status = if (error != null) StageStatus.Failed else StageStatus.Running,
        detail = error,
        progress = null,
    )
    if (error != null) {
        Spacer(Modifier.height(28.dp))
        PrimaryButton(stringResource(R.string.linux_try_again), Modifier.takesPassedKeys().passesKeys(), onRetry)
        Spacer(Modifier.height(12.dp))
        BracketAction(stringResource(R.string.linux_welcome_skip), MaterialTheme.colorScheme.primary, onClick = onSkip)
        Text(
            stringResource(R.string.linux_welcome_skip_hint),
            Modifier.padding(top = 6.dp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodySmall,
        )
    }
}

@Composable
private fun Choice(
    title: String,
    description: String,
    on: Boolean,
    shape: RoundedCornerShape = RoundedCornerShape(20.dp),
    leading: (@Composable () -> Unit)? = null,
    onToggle: () -> Unit,
) {
    val container by animateColorAsState(
        if (on) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
        label = "choiceContainer",
    )
    val contentColor = if (on) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurface
    val subColor = if (on) MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f) else MaterialTheme.colorScheme.onSurfaceVariant
    Surface(
        onClick = onToggle,
        modifier = Modifier.fillMaxWidth(),
        shape = shape,
        color = container,
    ) {
        Row(
            Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (leading != null) {
                leading()
                Spacer(Modifier.width(12.dp))
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, color = contentColor, style = MaterialTheme.typography.titleMedium)
                Text(description, color = subColor, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.width(12.dp))
            Checkbox(checked = on, onCheckedChange = null)
        }
    }
}

@Composable
internal fun PrimaryButton(
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Button(
        onClick = onClick,
        modifier = modifier.fillMaxWidth().heightIn(min = 52.dp),
        shape = CircleShape,
        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 14.dp),
    ) {
        Text(label, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
internal fun LinuxProgress(
    state: LinuxState,
    agents: List<Agent>,
    onRetry: () -> Unit,
    onCancel: (() -> Unit)?,
) {
    val failed = state as? LinuxState.Failed
    val working = state as? LinuxState.Installing
    val current = working?.stage ?: failed?.stage ?: Stage.Download
    val log = working?.log ?: failed?.log.orEmpty()
    Text(
        stringResource(if (failed != null) R.string.linux_progress_stopped else R.string.linux_progress_title),
        color = if (failed != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
        style = MaterialTheme.typography.titleLarge,
    )
    Spacer(Modifier.height(16.dp))
    val stages = Stage.entries.filter { it != Stage.Agents || agents.isNotEmpty() }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            for (stage in stages) {
                val status =
                    when {
                        stage.ordinal < current.ordinal -> StageStatus.Done
                        stage != current -> StageStatus.Pending
                        failed != null -> StageStatus.Failed
                        else -> StageStatus.Running
                    }
                StageRow(
                    label = if (stage == Stage.Agents) stringResource(R.string.linux_stage_agents_named, agents.joinToString { it.name }) else stringResource(stage.label),
                    status = status,
                    detail = working?.takeIf { stage == current }?.step ?: failed?.takeIf { stage == current }?.message,
                    progress = working?.takeIf { stage == current }?.progress,
                )
            }
        }
    }
    Spacer(Modifier.height(16.dp))
    if (failed != null) {
        PrimaryButton(stringResource(R.string.linux_try_again), Modifier.takesPassedKeys().passesKeys(), onRetry)
        Spacer(Modifier.height(12.dp))
    }
    if (onCancel != null) {
        BracketAction(stringResource(R.string.linux_cancel_install), MaterialTheme.colorScheme.error, Modifier.takesPassedKeys().passesKeys(), onCancel)
        Spacer(Modifier.height(12.dp))
    }
    LogTail(log, expandedByDefault = failed != null)
    if (failed == null) {
        Text(
            stringResource(R.string.linux_progress_background),
            Modifier.padding(top = 12.dp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodySmall,
        )
    }
}

private enum class StageStatus { Done, Running, Failed, Pending }

@Composable
private fun StageRow(
    label: String,
    status: StageStatus,
    detail: String?,
    progress: Float?,
) {
    Row(verticalAlignment = Alignment.Top) {
        Box(Modifier.size(28.dp), contentAlignment = Alignment.Center) {
            when (status) {
                StageStatus.Done -> Icon(Icons.Check, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.tertiary)
                StageStatus.Running -> CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.5.dp)
                StageStatus.Failed -> Icon(Icons.Close, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.error)
                StageStatus.Pending -> Box(Modifier.size(8.dp).clip(CircleShape).background(MaterialTheme.colorScheme.outlineVariant))
            }
        }
        Spacer(Modifier.width(8.dp))
        Column(Modifier.weight(1f)) {
            Text(
                label,
                color =
                    when (status) {
                        StageStatus.Pending -> MaterialTheme.colorScheme.onSurfaceVariant
                        StageStatus.Done -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f)
                        else -> MaterialTheme.colorScheme.onSurface
                    },
                style = MaterialTheme.typography.bodyLarge,
            )
            if (detail != null && status != StageStatus.Done) {
                Text(
                    detail,
                    Modifier.padding(top = 4.dp),
                    color = if (status == StageStatus.Failed) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (progress != null && status == StageStatus.Running) {
                val shown by animateFloatAsState(progress.coerceIn(0f, 1f), label = "progress")
                LinearProgressIndicator(
                    progress = { shown },
                    modifier = Modifier.padding(top = 10.dp).fillMaxWidth().height(6.dp).clip(CircleShape),
                )
            }
        }
    }
}

@Composable
private fun LogTail(
    log: List<String>,
    expandedByDefault: Boolean,
) {
    if (log.isEmpty()) return
    var expanded by remember(expandedByDefault) { mutableStateOf(expandedByDefault) }
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            .clickable { expanded = !expanded }
            .padding(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Label(stringResource(R.string.linux_output))
            Spacer(Modifier.weight(1f))
            Text(
                stringResource(if (expanded) R.string.linux_output_less else R.string.linux_output_more),
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.labelMedium,
            )
        }
        Spacer(Modifier.height(6.dp))
        for (line in log.takeLast(if (expanded) 40 else 3)) {
            BasicText(line, style = Mono.copy(color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = TextSize.Small), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
internal fun ThemeStrip(
    themes: ThemeStore,
    gutter: Dp = Gutter,
    onPick: (BundledTheme) -> Unit = themes::pick,
    onBrowse: (() -> Unit)? = null,
    pickOnFocus: Boolean = false,
    pickedFocus: FocusRequester? = null,
    dynamicSelected: Boolean = LauncherStyle.usesSystemWallpaper,
    onPickDynamic: (() -> Unit)? = null,
) {
    RescanThemes(themes)
    val list = themes.choices
    if (list.isEmpty() && onPickDynamic == null) return
    val hasDynamic = onPickDynamic != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val activeLabel =
        if (hasDynamic && dynamicSelected) {
            stringResource(R.string.style_dynamic_color_name)
        } else {
            list.firstOrNull { it.name == themes.picked }?.title?.lowercase().orEmpty()
        }
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Label(stringResource(R.string.linux_theme_label))
            Spacer(Modifier.weight(1f))
            Text(
                activeLabel,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.labelMedium,
            )
        }
        Spacer(Modifier.height(12.dp))
        val start =
            if (hasDynamic && dynamicSelected) {
                0
            } else {
                list.indexOfFirst { it.name == themes.picked }.coerceAtLeast(0) + if (hasDynamic) 1 else 0
            }
        LazyRow(
            Modifier.bleed(gutter),
            state = rememberLazyListState(initialFirstVisibleItemIndex = start),
            contentPadding = PaddingValues(horizontal = gutter),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (hasDynamic) {
                item(key = "material_you") {
                    DynamicSwatch(selected = dynamicSelected, picked = pickedFocus, onClick = onPickDynamic)
                }
            }
            items(list, key = { it.name }) { theme ->
                val selected = !(hasDynamic && dynamicSelected) && theme.name == themes.picked
                ThemeSwatch(theme, selected, pickOnFocus, pickedFocus) { onPick(theme) }
            }
            if (onBrowse != null) item(key = "browse") { BrowseSwatch(onBrowse) }
        }
    }
}

@Composable
private fun DynamicSwatch(
    selected: Boolean,
    picked: FocusRequester?,
    onClick: () -> Unit,
) {
    val border by animateColorAsState(if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant, label = "dynamicSwatch")
    val borderWidth by animateDpAsState(if (selected) 2.5.dp else 1.dp, animationSpec = spring(stiffness = Spring.StiffnessMediumLow), label = "dynamicBorder")
    val scale by animateFloatAsState(if (selected) 1f else 0.96f, animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow), label = "dynamicScale")
    val shape = RoundedCornerShape(16.dp)
    Column(
        Modifier
            .width(120.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh, shape)
            .border(borderWidth, border, shape)
            .then(if (selected && picked != null) Modifier.focusRequester(picked) else Modifier)
            .clickable(onClick = onClick)
            .padding(12.dp),
    ) {
        Text(
            stringResource(R.string.style_dynamic_color_name),
            color = MaterialTheme.colorScheme.onSurface,
            style = MaterialTheme.typography.labelMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            for (c in listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.secondary, MaterialTheme.colorScheme.tertiary, MaterialTheme.colorScheme.primaryContainer)) {
                Box(Modifier.size(width = 16.dp, height = 6.dp).clip(CircleShape).background(c))
            }
        }
    }
}

@Composable
private fun ThemeSwatch(
    theme: BundledTheme,
    selected: Boolean,
    pickOnFocus: Boolean,
    picked: FocusRequester?,
    onClick: () -> Unit,
) {
    val view = LocalView.current
    fun color(key: String) = hexColor(theme.colors[key]) ?: Color.Gray
    val border by animateColorAsState(if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant, label = "swatch")
    val borderWidth by animateDpAsState(if (selected) 2.5.dp else 1.dp, animationSpec = spring(stiffness = Spring.StiffnessMediumLow), label = "swatchBorder")
    val scale by animateFloatAsState(if (selected) 1f else 0.96f, animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow), label = "swatchScale")
    val shape = RoundedCornerShape(16.dp)
    Column(
        Modifier
            .width(120.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(color("background"), shape)
            .border(borderWidth, border, shape)
            .then(if (selected && picked != null) Modifier.focusRequester(picked) else Modifier)
            .onFocusChanged {
                if (!pickOnFocus || !it.isFocused || selected) return@onFocusChanged
                // As setup first shows, Android gives the strip's first swatch focus by itself.
                if (focusFromKey()) onClick() else view.post { picked?.requestFocus() }
            }
            .clickable(onClick = onClick)
            .padding(12.dp),
    ) {
        Text(theme.title, color = color("foreground"), style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            for (key in listOf("accent", "red", "yellow", "green", "magenta")) {
                Box(Modifier.size(width = 14.dp, height = 6.dp).clip(CircleShape).background(color(key)))
            }
        }
    }
}

@Composable
private fun BrowseSwatch(onClick: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        Modifier
            .width(120.dp)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerLow, shape)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, shape)
            .clickable(onClick = onClick)
            .padding(12.dp),
    ) {
        Text(stringResource(R.string.linux_more_themes), color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            repeat(5) { Box(Modifier.size(width = 14.dp, height = 6.dp).clip(CircleShape).background(MaterialTheme.colorScheme.outlineVariant)) }
        }
    }
}

@Composable
internal fun Label(text: String) {
    Text(text, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.titleSmall)
}

@Composable
private fun Appear(
    index: Int,
    content: @Composable () -> Unit,
) {
    val shown = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(120L + index * 110L)
        shown.animateTo(1f, tween(450))
    }
    Box(
        Modifier.graphicsLayer {
            alpha = shown.value
            translationY = (1f - shown.value) * 24.dp.toPx()
        },
    ) { content() }
}

/** Some Omarchy themes' dim colors match their surfaces: white's dark_foreground is its lighter_background. */
private val Subtle get() = Palette.foreground.copy(alpha = 0.6f)

private val Gutter = 24.dp

private const val PrefetchSettle = 700L

