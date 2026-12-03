package dev.archagents.ui.app

import android.Manifest
import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import dev.archagents.HubDeepLink
import dev.archagents.R
import dev.archagents.Runtime
import dev.archagents.linux.JobState
import dev.archagents.linux.LinuxState
import dev.archagents.linux.agentInvocation
import dev.archagents.net.LocalNetwork
import dev.archagents.system.AppLanguage
import dev.archagents.system.hasPermission
import dev.archagents.theme.Style
import dev.archagents.ui.BelowAnchorEnd
import dev.archagents.ui.BracketAction
import dev.archagents.ui.ChoicePopup
import dev.archagents.ui.ExpressiveSegmentedRow
import dev.archagents.ui.GroupedCard
import dev.archagents.ui.Icons
import dev.archagents.ui.LocalPanelBack
import dev.archagents.ui.Mono
import dev.archagents.ui.ReadingWidth
import dev.archagents.ui.TonalAction
import dev.archagents.ui.card
import dev.archagents.ui.AboveAnchor
import dev.archagents.ui.AgentsMenu
import dev.archagents.ui.MicButton
import dev.archagents.ui.PromptBarHeight
import dev.archagents.ui.rememberOpensVoice
import dev.archagents.ui.keysRoot
import dev.archagents.ui.rememberAskPermission
import dev.archagents.ui.settings.AgentsListContent
import dev.archagents.ui.settings.AppearanceAndTerminalSettings
import dev.archagents.ui.settings.LicensesScreen
import dev.archagents.ui.settings.LinuxAppsListContent
import dev.archagents.ui.settings.LinuxProgress
import dev.archagents.ui.settings.LinuxScreenContent
import dev.archagents.ui.settings.PackagesListContent
import dev.archagents.ui.settings.PaletteScreen
import dev.archagents.ui.settings.PermissionsScreen
import dev.archagents.ui.settings.PrimaryButton
import dev.archagents.ui.settings.SetupScreen
import dev.archagents.ui.settings.SetupUpdates
import dev.archagents.ui.settings.UpdatesBox
import dev.archagents.voice.Speech
import kotlinx.coroutines.flow.collectLatest

enum class HubTab(
    @StringRes val label: Int,
    val icon: ImageVector,
) {
    Home(R.string.tab_home, Icons.Terminal),
    System(R.string.tab_system, Icons.Layers),
    Settings(R.string.tab_settings, Icons.Gear),
}

enum class SystemSection(@StringRes val label: Int) {
    Agents(R.string.tab_sys_agents),
    Apps(R.string.tab_sys_apps),
    Packages(R.string.tab_sys_packages),
    Linux(R.string.tab_sys_linux),
}

enum class SettingsPage {
    Themes,
    Permissions,
    Licenses,
}

@Composable
fun AppHubRoot(
    runtime: Runtime,
    deepLink: HubDeepLink? = null,
    onConsumeDeepLink: () -> Unit = {},
) {
    Box(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .keysRoot(),
    ) {
        if (!runtime.launcherReady) {
            SetupScreen(runtime)
        } else {
            AppScaffold(runtime, deepLink, onConsumeDeepLink)
        }
    }
}

@Composable
private fun AppScaffold(
    runtime: Runtime,
    deepLink: HubDeepLink?,
    onConsumeDeepLink: () -> Unit,
) {
    var tab by rememberSaveable { mutableStateOf(HubTab.Home) }
    var sysSection by rememberSaveable { mutableStateOf(SystemSection.Agents) }
    var subpage by rememberSaveable { mutableStateOf<SettingsPage?>(null) }

    LaunchedEffect(deepLink) {
        val link = deepLink ?: return@LaunchedEffect
        subpage =
            when (link.subpage) {
                "themes" -> SettingsPage.Themes
                "permissions" -> SettingsPage.Permissions
                "licenses" -> SettingsPage.Licenses
                else -> null
            }
        when (link.tab) {
            "home" -> tab = HubTab.Home
            "system" -> {
                tab = HubTab.System
                when (link.section) {
                    "agents" -> sysSection = SystemSection.Agents
                    "apps" -> sysSection = SystemSection.Apps
                    "packages" -> sysSection = SystemSection.Packages
                    "linux" -> sysSection = SystemSection.Linux
                }
            }
            "settings" -> tab = HubTab.Settings
        }
        onConsumeDeepLink()
    }

    fun openSystem(section: SystemSection) {
        subpage = null
        sysSection = section
        tab = HubTab.System
    }

    BackHandler(enabled = subpage != null || tab != HubTab.Home) {
        if (subpage != null) {
            subpage = null
        } else {
            tab = HubTab.Home
        }
    }

    AnimatedContent(
        targetState = subpage,
        transitionSpec = {
            val slide = spring<androidx.compose.ui.unit.IntOffset>(stiffness = Spring.StiffnessMediumLow)
            if (targetState != null) {
                (slideInHorizontally(slide) { w -> w / 3 } + fadeIn(tween(200)))
                    .togetherWith(slideOutHorizontally(slide) { w -> -w / 8 } + fadeOut(tween(150)))
            } else {
                (slideInHorizontally(slide) { w -> -w / 8 } + fadeIn(tween(200)))
                    .togetherWith(slideOutHorizontally(slide) { w -> w / 3 } + fadeOut(tween(160)))
            }
        },
        label = "appSubpageTransition",
    ) { page ->
        if (page != null) {
            val closeSubpage = { subpage = null }
            CompositionLocalProvider(LocalPanelBack provides closeSubpage) {
                when (page) {
                    SettingsPage.Themes -> PaletteScreen(runtime, onDismiss = closeSubpage)
                    SettingsPage.Permissions -> PermissionsScreen(runtime, onDismiss = closeSubpage)
                    SettingsPage.Licenses -> LicensesScreen(onDismiss = closeSubpage)
                }
            }
        } else {
            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets.safeDrawing,
                bottomBar = {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer,
                    ) {
                        for (item in HubTab.entries) {
                            NavigationBarItem(
                                selected = tab == item,
                                onClick = { tab = item },
                                icon = { Icon(item.icon, contentDescription = null) },
                                label = { Text(stringResource(item.label), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            )
                        }
                    }
                },
            ) { innerPadding ->
                Box(
                    Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .consumeWindowInsets(innerPadding),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    Box(Modifier.widthIn(max = ReadingWidth).fillMaxSize()) {
                        AnimatedContent(
                            targetState = tab,
                            transitionSpec = {
                                val forward = targetState.ordinal >= initialState.ordinal
                                val slide = spring<androidx.compose.ui.unit.IntOffset>(stiffness = Spring.StiffnessMediumLow)
                                (slideInHorizontally(slide) { w -> if (forward) w / 10 else -w / 10 } + fadeIn(tween(180)))
                                    .togetherWith(slideOutHorizontally(slide) { w -> if (forward) -w / 10 else w / 10 } + fadeOut(tween(140)))
                            },
                            label = "hubTabTransition",
                        ) { currentTab ->
                            when (currentTab) {
                                HubTab.Home -> HomeTab(runtime, onOpenSystem = ::openSystem)
                                HubTab.System -> SystemTab(runtime, sysSection, onSelectSection = { sysSection = it })
                                HubTab.Settings -> SettingsTab(runtime, onOpenSubpage = { subpage = it })
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HomeTab(
    runtime: Runtime,
    onOpenSystem: (SystemSection) -> Unit,
) {
    val linuxState by runtime.bootstrap.state.collectAsState()
    val setupUpdateState by runtime.bootstrap.updates.collectAsState()
    val installed = linuxState == LinuxState.Installed
    val ready = installed && !runtime.linuxStopped
    val builtIn = runtime.style.style[Style.TERMINAL_BUILT_IN]
    val terminalEngine = stringResource(if (builtIn) R.string.style_terminal_omaterminal else R.string.style_terminal_foot)
    val terminalTitle = stringResource(R.string.activity_terminal)
    val myAgents = runtime.agents.installed
    val defaultAgent = runtime.agents.default

    Column(Modifier.fillMaxSize().imePadding()) {
        HomeTopHeader(runtime, linuxState, onTapStatus = { onOpenSystem(SystemSection.Linux) })
        LazyColumn(
            Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            when (val s = linuxState) {
                LinuxState.NotInstalled -> {
                    item(key = "install_offer") {
                        Column(Modifier.card(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(stringResource(R.string.hub_not_installed_title), color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleLarge)
                            Text(stringResource(R.string.hub_not_installed_body), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
                            PrimaryButton(stringResource(R.string.hub_not_installed_cta)) {
                                onOpenSystem(SystemSection.Linux)
                            }
                        }
                    }
                }
                is LinuxState.Installing, is LinuxState.Failed -> {
                    item(key = "linux_progress") {
                        Column(Modifier.fillMaxWidth()) {
                            LinuxProgress(
                                s,
                                runtime.bootstrap.chosenAgents,
                                runtime::retryLinux,
                                runtime::cancelLinux.takeIf { runtime.bootstrap.cancellable },
                            )
                        }
                    }
                }
                LinuxState.Removing -> {
                    item(key = "removing") {
                        Box(Modifier.card(18.dp)) {
                            Text(stringResource(R.string.linux_removing), color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.titleMedium)
                        }
                    }
                }
                LinuxState.Checking -> {
                    item(key = "checking") {
                        Box(Modifier.card(18.dp)) {
                            Text(stringResource(R.string.settings_checking), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
                LinuxState.Installed -> {
                    if (runtime.linuxStopped) {
                        item(key = "stopped") {
                            Column(Modifier.card(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text(stringResource(R.string.hub_stopped_title), color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleMedium)
                                Text(stringResource(R.string.linux_session_stopped), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                                PrimaryButton(stringResource(R.string.linux_start), onClick = runtime::startLinux)
                            }
                        }
                    } else {
                        item(key = "hero_actions") {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(
                                    onClick = { runtime.terminal(null, terminalTitle) },
                                    modifier = Modifier.weight(1f).heightIn(min = 66.dp),
                                    shape = RoundedCornerShape(22.dp),
                                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
                                ) {
                                    Icon(Icons.Terminal, contentDescription = null, modifier = Modifier.size(22.dp))
                                    Spacer(Modifier.width(12.dp))
                                    Column {
                                        Text(stringResource(R.string.hub_open_terminal), style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(terminalEngine, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f), maxLines = 1)
                                    }
                                }
                                FilledTonalButton(
                                    onClick = { runtime.openFiles() },
                                    modifier = Modifier.heightIn(min = 66.dp),
                                    shape = RoundedCornerShape(22.dp),
                                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
                                ) {
                                    Icon(Icons.Folder, contentDescription = null, modifier = Modifier.size(20.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(stringResource(R.string.activity_files), style = MaterialTheme.typography.titleMedium, maxLines = 1)
                                }
                            }
                        }
                        if (setupUpdateState is JobState.Working || setupUpdateState is JobState.Failed) {
                            item(key = "setup_updates") {
                                SetupUpdates(runtime)
                            }
                        }
                        val pendingUpdates = runtime.updates.pending?.count ?: 0
                        if (pendingUpdates > 0) {
                            item(key = "pending_updates") {
                                Row(
                                    Modifier.card(14.dp) { onOpenSystem(SystemSection.Linux) },
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(stringResource(R.string.settings_system_updates), color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleSmall)
                                        Text(stringResource(R.string.hub_updates_available, pendingUpdates), color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodySmall)
                                    }
                                    TonalAction(stringResource(R.string.settings_update)) {
                                        runtime.updateSystem()
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (ready) {
                item(key = "agents_header") {
                    Row(Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            stringResource(R.string.hub_my_agents),
                            Modifier.weight(1f),
                            color = MaterialTheme.colorScheme.primary,
                            style = MaterialTheme.typography.titleSmall,
                        )
                        BracketAction(stringResource(R.string.hub_manage_agents), MaterialTheme.colorScheme.primary) {
                            onOpenSystem(SystemSection.Agents)
                        }
                    }
                }
                if (myAgents.isEmpty()) {
                    item(key = "no_agents") {
                        Column(Modifier.card(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(stringResource(R.string.hub_no_agents_title), color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleMedium)
                            Text(stringResource(R.string.hub_no_agents_body), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                            TonalAction(stringResource(R.string.hub_choose_agents)) {
                                onOpenSystem(SystemSection.Agents)
                            }
                        }
                    }
                } else {
                    itemsIndexed(myAgents, key = { _, agent -> agent.bin }) { index, agent ->
                        val isDefault = defaultAgent?.bin == agent.bin
                        val isLast = index == myAgents.lastIndex
                        Column {
                            GroupedCard(
                                index = index,
                                count = myAgents.size,
                                padding = 14.dp,
                                onClick = { runtime.agents.choose(agent) },
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    AgentAvatar(agent, 42.dp)
                                    Spacer(Modifier.width(12.dp))
                                    Column(Modifier.weight(1f).padding(end = 10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            itemVerticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(agent.name, color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleMedium)
                                            AnimatedVisibility(
                                                visible = isDefault,
                                                enter = fadeIn(tween(160)) + scaleIn(initialScale = 0.85f),
                                                exit = fadeOut(tween(120)) + scaleOut(targetScale = 0.85f),
                                            ) {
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
                                    TonalAction(stringResource(R.string.agents_open)) {
                                        runtime.terminal(agent.command, agent.name, agent)
                                    }
                                }
                            }
                            if (!isLast) Spacer(Modifier.height(2.dp))
                        }
                    }
                }
            }
        }
        QuickAskBar(
            runtime = runtime,
            onRequireLinux = { onOpenSystem(SystemSection.Linux) },
            onManageAgents = { onOpenSystem(SystemSection.Agents) },
        )
    }
}

@Composable
private fun HomeTopHeader(
    runtime: Runtime,
    linuxState: LinuxState,
    onTapStatus: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().padding(start = 18.dp, end = 16.dp, top = 12.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Terminal, contentDescription = null, modifier = Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onPrimaryContainer)
        }
        Spacer(Modifier.width(10.dp))
        Text(
            stringResource(R.string.app_name),
            Modifier.weight(1f),
            color = MaterialTheme.colorScheme.onSurface,
            style = MaterialTheme.typography.titleLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        val dotColor by animateColorAsState(
            when {
                linuxState == LinuxState.Installed && !runtime.linuxStopped && runtime.linuxRunning -> MaterialTheme.colorScheme.tertiary
                linuxState is LinuxState.Installing -> MaterialTheme.colorScheme.primary
                linuxState is LinuxState.Failed -> MaterialTheme.colorScheme.error
                else -> MaterialTheme.colorScheme.onSurfaceVariant
            },
            label = "hubStatusDot",
        )
        val label =
            when (linuxState) {
                LinuxState.Installed ->
                    stringResource(
                        when {
                            runtime.linuxStopped -> R.string.hub_status_stopped
                            runtime.linuxRunning -> R.string.hub_status_running
                            else -> R.string.hub_status_starting
                        },
                    )
                is LinuxState.Installing -> {
                    val pct = linuxState.progress?.let { (it * 100).toInt() }
                    if (pct != null) stringResource(R.string.hub_status_installing_pct, pct) else stringResource(R.string.hub_status_installing)
                }
                is LinuxState.Failed -> stringResource(R.string.hub_status_failed)
                LinuxState.Removing -> stringResource(R.string.hub_status_removing)
                LinuxState.Checking -> stringResource(R.string.settings_checking)
                LinuxState.NotInstalled -> stringResource(R.string.hub_status_not_installed)
            }
        Surface(
            onClick = onTapStatus,
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
            Row(
                Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                Box(Modifier.size(8.dp).clip(CircleShape).background(dotColor))
                Text(label, color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.labelMedium, maxLines = 1)
            }
        }
    }
}

@Composable
private fun QuickAskBar(
    runtime: Runtime,
    onRequireLinux: () -> Unit,
    onManageAgents: () -> Unit,
) {
    val context = LocalContext.current
    val speech = remember { Speech(context.applicationContext) }
    DisposableEffect(speech) { onDispose { speech.cancel() } }
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val haptics = LocalHapticFeedback.current
    var text by rememberSaveable { mutableStateOf("") }
    var focused by remember { mutableStateOf(false) }
    var agentsOpen by remember { mutableStateOf(false) }
    val linuxState by runtime.bootstrap.state.collectAsState()
    val linuxReady = linuxState == LinuxState.Installed && !runtime.linuxStopped
    val agent = runtime.agents.default
    val opensVoice = rememberOpensVoice(runtime, agent, linuxReady)

    fun send(prompt: String) {
        val p = prompt.trim()
        if (p.isEmpty()) return
        if (!linuxReady) {
            focusManager.clearFocus()
            keyboard?.hide()
            onRequireLinux()
            return
        }
        val target = runtime.agents.default
        if (target == null) {
            text = p
            onManageAgents()
            return
        }
        runtime.terminal("${agentInvocation(target.bin, p)}; exec bash", target.name, target)
        text = ""
        focusManager.clearFocus()
        keyboard?.hide()
    }

    var sendWhenDone by remember { mutableStateOf(false) }

    fun listen(hold: Boolean) {
        focusManager.clearFocus()
        keyboard?.hide()
        sendWhenDone = hold
        val typed = text
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        speech.start(hold) { heard ->
            val full = listOf(typed, heard).filter { it.isNotBlank() }.joinToString(" ") { it.trim() }
            if (sendWhenDone && heard.isNotEmpty()) send(full) else text = full
        }
    }

    val permission =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) listen(hold = false)
        }

    fun talk(hold: Boolean) {
        if (!linuxReady) return onRequireLinux()
        if (context.hasPermission(Manifest.permission.RECORD_AUDIO)) {
            listen(hold)
        } else {
            permission.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    fun tapMic() {
        val talker = agent?.takeIf { linuxReady && runtime.voice.opensFor(it) } ?: return talk(hold = false)
        runtime.voice.prefer(talker)
        runtime.openVoice()
    }

    BackHandler(enabled = speech.listening) { speech.cancel() }

    val listening = speech.listening
    val level = remember { Animatable(0f) }
    LaunchedEffect(speech, listening) {
        snapshotFlow { if (listening) speech.level else 0f }.collectLatest { level.animateTo(it) }
    }
    val focusRequester = remember { FocusRequester() }

    Column(
        Modifier
            .fillMaxWidth()
            .pointerInput(Unit) {
                detectTapGestures {
                    focusRequester.requestFocus()
                    keyboard?.show()
                }
            }.padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 10.dp),
    ) {
        speech.error?.takeIf { !listening }?.let {
            Surface(
                Modifier
                    .layout { measurable, constraints ->
                        val p = measurable.measure(constraints)
                        layout(p.width, 0) { p.placeRelative(0, -p.height - 6.dp.roundToPx()) }
                    }.clickable { speech.error = null },
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.errorContainer,
            ) {
                Text(it, Modifier.padding(horizontal = 12.dp, vertical = 6.dp), color = MaterialTheme.colorScheme.onErrorContainer, style = MaterialTheme.typography.bodySmall)
            }
        }
        val activeBorder = if (listening) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
        Box {
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = PromptBarHeight)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh, CircleShape)
                    .then(if (listening || focused) Modifier.border(1.5.dp, activeBorder, CircleShape) else Modifier)
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val chipBg = if (agent == null) MaterialTheme.colorScheme.surfaceContainerHighest else MaterialTheme.colorScheme.secondaryContainer
                val chipFg = if (agent == null) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSecondaryContainer
                val chipAngle by animateFloatAsState(
                    targetValue = if (agentsOpen) 180f else 0f,
                    animationSpec = spring(stiffness = Spring.StiffnessMedium),
                    label = "agentChipChevron",
                )
                Row(
                    Modifier
                        .clip(CircleShape)
                        .background(chipBg)
                        .clickable {
                            if (!linuxReady) {
                                onRequireLinux()
                            } else if (agent == null) {
                                onManageAgents()
                            } else {
                                agentsOpen = !agentsOpen
                            }
                        }.padding(start = 12.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(agent?.bin ?: stringResource(R.string.prompt_agent), color = chipFg, style = MaterialTheme.typography.labelLarge)
                    Icon(
                        Icons.ChevronDown,
                        contentDescription = null,
                        modifier = Modifier.padding(start = 2.dp).size(16.dp).rotate(chipAngle),
                        tint = chipFg,
                    )
                }
                val shown = if (listening) speech.text else text
                BasicTextField(
                    value = shown,
                    onValueChange = {
                        if (!listening) text = it
                        speech.error = null
                    },
                    readOnly = listening,
                    maxLines = 4,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                        color = if (listening) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                        textDirection = Mono.textDirection,
                        textAlign = Mono.textAlign,
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = { send(text) }),
                    modifier =
                        Modifier
                            .weight(1f)
                            .padding(horizontal = 10.dp)
                            .focusRequester(focusRequester)
                            .onFocusChanged { focused = it.isFocused }
                            .onPreviewKeyEvent { e ->
                                if (e.type == KeyEventType.KeyDown && e.key == Key.Enter && !e.isShiftPressed) {
                                    send(text)
                                    true
                                } else {
                                    false
                                }
                            },
                    decorationBox = { inner ->
                        Box(Modifier.padding(vertical = 10.dp)) {
                            if (shown.isEmpty()) {
                                val hint =
                                    when {
                                        listening -> stringResource(R.string.prompt_listening)
                                        !linuxReady || agent == null -> stringResource(R.string.hub_prompt_no_agent)
                                        else -> stringResource(R.string.prompt_hint_ask, agent.bin)
                                    }
                                Text(hint, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            inner()
                        }
                    },
                )
                AnimatedVisibility(
                    visible = text.isNotBlank() && !listening,
                    enter = fadeIn(tween(150)) + scaleIn(initialScale = 0.8f),
                    exit = fadeOut(tween(120)) + scaleOut(targetScale = 0.8f),
                ) {
                    Box(
                        Modifier
                            .padding(end = 4.dp)
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary)
                            .clickable { send(text) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Send, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onPrimary)
                    }
                }
                MicButton(
                    listening = listening,
                    voice = opensVoice,
                    onTap = { if (speech.listening) speech.stop() else tapMic() },
                    onHold = { talk(hold = true) },
                    onRelease = { if (speech.listening) speech.stop() },
                    onCancel = {
                        speech.cancel()
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    },
                )
            }
            if (agentsOpen) AgentsMenu(runtime, onDismiss = { agentsOpen = false }, onManage = onManageAgents)
            if (listening) {
                val accent = MaterialTheme.colorScheme.primary
                Box(
                    Modifier.matchParentSize().clip(CircleShape).drawBehind {
                        val h = 3.dp.toPx()
                        drawRect(accent, Offset(0f, size.height - h), Size(size.width * (0.05f + 0.95f * level.value), h))
                    },
                )
            }
        }
    }
}

@Composable
private fun SystemTab(
    runtime: Runtime,
    section: SystemSection,
    onSelectSection: (SystemSection) -> Unit,
) {
    val linuxState by runtime.bootstrap.state.collectAsState()
    val installed = linuxState == LinuxState.Installed
    val ready = installed && !runtime.linuxStopped

    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Spacer(Modifier.height(12.dp))
        Text(
            stringResource(R.string.tab_system),
            Modifier.padding(horizontal = 4.dp),
            color = MaterialTheme.colorScheme.onSurface,
            style = MaterialTheme.typography.headlineSmall,
        )
        Spacer(Modifier.height(12.dp))
        ExpressiveSegmentedRow(
            options = SystemSection.entries.map { stringResource(it.label) },
            selected = section.ordinal,
            onSelect = { onSelectSection(SystemSection.entries[it]) },
        )
        Spacer(Modifier.height(12.dp))
        AnimatedContent(
            targetState = section,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            transitionSpec = {
                val forward = targetState.ordinal >= initialState.ordinal
                val slide = spring<androidx.compose.ui.unit.IntOffset>(stiffness = Spring.StiffnessMediumLow)
                (slideInHorizontally(slide) { w -> if (forward) w / 8 else -w / 8 } + fadeIn(tween(180)))
                    .togetherWith(slideOutHorizontally(slide) { w -> if (forward) -w / 8 else w / 8 } + fadeOut(tween(140)))
            },
            label = "sysSectionTransition",
        ) { currentSection ->
            when (currentSection) {
                SystemSection.Agents ->
                    if (ready) {
                        AgentsListContent(
                            runtime = runtime,
                            onOpen = { agent -> runtime.terminal(agent.command, agent.name, agent) },
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        LinuxScreenContent(runtime, Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 16.dp))
                    }
                SystemSection.Apps ->
                    if (ready) {
                        LinuxAppsListContent(runtime, Modifier.fillMaxSize())
                    } else {
                        LinuxScreenContent(runtime, Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 16.dp))
                    }
                SystemSection.Packages ->
                    if (ready) {
                        PackagesListContent(runtime, Modifier.fillMaxSize())
                    } else {
                        LinuxScreenContent(runtime, Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 16.dp))
                    }
                SystemSection.Linux ->
                    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 20.dp)) {
                        if (ready) {
                            SetupUpdates(runtime)
                            UpdatesBox(runtime, linux = true)
                        }
                        LinuxScreenContent(runtime, Modifier.fillMaxWidth())
                    }
            }
        }
    }
}

@Composable
private fun SettingsTab(
    runtime: Runtime,
    onOpenSubpage: (SettingsPage) -> Unit,
) {
    val context = LocalContext.current
    var localNetworkMissing by remember { mutableStateOf(LocalNetwork.missing(context)) }
    val askLocalNetwork = rememberAskPermission(LocalNetwork.PERMISSION) { localNetworkMissing = !it }
    LifecycleResumeEffect(Unit) {
        localNetworkMissing = LocalNetwork.missing(context)
        onPauseOrDispose {}
    }
    val pickedLanguage by AppLanguage.language.collectAsState()
    val phoneLanguage = stringResource(R.string.settings_language_phone)
    val languageLabel = { tag: String? -> tag?.let(AppLanguage::name) ?: phoneLanguage }
    var languageOpen by remember { mutableStateOf(false) }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .animateContentSize(spring(stiffness = Spring.StiffnessMediumLow))
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Text(
            stringResource(R.string.settings_title),
            Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
            color = MaterialTheme.colorScheme.onSurface,
            style = MaterialTheme.typography.headlineSmall,
        )
        AppearanceAndTerminalSettings(
            runtime = runtime,
            onBrowse = { onOpenSubpage(SettingsPage.Themes) },
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(20.dp))
        Text(
            stringResource(R.string.settings_app_heading),
            Modifier.padding(bottom = 8.dp),
            color = MaterialTheme.colorScheme.primary,
            style = MaterialTheme.typography.titleSmall,
        )
        val extraNetwork = if (localNetworkMissing) 1 else 0
        val total = 4 + extraNetwork
        var rowIndex = 0
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            val languageChevronAngle by animateFloatAsState(
                targetValue = if (languageOpen) 180f else 0f,
                animationSpec = spring(stiffness = Spring.StiffnessMedium),
                label = "langChevron",
            )
            GroupedCard(rowIndex++, total, onClick = { languageOpen = !languageOpen }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(stringResource(R.string.settings_language), color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleMedium)
                        Text(languageLabel(pickedLanguage), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                    }
                    Box {
                        Icon(
                            Icons.ChevronDown,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp).rotate(languageChevronAngle),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (languageOpen) {
                            ChoicePopup(
                                listOf(null) + AppLanguage.supported,
                                pickedLanguage,
                                BelowAnchorEnd,
                                onDismiss = { languageOpen = false },
                                onPick = { AppLanguage.pick(context, it) },
                                label = languageLabel,
                            )
                        }
                    }
                }
            }
            if (localNetworkMissing) {
                SettingsRowCard(
                    index = rowIndex++,
                    count = total,
                    title = stringResource(R.string.settings_local_network),
                    subtitle = stringResource(R.string.settings_local_network_subtitle),
                    onClick = askLocalNetwork,
                )
            }
            SettingsRowCard(
                index = rowIndex++,
                count = total,
                title = stringResource(R.string.settings_permissions),
                subtitle = stringResource(R.string.settings_permissions_subtitle),
                onClick = { onOpenSubpage(SettingsPage.Permissions) },
            )
            SettingsRowCard(
                index = rowIndex++,
                count = total,
                title = stringResource(R.string.settings_android),
                subtitle = stringResource(R.string.settings_android_subtitle),
                onClick = { context.startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) },
            )
            SettingsRowCard(
                index = rowIndex,
                count = total,
                title = stringResource(R.string.settings_licenses),
                subtitle = stringResource(R.string.settings_licenses_subtitle),
                onClick = { onOpenSubpage(SettingsPage.Licenses) },
            )
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun SettingsRowCard(
    index: Int,
    count: Int,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    GroupedCard(index, count, onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleMedium)
                Text(subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            }
            Icon(Icons.ChevronRight, contentDescription = null, modifier = Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
