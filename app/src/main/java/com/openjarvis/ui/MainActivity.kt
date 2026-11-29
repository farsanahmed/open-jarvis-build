package com.openjarvis.ui

import android.Manifest
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mic
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.openjarvis.accessibility.JarvisAccessibilityService
import com.openjarvis.agent.AgentCore
import com.openjarvis.agent.AgentState
import com.openjarvis.agent.RiskyActionConfirmation
import com.openjarvis.crash.CrashReporter
import com.openjarvis.graphify.GraphifyRepository
import com.openjarvis.ui.theme.OpenJarvisTheme
import com.openjarvis.ui.settings.SettingsScreen
import com.openjarvis.ui.onboarding.OnboardingActivity
import com.openjarvis.ui.theme.VoidColor
import com.openjarvis.voice.VoiceManager
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking

/** Every screen the home screen can reach. */
enum class Screen {
    Home, Activity, Tools, Settings, Onboarding, Dashboard, Skills, Mcp, Automation, Memory, Diagnostics, Prompts, Tutorial,
    AppBuilder, Clipboard, ScreenWatch, AppIntelligence, Vision, Voice, Notifications
}

data class Permissions(
    val accessibility: Boolean,
    val overlay: Boolean,
    val microphone: Boolean,
    val notifications: Boolean,
    val batteryUnrestricted: Boolean
)

private fun Context.accessibilityEnabled(): Boolean {
        val enabled = Settings.Secure.getString(
            contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false
        return enabled.contains(ComponentName(this, JarvisAccessibilityService::class.java).flattenToString())
    }

private fun Context.batteryUnrestricted(): Boolean =
    runCatching {
        val pm = getSystemService(Context.POWER_SERVICE) as android.os.PowerManager
        pm.isIgnoringBatteryOptimizations(packageName)
    }.getOrDefault(false)

private fun Context.permissions(): Permissions = Permissions(
    accessibility = accessibilityEnabled(),
    overlay = Settings.canDrawOverlays(this),
    microphone = checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED,
    notifications = if (Build.VERSION.SDK_INT >= 33) {
        checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
    } else true,
    batteryUnrestricted = batteryUnrestricted()
)

class MainActivity : ComponentActivity() {

    private var graphifyRepo: GraphifyRepository? = null
    private var agentCore: AgentCore? = null
    private var initError: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        CrashReporter.install(this)
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        WindowCompat.setDecorFitsSystemWindows(window, false)

        graphifyRepo = runCatching { GraphifyRepository(this) }.onFailure {
            initError = it.javaClass.simpleName + ": " + it.message
        }.getOrNull()
        agentCore = runCatching { AgentCore(this) }.onFailure {
            initError = it.javaClass.simpleName + ": " + it.message
        }.getOrNull()

        val prefs = getSharedPreferences("jarvis_prefs", MODE_PRIVATE)
        if (!prefs.getBoolean("onboarding_complete", false)) {
            startActivity(Intent(this, OnboardingActivity::class.java))
        }

        val core = agentCore
        setContent {
            OpenJarvisTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    var screen by remember { mutableStateOf(Screen.Home) }
                    var permissions by remember { mutableStateOf(permissions()) }
                    val refresh: () -> Unit = {
                        permissions = permissions()
                    }
                    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
                    DisposableEffect(lifecycleOwner) {
                        val obs = androidx.lifecycle.LifecycleEventObserver { _, _ ->
                            permissions = permissions()
                        }
                        lifecycleOwner.lifecycle.addObserver(obs)
                        onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
                    }

                    val context = LocalContext.current
                    val agentState = core?.state?.collectAsState()?.value ?: AgentState.Idle
                    val voice = remember { VoiceManager(context) }
                    val voiceState by voice.state.collectAsState()
                    var pendingConfirmation by remember { mutableStateOf<RiskyActionConfirmation.ActionPreview?>(null) }
                    var confirmResult by remember { mutableStateOf<Boolean?>(null) }

                    DisposableEffect(core) {
                        core?.setConfirmationHandler { preview ->
                            pendingConfirmation = preview
                            confirmResult = null
                            // Suspend until the user decides in the dialog.
                            while (pendingConfirmation != null && confirmResult == null) {
                                delay(100)
                            }
                            confirmResult == true
                        }
                        onDispose { core?.setConfirmationHandler(null) }
                    }

                    pendingConfirmation?.let { preview ->
                        AlertDialog(
                            onDismissRequest = {
                                pendingConfirmation = null
                                confirmResult = false
                            },
                            title = { Text("Confirm risky action (${preview.riskLevel})") },
                            text = {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(preview.summary)
                                    preview.details.forEach { Text(it, style = MaterialTheme.typography.bodySmall) }
                                }
                            },
                            confirmButton = {
                                TextButton(onClick = {
                                    confirmResult = true
                                    pendingConfirmation = null
                                }) { Text("Approve") }
                            },
                            dismissButton = {
                                TextButton(onClick = {
                                    confirmResult = false
                                    pendingConfirmation = null
                                }) { Text("Cancel") }
                            }
                        )
                    }

                    when (screen) {
                        Screen.Home -> HomeScreen(
                            initError = initError,
                            permissions = permissions,
                            agentState = agentState,
                            voiceState = voiceState,
                            onCommand = { core?.executeTask(it) },
                            onStop = { core?.stopTask() },
                            onVoice = {
                                if (voiceState is VoiceManager.VoiceState.Recording) voice.stopListening() else voice.startListening()
                            },
                            onNavigate = { screen = it },
                            onRefresh = refresh,
                            onSetup = {
                                startActivity(Intent(context, OnboardingActivity::class.java))
                            }
                        )
                        Screen.Activity -> {
                            val repo = graphifyRepo
                            val tasks = remember(screen) {
                                runBlocking { repo?.getRecentTasks(50) ?: emptyList() }
                            }
                            ActivityScreen(tasks) { screen = Screen.Home }
                        }
                        Screen.Tools -> ToolsScreen { screen = it }
                        Screen.AppBuilder -> AppBuilderScreen(context, core) { screen = Screen.Home }
                        Screen.Clipboard -> ClipboardScreen(context) { screen = Screen.Home }
                        Screen.ScreenWatch -> ScreenWatchScreen(context, core) { screen = Screen.Home }
                        Screen.AppIntelligence -> AppIntelligenceScreen(context) { screen = Screen.Home }
                        Screen.Vision -> VisionScreen(context) { screen = Screen.Home }
                        Screen.Voice -> VoiceScreen(agentState, voiceState, voice) { screen = Screen.Home }
                        Screen.Notifications -> NotificationsScreen(context) { screen = Screen.Home }
                        Screen.Settings -> SettingsScreen(
                            onNavigateBack = { screen = Screen.Home },
                            onOpenAccessibility = {
                                context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                            },
                            onOpenOverlay = {
                                context.startActivity(
                                    Intent(
                                        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                        Uri.parse("package:${context.packageName}")
                                    )
                                )
                            },
                            onSaveProvider = { name, baseUrl, key, model ->
                                com.openjarvis.llm.UniversalAdapter(context).saveSettings(name, baseUrl, key, model)
                            }
                        )
                        Screen.Onboarding -> OnboardingScreen(onDone = { screen = Screen.Home })
                        Screen.Dashboard -> {
                            val repo = graphifyRepo
                            if (repo == null) {
                                InfoCard("Storage unavailable", listOf(initError ?: "Graphify could not start."))
                            } else {
                                com.openjarvis.ui.dashboard.DashboardScreen(
                                    onStartOverlay = { startOverlay() },
                                    onOpenSettings = { screen = Screen.Settings },
                                    graphifyRepo = repo
                                )
                            }
                        }
                        Screen.Skills -> SkillsScreen(context) { screen = Screen.Home }
                        Screen.Mcp -> McpScreen(context) { screen = Screen.Home }
                        Screen.Automation -> AutomationScreen(context) { screen = Screen.Home }
                        Screen.Memory -> MemoryScreen(context) { screen = Screen.Home }
                        Screen.Diagnostics -> DiagnosticsScreen(
                            context = context,
                            versionName = packageManager.getPackageInfo(packageName, 0).versionName ?: "?",
                            versionCode = packageManager.getPackageInfo(packageName, 0).versionCode,
                            accessibilityEnabled = permissions.accessibility,
                            overlayEnabled = permissions.overlay,
                            recordAudioGranted = permissions.microphone,
                            notificationsGranted = permissions.notifications,
                            batteryUnrestricted = permissions.batteryUnrestricted,
                            lastCrash = CrashReporter.lastTrace(context),
                            onBack = { screen = Screen.Home },
                            onOpenCrashReport = {
                                startActivity(Intent(context, CrashReportActivity::class.java))
                            }
                        )
                        Screen.Prompts -> PromptLibraryScreen(
                            onBack = { screen = Screen.Home },
                            onUse = { text ->
                                core?.executeTask(text)
                                screen = Screen.Home
                            }
                        )
                        Screen.Tutorial -> TutorialScreen(context) { screen = Screen.Home }
                    }
                }
            }
        }
    }

    private fun startOverlay() {
        startForegroundService(Intent(this, OverlayService::class.java))
    }

    override fun onDestroy() {
        agentCore?.stopTask()
        super.onDestroy()
    }
}

/** Why Run is disabled, in plain words. */
fun runBlockedReason(permissions: Permissions, hasApiKey: Boolean): String? = when {
    !permissions.accessibility -> "Turn on the Jarvis accessibility service"
    !hasApiKey -> "Add an API key in Settings"
    else -> null
}

@Composable
private fun HomeScreen(
    initError: String?,
    permissions: Permissions,
    agentState: AgentState,
    voiceState: VoiceManager.VoiceState,
    onCommand: (String) -> Unit,
    onStop: () -> Unit,
    onVoice: () -> Unit,
    onNavigate: (Screen) -> Unit,
    onRefresh: () -> Unit,
    onSetup: () -> Unit
) {
    var command by remember { mutableStateOf("") }
    val running = agentState is AgentState.Running
    val adapter = com.openjarvis.llm.UniversalAdapter(LocalContext.current)
    val hasApiKey = remember { adapter.hasApiKey() }
    val blocked = runBlockedReason(permissions, hasApiKey)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Open Jarvis", style = MaterialTheme.typography.headlineMedium, color = VoidColor.Violet)

        if (initError != null) {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
                Column(Modifier.padding(16.dp)) {
                    Text("Storage unavailable", style = MaterialTheme.typography.titleSmall)
                    Text(initError, style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        OutlinedTextField(
            value = command,
            onValueChange = { command = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Command") },
            placeholder = { Text("open whatsapp and message Dad") },
            minLines = 2,
            enabled = !running,
            trailingIcon = {
                IconButton(onClick = onVoice) {
                    Icon(
                        imageVector = Icons.Filled.Mic,
                        contentDescription = if (voiceState is VoiceManager.VoiceState.Recording) "Stop listening" else "Voice input"
                    )
                }
            },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = {
                val t = command.trim()
                if (t.isNotEmpty() && !running && blocked == null) {
                    onCommand(t)
                    command = ""
                }
            })
        )

        Row {
            Button(
                onClick = {
                    val t = command.trim()
                    if (t.isNotEmpty()) {
                        onCommand(t)
                        command = ""
                    }
                },
                enabled = !running && blocked == null && command.isNotBlank(),
                modifier = Modifier.weight(1f)
            ) { Text("Run") }
            Spacer(Modifier.width(12.dp))
            Button(
                onClick = onStop,
                enabled = running,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                modifier = Modifier.weight(1f)
            ) { Text("Stop") }
        }

        Card(colors = CardDefaults.cardColors(containerColor = VoidColor.Void900)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Status", style = MaterialTheme.typography.labelMedium, color = VoidColor.TextSecondary)
                val label = when (agentState) {
                    is AgentState.Idle -> if (blocked == null) "Ready" else blocked
                    is AgentState.Running -> "Running: ${agentState.step}"
                    is AgentState.Done -> "Done: ${agentState.result}"
                    is AgentState.Error -> "Error: ${agentState.message}"
                }
                Text(label, style = MaterialTheme.typography.bodyMedium)
                if (voiceState is VoiceManager.VoiceState.Recording) {
                    Text("Listening...", style = MaterialTheme.typography.bodySmall, color = VoidColor.TextSecondary)
                }
                val heard = (voiceState as? VoiceManager.VoiceState.Result)?.text
                if (heard != null) {
                    Text("Heard: $heard", style = MaterialTheme.typography.bodySmall, color = VoidColor.TextSecondary)
                }
                val voiceError = (voiceState as? VoiceManager.VoiceState.Error)?.message
                if (voiceError != null) {
                    Text("Voice: $voiceError", style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        Row {
            OutlinedButton(onClick = onSetup, modifier = Modifier.weight(1f)) {
                Text("Setup")
            }
            Spacer(Modifier.width(12.dp))
            OutlinedButton(onClick = onRefresh, modifier = Modifier.weight(1f)) { Text("Recheck") }
        }

        NavigationGrid(onNavigate)
    }
}

@Composable
private fun NavigationGrid(onNavigate: (Screen) -> Unit) {
    val items = listOf(
        Screen.Dashboard to "Dashboard",
        Screen.Skills to "Skills",
        Screen.Mcp to "MCP servers",
        Screen.Automation to "Automation",
        Screen.Memory to "Memory",
        Screen.Diagnostics to "Diagnostics",
        Screen.Prompts to "Prompt library",
        Screen.Tutorial to "Tutorial",
        Screen.Settings to "Settings"
    )
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { (target, label) ->
                    OutlinedButton(
                        onClick = { onNavigate(target) },
                        modifier = Modifier.weight(1f)
                    ) { Text(label) }
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

/** First-run permission checklist with deep links and live status. */
@Composable
private fun OnboardingScreen(onDone: () -> Unit) {
    val context = LocalContext.current
    var perms by remember { mutableStateOf(context.permissions()) }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Setup", style = MaterialTheme.typography.headlineMedium, color = VoidColor.Violet)
        Text(
            "Jarvis needs these before it can act. Tap a row to open the right system page.",
            style = MaterialTheme.typography.bodyMedium,
            color = VoidColor.TextSecondary
        )
        PermissionRow(
            title = "Accessibility service",
            granted = perms.accessibility,
            onClick = { context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
        )
        PermissionRow(
            title = "Display over other apps",
            granted = perms.overlay,
            onClick = {
                context.startActivity(
                    Intent(
                        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:${context.packageName}")
                    )
                )
            }
        )
        PermissionRow(
            title = "Microphone",
            granted = perms.microphone,
            onClick = {
                context.startActivity(
                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}"))
                )
            }
        )
        PermissionRow(
            title = "Notifications",
            granted = perms.notifications,
            onClick = {
                context.startActivity(
                    Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                        .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                )
            }
        )
        PermissionRow(
            title = "Battery optimisation off",
            granted = perms.batteryUnrestricted,
            onClick = {
                context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
            }
        )
        Row {
            OutlinedButton(onClick = { perms = context.permissions() }, modifier = Modifier.weight(1f)) {
                Text("Recheck")
            }
            Spacer(Modifier.width(12.dp))
            Button(onClick = onDone, modifier = Modifier.weight(1f)) { Text("Done") }
        }
    }
}

@Composable
private fun PermissionRow(title: String, granted: Boolean, onClick: () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (granted) VoidColor.Void900 else MaterialTheme.colorScheme.errorContainer
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.bodyLarge)
                Text(
                    if (granted) "granted" else "not granted",
                    style = MaterialTheme.typography.bodySmall,
                    color = VoidColor.TextSecondary
                )
            }
            TextButton(onClick = onClick) { Text("Open") }
        }
    }
}
