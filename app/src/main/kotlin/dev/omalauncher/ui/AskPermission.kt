package dev.omalauncher.ui

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.core.content.edit
import dev.omalauncher.R
import dev.omalauncher.Runtime

/** Made with its activity: Android needs a launcher registered before the activity starts. */
class AskPermission(
    activity: ComponentActivity,
    private val permission: String,
    orSettings: Boolean = false,
) {
    private var then: ((Boolean) -> Unit)? = null
    private val refusals = Refusals(activity, permission) { if (orSettings) appDetails(activity) else null }

    private val launcher =
        activity.registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            val then = then
            this.then = null
            then?.invoke(granted)
            refusals.answered(granted)
        }

    fun ask(then: (Boolean) -> Unit) {
        this.then = then
        refusals.asking()
        launcher.launch(permission)
    }
}

@Composable
fun rememberAskPermission(
    permission: String,
    settings: Intent? = null,
    then: (Boolean) -> Unit = {},
): () -> Unit {
    val activity = LocalActivity.current ?: return {}
    val refusals = remember(permission) { Refusals(activity, permission) { settings ?: appDetails(activity) } }
    val answered by rememberUpdatedState(then)
    val launcher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            answered(granted)
            refusals.answered(granted)
        }
    return {
        refusals.asking()
        launcher.launch(permission)
    }
}

fun appDetails(context: Context): Intent =
    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

private class Refusals(
    private val activity: Activity,
    private val permission: String,
    /** Made only when needed: the activity has no package name yet when this is made. */
    private val settings: () -> Intent?,
) {
    /** Whether Android would explain itself as it asked: true after one refusal, false again after the second. */
    private var refusedOnce = false

    /**
     * Whether it was ever refused: Android says false for "explain" both before the first ask and once it won't ask
     * any more, and a dialog backed out of says no without a refusal.
     */
    private val refused get() = activity.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun asking() {
        refusedOnce = activity.shouldShowRequestPermissionRationale(permission)
    }

    fun answered(granted: Boolean) {
        val explain = activity.shouldShowRequestPermissionRationale(permission)
        val noDialog = !granted && !refusedOnce && !explain && !refused.getBoolean(permission, false)
        if (noDialog && RestrictedSettings.blocks(permission, Build.VERSION.SDK_INT, RestrictedSettings.source(activity))) {
            runCatching { activity.startActivity(appDetails(activity)) }
            Toast.makeText(activity, activity.getString(R.string.permissions_restricted_settings), Toast.LENGTH_LONG).show()
            return
        }
        if (!granted && explain) refused.edit { putBoolean(permission, true) }
        // After two refusals Android stops showing the dialog and answers no at once. False before and after, once
        // refused: no dialog came, whereas a second refusal just now was true before, and the user has said no.
        if (!granted && !refusedOnce && !explain && refused.getBoolean(permission, false)) {
            settings()?.let { runCatching { activity.startActivity(it) } }
        }
    }

    private companion object {
        const val PREFS = "permissions_refused"
    }
}

internal object RestrictedSettings {
    private val CONFIRMED = setOf(Manifest.permission.READ_SMS, Manifest.permission.SEND_SMS, Manifest.permission.RECEIVE_SMS)

    @SuppressLint("InlinedApi")
    private val SIDELOADED = setOf(PackageInstaller.PACKAGE_SOURCE_LOCAL_FILE, PackageInstaller.PACKAGE_SOURCE_DOWNLOADED_FILE)

    fun blocks(
        permission: String,
        sdk: Int,
        source: Int?,
    ): Boolean = permission in CONFIRMED && sdk >= Build.VERSION_CODES.VANILLA_ICE_CREAM && source in SIDELOADED

    fun source(context: Context): Int? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runCatching { context.packageManager.getInstallSourceInfo(context.packageName).packageSource }.getOrNull()
        } else {
            null
        }
}

class WidgetAsks(
    activity: ComponentActivity,
) {
    private val place = AskPermission(activity, Manifest.permission.ACCESS_COARSE_LOCATION, orSettings = true)
    private val calendar = AskPermission(activity, Manifest.permission.READ_CALENDAR, orSettings = true)

    // Asked for only from Android 12 on: before it, an install-time permission covers AirPods, which then never ask.
    @SuppressLint("InlinedApi")
    private val bluetooth = AskPermission(activity, Manifest.permission.BLUETOOTH_CONNECT, orSettings = true)

    fun resumed(runtime: Runtime) {
        runtime.location.ask = place::ask
        runtime.location.recheck()
        runtime.calendar.ask = calendar::ask
        runtime.calendar.recheck()
        runtime.airpods.ask = bluetooth::ask
        runtime.airpods.recheck()
    }

    fun paused(runtime: Runtime) {
        runtime.location.ask = null
        runtime.calendar.ask = null
        runtime.airpods.ask = null
    }
}
