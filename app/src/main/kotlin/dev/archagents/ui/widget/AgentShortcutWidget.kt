package dev.archagents.ui.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.widget.RemoteViews
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.stringPreferencesKey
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
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.background
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import dev.archagents.R
import dev.archagents.WidgetLaunchActivity
import dev.archagents.linux.AGENTS
import dev.archagents.ui.app.agentIconRes
import dev.archagents.voice.VoiceSession
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

enum class ShortcutLayoutTier {
    IconOnly,
    Tile,
    WideCard,
}

enum class ShortcutStatus {
    Approval,
    Working,
    Thinking,
    Open,
    Ready,
    Stopped,
    Setup,
}

fun shortcutTierFor(size: DpSize): ShortcutLayoutTier =
    when {
        size.width >= 140.dp -> ShortcutLayoutTier.WideCard
        size.height >= 72.dp -> ShortcutLayoutTier.Tile
        else -> ShortcutLayoutTier.IconOnly
    }

fun resolveShortcutTarget(
    configuredId: String?,
    installedIds: List<String>,
): String {
    if (configuredId == WidgetActions.TERMINAL || configuredId == WidgetActions.VOICE) return configuredId
    if (configuredId != null && configuredId in installedIds) return configuredId
    return SHORTCUT_DEFAULT
}

fun resolveShortcutStatus(
    resolvedTarget: String,
    targetBin: String?,
    snapshot: AgentWidgetSnapshot,
): ShortcutStatus {
    if (snapshot.linuxState == WidgetLinuxState.NotInstalled) return ShortcutStatus.Setup
    val matchesVoice =
        resolvedTarget == WidgetActions.VOICE ||
            (targetBin != null && snapshot.voiceAgentBin == targetBin)
    if (matchesVoice) {
        when (snapshot.voicePhase) {
            VoiceSession.Phase.Approval -> return ShortcutStatus.Approval
            VoiceSession.Phase.Working -> return ShortcutStatus.Working
            VoiceSession.Phase.Thinking, VoiceSession.Phase.Starting -> return ShortcutStatus.Thinking
            else -> Unit
        }
    }
    val open =
        when (resolvedTarget) {
            WidgetActions.TERMINAL -> snapshot.hasOpenTerminal
            WidgetActions.VOICE -> snapshot.voicePhase != VoiceSession.Phase.Off
            else -> targetBin != null && targetBin in snapshot.openAgentBins
        }
    if (open) return ShortcutStatus.Open
    return if (snapshot.linuxState == WidgetLinuxState.Ready) ShortcutStatus.Ready else ShortcutStatus.Stopped
}

const val SHORTCUT_DEFAULT = "default"
private const val ACTION_PIN_CALLBACK = "dev.archagents.widget.PIN_CALLBACK"
private const val EXTRA_PIN_TARGET = "pin_target"

fun canPinAgentWidget(context: Context): Boolean =
    Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
        AppWidgetManager.getInstance(context).isRequestPinAppWidgetSupported

internal fun buildPinPreview(
    context: Context,
    target: String,
): RemoteViews {
    val views = RemoteViews(context.packageName, R.layout.widget_preview_agent_shortcut)
    val label =
        when (target) {
            WidgetActions.TERMINAL -> context.getString(R.string.widget_terminal_button)
            WidgetActions.VOICE -> context.getString(R.string.widget_voice_button)
            else -> AGENTS.firstOrNull { it.bin == target }?.name ?: context.getString(R.string.app_name)
        }
    val iconRes =
        when (target) {
            WidgetActions.TERMINAL -> R.drawable.ic_widget_terminal
            WidgetActions.VOICE -> R.drawable.ic_widget_voice
            else -> agentIconRes(target) ?: R.drawable.ic_widget_terminal
        }
    views.setTextViewText(R.id.widget_preview_shortcut_label, label)
    views.setImageViewResource(R.id.widget_preview_shortcut_icon, iconRes)
    return views
}

fun requestPinAgentWidget(
    context: Context,
    target: String,
): Boolean {
    if (!canPinAgentWidget(context)) return false
    val manager = AppWidgetManager.getInstance(context)
    val provider = ComponentName(context, AgentShortcutWidgetReceiver::class.java)
    val callbackIntent =
        Intent(context, AgentShortcutPinCallbackReceiver::class.java).apply {
            action = ACTION_PIN_CALLBACK
            data = Uri.parse("archagents://pin/$target")
            putExtra(EXTRA_PIN_TARGET, target)
        }
    val flags =
        PendingIntent.FLAG_UPDATE_CURRENT or
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else 0
    val callback = PendingIntent.getBroadcast(context, target.hashCode(), callbackIntent, flags)
    val extras =
        Bundle().apply {
            putParcelable(AppWidgetManager.EXTRA_APPWIDGET_PREVIEW, buildPinPreview(context, target))
        }
    return manager.requestPinAppWidget(provider, extras, callback)
}

class AgentShortcutWidget : GlanceAppWidget() {
    override val stateDefinition = PreferencesGlanceStateDefinition

    override val sizeMode: SizeMode =
        SizeMode.Responsive(setOf(SMALL_TILE, REGULAR_TILE, WIDE_CARD))

    override suspend fun provideGlance(
        context: Context,
        id: GlanceId,
    ) {
        val initial = loadWidgetSnapshot(context)
        val flow = WidgetSnapshotBus.flow(context)
        provideContent {
            val current by flow.collectAsState()
            GlanceTheme {
                val prefs = currentState<Preferences>()
                val configured = prefs[KEY_TARGET]
                AgentShortcutContent(current ?: initial, configured)
            }
        }
    }

    companion object {
        val KEY_TARGET = stringPreferencesKey("target")
        val SMALL_TILE = DpSize(48.dp, 48.dp)
        val REGULAR_TILE = DpSize(80.dp, 80.dp)
        val WIDE_CARD = DpSize(160.dp, 80.dp)
    }
}

class AgentShortcutWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = AgentShortcutWidget()
}

class AgentShortcutPinCallbackReceiver : BroadcastReceiver() {
    override fun onReceive(
        context: Context,
        intent: Intent,
    ) {
        val target = intent.getStringExtra(EXTRA_PIN_TARGET) ?: return
        val appWidgetId = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) return
        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.Main).launch {
            try {
                runCatching {
                    val glanceId = GlanceAppWidgetManager(context).getGlanceIdBy(appWidgetId)
                    updateAppWidgetState(context, glanceId) { prefs ->
                        prefs[AgentShortcutWidget.KEY_TARGET] = target
                    }
                    AgentShortcutWidget().update(context, glanceId)
                }
            } finally {
                pending.finish()
            }
        }
    }
}

private fun shortcutStatusLabel(
    context: Context,
    status: ShortcutStatus,
): String =
    when (status) {
        ShortcutStatus.Approval -> context.getString(R.string.widget_agent_status_approval)
        ShortcutStatus.Working -> context.getString(R.string.widget_agent_status_working)
        ShortcutStatus.Thinking -> context.getString(R.string.widget_agent_status_thinking)
        ShortcutStatus.Open -> context.getString(R.string.widget_agent_status_open)
        ShortcutStatus.Ready -> context.getString(R.string.widget_agent_status_ready)
        ShortcutStatus.Stopped -> context.getString(R.string.widget_agent_status_stopped)
        ShortcutStatus.Setup -> context.getString(R.string.widget_agent_status_setup)
    }

@Composable
private fun AgentShortcutContent(
    snapshot: AgentWidgetSnapshot,
    configured: String?,
) {
    val context = LocalContext.current
    val tier = shortcutTierFor(LocalSize.current)
    val installedIds = snapshot.installedAgents.map { it.bin }
    val resolved = resolveShortcutTarget(configured, installedIds)

    val visual =
        when (resolved) {
            WidgetActions.TERMINAL ->
                ShortcutVisual(
                    iconRes = R.drawable.ic_widget_terminal,
                    label = context.getString(R.string.widget_terminal_button),
                    tint = true,
                    targetBin = null,
                    intent = WidgetLaunchActivity.intent(context, WidgetActions.TERMINAL),
                )
            WidgetActions.VOICE ->
                ShortcutVisual(
                    iconRes = R.drawable.ic_widget_voice,
                    label = context.getString(R.string.widget_voice_button),
                    tint = true,
                    targetBin = null,
                    intent = WidgetLaunchActivity.intent(context, WidgetActions.VOICE),
                )
            else -> {
                val item =
                    snapshot.installedAgents.firstOrNull { it.bin == resolved }
                        ?: snapshot.installedAgents.firstOrNull { it.isDefault }
                        ?: snapshot.installedAgents.firstOrNull()
                val bin = item?.bin ?: configured?.takeIf { it != SHORTCUT_DEFAULT }
                val fallbackName = bin?.let { b -> AGENTS.firstOrNull { it.bin == b }?.name } ?: context.getString(R.string.app_name)
                val icon = bin?.let(::agentIconRes) ?: R.drawable.ic_widget_terminal
                ShortcutVisual(
                    iconRes = icon,
                    label = item?.name ?: fallbackName,
                    tint = bin == null || agentIconRes(bin) == null,
                    targetBin = bin,
                    intent =
                        if (bin != null) {
                            WidgetLaunchActivity.intent(context, WidgetActions.AGENT, bin)
                        } else {
                            WidgetLaunchActivity.intent(context, WidgetActions.HUB)
                        },
                )
            }
        }

    val status = resolveShortcutStatus(resolved, visual.targetBin, snapshot)
    val urgent = status == ShortcutStatus.Approval
    val active = status in setOf(ShortcutStatus.Approval, ShortcutStatus.Working, ShortcutStatus.Thinking, ShortcutStatus.Open)
    val bg =
        when {
            urgent -> GlanceTheme.colors.errorContainer
            active -> GlanceTheme.colors.primaryContainer
            else -> GlanceTheme.colors.widgetBackground
        }
    val fg =
        when {
            urgent -> GlanceTheme.colors.onErrorContainer
            active -> GlanceTheme.colors.onPrimaryContainer
            else -> GlanceTheme.colors.onSurface
        }
    val badgeBg =
        when {
            urgent -> GlanceTheme.colors.error
            active -> GlanceTheme.colors.surface
            else -> GlanceTheme.colors.surfaceVariant
        }
    val dotColor =
        when {
            urgent -> GlanceTheme.colors.error
            active -> GlanceTheme.colors.primary
            status == ShortcutStatus.Ready -> GlanceTheme.colors.tertiary
            else -> GlanceTheme.colors.outline
        }

    Box(
        modifier =
            GlanceModifier
                .fillMaxSize()
                .cornerRadius(24.dp)
                .background(bg)
                .clickable(actionStartActivity(visual.intent))
                .padding(horizontal = if (tier == ShortcutLayoutTier.WideCard) 12.dp else 8.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        when (tier) {
            ShortcutLayoutTier.WideCard -> {
                Row(
                    modifier = GlanceModifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = GlanceModifier.size(40.dp).cornerRadius(14.dp).background(badgeBg),
                        contentAlignment = Alignment.Center,
                    ) {
                        Image(
                            provider = ImageProvider(visual.iconRes),
                            contentDescription = visual.label,
                            modifier = GlanceModifier.size(24.dp),
                            colorFilter = if (visual.tint) ColorFilter.tint(fg) else null,
                        )
                    }
                    Spacer(GlanceModifier.width(10.dp))
                    Column(modifier = GlanceModifier.defaultWeight()) {
                        Text(
                            text = visual.label,
                            style =
                                TextStyle(
                                    color = fg,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                ),
                            maxLines = 1,
                        )
                        Spacer(GlanceModifier.height(2.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = GlanceModifier.size(6.dp).cornerRadius(3.dp).background(dotColor),
                            ) {}
                            Spacer(GlanceModifier.width(5.dp))
                            Text(
                                text = shortcutStatusLabel(context, status),
                                style =
                                    TextStyle(
                                        color = if (urgent) GlanceTheme.colors.error else GlanceTheme.colors.onSurfaceVariant,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium,
                                    ),
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
            ShortcutLayoutTier.Tile -> {
                Box(
                    modifier = GlanceModifier.fillMaxSize(),
                    contentAlignment = Alignment.TopEnd,
                ) {
                    Box(
                        modifier = GlanceModifier.size(7.dp).cornerRadius(4.dp).background(dotColor),
                    ) {}
                }
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = GlanceModifier.size(38.dp).cornerRadius(13.dp).background(badgeBg),
                        contentAlignment = Alignment.Center,
                    ) {
                        Image(
                            provider = ImageProvider(visual.iconRes),
                            contentDescription = visual.label,
                            modifier = GlanceModifier.size(24.dp),
                            colorFilter = if (visual.tint) ColorFilter.tint(fg) else null,
                        )
                    }
                    Spacer(GlanceModifier.height(5.dp))
                    Text(
                        text = visual.label,
                        style =
                            TextStyle(
                                color = fg,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                textAlign = TextAlign.Center,
                            ),
                        maxLines = 1,
                    )
                }
            }
            ShortcutLayoutTier.IconOnly -> {
                Box(
                    modifier = GlanceModifier.size(36.dp).cornerRadius(12.dp).background(badgeBg),
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        provider = ImageProvider(visual.iconRes),
                        contentDescription = visual.label,
                        modifier = GlanceModifier.size(22.dp),
                        colorFilter = if (visual.tint) ColorFilter.tint(fg) else null,
                    )
                }
            }
        }
    }
}

private data class ShortcutVisual(
    val iconRes: Int,
    val label: String,
    val tint: Boolean,
    val targetBin: String?,
    val intent: android.content.Intent,
)
