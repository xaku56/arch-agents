package dev.archagents

import android.app.Application
import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import dev.archagents.system.AppLanguage

class App : Application() {
    private val runtimeLazy = lazy { Runtime(this) }
    val runtime by runtimeLazy

    fun isRuntimeReady(): Boolean = runtimeLazy.isInitialized()

    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(base)
        AppLanguage.load(this, base)
    }

    override fun getResources(): Resources = AppLanguage.resources(baseContext, super.getResources())

    override fun onConfigurationChanged(newConfig: Configuration) {
        // Android has set the default Locale back to the phone's.
        AppLanguage.applyDefault()
        super.onConfigurationChanged(newConfig)
    }
}
