package dev.archagents.ui.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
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
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import dev.archagents.R
import dev.archagents.WidgetLaunchActivity
import dev.archagents.linux.AGENTS
import dev.archagents.ui.app.agentIconRes
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

fun resolveShortcutTarget(
    configuredId: String?,
    installedIds: List<String>,
): String {
    if (configuredId == WidgetActions.TERMINAL || configuredId == WidgetActions.VOICE) return configuredId
    if (configuredId != null && configuredId in installedIds) return configuredId
    return SHORTCUT_DEFAULT
}

const val SHORTCUT_DEFAULT = "default"
private const val ACTION_PIN_CALLBACK = "dev.archagents.widget.PIN_CALLBACK"
private const val EXTRA_PIN_TARGET = "pin_target"

fun canPinAgentWidget(context: Context): Boolean =
    Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
        AppWidgetManager.getInstance(context).isRequestPinAppWidgetSupported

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
    return manager.requestPinAppWidget(provider, null, callback)
}

class AgentShortcutWidget : GlanceAppWidget() {
    override val stateDefinition = PreferencesGlanceStateDefinition

    override val sizeMode: SizeMode =
        SizeMode.Responsive(setOf(SMALL_TILE, REGULAR_TILE))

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

@Composable
private fun AgentShortcutContent(
    snapshot: AgentWidgetSnapshot,
    configured: String?,
) {
    val context = LocalContext.current
    val size = LocalSize.current
    val showLabel = size.height >= 72.dp
    val installedIds = snapshot.installedAgents.map { it.bin }
    val resolved = resolveShortcutTarget(configured, installedIds)

    val (iconRes, label, tintIcon, active, intent) =
        when (resolved) {
            WidgetActions.TERMINAL ->
                ShortcutVisual(
                    iconRes = R.drawable.ic_widget_terminal,
                    label = context.getString(R.string.widget_terminal_button),
                    tint = true,
                    active = snapshot.hasOpenTerminal,
                    intent = WidgetLaunchActivity.intent(context, WidgetActions.TERMINAL),
                )
            WidgetActions.VOICE ->
                ShortcutVisual(
                    iconRes = R.drawable.ic_widget_voice,
                    label = context.getString(R.string.widget_voice_button),
                    tint = true,
                    active = snapshot.voiceAgentBin != null && snapshot.voicePhase != dev.archagents.voice.VoiceSession.Phase.Off,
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
                    active = item?.active == true,
                    intent =
                        if (bin != null) {
                            WidgetLaunchActivity.intent(context, WidgetActions.AGENT, bin)
                        } else {
                            WidgetLaunchActivity.intent(context, WidgetActions.HUB)
                        },
                )
            }
        }

    val bg = if (active) GlanceTheme.colors.primaryContainer else GlanceTheme.colors.widgetBackground
    val fg = if (active) GlanceTheme.colors.onPrimaryContainer else GlanceTheme.colors.onSurface

    Box(
        modifier =
            GlanceModifier
                .fillMaxSize()
                .cornerRadius(22.dp)
                .background(bg)
                .clickable(actionStartActivity(intent))
                .padding(8.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (active) {
            Box(
                modifier = GlanceModifier.fillMaxSize(),
                contentAlignment = Alignment.TopEnd,
            ) {
                Box(
                    modifier =
                        GlanceModifier
                            .size(8.dp)
                            .cornerRadius(4.dp)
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
                contentDescription = label,
                modifier = GlanceModifier.size(if (showLabel) 28.dp else 26.dp),
                colorFilter = if (tintIcon) ColorFilter.tint(fg) else null,
            )
            if (showLabel) {
                Spacer(GlanceModifier.height(4.dp))
                Text(
                    text = label,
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
    }
}

private data class ShortcutVisual(
    val iconRes: Int,
    val label: String,
    val tint: Boolean,
    val active: Boolean,
    val intent: android.content.Intent,
)
