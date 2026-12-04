package dev.archagents.ui.settings

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.archagents.R
import dev.archagents.Runtime
import dev.archagents.theme.Style
import dev.archagents.theme.ThemeStore
import dev.archagents.theme.isLightHex
import dev.archagents.theme.parsePaletteHex
import dev.archagents.ui.GroupedCard
import dev.archagents.ui.LauncherStyle
import dev.archagents.ui.OverlayPanel
import dev.archagents.ui.ReadingWidth
import dev.archagents.ui.TonalAction
import dev.archagents.ui.hexColor

private data class BasePreset(
    val bg: String,
    val surface: String,
    val fg: String,
)

private val BASE_PRESETS =
    listOf(
        BasePreset("#121318", "#1e2029", "#e2e5f0"),
        BasePreset("#0f1419", "#19212a", "#d9e6f2"),
        BasePreset("#19141d", "#261f2d", "#ece3f5"),
        BasePreset("#171916", "#222620", "#e3eadf"),
        BasePreset("#f4f6fb", "#ffffff", "#181c24"),
    )

private val ACCENT_SWATCHES =
    listOf(
        "#7aa2f7",
        "#38bdf8",
        "#4ade80",
        "#f59e0b",
        "#fb7185",
        "#c084fc",
        "#2dd4bf",
        "#f97316",
    )

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PaletteScreen(
    runtime: Runtime,
    onDismiss: () -> Unit,
) {
    val store = runtime.themes
    val style = runtime.style
    var customBg by rememberSaveable { mutableStateOf(style.style[Style.CUSTOM_BG]) }
    var customSurface by rememberSaveable { mutableStateOf(style.style[Style.CUSTOM_SURFACE]) }
    var customFg by rememberSaveable { mutableStateOf(style.style[Style.CUSTOM_FG]) }
    var customAccent by rememberSaveable { mutableStateOf(style.style[Style.CUSTOM_ACCENT]) }
    val valid = parsePaletteHex(customBg) != null && parsePaletteHex(customSurface) != null && parsePaletteHex(customFg) != null && parsePaletteHex(customAccent) != null
    val dynamicOn = LauncherStyle.usesSystemWallpaper
    val customActive = store.picked == ThemeStore.CUSTOM_THEME && !dynamicOn

    OverlayPanel(stringResource(R.string.palette_screen_title), onDismiss, contentWidth = ReadingWidth) {
        Column(
            Modifier.verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val dynamicOn = style.style[Style.DYNAMIC_COLOR]
                GroupedCard(0, 1, onClick = { style.update { it.with(Style.DYNAMIC_COLOR, !dynamicOn) } }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f).padding(end = 12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(stringResource(R.string.style_dynamic_color), color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleMedium)
                            Text(stringResource(R.string.style_dynamic_color_hint), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                        }
                        Switch(checked = dynamicOn, onCheckedChange = { on -> style.update { it.with(Style.DYNAMIC_COLOR, on) } })
                    }
                }
            }

            Text(
                stringResource(R.string.palette_custom_heading),
                Modifier.padding(top = 4.dp),
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.titleSmall,
            )
            GroupedCard(0, 1, padding = 16.dp) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    val previewBg = hexColor(customBg) ?: MaterialTheme.colorScheme.surfaceContainerHigh
                    val previewSurface = hexColor(customSurface) ?: MaterialTheme.colorScheme.surfaceContainerHighest
                    val previewFg = hexColor(customFg) ?: MaterialTheme.colorScheme.onSurface
                    val previewAccent = hexColor(customAccent) ?: MaterialTheme.colorScheme.primary
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(previewBg)
                            .border(if (customActive) 2.dp else 1.dp, if (customActive) previewAccent else MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(Modifier.size(34.dp).clip(CircleShape).background(previewSurface), contentAlignment = Alignment.Center) {
                            Box(Modifier.size(14.dp).clip(CircleShape).background(previewAccent))
                        }
                        Column(Modifier.weight(1f)) {
                            Text(stringResource(R.string.palette_custom_title), color = previewFg, style = MaterialTheme.typography.titleSmall)
                            Text("$customBg · $customAccent", color = previewFg.copy(alpha = 0.72f), style = MaterialTheme.typography.labelSmall)
                        }
                        if (valid) {
                            TonalAction(stringResource(R.string.palette_apply_custom)) {
                                store.applyCustom(customBg, customSurface, customFg, customAccent)
                            }
                        }
                    }

                    Text(stringResource(R.string.palette_base_presets), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        for (preset in BASE_PRESETS) {
                            val selected = customBg.equals(preset.bg, ignoreCase = true)
                            Box(
                                Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(hexColor(preset.bg) ?: Color.DarkGray)
                                    .border(if (selected) 2.5.dp else 1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant, CircleShape)
                                    .clickable {
                                        customBg = preset.bg
                                        customSurface = preset.surface
                                        customFg = preset.fg
                                    },
                            )
                        }
                    }

                    Text(stringResource(R.string.palette_accent_presets), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        for (hex in ACCENT_SWATCHES) {
                            val selected = customAccent.equals(hex, ignoreCase = true)
                            Box(
                                Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(hexColor(hex) ?: MaterialTheme.colorScheme.primary)
                                    .border(if (selected) 2.5.dp else 1.dp, if (selected) MaterialTheme.colorScheme.onSurface else Color.Transparent, CircleShape)
                                    .clickable { customAccent = hex },
                            )
                        }
                    }

                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = customBg,
                            onValueChange = { raw ->
                                val next = raw.trim().take(7)
                                customBg = next
                                if (parsePaletteHex(next) != null) {
                                    val light = isLightHex(next)
                                    if (isLightHex(customFg) == light) {
                                        customFg = if (light) "#181c24" else "#e2e5f0"
                                    }
                                    if (isLightHex(customSurface) != light) {
                                        customSurface = if (light) "#ffffff" else "#1e2029"
                                    }
                                }
                            },
                            label = { Text(stringResource(R.string.palette_field_bg)) },
                            singleLine = true,
                            isError = parsePaletteHex(customBg) == null,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = customAccent,
                            onValueChange = { customAccent = it.trim().take(7) },
                            label = { Text(stringResource(R.string.palette_field_accent)) },
                            singleLine = true,
                            isError = parsePaletteHex(customAccent) == null,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            Text(
                stringResource(R.string.palette_bundled_heading),
                Modifier.padding(top = 4.dp),
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.titleSmall,
            )
            val rows = store.choices.chunked(2)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                for (pair in rows) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        for (theme in pair) {
                            val selected = !dynamicOn && store.picked == theme.name
                            ThemePaletteCard(theme, selected = selected, modifier = Modifier.weight(1f)) {
                                store.pick(theme)
                            }
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}
