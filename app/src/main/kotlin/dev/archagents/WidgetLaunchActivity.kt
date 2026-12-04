package dev.archagents

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.lifecycle.lifecycleScope
import dev.archagents.system.AppLanguage
import dev.archagents.ui.widget.WidgetActions
import kotlinx.coroutines.launch

class WidgetLaunchActivity : ComponentActivity() {
    private val runtime get() = (application as App).runtime

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(newBase)
        AppLanguage.applyTo(this)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (application !is App) {
            finish()
            return
        }
        val action = intent.getStringExtra(EXTRA_ACTION) ?: WidgetActions.HUB
        val agentBin = intent.getStringExtra(EXTRA_AGENT_BIN)
        if (action == WidgetActions.HUB) {
            startActivity(MainActivity.launchIntent(this))
            finish()
            return
        }
        if (action == WidgetActions.AGENTS) {
            runtime.openAgents()
            finish()
            return
        }
        if (!runtime.bootstrap.wanted) {
            runtime.openLinuxSetup()
            finish()
            return
        }
        if (action == WidgetActions.AGENT && agentBin != null && runtime.focusOpenAgent(agentBin)) {
            finish()
            return
        }
        if (action == WidgetActions.TERMINAL && runtime.focusOpenTerminal()) {
            finish()
            return
        }
        lifecycleScope.launch {
            val ready = runtime.ensureLinuxRunning()
            if (!ready) {
                runtime.openLinuxSetup()
                finish()
                return@launch
            }
            when (action) {
                WidgetActions.VOICE -> runtime.openVoice()
                WidgetActions.TERMINAL -> {
                    if (!runtime.focusOpenTerminal()) {
                        runtime.terminal(null, getString(R.string.activity_terminal))
                    }
                }
                WidgetActions.AGENT -> {
                    val target =
                        agentBin?.let { bin -> runtime.agents.installed.firstOrNull { it.bin == bin } }
                            ?: runtime.agents.default
                            ?: runtime.agents.installed.firstOrNull()
                    if (target != null) {
                        if (!runtime.focusOpenAgent(target.bin)) {
                            runtime.terminal(target.command, target.name, target)
                        }
                    } else {
                        runtime.openAgents()
                    }
                }
                else -> startActivity(MainActivity.launchIntent(this@WidgetLaunchActivity))
            }
            finish()
        }
    }

    companion object {
        const val EXTRA_ACTION = "widget_action"
        const val EXTRA_AGENT_BIN = "widget_agent_bin"

        fun intent(
            context: Context,
            action: String,
            agentBin: String? = null,
        ): Intent =
            Intent(context, WidgetLaunchActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION)
                data = Uri.parse("archagents://widget/$action/${agentBin.orEmpty()}")
                putExtra(EXTRA_ACTION, action)
                agentBin?.let { putExtra(EXTRA_AGENT_BIN, it) }
            }
    }
}
