package dev.archagents

import android.app.ActivityManager
import android.content.ComponentCallbacks
import android.content.Context
import android.content.res.Configuration
import android.content.Intent
import android.net.Uri
import android.util.Log
import android.view.KeyEvent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.graphics.ImageBitmap
import dev.archagents.linux.AGENTS
import dev.archagents.linux.Agent
import dev.archagents.linux.AgentStore
import dev.archagents.linux.AirPods
import dev.archagents.linux.AudioBridge
import dev.archagents.linux.Bootstrap
import dev.archagents.linux.EDIT_COMMAND
import dev.archagents.linux.FILES_COMMAND
import dev.archagents.linux.TERMINAL_COMMAND
import dev.archagents.linux.VOICE_COMMAND
import dev.archagents.linux.Gpu
import dev.archagents.linux.LinuxApp
import dev.archagents.linux.LinuxAppCatalog
import dev.archagents.linux.LinuxDns
import dev.archagents.linux.LinuxState
import dev.archagents.linux.OpenBridge
import dev.archagents.linux.PhoneBridge
import dev.archagents.linux.PhoneCalendar
import dev.archagents.linux.PhoneLocation
import dev.archagents.linux.Pacman
import dev.archagents.linux.Proot
import dev.archagents.linux.SessionBus
import dev.archagents.linux.SystemUpdates
import dev.archagents.linux.LauncherFont
import dev.archagents.linux.TerminalFont
import dev.archagents.linux.bundledIcons
import dev.archagents.linux.defaultApps
import dev.archagents.linux.rootFlags
import dev.archagents.linux.matches
import dev.archagents.linux.run
import dev.archagents.linux.shellQuote
import dev.archagents.storage.LauncherData
import dev.archagents.storage.PhoneFolders
import dev.archagents.theme.Style
import dev.archagents.theme.StyleStore
import dev.archagents.theme.ThemeStore
import dev.archagents.ui.KeyboardBridge
import dev.archagents.voice.Speaker
import dev.archagents.voice.VoiceSession
import dev.archagents.ui.terminal.TerminalWindows
import dev.archagents.terminal.TerminalLibrary
import dev.archagents.ui.WindowManager
import dev.archagents.ui.widget.WidgetUpdater
import dev.archagents.upgrade.Provisioner
import dev.archagents.wayland.AndroidClipboard
import dev.archagents.wayland.GuestImages
import dev.archagents.wayland.OutputInfo
import dev.archagents.wayland.WaylandServer
import dev.archagents.wayland.XdgToplevel
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import kotlin.concurrent.thread

class Runtime(
    private val context: Context,
) {
    val proot = Proot(context)
    val wm = WindowManager()
    val server = WaylandServer(proot.waylandSocket.path, wm).also { wm.server = it }
    private val guestImages = GuestImages(context, File(proot.tmpDir, "clipboard"), proot::guestPath)
    val keyboard = KeyboardBridge(wm, guestImages)
    val style = StyleStore(context)
    val terminalFont = TerminalFont(proot, style)
    val launcherFont = LauncherFont(proot, style, context.resources).also { it.restore() }
    val linuxApps = LinuxAppCatalog(context, proot)
    val themes = ThemeStore(context, proot, style, isLinux = { linux }, onConfigChanged = ::syncGuest)
    private val audio = AudioBridge(proot)
    private val sessionBus = SessionBus(proot)
    private val openBridge = OpenBridge(context, proot, onOpenFiles = ::openFiles, onOpenVoice = ::openVoice, onEdit = ::edit)
    val agents = AgentStore(proot, text = { id, arg -> context.getString(id, arg) }, onChanged = ::syncGuest)
    val pacman = Pacman(context, proot)

    private val scope =
        CoroutineScope(SupervisorJob() + Dispatchers.Main + CoroutineExceptionHandler { _, e -> Log.e(TAG, "background job failed", e) })

    val location = PhoneLocation(context)

    val calendar = PhoneCalendar(context)

    val airpods = AirPods(context, scope)

    val phoneFolders = PhoneFolders(context)

    /** `omalauncher` in the guest; `phone` is its old name. */
    private val phoneBridge by lazy { PhoneBridge(context, proot, location, calendar, { airpods }, phoneFolders, scope) }

    val speaker = Speaker(context)

    private var voiceInitialized by mutableStateOf(false)
    private val voiceSession =
        lazy {
            voiceInitialized = true
            VoiceSession(context, proot, agents, speaker)
        }
    val voice by voiceSession

    init {
        agents.release = { agent -> voiceSession.isInitialized() && voice.release(agent.bin) }
    }
    val updates = SystemUpdates(proot, pacman, agents)

    val launcherUpdates = LauncherUpdates(context)
    val gpu = Gpu(context, proot, pacman)

    private val dns = LinuxDns(context, proot.rootfs)

    private val launcherFiles = Provisioner(proot.filesDir, LauncherData.LAUNCHER_MANIFEST, listOf(style::managed))

    private val provisioner: Provisioner =
        Provisioner(
            proot.filesDir,
            LauncherData.GUEST_MANIFEST,
            listOf(
                { defaultApps(proot.applications) },
                { rootFlags(proot.home) },
                { bundledIcons(context, proot.home) },
                openBridge::managed,
                { phoneBridge.managed() },
                proot::managed,
                pacman::managed,
                agents::managed,
                themes::managed,
            ),
        )
    val bootstrap = Bootstrap(context, proot, agents, pacman, provisioner)

    val terminalWindows = TerminalWindows(proot, scope)
    private val widgetUpdater = WidgetUpdater(context, this, scope)
    private var started = false
    private var prepared = false

    private val prefs = LauncherData.prefs(context)

    /** Installs from before Linux was optional count as done. */
    var launcherReady by mutableStateOf(prefs.getBoolean(SETUP_DONE, false) || bootstrap.wanted)
        private set

    private var linux by mutableStateOf(false)

    private var linuxReadyForLaunch by mutableStateOf(false)

    val linuxRunning get() = linux

    private var linuxJob: Job? = null

    var linuxStopped by mutableStateOf(prefs.getBoolean(LINUX_STOPPED, false))
        private set

    private fun saveStopped(stopped: Boolean) {
        linuxStopped = stopped
        prefs.edit().putBoolean(LINUX_STOPPED, stopped).apply()
    }

    init {
        proot.stopped = linuxStopped
        // Saved, so removing Linux later doesn't bring the first-run screen back.
        if (launcherReady) prefs.edit().putBoolean(SETUP_DONE, true).apply()
        // Android's share sheet lists Linux only while it's installed; ShareInActivity's alias starts off
        scope.launch {
            bootstrap.state.collect { state ->
                when (state) {
                    LinuxState.Installed -> ShareInActivity.listedInShareSheet(context, true)
                    LinuxState.NotInstalled, LinuxState.Removing -> ShareInActivity.listedInShareSheet(context, false)
                    else -> Unit
                }
            }
        }
        themes.loadPalette()
        style.onExternalChange = { old, new ->
            val changed = new.changed(old)
            if (Style.THEME.key in changed || Style.BACKGROUND.key in changed) scope.launch { themes.followStyle() }
        }
        scope.launch {
            snapshotFlow { style.style[Style.TERMINAL_FONT] to style.style[Style.TERMINAL_TEXT] }.drop(1).collect { terminalFont.write() }
        }
        scope.launch {
            snapshotFlow { style.style[Style.FONT] }.drop(1).collect { launcherFont.apply() }
        }
        keyboard.onShortcut = { code ->
            when (code) {
                KeyEvent.KEYCODE_ENTER -> true.also { terminal(null, "Terminal") }
                KeyEvent.KEYCODE_W -> wm.focused?.let { wm.close(it) } != null
                else -> false
            }
        }
        wm.created = { window -> if (followsTerminalFont(window.appId)) terminalFont.track(window) }
        wm.focusGained = { window -> wm.zoom(window, terminalFont.catchUp(window)) }
        wm.openAppWindow = { handle ->
            // Recents shows the activity's manifest label, not the task description's: hence the aliases in the manifest.
            val window = wm.windowByHandle(handle)
            val name = window?.let { displayName(it.appId, it.title) }
            val isTerminal = window?.appId in PLAIN_TERMINAL_APP_IDS
            openWindowTask(name, agentOf(window?.appId.orEmpty(), name), "omarchy://window/$handle", isTerminal = isTerminal)
        }
    }

    private fun openWindowTask(
        name: String?,
        agent: Agent?,
        uri: String,
        isTerminal: Boolean = false,
    ) {
        val activity =
            when {
                isTerminal || name == "Terminal" -> "TerminalWindow"
                name == "btop" -> "BtopWindow"
                else -> agent?.windowAlias ?: "LinuxWindowActivity"
            }
        InstantActivity.startInstantly(
            context,
            Intent()
                .setClassName(context, "dev.archagents.$activity")
                .setData(Uri.parse(uri))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_DOCUMENT or Intent.FLAG_ACTIVITY_MULTIPLE_TASK),
        )
    }

    fun start() {
        if (started) return
        started = true
        widgetUpdater.start()
        scope.launch {
            withContext(Dispatchers.IO) {
                launcherFiles.sync()
                agents.load()
            }
            if (bootstrap.wanted) scope.launch { linuxApps.refresh() } else linuxApps.listed = true
            themes.load()
            style.start()
            if (launcherReady) scope.launch { themes.ensureRelease() }
            when {
                !bootstrap.wanted -> bootstrap.run()
                linuxStopped && bootstrap.installedWhileStopped() -> Unit
                else -> {
                    if (linuxStopped) {
                        saveStopped(false)
                        proot.stopped = false
                    }
                    runLinux { bootstrap.run() }
                }
            }
        }
    }

    fun finishWelcome() {
        prefs.edit().putBoolean(SETUP_DONE, true).apply()
        launcherReady = true
        scope.launch { themes.ensureRelease() }
    }

    fun installLinux(agents: List<Agent>) = runLinux { bootstrap.install(agents) }

    fun retryLinux() = if (linuxStopped) startLinux() else runLinux { bootstrap.run() }

    fun cancelLinux() {
        val install = linuxJob
        if (!bootstrap.cancel()) return
        linuxJob =
            scope.launch {
                install?.cancel()
                withContext(Dispatchers.IO) { proot.killAll() }
                install?.join()
                bootstrap.remove()
                setService(false)
            }
    }

    private fun runLinux(work: suspend () -> Unit) {
        if (linuxJob?.isActive == true) return
        linuxJob = scope.launch { withService(work) }
    }

    private suspend fun withService(work: suspend () -> Unit) {
        setService(true)
        withContext(Dispatchers.IO) {
            if (!prepared) {
                proot.prepare()
                prepared = true
            }
        }
        work()
        if (bootstrap.isInstalled) onLinuxReady() else setService(false)
    }

    fun stopLinux() {
        if (linuxStopped || !bootstrap.isInstalled) return
        saveStopped(true)
        val before = linuxJob
        linuxJob =
            scope.launch {
                before?.join()
                linuxReadyForLaunch = false
                linux = false
                audio.stop()
                sessionBus.stop()
                withContext(Dispatchers.IO) { proot.stop() }
                setService(false)
            }
    }

    fun startLinux() {
        if (!linuxStopped) return
        saveStopped(false)
        val before = linuxJob
        linuxJob =
            scope.launch {
                before?.join()
                proot.stopped = false
                withService { bootstrap.run() }
            }
    }

    fun removeLinux() {
        if (!bootstrap.isInstalled || linuxJob?.isActive == true) return
        linuxJob =
            scope.launch {
                linuxReadyForLaunch = false
                linux = false
                launcherFont.forget()
                audio.stop()
                sessionBus.stop()
                withContext(Dispatchers.IO) { proot.killAll() }
                bootstrap.remove()
                withContext(Dispatchers.IO) {
                    updates.forget()
                    agents.load()
                }
                gpu.turnOff()
                linuxApps.clear()
                setService(false)
                saveStopped(false)
                proot.stopped = false
            }
    }

    private fun setService(on: Boolean) {
        // Android 12+ refuses a foreground service started from the background; the work then goes on without it.
        runCatching { LinuxService.set(context, on) }.onFailure { Log.w(TAG, "cannot start the service", it) }
    }

    private fun syncGuest() {
        if (linux) provisioner.sync()
    }

    private var servicesStarted = false

    private suspend fun onLinuxReady() {
        if (linux) return
        if (!servicesStarted) {
            servicesStarted = true
            updateOutput()
            val clipboard = AndroidClipboard(context, guestImages, server::clipboardChanged)
            synchronized(server) { server.selection.system = clipboard }
            context.registerComponentCallbacks(
                object : ComponentCallbacks {
                    override fun onConfigurationChanged(newConfig: Configuration) = updateOutput()

                    @Deprecated("Deprecated in Java")
                    override fun onLowMemory() = Unit
                },
            )
            withContext(Dispatchers.IO) {
                server.start()
                proot.procShim.start()
                openBridge.start()
                phoneBridge.start()
                dns.start()
            }
        } else {
            terminalFont.write()
        }
        linux = true
        scope.launch { launcherFont.apply() }
        scope.launch { refreshApps() }
        themes.renderGuest()
        withContext(Dispatchers.IO) {
            provisioner.sync()
            audio.start()
            sessionBus.start()
            synchronized(server) { server.input.setKeymap(proot.keymap.path) }
            agents.load()
        }
        linuxReadyForLaunch = true
        refreshApps()
        withContext(Dispatchers.IO) { updates.load() }
        scope.launch {
            bootstrap.runBacklog()
            updates.check()
        }
        scope.launch { gpu.recheck() }
    }

    fun setGpu(on: Boolean) {
        if (!linux) return
        if (on) scope.launch { gpu.turnOn() } else gpu.turnOff()
    }

    fun checkUpdates() {
        if (linux) scope.launch { updates.check(force = true) }
        launcherUpdates.check(force = true)
    }

    fun updateSystem() {
        scope.launch {
            updates.updateAll()
            refreshApps()
        }
    }

    private fun updateOutput() {
        val metrics = context.resources.displayMetrics
        val mmPerPx = 25.4f / metrics.xdpi
        val scale = outputScale()
        server.updateOutput(
            OutputInfo(
                metrics.widthPixels,
                metrics.heightPixels,
                scale,
                (metrics.widthPixels * mmPerPx).toInt(),
                (metrics.heightPixels * mmPerPx).toInt(),
            ),
        )
        terminalFont.update(metrics.density, context.resources.configuration.fontScale, scale, metrics.widthPixels)
    }

    /** wl_output scales are integers. */
    private fun outputScale() =
        context.resources.displayMetrics.density
            .toInt()
            .coerceIn(1, 4)

    fun retryUpdates() {
        if (linux) scope.launch { bootstrap.runBacklog() }
    }

    private var screens = 0

    fun screenStarted() {
        if (screens++ == 0) proot.procShim.setActive(true)
        if (linux) scope.launch { updates.check() }
    }

    fun screenStopped() {
        screens = (screens - 1).coerceAtLeast(0)
        if (screens == 0) proot.procShim.setActive(false)
    }

    val appsListed get() = linuxApps.listed

    suspend fun refreshApps() {
        if (linux) linuxApps.refresh()
    }

    private val launchedNames = ConcurrentHashMap<String, String>()

    private val launchedAgents = ConcurrentHashMap<String, Agent>()

    private fun followsTerminalFont(appId: String) =
        when {
            appId == "foot" -> true
            launchedNames.containsKey(appId) -> !terminalFont.hasOwnSize(appId)
            else -> false
        }

    fun terminal(
        command: String?,
        name: String,
        agent: Agent? = null,
    ) {
        if (!linux) {
            openLinuxSetup()
            return
        }
        if (builtInTerminal) {
            val runs = agent ?: AGENTS.firstOrNull { it.name == name }
            val window = terminalWindows.add(command, name, runs, terminalFont.sizeOf(command))
            openWindowTask(name, runs, "omarchy://${TerminalWindows.HOST}/${window.id}", isTerminal = command == null && runs == null)
            return
        }
        val appId =
            if (command == null && agent == null) {
                "archagents.terminal"
            } else {
                val slug = if (agent == null || agent.name == name) name else "${agent.bin} $name"
                val clean = slug.lowercase().replace(Regex("[^a-z0-9]+"), "-").trim('-')
                "omarchy." + clean.ifEmpty { "term" }
            }
        launchedNames[appId] = name
        if (agent != null) launchedAgents[appId] = agent
        val args = command?.let { " -e bash -c " + shellQuote(it) }.orEmpty()
        launch("foot --app-id=$appId${terminalFont.optionFor(appId, command)}$args")
    }

    private val builtInTerminal get() = style.style[Style.TERMINAL_BUILT_IN] && TerminalLibrary.available

    fun launch(app: LinuxApp) {
        if (app.exec == FILES_COMMAND) return openFiles()
        if (app.exec == EDIT_COMMAND) return edit()
        if (app.exec == VOICE_COMMAND) return openVoice()
        if (app.terminal) return terminal(app.exec, app.name)
        if (app.exec == TERMINAL_COMMAND && builtInTerminal) return terminal(null, app.name)
        // Single-instance apps exit on a second launch, showing nothing. Quickshell apps (App Finder) all share the
        // app_id org.quickshell; their window title is their name.
        wm.appWindows
            .firstOrNull { (it.appId.isNotEmpty() && app.matches(it.appId)) || it.title.equals(app.name, ignoreCase = true) }
            ?.let { if (bringToFront(it)) return }
        launchApp(app.exec)
    }

    private fun bringToFront(window: XdgToplevel): Boolean {
        val handle = wm.handleOf(window) ?: return false
        val task =
            context.getSystemService(ActivityManager::class.java).appTasks.firstOrNull {
                runCatching { it.taskInfo?.baseIntent?.data?.lastPathSegment }.getOrNull() == handle
            } ?: return false
        return runCatching { task.moveToFront() }.isSuccess
    }

    fun displayName(
        appId: String,
        title: String,
    ): String {
        launchedNames[appId]?.let { return it }
        linuxApps.apps.firstOrNull { it.matches(appId) }?.let { return it.name }
        return title.ifEmpty { appId.ifEmpty { context.getString(R.string.home_linux_window) } }
    }

    fun agentOf(
        appId: String,
        name: String?,
    ): Agent? = launchedAgents[appId] ?: AGENTS.firstOrNull { it.name == name }

    fun iconNamed(name: String): ImageBitmap? = linuxApps.apps.firstOrNull { it.name == name }?.let { linuxApps.icons[it.id] }

    fun openLinuxSetup() {
        context.startActivity(MainActivity.launchIntent(context, tab = "system", section = "linux"))
    }

    fun openAgents() {
        context.startActivity(MainActivity.launchIntent(context, tab = "system", section = "agents"))
    }

    fun voiceStateOrNull(): Pair<VoiceSession.Phase, Agent?>? =
        if (voiceInitialized && voiceSession.isInitialized()) voice.phase to voice.agent else null

    fun hasOpenTerminal(): Boolean =
        terminalWindows.findTerminal() != null || wm.appWindows.any { it.appId in PLAIN_TERMINAL_APP_IDS }

    fun activeAgentBins(): Set<String> {
        val bins = LinkedHashSet<String>()
        terminalWindows.allOpen().mapNotNullTo(bins) { it.agent?.bin }
        wm.appWindows.mapNotNullTo(bins) { agentOf(it.appId, displayName(it.appId, it.title))?.bin }
        return bins
    }

    fun openSessionCount(): Int = terminalWindows.allOpen().size + wm.appWindows.size

    fun singleOpenAgentName(): String? {
        val openBuiltIn = terminalWindows.allOpen()
        val openWayland = wm.appWindows
        if (openBuiltIn.size + openWayland.size != 1) return null
        openBuiltIn.firstOrNull()?.let { return it.agent?.name ?: it.name }
        val w = openWayland.firstOrNull() ?: return null
        val name = displayName(w.appId, w.title)
        return agentOf(w.appId, name)?.name ?: name
    }

    private fun bringTaskBySegment(segment: String): Boolean {
        val task =
            context.getSystemService(ActivityManager::class.java).appTasks.firstOrNull {
                runCatching { it.taskInfo?.baseIntent?.data?.lastPathSegment }.getOrNull() == segment
            } ?: return false
        return runCatching { task.moveToFront() }.isSuccess
    }

    fun focusOpenAgent(bin: String): Boolean {
        terminalWindows.findByAgent(bin)?.let { if (bringTaskBySegment(it.id)) return true }
        val wayland = wm.appWindows.firstOrNull { agentOf(it.appId, displayName(it.appId, it.title))?.bin == bin }
        if (wayland != null && bringToFront(wayland)) return true
        return false
    }

    fun focusOpenTerminal(): Boolean {
        terminalWindows.findTerminal()?.let { if (bringTaskBySegment(it.id)) return true }
        val wayland = wm.appWindows.firstOrNull { it.appId in PLAIN_TERMINAL_APP_IDS }
        if (wayland != null && bringToFront(wayland)) return true
        return false
    }

    suspend fun ensureLinuxRunning(): Boolean {
        if (!bootstrap.wanted) return false
        if (linuxReadyForLaunch) return true
        start()
        if (linuxStopped) startLinux()
        withTimeoutOrNull(25_000L) {
            combine(snapshotFlow { linuxReadyForLaunch }, bootstrap.state) { ready, boot ->
                ready || boot is LinuxState.Failed || boot == LinuxState.NotInstalled
            }.first { it }
        }
        return linuxReadyForLaunch
    }

    fun openVoice() {
        InstantActivity.startInstantly(context, Intent(context, VoiceActivity::class.java))
    }

    fun openFiles(path: String? = null) {
        InstantActivity.startInstantly(context, Intent(context, FilesActivity::class.java).putExtra(FilesActivity.EXTRA_PATH, path))
    }

    fun edit(
        path: String? = null,
        done: String? = null,
    ) {
        InstantActivity.startInstantly(context, EditorActivity.intent(context, path, done))
    }

    fun launch(
        command: String,
        onExit: () -> Unit = {},
    ) = start(command, keepChildren = false, onExit)

    /** Some apps' commands only start the app and exit. */
    fun launchApp(command: String) = start(command, keepChildren = true) {}

    private fun start(
        command: String,
        keepChildren: Boolean,
        onExit: () -> Unit,
    ) {
        if (!linux) {
            openLinuxSetup()
            onExit()
            return
        }
        val name = LogText.command(command)
        Log.i(TAG, "launch: $name")
        thread(name = "guest-launch", isDaemon = true) {
            var lines = 0
            val code =
                runCatching {
                    proot.run("exec $command", keepChildren) {
                        lines++
                        if (BuildConfig.DEBUG) Log.i(TAG, "[${command.take(24)}] $it")
                    }
                }.getOrElse { -1 }
            Log.i(TAG, "exited $code: $name, $lines lines of output")
            onExit()
        }
    }

    companion object {
        private const val TAG = "runtime"
        private const val SETUP_DONE = "setup_done"
        private const val LINUX_STOPPED = "linux_stopped"
        private val PLAIN_TERMINAL_APP_IDS = setOf("foot", "omarchy.terminal", "archagents.terminal")
    }
}
