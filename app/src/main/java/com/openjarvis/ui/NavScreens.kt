package com.openjarvis.ui

import android.content.Context
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.openjarvis.automation.AutomationManager
import com.openjarvis.graphify.GraphifyRepository
import com.openjarvis.graphify.nodes.TaskNode
import com.openjarvis.mcp.MCPManager
import com.openjarvis.mcp.MCPServer
import com.openjarvis.skills.SkillEngine
import com.openjarvis.ui.theme.VoidColor
import kotlinx.coroutines.launch

private val ScreenPadding = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)

@Composable
private fun ScreenScaffold(title: String, onBack: () -> Unit, body: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            OutlinedButton(onClick = onBack) { Text("Back") }
            Spacer(Modifier.width(12.dp))
            Text(title, style = MaterialTheme.typography.headlineSmall, color = VoidColor.Violet)
        }
        HorizontalDivider(color = VoidColor.BorderSubtle)
        body()
    }
}

@Composable
fun InfoCard(title: String, lines: List<String>) {
    Card(colors = CardDefaults.cardColors(containerColor = VoidColor.Void900)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = VoidColor.TextPrimary)
            lines.forEach {
                Text(it, style = MaterialTheme.typography.bodySmall, color = VoidColor.TextSecondary)
            }
        }
    }
}

/* ------------------------------------------------------------------ Skills */

@Composable
fun SkillsScreen(context: Context, onBack: () -> Unit) {
    val engine = remember { SkillEngine(context) }
    var skills by remember { mutableStateOf<List<com.openjarvis.skills.Skill>>(emptyList()) }
    var error by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) {
        runCatching {
            engine.ensureLoaded()
            skills = engine.getAllSkills()
        }.onFailure { error = it.javaClass.simpleName + ": " + it.message }
    }
    ScreenScaffold("Skills", onBack) {
        error?.let { InfoCard("Could not load skills", listOf(it)) }
        if (skills.isEmpty() && error == null) {
            InfoCard("No skills", listOf("No built-in or user skills were found."))
        }
        skills.forEach { skill ->
            Card(colors = CardDefaults.cardColors(containerColor = VoidColor.Void900)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(skill.name, style = MaterialTheme.typography.titleSmall)
                    Text(
                        "triggers: ${skill.triggerPhrases.joinToString(", ")}",
                        style = MaterialTheme.typography.bodySmall,
                        color = VoidColor.TextSecondary
                    )
                    Text(
                        "actions: ${skill.actionTemplate.size} · used ${skill.usageCount}× · success ${(skill.successRate * 100).toInt()}%",
                        style = MaterialTheme.typography.bodySmall,
                        color = VoidColor.TextSecondary
                    )
                    skill.llmHint.takeIf { it.isNotBlank() }?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall, color = VoidColor.TextSecondary)
                    }
                }
            }
        }
    }
}

/* --------------------------------------------------------------------- MCP */

@Composable
fun McpScreen(context: Context, onBack: () -> Unit) {
    val manager = remember { MCPManager(context) }
    var servers by remember { mutableStateOf(manager.getServers()) }
    var tools by remember { mutableStateOf<Map<String, List<com.openjarvis.mcp.MCPTool>>>(emptyMap()) }
    var name by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("") }
    var status by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    fun refresh() {
        scope.launch {
            runCatching { tools = manager.getAllTools() }
                .onFailure { status = "tool discovery failed: ${it.message}" }
        }
    }

    ScreenScaffold("MCP servers", onBack) {
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text("Server name") },
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = url,
            onValueChange = { url = it },
            label = { Text("Server URL") },
            modifier = Modifier.fillMaxWidth()
        )
        Row {
            Button(
                onClick = {
                    if (name.isBlank() || url.isBlank()) {
                        status = "Name and URL are required"
                    } else {
                        scope.launch {
                            manager.addServer(MCPServer(id = name.trim(), name = name.trim(), url = url.trim()))
                            servers = manager.getServers()
                            name = ""
                            url = ""
                            status = "Added"
                        }
                    }
                },
                modifier = Modifier.weight(1f)
            ) { Text("Add") }
            Spacer(Modifier.width(12.dp))
            OutlinedButton(onClick = { refresh() }, modifier = Modifier.weight(1f)) { Text("Discover tools") }
        }
        status?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = VoidColor.TextSecondary) }

        if (servers.isEmpty()) {
            InfoCard("No servers", listOf("Add an MCP server URL to discover its tools."))
        }
        servers.forEach { server ->
            Card(colors = CardDefaults.cardColors(containerColor = VoidColor.Void900)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(server.name, style = MaterialTheme.typography.titleSmall)
                    Text(server.url, style = MaterialTheme.typography.bodySmall, color = VoidColor.TextSecondary)
                    val found = tools[server.id].orEmpty()
                    Text("${found.size} tool(s)", style = MaterialTheme.typography.bodySmall)
                    found.forEach { Text("• ${it.name}", style = MaterialTheme.typography.bodySmall) }
                    Row {
                        OutlinedButton(onClick = {
                            scope.launch {
                                status = when (val r = manager.testConnection(server)) {
                                    is com.openjarvis.llm.ConnectionResult.Success ->
                                        "connected in ${r.latencyMs} ms"
                                    is com.openjarvis.llm.ConnectionResult.Error ->
                                        "failed: ${r.message}"
                                }
                            }
                        }) { Text("Test") }
                        Spacer(Modifier.width(8.dp))
                        OutlinedButton(onClick = {
                            scope.launch {
                                manager.toggleServer(server.id, !server.enabled)
                                servers = manager.getServers()
                            }
                        }) { Text(if (server.enabled) "Disable" else "Enable") }
                        Spacer(Modifier.width(8.dp))
                        OutlinedButton(onClick = {
                            scope.launch {
                                manager.removeServer(server.id)
                                servers = manager.getServers()
                            }
                        }) { Text("Remove") }
                    }
                }
            }
        }
    }
}

/* -------------------------------------------------------------- Automation */

@Composable
fun AutomationScreen(context: Context, onBack: () -> Unit) {
    val manager = remember { AutomationManager(context) }
    val automations by manager.automationsFlow.collectAsState()
    var command by remember { mutableStateOf("") }
    var status by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(Unit) { manager.loadAutomations() }

    ScreenScaffold("Automation", onBack) {
        OutlinedTextField(
            value = command,
            onValueChange = { command = it },
            label = { Text("Command to schedule") },
            modifier = Modifier.fillMaxWidth()
        )
        Button(
            onClick = {
                val trimmed = command.trim()
                if (trimmed.isEmpty()) {
                    status = "Enter a command first"
                } else {
                    scope.launch {
                        val id = manager.createAutomation(
                            AutomationManager.Automation(
                                id = java.util.UUID.randomUUID().toString(),
                                name = trimmed.take(30),
                                command = trimmed,
                                schedule = AutomationManager.AutomationSchedule.Daily(9, 0)
                            )
                        )
                        command = ""
                        status = "Scheduled daily at 09:00 ($id)"
                    }
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Add daily 09:00 automation") }
        status?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = VoidColor.TextSecondary) }

        if (automations.isEmpty()) {
            InfoCard("No automations", listOf("Add one above; WorkManager runs it in the background."))
        }
        automations.forEach { a ->
            Card(colors = CardDefaults.cardColors(containerColor = VoidColor.Void900)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(a.name, style = MaterialTheme.typography.titleSmall)
                    Text(a.command, style = MaterialTheme.typography.bodySmall, color = VoidColor.TextSecondary)
                    Text(
                        "enabled=${a.enabled} runs=${a.runCount} last=${a.lastResult ?: "never"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = VoidColor.TextSecondary
                    )
                    Row {
                        OutlinedButton(onClick = { scope.launch { manager.runNow(a.id) } }) { Text("Run now") }
                        Spacer(Modifier.width(8.dp))
                        OutlinedButton(onClick = {
                            scope.launch { manager.toggleAutomation(a.id, !a.enabled) }
                        }) { Text(if (a.enabled) "Pause" else "Resume") }
                        Spacer(Modifier.width(8.dp))
                        OutlinedButton(onClick = { scope.launch { manager.deleteAutomation(a.id) } }) { Text("Delete") }
                    }
                }
            }
        }
    }
}

/* ------------------------------------------------------------------ Memory */

@Composable
fun MemoryScreen(context: Context, onBack: () -> Unit) {
    val repo = remember { GraphifyRepository(context) }
    var counts by remember { mutableStateOf<GraphifyRepository.MemoryCounts?>(null) }
    var tasks by remember { mutableStateOf<List<TaskNode>>(emptyList()) }
    var patterns by remember { mutableStateOf<Int>(0) }
    var status by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    fun refresh() {
        scope.launch {
            counts = repo.getMemoryCounts()
            tasks = repo.getRecentTasks(20)
            patterns = repo.getAllPatterns().size
        }
    }
    LaunchedEffect(Unit) { refresh() }

    ScreenScaffold("Memory", onBack) {
        counts?.let {
            InfoCard(
                "Stored",
                listOf("tasks ${it.tasks} · patterns ${it.patterns} · apps ${it.apps} · contacts ${it.contacts}")
            )
        }
        Row {
            OutlinedButton(onClick = {
                scope.launch {
                    val removed = repo.clearMemory()
                    status = "Deleted ${removed.tasks} tasks, ${removed.patterns} patterns, ${removed.apps} apps, ${removed.contacts} contacts"
                    refresh()
                }
            }) { Text("Delete all memory") }
        }
        status?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = VoidColor.TextSecondary) }

        Text("Recent tasks", style = MaterialTheme.typography.titleMedium)
        if (tasks.isEmpty()) {
            Text("No tasks recorded yet.", style = MaterialTheme.typography.bodySmall, color = VoidColor.TextSecondary)
        }
        tasks.forEach { t ->
            Card(colors = CardDefaults.cardColors(containerColor = VoidColor.Void900)) {
                Column(Modifier.padding(12.dp)) {
                    Text(t.command, style = MaterialTheme.typography.bodySmall)
                    Text(
                        t.result.take(120),
                        style = MaterialTheme.typography.bodySmall,
                        color = VoidColor.TextSecondary
                    )
                }
            }
        }
    }
}

/* ------------------------------------------------------------- Diagnostics */

@Composable
fun DiagnosticsScreen(
    context: Context,
    versionName: String,
    versionCode: Int,
    accessibilityEnabled: Boolean,
    overlayEnabled: Boolean,
    recordAudioGranted: Boolean,
    notificationsGranted: Boolean,
    batteryUnrestricted: Boolean,
    lastCrash: String?,
    onBack: () -> Unit,
    onOpenCrashReport: () -> Unit
) {
    val adapter = remember { com.openjarvis.llm.UniversalAdapter(context) }
    var testResult by remember { mutableStateOf<String?>(null) }
    var testing by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    ScreenScaffold("Diagnostics", onBack) {
        InfoCard(
            "Build",
            listOf("version $versionName (code $versionCode)", "package ${context.packageName}")
        )
        InfoCard(
            "Permissions",
            listOf(
                "accessibility: ${if (accessibilityEnabled) "granted" else "NOT granted"}",
                "overlay: ${if (overlayEnabled) "granted" else "NOT granted"}",
                "microphone: ${if (recordAudioGranted) "granted" else "NOT granted"}",
                "notifications: ${if (notificationsGranted) "granted" else "NOT granted"}",
                "battery unrestricted: ${if (batteryUnrestricted) "yes" else "no"}"
            )
        )
        InfoCard(
            "Provider",
            listOf("active: ${adapter.getProviderName()}", "model: ${adapter.getModelName()}")
        )
        Row {
            Button(
                onClick = {
                    testing = true
                    testResult = "testing..."
                    scope.launch {
                        testResult = when (val res = adapter.testConnection()) {
                            is com.openjarvis.llm.ConnectionResult.Success ->
                                "connected in ${res.latencyMs} ms"
                            is com.openjarvis.llm.ConnectionResult.Error ->
                                "error: ${res.message}"
                        }
                        testing = false
                    }
                },
                enabled = !testing
            ) { Text("Test connection") }
        }
        testResult?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
        InfoCard(
            "Last crash",
            listOf(lastCrash?.take(400) ?: "none recorded")
        )
        OutlinedButton(onClick = onOpenCrashReport) { Text("Open crash report") }
    }
}

/* ----------------------------------------------------------- Prompt library */

@Composable
fun PromptLibraryScreen(onBack: () -> Unit, onUse: (String) -> Unit) {
    val prompts = remember { com.openjarvis.ui.prompts.PromptLibrary.getAllPrompts() }
    ScreenScaffold("Prompt library", onBack) {
        prompts.forEach { p ->
            Card(colors = CardDefaults.cardColors(containerColor = VoidColor.Void900)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(p.text.take(40), style = MaterialTheme.typography.titleSmall)
                    Text(p.text, style = MaterialTheme.typography.bodySmall, color = VoidColor.TextSecondary)
                    OutlinedButton(onClick = { onUse(p.text) }) { Text("Use") }
                }
            }
        }
    }
}

/* ----------------------------------------------------------------- Tutorial */

@Composable
fun TutorialScreen(context: Context, onBack: () -> Unit) {
    val mode = remember { com.openjarvis.ui.tutorial.TutorialMode(context) }
    val scope = rememberCoroutineScope()
    var active by remember { mutableStateOf(false) }
    ScreenScaffold("Tutorial", onBack) {
        InfoCard(
            "Guided mode",
            listOf("Highlights each element before Jarvis taps it, and narrates the step.")
        )
        Row {
            Button(onClick = {
                scope.launch { mode.startGuidedMode(); active = true }
            }) { Text("Start") }
            Spacer(Modifier.width(12.dp))
            OutlinedButton(onClick = {
                mode.endSession()
                active = false
            }) { Text("Stop") }
        }
        Text(if (active) "Tutorial active" else "Tutorial idle", style = MaterialTheme.typography.bodySmall)
    }
}
