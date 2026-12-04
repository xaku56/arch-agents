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
import androidx.glance.text.TextStyle
import dev.archagents.R
import dev.archagents.WidgetLaunchActivity
import dev.archagents.linux.AGENTS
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

fun monogramFor(label: String): String =
    label.trim().firstOrNull { it.isLetterOrDigit() }?.uppercase() ?: "A"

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
    views.setTextViewText(R.id.widget_preview_shortcut_monogram, monogramFor(label))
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
        val SMALL_TILE = DpSize(56.dp, 56.dp)
        val REGULAR_TILE = DpSize(76.dp, 76.dp)
        val WIDE_CARD = DpSize(160.dp, 76.dp)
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
        ShortcutStatus.Approval -> context.getString(R.string.widget_status_approval)
        ShortcutStatus.Working,
        ShortcutStatus.Thinking,
        ShortcutStatus.Open,
        -> context.getString(R.string.widget_status_working)
        ShortcutStatus.Ready,
        ShortcutStatus.Stopped,
        ShortcutStatus.Setup,
        -> context.getString(R.string.widget_status_inactive)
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
                    label = context.getString(R.string.widget_terminal_button),
                    targetBin = null,
                    intent = WidgetLaunchActivity.intent(context, WidgetActions.TERMINAL),
                )
            WidgetActions.VOICE ->
                ShortcutVisual(
                    label = context.getString(R.string.widget_voice_button),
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
                ShortcutVisual(
                    label = item?.name ?: fallbackName,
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
    val tone =
        when (status) {
            ShortcutStatus.Approval -> WidgetStatusTone.Approval
            ShortcutStatus.Working, ShortcutStatus.Thinking, ShortcutStatus.Open -> WidgetStatusTone.Working
            ShortcutStatus.Ready, ShortcutStatus.Stopped, ShortcutStatus.Setup -> WidgetStatusTone.Inactive
        }
    val active = tone != WidgetStatusTone.Inactive
    val cardBg = if (active) WidgetColors.cardActive else WidgetColors.cardInactive
    val monogramBg = if (active) WidgetColors.monogramBgActive else WidgetColors.monogramBgInactive
    val monogramFg = if (active) WidgetColors.monogramTextActive else WidgetColors.monogramTextInactive
    val dotRes =
        when (tone) {
            WidgetStatusTone.Working -> R.drawable.ic_widget_dot_working
            WidgetStatusTone.Approval -> R.drawable.ic_widget_dot_approval
            WidgetStatusTone.Inactive -> R.drawable.ic_widget_dot_inactive
        }
    val statusColor =
        when (tone) {
            WidgetStatusTone.Working -> WidgetColors.working
            WidgetStatusTone.Approval -> WidgetColors.approval
            WidgetStatusTone.Inactive -> WidgetColors.inactive
        }
    val letter = monogramFor(visual.label)

    when (tier) {
        ShortcutLayoutTier.WideCard ->
            Row(
                modifier =
                    GlanceModifier
                        .fillMaxSize()
                        .cornerRadius(21.dp)
                        .background(cardBg)
                        .clickable(actionStartActivity(visual.intent))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = GlanceModifier.size(46.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier =
                            GlanceModifier
                                .size(42.dp)
                                .cornerRadius(14.dp)
                                .background(monogramBg),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = letter,
                            style =
                                TextStyle(
                                    color = monogramFg,
                                    fontSize = 19.sp,
                                    fontWeight = FontWeight.Bold,
                                ),
                            maxLines = 1,
                        )
                    }
                    Box(
                        modifier = GlanceModifier.fillMaxSize(),
                        contentAlignment = Alignment.TopEnd,
                    ) {
                        Image(
                            provider = ImageProvider(dotRes),
                            contentDescription = null,
                            modifier = GlanceModifier.size(13.dp),
                        )
                    }
                }
                Spacer(GlanceModifier.width(10.dp))
                Column(modifier = GlanceModifier.defaultWeight()) {
                    Text(
                        text = visual.label,
                        style =
                            TextStyle(
                                color = WidgetColors.title,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                        maxLines = 1,
                    )
                    Spacer(GlanceModifier.height(3.dp))
                    Text(
                        text = shortcutStatusLabel(context, status),
                        style =
                            TextStyle(
                                color = statusColor,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                            ),
                        maxLines = 1,
                    )
                }
            }
        ShortcutLayoutTier.Tile, ShortcutLayoutTier.IconOnly -> {
            val badgeSize = if (tier == ShortcutLayoutTier.Tile) 54.dp else 44.dp
            val badgeRadius = if (tier == ShortcutLayoutTier.Tile) 19.dp else 15.dp
            val letterSize = if (tier == ShortcutLayoutTier.Tile) 23.sp else 19.sp
            Box(
                modifier =
                    GlanceModifier
                        .fillMaxSize()
                        .cornerRadius(21.dp)
                        .background(cardBg)
                        .clickable(actionStartActivity(visual.intent)),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier =
                        GlanceModifier
                            .size(badgeSize)
                            .cornerRadius(badgeRadius)
                            .background(monogramBg),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = letter,
                        style =
                            TextStyle(
                                color = monogramFg,
                                fontSize = letterSize,
                                fontWeight = FontWeight.Bold,
                            ),
                        maxLines = 1,
                    )
                }
                Box(
                    modifier = GlanceModifier.fillMaxSize().padding(top = 8.dp, end = 8.dp),
                    contentAlignment = Alignment.TopEnd,
                ) {
                    Image(
                        provider = ImageProvider(dotRes),
                        contentDescription = null,
                        modifier = GlanceModifier.size(13.dp),
                    )
                }
            }
        }
    }
}

private data class ShortcutVisual(
    val label: String,
    val targetBin: String?,
    val intent: android.content.Intent,
)
