package dev.archagents.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import dev.archagents.R
import dev.archagents.linux.AGENTS
import dev.archagents.ui.app.AgentAvatar
import dev.archagents.ui.settings.AgentPicker

@OptIn(ExperimentalLayoutApi::class)
@Preview(name = "EN 390dp", showBackground = true, widthDp = 390, heightDp = 760)
@Preview(name = "RU 360dp", locale = "ru", showBackground = true, widthDp = 360, heightDp = 760)
@Composable
fun AppHubAgentsPreview() {
    LauncherMaterialTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.Terminal,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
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
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    ) {
                        Row(
                            Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                        ) {
                            Box(
                                Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.tertiary),
                            )
                            Text(
                                stringResource(R.string.hub_status_running),
                                color = MaterialTheme.colorScheme.onSurface,
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                            )
                        }
                    }
                }

                ExpressiveSegmentedRow(
                    options =
                        listOf(
                            stringResource(R.string.tab_sys_agents),
                            stringResource(R.string.tab_sys_apps),
                            stringResource(R.string.tab_sys_packages),
                            stringResource(R.string.tab_sys_linux),
                        ),
                    selected = 0,
                    onSelect = {},
                )

                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        stringResource(R.string.hub_my_agents),
                        Modifier.weight(1f),
                        color = MaterialTheme.colorScheme.primary,
                        style = MaterialTheme.typography.titleSmall,
                    )
                    BracketAction(
                        stringResource(R.string.hub_manage_agents),
                        MaterialTheme.colorScheme.primary,
                        onClick = {},
                    )
                }

                val sampleAgents = AGENTS.take(4)
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    sampleAgents.forEachIndexed { index, agent ->
                        GroupedCard(index = index, count = sampleAgents.size, padding = 14.dp) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                AgentAvatar(agent, size = 42.dp)
                                Spacer(Modifier.width(12.dp))
                                Column(
                                    Modifier
                                        .weight(1f)
                                        .padding(end = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(3.dp),
                                ) {
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        itemVerticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            agent.name,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            style = MaterialTheme.typography.titleMedium,
                                        )
                                        if (index == 0) {
                                            Surface(
                                                shape = CircleShape,
                                                color = MaterialTheme.colorScheme.primaryContainer,
                                            ) {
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
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                TonalAction(stringResource(R.string.agents_open), onClick = {})
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Preview(showBackground = true, widthDp = 390, heightDp = 460)
@Composable
fun AgentAvatarsGridPreview() {
    LauncherMaterialTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                SectionLabel(stringResource(R.string.hub_my_agents))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    AGENTS.forEach { agent ->
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.width(64.dp),
                        ) {
                            AgentAvatar(agent, size = 44.dp)
                            Text(
                                agent.name,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Preview(name = "Settings RU 360dp", locale = "ru", showBackground = true, widthDp = 360, heightDp = 760)
@Composable
fun SettingsScreenPreview() {
    LauncherMaterialTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
            ) {
                Text(
                    stringResource(R.string.settings_title),
                    Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
                    color = MaterialTheme.colorScheme.onSurface,
                    style = MaterialTheme.typography.headlineSmall,
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    stringResource(R.string.style_dynamic_color),
                    Modifier.padding(bottom = 8.dp),
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.titleSmall,
                )
                GroupedCard(0, 1) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f).padding(end = 12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                stringResource(R.string.style_dynamic_color),
                                color = MaterialTheme.colorScheme.onSurface,
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Text(
                                stringResource(R.string.style_dynamic_color_hint),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                        Switch(checked = false, onCheckedChange = {})
                    }
                }
                Spacer(Modifier.height(20.dp))
                Text(
                    stringResource(R.string.settings_app_heading),
                    Modifier.padding(bottom = 8.dp),
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.titleSmall,
                )
                val rows =
                    listOf(
                        Triple(R.string.settings_language, R.string.settings_language_phone, true),
                        Triple(R.string.settings_permissions, R.string.settings_permissions_subtitle, false),
                        Triple(R.string.settings_android, R.string.settings_android_subtitle, false),
                        Triple(R.string.settings_licenses, R.string.settings_licenses_subtitle, false),
                    )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    rows.forEachIndexed { index, (title, subtitle, isDropdown) ->
                        GroupedCard(index, rows.size) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        stringResource(title),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        style = MaterialTheme.typography.titleMedium,
                                    )
                                    Text(
                                        stringResource(subtitle),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        style = MaterialTheme.typography.bodySmall,
                                    )
                                }
                                Icon(
                                    if (isDropdown) Icons.ChevronDown else Icons.ChevronRight,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Preview(name = "Setup RU 360dp", locale = "ru", showBackground = true, widthDp = 360, heightDp = 760)
@Composable
fun SetupOnboardingPreview() {
    LauncherMaterialTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 20.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.Terminal,
                            contentDescription = null,
                            modifier = Modifier.size(22.dp),
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                    Text(
                        stringResource(R.string.app_name),
                        color = MaterialTheme.colorScheme.onSurface,
                        style = MaterialTheme.typography.headlineSmall,
                    )
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    stringResource(R.string.setup_title),
                    color = MaterialTheme.colorScheme.onSurface,
                    style = MaterialTheme.typography.headlineSmall,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    stringResource(R.string.setup_subtitle),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium,
                )
                Spacer(Modifier.height(18.dp))
                Box(Modifier.weight(1f)) {
                    AgentPicker(picked = listOf("claude", "codex"), onToggle = {})
                }
                Spacer(Modifier.height(12.dp))
                Button(onClick = {}, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.linux_install))
                }
                TextButton(onClick = {}, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                    Text(stringResource(R.string.setup_skip))
                }
            }
        }
    }
}

@Preview(name = "Palette RU 360dp", locale = "ru", showBackground = true, widthDp = 360, heightDp = 640)
@Composable
fun PaletteBuilderPreview() {
    LauncherMaterialTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            Column(
                Modifier.fillMaxWidth().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    stringResource(R.string.palette_screen_title),
                    color = MaterialTheme.colorScheme.onSurface,
                    style = MaterialTheme.typography.headlineSmall,
                )
                Text(
                    stringResource(R.string.palette_custom_heading),
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.titleSmall,
                )
                GroupedCard(0, 1, padding = 16.dp) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        val previewBg = Color(0xFF142620)
                        val previewSurface = Color(0xFF203B31)
                        val previewFg = Color(0xFFDFEDE5)
                        val previewAccent = Color(0xFF8BCBB1)
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(previewBg)
                                .border(2.dp, previewAccent, RoundedCornerShape(14.dp))
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(
                                Modifier.size(34.dp).clip(CircleShape).background(previewSurface),
                                contentAlignment = Alignment.Center,
                            ) {
                                Box(Modifier.size(14.dp).clip(CircleShape).background(previewAccent))
                            }
                            Column(Modifier.weight(1f)) {
                                Text(
                                    stringResource(R.string.palette_custom_title),
                                    color = previewFg,
                                    style = MaterialTheme.typography.titleSmall,
                                )
                                Text(
                                    stringResource(R.string.style_dynamic_color_name),
                                    color = previewFg.copy(alpha = 0.72f),
                                    style = MaterialTheme.typography.labelSmall,
                                )
                            }
                            TonalAction(stringResource(R.string.palette_apply_custom), onClick = {})
                        }
                        Text(
                            stringResource(R.string.palette_base_presets),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.labelMedium,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            listOf(0xFF121318, 0xFF0F1419, 0xFF19141D, 0xFF171916, 0xFFF4F6FB).forEachIndexed { idx, c ->
                                Box(
                                    Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(Color(c))
                                        .border(
                                            if (idx == 3) 2.5.dp else 1.dp,
                                            if (idx == 3) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                            CircleShape,
                                        ),
                                )
                            }
                        }
                        Text(
                            stringResource(R.string.palette_accent_presets),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.labelMedium,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(0xFF7AA2F7, 0xFF38BDF8, 0xFF4ADE80, 0xFFF59E0B, 0xFFFB7185, 0xFFC084FC, 0xFF2DD4BF, 0xFFF97316).forEachIndexed { idx, c ->
                                Box(
                                    Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(Color(c))
                                        .border(
                                            if (idx == 6) 2.5.dp else 0.dp,
                                            if (idx == 6) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                            CircleShape,
                                        ),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
