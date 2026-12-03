package dev.omalauncher.ui.settings

import android.os.Build
import androidx.annotation.StringRes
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
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.omalauncher.R
import dev.omalauncher.Runtime
import dev.omalauncher.linux.LauncherFont
import dev.omalauncher.linux.LinuxState
import dev.omalauncher.linux.TerminalFont
import dev.omalauncher.linux.TerminalText
import dev.omalauncher.terminal.TerminalLibrary
import dev.omalauncher.theme.BundledTheme
import dev.omalauncher.theme.Setting
import dev.omalauncher.theme.Style
import dev.omalauncher.theme.StyleStore
import dev.omalauncher.theme.ThemeStore
import dev.omalauncher.theme.Toml
import dev.omalauncher.ui.ActionsRow
import dev.omalauncher.ui.BelowAnchorStart
import dev.omalauncher.ui.BracketAction
import dev.omalauncher.ui.ChoicePopup
import dev.omalauncher.ui.ExpressiveSegmentedRow
import dev.omalauncher.ui.GroupedCard
import dev.omalauncher.ui.Icons
import dev.omalauncher.ui.LauncherStyle
import dev.omalauncher.ui.LeftToRight
import dev.omalauncher.ui.Palette
import dev.omalauncher.ui.PanelPadding
import dev.omalauncher.ui.ThemePalette
import dev.omalauncher.ui.bleed
import dev.omalauncher.ui.hexColor

@Composable
internal fun RescanThemes(store: ThemeStore) {
    LaunchedEffect(store) { store.rescan() }
}

@Composable
internal fun AppearanceAndTerminalSettings(
    runtime: Runtime,
    onBrowse: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val store = runtime.themes
    val style = runtime.style
    RescanThemes(store)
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
                    store = store,
                    bleedWidth = 16.dp,
                    onBrowse = onBrowse,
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
}

@Composable
private fun ThemeSection(
    store: ThemeStore,
    bleedWidth: Dp = PanelPadding,
    onBrowse: () -> Unit,
) {
    val dynamicOn = LauncherStyle.usesSystemWallpaper
    ActionsRow(Modifier.fillMaxWidth().padding(bottom = 8.dp), actions = {
        BracketAction(stringResource(R.string.style_browse), MaterialTheme.colorScheme.primary, onClick = onBrowse)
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
    val list = store.choices
    if (list.isNotEmpty()) {
        val start = list.indexOfFirst { it.name == store.picked }.coerceAtLeast(0)
        LazyRow(
            Modifier.bleed(bleedWidth),
            state = rememberLazyListState(start),
            contentPadding = PaddingValues(horizontal = bleedWidth),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(list, key = { it.name }) { theme ->
                ThemePaletteCard(theme, selected = theme.name == store.picked, Modifier.width(156.dp)) {
                    store.pick(theme)
                }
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
    palette: ThemePalette,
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

@Composable
private fun OptionHint(
    text: String,
    modifier: Modifier = Modifier,
) = Text(text, modifier.padding(top = 4.dp), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)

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
internal fun ThemePaletteCard(
    theme: BundledTheme,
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
            .clickable(onClick = onClick)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            theme.title,
            color = theme.colors["foreground"].toColor(),
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            for (key in listOf("accent", "red", "green", "yellow", "magenta")) {
                Box(Modifier.size(width = 16.dp, height = 7.dp).clip(CircleShape).background(theme.colors[key].toColor()))
            }
        }
    }
}

private fun String?.toColor(): Color = hexColor(this) ?: Color.Gray
