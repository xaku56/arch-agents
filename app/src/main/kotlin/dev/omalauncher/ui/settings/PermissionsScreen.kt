package dev.omalauncher.ui.settings

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationManager
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.annotation.StringRes
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.foundation.layout.Row
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import dev.omalauncher.net.LocalNetwork
import dev.omalauncher.R
import dev.omalauncher.Runtime
import dev.omalauncher.system.declares
import dev.omalauncher.system.hasPermission
import dev.omalauncher.ui.GroupedCard
import dev.omalauncher.ui.OverlayPanel
import dev.omalauncher.ui.ReadingWidth
import dev.omalauncher.ui.appDetails
import dev.omalauncher.ui.card
import dev.omalauncher.ui.rememberAskPermission
import dev.omalauncher.widgets.runtime.VoipCalls

private class Permission(
    @StringRes val title: Int,
    val uses: String,
    val granted: Boolean,
    val turnOn: () -> Unit,
    val turnOff: () -> Unit,
)

/** Android keeps the switches: an app can't give a permission back itself, so turning one off opens its page. */
@Composable
fun PermissionsScreen(
    runtime: Runtime,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    var tick by remember { mutableIntStateOf(0) }
    val changed = {
        tick++
        runtime.location.recheck()
        runtime.calendar.recheck()
        runtime.widgets.calls.recheck()
        runtime.widgets.sms.recheck()
        runtime.widgets.airpods.recheck()
        runtime.widgets.volume.recheck()
    }
    LifecycleResumeEffect(Unit) {
        changed()
        onPauseOrDispose {}
    }
    val answered = { _: Boolean -> changed() }
    val appDetails: () -> Unit = { runCatching { context.startActivity(appDetails(context)) } }
    val notificationSettings =
        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
            .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    val askMic = rememberAskPermission(Manifest.permission.RECORD_AUDIO, then = answered)
    val askLocation = rememberAskPermission(Manifest.permission.ACCESS_COARSE_LOCATION, then = answered)
    val askCalendar = rememberAskPermission(Manifest.permission.READ_CALENDAR, then = answered)
    val askCallLog = rememberAskPermission(Manifest.permission.READ_CALL_LOG, then = answered)
    val askContacts = rememberAskPermission(Manifest.permission.READ_CONTACTS, then = answered)
    val askCalling = rememberAskPermission(Manifest.permission.CALL_PHONE, then = answered)
    val askSms = rememberAskPermission(Manifest.permission.READ_SMS, then = answered)

    @SuppressLint("InlinedApi")
    val askBluetooth = rememberAskPermission(Manifest.permission.BLUETOOTH_CONNECT, then = answered)

    @SuppressLint("InlinedApi")
    val askNotifications = rememberAskPermission(Manifest.permission.POST_NOTIFICATIONS, notificationSettings, answered)
    val askLocalNetwork = rememberAskPermission(LocalNetwork.PERMISSION, then = answered)

    OverlayPanel(stringResource(R.string.permissions_title), onDismiss, contentWidth = ReadingWidth) {
        tick
        val sdk = Build.VERSION.SDK_INT
        val notifications = context.getSystemService(NotificationManager::class.java)
        val rows =
            listOfNotNull(
                Permission(
                    R.string.permissions_mic,
                    stringResource(R.string.permissions_mic_uses),
                    context.hasPermission(Manifest.permission.RECORD_AUDIO),
                    askMic,
                    appDetails,
                ),
                if (context.declares(Manifest.permission.ACCESS_COARSE_LOCATION)) {
                    Permission(
                        R.string.permissions_location,
                        stringResource(R.string.permissions_location_uses),
                        context.hasPermission(Manifest.permission.ACCESS_COARSE_LOCATION),
                        askLocation,
                        appDetails,
                    )
                } else {
                    null
                },
                if (context.declares(Manifest.permission.READ_CALENDAR)) {
                    Permission(
                        R.string.permissions_calendar,
                        stringResource(R.string.permissions_calendar_uses),
                        context.hasPermission(Manifest.permission.READ_CALENDAR),
                        askCalendar,
                        appDetails,
                    )
                } else {
                    null
                },
                if (context.declares(Manifest.permission.READ_CALL_LOG)) {
                    Permission(
                        R.string.permissions_call_log,
                        stringResource(R.string.permissions_call_log_uses),
                        context.hasPermission(Manifest.permission.READ_CALL_LOG),
                        askCallLog,
                        appDetails,
                    )
                } else {
                    null
                },
                if (context.declares(Manifest.permission.READ_SMS)) {
                    Permission(
                        R.string.permissions_sms,
                        stringResource(R.string.permissions_sms_uses),
                        context.hasPermission(Manifest.permission.READ_SMS),
                        askSms,
                        appDetails,
                    )
                } else {
                    null
                },
                if (context.declares(Manifest.permission.READ_CONTACTS)) {
                    Permission(
                        R.string.permissions_contacts,
                        stringResource(R.string.permissions_contacts_uses),
                        context.hasPermission(Manifest.permission.READ_CONTACTS),
                        askContacts,
                        appDetails,
                    )
                } else {
                    null
                },
                if (context.declares(Manifest.permission.CALL_PHONE)) {
                    Permission(
                        R.string.permissions_phone,
                        stringResource(R.string.permissions_phone_uses),
                        context.hasPermission(Manifest.permission.CALL_PHONE),
                        askCalling,
                        appDetails,
                    )
                } else {
                    null
                },
                if (VoipCalls.asked(context)) {
                    Permission(
                        R.string.permissions_kept_calls,
                        stringResource(R.string.permissions_kept_calls_uses),
                        VoipCalls.recording(context),
                        turnOn = {
                            VoipCalls.record(context)
                            changed()
                        },
                        turnOff = {
                            VoipCalls.stop(context)
                            changed()
                        },
                    )
                } else {
                    null
                },
                // Before Android 12, Bluetooth is an install-time permission without a switch.
                if (sdk >= Build.VERSION_CODES.S && context.declares(Manifest.permission.BLUETOOTH_CONNECT)) {
                    Permission(
                        R.string.permissions_bluetooth,
                        stringResource(R.string.permissions_bluetooth_uses),
                        context.hasPermission(Manifest.permission.BLUETOOTH_CONNECT),
                        askBluetooth,
                        appDetails,
                    )
                } else {
                    null
                },
                // Before Android 13 there's no dialog, only the launcher's notification page.
                Permission(
                    R.string.permissions_notifications,
                    stringResource(R.string.permissions_notifications_uses),
                    notifications.areNotificationsEnabled(),
                    turnOn = {
                        @SuppressLint("InlinedApi")
                        val ask = sdk >= Build.VERSION_CODES.TIRAMISU && !context.hasPermission(Manifest.permission.POST_NOTIFICATIONS)
                        if (ask) askNotifications() else runCatching { context.startActivity(notificationSettings) }
                    },
                    turnOff = { runCatching { context.startActivity(notificationSettings) } },
                ),
                if (sdk >= Build.VERSION_CODES.CINNAMON_BUN) {
                    Permission(
                        R.string.settings_local_network,
                        stringResource(R.string.settings_local_network_subtitle),
                        !LocalNetwork.missing(context),
                        askLocalNetwork,
                        appDetails,
                    )
                } else {
                    null
                },
            )
        Column(
            Modifier.verticalScroll(rememberScrollState()).animateContentSize(spring(stiffness = Spring.StiffnessMediumLow)),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (runtime.bootstrap.wanted) PhoneFoldersRow(runtime.phoneFolders)
            Text(stringResource(R.string.permissions_note), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                rows.forEachIndexed { index, row ->
                    PermissionRow(row, index, rows.size)
                }
            }
        }
    }
}

@Composable
private fun PermissionRow(
    row: Permission,
    index: Int,
    count: Int,
) {
    val on = row.granted
    val title = stringResource(row.title)
    val status = stringResource(if (on) R.string.permissions_on else R.string.permissions_off, row.uses)
    GroupedCard(index, count, onClick = { if (on) row.turnOff() else row.turnOn() }) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f).padding(end = 12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleMedium)
                Text(status, color = if (on) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            }
            Switch(checked = on, onCheckedChange = { checked -> if (checked) row.turnOn() else row.turnOff() })
        }
    }
}

@Composable
internal fun SwitchRow(
    title: String,
    status: String,
    on: Boolean,
    turnOn: () -> Unit,
    turnOff: () -> Unit,
) {
    Row(
        Modifier.card(onClick = { if (on) turnOff() else turnOn() }),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f).padding(end = 12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleMedium)
            Text(status, color = if (on) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        }
        Switch(checked = on, onCheckedChange = { checked -> if (checked) turnOn() else turnOff() })
    }
}
