package mk.ukim.finki.blizu.feature.voiceassistant

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import mk.ukim.finki.blizu.core.designsystem.FinkiDimens
import mk.ukim.finki.blizu.core.designsystem.FinkiTheme

private val MicSize = 96.dp
private val MicBoxSize = 128.dp

/** Прстен што пулсира додека асистентот слуша. */
@Composable
private fun PulseRing() {
    val transition = rememberInfiniteTransition(label = "pulse")
    val t by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1400, easing = LinearEasing), RepeatMode.Restart),
        label = "pulseT",
    )
    Box(
        Modifier
            .size(MicSize)
            .graphicsLayer {
                val s = 1f + 0.3f * t
                scaleX = s
                scaleY = s
                alpha = 0.35f * (1f - t)
            }
            .background(MaterialTheme.colorScheme.primary, CircleShape),
    )
}

/** Големо копче за микрофон. Допир: почни / запри. Додека асистентот размислува, не реагира. */
@Composable
fun MicButton(
    phase: AssistantPhase,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val listening = phase == AssistantPhase.Listening
    val thinking = phase == AssistantPhase.Thinking
    val showStop = listening || phase == AssistantPhase.Speaking
    val label = when (phase) {
        AssistantPhase.Idle, AssistantPhase.Error -> "Допрете и зборувајте"
        AssistantPhase.Listening -> "Допрете за да запрете со зборување"
        AssistantPhase.Thinking -> "Асистентот размислува"
        AssistantPhase.Speaking -> "Допрете за да го запрете одговорот"
    }
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()

    Box(modifier.size(MicBoxSize), contentAlignment = Alignment.Center) {
        if (listening) PulseRing()
        if (thinking) {
            CircularProgressIndicator(
                modifier = Modifier.size(MicSize + FinkiDimens.Space4),
                color = MaterialTheme.colorScheme.primary,
                strokeWidth = 6.dp,
            )
        }
        Surface(
            onClick = onClick,
            enabled = !thinking,
            modifier = Modifier
                .size(MicSize)
                .then(if (focused) Modifier.border(3.dp, FinkiTheme.extra.focus, CircleShape) else Modifier)
                .semantics { contentDescription = label },
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            shadowElevation = 4.dp,
            interactionSource = interaction,
        ) {
            Box(contentAlignment = Alignment.Center) {
                if (showStop) {
                    Box(
                        Modifier
                            .size(32.dp)
                            .clip(RoundedCornerShape(FinkiDimens.RadiusSm))
                            .background(LocalContentColor.current),
                    )
                } else {
                    Icon(MicIcon, contentDescription = null, modifier = Modifier.size(56.dp))
                }
            }
        }
    }
}

/** Балонче: корисникот десно (primary), асистентот лево (светла површина со рамка). */
@Composable
fun MessageBubble(
    message: ChatMessage,
    modifier: Modifier = Modifier,
) {
    val x = FinkiTheme.extra
    val user = message.fromUser
    val big = FinkiDimens.RadiusLg
    val small = FinkiDimens.RadiusSm
    val shape = RoundedCornerShape(
        topStart = big,
        topEnd = big,
        bottomStart = if (user) big else small,
        bottomEnd = if (user) small else big,
    )
    Box(
        modifier.fillMaxWidth(),
        contentAlignment = if (user) Alignment.CenterEnd else Alignment.CenterStart,
    ) {
        Surface(
            modifier = Modifier.widthIn(max = 300.dp),
            shape = shape,
            color = if (user) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerLow,
            contentColor = if (user) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
            border = if (user) null else BorderStroke(1.dp, x.divider),
            shadowElevation = if (user) 0.dp else 1.dp,
        ) {
            Column(
                modifier = Modifier
                    .padding(FinkiDimens.Space4)
                    .semantics(mergeDescendants = true) {},
                verticalArrangement = Arrangement.spacedBy(FinkiDimens.Space1),
            ) {
                Text(
                    text = if (user) "Вие" else "Асистент",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (user) MaterialTheme.colorScheme.onPrimary else x.inkMuted,
                )
                Text(text = message.text, style = MaterialTheme.typography.bodyLarge)
            }
        }
    }
}
