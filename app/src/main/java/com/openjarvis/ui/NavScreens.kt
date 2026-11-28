package com.openjarvis.ui

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings
import android.net.Uri
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.openjarvis.automation.AutomationManager
import com.openjarvis.graphify.GraphifyRepository
import com.openjarvis.llm.UniversalAdapter
import com.openjarvis.graphify.nodes.TaskNode
import com.openjarvis.mcp.MCPManager
import com.openjarvis.mcp.MCPServer
import com.openjarvis.skills.SkillEngine
import com.openjarvis.accessibility.JarvisAccessibilityService
import com.openjarvis.ui.prompts.PromptLibrary
import com.openjarvis.ui.tutorial.TutorialMode
import com.openjarvis.ui.theme.VoidColor
import kotlinx.coroutines.launch

private fun Context.permissions(): Permissions {
    return Permissions(
        accessibility = Settings.Secure.getString(
            contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) != null && contentResolver.getString(Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES)
            ?.contains(ComponentName(this, JarvisAccessibilityService::class.java).flattenToString()) == true,
        overlay = Settings.canDrawOverlays(this),
        microphone = checkSelfPermission(android.Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED,
        notifications = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        } else true,
        batteryUnrestricted = runCatching {
            val pm = getSystemService(Context.POWER_SERVICE) as android.os.PowerManager
            pm.isIgnoringBatteryOptimizations(packageName)
        }.getOrDefault(false)
    }

import com.openjarvis.ui.theme.VoidColor
import kotlinx.coroutines.launch
import com.openjarvis.crash.CrashReporter

private val ScreenPadding = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)

@Composable
fun ScreenScaffold(title: String, onBack: () -> Unit, body: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = VoidColor.TextSecondary)
            }
            Spacer(modifier = Modifier.width(12.dp))
            Text(title, style = MaterialTheme.typography.headlineMedium, color = VoidColor.TextPrimary)
        }
        HorizontalDivider(color = VoidColor.BorderSubtle)
        Spacer(modifier = Modifier.height(16.dp))
        body()
    }
}

@Composable
fun InfoCard(title: String, lines: List<String>) {
    Card(
        colors = CardDefaults.cardColors(containerColor = VoidColor.VoidSurface2),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = VoidColor.TextSecondary)
            lines.forEach {
                Text(it, style = MaterialTheme.typography.bodyMedium, color = VoidColor.TextPrimary)
            }
        }
    }
}

/** Settings screen. */
@Composable
fun SettingsScreen(
    onNavigateBack: () -> Unit,
    onSaveProvider: (String, String, String, String) -> Unit
) {
    val context = LocalContext.current
    val adapter = com.openjarvis.llm.UniversalAdapter(context)

    var providerName by remember { mutableStateOf(adapter.getProviderName()) }
    var baseUrl by remember { mutableStateOf(adapter.getProviderBaseUrl() ?: "") }
    var apiKey by remember { mutableStateOf("") }
    var model by remember { mutableStateOf(adapter.getModelName()) }
    var showProvidersDropdown by remember { mutableStateOf(false) }
    var showPassword by remember { mutableStateOf(false) }

    ScreenScaffold("Settings", onNavigateBack) {
        Text("AI Provider", style = MaterialTheme.typography.titleMedium)
        Spacer(modifier = Modifier.height(8.dp))

        Column(modifier = Modifier.fillMaxWidth()) {
            OutlinedDropdownMenu(
                expanded = showProvidersDropdown,
                onExpandedChange = { showProvidersDropdown = it },
                label = { Text(providerName, style = MaterialTheme.typography.bodyMedium) },
                content = {
                    com.openjarvis.llm.UniversalAdapter.AVAILABLE_PROVIDERS.forEach { p ->
                        DropdownMenuItem(
                            text = { Text(p, style = MaterialTheme.typography.bodyMedium) },
                            onClick = {
                                providerName = p
                                showProvidersDropdown = false
                            }
                        )
                    }
                }
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Column(modifier = Modifier.fillMaxWidth()) {
            Text("API Key", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = apiKey,
                onValueChange = { apiKey = it },
                label = { Text("API Key") },
                visualTransformation = if (showPassword) androidx.compose.ui.text.input.VisualTransformation.None else androidx.compose.ui.text.input.PasswordVisualTransformation(),
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(autoCorrect = false),
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.End) {
                IconButton(
                    onClick = { showPassword = !showPassword },
                    enabled = apiKey.isNotEmpty()
                ) {
                    Icon(
                        imageVector = if (showPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                        contentDescription = null,
                        tint = VoidColor.TextSecondary
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Column(modifier = Modifier.fillMaxWidth()) {
            Text("Base URL", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = baseUrl,
                onValueChange = { baseUrl = it },
                label = { Text("Base URL (for custom/Ollama/OpenAI-compatible)") },
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(autoCorrect = false),
                modifier = Modifier.fillMaxWidth()
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Column(modifier = Modifier.fillMaxWidth()) {
            Text("Model", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = model,
                onValueChange = { model = it },
                label = { Text("Model ID") },
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(autoCorrect = false),
                modifier = Modifier.fillMaxWidth()
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        Button(
            onClick = {
                onSaveProvider(providerName, baseUrl, apiKey, model)
            },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(
                containerColor = VoidColor.Violet,
                contentColor = Color.White
            )
        ) {
            Text("Save Provider Settings")
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Voice settings
        Text("Voice", style = MaterialTheme.typography.titleMedium)
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Switch(
                checked = true,
                onCheckedChange = { },
                colors = SwitchDefaults.colors(
                    checkedColor = VoidColor.Cyan,
                    uncheckedColor = VoidColor.TextDisabled.copy(alpha = 0.3f),
                    thumbColor = Color.White
                )
            )
            Text("Voice input enabled", style = MaterialTheme.typography.bodyMedium, color = VoidColor.TextPrimary)
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Permissions
        Text("Permissions", style = MaterialTheme.typography.titleMedium)
        Spacer(modifier = Modifier.height(8.dp))
        Text("Configure system permissions for Jarvis to operate.", style = MaterialTheme.typography.bodySmall, color = VoidColor.TextSecondary)
        Spacer(modifier = Modifier.height(8.dp))

        Column {
            PermissionRow(title = "Accessibility service", granted = true, onClick = {})
            PermissionRow(title = "Overlay permission", granted = true, onClick = {})
            PermissionRow(title = "Microphone", granted = true, onClick = {})
            PermissionRow(title = "Notifications", granted = true, onClick = {})
        }
    }
}

/** Skills management screen. */
@Composable
fun SkillsScreen(context: Context, onBack: () -> Unit) {
    val engine = remember { com.openjarvis.skills.SkillEngine(context) }
    var skills by remember { mutableStateOf<List<com.openjarvis.skills.Skill>>(emptyList()) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(Unit) {
        engine.ensureLoaded()
        skills = engine.getAllSkills()
    }
    ScreenScaffold("Skills", onBack) {
        if (skills.isEmpty()) {
            InfoCard("No skills", listOf("No built-in or user skills were found."))
        } else {
            skills.forEach { skill ->
                Card(colors = CardDefaults.cardColors(containerColor = VoidColor.VoidSurface2), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(skill.name, style = MaterialTheme.typography.titleSmall)
                        Text(
                            "triggers: ${skill.triggerPhrases.joinToString(", ")}",
                            style = MaterialTheme.typography.bodySmall,
                            color = VoidColor.TextSecondary
                        )
                        Text(
                            "actions: ${skill.actionTemplate.size}  used: ${skill.usageCount}",
                            style = MaterialTheme.typography.bodySmall,
                            color = VoidColor.TextSecondary
                        )
                    }
                }
            }
        }
    }
}

/** MCP servers screen. */
@Composable
fun McpScreen(context: Context, onBack: () -> Unit) {
    val manager = remember { com.openjarvis.mcp.MCPManager(context) }
    var servers by remember { mutableStateOf(manager.getServers()) }
    var tools by remember { mutableStateOf<Map<String, List<com.openjarvis.mcp.MCPTool>>>(emptyMap()) }
    var name by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("") }
    var status by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    fun refresh() { scope.launch { com.openjarvis.mcp.MCPClient(context).testConnection(com.openjarvis.mcp.MCPServer(name.trim(), name.trim(), url.trim())) } }
    ScreenScaffold("MCP servers", onBack) {
        Column(modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Server name") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = url, onValueChange = { url = it }, label = { Text("Server URL") }, modifier = Modifier.fillMaxWidth())
            Row {
                Button(onClick = { if(name.isNotBlank() && url.isNotBlank()){ manager.addServer(com.openjarvis.mcp.MCPServer(name.trim(), name.trim(), url.trim())); servers = manager.getServers(); name=""; url="" } }) { Text("Add") }
                Spacer(modifier = Modifier.width(8.dp))
                OutlinedButton(onClick = refresh) { Text("Discover tools") }
            }
            status?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = VoidColor.TextSecondary) }
            if (servers.isEmpty()) InfoCard("No servers", listOf("Add an MCP server URL to discover its tools."))
            servers.forEach { server ->
                Card(colors = CardDefaults.cardColors(containerColor = VoidColor.VoidSurface2), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(server.name, style = MaterialTheme.typography.titleSmall)
                        Text(server.url, style = MaterialTheme.typography.bodySmall, color = VoidColor.TextSecondary)
                        val found = tools[server.id].orEmpty()
                        Text("${found.size} tool(s)", style = MaterialTheme.typography.bodySmall)
                        found.forEach { Text("• ${it.name}", style = MaterialTheme.typography.bodySmall) }
                        Row {
                            OutlinedButton(onClick = { scope.launch { status = manager.testConnection(server).fold(onSuccess = { "connected in ${it.latencyMs} ms" }, onFailure = { "failed: ${it.message}" }) } }) { Text("Test") }
                            Spacer(modifier = Modifier.width(8.dp))
                            OutlinedButton(onClick = { scope.launch { manager.toggleServer(server.id, !server.enabled); servers = manager.getServers() } }) { Text(if(server.enabled) "Disable" else "Enable") }
                            Spacer(modifier = Modifier.width(8.dp))
                            OutlinedButton(onClick = { scope.launch { manager.removeServer(server.id); servers = manager.getServers() } }) { Text("Remove") }
                        }
                    }
                }
            }
        }
    }
}

/** Automation screen. */
@Composable
fun AutomationScreen(context: Context, onBack: () -> Unit) {
    val manager = remember { com.openjarvis.automation.AutomationManager(context) }
    val automations by manager.automationsFlow.collectAsState()
    var command by remember { mutableStateOf("") }
    var status by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(Unit) { manager.loadAutomations() }
    ScreenScaffold("Automation", onBack) {
        Column(modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(value = command, onValueChange = { command = it }, label = { Text("Command to schedule") }, modifier = Modifier.fillMaxWidth())
            Button(onClick = { val trimmed = command.trim(); if(trimmed.isNotEmpty()){ scope.launch { manager.createAutomation(com.openjarvis.automation.AutomationManager.Automation(id = java.util.UUID.randomUUID().toString(), name = trimmed.take(30), command = trimmed, schedule = com.openjarvis.automation.AutomationManager.AutomationSchedule.Daily(9,0))) }; command = ""; status = "Scheduled" } }, modifier = Modifier.fillMaxWidth()) { Text("Add daily automation") }
            status?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = VoidColor.TextSecondary) }
            if(automations.isEmpty()) InfoCard("No automations", listOf("Add one above; WorkManager runs it in the background."))
            automations.forEach { a ->
                Card(colors = CardDefaults.cardColors(containerColor = VoidColor.VoidSurface2), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(a.name, style = MaterialTheme.typography.titleSmall)
                        Text(a.command, style = MaterialTheme.typography.bodySmall, color = VoidColor.TextSecondary)
                        Text("enabled=${a.enabled} runs=${a.runCount}", style = MaterialTheme.typography.bodySmall, color = VoidColor.TextSecondary)
                        Row {
                            OutlinedButton(onClick = { scope.launch { manager.runNow(a.id) } }) { Text("Run now") }
                            Spacer(modifier = Modifier.width(8.dp))
                            OutlinedButton(onClick = { scope.launch { manager.toggleAutomation(a.id, !a.enabled) } }) { Text(if(a.enabled) "Pause" else "Resume") }
                            Spacer(modifier = Modifier.width(8.dp))
                            OutlinedButton(onClick = { scope.launch { manager.deleteAutomation(a.id) } }) { Text("Delete") }
                        }
                    }
                }
            }
        }
    }
}

/** Memory screen. */
@Composable
fun MemoryScreen(context: Context, onBack: () -> Unit) {
    val repo = remember { com.openjarvis.graphify.GraphifyRepository(context) }
    var counts by remember { mutableStateOf<com.openjarvis.graphify.GraphifyRepository.MemoryCounts?>(null) }
    var tasks by remember { mutableStateOf<List<com.openjarvis.graphify.nodes.TaskNode>>(emptyList()) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(Unit) { scope.launch { counts = repo.getMemoryCounts(); tasks = repo.getRecentTasks(20) } }
    ScreenScaffold("Memory", onBack) {
        counts?.let { InfoCard("Stored", listOf("tasks ${it.tasks} · patterns ${it.patterns} · apps ${it.apps} · contacts ${it.contacts}")) }
        Row {
            OutlinedButton(onClick = { scope.launch { val removed = repo.clearMemory(); statusText = "Deleted ${removed.tasks} tasks, ${removed.patterns} patterns" } }) { Text("Delete all memory") }
        }
        var statusText by remember { mutableStateOf<String?>(null) }
        statusText?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = VoidColor.TextSecondary) }
        Text("Recent tasks", style = MaterialTheme.typography.titleMedium)
        if(tasks.isEmpty()) Text("No tasks recorded yet.", style = MaterialTheme.typography.bodySmall, color = VoidColor.TextSecondary)
        tasks.forEach { t ->
            Card(colors = CardDefaults.cardColors(containerColor = VoidColor.VoidSurface2), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) { Text(t.command, style = MaterialTheme.typography.bodySmall); Text(t.result.take(120), style = MaterialTheme.typography.bodySmall, color = VoidColor.TextSecondary) }
            }
        }
    }
}

/** Diagnostics screen. */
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
        InfoCard("Build", listOf("version $versionName (code $versionCode)", "package ${context.packageName}"))
        InfoCard("Permissions", listOf(
            "accessibility: ${if(accessibilityEnabled) "granted" else "NOT granted"}",
            "overlay: ${if(overlayEnabled) "granted" else "NOT granted"}",
            "microphone: ${if(recordAudioGranted) "granted" else "NOT granted"}",
            "notifications: ${if(notificationsGranted) "granted" else "NOT granted"}",
            "battery unrestricted: ${if(batteryUnrestricted) "yes" else "no"}"
        ))
        InfoCard("Provider", listOf("active: ${adapter.getProviderName()}", "model: ${adapter.getModelName()}"))
        Row {
            Button(onClick = { testing = true; testResult = "testing..."; scope.launch { val r = adapter.testConnection(); testResult = when(r){ is Result.Success -> "connected in ${r.getOrNull()} ms"; is Result.Error -> "error: ${r.exceptionOrNull()?.message}" }; testing = false } }, enabled = !testing) { Text("Test connection") }
        }
        testResult?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
        InfoCard("Last crash", listOf(lastCrash?.take(400) ?: "none recorded"))
        OutlinedButton(onClick = onOpenCrashReport, modifier = Modifier.fillMaxWidth()) { Text("Open crash report") }
    }
}

/** Prompt library screen. */
@Composable
fun PromptLibraryScreen(onBack: () -> Unit, onUse: (String) -> Unit) {
    val prompts = remember { com.openjarvis.ui.prompts.PromptLibrary.getAllPrompts() }
    ScreenScaffold("Prompt library", onBack) {
        prompts.forEach { p ->
            Card(colors = CardDefaults.cardColors(containerColor = VoidColor.VoidSurface2), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(p.text.take(40), style = MaterialTheme.typography.titleSmall)
                    Text(p.text, style = MaterialTheme.typography.bodySmall, color = VoidColor.TextSecondary)
                    OutlinedButton(onClick = { onUse(p.text) }) { Text("Use") }
                }
            }
        }
    }
}

/** Tutorial screen. */
@Composable
fun TutorialScreen(context: Context, onBack: () -> Unit) {
    val mode = remember { com.openjarvis.ui.tutorial.TutorialMode(context) }
    val scope = rememberCoroutineScope()
    var active by remember { mutableStateOf(false) }
    ScreenScaffold("Tutorial", onBack) {
        InfoCard("Guided mode", listOf("Highlights each element before Jarvis taps it, and narrates the step."))
        Row {
            Button(onClick = { scope.launch { mode.startGuidedMode(); active = true } }) { Text("Start") }
            Spacer(modifier = Modifier.width(12.dp))
            OutlinedButton(onClick = { mode.endSession(); active = false }) { Text("Stop") }
        }
        Text(if(active) "Tutorial active" else "Tutorial idle", style = MaterialTheme.typography.bodySmall)
    }
}

/** Onboarding screen. */
@Composable
fun OnboardingScreen(onDone: () -> Unit) {
    val context = LocalContext.current
    var perms by remember { mutableStateOf(context.permissions()) }
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Setup", style = MaterialTheme.typography.headlineMedium, color = VoidColor.Violet)
        Text("Jarvis needs these before it can act. Tap a row to open the right system page.", style = MaterialTheme.typography.bodyMedium, color = VoidColor.TextSecondary)
        PermissionRow(title = "Accessibility service", granted = perms.accessibility, onClick = { context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) })
        PermissionRow(title = "Display over other apps", granted = perms.overlay, onClick = { context.startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${context.packageName}"))) })
        PermissionRow(title = "Microphone", granted = perms.microphone, onClick = { context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}"))) })
        PermissionRow(title = "Notifications", granted = perms.notifications, onClick = { context.startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)) })
        PermissionRow(title = "Battery optimisation off", granted = perms.batteryUnrestricted, onClick = { context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)) })
        Row {
            OutlinedButton(onClick = { perms = context.permissions() }, modifier = Modifier.weight(1f)) { Text("Recheck") }
            Spacer(modifier = Modifier.width(12.dp))
            Button(onClick = onDone, modifier = Modifier.weight(1f)) { Text("Done") }
        }
    }
}

/** Crash report screen. */
@Composable
fun CrashReportScreen(
    context: Context,
    onBack: () -> Unit
) {
    val trace = CrashReporter.lastTrace(context)
    val stamp = CrashReporter.lastWhen(context)
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = VoidColor.TextSecondary) }
            Spacer(modifier = Modifier.width(12.dp))
            Text("Last crash", style = MaterialTheme.typography.headlineMedium, color = VoidColor.TextPrimary)
        }
        if(trace == null) {
            InfoCard("No crash", listOf("No crash has been recorded on this device."))
        } else {
            Text(stamp ?: "unknown time", style = MaterialTheme.typography.labelMedium, color = VoidColor.TextSecondary)
            Card(colors = CardDefaults.cardColors(containerColor = VoidColor.VoidSurface2), modifier = Modifier.fillMaxWidth()) {
                Text(text = trace, style = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 12.sp), modifier = Modifier.padding(16.dp), color = VoidColor.TextPrimary)
            }
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Button(onClick = { val intent = Intent(Intent.ACTION_SEND); intent.type = "text/plain"; intent.putExtra(Intent.EXTRA_TEXT, trace ?: "No crash recorded."); context.startActivity(Intent.createChooser(intent, "Share crash report")) }, modifier = Modifier.fillMaxWidth()) { Text("Share") }
                Spacer(modifier = Modifier.width(12.dp))
                OutlinedButton(onClick = { CrashReporter.clear(context) }, modifier = Modifier.fillMaxWidth()) { Text("Clear") }
            }
        }
    }
}
