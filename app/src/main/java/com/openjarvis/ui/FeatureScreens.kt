package com.openjarvis.ui

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.openjarvis.agent.AgentCore
import com.openjarvis.agent.AgentState
import com.openjarvis.builder.AppBuilderMode
import com.openjarvis.intelligence.ClipboardIntelligence
import com.openjarvis.intelligence.AppAnalyzer
import com.openjarvis.intelligence.AppIntelligenceEntity
import com.openjarvis.intelligence.AIAppInteractor
import com.openjarvis.intelligence.AIApps
import com.openjarvis.intelligence.ExecutionPlan
import com.openjarvis.intelligence.TaskRouter
import com.openjarvis.ui.components.EmptyState
import com.openjarvis.ui.components.SectionHeader
import com.openjarvis.ui.components.VoidCard
import com.openjarvis.ui.components.VoidTopBar
import com.openjarvis.ui.theme.VoidColor
import com.openjarvis.vision.ScreenshotCapture
import com.openjarvis.vision.VisionModule
import com.openjarvis.voice.VoiceManager
import com.openjarvis.watch.ScreenWatcher
import kotlinx.coroutines.launch

@Composable
fun AppBuilderScreen(context: Context, agent: AgentCore?, onBack: () -> Unit) {
    val builder = remember { AppBuilderMode(context) }
    val scope = rememberCoroutineScope()
    val state by builder.state.collectAsStateWithLifecycle()
    var prompt by remember { mutableStateOf("") }
    var message by remember { mutableStateOf<String?>(null) }
    Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        VoidTopBar("App Builder", status = state::class.simpleName ?: "IDLE", onBack = onBack)
        VoidCard {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Describe the Android app Jarvis should generate.", style = MaterialTheme.typography.bodyMedium, color = VoidColor.TextPrimary)
                OutlinedTextField(value = prompt, onValueChange = { prompt = it }, modifier = Modifier.fillMaxWidth(), label = { Text("App request") }, minLines = 3)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(enabled = prompt.isNotBlank() && state !is AppBuilderMode.BuildState.Generating && state !is AppBuilderMode.BuildState.Building, onClick = {
                        scope.launch {
                            message = runCatching {
                                val spec = builder.analyzeRequirements(prompt)
                                builder.generateProject(spec)
                                "Project written under files/built_apps/${spec.packageSafeName}"
                            }.getOrElse { it.message ?: "Build failed" }
                        }
                    }) { Text("Generate") }
                    OutlinedButton(onClick = { agent?.executeTask("build an app: $prompt") }) { Text("Ask agent") }
                }
            }
        }
        VoidCard {
            Column(Modifier.padding(16.dp)) {
                Text("State", style = MaterialTheme.typography.titleMedium, color = VoidColor.TextPrimary)
                Spacer(Modifier.height(4.dp))
                Text(state.toString(), style = MaterialTheme.typography.bodySmall, color = VoidColor.TextSecondary)
                message?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = VoidColor.Green) }
            }
        }
    }
}

@Composable
fun ClipboardScreen(context: Context, onBack: () -> Unit) {
    val clipboard = remember { ClipboardIntelligence(context) }
    var content by remember { mutableStateOf(clipboard.analyze()) }
    Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        VoidTopBar("Clipboard", status = content::class.simpleName?.uppercase() ?: "EMPTY", onBack = onBack)
        VoidCard {
            Column(Modifier.padding(16.dp)) {
                Text("Current clipboard", style = MaterialTheme.typography.titleMedium, color = VoidColor.TextPrimary)
                Spacer(Modifier.height(6.dp))
                Text(content.toString(), style = MaterialTheme.typography.bodySmall, color = VoidColor.TextSecondary)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { content = clipboard.analyze() }) { Text("Re-read") }
            OutlinedButton(onClick = { clipboard.write("Jarvis clipboard test") }) { Text("Write test") }
        }
    }
}

@Composable
fun ScreenWatchScreen(context: Context, agent: AgentCore?, onBack: () -> Unit) {
    val watcher = remember(agent) { agent?.let { ScreenWatcher.getInstance(context, it) } }
    val state by watcher?.state?.collectAsStateWithLifecycle() ?: remember { mutableStateOf<ScreenWatcher.WatcherState>(ScreenWatcher.WatcherState.Inactive) }
    val rules by watcher?.rulesFlow?.collectAsStateWithLifecycle() ?: remember { mutableStateOf(emptyList<com.openjarvis.watch.WatchRule>()) }
    val events by watcher?.eventsFlow?.collectAsStateWithLifecycle() ?: remember { mutableStateOf(emptyList<com.openjarvis.watch.WatchEvent>()) }
    val watchError by watcher?.lastError?.collectAsStateWithLifecycle() ?: remember { mutableStateOf<String?>(null) }
    var trigger by remember { mutableStateOf("") }
    var action by remember { mutableStateOf("") }
    var runCommand by remember { mutableStateOf(false) }
    var inputError by remember { mutableStateOf<String?>(null) }
    val running = state is ScreenWatcher.WatcherState.Active

    Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        VoidTopBar("Screen Watch", status = if (running) "MONITORING" else "STOPPED", onBack = onBack)
        if (agent == null) {
            VoidCard { EmptyState("Agent unavailable", "Screen Watch cannot start without the assistant engine.") }
        } else {
            VoidCard {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${rules.count { it.enabled }} enabled rules · ${events.size} recorded events", color = VoidColor.TextPrimary)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { if (running) watcher?.stop() else watcher?.start() }) {
                            Text(if (running) "Stop monitoring" else "Start monitoring")
                        }
                        OutlinedButton(onClick = {
                            context.startActivity(android.content.Intent(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS))
                        }) { Text("Accessibility") }
                    }
                    watchError?.let { Text(it, color = VoidColor.Red, style = MaterialTheme.typography.bodySmall) }
                }
            }
            VoidCard {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Add a text trigger", style = MaterialTheme.typography.titleMedium, color = VoidColor.TextPrimary)
                    OutlinedTextField(value = trigger, onValueChange = { trigger = it }, label = { Text("Text appearing on screen") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = action, onValueChange = { action = it }, label = { Text(if (runCommand) "Assistant command" else "Text to speak") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                        androidx.compose.material3.Switch(checked = runCommand, onCheckedChange = { runCommand = it })
                        Spacer(Modifier.height(0.dp))
                        Text(if (runCommand) "Run an assistant command" else "Speak an alert", color = VoidColor.TextSecondary)
                    }
                    inputError?.let { Text(it, color = VoidColor.Red) }
                    Button(onClick = {
                        if (trigger.isBlank() || action.isBlank()) {
                            inputError = "Enter trigger text and an action."
                        } else {
                            watcher?.addRule(
                                com.openjarvis.watch.WatchRule(
                                    id = java.util.UUID.randomUUID().toString(),
                                    name = "When \"${trigger.trim()}\" appears",
                                    enabled = true,
                                    trigger = com.openjarvis.watch.WatchTrigger.TextContains(trigger.trim()),
                                    action = if (runCommand) {
                                        com.openjarvis.watch.WatchAction.RunCommand(action.trim())
                                    } else {
                                        com.openjarvis.watch.WatchAction.SpeakText(action.trim())
                                    },
                                    cooldownMs = 30_000
                                )
                            )
                            trigger = ""
                            action = ""
                            inputError = null
                        }
                    }) { Text("Save rule") }
                }
            }
            SectionHeader("Monitoring rules")
            if (rules.isEmpty()) {
                EmptyState("No rules", "Add a text trigger to begin monitoring.")
            }
            rules.forEach { rule ->
                VoidCard {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                            Column(Modifier.fillMaxWidth()) {

                                Text(rule.name, style = MaterialTheme.typography.titleSmall, color = VoidColor.TextPrimary)
                                Text(
                                    when (val value = rule.trigger) {
                                        is com.openjarvis.watch.WatchTrigger.TextContains -> "When text contains: ${value.keyword}"
                                        is com.openjarvis.watch.WatchTrigger.TextAppears -> "When text appears: ${value.text}"
                                        is com.openjarvis.watch.WatchTrigger.AppOpened -> "When app opens: ${value.packageName}"
                                        is com.openjarvis.watch.WatchTrigger.BatteryBelow -> "When battery is below ${value.percent}%"
                                        is com.openjarvis.watch.WatchTrigger.TimeReached -> "At ${value.hour}:${value.minute.toString().padStart(2, '0')}"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = VoidColor.TextSecondary
                                )
                                Text(
                                    when (val value = rule.action) {
                                        is com.openjarvis.watch.WatchAction.TapElement -> "Tap ${value.text}"
                                        is com.openjarvis.watch.WatchAction.RunCommand -> "Run: ${value.command}"
                                        is com.openjarvis.watch.WatchAction.SpeakText -> "Speak: ${value.template}"
                                        is com.openjarvis.watch.WatchAction.ShowNotification -> "Notify: ${value.title}"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = VoidColor.TextSecondary
                                )
                            }
                            androidx.compose.material3.Switch(
                                checked = rule.enabled,
                                onCheckedChange = { watcher?.toggleRule(rule.id, it) }
                            )
                        }
                        OutlinedButton(onClick = { watcher?.removeRule(rule.id) }) { Text("Delete rule") }
                    }
                }
            }
            SectionHeader("Recorded events") {
                if (events.isNotEmpty()) {
                    androidx.compose.material3.TextButton(onClick = { watcher?.clearEvents() }) { Text("Clear") }
                }
            }
            if (events.isEmpty()) {
                EmptyState("No events yet", "Matching rule triggers and their actual outcomes appear here.")
            }
            events.forEach { event ->
                VoidCard {
                    Column(Modifier.padding(12.dp)) {
                        Text(event.ruleName, style = MaterialTheme.typography.titleSmall, color = VoidColor.TextPrimary)
                        Text(event.outcome, style = MaterialTheme.typography.bodySmall, color = VoidColor.TextSecondary)
                        Text(com.openjarvis.ui.components.relativeTime(event.timestamp), style = MaterialTheme.typography.labelSmall, color = VoidColor.TextDisabled)
                    }
                }
            }
        }
    }
}

@Composable
fun AppIntelligenceScreen(context: Context, onBack: () -> Unit) {
    val analyzer = remember { AppAnalyzer(context) }
    val router = remember { TaskRouter(context) }
    val interactor = remember { AIAppInteractor(context) }
    val scope = rememberCoroutineScope()
    var apps by remember { mutableStateOf<List<AppIntelligenceEntity>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var status by remember { mutableStateOf<String?>(null) }
    var query by remember { mutableStateOf("") }
    var taskCommand by remember { mutableStateOf("") }
    var plan by remember { mutableStateOf<ExecutionPlan?>(null) }
    var routing by remember { mutableStateOf(false) }

    fun analyzeApps() {
        scope.launch {
            loading = true
            error = null
            status = null
            try {
                apps = analyzer.analyzeAllApps()
            } catch (exception: Exception) {
                error = exception.message ?: "Installed apps could not be analyzed"
            } finally {
                loading = false
            }
        }
    }

    LaunchedEffect(Unit) { analyzeApps() }

    val visibleApps = apps.filter {
        query.isBlank() || it.appName.contains(query, true) ||
            it.packageName.contains(query, true) || it.category.contains(query, true)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        VoidTopBar("App Intelligence", status = "${apps.size} APPS", onBack = onBack)
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                VoidCard {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("${apps.size} launchable apps · ${apps.count { it.isAIApp }} AI apps", color = VoidColor.TextPrimary)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { analyzeApps() }, enabled = !loading) { Text("Reanalyze") }
                            if (loading) CircularProgressIndicator()
                        }
                        OutlinedTextField(
                            value = query,
                            onValueChange = { query = it },
                            label = { Text("Filter apps") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
            item {
                VoidCard {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Task routing", style = MaterialTheme.typography.titleMedium, color = VoidColor.TextPrimary)
                        OutlinedTextField(
                            value = taskCommand,
                            onValueChange = { taskCommand = it },
                            label = { Text("Describe a task") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(
                            enabled = taskCommand.isNotBlank() && !routing && !loading,
                            onClick = {
                                scope.launch {
                                    routing = true
                                    error = null
                                    try {
                                        plan = router.analyze(taskCommand.trim())
                                    } catch (exception: Exception) {
                                        error = exception.message ?: "Task routing failed"
                                    } finally {
                                        routing = false
                                    }
                                }
                            }
                        ) { Text(if (routing) "Routing..." else "Analyze route") }
                        plan?.let { result ->
                            Text(result.reasoning, style = MaterialTheme.typography.bodyMedium, color = VoidColor.Cyan)
                            if (result.scoredApps.isEmpty()) {
                                Text("No app matched; Jarvis will use its default behavior.", color = VoidColor.TextSecondary)
                            }
                            result.scoredApps.take(3).forEach { candidate ->
                                Text("${candidate.appName} · score ${"%.2f".format(candidate.score)}", color = VoidColor.TextSecondary)
                            }
                        }
                    }
                }
            }
            error?.let { message ->
                item { VoidCard { Text(message, modifier = Modifier.padding(14.dp), color = VoidColor.Red) } }
            }
            status?.let { message ->
                item { VoidCard { Text(message, modifier = Modifier.padding(14.dp), color = VoidColor.Green) } }
            }
            if (!loading && visibleApps.isEmpty()) {
                item {
                    VoidCard {
                        EmptyState(
                            if (apps.isEmpty()) "No launchable apps found" else "No matching apps",
                            if (apps.isEmpty()) "Reanalyze after granting app visibility permission." else "Try another name, package, or category."
                        )
                    }
                }
            }
            items(visibleApps, key = { it.packageName }) { entity ->
                VoidCard {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text(entity.appName, style = MaterialTheme.typography.titleSmall, color = VoidColor.TextPrimary)
                        Text(entity.packageName, style = MaterialTheme.typography.bodySmall, color = VoidColor.TextSecondary)
                        Text("${entity.category} · trust ${(entity.trustScore * 100).toInt()}%", style = MaterialTheme.typography.bodySmall, color = VoidColor.TextSecondary)
                        Text(
                            entity.capabilities.replace(',', ' ').replace('_', ' '),
                            style = MaterialTheme.typography.bodySmall,
                            color = VoidColor.TextDisabled
                        )
                        OutlinedButton(onClick = {
                            runCatching {
                                val meta = AIApps.KNOWN_AI_APPS[entity.packageName]
                                val opened = if (meta != null && interactor.openAIApp(meta)) {
                                    true
                                } else {
                                    val launch = context.packageManager.getLaunchIntentForPackage(entity.packageName)
                                        ?: error("No launcher activity for ${entity.appName}")
                                    launch.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                                    context.startActivity(launch)
                                    true
                                }
                                status = if (opened) "Opened ${entity.appName}" else "Could not open ${entity.appName}"
                            }.onFailure { error = it.message ?: "App launch failed" }
                        }) { Text("Open app") }
                    }
                }
            }
        }
    }
}

@Composable
fun VisionScreen(context: Context, onBack: () -> Unit) {
    val vision = remember { VisionModule.getInstance(context) }
    val scope = rememberCoroutineScope()
    var result by remember { mutableStateOf("No capture yet. Android requires a MediaProjection consent dialog before screenshots.") }
    Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        VoidTopBar("Screen Vision", status = "OCR", onBack = onBack)
        VoidCard {
            Column(Modifier.padding(16.dp)) {
                Text(result, style = MaterialTheme.typography.bodySmall, color = VoidColor.TextSecondary)
                Spacer(Modifier.height(8.dp))
                Button(onClick = {
                    scope.launch {
                        val bitmap = ScreenshotCapture.getInstance(context).capture()
                        result = if (bitmap == null) "Capture unavailable: grant screen capture" else vision.extractText(bitmap)
                    }
                }) { Text("Capture + OCR") }
            }
        }
    }
}

@Composable
fun VoiceScreen(agentState: AgentState, voiceState: VoiceManager.VoiceState, voice: VoiceManager, onBack: () -> Unit) {
    Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        VoidTopBar("Voice & Conversation", status = voiceState::class.simpleName?.uppercase() ?: "IDLE", onBack = onBack)
        VoidCard {
            Column(Modifier.padding(16.dp)) {
                Text("Agent: ${agentState::class.simpleName}", style = MaterialTheme.typography.bodyMedium, color = VoidColor.TextPrimary)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { if (voiceState is VoiceManager.VoiceState.Recording) voice.stopListening() else voice.startListening() }) { Text(if (voiceState is VoiceManager.VoiceState.Recording) "Stop" else "Listen") }
                    OutlinedButton(onClick = { voice.speak("Jarvis voice test") }) { Text("Speak") }
                }
            }
        }
    }
}

@Composable
fun NotificationsScreen(context: Context, onBack: () -> Unit) {
    val summary = remember {
        if (android.provider.Settings.Secure.getString(
                context.contentResolver,
                "enabled_notification_listeners"
            )?.contains(context.packageName) == true
        ) {
            "Notification listener is active. Enable it in system settings if this is blank."
        } else {
            "Notification listener is not active. Enable notification access in system settings."
        }
    }
    Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        VoidTopBar("Notifications", status = "PRIVACY", onBack = onBack)
        VoidCard {
            Column(Modifier.padding(16.dp)) {
                Text(summary, style = MaterialTheme.typography.bodyMedium, color = VoidColor.TextPrimary)
            }
        }
        SectionHeader("Privacy")
        Text("Banking and payment apps are blocked from processing.", style = MaterialTheme.typography.bodySmall, color = VoidColor.TextSecondary)
    }
}
