package dev.omalauncher

import android.annotation.SuppressLint
import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.lifecycleScope
import dev.omalauncher.system.AppLanguage
import dev.omalauncher.ui.ImagePicker
import dev.omalauncher.ui.KeyIndicated
import dev.omalauncher.ui.LauncherDirection
import dev.omalauncher.ui.LauncherMaterialTheme
import dev.omalauncher.ui.Palette
import dev.omalauncher.ui.SystemBarsEffect
import dev.omalauncher.ui.app.AppHubRoot
import dev.omalauncher.ui.applySystemBars
import dev.omalauncher.ui.keyPressed
import dev.omalauncher.ui.keysStartAgain
import dev.omalauncher.ui.movesFocus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    private val runtime get() = (application as App).runtime
    private val imagePicker = ImagePicker(this) { runtime }
    private var deepLink by mutableStateOf<HubDeepLink?>(null)

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(newBase)
        AppLanguage.applyTo(this)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // While a backup or device transfer runs, Android gives the process a plain Application, and Home starts this activity in it anyway.
        if (application !is App) {
            finish()
            return
        }
        applySystemBars(this, Palette.isLight)
        runtime.start()
        applyDeepLink(intent)
        setContent {
            LauncherMaterialTheme {
                KeyIndicated {
                    LauncherDirection {
                        AppHubRoot(runtime, deepLink = deepLink, onConsumeDeepLink = { deepLink = null })
                    }
                }
                SystemBarsEffect(this@MainActivity)
            }
        }
        handleDebugExec(intent)
    }

    private fun applyDeepLink(intent: Intent) {
        val tab = intent.getStringExtra(EXTRA_TAB) ?: return
        deepLink =
            HubDeepLink(
                tab = tab,
                section = intent.getStringExtra(EXTRA_SECTION),
                subpage = intent.getStringExtra(EXTRA_SUBPAGE),
            )
    }

    /** Debug builds: `--es exec foot`, or `--es theme kanagawa` (scripts/collage-captures.sh). */
    private fun handleDebugExec(intent: Intent) {
        if (!BuildConfig.DEBUG) return
        intent.getStringExtra("exec")?.let(runtime::launchApp)
        intent.getStringExtra("theme")?.let { name ->
            lifecycleScope.launch {
                snapshotFlow { runtime.themes.loaded }.first { it }
                runtime.themes.themes.firstOrNull { it.name == name }?.let { runtime.themes.apply(it) }
                    ?: Log.w("debug", "no theme $name")
            }
        }
    }

    override fun onResume() {
        super.onResume()
        runtime.wm.focus(null)
        runtime.keyboard.imagePicker = imagePicker
        removeStaleWindowTasks()
    }

    /** Android's task list goes through the system for each task, a few ms each. */
    private fun removeStaleWindowTasks() {
        lifecycleScope.launch {
            val windows =
                withContext(Dispatchers.IO) {
                    getSystemService(ActivityManager::class.java).appTasks.mapNotNull { task ->
                        val data = runCatching { task.taskInfo?.baseIntent?.data }.getOrNull() ?: return@mapNotNull null
                        if (data.scheme == "omarchy" && data.host == "window") task to data.lastPathSegment else null
                    }
                }
            val stale = windows.filter { (_, handle) -> runtime.wm.windowByHandle(handle) == null }.map { it.first }
            // Android throws on finishing a task that's already gone.
            if (stale.isNotEmpty()) withContext(Dispatchers.IO) { stale.forEach { runCatching { it.finishAndRemoveTask() } } }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        applyDeepLink(intent)
        handleDebugExec(intent)
    }

    // Lint flags super.dispatchKeyEvent: ComponentActivity marks its override @RestrictTo, but Activity's is public API.
    @SuppressLint("RestrictedApi")
    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.action == KeyEvent.ACTION_DOWN) keyPressed(window.decorView)
        if (movesFocus(event.keyCode) && event.action == KeyEvent.ACTION_DOWN) {
            if (keysStartAgain(window.decorView)) return true
        }
        return super.dispatchKeyEvent(event) || escapeAsBack(event)
    }

    override fun onStart() {
        super.onStart()
        runtime.screenStarted()
    }

    override fun onPause() {
        super.onPause()
        runtime.keyboard.releaseHeld()
        if (runtime.keyboard.imagePicker === imagePicker) runtime.keyboard.imagePicker = null
    }

    override fun onStop() {
        super.onStop()
        runtime.screenStopped()
    }

    companion object {
        const val EXTRA_TAB = "tab"
        const val EXTRA_SECTION = "section"
        const val EXTRA_SUBPAGE = "subpage"

        fun launchIntent(
            context: Context,
            tab: String? = null,
            section: String? = null,
            subpage: String? = null,
        ): Intent =
            Intent(context, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                tab?.let { putExtra(EXTRA_TAB, it) }
                section?.let { putExtra(EXTRA_SECTION, it) }
                subpage?.let { putExtra(EXTRA_SUBPAGE, it) }
            }
    }
}

data class HubDeepLink(
    val tab: String,
    val section: String? = null,
    val subpage: String? = null,
)
