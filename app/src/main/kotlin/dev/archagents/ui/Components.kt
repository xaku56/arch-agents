package dev.archagents.ui

import android.content.ClipData
import android.content.ClipboardManager
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import dev.archagents.R
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import dev.archagents.linux.JobState

@Composable
fun OverlayPanel(
    title: String,
    onDismiss: () -> Unit,
    actions: @Composable RowScope.() -> Unit = {},
    contentWidth: Dp = Dp.Unspecified,
    onBack: (() -> Unit)? = LocalPanelBack.current,
    content: @Composable ColumnScope.() -> Unit,
) {
    val close = remember { FocusRequester() }
    val fullBleed = PanelGap == 0.dp && LauncherStyle.panelBorderWidth == 0.dp
    Box(
        Modifier
            .fillMaxSize()
            .background(if (fullBleed) MaterialTheme.colorScheme.background else Palette.overlay)
            .focusProperties { canFocus = false }
            .then(if (fullBleed) Modifier else Modifier.clickable(onClick = onDismiss))
            .safeDrawingPadding()
            .padding(PanelGap),
    ) {
        PanelFrame(
            onClose = onDismiss.takeIf { onBack == null },
            modifier = Modifier.pointerInput(Unit) { detectTapGestures { } }.holdsKeys(start = close),
            closeFocus = close,
            title = { BackTitle(title, onBack) },
            actions = {
                actions()
            },
            contentWidth = contentWidth,
            content = content,
        )
    }
}

@Composable
fun PanelFrame(
    onClose: (() -> Unit)?,
    modifier: Modifier = Modifier,
    closeFocus: FocusRequester? = null,
    title: @Composable () -> Unit,
    actions: @Composable RowScope.() -> Unit = {},
    contentWidth: Dp = Dp.Unspecified,
    content: @Composable ColumnScope.() -> Unit,
) {
    val fullBleed = PanelGap == 0.dp && LauncherStyle.panelBorderWidth == 0.dp
    val surfaceModifier =
        if (fullBleed) {
            Modifier.background(MaterialTheme.colorScheme.background)
        } else {
            Modifier
                .clip(MaterialTheme.shapes.extraLarge)
                .frame(LauncherStyle.panelBorderWidth, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.colorScheme.surfaceContainer, radius = 28.dp)
        }
    Column(
        modifier
            .fillMaxSize()
            .then(surfaceModifier)
            .padding(horizontal = PanelPadding, vertical = 12.dp),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.weight(1f)) { title() }
            actions()
            if (onClose != null) {
                val focus = closeFocus?.let { Modifier.focusRequester(it) } ?: Modifier
                IconButton(onClick = onClose, modifier = focus) {
                    Icon(Icons.Close, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        if (contentWidth == Dp.Unspecified) {
            content()
        } else {
            Column(Modifier.weight(1f).widthIn(max = contentWidth).fillMaxWidth().align(Alignment.CenterHorizontally), content = content)
        }
    }
}

@Composable
fun PanelTitle(text: String) = Text(
    text,
    color = MaterialTheme.colorScheme.onSurface,
    style = MaterialTheme.typography.headlineSmall,
    maxLines = 1,
    overflow = TextOverflow.Ellipsis,
)

@Composable
fun PanelSearchField(
    value: String,
    onValueChange: (String) -> Unit,
    hint: String,
    onSearch: () -> Unit = {},
    autoCorrect: Boolean? = null,
) {
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    val colors = MaterialTheme.colorScheme
    val style = MaterialTheme.typography.bodyLarge.copy(color = colors.onSurface, textDirection = Mono.textDirection, textAlign = Mono.textAlign)
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        textStyle = style,
        cursorBrush = SolidColor(colors.primary),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search, autoCorrectEnabled = autoCorrect),
        keyboardActions = KeyboardActions(onSearch = { onSearch() }),
        modifier = Modifier
            .fillMaxWidth()
            .focusRequester(focus)
            .leavesUpDown()
            .clip(CircleShape)
            .background(colors.surfaceContainerHigh)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        decorationBox = { inner ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(Icons.Search, contentDescription = null, modifier = Modifier.size(20.dp), tint = colors.onSurfaceVariant)
                Box(Modifier.weight(1f)) {
                    if (value.isEmpty()) Text(hint, color = colors.onSurfaceVariant, style = style, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    inner()
                }
                if (value.isNotEmpty()) {
                    Box(Modifier.clip(CircleShape).clickable { onValueChange("") }.padding(2.dp)) {
                        Icon(Icons.Close, contentDescription = null, modifier = Modifier.size(18.dp), tint = colors.onSurfaceVariant)
                    }
                }
            }
        },
    )
}

val LocalPanelBack = compositionLocalOf<(() -> Unit)?> { null }

@Composable
fun BackTitle(
    text: String,
    onBack: (() -> Unit)?,
) {
    if (onBack == null) return PanelTitle(text)
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onBack) {
            Icon(
                Icons.Back,
                contentDescription = null,
                modifier = if (LocalLayoutDirection.current == LayoutDirection.Rtl) Modifier.scale(scaleX = -1f, scaleY = 1f) else Modifier,
                tint = MaterialTheme.colorScheme.onSurface,
            )
        }
        Spacer(Modifier.width(4.dp))
        PanelTitle(text)
    }
}

@Composable
fun PanelIcon(
    icon: ImageVector,
    description: String,
    rotation: Float = 0f,
    onClick: () -> Unit,
) {
    Box(Modifier.clip(CircleShape).clickable(onClick = onClick).padding(6.dp)) {
        Image(icon, description, Modifier.size(20.dp).rotate(rotation), colorFilter = ColorFilter.tint(Palette.muted))
    }
}

@Composable
fun RefreshButton(
    loading: Boolean,
    onRefresh: () -> Unit,
) {
    Box(Modifier.clip(CircleShape).clickable(enabled = !loading, onClick = onRefresh).padding(6.dp)) {
        val turn =
            if (loading) {
                val angle by rememberInfiniteTransition(label = "refresh")
                    .animateFloat(0f, 360f, infiniteRepeatable(tween(900, easing = LinearEasing), RepeatMode.Restart), label = "turn")
                Modifier.graphicsLayer { rotationZ = angle }
            } else {
                Modifier
            }
        Image(Icons.Refresh, stringResource(if (loading) R.string.home_refreshing else R.string.home_refresh), Modifier.size(20.dp).then(turn), colorFilter = ColorFilter.tint(if (loading) Palette.accent else Palette.muted))
    }
}

val PanelPadding = 16.dp

fun Modifier.bleed(gutter: Dp) =
    layout { measurable, constraints ->
        val extra = gutter.roundToPx() * 2
        val placeable = measurable.measure(constraints.copy(minWidth = constraints.minWidth + extra, maxWidth = constraints.maxWidth + extra))
        layout(placeable.width - extra, placeable.height) { placeable.place(-extra / 2, 0) }
    }

@Composable
fun Modifier.card(
    padding: Dp = 16.dp,
    onClick: (() -> Unit)? = null,
): Modifier {
    val shape = if (LauncherStyle.cornerScale > 0f) RoundedCornerShape(22.dp) else LauncherStyle.shape(12.dp)
    return fillMaxWidth()
        .clip(shape)
        .background(MaterialTheme.colorScheme.surfaceContainerLow, shape)
        .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
        .padding(padding)
}

fun groupedItemShape(
    index: Int,
    count: Int,
    outer: Dp = 22.dp,
    inner: Dp = 4.dp,
): RoundedCornerShape =
    when {
        count <= 1 -> RoundedCornerShape(outer)
        index == 0 -> RoundedCornerShape(topStart = outer, topEnd = outer, bottomStart = inner, bottomEnd = inner)
        index == count - 1 -> RoundedCornerShape(topStart = inner, topEnd = inner, bottomStart = outer, bottomEnd = outer)
        else -> RoundedCornerShape(inner)
    }

@Composable
fun GroupedCard(
    index: Int,
    count: Int,
    modifier: Modifier = Modifier,
    padding: Dp = 16.dp,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerLow,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = groupedItemShape(index, count)
    Column(
        modifier
            .fillMaxWidth()
            .clip(shape)
            .background(containerColor, shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(padding),
        content = content,
    )
}

@Composable
fun ExpressiveSegmentedRow(
    options: List<String>,
    selected: Int,
    modifier: Modifier = Modifier,
    onSelect: (Int) -> Unit,
) {
    if (options.isEmpty()) return
    BoxWithConstraints(
        modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            .padding(4.dp),
    ) {
        val slotWidth = maxWidth / options.size
        if (selected in options.indices) {
            val indicatorOffset by animateDpAsState(
                targetValue = slotWidth * selected,
                animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow),
                label = "segIndicator",
            )
            Box(
                Modifier
                    .offset { IntOffset(indicatorOffset.roundToPx(), 0) }
                    .width(slotWidth)
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.secondaryContainer),
            )
        }
        Row(Modifier.fillMaxSize()) {
            options.forEachIndexed { index, option ->
                val active = index == selected
                val fg by animateColorAsState(
                    if (active) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                    animationSpec = tween(180),
                    label = "segFg",
                )
                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .clickable(role = Role.Tab) { onSelect(index) }
                        .padding(horizontal = if (options.size >= 4) 4.dp else 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        option,
                        color = fg,
                        style = if (options.size >= 4) MaterialTheme.typography.labelMedium else MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/**
 * Compose can't lay out a line wider than about 16M px, which a 1 MB widget's one-line data string can be: lines are
 * cut at [MAX_CODE_LINE].
 */
@Composable
fun CodeBlock(text: String) =
    LeftToRight {
        BasicText(
            remember(text) { text.cutLongLines() },
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                .horizontalScroll(rememberScrollState())
                .keyScrolled()
                .padding(10.dp),
            style = MonoLtr.copy(fontSize = TextSize.Small, color = MaterialTheme.colorScheme.onSurface),
        )
    }

private const val MAX_CODE_LINE = 10_000

private fun String.cutLongLines(): String =
    if (lineSequence().none { it.length > MAX_CODE_LINE }) this else lineSequence().joinToString("\n") { if (it.length > MAX_CODE_LINE) it.take(MAX_CODE_LINE) + "…" else it }

val BelowAnchorStart: PopupPositionProvider = BelowAnchor(end = false)

val BelowAnchorEnd: PopupPositionProvider = BelowAnchor(end = true)

private class BelowAnchor(
    private val end: Boolean,
) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize,
    ) = IntOffset(
        (if (end == (layoutDirection == LayoutDirection.Ltr)) anchorBounds.right - popupContentSize.width else anchorBounds.left)
            .coerceIn(0, (windowSize.width - popupContentSize.width).coerceAtLeast(0)),
        (anchorBounds.bottom + 8).coerceAtMost((windowSize.height - popupContentSize.height).coerceAtLeast(0)),
    )
}

@Composable
fun <T> ChoicePopup(
    options: List<T>,
    selected: T?,
    position: PopupPositionProvider,
    onDismiss: () -> Unit,
    onPick: (T) -> Unit,
    label: (T) -> String,
    minWidth: Dp = 180.dp,
    sublabel: ((T) -> String?)? = null,
    footer: @Composable ColumnScope.() -> Unit = {},
) {
    Popup(popupPositionProvider = position, onDismissRequest = onDismiss, properties = PopupProperties(focusable = true)) {
        // A popup or dialog is a window of its own, and without supportsRtl Android lays every window out left to right.
        LauncherDirection {
            val selectedFocus = remember { FocusRequester() }
            val reveal = remember { Animatable(0f) }
            LaunchedEffect(Unit) {
                reveal.animateTo(1f, spring(dampingRatio = 0.86f, stiffness = Spring.StiffnessMedium))
            }
            Surface(
                modifier =
                    Modifier.graphicsLayer {
                        val v = reveal.value
                        alpha = v.coerceIn(0f, 1f)
                        val s = 0.90f + 0.10f * v
                        scaleX = s
                        scaleY = s
                        translationY = (1f - v) * -10.dp.toPx()
                        transformOrigin = TransformOrigin(0.5f, 0f)
                    },
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                shadowElevation = 6.dp,
                tonalElevation = 3.dp,
            ) {
                Column(
                    Modifier
                        .width(IntrinsicSize.Max)
                        .widthIn(min = minWidth)
                        .holdsKeys(start = selectedFocus.takeIf { selected in options })
                        .verticalScroll(rememberScrollState())
                        .padding(6.dp),
                ) {
                    for (option in options) {
                        val current = option == selected
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (current) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent)
                                .then(if (current) Modifier.focusRequester(selectedFocus) else Modifier)
                                .clickable {
                                    onDismiss()
                                    onPick(option)
                                }.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    label(option),
                                    color = if (current) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurface,
                                    style = MaterialTheme.typography.bodyLarge,
                                )
                                sublabel?.invoke(option)?.let {
                                    Text(
                                        it,
                                        color = if (current) MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f) else MaterialTheme.colorScheme.onSurfaceVariant,
                                        style = MaterialTheme.typography.bodySmall,
                                    )
                                }
                            }
                            if (current) {
                                Spacer(Modifier.width(10.dp))
                                Icon(Icons.Check, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSecondaryContainer)
                            }
                        }
                    }
                    footer()
                }
            }
        }
    }
}

@Composable
fun SectionLabel(
    text: String,
    modifier: Modifier = Modifier,
) = Text(text, modifier.padding(top = 12.dp, bottom = 4.dp), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.titleSmall)

@Composable
fun Symbol(
    glyph: String,
    color: Color,
    modifier: Modifier = Modifier,
    fontSize: TextUnit = TextSize.Body,
) {
    val turned = glyph == Glyph.ChevronRight && LocalLayoutDirection.current == LayoutDirection.Rtl
    BasicText(glyph, if (turned) modifier.scale(scaleX = -1f, scaleY = 1f) else modifier, style = Mono.copy(color = color, fontSize = fontSize, fontFamily = NerdSymbols))
}

@Composable
fun BracketAction(
    label: String,
    color: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Box(modifier.clip(CircleShape).clickable(role = Role.Button, onClick = onClick).padding(horizontal = 14.dp, vertical = 8.dp)) {
        Text(label, color = color, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun TonalAction(
    label: String,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.secondaryContainer,
    contentColor: Color = MaterialTheme.colorScheme.onSecondaryContainer,
    onClick: () -> Unit,
) {
    FilledTonalButton(
        onClick = onClick,
        modifier = modifier,
        shape = CircleShape,
        colors = ButtonDefaults.filledTonalButtonColors(containerColor = containerColor, contentColor = contentColor),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Text(label, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun ActionsRow(
    modifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit,
    content: @Composable () -> Unit,
) {
    Layout(
        contents = listOf(content, { Row(verticalAlignment = Alignment.CenterVertically, content = actions) }),
        modifier = modifier,
    ) { (contentPart, actionsPart), constraints ->
        val width = constraints.maxWidth
        val buttons = actionsPart.first().measure(Constraints(maxWidth = width))
        val text = contentPart.first()
        if (width - buttons.width >= text.minIntrinsicWidth(Constraints.Infinity)) {
            val placed = text.measure(Constraints.fixedWidth(width - buttons.width))
            val height = maxOf(placed.height, buttons.height)
            layout(width, height) {
                placed.placeRelative(0, (height - placed.height) / 2)
                buttons.placeRelative(width - buttons.width, (height - buttons.height) / 2)
            }
        } else {
            val placed = text.measure(Constraints.fixedWidth(width))
            layout(width, placed.height + buttons.height) {
                placed.placeRelative(0, 0)
                buttons.placeRelative(width - buttons.width, placed.height)
            }
        }
    }
}

/** pacman's and mise's errors, mise's ✗, a shell's "not found". */
private val ERROR_LINE = Regex("""(?i)\berror\b|✗|\bfailed\b|not found|no space left|permission denied""")

@Composable
fun JobLog(
    state: JobState,
) {
    val log =
        when (state) {
            is JobState.Working -> state.log
            is JobState.Failed -> listOf(stringResource(R.string.home_job_failed)) + state.log
            JobState.Idle -> return
        }
    if (log.isEmpty()) return
    var expanded by rememberSaveable { mutableStateOf(false) }
    Spacer(Modifier.height(6.dp))
    val style = Mono.copy(color = if (state is JobState.Failed) Palette.red else Palette.muted, fontSize = TextSize.Small)
    val toggle = stringResource(if (expanded) R.string.home_job_less else R.string.home_job_whole_log)
    Column(Modifier.fillMaxWidth().animateContentSize(spring(stiffness = Spring.StiffnessMediumLow)).clickable(onClickLabel = toggle) { expanded = !expanded }) {
        if (expanded) {
            val muted = style.copy(color = Palette.muted)
            log.forEachIndexed { i, line ->
                val failure = state is JobState.Failed && (i == 0 || ERROR_LINE.containsMatchIn(line))
                BasicText(line, style = if (failure) style else muted)
            }
        } else {
            for (line in log.takeLast(4)) BasicText(line, style = style, maxLines = if (state is JobState.Failed) 3 else 1, overflow = TextOverflow.Ellipsis)
        }
    }
    if (!expanded && (log.size > 4 || state is JobState.Failed)) BracketAction(toggle, Palette.accent) { expanded = true }
    if (expanded) {
        val context = LocalContext.current
        Row {
            BracketAction(stringResource(R.string.home_job_copy), Palette.accent) {
                context.getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText("log", log.joinToString("\n")))
            }
            BracketAction(toggle, Palette.muted) { expanded = false }
        }
    }
}

@Composable
fun MenuItems(
    items: List<Pair<String, () -> Unit>>,
    onDismiss: () -> Unit,
    minWidth: Dp,
    itemPadding: Dp,
    top: @Composable ColumnScope.() -> Unit = {},
) {
    val reveal = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        reveal.animateTo(1f, spring(dampingRatio = 0.86f, stiffness = Spring.StiffnessMedium))
    }
    Surface(
        modifier =
            Modifier.graphicsLayer {
                val v = reveal.value
                alpha = v.coerceIn(0f, 1f)
                val s = 0.90f + 0.10f * v
                scaleX = s
                scaleY = s
                translationY = (1f - v) * -10.dp.toPx()
                transformOrigin = TransformOrigin(0.5f, 0f)
            },
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shadowElevation = 6.dp,
        tonalElevation = 3.dp,
    ) {
        Column(
            Modifier
                .width(IntrinsicSize.Max)
                .widthIn(min = minWidth)
                .padding(6.dp),
        ) {
            top()
            for ((label, action) in items) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            onDismiss()
                            action()
                        }.padding(horizontal = 14.dp, vertical = itemPadding),
                ) {
                    Text(label, color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.bodyLarge)
                }
            }
        }
    }
}
