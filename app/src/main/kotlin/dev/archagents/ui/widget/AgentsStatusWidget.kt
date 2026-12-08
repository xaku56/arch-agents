package dev.archagents.ui.widget

import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import dev.archagents.App
import dev.archagents.R
import dev.archagents.WidgetLaunchActivity
import dev.archagents.ui.app.agentIconRes

internal data class WidgetResolvedColors(
    val cardActive: ColorProvider,
    val cardInactive: ColorProvider,
    val tile: ColorProvider,
    val pill: ColorProvider,
    val accentContainer: ColorProvider,
    val onAccent: ColorProvider,
    val title: ColorProvider,
    val meta: ColorProvider,
    val working: ColorProvider,
    val workingPillBg: ColorProvider,
    val approval: ColorProvider,
    val approvalPillBg: ColorProvider,
    val inactive: ColorProvider,
    val inactivePillBg: ColorProvider,
)

@Composable
internal fun resolveWidgetColors(theme: WidgetThemeSpec): WidgetResolvedColors {
    if (theme.useDynamic && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val c = GlanceTheme.colors
        val light = theme.isLight
        return WidgetResolvedColors(
            cardActive = c.surface,
            cardInactive = c.surfaceVariant,
            tile = c.surfaceVariant,
            pill = c.secondaryContainer,
            accentContainer = c.primaryContainer,
            onAccent = c.onPrimaryContainer,
            title = c.onSurface,
            meta = c.onSurfaceVariant,
            working = ColorProvider(if (light) Color(0xFF1B8A56) else Color(0xFF78DBA5)),
            workingPillBg = c.tertiaryContainer,
            approval = ColorProvider(if (light) Color(0xFF9A6108) else Color(0xFFFFD288)),
            approvalPillBg = c.secondaryContainer,
            inactive = c.onSurfaceVariant,
            inactivePillBg = c.surfaceVariant,
        )
    }
    val bg = Color(theme.backgroundArgb)
    val surface = Color(theme.surfaceArgb)
    val fg = Color(theme.foregroundArgb)
    val muted = Color(theme.mutedArgb)
    val accent = Color(theme.accentArgb)
    val light = theme.isLight
    val cardIdle = if (light) lerp(bg, Color.Black, 0.03f) else lerp(bg, Color.Black, 0.16f)
    val tileColor = lerp(bg, surface, 0.72f)
    val accentBg = lerp(surface, accent, if (light) 0.28f else 0.24f)
    val workingColor = if (light) Color(0xFF1B8A56) else Color(0xFF78DBA5)
    val approvalColor = if (light) Color(0xFF9A6108) else Color(0xFFFFD288)
    val inactiveColor = if (light) Color(0xFF6A7B73) else Color(0xFF8290A6)
    return WidgetResolvedColors(
        cardActive = ColorProvider(bg),
        cardInactive = ColorProvider(cardIdle),
        tile = ColorProvider(tileColor),
        pill = ColorProvider(surface),
        accentContainer = ColorProvider(accentBg),
        onAccent = ColorProvider(fg),
        title = ColorProvider(fg),
        meta = ColorProvider(muted),
        working = ColorProvider(workingColor),
        workingPillBg = ColorProvider(if (light) Color(0xFFD8F1E3) else lerp(bg, workingColor, 0.16f)),
        approval = ColorProvider(approvalColor),
        approvalPillBg = ColorProvider(if (light) Color(0xFFF6E7C8) else lerp(bg, approvalColor, 0.16f)),
        inactive = ColorProvider(inactiveColor),
        inactivePillBg = ColorProvider(surface),
    )
}

enum class PanelLayoutTier {
    Compact,
    Medium,
    Expanded,
}

enum class WidgetStatusTone {
    Working,
    Approval,
    Inactive,
}

fun panelTierFor(size: DpSize): PanelLayoutTier =
    when {
        size.width < 220.dp -> PanelLayoutTier.Compact
        size.height < 96.dp -> PanelLayoutTier.Medium
        else -> PanelLayoutTier.Expanded
    }

fun panelToneFor(headline: WidgetHeadline): WidgetStatusTone =
    when (headline.kind) {
        WidgetHeadlineKind.Approval -> WidgetStatusTone.Approval
        WidgetHeadlineKind.Working,
        WidgetHeadlineKind.Thinking,
        WidgetHeadlineKind.ActiveSession,
        WidgetHeadlineKind.Installing,
        -> WidgetStatusTone.Working
        WidgetHeadlineKind.Ready,
        WidgetHeadlineKind.Stopped,
        WidgetHeadlineKind.NotInstalled,
        -> WidgetStatusTone.Inactive
    }

internal fun loadWidgetSnapshot(context: Context): AgentWidgetSnapshot {
    val app = context.applicationContext as? App
    return if (app != null && app.isRuntimeReady()) {
        buildLiveWidgetSnapshot(app.runtime)
    } else {
        WidgetSnapshotStore.loadCold(context)
    }
}

internal fun panelHeaderTitle(
    context: Context,
    header: WidgetPanelHeader,
): String =
    when (header.kind) {
        WidgetHeaderKind.Approval,
        WidgetHeaderKind.SingleAgentWorking,
        -> header.agentName ?: context.getString(R.string.widget_agents_button)
        WidgetHeaderKind.MultiAgentsWorking ->
            context.resources.getQuantityString(
                R.plurals.widget_header_active_agents,
                header.activeAgentCount,
                header.activeAgentCount,
            )
        WidgetHeaderKind.TerminalActive -> context.getString(R.string.widget_terminal_button)
        WidgetHeaderKind.Installing -> context.getString(R.string.app_name)
        WidgetHeaderKind.Ready,
        WidgetHeaderKind.Stopped,
        WidgetHeaderKind.NotInstalled,
        -> context.getString(R.string.widget_agents_button)
    }

internal fun panelStatusText(
    context: Context,
    header: WidgetPanelHeader,
): String =
    when (header.kind) {
        WidgetHeaderKind.Approval -> context.getString(R.string.widget_status_approval)
        WidgetHeaderKind.MultiAgentsWorking -> context.getString(R.string.widget_status_working_plural)
        WidgetHeaderKind.SingleAgentWorking,
        WidgetHeaderKind.TerminalActive,
        -> context.getString(R.string.widget_status_working)
        WidgetHeaderKind.Installing -> context.getString(R.string.widget_headline_installing)
        WidgetHeaderKind.Ready -> context.getString(R.string.widget_status_ready)
        WidgetHeaderKind.Stopped,
        WidgetHeaderKind.NotInstalled,
        -> context.getString(R.string.widget_status_inactive)
    }

internal fun panelFooterText(
    context: Context,
    snapshot: AgentWidgetSnapshot,
): String =
    when (snapshot.linuxState) {
        WidgetLinuxState.Ready ->
            if (snapshot.openSessionCount > 0) {
                context.resources.getQuantityString(
                    R.plurals.widget_footer_running_sessions,
                    snapshot.openSessionCount,
                    snapshot.openSessionCount,
                )
            } else {
                context.getString(R.string.widget_footer_running)
            }
        WidgetLinuxState.Installing -> context.getString(R.string.widget_footer_installing)
        WidgetLinuxState.Stopped -> context.getString(R.string.widget_footer_stopped)
        WidgetLinuxState.NotInstalled -> context.getString(R.string.widget_footer_not_installed)
    }

class AgentsStatusWidget : GlanceAppWidget() {
    override val sizeMode: SizeMode =
        SizeMode.Responsive(setOf(COMPACT_SIZE, MEDIUM_SIZE, EXPANDED_SIZE))

    override suspend fun provideGlance(
        context: Context,
        id: GlanceId,
    ) {
        val initial = loadWidgetSnapshot(context)
        val flow = WidgetSnapshotBus.flow(context)
        provideContent {
            val current by flow.collectAsState()
            GlanceTheme {
                AgentsStatusContent(current ?: initial)
            }
        }
    }

    companion object {
        val COMPACT_SIZE = DpSize(170.dp, 96.dp)
        val MEDIUM_SIZE = DpSize(250.dp, 56.dp)
        val EXPANDED_SIZE = DpSize(250.dp, 120.dp)
    }
}

class AgentsStatusWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = AgentsStatusWidget()
}

@Composable
private fun AgentsStatusContent(snapshot: AgentWidgetSnapshot) {
    val context = LocalContext.current
    val tier = panelTierFor(LocalSize.current)
    val colors = resolveWidgetColors(snapshot.theme)
    val headline = resolveStatusHeadline(snapshot)
    val header = resolvePanelHeader(snapshot)
    val tone = panelToneFor(headline)
    val title = panelHeaderTitle(context, header)
    val statusText = panelStatusText(context, header)
    val statusColor =
        when (tone) {
            WidgetStatusTone.Working -> colors.working
            WidgetStatusTone.Approval -> colors.approval
            WidgetStatusTone.Inactive -> colors.inactive
        }
    val statusPillBg =
        when (tone) {
            WidgetStatusTone.Working -> colors.workingPillBg
            WidgetStatusTone.Approval -> colors.approvalPillBg
            WidgetStatusTone.Inactive -> colors.inactivePillBg
        }
    val dotRes =
        when (tone) {
            WidgetStatusTone.Working -> R.drawable.ic_widget_dot_working
            WidgetStatusTone.Approval -> R.drawable.ic_widget_dot_approval
            WidgetStatusTone.Inactive -> R.drawable.ic_widget_dot_inactive
        }
    val headerIntent =
        when (header.kind) {
            WidgetHeaderKind.Approval -> WidgetLaunchActivity.intent(context, WidgetActions.VOICE)
            WidgetHeaderKind.SingleAgentWorking -> {
                val activeBin = snapshot.voiceAgentBin ?: snapshot.openAgentBins.firstOrNull()
                if (activeBin != null) {
                    WidgetLaunchActivity.intent(context, WidgetActions.AGENT, activeBin)
                } else {
                    WidgetLaunchActivity.intent(context, WidgetActions.HUB)
                }
            }
            WidgetHeaderKind.TerminalActive -> WidgetLaunchActivity.intent(context, WidgetActions.TERMINAL)
            else -> WidgetLaunchActivity.intent(context, WidgetActions.HUB)
        }

    when (tier) {
        PanelLayoutTier.Compact ->
            CompactPanel(
                title = title,
                dotRes = dotRes,
                colors = colors,
                headerIntent = headerIntent,
            )
        PanelLayoutTier.Medium ->
            MediumPanel(
                title = title,
                statusText = statusText,
                statusColor = statusColor,
                dotRes = dotRes,
                agents = snapshot.installedAgents.take(3),
                colors = colors,
                headerIntent = headerIntent,
            )
        PanelLayoutTier.Expanded ->
            ExpandedPanel(
                title = title,
                statusText = statusText,
                statusColor = statusColor,
                statusPillBg = statusPillBg,
                dotRes = dotRes,
                snapshot = snapshot,
                footerText = panelFooterText(context, snapshot),
                colors = colors,
                headerIntent = headerIntent,
            )
    }
}

@Composable
private fun CompactPanel(
    title: String,
    dotRes: Int,
    colors: WidgetResolvedColors,
    headerIntent: Intent,
) {
    val context = LocalContext.current
    Column(
        modifier =
            GlanceModifier
                .fillMaxSize()
                .cornerRadius(22.dp)
                .background(colors.cardActive)
                .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = GlanceModifier.fillMaxWidth().clickable(actionStartActivity(headerIntent)),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Image(
                provider = ImageProvider(dotRes),
                contentDescription = null,
                modifier = GlanceModifier.size(9.dp),
            )
            Spacer(GlanceModifier.width(6.dp))
            Text(
                text = title,
                style =
                    TextStyle(
                        color = colors.title,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                maxLines = 1,
            )
        }
        Spacer(GlanceModifier.height(9.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconLabelPill(
                iconRes = R.drawable.ic_widget_terminal,
                label = context.getString(R.string.widget_terminal_short),
                bg = colors.accentContainer,
                fg = colors.onAccent,
                intent = WidgetLaunchActivity.intent(context, WidgetActions.TERMINAL),
            )
            Spacer(GlanceModifier.width(6.dp))
            IconLabelPill(
                iconRes = R.drawable.ic_widget_voice,
                label = context.getString(R.string.widget_voice_button),
                bg = colors.pill,
                fg = colors.title,
                intent = WidgetLaunchActivity.intent(context, WidgetActions.VOICE),
            )
        }
    }
}

@Composable
private fun MediumPanel(
    title: String,
    statusText: String,
    statusColor: ColorProvider,
    dotRes: Int,
    agents: List<AgentWidgetItem>,
    colors: WidgetResolvedColors,
    headerIntent: Intent,
) {
    val context = LocalContext.current
    Row(
        modifier =
            GlanceModifier
                .fillMaxSize()
                .cornerRadius(22.dp)
                .background(colors.cardActive)
                .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = GlanceModifier.defaultWeight().clickable(actionStartActivity(headerIntent)),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = title,
                style =
                    TextStyle(
                        color = colors.title,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                maxLines = 1,
            )
            Spacer(GlanceModifier.height(2.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    provider = ImageProvider(dotRes),
                    contentDescription = null,
                    modifier = GlanceModifier.size(8.dp),
                )
                Spacer(GlanceModifier.width(5.dp))
                Text(
                    text = statusText,
                    style =
                        TextStyle(
                            color = statusColor,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                        ),
                    maxLines = 1,
                )
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            for (agent in agents) {
                Spacer(GlanceModifier.width(6.dp))
                WidgetAgentIcon(
                    bin = agent.bin,
                    label = agent.name,
                    size = 36.dp,
                    radius = 11.dp,
                    colors = colors,
                    intent = WidgetLaunchActivity.intent(context, WidgetActions.AGENT, agent.bin),
                )
            }
            Spacer(GlanceModifier.width(6.dp))
            QuickIconButton(
                iconRes = R.drawable.ic_widget_terminal,
                size = 36.dp,
                bg = colors.accentContainer,
                fg = colors.onAccent,
                intent = WidgetLaunchActivity.intent(context, WidgetActions.TERMINAL),
            )
        }
    }
}

@Composable
private fun ExpandedPanel(
    title: String,
    statusText: String,
    statusColor: ColorProvider,
    statusPillBg: ColorProvider,
    dotRes: Int,
    snapshot: AgentWidgetSnapshot,
    footerText: String,
    colors: WidgetResolvedColors,
    headerIntent: Intent,
) {
    val context = LocalContext.current
    val dockAgents = snapshot.installedAgents.take(4)
    Column(
        modifier =
            GlanceModifier
                .fillMaxSize()
                .cornerRadius(26.dp)
                .background(colors.cardActive)
                .padding(horizontal = 15.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = GlanceModifier.defaultWeight().clickable(actionStartActivity(headerIntent)),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = title,
                    style =
                        TextStyle(
                            color = colors.title,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                    maxLines = 1,
                )
                Spacer(GlanceModifier.width(7.dp))
                Row(
                    modifier =
                        GlanceModifier
                            .cornerRadius(99.dp)
                            .background(statusPillBg)
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Image(
                        provider = ImageProvider(dotRes),
                        contentDescription = null,
                        modifier = GlanceModifier.size(7.dp),
                    )
                    Spacer(GlanceModifier.width(4.dp))
                    Text(
                        text = statusText,
                        style =
                            TextStyle(
                                color = statusColor,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                            ),
                        maxLines = 1,
                    )
                }
            }
            Spacer(GlanceModifier.width(6.dp))
            QuickIconButton(
                iconRes = R.drawable.ic_widget_terminal,
                size = 34.dp,
                bg = colors.accentContainer,
                fg = colors.onAccent,
                intent = WidgetLaunchActivity.intent(context, WidgetActions.TERMINAL),
            )
            Spacer(GlanceModifier.width(6.dp))
            QuickIconButton(
                iconRes = R.drawable.ic_widget_voice,
                size = 34.dp,
                bg = colors.pill,
                fg = colors.title,
                intent = WidgetLaunchActivity.intent(context, WidgetActions.VOICE),
            )
        }

        Spacer(GlanceModifier.height(10.dp))

        if (dockAgents.isEmpty()) {
            Box(
                modifier =
                    GlanceModifier
                        .fillMaxWidth()
                        .cornerRadius(14.dp)
                        .background(colors.tile)
                        .clickable(actionStartActivity(WidgetLaunchActivity.intent(context, WidgetActions.AGENTS)))
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = context.getString(R.string.hub_choose_agents),
                    style =
                        TextStyle(
                            color = colors.title,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                        ),
                    maxLines = 1,
                )
            }
        } else {
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                dockAgents.forEachIndexed { index, agent ->
                    if (index > 0) Spacer(GlanceModifier.width(7.dp))
                    val agentStatus = resolveShortcutStatus(agent.bin, agent.bin, snapshot)
                    val tileDot =
                        when (agentStatus) {
                            ShortcutStatus.Approval -> R.drawable.ic_widget_dot_approval
                            ShortcutStatus.Working, ShortcutStatus.Thinking, ShortcutStatus.Open -> R.drawable.ic_widget_dot_working
                            else -> null
                        }
                    Column(
                        modifier =
                            GlanceModifier
                                .defaultWeight()
                                .cornerRadius(15.dp)
                                .background(colors.tile)
                                .clickable(actionStartActivity(WidgetLaunchActivity.intent(context, WidgetActions.AGENT, agent.bin)))
                                .padding(horizontal = 4.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(
                            modifier = GlanceModifier.size(40.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            WidgetAgentIcon(
                                bin = agent.bin,
                                label = agent.name,
                                size = 34.dp,
                                radius = 10.dp,
                                colors = colors,
                                intent = null,
                            )
                            if (tileDot != null) {
                                Box(
                                    modifier = GlanceModifier.fillMaxSize(),
                                    contentAlignment = Alignment.TopEnd,
                                ) {
                                    Image(
                                        provider = ImageProvider(tileDot),
                                        contentDescription = null,
                                        modifier = GlanceModifier.size(10.dp),
                                    )
                                }
                            }
                        }
                        Spacer(GlanceModifier.height(4.dp))
                        Text(
                            text = agent.name,
                            style =
                                TextStyle(
                                    color = colors.title,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Medium,
                                ),
                            maxLines = 1,
                        )
                    }
                }
            }
        }

        Spacer(GlanceModifier.height(9.dp))

        Text(
            text = footerText,
            style =
                TextStyle(
                    color = colors.meta,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Normal,
                ),
            maxLines = 1,
        )
    }
}

@Composable
internal fun WidgetAgentIcon(
    bin: String?,
    label: String,
    size: Dp,
    radius: Dp,
    colors: WidgetResolvedColors,
    intent: Intent?,
) {
    val iconRes = bin?.let(::agentIconRes)
    val baseMod =
        GlanceModifier
            .size(size)
            .cornerRadius(radius)
            .let { if (intent != null) it.clickable(actionStartActivity(intent)) else it }
    if (iconRes != null) {
        Box(modifier = baseMod, contentAlignment = Alignment.Center) {
            Image(
                provider = ImageProvider(iconRes),
                contentDescription = label,
                modifier = GlanceModifier.fillMaxSize().cornerRadius(radius),
                contentScale = ContentScale.Crop,
            )
        }
    } else {
        Box(
            modifier = baseMod.background(colors.accentContainer),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = monogramFor(label),
                style =
                    TextStyle(
                        color = colors.onAccent,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun QuickIconButton(
    iconRes: Int,
    size: Dp,
    bg: ColorProvider,
    fg: ColorProvider,
    intent: Intent,
) {
    Box(
        modifier =
            GlanceModifier
                .size(size)
                .cornerRadius(12.dp)
                .background(bg)
                .clickable(actionStartActivity(intent)),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            provider = ImageProvider(iconRes),
            contentDescription = null,
            modifier = GlanceModifier.size(18.dp),
            colorFilter = ColorFilter.tint(fg),
        )
    }
}

@Composable
private fun IconLabelPill(
    iconRes: Int,
    label: String,
    bg: ColorProvider,
    fg: ColorProvider,
    intent: Intent,
) {
    Row(
        modifier =
            GlanceModifier
                .cornerRadius(12.dp)
                .background(bg)
                .clickable(actionStartActivity(intent))
                .padding(horizontal = 9.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Image(
            provider = ImageProvider(iconRes),
            contentDescription = null,
            modifier = GlanceModifier.size(14.dp),
            colorFilter = ColorFilter.tint(fg),
        )
        Spacer(GlanceModifier.width(5.dp))
        Text(
            text = label,
            style =
                TextStyle(
                    color = fg,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                ),
            maxLines = 1,
        )
    }
}
