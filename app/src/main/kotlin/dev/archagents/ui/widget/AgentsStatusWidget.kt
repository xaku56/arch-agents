package dev.archagents.ui.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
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
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import dev.archagents.App
import dev.archagents.R
import dev.archagents.WidgetLaunchActivity

internal object WidgetColors {
    val cardActive = ColorProvider(Color(0xFF20283B))
    val cardInactive = ColorProvider(Color(0xFF171F2E))
    val title = ColorProvider(Color(0xFFF2F4FF))
    val actionBg = ColorProvider(Color(0xFF2C374F))
    val actionText = ColorProvider(Color(0xFFE7EAF7))
    val metaText = ColorProvider(Color(0xFFADB7CF))
    val working = ColorProvider(Color(0xFF78DBA5))
    val approval = ColorProvider(Color(0xFFFFD288))
    val inactive = ColorProvider(Color(0xFF8290A6))
    val monogramBgActive = ColorProvider(Color(0xFFB9C9FF))
    val monogramTextActive = ColorProvider(Color(0xFF16243C))
    val monogramBgInactive = ColorProvider(Color(0xFF8090B4))
    val monogramTextInactive = ColorProvider(Color(0xFF1B263B))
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

internal fun panelStatusText(
    context: Context,
    headline: WidgetHeadline,
): String =
    when (headline.kind) {
        WidgetHeadlineKind.Approval -> context.getString(R.string.widget_status_approval)
        WidgetHeadlineKind.Working,
        WidgetHeadlineKind.Thinking,
        WidgetHeadlineKind.ActiveSession,
        -> context.getString(R.string.widget_status_working)
        WidgetHeadlineKind.Installing -> context.getString(R.string.widget_headline_installing)
        WidgetHeadlineKind.Ready,
        WidgetHeadlineKind.Stopped,
        WidgetHeadlineKind.NotInstalled,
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

internal fun compactTitleFor(
    context: Context,
    snapshot: AgentWidgetSnapshot,
): String =
    snapshot.voiceAgentName
        ?: snapshot.singleOpenAgentName
        ?: snapshot.installedAgents.firstOrNull { it.active }?.name
        ?: snapshot.installedAgents.firstOrNull { it.isDefault }?.name
        ?: snapshot.installedAgents.firstOrNull()?.name
        ?: context.getString(R.string.app_name)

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
    val headline = resolveStatusHeadline(snapshot)
    val tone = panelToneFor(headline)
    val statusText = panelStatusText(context, headline)
    val statusColor =
        when (tone) {
            WidgetStatusTone.Working -> WidgetColors.working
            WidgetStatusTone.Approval -> WidgetColors.approval
            WidgetStatusTone.Inactive -> WidgetColors.inactive
        }
    val headerIntent =
        if (headline.kind in setOf(WidgetHeadlineKind.Approval, WidgetHeadlineKind.Working, WidgetHeadlineKind.Thinking)) {
            WidgetLaunchActivity.intent(context, WidgetActions.VOICE)
        } else {
            WidgetLaunchActivity.intent(context, WidgetActions.HUB)
        }

    when (tier) {
        PanelLayoutTier.Compact ->
            CompactPanel(
                title = compactTitleFor(context, snapshot),
                statusText = statusText,
                statusColor = statusColor,
                headerIntent = headerIntent,
            )
        PanelLayoutTier.Medium ->
            MediumPanel(
                statusText = statusText,
                statusColor = statusColor,
                headerIntent = headerIntent,
            )
        PanelLayoutTier.Expanded ->
            ExpandedPanel(
                statusText = statusText,
                statusColor = statusColor,
                footerText = panelFooterText(context, snapshot),
                headerIntent = headerIntent,
            )
    }
}

@Composable
private fun CompactPanel(
    title: String,
    statusText: String,
    statusColor: ColorProvider,
    headerIntent: android.content.Intent,
) {
    val context = LocalContext.current
    Column(
        modifier =
            GlanceModifier
                .fillMaxSize()
                .cornerRadius(21.dp)
                .background(WidgetColors.cardActive)
                .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = GlanceModifier.fillMaxWidth().clickable(actionStartActivity(headerIntent))) {
            Text(
                text = title,
                style =
                    TextStyle(
                        color = WidgetColors.title,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                maxLines = 1,
            )
            Spacer(GlanceModifier.height(4.dp))
            Text(
                text = statusText,
                style =
                    TextStyle(
                        color = statusColor,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                maxLines = 1,
            )
        }
        Spacer(GlanceModifier.height(7.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            ActionPill(
                label = context.getString(R.string.widget_terminal_button),
                intent = WidgetLaunchActivity.intent(context, WidgetActions.TERMINAL),
            )
            Box(modifier = GlanceModifier.padding(start = 6.dp)) {
                ActionPill(
                    label = context.getString(R.string.widget_voice_button),
                    intent = WidgetLaunchActivity.intent(context, WidgetActions.VOICE),
                )
            }
        }
    }
}

@Composable
private fun MediumPanel(
    statusText: String,
    statusColor: ColorProvider,
    headerIntent: android.content.Intent,
) {
    val context = LocalContext.current
    Row(
        modifier =
            GlanceModifier
                .fillMaxSize()
                .cornerRadius(21.dp)
                .background(WidgetColors.cardActive)
                .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = GlanceModifier.defaultWeight().clickable(actionStartActivity(headerIntent)),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = context.getString(R.string.app_name),
                style =
                    TextStyle(
                        color = WidgetColors.title,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                maxLines = 1,
            )
            Spacer(GlanceModifier.height(2.dp))
            Text(
                text = statusText,
                style =
                    TextStyle(
                        color = statusColor,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                maxLines = 1,
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = GlanceModifier.padding(start = 6.dp)) {
                ActionPill(
                    label = context.getString(R.string.widget_terminal_button),
                    intent = WidgetLaunchActivity.intent(context, WidgetActions.TERMINAL),
                )
            }
            Box(modifier = GlanceModifier.padding(start = 6.dp)) {
                ActionPill(
                    label = context.getString(R.string.widget_voice_button),
                    intent = WidgetLaunchActivity.intent(context, WidgetActions.VOICE),
                )
            }
            Box(modifier = GlanceModifier.padding(start = 6.dp)) {
                ActionPill(
                    label = context.getString(R.string.widget_agents_button),
                    intent = WidgetLaunchActivity.intent(context, WidgetActions.AGENTS),
                )
            }
        }
    }
}

@Composable
private fun ExpandedPanel(
    statusText: String,
    statusColor: ColorProvider,
    footerText: String,
    headerIntent: android.content.Intent,
) {
    val context = LocalContext.current
    Column(
        modifier =
            GlanceModifier
                .fillMaxSize()
                .cornerRadius(26.dp)
                .background(WidgetColors.cardActive)
                .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = GlanceModifier.fillMaxWidth().clickable(actionStartActivity(headerIntent))) {
            Text(
                text = context.getString(R.string.app_name),
                style =
                    TextStyle(
                        color = WidgetColors.title,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                maxLines = 1,
            )
            Spacer(GlanceModifier.height(8.dp))
            Text(
                text = statusText,
                style =
                    TextStyle(
                        color = statusColor,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                maxLines = 1,
            )
        }
        Spacer(GlanceModifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            ActionPill(
                label = context.getString(R.string.widget_terminal_button),
                intent = WidgetLaunchActivity.intent(context, WidgetActions.TERMINAL),
            )
            Box(modifier = GlanceModifier.padding(start = 6.dp)) {
                ActionPill(
                    label = context.getString(R.string.widget_voice_button),
                    intent = WidgetLaunchActivity.intent(context, WidgetActions.VOICE),
                )
            }
            Box(modifier = GlanceModifier.padding(start = 6.dp)) {
                ActionPill(
                    label = context.getString(R.string.widget_agents_button),
                    intent = WidgetLaunchActivity.intent(context, WidgetActions.AGENTS),
                )
            }
        }
        Spacer(GlanceModifier.height(10.dp))
        Text(
            text = footerText,
            style =
                TextStyle(
                    color = WidgetColors.metaText,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Normal,
                ),
            maxLines = 1,
        )
    }
}

@Composable
private fun ActionPill(
    label: String,
    intent: android.content.Intent,
) {
    Box(
        modifier =
            GlanceModifier
                .cornerRadius(11.dp)
                .background(WidgetColors.actionBg)
                .clickable(actionStartActivity(intent))
                .padding(horizontal = 9.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style =
                TextStyle(
                    color = WidgetColors.actionText,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Normal,
                ),
            maxLines = 1,
        )
    }
}
