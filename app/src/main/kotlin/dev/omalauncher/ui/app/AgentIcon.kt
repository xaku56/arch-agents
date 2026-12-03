package dev.omalauncher.ui.app

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.omalauncher.R
import dev.omalauncher.linux.Agent

@DrawableRes
internal fun agentIconRes(bin: String): Int? =
    when (bin) {
        "claude" -> R.drawable.agent_claude
        "opencode" -> R.drawable.agent_opencode
        "codex" -> R.drawable.agent_codex
        "grok" -> R.drawable.agent_grok
        "copilot" -> R.drawable.agent_copilot
        "crush" -> R.drawable.agent_crush
        "cursor-agent" -> R.drawable.agent_cursor_agent
        "agy" -> R.drawable.agent_agy
        "pi" -> R.drawable.agent_pi
        "hermes" -> R.drawable.agent_hermes
        "omp" -> R.drawable.agent_omp
        "ori" -> R.drawable.agent_ori
        "muse" -> R.drawable.agent_muse
        "kimi" -> R.drawable.agent_kimi
        "qwen" -> R.drawable.agent_qwen
        "mcode" -> R.drawable.agent_mcode
        "kiro-cli" -> R.drawable.agent_kiro_cli
        "kilo" -> R.drawable.agent_kilo
        "devin" -> R.drawable.agent_devin
        "amp" -> R.drawable.agent_amp
        "commandcode" -> R.drawable.agent_commandcode
        else -> null
    }

@Composable
internal fun AgentAvatar(
    agent: Agent,
    size: Dp = 40.dp,
    modifier: Modifier = Modifier,
) {
    val res = agentIconRes(agent.bin)
    val shape = RoundedCornerShape(size * 0.3f)
    Box(
        modifier
            .size(size)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest),
        contentAlignment = Alignment.Center,
    ) {
        if (res != null) {
            Image(
                painter = painterResource(res),
                contentDescription = null,
                modifier = Modifier.fillMaxSize().padding(size * 0.14f).clip(RoundedCornerShape(size * 0.2f)),
                contentScale = ContentScale.Fit,
            )
        } else {
            Text(
                agent.name.take(1).uppercase(),
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.titleMedium,
            )
        }
    }
}
