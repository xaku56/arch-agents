package dev.omalauncher

import android.content.Intent
import android.os.Bundle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import dev.omalauncher.ui.voice.VoiceScreen

class VoiceActivity : InstantActivity() {
    private var opens by mutableIntStateOf(0)

    private var shown by mutableStateOf(false)

    override fun create(savedInstanceState: Bundle?) {
        if (!runtime.bootstrap.wanted) {
            finishAndRemoveTask()
            return
        }
        if (runtime.linuxStopped) {
            runtime.openLinuxSetup()
            finishAndRemoveTask()
            return
        }
        // Android can bring this back in a new process before home, which starts the rest.
        runtime.start()
        opens = 1
        runtime.voice.openedAnew(null)
        setInstantContent {
            VoiceScreen(runtime, opens = opens, shown = shown, onExit = ::backInstantly)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        opens++
        runtime.voice.openedAnew(null)
    }

    override fun onStart() {
        super.onStart()
        if (isFinishing || shown) return
        shown = true
        runtime.voice.opened()
    }

    override fun onStop() {
        if (shown) {
            shown = false
            runtime.voice.closed()
        }
        super.onStop()
    }
}
