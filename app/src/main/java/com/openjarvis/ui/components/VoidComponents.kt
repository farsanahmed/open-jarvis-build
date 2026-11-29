package com.openjarvis.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.openjarvis.ui.theme.VoidColor
import kotlin.math.sin

@Composable
fun VoidTopBar(
    title: String,
    status: String? = null,
    onBack: (() -> Unit)? = null,
    actions: @Composable () -> Unit = {}
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (onBack != null) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = VoidColor.TextPrimary)
            }
            Spacer(Modifier.width(4.dp))
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = VoidColor.TextPrimary,
            modifier = Modifier.weight(1f)
        )
        if (status != null) {
            StatusBadge(status)
        }
        actions()
    }
}

@Composable
fun StatusBadge(text: String, active: Boolean = true) {
    Surface(
        color = if (active) VoidColor.CyanSoft else VoidColor.VoidSurface2,
        shape = RoundedCornerShape(50)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier
                    .size(6.dp)
                    .background(if (active) VoidColor.Green else VoidColor.TextDisabled, CircleShape)
            )
            Spacer(Modifier.width(5.dp))
            Text(text, style = MaterialTheme.typography.labelSmall, color = VoidColor.TextSecondary)
        }
    }
}

@Composable
fun VoidCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val clickModifier = if (onClick != null) {
        Modifier.clickable(role = androidx.compose.ui.semantics.Role.Button, onClick = onClick)
    } else Modifier
    Card(
        modifier = modifier.then(clickModifier),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = VoidColor.VoidSurface),
        border = androidx.compose.foundation.BorderStroke(1.dp, VoidColor.BorderSubtle)
    ) {
        content()
    }
}

@Composable
fun SectionHeader(title: String, action: @Composable () -> Unit = {}) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            title,
            style = MaterialTheme.typography.titleMedium,
            color = VoidColor.TextPrimary,
            modifier = Modifier.weight(1f)
        )
        action()
    }
}

@Composable
fun JarvisOrb(
    isActive: Boolean,
    isListening: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 148.dp,
    onClick: (() -> Unit)? = null
) {
    val transition = rememberInfiniteTransition(label = "jarvis_orb")
    val pulse by transition.animateFloat(
        initialValue = 0.82f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            tween(2200, easing = FastOutSlowInEasing),
            RepeatMode.Reverse
        ),
        label = "pulse"
    )
    val wave by transition.animateFloat(
        initialValue = 0f,
        targetValue = 6.283f,
        animationSpec = infiniteRepeatable(tween(1600), RepeatMode.Restart),
        label = "wave"
    )
    val interactive = if (onClick != null) {
        Modifier.clickable(role = Role.Button, onClick = onClick)
    } else Modifier
    Canvas(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = if (isListening) "Stop voice input" else "Talk to Jarvis" }
            .then(interactive)
    ) {
        val center = Offset(this.size.width / 2f, this.size.height / 2f)
        val radius = this.size.minDimension / 2f
        drawCircle(
            brush = Brush.radialGradient(
                listOf(
                    VoidColor.Cyan.copy(alpha = if (isActive || isListening) 0.22f * pulse else 0.10f),
                    Color.Transparent
                ),
                center = center,
                radius = radius
            ),
            radius = radius,
            center = center
        )
        listOf(0.92f, 0.77f, 0.62f).forEachIndexed { index, factor ->
            drawCircle(
                color = VoidColor.Cyan.copy(alpha = (0.30f + index * 0.18f) * pulse),
                radius = radius * factor,
                center = center,
                style = Stroke(width = (1.dp + index.dp).toPx())
            )
        }
        val bars = 11
        val gap = this.size.width * 0.035f
        val maxHeight = this.size.height * 0.25f
        for (index in 0 until bars) {
            val level = 0.35f + 0.65f * kotlin.math.abs(sin(wave + index * 0.72f))
            val barHeight = maxHeight * if (isListening || isActive) level else (0.35f + (index % 4) * 0.14f)
            val x = center.x + (index - (bars - 1) / 2f) * gap
            drawLine(
                color = VoidColor.CyanBright,
                start = Offset(x, center.y - barHeight / 2f),
                end = Offset(x, center.y + barHeight / 2f),
                strokeWidth = this.size.width * 0.018f,
                cap = androidx.compose.ui.graphics.StrokeCap.Round
            )
        }
    }
}

@Composable
fun CommandInputBar(
    value: String,
    onValueChange: (String) -> Unit,
    onSend: () -> Unit,
    onVoice: () -> Unit,
    isListening: Boolean,
    isRunning: Boolean,
    onStop: () -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "Ask Jarvis anything..."
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        color = VoidColor.VoidSurface2,
        border = androidx.compose.foundation.BorderStroke(1.dp, VoidColor.BorderSubtle)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(start = 14.dp, end = 3.dp)
        ) {
            OutlinedTextField(
                value = value,
                onValueChange = onValueChange,
                modifier = Modifier.weight(1f),
                placeholder = { Text(placeholder, color = VoidColor.TextDisabled) },
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = VoidColor.TextPrimary),
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { if (value.isNotBlank() && !isRunning) onSend() }),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                    cursorColor = VoidColor.Cyan
                )
            )
            IconButton(onClick = onVoice) {
                Icon(
                    Icons.Default.Mic,
                    contentDescription = if (isListening) "Stop listening" else "Voice input",
                    tint = if (isListening) VoidColor.Red else VoidColor.Cyan
                )
            }
            if (isRunning) {
                IconButton(onClick = onStop) {
                    Icon(Icons.Default.Close, contentDescription = "Stop task", tint = VoidColor.Red)
                }
            } else {
                IconButton(onClick = onSend, enabled = value.isNotBlank()) {
                    Icon(
                        Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Run command",
                        tint = if (value.isBlank()) VoidColor.TextDisabled else VoidColor.Cyan
                    )
                }
            }
        }
    }
}

@Composable
fun EmptyState(title: String, detail: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(title, style = MaterialTheme.typography.titleMedium, color = VoidColor.TextSecondary)
        Spacer(Modifier.height(6.dp))
        Text(detail, style = MaterialTheme.typography.bodySmall, color = VoidColor.TextDisabled)
    }
}

fun relativeTime(timestamp: Long): String {
    val elapsed = (System.currentTimeMillis() - timestamp).coerceAtLeast(0)
    val minutes = elapsed / 60_000
    return when {
        minutes < 1 -> "Just now"
        minutes < 60 -> "${minutes}m ago"
        minutes < 1440 -> "${minutes / 60}h ago"
        else -> "${minutes / 1440}d ago"
    }
}
