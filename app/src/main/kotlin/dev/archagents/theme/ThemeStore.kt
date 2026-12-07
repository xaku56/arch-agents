package dev.archagents.theme

import android.content.Context
import android.util.Log
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import dev.archagents.linux.Proot
import dev.archagents.storage.LauncherData
import dev.archagents.system.assetText
import dev.archagents.ui.Palette
import dev.archagents.upgrade.appStamp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File

private const val TAG = "themes"

class BundledTheme(
    val name: String,
    val colors: Map<String, String>,
) {
    val title get() = titleOf(name)
}

/** The guest sees the themes where Omarchy keeps them (~/.local/share/omarchy/themes). */
class ThemeStore(
    private val context: Context,
    proot: Proot,
    private val style: StyleStore,
    private val isLinux: () -> Boolean,
    private val onConfigChanged: () -> Unit,
) {
    private val release = OmarchyRelease(LauncherData.omarchyDir(context))
    private val dirs = themeDirs(context)
    private val guest = GuestThemeConfig(proot, release.dir)
    private val prefs = prefs(context)

    var themes by mutableStateOf<List<OmarchyTheme>>(emptyList())
        private set
    var current by mutableStateOf<OmarchyTheme?>(null)
        private set
    var activeColors by mutableStateOf<Map<String, String>>(emptyMap())
        private set
    var background by mutableStateOf<File?>(null)
        private set

    /** Written by scripts/fetch-theme-colors.sh. */
    val bundled: List<BundledTheme> by lazy {
        context.assets.list("themes").orEmpty().sorted().map { file ->
            val text = context.assetText("themes/$file")
            BundledTheme(file.removeSuffix(".toml"), ThemeColors.resolve(ThemeColors.parse(text)))
        }
    }

    val choices: List<BundledTheme> by derivedStateOf {
        val own = themes.filter { it.own != null }.associateBy { it.name }
        bundled.map { b -> own[b.name]?.let { BundledTheme(it.name, it.colors) } ?: b } +
            own.values.filter { t -> bundled.none { it.name == t.name } }.map { BundledTheme(it.name, it.colors) }
    }

    /*
     * style.toml is the one record of the theme and background. What the user
     * does here ([pick], [apply], [applyCustom]) changes the style, then shows
     * it; showing ([applyPicked], [show]) never writes it, so following an
     * edit of the file can't write over that edit.
     */

    val picked get() = style.style[Style.THEME] ?: DEFAULT_THEME

    fun pick(theme: BundledTheme) {
        activeColors = theme.colors
        Palette.apply(theme.colors)
        style.update { it.with(Style.THEME, theme.name).with(Style.BACKGROUND, null).with(Style.DYNAMIC_COLOR, false) }
        val installed = themes.firstOrNull { it.name == theme.name }
        if (installed != null) {
            scope.launch { show(installed, installed.backgrounds().firstOrNull()) }
        } else {
            current = null
            if (isLinux()) scope.launch { renderGuestColors(theme.name, theme.colors) }
        }
    }

    fun customColors(): Map<String, String> =
        buildCustomThemeColors(
            bg = style.style[Style.CUSTOM_BG],
            surface = style.style[Style.CUSTOM_SURFACE],
            fg = style.style[Style.CUSTOM_FG],
            accent = style.style[Style.CUSTOM_ACCENT],
        )

    fun applyCustom(
        bg: String,
        surface: String,
        fg: String,
        accent: String,
    ) {
        val b = normalizePaletteHex(bg, Style.CUSTOM_BG.default)
        val s = normalizePaletteHex(surface, Style.CUSTOM_SURFACE.default)
        val f = normalizePaletteHex(fg, Style.CUSTOM_FG.default)
        val a = normalizePaletteHex(accent, Style.CUSTOM_ACCENT.default)
        val colors = buildCustomThemeColors(b, s, f, a)
        val resolvedSurface = colors["lighter_background"] ?: s
        val resolvedFg = colors["foreground"] ?: f
        current = null
        activeColors = colors
        Palette.apply(colors)
        style.update {
            it
                .with(Style.CUSTOM_BG, b)
                .with(Style.CUSTOM_SURFACE, resolvedSurface)
                .with(Style.CUSTOM_FG, resolvedFg)
                .with(Style.CUSTOM_ACCENT, a)
                .with(Style.THEME, CUSTOM_THEME)
                .with(Style.BACKGROUND, null)
                .with(Style.DYNAMIC_COLOR, false)
        }
        if (isLinux()) scope.launch { renderGuestColors(CUSTOM_THEME, colors) }
    }

    private suspend fun renderGuestColors(
        name: String,
        colors: Map<String, String>,
    ) {
        withContext(Dispatchers.IO) {
            runCatching {
                guest.renderColors(name, colors)
                prefs.edit().putString(RENDERED_BY, appStamp(context)).apply()
                onConfigChanged()
                guest.recolorColors(colors)
            }.onFailure { Log.e(TAG, "theme $name not written to the guest", it) }
        }
    }

    suspend fun applyPicked(): Boolean {
        val theme = themes.firstOrNull { it.name == picked } ?: return false
        val backgrounds = theme.backgrounds()
        val bgName = style.style[Style.BACKGROUND]
        val bg = bgName?.let(theme::backgroundNamed)
        if (bgName != null && bg == null) style.report("background: \"$bgName\" isn't one of ${theme.name}'s backgrounds; showing its first")
        val target = bg ?: backgrounds.firstOrNull()
        when {
            theme.name != current?.name || theme.colors != current?.colors -> show(theme, target)
            target != background -> showBackground(target)
        }
        return true
    }

    fun loadPalette() {
        if (picked == CUSTOM_THEME) {
            val colors = customColors()
            activeColors = colors
            Palette.apply(colors)
            return
        }
        runCatching { ThemeColors.resolve(ThemeColors.parse(context.assetText("themes/$picked.toml"))) }
            .recoverCatching { checkNotNull(dirs.load(picked)).colors }
            .onSuccess {
                activeColors = it
                Palette.apply(it)
            }
    }

    fun hasCurrentRelease() = release.isCurrent()

    var loaded by mutableStateOf(false)
        private set

    suspend fun load() {
        try {
            restoreSaved()
        } finally {
            loaded = true
        }
    }

    private suspend fun restoreSaved() {
        themes = withContext(Dispatchers.IO) { scan() }
        if (picked == CUSTOM_THEME) {
            val colors = customColors()
            current = null
            activeColors = colors
            Palette.apply(colors)
            if (isLinux() && prefs.getString(RENDERED_BY, null) != appStamp(context)) {
                withContext(Dispatchers.IO) { guest.renderColors(CUSTOM_THEME, colors) }
                prefs.edit().putString(RENDERED_BY, appStamp(context)).apply()
            }
            return
        }
        val theme = themes.firstOrNull { it.name == picked } ?: return
        current = theme
        activeColors = theme.colors
        Palette.apply(theme.colors)
        if (isLinux() && prefs.getString(RENDERED_BY, null) != appStamp(context)) {
            withContext(Dispatchers.IO) { guest.render(theme) }
            prefs.edit().putString(RENDERED_BY, appStamp(context)).apply()
        }
        val bg = style.style[Style.BACKGROUND]?.let(theme::backgroundNamed) ?: theme.backgrounds().firstOrNull()
        background = bg
        if (bg != null && isLinux()) withContext(Dispatchers.IO) { runCatching { guest.linkBackground(bg) } }
    }

    suspend fun reload() {
        prefs.edit().remove(RENDERED_BY).apply()
        load()
        onConfigChanged()
    }

    suspend fun rescan() {
        themes = withContext(Dispatchers.IO) { scan() }
    }

    private fun scan(): List<OmarchyTheme> = dirs.scan { name, e -> Log.w(TAG, "bad theme $name", e) }

    private val downloading = Mutex()

    private var complete by mutableStateOf(release.isCurrent())

    /** Bundled by scripts/fetch-theme-colors.sh. */
    private val firstBackgrounds: Map<String, String> by lazy {
        runCatching { context.assetText("theme-backgrounds.txt").lines() }
            .getOrDefault(emptyList())
            .mapNotNull { line -> line.split(' ', limit = 2).takeIf { it.size == 2 }?.let { it[0] to it[1] } }
            .toMap()
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    private val prefetches = HashMap<String, Deferred<String?>>()

    @OptIn(ExperimentalCoroutinesApi::class)
    fun prefetch(name: String): Deferred<String?> {
        prefetches[name]?.let { if (!it.isCompleted || it.getCompleted() == null) return it }
        return scope.async(Dispatchers.IO) {
            if (complete || dirs.hasColors(name)) return@async null
            try {
                release.downloadTheme(name, firstBackgrounds[name])
                null
            } catch (e: Exception) {
                Log.e(TAG, "theme $name failed", e)
                e.message ?: e.toString()
            }
        }.also { prefetches[name] = it }
    }

    suspend fun fetchPicked(): String? {
        prefetch(picked).await()?.let { return it }
        downloading.withLock {
            themes = withContext(Dispatchers.IO) { scan() }
            applyPicked()
        }
        return null
    }

    suspend fun ensureRelease(): Boolean =
        downloading.withLock {
            if (hasCurrentRelease()) return@withLock true
            // A single-theme fetch writing into the directory the release replaces could fail the swap.
            prefetches.values.toList().forEach { it.join() }
            if (!downloadThemes()) return@withLock false
            if (current == null) applyPicked() else reload()
            true
        }

    private suspend fun downloadThemes(): Boolean =
        withContext(Dispatchers.IO) {
            try {
                val files = ReleaseFiles.parse(context.assetText(RELEASE_FILES))
                check(files.ref == OMARCHY_REF) { "$RELEASE_FILES is for ${files.ref}, rerun scripts/fetch-theme-colors.sh" }
                release.download(files, picked, dirs.user) {}
                themes = scan()
                complete = true
                true
            } catch (e: Exception) {
                Log.e(TAG, "download failed", e)
                false
            }
        }

    suspend fun apply(theme: OmarchyTheme) {
        style.update { it.with(Style.THEME, theme.name).with(Style.BACKGROUND, null).with(Style.DYNAMIC_COLOR, false) }
        show(theme, theme.backgrounds().firstOrNull())
    }

    private suspend fun show(
        theme: OmarchyTheme,
        bg: File?,
    ) {
        current = theme
        activeColors = theme.colors
        Palette.apply(theme.colors)
        showBackground(bg)
        if (!isLinux()) return
        withContext(Dispatchers.IO) {
            runCatching {
                guest.render(theme)
                prefs.edit().putString(RENDERED_BY, appStamp(context)).apply()
                onConfigChanged()
                guest.recolorTerminals(theme)
            }.onFailure { Log.e(TAG, "theme ${theme.name} not written to the guest", it) }
        }
    }

    /** The caller syncs [managed] afterwards. */
    suspend fun renderGuest() {
        val theme = current
        if (theme != null) {
            withContext(Dispatchers.IO) {
                guest.render(theme)
                background?.let(guest::linkBackground)
            }
            prefs.edit().putString(RENDERED_BY, appStamp(context)).apply()
            return
        }
        val colors = activeColors
        if (colors.isEmpty()) return
        withContext(Dispatchers.IO) {
            guest.renderColors(picked, colors)
        }
        prefs.edit().putString(RENDERED_BY, appStamp(context)).apply()
    }

    private suspend fun showBackground(file: File?) {
        background = file
        if (file != null && isLinux()) withContext(Dispatchers.IO) { guest.linkBackground(file) }
    }

    suspend fun followStyle() {
        if (picked == CUSTOM_THEME) {
            val colors = customColors()
            current = null
            activeColors = colors
            Palette.apply(colors)
            if (isLinux()) renderGuestColors(CUSTOM_THEME, colors)
            return
        }
        rescan()
        if (applyPicked()) return
        val name = picked
        val bundledTheme = bundled.firstOrNull { it.name == name }
        if (bundledTheme == null || complete) {
            style.report("theme: no theme named \"$name\" in ~/.local/share/omarchy/themes or ~/.config/omarchy/themes")
            return
        }
        activeColors = bundledTheme.colors
        Palette.apply(bundledTheme.colors)
        fetchPicked()?.let { style.report("theme: \"$name\" couldn't be downloaded: $it") }
    }

    /**
     * Guest configs for Omarchy's apps, in the current theme's colors. Before
     * [load] ran, the saved theme's: leaving them out would count as removing them.
     */
    fun managed() = guest.managed(current ?: savedTheme())

    private fun savedTheme(): OmarchyTheme? = runCatching { dirs.load(picked) }.getOrNull()

    companion object {
        /** Written by scripts/fetch-theme-colors.sh. */
        const val RELEASE_FILES = "omarchy-files.txt"

        /**
         * The Omarchy commit themes and configs come from. Changing it updates them on every install;
         * rerun scripts/fetch-theme-colors.sh after, for [RELEASE_FILES] and the bundled colors.
         */
        const val OMARCHY_REF = "ac2690cd7be4f47e4a255f5e2e78d904d436b068"

        private const val RENDERED_BY = "rendered_by"
        private const val DEFAULT_THEME = "tokyo-night"
        const val CUSTOM_THEME = "custom"

        fun prefs(context: Context) = context.getSharedPreferences("themes", Context.MODE_PRIVATE)

        private fun themeDirs(context: Context) =
            ThemeDirs(
                File(LauncherData.omarchyDir(context), "themes"),
                LauncherData.userThemesDir(context),
                LauncherData.userBackgroundsDir(context),
            )
    }
}
