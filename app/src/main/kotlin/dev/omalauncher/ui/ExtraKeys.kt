package dev.omalauncher.ui

import android.view.HapticFeedbackConstants
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.omalauncher.Runtime
import dev.omalauncher.core.KeyNames
import dev.omalauncher.theme.Style
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

internal val KeyRowHeight = 40.dp
internal val KeyGap = 3.dp
internal val FrameWidth = 2.dp

val ExtraKeysHeight: Dp
    get() =
        KeyRowHeight * 2 + (LauncherStyle.style[Style.KEYBAR_BORDER_WIDTH].toFloat().dp + KeyGap) * 2 +
            LauncherStyle.style[Style.KEYBAR_GAPS_OUT].toFloat().dp

/** With a hardware keyboard, Gboard shows just a floating toolbar that counts as visible but takes no height. */
@Composable
fun extraKeysWanted(): Boolean {
    val ime = WindowInsets.ime
    val density = LocalDensity.current
    // The keyboard's slide-in animation changes the insets every frame.
    val docked by remember(ime, density) { derivedStateOf { ime.getBottom(density) > 0 } }
    return docked
}

internal data class ExtraKeySpec(
    val id: String,
    val label: String = id,
    val key: String? = null,
    val latch: String? = null,
    val repeats: Boolean = false,
    val rotation: Float? = null,
    val images: Boolean = false,
)

internal object ExtraKeyRows {
    val rows: List<List<ExtraKeySpec>> =
        listOf(
            listOf(
                ExtraKeySpec("esc", key = "esc"),
                ExtraKeySpec("/", key = "/"),
                ExtraKeySpec("-", key = "-"),
                ExtraKeySpec("home", key = "home"),
                ExtraKeySpec("up", key = "up", repeats = true, rotation = 0f),
                ExtraKeySpec("end", key = "end"),
                ExtraKeySpec("pgup", key = "pgup", repeats = true),
                ExtraKeySpec("copy", key = "ctrl+insert"),
                ExtraKeySpec("|", key = "|"),
            ),
            listOf(
                ExtraKeySpec("tab", key = "tab"),
                ExtraKeySpec("ctrl", latch = "ctrl"),
                ExtraKeySpec("alt", latch = "alt"),
                ExtraKeySpec("left", key = "left", repeats = true, rotation = -90f),
                ExtraKeySpec("down", key = "down", repeats = true, rotation = 180f),
                ExtraKeySpec("right", key = "right", repeats = true, rotation = 90f),
                ExtraKeySpec("pgdn", key = "pgdn", repeats = true),
                ExtraKeySpec("paste", key = "shift+insert"),
                ExtraKeySpec("photos", images = true),
            ),
        )
}

/** Their nodes never take focus, so the soft keyboard stays up. */
@Composable
fun ExtraKeys(
    runtime: Runtime,
    modifier: Modifier = Modifier,
) {
    val outer = LauncherStyle.style[Style.KEYBAR_GAPS_OUT].toFloat().dp
    Column(
        modifier.fillMaxWidth().background(Palette.background).padding(horizontal = outer, vertical = KeyGap),
        verticalArrangement = Arrangement.spacedBy(KeyGap),
    ) {
        for (row in ExtraKeyRows.rows) {
            Row(Modifier.fillMaxWidth().height(KeyRowHeight), horizontalArrangement = Arrangement.spacedBy(KeyGap)) {
                for (spec in row) {
                    val cell = Modifier.weight(1f).height(KeyRowHeight)
                    when {
                        spec.latch != null -> ModifierKeyCap(spec.label, spec.latch, runtime.keyboard, cell)
                        spec.images -> ImageKeyCap(spec.label, cell) { runtime.keyboard.pickImages() }
                        else -> {
                            val combo = remember(spec.key) { spec.key?.let(KeyNames::combo) }
                            val icon =
                                when {
                                    spec.rotation != null -> Icons.Chevron
                                    spec.id == "copy" -> Icons.Copy
                                    spec.id == "paste" -> Icons.Paste
                                    else -> null
                                }
                            RepeatingKeyCap(
                                label = spec.label,
                                icon = icon,
                                rotation = spec.rotation ?: 0f,
                                repeats = spec.repeats,
                                modifier = cell,
                            ) {
                                combo?.let(runtime.keyboard::press)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ModifierKeyCap(
    label: String,
    name: String,
    keyboard: KeyboardBridge,
    modifier: Modifier,
) {
    val view = LocalView.current
    val sticky = keyboard.latches[name]
    val state = sticky?.latch ?: Latch.Off
    val fill = if (state == Latch.Locked) Palette.accent else Palette.surface
    val outline = if (state == Latch.Once) Palette.accent else null
    val textColor = if (state == Latch.Locked) Palette.background else Palette.foreground
    KeyCap(
        modifier.pointerInput(name) {
            presses { scope ->
                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                var locked = false
                val hold =
                    scope.launch {
                        delay(RepeatDelay)
                        locked = true
                        view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                        keyboard.latch(name, "locked")
                    }
                val up = waitForUpOrCancellation()
                hold.cancel()
                if (!locked && up != null) {
                    val next = if (sticky?.latch == Latch.Off) "once" else "off"
                    keyboard.latch(name, next)
                }
            }
        },
        fill = fill,
        outline = outline,
    ) {
        BasicText(label, style = Mono.copy(color = textColor), maxLines = 1)
    }
}

@Composable
private fun ImageKeyCap(
    label: String,
    modifier: Modifier,
    onPick: () -> Unit,
) {
    val view = LocalView.current
    val pick by rememberUpdatedState(onPick)
    var pressed by remember { mutableStateOf(false) }
    KeyCap(
        modifier.pointerInput(label) {
            presses {
                pressed = true
                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                val up = waitForUpOrCancellation()
                pressed = false
                if (up != null) pick()
            }
        },
        fill = if (pressed) Palette.accent else Palette.surface,
    ) {
        val color = if (pressed) Palette.background else Palette.foreground
        Image(Icons.Image, label, Modifier.size(20.dp), colorFilter = ColorFilter.tint(color))
    }
}

@Composable
internal fun RepeatingKeyCap(
    label: String,
    icon: ImageVector?,
    rotation: Float,
    repeats: Boolean,
    modifier: Modifier,
    onPress: () -> Unit,
) {
    val view = LocalView.current
    val press by rememberUpdatedState(onPress)
    var pressed by remember { mutableStateOf(false) }
    KeyCap(
        modifier.pointerInput(label, repeats) {
            presses { scope ->
                pressed = true
                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                val job =
                    scope.launch {
                        press()
                        if (!repeats) return@launch
                        delay(RepeatDelay)
                        while (true) {
                            press()
                            delay(RepeatInterval)
                        }
                    }
                waitForUpOrCancellation()
                job.cancel()
                pressed = false
            }
        },
        fill = if (pressed) Palette.accent else Palette.surface,
    ) {
        val color = if (pressed) Palette.background else Palette.foreground
        if (icon != null) {
            Image(icon, label, Modifier.size(20.dp).rotate(rotation), colorFilter = ColorFilter.tint(color))
        } else {
            BasicText(label, style = Mono.copy(color = color), maxLines = 1)
        }
    }
}

@Composable
internal fun KeyCap(
    modifier: Modifier,
    fill: Color,
    outline: Color? = null,
    content: @Composable () -> Unit,
) {
    val shape = LauncherStyle.shape(8.dp)
    Box(
        modifier
            .clip(shape)
            .background(fill, shape)
            .then(if (outline != null) Modifier.border(FrameWidth, outline, shape) else Modifier),
        contentAlignment = Alignment.Center,
    ) { content() }
}

internal suspend fun PointerInputScope.presses(press: suspend AwaitPointerEventScope.(CoroutineScope) -> Unit) =
    coroutineScope {
        val scope = this
        awaitEachGesture {
            awaitFirstDown()
            press(scope)
        }
    }

internal const val RepeatDelay = 400L
internal const val RepeatInterval = 50L
