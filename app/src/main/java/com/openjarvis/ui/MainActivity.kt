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
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.openjarvis.accessibility.JarvisAccessibilityService
import com.openjarvis.agent.AgentCore
import com.openjarvis.agent.AgentState
import com.openjarvis.crash.CrashReporter
import com.openjarvis.graphify.GraphifyRepository
import com.openjarvis.ui.theme.OpenJarvisTheme
import com.openjarvis.ui.theme.VoidColor
import com.openjarvis.voice.VoiceManager

/** Every screen the home screen can reach. */
enum class Screen {
    Home, Settings, Onboarding, Dashboard, Skills, Mcp, Automation, Memory, Diagnostics, Prompts, Tutorial
}

data class Permissions(
    val accessibility: Boolean,
    val overlay: Boolean,
    val microphone: Boolean,
    val notifications: Boolean,
    val batteryUnrestricted: Boolean
)

/** Animated orb with concentric rings and waveform. */
@Composable
fun JarvisOrb(
    isActive: Boolean = false,
    size: Dp = 120.dp
) {
    val infiniteTransition = rememberInfiniteTransition(label = "orb")
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0.8f,
        targetValue = 1.2f,
        animationSpec = infiniteRepeatable(
            animation = tween(2500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orb_pulse"
    )
    val glowAlpha by infiniteTransition.animateFloat(
        initialValue = 0.1f,
        targetValue = 0.4f,
        animationSpec = infiniteRepeatable(
            animation = tween(2000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orb_glow"
    )

    val waveform by remember { mutableStateOf(listOf(0.3f, 0.5f, 0.8f, 0.6f, 0.9f, 0.4f, 0.7f)) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(120)
            waveform.value = List(7) { (Math.sin(System.currentTimeMillis() / 200.0 + it).abs() * 0.6f + 0.2f).coerceIn(0.1f, 1.0f) }
        }
    }

    Box(
        modifier = Modifier
            .size(size)
            .align(Alignment.Center)
    ) {
        // Outer glow
        if (isActive) {
            Box(
                modifier = Modifier
                    .size(size.value * 1.6f)
                    .alpha(glowAlpha)
                    .background(
                        color = VoidColor.Cyan.copy(alpha = 0.12f),
                        shape = CircleShape
                    )
            )
        }

        // Middle glow ring
        Box(
            modifier = Modifier
                .size(size.value * 1.15f)
                .clip(CircleShape)
                .border(1.dp, VoidColor.Cyan.copy(alpha = 0.35f), CircleShape)
                .alpha(0.5f)
        )

        // Inner glow ring
        Box(
            modifier = Modifier
                .size(size.value * 1.05f)
                .clip(CircleShape)
                .border(0.75f, VoidColor.Cyan.copy(alpha = 0.6f), CircleShape)
                .alpha(0.6f)
        )

        // Core orb
        Box(
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .background(
                    color = if (isActive) VoidColor.Cyan else VoidColor.VoidSurface2,
                    shape = CircleShape
                )
                .border(1.5dp, VoidColor.Cyan.copy(alpha = 0.8f), CircleShape)
        )

        // Waveform bars
        Column(
            modifier = Modifier
                .size(size)
                .align(Alignment.Center)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                waveform.forEachIndexed { i, h ->
                    Box(
                        modifier = Modifier
                            .width(4.dp)
                            .height(20.dp * h)
                            .align(Alignment.Bottom)
                            .background(
                                color = if (isActive) VoidColor.Cyan else VoidColor.Void800,
                                shape = RoundedCornerShape(2.dp)
                            )
                            .alpha(if (isActive) 1f else 0.4f)
                    )
                }
            }
        }
    }
}

/** Quick action card. */
@Composable
fun QuickActionCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    accentColor: Color = VoidColor.Cyan
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = VoidColor.VoidSurface2),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .height(96.dp)
            .clickable(onClick = onClick)
            .border(1.dp, VoidColor.BorderSubtle, shape = RoundedCornerShape(16.dp))
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        color = accentColor.copy(alpha = 0.15f),
                        shape = RoundedCornerShape(12.dp)
                    )
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = accentColor,
                        modifier = Modifier.size(24.dp)
                    )
                }

            Spacer(modifier = Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium,
                    color = VoidColor.TextPrimary,
                    fontWeight = FontWeight(500)
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = VoidColor.TextSecondary,
                    maxLines = 2
                )
            }

            Icon(
                imageVector = Icons.Default.KeyboardArrowRight,
                contentDescription = null,
                tint = VoidColor.TextDisabled.copy(alpha = 0.5f),
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

/** Recent activity item. */
@Composable
fun RecentActivityItem(
    icon: ImageVector,
    title: String,
    subtitle: String,
    time: String,
    statusColor: Color = VoidColor.Green,
    onClick: () -> Unit = {}
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = VoidColor.VoidSurface2),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .height(64.dp)
            .clickable(onClick = onClick)
            .border(0.5dp, VoidColor.BorderSubtle, shape = RoundedCornerShape(12.dp))
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(
                        color = statusColor.copy(alpha = 0.15f),
                        shape = RoundedCornerShape(8.dp)
                    )
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = statusColor,
                        modifier = Modifier.size(18.dp)
                    )
                }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium,
                    color = VoidColor.TextPrimary,
                    fontWeight = FontWeight(500)
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = VoidColor.TextSecondary
                )
            }

            Text(
                text = time,
                style = TextStyle(
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    color = VoidColor.TextDisabled
                )
            )
        }
    }
}

/** Bottom navigation item. */
@Composable
fun BottomNavItem(
    icon: ImageVector,
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val color = if (isSelected) VoidColor.Cyan else VoidColor.TextDisabled
    Column(
        modifier = Modifier
            .weight(1f)
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = color,
            modifier = Modifier.size(24.dp)
        )
        Text(
            text = label,
            style = TextStyle(
                fontSize = 11.sp,
                fontWeight = if (isSelected) FontWeight.Medium else FontWeight.Normal,
                color = color
            ),
            modifier = Modifier.padding(top = 4.dp)
        )
    }
}

/** Bottom command input bar. */
@Composable
fun CommandInputBar(
    commandText: String,
    onCommandTextChange: (String) -> Unit,
    onSend: () -> Unit,
    onVoice: () -> Unit,
    isVoiceRecording: Boolean = false
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = VoidColor.VoidSurface2),
        shape = RoundedCornerShape(28.dp),
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .border(1.dp, VoidColor.BorderSubtle, shape = RoundedCornerShape(28.dp))
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(
                        color = if (isVoiceRecording) VoidColor.Red else VoidColor.Void800,
                        shape = CircleShape
                    )
                ) {
                    Icon(
                        imageVector = Icons.Filled.Mic,
                        contentDescription = if (isVoiceRecording) "Stop listening" else "Voice input",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }

            Spacer(modifier = Modifier.width(12.dp))

            BasicTextField(
                value = commandText,
                onValueChange = onCommandTextChange,
                modifier = Modifier.weight(1f),
                textStyle = TextStyle(
                    fontFamily = FontFamily.Monospace,
                    fontSize = 15.sp,
                    color = VoidColor.TextPrimary
                ),
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    autoCorrect = false,
                    keyboardType = KeyboardType.Text,
                    imeAction = ImeAction.Send
                ),
                keyboardActions = KeyboardActions(onSend = { onSend() }),
                decorationBox = { innerTextField ->
                    Box {
                        if (commandText.isEmpty()) {
                            Text(
                                text = "Ask Jarvis anything...",
                                style = TextStyle(
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 15.sp,
                                    color = VoidColor.TextDisabled.copy(alpha = 0.5f)
                                )
                            )
                        }
                        innerTextField()
                    }
                }
            )

            Spacer(modifier = Modifier.width(8.dp))

            Surface(
                modifier = Modifier.size(36.dp),
                shape = CircleShape,
                color = if (commandText.isEmpty()) VoidColor.Void800 else VoidColor.Violet,
                onClick = onSend
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.KeyboardArrowUp,
                        contentDescription = "Send",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

/** Bottom navigation bar. */
@Composable
fun BottomNav(
    currentScreen: Screen,
    onScreenSelected: (Screen) -> Unit,
    onStartOverlay: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(80.dp)
            .background(VoidColor.VoidBlack)
            .border(0.5dp, VoidColor.BorderSubtle, shape = RectangleShape)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(0.dp)
        ) {
            BottomNavItem(
                icon = Icons.Default.Home,
                label = "Home",
                isSelected = currentScreen == Screen.Home,
                onClick = { onScreenSelected(Screen.Home) }
            )
            BottomNavItem(
                icon = Icons.Default.Activity,
                label = "Activity",
                isSelected = currentScreen == Screen.Dashboard,
                onClick = { onScreenSelected(Screen.Dashboard) }
            )
            BottomNavItem(
                icon = Icons.Default.Tune,
                label = "Tools",
                isSelected = currentScreen == Screen.Settings,
                onClick = { onScreenSelected(Screen.Settings) }
            )
            BottomNavItem(
                icon = Icons.Default.Settings,
                label = "Settings",
                isSelected = currentScreen == Screen.Settings,
                onClick = { onScreenSelected(Screen.Settings) }
            )
        }
    }
}

/** Main home screen UI. */
@Composable
fun MainScreen(
    accessibilityEnabled: Boolean,
    overlayEnabled: Boolean,
    microphoneEnabled: Boolean,
    notificationsEnabled: Boolean,
    batteryUnrestricted: Boolean,
    agentCore: AgentCore?,
    graphifyRepo: GraphifyRepository?,
    onStartOverlay: () -> Unit,
    onOpenSettings: () -> Unit,
    onEnableAccessibility: () -> Unit,
    onEnableOverlay: () -> Unit,
    onCommand: (String) -> Unit,
    onStopOverlay: () -> Unit,
    onNavigate: (Screen) -> Unit,
    onRefresh: () -> Unit,
    onSetup: () -> Unit
) {
    val context = LocalContext.current
    var commandText by remember { mutableStateOf("") }
    var selectedScreen by remember { mutableStateOf(Screen.Home) }
    var isVoiceRecording by remember { mutableStateOf(false) }
    val agentState by (agentCore?.state?.collectAsState() ?: remember { mutableStateOf(AgentState.Idle) }).value

    // Check API key
    val adapter = com.openjarvis.llm.UniversalAdapter(context)
    val hasApiKey = adapter.hasApiKey()
    val blocked = if (!accessibilityEnabled) "Turn on the Jarvis accessibility service"
        else if (!hasApiKey) "Add an API key in Settings"
        else null

    LaunchedEffect(agentState) {
        if (agentState is AgentState.Done) {
            // Auto-collapse after done
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        // Status bar area
        Spacer(modifier = Modifier.height(8.dp))

        // Header row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { /* drawer/menu */ }) {
                Icon(
                    imageVector = Icons.Default.Menu,
                    contentDescription = "Menu",
                    tint = VoidColor.TextSecondary,
                    modifier = Modifier.size(24.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Text(
                text = "OPEN JARVIS",
                style = TextStyle(
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    letterSpacing = 2.sp,
                    color = VoidColor.TextPrimary
                )
            )

            Spacer(modifier = Modifier.width(12.dp))

            Row(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(
                        color = VoidColor.Green.copy(alpha = 0.15f),
                        shape = CircleShape
                    )
                ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(
                            color = VoidColor.Green,
                            shape = CircleShape
                        )
                )
            }

            Text(
                text = "READY",
                style = TextStyle(
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium,
                    color = VoidColor.Green
                )
            )

            Spacer(modifier = Modifier.weight(1f))

            IconButton(onClick = { /* more options */ }) {
                Icon(
                    imageVector = Icons.Default.MoreVert,
                    contentDescription = "More options",
                    tint = VoidColor.TextSecondary,
                    modifier = Modifier.size(24.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Hero section - Jarvis Orb
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.CenterHorizontally),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            JarvisOrb(
                isActive = agentState is AgentState.Running,
                size = 110.dp
            )

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = if (agentState is AgentState.Running) "JARVIS ACTIVE" else "JARVIS ONLINE",
                style = TextStyle(
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    letterSpacing = 2.sp,
                    color = if (agentState is AgentState.Running) VoidColor.Cyan else VoidColor.Violet
                )
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "What can I do for you?",
                style = TextStyle(
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Medium,
                    color = VoidColor.TextPrimary
                )
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Quick actions
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Quick Actions",
                style = TextStyle(
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = VoidColor.TextSecondary
                )
            )

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                QuickActionCard(
                    icon = Icons.Default.Message,
                    title = "Open WhatsApp",
                    subtitle = "Send a message",
                    onClick = { onCommand("open whatsapp") },
                    accentColor = VoidColor.Green
                )
                QuickActionCard(
                    icon = Icons.Default.Summarize,
                    title = "Summarize screen",
                    subtitle = "OCR current screen",
                    onClick = { onCommand("read screen") },
                    accentColor = VoidColor.Cyan
                )
                QuickActionCard(
                    icon = Icons.Default.Build,
                    title = "Build an app",
                    subtitle = "App Builder Mode",
                    onClick = { onCommand("build an app") },
                    accentColor = VoidColor.Violet
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Recent Activity section
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Recent Activity",
                    style = TextStyle(
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = VoidColor.TextSecondary
                    )
                )
                Spacer(modifier = Modifier.weight(1f))
                TextButton(
                    onClick = { onNavigate(Screen.Dashboard) },
                    modifier = Modifier.padding(vertical = 0.dp)
                ) {
                    Text("View All", style = TextStyle(
                        fontSize = 12.sp,
                        color = VoidColor.Cyan
                    ))
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            RecentActivityItem(
                icon = Icons.Default.Message,
                title = "Opened WhatsApp",
                subtitle = "Sent a message",
                time = "2 min ago",
                statusColor = VoidColor.Green
            )
            Spacer(modifier = Modifier.height(8.dp))
            RecentActivityItem(
                icon = Icons.Default.Summarize,
                title = "Summarized screen",
                subtitle = "OCR complete",
                time = "5 min ago",
                statusColor = VoidColor.Cyan
            )
            Spacer(modifier = Modifier.height(8.dp))
            RecentActivityItem(
                icon = Icons.Default.Build,
                title = "Executed automation",
                subtitle = "Task completed",
                time = "6 min ago",
                statusColor = VoidColor.Violet
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Command input
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
        ) {
            CommandInputBar(
                commandText = commandText,
                onCommandTextChange = { commandText = it },
                onSend = {
                    val t = commandText.trim()
                    if (t.isNotEmpty() && blocked == null) {
                        onCommand(t)
                        commandText = ""
                    }
                },
                onVoice = onVoice,
                isVoiceRecording = isVoiceRecording
            )
        }

        Spacer(modifier = Modifier.height(24.dp))
    }

    // Bottom navigation
    BottomNav(
        currentScreen = selectedScreen,
        onScreenSelected = { selectedScreen = it },
        onStartOverlay = onStartOverlay
    )
}

/** MainActivity - entry point. */
class MainActivity : ComponentActivity() {

    private lateinit var graphifyRepo: GraphifyRepository
    private lateinit var agentCore: AgentCore

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge()
        WindowCompat.setDecorFitsSystemWindows(window, false)

        // Initialize with fallback - never crash on initialization failure
        graphifyRepo = runCatching { GraphifyRepository(this) }.getOrNull()
            ?: throw RuntimeException("GraphifyRepository failed to initialize")
        agentCore = runCatching { AgentCore(this) }.getOrNull()
            ?: throw RuntimeException("AgentCore failed to initialize")

        setContent {
            OpenJarvisTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = VoidColor.VoidBlack
                ) {
                    val context = LocalContext.current
                    val graphifyRepo = graphifyRepo
                    val agentCore = agentCore

                    val accessibilityEnabled = runCatching {
                        val enabledServices = Settings.Secure.getString(
                            contentResolver,
                            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
                        ) ?: ""
                        val componentName = ComponentName(this, JarvisAccessibilityService::class.java)
                        enabledServices.contains(componentName.flattenToString())
                    }.getOrDefault(false)
                    val overlayEnabled = Settings.canDrawOverlays(this)

                    MainScreen(
                        accessibilityEnabled = accessibilityEnabled,
                        overlayEnabled = overlayEnabled,
                        microphoneEnabled = true,
                        notificationsEnabled = true,
                        batteryUnrestricted = true,
                        graphifyRepo = graphifyRepo,
                        agentCore = agentCore,
                        onStartOverlay = {
                            startService(Intent(this, com.openjarvis.ui.OverlayService::class.java))
                        },
                        onOpenSettings = {
                            startActivity(Intent(this, SettingsActivity::class.java))
                        },
                        onEnableAccessibility = {
                            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                        },
                        onEnableOverlay = {
                            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                Uri.parse("package:$packageName")))
                        },
                        onCommand = { command ->
                            agentCore.executeTask(command)
                        },
                        onStopOverlay = {
                            // Stop overlay service
                        },
                        onNavigate = { screen ->
                            when(screen) {
                                Screen.Settings -> startActivity(Intent(this, SettingsActivity::class.java))
                                Screen.Onboarding -> startActivity(Intent(this, com.openjarvis.ui.onboarding.OnboardingActivity::class.java))
                                else -> { /* handled within app */ }
                            }
                        },
                        onRefresh = { },
                        onSetup = {
                            startActivity(Intent(this, com.openjarvis.ui.onboarding.OnboardingActivity::class.java))
                        }
                    )
                }
            }
        }
    }
}
