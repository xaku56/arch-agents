package dev.omalauncher.ui.settings

import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.annotation.StringRes
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.omalauncher.apps.IconPack
import dev.omalauncher.R
import dev.omalauncher.Runtime
import dev.omalauncher.linux.LauncherFont
import dev.omalauncher.linux.LinuxState
import dev.omalauncher.linux.TerminalFont
import dev.omalauncher.linux.TerminalText
import dev.omalauncher.terminal.TerminalLibrary
import dev.omalauncher.theme.OmarchyTheme
import dev.omalauncher.theme.Setting
import dev.omalauncher.theme.Style
import dev.omalauncher.theme.StyleStore
import dev.omalauncher.theme.ThemeDirs
import dev.omalauncher.theme.ThemeDownload
import dev.omalauncher.theme.ThemeStore
import dev.omalauncher.theme.Toml
import dev.omalauncher.widgets.WidgetEngine
import dev.omalauncher.widgets.editWidgetCommand
import java.io.File
import kotlin.math.ceil
import kotlin.math.floor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import dev.omalauncher.ui.ActionsRow
import dev.omalauncher.ui.BelowAnchorStart
import dev.omalauncher.ui.BracketAction
import dev.omalauncher.ui.ChoicePopup
import dev.omalauncher.ui.ConfirmDialog
import dev.omalauncher.ui.Corners
import dev.omalauncher.ui.EdgeGap
import dev.omalauncher.ui.ExpressiveSegmentedRow
import dev.omalauncher.ui.Glyph
import dev.omalauncher.ui.GroupedCard
import dev.omalauncher.ui.HomeGap
import dev.omalauncher.ui.Icons
import dev.omalauncher.ui.LauncherStyle
import dev.omalauncher.ui.LeftToRight
import dev.omalauncher.ui.TextAlignEnd
import dev.omalauncher.ui.Mono
import dev.omalauncher.ui.OverlayPanel
import dev.omalauncher.ui.Palette
import dev.omalauncher.ui.PanelPadding
import dev.omalauncher.ui.TextDialog
import dev.omalauncher.ui.TextSize
import dev.omalauncher.ui.TonalAction
import dev.omalauncher.ui.bleed
import dev.omalauncher.ui.card
import dev.omalauncher.ui.decodeSampled
import dev.omalauncher.ui.frame
import dev.omalauncher.ui.groupedItemShape
import dev.omalauncher.ui.hexColor
import dev.omalauncher.ui.home.IconBadge
import dev.omalauncher.ui.home.TileLabel
import dev.omalauncher.ui.home.familiarApps
import dev.omalauncher.ui.home.icons
import dev.omalauncher.ui.home.initials
import dev.omalauncher.ui.home.showsLabel
import dev.omalauncher.ui.home.tileFrame
import dev.omalauncher.ui.home.tileIconSize
import dev.omalauncher.ui.keyStepped
import dev.omalauncher.ui.menuLongPresses
import dev.omalauncher.ui.passesKeys
import dev.omalauncher.ui.tile

@Composable
fun StyleScreen(
    runtime: Runtime,
    onDismiss: () -> Unit,
    onBrowse: () -> Unit,
    onAgent: (title: String, command: (bin: String) -> String) -> Unit,
) {
    val store = runtime.themes
    val scope = rememberCoroutineScope()
    RescanThemes(store)
    var installOpen by remember { mutableStateOf(false) }
    var removing by remember { mutableStateOf<OmarchyTheme?>(null) }
    val linux by runtime.bootstrap.state.collectAsState()
    OverlayPanel(stringResource(R.string.style_title), onDismiss) {
        Column(Modifier.verticalScroll(rememberScrollState())) {
            val style = runtime.style
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                DynamicColorCard(style)
            }
            ThemeSection(
                store,
                style,
                onBrowse = onBrowse,
                onInstall = {
                    store.clearInstallError()
                    installOpen = true
                },
                onRemove = { removing = it },
            )
            if (LauncherStyle.usesSystemWallpaper) {
                DynamicWallpaperNote()
            } else {
                store.current?.let { BackgroundSection(store, it) }
            }
            Heading(R.string.style_home_screen)
            Flag(R.string.style_icons, R.string.style_monochrome, R.string.style_colored, style, Style.MONOCHROME_ICONS)
            IconPackOption(style)
            Flag(R.string.style_home_apps, R.string.style_boxed, R.string.style_icon_only, style, Style.APP_TILES)
            Flag(R.string.style_recent_apps, R.string.style_shown, R.string.style_hidden, style, Style.RECENT_APPS)
            if (style.style[Style.RECENT_APPS]) BarFileOption(runtime, onAgent, STRIP_TEXTS)
            Flag(R.string.style_empty_page_left, R.string.style_shown, R.string.style_hidden, style, Style.EMPTY_PAGE_LEFT)
            Flag(R.string.style_empty_page_right, R.string.style_shown, R.string.style_hidden, style, Style.EMPTY_PAGE_RIGHT)
            CountOption(R.string.style_columns, Style.COLUMNS, style)
            Flag(R.string.style_pages, R.string.style_pages_one, R.string.style_pages_auto, style, Style.FORCE_SINGLE_PAGE)
            Flag(R.string.style_cover_screen, R.string.style_cover_upright, R.string.style_cover_turned, style, Style.COVER_SCREEN)
            Flag(R.string.style_unfolded, R.string.style_unfolded_own, R.string.style_unfolded_pages, style, Style.UNFOLDED_LAYOUT)
            if (style.style[Style.UNFOLDED_LAYOUT]) CountOption(R.string.style_unfolded_columns, Style.UNFOLDED_COLUMNS, style)
            NumberOption(R.string.style_corners, Corners.entries.map { it.label to it.scale.toDouble() }, Style.CORNER_SCALE, style)
            HomePreview(runtime)
            // Like Hyprland's gaps_in, gaps_out and border_size; the colors are in style.toml.
            Heading(R.string.style_widgets)
            Stepper(R.string.style_gaps_in, style, Style.GAPS_IN)
            Stepper(R.string.style_gaps_out, style, Style.GAPS_OUT)
            Stepper(R.string.style_border_width, style, Style.TILE_BORDER_WIDTH)
            NumberSlider(R.string.style_opacity, style, Style.TILE_OPACITY)
            Flag(R.string.style_frosted_glass, R.string.style_on, R.string.style_off, style, Style.TILE_FROST)
            WidgetPreview()
            Heading(R.string.style_screens)
            Stepper(R.string.style_gaps_out, style, Style.SCREEN_GAPS_OUT)
            Stepper(R.string.style_border_width, style, Style.SCREEN_BORDER_WIDTH)
            // keybar.owl reads these as gapsOut and borderWidth.
            Heading(R.string.style_keybar)
            BarFileOption(runtime, onAgent, KEYBAR_TEXTS)
            Stepper(R.string.style_gaps_out, style, Style.KEYBAR_GAPS_OUT)
            Stepper(R.string.style_border_width, style, Style.KEYBAR_BORDER_WIDTH)
            Heading(R.string.style_system_bars)
            Flag(R.string.style_status_bar, R.string.style_shown, R.string.style_hidden, style, Style.STATUS_BAR_SHOWN)
            Flag(R.string.style_bars_background, R.string.style_shown, R.string.style_hidden, style, Style.STATUS_BAR.framed, Style.NAVIGATION_BAR.framed)
            Stepper(R.string.style_border_width, style, Style.STATUS_BAR.borderWidth, Style.NAVIGATION_BAR.borderWidth)
            if (linux == LinuxState.Installed) {
                Heading(R.string.style_launcher_widgets)
                val fonts = listOf(Style.SYSTEM_FONT) + runtime.terminalFont.families
                val systemFont = stringResource(R.string.style_system_font)
                FontOption(fonts, style.style[Style.FONT], label = { if (it == Style.SYSTEM_FONT) systemFont else it }) { family ->
                    style.update { it.with(Style.FONT, family) }
                }
                TerminalSection(runtime.terminalFont, runtime.launcherFont, style)
                Text(
                    stringResource(R.string.style_more_settings, "~/${StyleStore.GUEST_DIR}/defaults.toml"),
                    Modifier.padding(top = 20.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
        if (installOpen) {
            TextDialog(
                stringResource(R.string.style_install_theme),
                "",
                stringResource(R.string.style_install),
                hint = stringResource(R.string.style_install_hint),
                onDismiss = { installOpen = false },
            ) { url ->
                installOpen = false
                scope.launch { store.install(url) }
            }
        }
        removing?.let { theme ->
            val builtIn = theme.dirs.size > 1
            ConfirmDialog(
                stringResource(R.string.style_remove_theme_title, theme.title.lowercase()),
                stringResource(if (builtIn) R.string.style_remove_theme_builtin else R.string.style_remove_deleted),
                stringResource(R.string.style_remove),
                onDismiss = { removing = null },
            ) {
                removing = null
                scope.launch { store.remove(theme) }
            }
        }
    }
}

private class BarTexts(
    val file: String,
    val stockFile: String,
    @StringRes val label: Int,
    @StringRes val removed: Int,
    @StringRes val stock: Int,
    @StringRes val edited: Int,
    @StringRes val backToStock: Int,
    @StringRes val gone: Int,
    @StringRes val restoreTitle: Int,
    @StringRes val restoreMessage: Int,
)

private val KEYBAR_TEXTS =
    BarTexts(
        WidgetEngine.KEYBAR,
        WidgetEngine.STOCK_KEYBAR,
        R.string.style_keys,
        R.string.style_keybar_removed,
        R.string.style_keybar_stock,
        R.string.style_keybar_edited,
        R.string.style_keybar_back_to_stock,
        R.string.style_keybar_gone,
        R.string.style_keybar_restore_title,
        R.string.style_keybar_restore_message,
    )

private val STRIP_TEXTS =
    BarTexts(
        WidgetEngine.STRIP,
        WidgetEngine.STOCK_STRIP,
        R.string.style_strip,
        R.string.style_strip_removed,
        R.string.style_strip_stock,
        R.string.style_strip_edited,
        R.string.style_strip_back_to_stock,
        R.string.style_strip_gone,
        R.string.style_strip_restore_title,
        R.string.style_strip_restore_message,
    )

@Composable
private fun BarFileOption(
    runtime: Runtime,
    onAgent: (title: String, command: (bin: String) -> String) -> Unit,
    texts: BarTexts,
) {
    val spec = runtime.widgets.specs.firstOrNull { it.file.name == texts.file }
    val file = File(runtime.widgets.dir, texts.file)
    val stockFile = File(runtime.widgets.dir, texts.stockFile)
    val stock = remember(spec) { spec != null && runCatching { spec.file.readBytes().contentEquals(stockFile.readBytes()) }.getOrDefault(false) }
    val scope = rememberCoroutineScope()
    var restoring by remember { mutableStateOf(false) }
    val actions = listOfNotNull(BarAction.Edit.takeIf { spec != null }, BarAction.Stock.takeIf { !stock })

    fun restore() {
        scope.launch(Dispatchers.IO) { runCatching { stockFile.copyTo(file, overwrite = true) } }
    }
    DropdownOption(
        stringResource(texts.label),
        value = {
            Text(
                stringResource(
                    when {
                        spec == null -> texts.removed
                        spec.program == null -> R.string.style_keybar_errors
                        stock -> texts.stock
                        else -> texts.edited
                    },
                ),
                color = if (spec != null && spec.program == null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.bodyMedium,
            )
        },
    ) { close ->
        val labels = mapOf(BarAction.Edit to stringResource(R.string.style_keybar_edit), BarAction.Stock to stringResource(texts.backToStock))
        ChoicePopup(actions, null, BelowAnchorStart, onDismiss = close, onPick = { action ->
            when (action) {
                BarAction.Edit -> spec?.let { onAgent("Edit ${it.name}") { bin -> editWidgetCommand(bin, it) } }
                BarAction.Stock -> if (spec == null) restore() else restoring = true
            }
        }, label = { labels.getValue(it) })
    }
    OptionHint(if (spec == null) stringResource(texts.gone, file.name) else file.name)
    if (restoring) {
        ConfirmDialog(
            stringResource(texts.restoreTitle),
            stringResource(texts.restoreMessage),
            stringResource(R.string.style_replace),
            onDismiss = { restoring = false },
        ) {
            restoring = false
            restore()
        }
    }
}

private enum class BarAction {
    Edit,
    Stock,
}

@Composable
private fun DynamicColorCard(style: StyleStore) {
    val enabled = style.style[Style.DYNAMIC_COLOR]
    Row(
        Modifier
            .padding(bottom = 8.dp)
            .card(onClick = { style.update { it.with(Style.DYNAMIC_COLOR, !enabled) } }),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f).padding(end = 12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(stringResource(R.string.style_dynamic_color), color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleMedium)
            Text(stringResource(R.string.style_dynamic_color_hint), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        }
        Switch(checked = enabled, onCheckedChange = { on -> style.update { it.with(Style.DYNAMIC_COLOR, on) } })
    }
}

@Composable
private fun DynamicWallpaperNote() {
    Box(Modifier.padding(top = 12.dp).card(12.dp)) {
        Text(
            stringResource(R.string.style_dynamic_wallpaper_note),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodySmall,
        )
    }
}

@Composable
internal fun AppearanceAndTerminalSettings(
    runtime: Runtime,
    onBrowse: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val store = runtime.themes
    val style = runtime.style
    val scope = rememberCoroutineScope()
    RescanThemes(store)
    var installOpen by remember { mutableStateOf(false) }
    var removing by remember { mutableStateOf<OmarchyTheme?>(null) }
    val linux by runtime.bootstrap.state.collectAsState()
    val installed = linux == LinuxState.Installed

    Column(modifier) {
        Heading(R.string.settings_appearance_heading)
        val hasDynamic = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
        val appearanceCount = (if (hasDynamic) 1 else 0) + 1 + (if (installed) 1 else 0)
        var appearanceIndex = 0
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            if (hasDynamic) {
                val enabled = style.style[Style.DYNAMIC_COLOR]
                GroupedCard(
                    index = appearanceIndex++,
                    count = appearanceCount,
                    onClick = { style.update { it.with(Style.DYNAMIC_COLOR, !enabled) } },
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f).padding(end = 12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(stringResource(R.string.style_dynamic_color), color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleMedium)
                            Text(stringResource(R.string.style_dynamic_color_hint), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                        }
                        Switch(checked = enabled, onCheckedChange = { on -> style.update { it.with(Style.DYNAMIC_COLOR, on) } })
                    }
                }
            }
            GroupedCard(
                index = appearanceIndex++,
                count = appearanceCount,
                padding = 16.dp,
            ) {
                ThemeSection(
                    store,
                    style,
                    bleedWidth = 16.dp,
                    onBrowse = onBrowse,
                    onInstall = {
                        store.clearInstallError()
                        installOpen = true
                    },
                    onRemove = { removing = it },
                )
            }
            if (installed) {
                LaunchedEffect(Unit) { runtime.terminalFont.refreshFamilies() }
                val fonts = listOf(Style.SYSTEM_FONT) + runtime.terminalFont.families
                val systemFont = stringResource(R.string.style_system_font)
                GroupedCard(index = appearanceIndex, count = appearanceCount) {
                    FontOption(
                        families = fonts,
                        selected = style.style[Style.FONT],
                        label = { if (it == Style.SYSTEM_FONT) systemFont else it },
                        title = stringResource(R.string.style_ui_font),
                    ) { family ->
                        style.update { it.with(Style.FONT, family) }
                    }
                }
            }
        }
        AnimatedVisibility(
            visible = installed,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
        ) {
            Column(Modifier.animateContentSize(spring(stiffness = Spring.StiffnessMediumLow))) {
                TerminalSection(runtime.terminalFont, runtime.launcherFont, style)
            }
        }
    }
    if (installOpen) {
        TextDialog(
            stringResource(R.string.style_install_theme),
            "",
            stringResource(R.string.style_install),
            hint = stringResource(R.string.style_install_hint),
            onDismiss = { installOpen = false },
        ) { url ->
            installOpen = false
            scope.launch { store.install(url) }
        }
    }
    removing?.let { theme ->
        val builtIn = theme.dirs.size > 1
        ConfirmDialog(
            stringResource(R.string.style_remove_theme_title, theme.title),
            stringResource(if (builtIn) R.string.style_remove_theme_builtin else R.string.style_remove_deleted),
            stringResource(R.string.style_remove),
            onDismiss = { removing = null },
        ) {
            removing = null
            scope.launch { store.remove(theme) }
        }
    }
}

@Composable
private fun ThemeSection(
    store: ThemeStore,
    style: StyleStore,
    bleedWidth: Dp = PanelPadding,
    onBrowse: () -> Unit,
    onInstall: () -> Unit,
    onRemove: (OmarchyTheme) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val current = store.current
    val dynamicOn = LauncherStyle.usesSystemWallpaper
    ActionsRow(Modifier.fillMaxWidth().padding(bottom = 8.dp), actions = {
        BracketAction(stringResource(R.string.style_browse), MaterialTheme.colorScheme.primary, onClick = onBrowse)
        BracketAction(stringResource(R.string.style_install), MaterialTheme.colorScheme.primary, onClick = onInstall)
    }) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(stringResource(R.string.style_theme), color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleMedium)
            Text(
                stringResource(if (dynamicOn) R.string.style_terminal_theme_dynamic_hint else R.string.style_terminal_theme_full_hint),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
    InstallStatus(store)
    if (!store.complete) {
        DownloadPrompt(store.download, partial = store.themes.isNotEmpty()) { scope.launch { store.ensureRelease() } }
        Spacer(Modifier.height(8.dp))
    }
    if (store.themes.isNotEmpty()) {
        val start = store.themes.indexOfFirst { it.name == current?.name }.coerceAtLeast(0)
        LazyRow(
            Modifier.bleed(bleedWidth),
            state = rememberLazyListState(start),
            contentPadding = PaddingValues(horizontal = bleedWidth),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(store.themes, key = { it.name }) { theme ->
                ThemeCard(theme, selected = theme.name == current?.name, Modifier.width(164.dp)) {
                    scope.launch { store.apply(theme) }
                }
            }
        }
    }
    if (current?.own != null) {
        val source = remember(current) { ThemeDirs.sourceOf(current) }
        Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                source?.label ?: stringResource(R.string.style_own_theme),
                Modifier.weight(1f),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
            if (source != null) BracketAction(stringResource(R.string.style_update), MaterialTheme.colorScheme.primary) { scope.launch { store.update(current) } }
            BracketAction(stringResource(R.string.style_remove), MaterialTheme.colorScheme.error) { onRemove(current) }
        }
    }
}

@Composable
private fun BackgroundSection(
    store: ThemeStore,
    theme: OmarchyTheme,
) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var removed by remember { mutableStateOf(0) }
    val backgrounds = remember(theme, store.background, removed) { theme.backgrounds() }
    var removing by remember { mutableStateOf<File?>(null) }
    val pickImage = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch { store.addBackground(uri) }
    }
    Heading(R.string.style_background)
    LazyRow(Modifier.bleed(PanelPadding), contentPadding = PaddingValues(horizontal = PanelPadding), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        items(backgrounds, key = { it.path }) { file ->
            Thumbnail(
                file,
                selected = file == store.background,
                modifier = Modifier.width(124.dp).aspectRatio(16f / 10f),
                onClick = { scope.launch { store.setBackground(file) } },
                onLongClick = if (theme.isExtraBackground(file)) ({ removing = file }) else null,
            )
        }
        item(key = "add") {
            Box(
                Modifier
                    .width(124.dp)
                    .aspectRatio(16f / 10f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .clickable { pickImage.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                contentAlignment = Alignment.Center,
            ) {
                Text(stringResource(R.string.style_add_image), color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
    Row(
        Modifier
            .fillMaxWidth()
            // Some phones (Android Go) have no live wallpaper picker.
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (store.liveWallpaperActive) {
            // SystemUI defers live-wallpaper color changes until the screen turns off.
            Text(
                stringResource(R.string.style_wallpaper_active),
                color = MaterialTheme.colorScheme.tertiary,
                style = MaterialTheme.typography.bodySmall,
            )
        } else {
            TonalAction(stringResource(R.string.style_wallpaper_use)) {
                runCatching { context.startActivity(store.liveWallpaperIntent()) }
            }
        }
    }
    removing?.let { file ->
        ConfirmDialog(
            stringResource(R.string.style_remove_background_title),
            stringResource(R.string.style_remove_deleted),
            stringResource(R.string.style_remove),
            onDismiss = { removing = null },
        ) {
            removing = null
            scope.launch {
                store.removeBackground(file)
                removed++
            }
        }
    }
}

@Composable
private fun TerminalSection(
    font: TerminalFont,
    launcherFont: LauncherFont,
    style: StyleStore,
) {
    LaunchedEffect(Unit) { font.refreshFamilies() }
    Heading(R.string.style_terminal)
    val hasBuiltIn = TerminalLibrary.available
    val count = (if (hasBuiltIn) 1 else 0) + 4
    var idx = 0
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        if (hasBuiltIn) {
            val foot = stringResource(R.string.style_terminal_foot)
            val own = stringResource(R.string.style_terminal_omaterminal)
            val selected = if (style.style[Style.TERMINAL_BUILT_IN]) own else foot
            GroupedCard(idx++, count) {
                DropdownOption(
                    stringResource(R.string.style_terminal_opens_in),
                    value = { Text(selected, Modifier.weight(1f, fill = false), color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.bodyMedium, maxLines = 1) },
                ) { close ->
                    ChoicePopup(listOf(foot, own), selected, BelowAnchorStart, onDismiss = close, onPick = { pick ->
                        style.update { it.with(Style.TERMINAL_BUILT_IN, pick == own) }
                    }, label = { it })
                }
                OptionHint(stringResource(R.string.style_terminal_built_in_hint))
            }
        }
        GroupedCard(idx++, count) {
            FontOption(font.families, font.family) { family -> style.update { it.with(Style.TERMINAL_FONT, family) } }
            OptionHint(stringResource(R.string.style_terminal_hint))
        }
        GroupedCard(idx++, count) {
            NumberOption(R.string.style_text, TerminalText.entries.map { it.label to it.em.toDouble() }, Style.TERMINAL_TEXT, style, unit = " dp")
            val metrics = LocalContext.current.resources.displayMetrics
            val columns = font.columns(minOf(metrics.widthPixels, metrics.heightPixels))
            OptionHint(pluralStringResource(R.plurals.style_terminal_size, columns, TerminalFont.format(font.size).removeSuffix(".0"), columns), Modifier.padding(top = 4.dp))
        }
        GroupedCard(idx++, count, onClick = { style.update { it.with(Style.TERMINAL_SUGGESTIONS, !it[Style.TERMINAL_SUGGESTIONS]) } }) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f).padding(end = 12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(stringResource(R.string.style_keyboard_suggestions), color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleMedium)
                    Text(stringResource(R.string.style_keyboard_suggestions_hint), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                }
                Switch(checked = style.style[Style.TERMINAL_SUGGESTIONS], onCheckedChange = { on -> style.update { it.with(Style.TERMINAL_SUGGESTIONS, on) } })
            }
        }
        GroupedCard(idx, count, onClick = { style.update { it.with(Style.KEYBOARD_BUTTON, !it[Style.KEYBOARD_BUTTON]) } }) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f).padding(end = 12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(stringResource(R.string.style_keyboard_button), color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleMedium)
                    Text(stringResource(R.string.style_keyboard_button_hint), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                }
                Switch(checked = style.style[Style.KEYBOARD_BUTTON], onCheckedChange = { on -> style.update { it.with(Style.KEYBOARD_BUTTON, on) } })
            }
        }
    }
    LeftToRight { TerminalPreview(font, launcherFont) }
}

/** foot draws at its pixel size and pad, wraps at its columns, and has no ligatures; the built-in terminal has the same cells. */
@Composable
private fun TerminalPreview(
    font: TerminalFont,
    launcherFont: LauncherFont,
) {
    val family by produceState<FontFamily?>(null, font.family) { value = launcherFont.family(font.family) }
    val density = LocalDensity.current
    val guestPalette = Palette.omarchy
    val style =
        TextStyle(
            fontFamily = family ?: FontFamily.Monospace,
            fontSize = with(density) { font.emPx.toSp() },
            color = guestPalette.foreground,
            fontFeatureSettings = "liga 0, calt 0",
        )
    val measurer = rememberTextMeasurer()
    PreviewLabel()
    BoxWithConstraints(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(guestPalette.background)
            .padding(with(density) { font.padPx.toDp() }),
    ) {
        val cell = remember(style) { measurer.measure("0".repeat(100), style).size.width / 100f }
        val columns = (constraints.maxWidth / cell).toInt().coerceAtLeast(1)
        BasicText(remember(columns, guestPalette) { previewText(columns, guestPalette) }, style = style, softWrap = false)
    }
}

@Composable
private fun HomePreview(runtime: Runtime) {
    val columns = runtime.style.style[Style.COLUMNS]
    val apps = familiarApps(runtime, columns + 4)
    val mono = LauncherStyle.monochromeIcons
    val bare = LauncherStyle.bareAppIcons
    PreviewScreen {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(HomeGap)) {
            for (i in 0 until columns) {
                val app = apps.getOrNull(i)
                PreviewApp(app?.label ?: stringResource(R.string.style_preview_app), app?.icons(runtime)?.let { if (mono) it.second else it.first }, Modifier.weight(1f).aspectRatio(1f))
            }
        }
        if (LauncherStyle.recentApps) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .then(if (bare) Modifier else Modifier.tile())
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                for (app in apps.drop(columns)) {
                    Box(Modifier.size(36.dp), contentAlignment = Alignment.Center) {
                        PreviewIcon(app.label, app.icons(runtime).let { if (mono) it.second else it.first }, 30.dp, strip = true)
                    }
                }
            }
        }
        Box(Modifier.fillMaxWidth().height(32.dp).tile())
    }
}

@Composable
private fun PreviewApp(
    label: String,
    icon: ImageBitmap?,
    modifier: Modifier,
) {
    BoxWithConstraints(modifier.tileFrame(focused = false).padding(4.dp)) {
        val showLabel = showsLabel()
        val iconSize = tileIconSize(showLabel)
        Column(
            Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
        ) {
            PreviewIcon(label, icon, iconSize)
            if (showLabel) TileLabel(label)
        }
    }
}

@Composable
private fun PreviewIcon(
    label: String,
    icon: ImageBitmap?,
    size: Dp,
    strip: Boolean = false,
) {
    val mono = LauncherStyle.monochromeIcons
    when {
        LauncherStyle.bareAppIcons && (mono || icon == null) ->
            IconBadge(size) {
                if (icon != null) {
                    Image(icon, null, Modifier.size(size * 0.75f), colorFilter = ColorFilter.tint(MaterialTheme.colorScheme.primary))
                } else {
                    Text(initials(label), color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge)
                }
            }
        icon != null -> Image(icon, null, Modifier.size(size * if (mono && strip) 0.85f else 1f), colorFilter = if (mono) ColorFilter.tint(MaterialTheme.colorScheme.primary) else null)
        else -> Text(initials(label), color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.titleMedium)
    }
}

@Composable
private fun WidgetPreview() {
    PreviewScreen {
        Box(Modifier.fillMaxWidth().height(40.dp).tile())
        Row(Modifier.fillMaxWidth().height(40.dp), horizontalArrangement = Arrangement.spacedBy(HomeGap)) {
            Box(Modifier.weight(1f).fillMaxHeight().tile())
            Box(Modifier.weight(1f).fillMaxHeight().tile(focused = true))
        }
    }
}

@Composable
private fun PreviewScreen(content: @Composable ColumnScope.() -> Unit) {
    Row(Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 4.dp)) {
        OptionLabel(stringResource(R.string.style_preview))
        Column(
            Modifier
                .weight(1f)
                .clip(LauncherStyle.shape(12.dp))
                .background(Palette.surface)
                .padding(EdgeGap),
            verticalArrangement = Arrangement.spacedBy(HomeGap),
            content = content,
        )
    }
}

@Composable
private fun PreviewLabel() = Text(stringResource(R.string.style_preview), Modifier.padding(top = 12.dp, bottom = 4.dp), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelMedium)

private class Run(
    val text: String,
    val color: String? = null,
    val bold: Boolean = false,
    val italic: Boolean = false,
    val background: String? = null,
)

private val PROMPT = listOf(Run("~", "green"), Run(" "), Run("❯", "blue"), Run(" "))

private val PREVIEW =
    listOf(
        PROMPT + Run("ls"),
        listOf(Run("Documents", "blue", bold = true), Run("  "), Run("Projects", "blue", bold = true), Run("  notes.md  "), Run("run.sh", "green")),
        PROMPT + Run("cat greet.py"),
        listOf(Run("def", "magenta"), Run(" "), Run("greet", "blue"), Run("(name):  "), Run("# 0O 1lI {} [] <=", "color8")),
        listOf(Run("    "), Run("\"\"\"Say hi, nicely.\"\"\"", "green", italic = true)),
        listOf(Run("    "), Run("return", "magenta"), Run(" "), Run("f\"hi {name}\"", "green")),
        PROMPT + Run("git status -s"),
        listOf(Run(" M", "red"), Run(" "), Run("greet.py", "cyan"), Run("  "), Run("??", "yellow"), Run(" "), Run("todo.txt", "cyan")),
        PROMPT + Run(" ", "background", background = "cursor"),
    )

private fun previewText(
    columns: Int,
    palette: dev.omalauncher.ui.ThemePalette,
) =
    buildAnnotatedString {
        PREVIEW.forEachIndexed { i, line ->
            if (i > 0) append('\n')
            var column = 0
            for (run in line) {
                val style =
                    SpanStyle(
                        color = run.color?.let { palette.named[it] } ?: Color.Unspecified,
                        fontWeight = if (run.bold) FontWeight.Bold else null,
                        fontStyle = if (run.italic) FontStyle.Italic else null,
                        background = run.background?.let { palette.named[it] } ?: Color.Unspecified,
                    )
                withStyle(style) {
                    for (c in run.text) {
                        if (column == columns) {
                            append('\n')
                            column = 0
                        }
                        append(c)
                        column++
                    }
                }
            }
        }
    }

@Composable
private fun Heading(
    @StringRes text: Int,
    actions: @Composable RowScope.() -> Unit = {},
) {
    ActionsRow(Modifier.fillMaxWidth().padding(top = 20.dp, bottom = 8.dp), actions) {
        Text(stringResource(text), color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.titleSmall, softWrap = false)
    }
}

@Composable
private fun IconPackOption(style: StyleStore) {
    val context = LocalContext.current
    val packs by produceState(emptyList<Pair<String, String>>()) { value = withContext(Dispatchers.IO) { IconPack.installed(context) } }
    val selected = style.style[Style.ICON_PACK]
    val none = stringResource(R.string.style_icon_pack_none)
    val names = packs.toMap()
    val options = listOf<String?>(null) + packs.map { it.first } + listOfNotNull(selected?.takeIf { it !in names })
    val label = { pkg: String? -> if (pkg == null) none else names[pkg] ?: pkg }
    DropdownOption(
        stringResource(R.string.style_icon_pack),
        value = { Text(label(selected), Modifier.weight(1f, fill = false), color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis) },
    ) { close ->
        ChoicePopup(options, selected, BelowAnchorStart, onDismiss = close, onPick = { pkg -> style.update { it.with(Style.ICON_PACK, pkg) } }, label = label)
    }
}

@Composable
private fun FontOption(
    families: List<String>,
    selected: String,
    label: (String) -> String = { it },
    title: String = stringResource(R.string.style_font),
    onSelect: (String) -> Unit,
) {
    DropdownOption(
        title,
        value = { Text(label(selected), Modifier.weight(1f, fill = false), color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis) },
    ) { close ->
        ChoicePopup(families, selected, BelowAnchorStart, onDismiss = close, onPick = onSelect, label = label)
    }
}

@Composable
private fun DropdownOption(
    label: String,
    value: @Composable RowScope.() -> Unit,
    popup: @Composable (close: () -> Unit) -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    val chevronAngle by animateFloatAsState(
        targetValue = if (open) 180f else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "dropdownChevron",
    )
    Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f).padding(end = 12.dp), color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleMedium)
        Box {
            Row(
                Modifier
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .clickable { open = !open }
                    .padding(start = 14.dp, end = 10.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                value()
                Icon(
                    Icons.ChevronDown,
                    contentDescription = null,
                    modifier = Modifier.padding(start = 6.dp).size(18.dp).rotate(chevronAngle),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (open) popup { open = false }
        }
    }
}

private val LabelWidth = 112.dp

@Composable
private fun OptionLabel(
    text: String,
    modifier: Modifier = Modifier,
) = Text(text, modifier.width(LabelWidth).padding(end = 10.dp), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)

@Composable
private fun OptionHint(
    text: String,
    modifier: Modifier = Modifier,
) = Text(text, modifier.padding(top = 4.dp), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)

@Composable
private fun Stepper(
    @StringRes label: Int,
    style: StyleStore,
    vararg settings: Setting.Number,
) {
    val all = settings.toList()
    val setting = all.first()
    val value = style.style[setting]
    fun set(v: Double) = style.update { it.with(all) { s -> v.coerceIn(s.range) } }
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        OptionLabel(stringResource(label))
        val minus = remember { FocusRequester() }
        val plus = remember { FocusRequester() }
        LeftToRight {
            Row(
                Modifier.clip(CircleShape).background(MaterialTheme.colorScheme.surfaceContainerHigh).padding(horizontal = 4.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val down = value > setting.range.start
                val up = value < setting.range.endInclusive
                IconButton(
                    onClick = { set(ceil(value - 1)) },
                    enabled = down,
                    modifier = Modifier.size(36.dp).focusRequester(minus).passesKeys(plus),
                ) {
                    Icon(Icons.Minus, contentDescription = null, modifier = Modifier.size(18.dp), tint = if (down) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f))
                }
                Text(
                    Toml.format(value) + " dp",
                    Modifier.widthIn(min = 58.dp),
                    color = MaterialTheme.colorScheme.onSurface,
                    style = MaterialTheme.typography.bodyMedium.copy(textAlign = TextAlign.Center),
                    softWrap = false,
                )
                IconButton(
                    onClick = { set(floor(value + 1)) },
                    enabled = up,
                    modifier = Modifier.size(36.dp).focusRequester(plus).passesKeys(minus),
                ) {
                    Icon(Icons.Plus, contentDescription = null, modifier = Modifier.size(18.dp), tint = if (up) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f))
                }
            }
        }
        if (all.any { style.style[it] != it.default }) {
            BracketAction(stringResource(R.string.style_reset), MaterialTheme.colorScheme.onSurfaceVariant, Modifier.passesKeys(minus, plus)) { style.update { it.with(all) { s -> s.default } } }
        }
    }
    if (style.style.common(all) == null) OptionHint(stringResource(R.string.style_differ_step), Modifier.padding(bottom = 4.dp))
}

@Composable
private fun NumberSlider(
    @StringRes label: Int,
    style: StyleStore,
    setting: Setting.Number,
) {
    val value = style.style[setting]
    val range = setting.range
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        OptionLabel(stringResource(label))
        Slider(
            value = value.toFloat().coerceIn(range.start.toFloat(), range.endInclusive.toFloat()),
            onValueChange = { raw ->
                val v = Math.round(raw * 100.0) / 100.0
                style.update { it.with(setting, v.coerceIn(range)) }
            },
            valueRange = range.start.toFloat()..range.endInclusive.toFloat(),
            modifier =
                Modifier
                    .weight(1f)
                    .keyStepped(vertical = false) { by, fine ->
                        val span = range.endInclusive - range.start
                        val v = Math.round((value + by * span / (if (fine) 100 else 20)).coerceIn(range.start, range.endInclusive) * 100) / 100.0
                        if (v == value) return@keyStepped false
                        style.update { it.with(setting, v) }
                        true
                    },
        )
        Text(
            Toml.format(value),
            Modifier.widthIn(min = 44.dp).padding(start = 8.dp),
            color = MaterialTheme.colorScheme.onSurface,
            style = MaterialTheme.typography.labelLarge.copy(textAlign = TextAlignEnd),
            softWrap = false,
        )
        if (value != setting.default) {
            BracketAction(stringResource(R.string.style_reset), MaterialTheme.colorScheme.onSurfaceVariant) { style.update { it.with(setting, setting.default) } }
        }
    }
}

@Composable
private fun Flag(
    @StringRes label: Int,
    @StringRes on: Int,
    @StringRes off: Int,
    style: StyleStore,
    vararg settings: Setting.Flag,
) {
    val all = settings.toList()
    val common = style.style.common(all)
    val isToggle = (on == R.string.style_on && off == R.string.style_off) || (on == R.string.style_shown && off == R.string.style_hidden)
    if (isToggle && common != null) {
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .clickable { style.update { it.with(all) { !common } } }
                .padding(vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                stringResource(label),
                Modifier.weight(1f).padding(end = 12.dp),
                color = MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.bodyLarge,
            )
            Switch(checked = common, onCheckedChange = { checked -> style.update { it.with(all) { checked } } })
        }
        return
    }
    val selected =
        when (common) {
            true -> 0
            false -> 1
            null -> -1
        }
    StyleOption(label, listOf(stringResource(on), stringResource(off)), selected, stringResource(R.string.style_differ)) { i -> style.update { it.with(all) { i == 0 } } }
}

@Composable
private fun NumberOption(
    @StringRes label: Int,
    presets: List<Pair<Int, Double>>,
    setting: Setting.Number,
    style: StyleStore,
    unit: String = "",
) {
    val value = style.style[setting]
    StyleOption(label, presets.map { stringResource(it.first) }, presets.indexOfFirst { it.second == value }, Toml.format(value) + unit) { i ->
        style.update { it.with(setting, presets[i].second) }
    }
}

@Composable
private fun CountOption(
    @StringRes label: Int,
    setting: Setting.Count,
    style: StyleStore,
) {
    val counts = setting.range.toList()
    StyleOption(label, counts.map(Int::toString), counts.indexOf(style.style[setting])) { i -> style.update { it.with(setting, counts[i]) } }
}

@Composable
private fun StyleOption(
    @StringRes label: Int,
    options: List<String>,
    selected: Int,
    custom: String? = null,
    onSelect: (Int) -> Unit,
) {
    Column(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(label), color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleMedium)
        if (options.size <= 4) {
            ExpressiveSegmentedRow(options = options, selected = selected, onSelect = onSelect)
        } else {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                options.forEachIndexed { i, option ->
                    FilterChip(
                        selected = i == selected,
                        onClick = { onSelect(i) },
                        label = { Text(option) },
                    )
                }
            }
        }
    }
    if (selected < 0 && custom != null) OptionHint(stringResource(R.string.style_custom, custom))
}

@Composable
private fun DownloadPrompt(
    state: ThemeDownload,
    partial: Boolean,
    onDownload: () -> Unit,
) {
    Column(Modifier.card(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            stringResource(if (partial) R.string.style_themes_downloading else R.string.style_themes_not_installed),
            color = MaterialTheme.colorScheme.onSurface,
            style = MaterialTheme.typography.bodyMedium,
        )
        when (state) {
            is ThemeDownload.Running -> Text(stringResource(R.string.style_downloading, state.megabytes), color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge)
            is ThemeDownload.Failed -> {
                Text(stringResource(R.string.style_failed, state.message), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                TonalAction(stringResource(R.string.style_retry), onClick = onDownload)
            }
            ThemeDownload.Idle -> TonalAction(stringResource(R.string.style_download_themes), onClick = onDownload)
        }
    }
}

@Composable
private fun ThemeCard(
    theme: OmarchyTheme,
    selected: Boolean,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val bg = theme.colors["background"].toColor()
    val cardShape = RoundedCornerShape(16.dp)
    val borderColor by animateColorAsState(
        if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
        label = "themeBorderColor",
    )
    val borderWidth by animateDpAsState(
        if (selected) 2.5.dp else 1.dp,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "themeBorderWidth",
    )
    val scale by animateFloatAsState(
        if (selected) 1f else 0.96f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "themeScale",
    )
    Column(
        modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(cardShape)
            .background(bg, cardShape)
            .border(borderWidth, borderColor, cardShape)
            .clickable(onClick = onClick),
    ) {
        Thumbnail(theme.preview, selected = false, modifier = Modifier.fillMaxWidth().aspectRatio(16f / 10f), onClick = null)
        Row(Modifier.padding(horizontal = 10.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                theme.title,
                Modifier.weight(1f),
                color = theme.colors["foreground"].toColor(),
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            for (key in listOf("accent", "red", "green", "yellow")) {
                Box(Modifier.padding(start = 3.dp).size(8.dp).clip(CircleShape).background(theme.colors[key].toColor()))
            }
        }
    }
}

@Composable
private fun Thumbnail(
    file: File,
    selected: Boolean,
    modifier: Modifier,
    onClick: (() -> Unit)?,
    onLongClick: (() -> Unit)? = null,
) {
    val haptics = LocalHapticFeedback.current
    val image by produceState<ImageBitmap?>(null, file) {
        value = withContext(Dispatchers.IO) { decodeSampled(file, 480, 0)?.asImageBitmap() }
    }
    val thumbShape = RoundedCornerShape(16.dp)
    Box(
        modifier
            .clip(thumbShape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh, thumbShape)
            .then(if (selected) Modifier.border(2.5.dp, MaterialTheme.colorScheme.primary, thumbShape) else Modifier)
            .then(
                if (onClick == null) {
                    Modifier
                } else {
                    Modifier.then(onLongClick?.let { Modifier.menuLongPresses(it) } ?: Modifier).combinedClickable(
                        onClick = onClick,
                        onLongClick =
                            onLongClick?.let {
                                {
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    it()
                                }
                            },
                    )
                },
            ),
    ) {
        image?.let { Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
    }
}

private fun String?.toColor(): Color = hexColor(this) ?: Color.Gray
