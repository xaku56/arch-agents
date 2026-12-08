package dev.archagents.ui.app

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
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
import dev.archagents.R
import dev.archagents.linux.Agent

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
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
) {
    val res = agentIconRes(agent.bin)
    val shape = RoundedCornerShape(size * 0.28f)
    if (res != null) {
        Image(
            painter = painterResource(res),
            contentDescription = null,
            modifier =
                modifier
                    .size(size)
                    .clip(shape)
                    .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.28f), shape),
            contentScale = ContentScale.Crop,
        )
    } else {
        Box(
            modifier
                .size(size)
                .clip(shape)
                .background(MaterialTheme.colorScheme.surfaceContainerHighest),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                agent.name.take(1).uppercase(),
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.titleMedium,
            )
        }
    }
}
