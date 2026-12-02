package dev.omalauncher.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.draw.clip
import dev.omalauncher.ui.TonalAction
import androidx.compose.runtime.Composable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.platform.LocalDensity
import java.util.Locale
import androidx.compose.runtime.produceState
import androidx.compose.foundation.layout.Column
import androidx.compose.ui.unit.sp
import dev.omalauncher.net.Announcements
import dev.omalauncher.ui.frame
import java.time.Duration
import java.time.Instant
import kotlinx.coroutines.delay
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.Alignment
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import dev.omalauncher.R
import dev.omalauncher.Runtime
import dev.omalauncher.system.openUrl
import dev.omalauncher.ui.BracketAction
import dev.omalauncher.ui.DialogFrame
import dev.omalauncher.ui.Mono
import dev.omalauncher.ui.Palette
import dev.omalauncher.ui.TextSize

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AnnouncementDialog(runtime: Runtime) {
    val news = runtime.announcements
    val message = news.current ?: return
    val context = LocalContext.current
    var off by remember(message.id) { mutableStateOf(false) }
    fun close() = if (off) news.turnOff() else news.dismiss(message)
    DialogFrame(::close) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(message.title, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.headlineSmall)
                message.countdown?.let { CountdownBlock(it) }
                if (message.body.isNotEmpty()) Text(message.body, color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.bodyLarge)
                if (message.buttons.isNotEmpty()) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        for (b in message.buttons) {
                            TonalAction(b.label) {
                                close()
                                context.openUrl(b.url)
                            }
                        }
                    }
                }
            }
            Row(
                Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .toggleable(off, role = Role.Checkbox) { off = it }
                    .padding(end = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Checkbox(checked = off, onCheckedChange = null)
                Text(
                    stringResource(R.string.home_news_off),
                    color = if (off) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TonalAction(stringResource(R.string.home_news_close), onClick = ::close)
            }
        }
    }
}

@Composable
private fun CountdownBlock(countdown: Announcements.Countdown) {
    val left by produceState(Duration.between(Instant.now(), countdown.to), countdown) {
        while (true) {
            value = Duration.between(Instant.now(), countdown.to)
            delay(1000 - System.currentTimeMillis() % 1000)
        }
    }
    val s = left.seconds.coerceAtLeast(0)
    val fontScale = LocalDensity.current.fontScale
    val digits = 32.sp * (minOf(fontScale, 1.3f) / fontScale)
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            .padding(vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (countdown.label.isNotEmpty()) Text(countdown.label, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelLarge)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            for ((n, unit) in listOf(
                s / 86400 to R.string.home_news_days,
                s / 3600 % 24 to R.string.home_news_hours,
                s / 60 % 60 to R.string.home_news_minutes,
                s % 60 to R.string.home_news_seconds,
            )) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(String.format(Locale.ROOT, "%02d", n), color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.headlineMedium.copy(fontSize = digits))
                    Text(stringResource(unit), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}
