package com.openjarvis.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.RemoveRedEye
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.openjarvis.agent.AgentState
import com.openjarvis.graphify.nodes.TaskNode
import com.openjarvis.ui.components.CommandInputBar
import com.openjarvis.ui.components.EmptyState
import com.openjarvis.ui.components.JarvisOrb
import com.openjarvis.ui.components.SectionHeader
import com.openjarvis.ui.components.StatusBadge
import com.openjarvis.ui.components.VoidCard
import com.openjarvis.ui.components.VoidTopBar
import com.openjarvis.ui.components.relativeTime
import com.openjarvis.ui.theme.VoidColor
import com.openjarvis.voice.VoiceManager

@Composable
fun HomeDashboard(
    agentState: AgentState,
    voiceState: VoiceManager.VoiceState,
    tasks: List<TaskNode>,
    providerName: String,
    initError: String?,
    command: String,
    onCommandChange: (String) -> Unit,
    onRun: (String) -> Unit,
    onStop: () -> Unit,
    onVoice: () -> Unit,
    onNavigate: (Screen) -> Unit,
    onOpenOverlay: () -> Unit
) {
    val isRunning = agentState is AgentState.Running
    val isListening = voiceState is VoiceManager.VoiceState.Recording
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 12.dp)
    ) {
        VoidTopBar(
            title = "OPEN JARVIS",
            status = if (isRunning) "BUSY" else "READY",
            actions = {
                TextButton(onClick = onOpenOverlay) { Text("Overlay", color = VoidColor.Cyan) }
            }
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            JarvisOrb(
                isActive = isRunning,
                isListening = isListening,
                onClick = onVoice,
                size = 158.dp
            )
            Spacer(Modifier.height(4.dp))
            Text(
                when {
                    isListening -> "LISTENING"
                    isRunning -> "JARVIS WORKING"
                    else -> "JARVIS ONLINE"
                },
                style = MaterialTheme.typography.labelLarge,
                color = if (isRunning) VoidColor.Cyan else VoidColor.Green
            )
            Spacer(Modifier.height(6.dp))
            Text(
                "What can I do for you?",
                style = MaterialTheme.typography.headlineMedium,
                color = VoidColor.TextPrimary
            )
            Text(
                providerName,
                style = MaterialTheme.typography.bodySmall,
                color = VoidColor.TextDisabled
            )
        }

        initError?.let {
            Spacer(Modifier.height(12.dp))
            VoidCard(Modifier.padding(horizontal = 20.dp)) {
                Text(
                    it,
                    modifier = Modifier.padding(14.dp),
                    color = VoidColor.Red,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }

        Spacer(Modifier.height(20.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            QuickAction(
                title = "Open\nWhatsApp",
                icon = Icons.Default.SmartToy,
                tint = VoidColor.Green,
                modifier = Modifier.weight(1f),
                onClick = { onRun("Open WhatsApp") }
            )
            QuickAction(
                title = "Summarize\nscreen",
                icon = Icons.Default.Description,
                tint = VoidColor.Cyan,
                modifier = Modifier.weight(1f),
                onClick = { onRun("Find the key points on this screen") }
            )
            QuickAction(
                title = "Build an\napp",
                icon = Icons.Default.Build,
                tint = VoidColor.Blue,
                modifier = Modifier.weight(1f),
                onClick = { onNavigate(Screen.AppBuilder) }
            )
        }

        Spacer(Modifier.height(24.dp))
        Column(Modifier.padding(horizontal = 20.dp)) {
            SectionHeader("Recent Activity") {
                TextButton(onClick = { onNavigate(Screen.Activity) }) {
                    Text("View All", color = VoidColor.Cyan)
                }
            }
            Spacer(Modifier.height(10.dp))
            if (tasks.isEmpty()) {
                VoidCard {
                    EmptyState("No activity yet", "Run a command and its real result will appear here.")
                }
            } else {
                tasks.take(3).forEach { task -> ActivityRow(task, compact = true) }
            }
            Spacer(Modifier.height(14.dp))
            CommandInputBar(
                value = command,
                onValueChange = onCommandChange,
                onSend = { onRun(command) },
                onVoice = onVoice,
                isListening = isListening,
                isRunning = isRunning,
                onStop = onStop
            )
        }
    }
}

@Composable
private fun QuickAction(
    title: String,
    icon: ImageVector,
    tint: androidx.compose.ui.graphics.Color,
    modifier: Modifier,
    onClick: () -> Unit
) {
    VoidCard(modifier = modifier, onClick = onClick) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(28.dp))
            Spacer(Modifier.height(8.dp))
            Text(
                title,
                style = MaterialTheme.typography.bodyMedium,
                color = VoidColor.TextPrimary,
                maxLines = 2
            )
        }
    }
}

@Composable
private fun ActivityRow(task: TaskNode, compact: Boolean = false) {
    val failed = task.result.startsWith("failed", ignoreCase = true) ||
        task.result.startsWith("error", ignoreCase = true)
    VoidCard(modifier = Modifier.padding(bottom = 8.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                if (failed) Icons.Default.Error else Icons.Default.CheckCircle,
                contentDescription = if (failed) "Failed" else "Completed",
                tint = if (failed) VoidColor.Red else VoidColor.Green,
                modifier = Modifier.size(22.dp)
            )
            Spacer(Modifier.width(11.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    task.command,
                    style = MaterialTheme.typography.bodyMedium,
                    color = VoidColor.TextPrimary,
                    maxLines = if (compact) 1 else 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (!compact) {
                    Text(
                        task.result,
                        style = MaterialTheme.typography.bodySmall,
                        color = VoidColor.TextSecondary,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    relativeTime(task.timestamp),
                    style = MaterialTheme.typography.labelSmall,
                    color = VoidColor.TextDisabled
                )
            }
        }
    }
}

@Composable
fun ChatScreen(
    agentState: AgentState,
    voiceState: VoiceManager.VoiceState,
    tasks: List<TaskNode>,
    activeCommand: String,
    command: String,
    onCommandChange: (String) -> Unit,
    onRun: (String) -> Unit,
    onStop: () -> Unit,
    onVoice: () -> Unit,
    onBack: () -> Unit
) {
    val isRunning = agentState is AgentState.Running
    Column(modifier = Modifier.fillMaxSize()) {
        VoidTopBar(
            title = "OPEN JARVIS",
            status = if (isRunning) "WORKING" else "READY",
            onBack = onBack
        )
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (tasks.isEmpty() && activeCommand.isBlank()) {
                item {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        JarvisOrb(isActive = false, isListening = false, size = 120.dp)
                        EmptyState("Start a conversation", "Ask a question or give Jarvis a device task.")
                    }
                }
            }
            items(tasks.asReversed(), key = { it.id }) { task ->
                ConversationTurn(command = task.command, result = task.result, state = null)
            }
            if (activeCommand.isNotBlank()) {
                item {
                    ConversationTurn(command = activeCommand, result = null, state = agentState)
                }
            }
        }
        Column(modifier = Modifier.imePadding().padding(12.dp)) {
            if (isRunning) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth(),
                    color = VoidColor.Cyan,
                    trackColor = VoidColor.VoidSurface2
                )
                Spacer(Modifier.height(6.dp))
            }
            CommandInputBar(
                value = command,
                onValueChange = onCommandChange,
                onSend = { onRun(command) },
                onVoice = onVoice,
                isListening = voiceState is VoiceManager.VoiceState.Recording,
                isRunning = isRunning,
                onStop = onStop,
                placeholder = "Type a message..."
            )
        }
    }
}

@Composable
private fun ConversationTurn(command: String, result: String?, state: AgentState?) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            VoidCard(
                modifier = Modifier.fillMaxWidth(0.88f)
            ) {
                Text(
                    command,
                    modifier = Modifier.padding(14.dp),
                    style = MaterialTheme.typography.bodyLarge,
                    color = VoidColor.CyanBright
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        VoidCard(modifier = Modifier.fillMaxWidth(0.94f)) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    when (state) {
                        is AgentState.Running -> "Executing plan"
                        is AgentState.Error -> "Execution failed"
                        else -> "Jarvis"
                    },
                    style = MaterialTheme.typography.labelLarge,
                    color = when (state) {
                        is AgentState.Error -> VoidColor.Red
                        is AgentState.Running -> VoidColor.Cyan
                        else -> VoidColor.TextSecondary
                    }
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    result ?: when (state) {
                        is AgentState.Running -> state.step
                        is AgentState.Error -> state.message
                        is AgentState.Done -> state.result
                        else -> "Waiting"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = VoidColor.TextPrimary
                )
                if (state is AgentState.Running) {
                    Spacer(Modifier.height(10.dp))
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth(),
                        color = VoidColor.Cyan,
                        trackColor = VoidColor.VoidSurface2
                    )
                }
            }
        }
    }
}

@Composable
fun ActivityScreen(tasks: List<TaskNode>, onBack: () -> Unit) {
    Column(modifier = Modifier.fillMaxSize()) {
        VoidTopBar("Recent Activity", status = "${tasks.size} TASKS", onBack = onBack)
        LazyColumn(contentPadding = PaddingValues(16.dp)) {
            if (tasks.isEmpty()) {
                item { EmptyState("No task history", "Completed and failed commands will appear here.") }
            }
            items(tasks, key = { it.id }) { task -> ActivityRow(task) }
        }
    }
}

private data class ToolItem(
    val title: String,
    val subtitle: String,
    val route: Screen,
    val icon: ImageVector,
    val tint: androidx.compose.ui.graphics.Color
)

private val toolItems = listOf(
    ToolItem("App Builder", "Build & modify apps", Screen.AppBuilder, Icons.Default.Build, VoidColor.Cyan),
    ToolItem("Clipboard Intelligence", "Smart clipboard actions", Screen.Clipboard, Icons.Default.ContentCopy, VoidColor.Green),
    ToolItem("Screen Watch", "Monitor & understand", Screen.ScreenWatch, Icons.Default.RemoveRedEye, VoidColor.Cyan),
    ToolItem("MCP Servers", "Connect & extend", Screen.Mcp, Icons.Default.Widgets, VoidColor.Green),
    ToolItem("Skills", "Reusable action plans", Screen.Skills, Icons.Default.AutoAwesome, VoidColor.Cyan),
    ToolItem("Automation", "Schedule real tasks", Screen.Automation, Icons.Default.Settings, VoidColor.Green),
    ToolItem("Graphify Memory", "Learn & remember", Screen.Memory, Icons.Default.Memory, VoidColor.Cyan),
    ToolItem("App Intelligence", "Smarter app usage", Screen.AppIntelligence, Icons.Default.Apps, VoidColor.Green),
    ToolItem("Screen Vision", "Capture & extract text", Screen.Vision, Icons.Default.RemoveRedEye, VoidColor.Cyan),
    ToolItem("Voice & Conversation", "Speak with Jarvis", Screen.Voice, Icons.Default.Mic, VoidColor.Green),
    ToolItem("Notifications", "Read & respond", Screen.Notifications, Icons.Default.Notifications, VoidColor.Cyan),
    ToolItem("Prompt Library", "Useful starting points", Screen.Prompts, Icons.Default.Description, VoidColor.Green),
    ToolItem("Tutorial", "Learn Jarvis controls", Screen.Tutorial, Icons.Default.Info, VoidColor.Cyan),
    ToolItem("Classic Dashboard", "Original VOID overview", Screen.Dashboard, Icons.Default.Timeline, VoidColor.Green),
    ToolItem("Onboarding & Permissions", "Review device access", Screen.Onboarding, Icons.Default.CheckCircle, VoidColor.Cyan),
    ToolItem("Diagnostics", "Providers & system status", Screen.Diagnostics, Icons.Default.Psychology, VoidColor.Green)
)

@Composable
fun ToolsScreen(onNavigate: (Screen) -> Unit) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(150.dp),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Column(modifier = Modifier.padding(top = 4.dp, bottom = 6.dp)) {
                VoidTopBar("OPEN JARVIS", status = "READY")
                Text(
                    "Tools & Capabilities",
                    style = MaterialTheme.typography.headlineMedium,
                    color = VoidColor.TextPrimary
                )
                Text(
                    "Powerful features at your fingertips",
                    style = MaterialTheme.typography.bodyMedium,
                    color = VoidColor.TextSecondary
                )
            }
        }
        items(toolItems, key = { it.route.name }) { item ->
            VoidCard(onClick = { onNavigate(item.route) }) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Icon(item.icon, contentDescription = null, tint = item.tint, modifier = Modifier.size(28.dp))
                    Spacer(Modifier.height(12.dp))
                    Text(
                        item.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = VoidColor.TextPrimary
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        item.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = VoidColor.TextSecondary,
                        minLines = 2
                    )
                }
            }
        }
    }
}

@Composable
fun JarvisBottomNavigation(current: Screen, onNavigate: (Screen) -> Unit) {
    val items = listOf(
        Triple(Screen.Home, "Home", Icons.Default.Home),
        Triple(Screen.Activity, "Activity", Icons.Default.History),
        Triple(Screen.Tools, "Tools", Icons.Default.AutoAwesome),
        Triple(Screen.Settings, "Settings", Icons.Default.Settings)
    )
    NavigationBar(containerColor = VoidColor.VoidDeep, tonalElevation = 0.dp) {
        items.forEach { (route, label, icon) ->
            NavigationBarItem(
                selected = current == route,
                onClick = { onNavigate(route) },
                icon = { Icon(icon, contentDescription = label) },
                label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = VoidColor.Cyan,
                    selectedTextColor = VoidColor.Cyan,
                    unselectedIconColor = VoidColor.TextDisabled,
                    unselectedTextColor = VoidColor.TextDisabled,
                    indicatorColor = VoidColor.CyanSoft
                )
            )
        }
    }
}
