package com.openjarvis.ui.dashboard

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Task
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.openjarvis.graphify.GraphifyRepository
import com.openjarvis.graphify.nodes.AppNode
import com.openjarvis.graphify.nodes.TaskNode
import com.openjarvis.ui.theme.OpenJarvisTheme
import com.openjarvis.ui.theme.VoidColor
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    onStartOverlay: () -> Unit,
    onOpenSettings: () -> Unit,
    graphifyRepo: GraphifyRepository,
    modifier: Modifier = Modifier
) {
    var recentTasks by remember { mutableStateOf<List<TaskNode>>(emptyList()) }
    var mostUsedApps by remember { mutableStateOf<List<AppNode>>(emptyList()) }

    var heroAlpha by remember { mutableFloatStateOf(0f) }
    var statsAlpha by remember { mutableFloatStateOf(0f) }
    var tasksAlpha by remember { mutableFloatStateOf(0f) }
    var appsAlpha by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(Unit) {
        recentTasks = graphifyRepo.getRecentTasks(10)
        mostUsedApps = graphifyRepo.getMostUsedApps(4)
    }

    LaunchedEffect(Unit) {
        heroAlpha = 1f
        delay(150)
        statsAlpha = 1f
        delay(150)
        tasksAlpha = 1f
        delay(200)
        appsAlpha = 1f
    }

    val scrollState = rememberScrollState()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(VoidColor.VoidBlack)
    ) {
        OrbBackground()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .verticalScroll(scrollState)
                .padding(horizontal = 24.dp)
        ) {
            Spacer(modifier = Modifier.height(56.dp))

            HeroSection()

            Spacer(modifier = Modifier.height(24.dp))

            StatsRow(
                taskCount = recentTasks.size,
                alpha = statsAlpha
            )

            Spacer(modifier = Modifier.height(32.dp))

            QuickAppsSection(apps = mostUsedApps, alpha = appsAlpha)

            Spacer(modifier = Modifier.height(32.dp))

            RecentTasksSection(tasks = recentTasks, alpha = tasksAlpha)

            Spacer(modifier = Modifier.height(48.dp))
        }

        BottomNavBar(
            onSettingsClick = onOpenSettings,
            modifier = Modifier.fillMaxWidth().align(Alignment.BottomCenter)
                .padding(bottom = 32.dp)
        )
    }
}

@Composable
private fun OrbBackground() {
    val infiniteTransition = rememberInfiniteTransition(label = "orb")

    val offsetY by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = -20f,
        animationSpec = infiniteRepeatable(
            animation = tween(8000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orb_y"
    )

    Canvas(modifier = Modifier.fillMaxSize()) {
        val center = Offset(size.width / 2, 150.dp.toPx() + offsetY.dp.toPx())
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    VoidColor.Violet.copy(alpha = 0.08f),
                    VoidColor.Cyan.copy(alpha = 0.04f),
                    Color.Transparent
                ),
                center = center,
                radius = 260.dp.toPx()
            ),
            center = center,
            radius = 260.dp.toPx()
        )
    }
}

@Composable
private fun HeroSection() {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = VoidColor.VoidSurface,
            border = BorderStroke(1.dp, VoidColor.BorderGlow.copy(alpha = 0.3f)),
            modifier = Modifier.fillMaxWidth().height(120.dp)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(VoidColor.Cyan.copy(alpha = 0.15f), shape = CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.SmartScreen,
                            contentDescription = null,
                            tint = VoidColor.Cyan,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column {
                        Text(
                            text = "Jarvis is Ready",
                            style = TextStyle(
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = VoidColor.TextPrimary
                            )
                        )
                        Text(
                            text = "Say something or type a command",
                            style = TextStyle(
                                fontSize = 12.sp,
                                color = VoidColor.TextSecondary
                            )
                        )
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    OutlinedButton(
                        onClick = { /* handled by parent */ },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Mic,
                            contentDescription = "Voice",
                            tint = VoidColor.Violet,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Today",
                style = TextStyle(
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = VoidColor.TextSecondary
                )
            )

            Text(
                text = "3 tasks completed",
                style = TextStyle(
                    fontSize = 11.sp,
                    color = VoidColor.TextDisabled
                )
            )
        }
    }
}

@Composable
private fun StatsRow(
    taskCount: Int,
    alpha: Float
) {
    Column(modifier = Modifier.alpha(alpha)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            StatCard(
                count = taskCount,
                label = "Tasks Today",
                icon = Icons.Default.Task,
                color = VoidColor.Cyan,
                modifier = Modifier.weight(1f)
            )
            StatCard(
                count = 4,
                label = "Apps Used",
                icon = Icons.Default.Smartphone,
                color = VoidColor.Violet,
                modifier = Modifier.weight(1f)
            )
            StatCard(
                count = 0,
                label = "Patterns",
                icon = Icons.Default.Memory,
                color = VoidColor.Amber,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun StatCard(
    count: Int,
    label: String,
    icon: ImageVector,
    color: Color = VoidColor.Cyan,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .height(96.dp)
            .weight(1f),
        shape = RoundedCornerShape(16.dp),
        color = VoidColor.VoidSurface,
        border = BorderStroke(0.5dp, VoidColor.BorderSubtle)
    ) {
        Column(
            modifier = Modifier.padding(16.dp).fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier.size(36.dp).clip(RoundedCornerShape(10.dp))
                    .background(color = color.copy(alpha = 0.15f))
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = color,
                    modifier = Modifier.size(20.dp).align(Alignment.Center)
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = count.toString(),
                style = TextStyle(
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 24.sp,
                    color = VoidColor.TextPrimary
                )
            )
            Text(
                text = label,
                style = TextStyle(
                    fontFamily = FontFamily.Default,
                    fontWeight = FontWeight(400),
                    fontSize = 11.sp,
                    color = VoidColor.TextSecondary
                )
            )
        }
    }
}

@Composable
private func RecentTasksSection(tasks: List<TaskNode>, alpha: Float) {
    Column(modifier = Modifier.alpha(alpha)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "RECENT ACTIVITY",
                style = TextStyle(
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    letterSpacing = 2.sp,
                    color = VoidColor.TextDisabled
                )
            )
            Text(
                text = "See All",
                style = TextStyle(
                    fontFamily = FontFamily.Default,
                    fontWeight = FontWeight.Medium,
                    fontSize = 12.sp,
                    color = VoidColor.Violet
                )
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (tasks.isEmpty()) {
            Text(
                text = "No recent activity yet.",
                style = TextStyle(
                    fontFamily = FontFamily.Default,
                    fontWeight = FontWeight(400),
                    fontSize = 13.sp,
                    color = VoidColor.TextDisabled
                )
            )
        } else {
            tasks.take(6).forEachIndexed { index, task ->
                TaskCard(task = task, index = index)
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun TaskCard(task: TaskNode, index: Int) {
    val isSuccess = task.result.contains("Opened") || task.result.contains("Success")
    val outcomeColor = if (isSuccess) VoidColor.Green else VoidColor.Red

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(60.dp),
        shape = RoundedCornerShape(16.dp),
        color = VoidColor.VoidSurface2,
        border = BorderStroke(0.5dp, VoidColor.BorderSubtle)
    ) {
        Row(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .fillMaxHeight()
                    .background(
                        color = outcomeColor,
                        shape = RoundedCornerShape(start = 8.dp, end = 8.dp)
                    )
                ) { }

            Column(
                modifier = Modifier.weight(1f).padding(horizontal = 12.dp),
                verticalArrangement = Arrangement.Center
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = task.command,
                        style = TextStyle(
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp,
                            color = VoidColor.TextPrimary
                        ),
                        maxLines = 1
                    )
                    Text(
                        text = formatRelativeTime(task.timestamp),
                        style = TextStyle(
                            fontFamily = FontFamily.Default,
                            fontSize = 10.sp,
                            color = VoidColor.TextDisabled
                        )
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .width(8.dp)
                            .height(8.dp)
                            .clip(CircleShape)
                            .background(outcomeColor)
                    ) { }

                    Spacer(modifier = Modifier.width(6.dp))

                    Text(
                        text = "System App",
                        style = TextStyle(
                            fontFamily = FontFamily.Default,
                            fontSize = 10.sp,
                            color = VoidColor.TextDisabled
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickAppsSection(apps: List<AppNode>, alpha: Float) {
    Column(modifier = Modifier.alpha(alpha)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "QUICK APPS",
                style = TextStyle(
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    letterSpacing = 2.sp,
                    color = VoidColor.TextDisabled
                )
            )
            Text(
                text = "See All",
                style = TextStyle(
                    fontFamily = FontFamily.Default,
                    fontWeight = FontWeight.Medium,
                    fontSize = 12.sp,
                    color = VoidColor.Violet
                )
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth().height(160.dp)
        ) {
            items(items = apps) { app ->
                AppTile(app = app)
            }
        }
    }
}

@Composable
private fun AppTile(app: AppNode) {
    val colors = listOf(VoidColor.Violet, VoidColor.Cyan, VoidColor.Green, VoidColor.Amber)
    val colorIndex = Math.abs(app.packageName.hashCode()) % colors.size
    val bgColor = colors[colorIndex]

    Card(
        modifier = Modifier.aspectRatio(1f),
        shape = RoundedCornerShape(16.dp),
        color = VoidColor.VoidSurface,
        border = BorderStroke(0.5dp, VoidColor.BorderSubtle)
    ) {
        Column(
            modifier = Modifier.padding(12.dp).fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier.size(32.dp).clip(RoundedCornerShape(10.dp))
                    .background(bgColor.copy(alpha = 0.15f))
            ) {
                AppInitialBadge(label = app.label)
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = app.label,
                style = TextStyle(
                    fontFamily = FontFamily.Default,
                    fontWeight = FontWeight.Medium,
                    fontSize = 12.sp,
                    color = VoidColor.TextPrimary
                ),
                maxLines = 1,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun BottomNavBar(
    onSettingsClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = VoidColor.VoidDeep
    ) {
        Column {
            HorizontalDivider(
                modifier = Modifier.fillMaxWidth(),
                thickness = 0.5dp,
                color = VoidColor.BorderSubtle
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                BottomNavItem(
                    icon = Icons.Default.Home,
                    label = "Home",
                    isSelected = true,
                    onClick = { /* Home */ }
                )
                BottomNavItem(
                    icon = Icons.Default.Activity,
                    label = "Tasks",
                    isSelected = false,
                    onClick = { /* Dashboard */ }
                )
                BottomNavItem(
                    icon = Icons.Default.Settings,
                    label = "Tools",
                    isSelected = false,
                    onClick = onSettingsClick
                )
                BottomNavItem(
                    icon = Icons.Default.Settings,
                    label = "Settings",
                    isSelected = false,
                    onClick = onSettingsClick
                )
            }
        }
    }
}

private fun formatRelativeTime(timestamp: Long): String {
    val diff = System.currentTimeMillis() - timestamp
    val minutes = diff / 60000
    return when {
        minutes < 1 -> "now"
        minutes < 60 -> "${minutes}m"
        else -> "${minutes / 60}h"
    }
}
