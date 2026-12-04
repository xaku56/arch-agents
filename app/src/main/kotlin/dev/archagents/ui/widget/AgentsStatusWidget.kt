package dev.archagents.ui.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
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
import dev.archagents.App
import dev.archagents.R
import dev.archagents.WidgetLaunchActivity
import dev.archagents.ui.app.agentIconRes

enum class PanelLayoutTier {
    Compact,
    Medium,
    Expanded,
}

fun panelTierFor(size: DpSize): PanelLayoutTier =
    when {
        size.width < 220.dp -> PanelLayoutTier.Compact
        size.height < 96.dp -> PanelLayoutTier.Medium
        else -> PanelLayoutTier.Expanded
    }

internal fun loadWidgetSnapshot(context: Context): AgentWidgetSnapshot {
    val app = context.applicationContext as? App
    return if (app != null && app.isRuntimeReady()) {
        buildLiveWidgetSnapshot(app.runtime)
    } else {
        WidgetSnapshotStore.loadCold(context)
    }
}

internal fun headlineText(
    context: Context,
    headline: WidgetHeadline,
): String =
    when (headline.kind) {
        WidgetHeadlineKind.Approval ->
            headline.subject?.let { context.getString(R.string.widget_headline_approval, it) }
                ?: context.getString(R.string.widget_headline_approval_generic)
        WidgetHeadlineKind.Working ->
            headline.subject?.let { context.getString(R.string.widget_headline_working, it) }
                ?: context.getString(R.string.widget_headline_working_generic)
        WidgetHeadlineKind.Thinking ->
            headline.subject?.let { context.getString(R.string.widget_headline_thinking, it) }
                ?: context.getString(R.string.widget_headline_thinking_generic)
        WidgetHeadlineKind.ActiveSession ->
            headline.subject?.let { context.getString(R.string.widget_headline_session_one, it) }
                ?: context.getString(R.string.widget_headline_session_many, headline.count)
        WidgetHeadlineKind.Installing -> context.getString(R.string.widget_headline_installing)
        WidgetHeadlineKind.Ready -> context.getString(R.string.widget_headline_ready)
        WidgetHeadlineKind.Stopped -> context.getString(R.string.widget_headline_stopped)
        WidgetHeadlineKind.NotInstalled -> context.getString(R.string.widget_headline_not_installed)
    }

internal fun sublineText(
    context: Context,
    headline: WidgetHeadline,
    snapshot: AgentWidgetSnapshot,
): String =
    when (headline.kind) {
        WidgetHeadlineKind.Approval,
        WidgetHeadlineKind.Working,
        WidgetHeadlineKind.Thinking,
        WidgetHeadlineKind.ActiveSession,
        ->
            when (snapshot.linuxState) {
                WidgetLinuxState.Ready -> context.getString(R.string.widget_headline_ready)
                WidgetLinuxState.Installing -> context.getString(R.string.widget_headline_installing)
                WidgetLinuxState.Stopped -> context.getString(R.string.widget_headline_stopped)
                WidgetLinuxState.NotInstalled -> context.getString(R.string.app_name)
            }
        else -> context.getString(R.string.app_name)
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
        val COMPACT_SIZE = DpSize(110.dp, 48.dp)
        val MEDIUM_SIZE = DpSize(250.dp, 48.dp)
        val EXPANDED_SIZE = DpSize(250.dp, 110.dp)
    }
}

class AgentsStatusWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = AgentsStatusWidget()
}

@Composable
private fun AgentsStatusContent(snapshot: AgentWidgetSnapshot) {
    val context = LocalContext.current
    val size = LocalSize.current
    val tier = panelTierFor(size)
    val headline = resolveStatusHeadline(snapshot)
    val statusLine = headlineText(context, headline)
    val subline = sublineText(context, headline, snapshot)
    val urgent = headline.kind == WidgetHeadlineKind.Approval
    val active =
        headline.kind in setOf(
            WidgetHeadlineKind.Approval,
            WidgetHeadlineKind.Working,
            WidgetHeadlineKind.Thinking,
            WidgetHeadlineKind.ActiveSession,
        )
    val headerIntent =
        if (urgent || headline.kind == WidgetHeadlineKind.Working || headline.kind == WidgetHeadlineKind.Thinking) {
            WidgetLaunchActivity.intent(context, WidgetActions.VOICE)
        } else {
            WidgetLaunchActivity.intent(context, WidgetActions.HUB)
        }

    Box(
        modifier =
            GlanceModifier
                .fillMaxSize()
                .cornerRadius(24.dp)
                .background(GlanceTheme.colors.widgetBackground)
                .padding(horizontal = 14.dp, vertical = if (tier == PanelLayoutTier.Expanded) 12.dp else 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        when (tier) {
            PanelLayoutTier.Compact ->
                CompactPanel(
                    statusLine = statusLine,
                    active = active,
                    urgent = urgent,
                    headerIntent = headerIntent,
                )
            PanelLayoutTier.Medium ->
                MediumPanel(
                    snapshot = snapshot,
                    statusLine = statusLine,
                    active = active,
                    urgent = urgent,
                    headerIntent = headerIntent,
                )
            PanelLayoutTier.Expanded ->
                ExpandedPanel(
                    snapshot = snapshot,
                    statusLine = statusLine,
                    subline = subline,
                    active = active,
                    urgent = urgent,
                    headerIntent = headerIntent,
                )
        }
    }
}

@Composable
private fun CompactPanel(
    statusLine: String,
    active: Boolean,
    urgent: Boolean,
    headerIntent: android.content.Intent,
) {
    val context = LocalContext.current
    Row(
        modifier = GlanceModifier.fillMaxSize(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = GlanceModifier.defaultWeight().clickable(actionStartActivity(headerIntent)),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            StatusDot(active = active, urgent = urgent)
            Spacer(GlanceModifier.width(7.dp))
            Text(
                text = statusLine,
                style =
                    TextStyle(
                        color = if (urgent) GlanceTheme.colors.error else GlanceTheme.colors.onSurface,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                maxLines = 1,
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = GlanceModifier.padding(start = 6.dp)) {
                CompactActionIcon(
                    iconRes = R.drawable.ic_widget_voice,
                    highlighted = urgent,
                    intent = WidgetLaunchActivity.intent(context, WidgetActions.VOICE),
                )
            }
            Box(modifier = GlanceModifier.padding(start = 6.dp)) {
                CompactActionIcon(
                    iconRes = R.drawable.ic_widget_terminal,
                    highlighted = false,
                    intent = WidgetLaunchActivity.intent(context, WidgetActions.TERMINAL),
                )
            }
        }
    }
}

@Composable
private fun MediumPanel(
    snapshot: AgentWidgetSnapshot,
    statusLine: String,
    active: Boolean,
    urgent: Boolean,
    headerIntent: android.content.Intent,
) {
    val context = LocalContext.current
    val agents = snapshot.installedAgents.take(4)
    Row(
        modifier = GlanceModifier.fillMaxSize(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier =
                GlanceModifier
                    .defaultWeight()
                    .clickable(actionStartActivity(headerIntent)),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            StatusDot(active = active, urgent = urgent)
            Spacer(GlanceModifier.width(7.dp))
            Text(
                text = statusLine,
                style =
                    TextStyle(
                        color = if (urgent) GlanceTheme.colors.error else GlanceTheme.colors.onSurface,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                maxLines = 1,
            )
        }
        if (agents.isNotEmpty()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                for (agent in agents) {
                    Box(modifier = GlanceModifier.padding(start = 6.dp)) {
                        CompactAgentChip(agent)
                    }
                }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = GlanceModifier.padding(start = 6.dp)) {
                CompactActionIcon(
                    iconRes = R.drawable.ic_widget_voice,
                    highlighted = urgent,
                    intent = WidgetLaunchActivity.intent(context, WidgetActions.VOICE),
                )
            }
            Box(modifier = GlanceModifier.padding(start = 6.dp)) {
                CompactActionIcon(
                    iconRes = R.drawable.ic_widget_terminal,
                    highlighted = false,
                    intent = WidgetLaunchActivity.intent(context, WidgetActions.TERMINAL),
                )
            }
        }
    }
}

@Composable
private fun ExpandedPanel(
    snapshot: AgentWidgetSnapshot,
    statusLine: String,
    subline: String,
    active: Boolean,
    urgent: Boolean,
    headerIntent: android.content.Intent,
) {
    val context = LocalContext.current
    val agents = snapshot.installedAgents.take(5)
    Column(modifier = GlanceModifier.fillMaxSize()) {
        Row(
            modifier = GlanceModifier.fillMaxWidth().padding(vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = GlanceModifier.defaultWeight().clickable(actionStartActivity(headerIntent)),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                StatusDot(active = active, urgent = urgent, large = true)
                Spacer(GlanceModifier.width(10.dp))
                Column {
                    Text(
                        text = statusLine,
                        style =
                            TextStyle(
                                color = if (urgent) GlanceTheme.colors.error else GlanceTheme.colors.onSurface,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                        maxLines = 1,
                    )
                    Text(
                        text = subline,
                        style =
                            TextStyle(
                                color = GlanceTheme.colors.onSurfaceVariant,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                            ),
                        maxLines = 1,
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = GlanceModifier.padding(start = 8.dp)) {
                    CompactActionIcon(
                        iconRes = R.drawable.ic_widget_voice,
                        highlighted = urgent,
                        intent = WidgetLaunchActivity.intent(context, WidgetActions.VOICE),
                        large = true,
                    )
                }
                Box(modifier = GlanceModifier.padding(start = 8.dp)) {
                    CompactActionIcon(
                        iconRes = R.drawable.ic_widget_terminal,
                        highlighted = false,
                        intent = WidgetLaunchActivity.intent(context, WidgetActions.TERMINAL),
                        large = true,
                    )
                }
            }
        }
        Spacer(GlanceModifier.defaultWeight())
        if (agents.isEmpty()) {
            Box(
                modifier =
                    GlanceModifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .cornerRadius(16.dp)
                        .background(GlanceTheme.colors.secondaryContainer)
                        .clickable(actionStartActivity(WidgetLaunchActivity.intent(context, WidgetActions.HUB)))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = context.getString(R.string.widget_setup_cta),
                    style =
                        TextStyle(
                            color = GlanceTheme.colors.onSecondaryContainer,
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
                agents.forEachIndexed { index, agent ->
                    val tileMod =
                        if (index > 0) {
                            GlanceModifier.defaultWeight().padding(start = 8.dp)
                        } else {
                            GlanceModifier.defaultWeight()
                        }
                    Box(modifier = tileMod) {
                        ExpandedAgentTile(agent)
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusDot(
    active: Boolean,
    urgent: Boolean,
    large: Boolean = false,
) {
    val bg =
        when {
            urgent -> GlanceTheme.colors.error
            active -> GlanceTheme.colors.primary
            else -> GlanceTheme.colors.outline
        }
    val d = if (large) 10.dp else 8.dp
    Box(
        modifier =
            GlanceModifier
                .size(d)
                .cornerRadius(d / 2)
                .background(bg),
    ) {}
}

@Composable
private fun CompactActionIcon(
    iconRes: Int,
    highlighted: Boolean,
    intent: android.content.Intent,
    large: Boolean = false,
) {
    val bg = if (highlighted) GlanceTheme.colors.errorContainer else GlanceTheme.colors.secondaryContainer
    val fg = if (highlighted) GlanceTheme.colors.onErrorContainer else GlanceTheme.colors.onSecondaryContainer
    val boxSize = if (large) 40.dp else 36.dp
    val iconSize = if (large) 20.dp else 18.dp
    Box(
        modifier =
            GlanceModifier
                .size(boxSize)
                .cornerRadius(boxSize / 2)
                .background(bg)
                .clickable(actionStartActivity(intent)),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            provider = ImageProvider(iconRes),
            contentDescription = null,
            modifier = GlanceModifier.size(iconSize),
            colorFilter = ColorFilter.tint(fg),
        )
    }
}

@Composable
private fun CompactAgentChip(agent: AgentWidgetItem) {
    val context = LocalContext.current
    val iconRes = agentIconRes(agent.bin) ?: R.drawable.ic_widget_terminal
    val bg = if (agent.active) GlanceTheme.colors.primaryContainer else GlanceTheme.colors.surfaceVariant
    Box(
        modifier =
            GlanceModifier
                .size(36.dp)
                .cornerRadius(12.dp)
                .background(bg)
                .clickable(actionStartActivity(WidgetLaunchActivity.intent(context, WidgetActions.AGENT, agent.bin))),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            provider = ImageProvider(iconRes),
            contentDescription = agent.name,
            modifier = GlanceModifier.size(20.dp),
        )
    }
}

@Composable
private fun ExpandedAgentTile(agent: AgentWidgetItem) {
    val context = LocalContext.current
    val iconRes = agentIconRes(agent.bin) ?: R.drawable.ic_widget_terminal
    val bg = if (agent.active) GlanceTheme.colors.primaryContainer else GlanceTheme.colors.surfaceVariant
    val fg = if (agent.active) GlanceTheme.colors.onPrimaryContainer else GlanceTheme.colors.onSurface
    Box(
        modifier =
            GlanceModifier
                .fillMaxWidth()
                .height(66.dp)
                .cornerRadius(18.dp)
                .background(bg)
                .clickable(actionStartActivity(WidgetLaunchActivity.intent(context, WidgetActions.AGENT, agent.bin)))
                .padding(horizontal = 6.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (agent.active) {
            Box(
                modifier = GlanceModifier.fillMaxSize(),
                contentAlignment = Alignment.TopEnd,
            ) {
                Box(
                    modifier =
                        GlanceModifier
                            .size(6.dp)
                            .cornerRadius(3.dp)
                            .background(GlanceTheme.colors.primary),
                ) {}
            }
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Image(
                provider = ImageProvider(iconRes),
                contentDescription = agent.name,
                modifier = GlanceModifier.size(24.dp),
            )
            Spacer(GlanceModifier.height(5.dp))
            Text(
                text = agent.name,
                style =
                    TextStyle(
                        color = fg,
                        fontSize = 11.sp,
                        fontWeight = if (agent.active || agent.isDefault) FontWeight.Bold else FontWeight.Medium,
                    ),
                maxLines = 1,
            )
        }
    }
}
