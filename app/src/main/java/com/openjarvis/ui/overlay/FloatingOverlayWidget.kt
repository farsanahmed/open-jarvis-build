package com.openjarvis.ui.overlay

import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Build
import android.view.Gravity
import android.view.WindowManager
import android.widget.FrameLayout
import androidx.activity.compose.setContent
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.openjarvis.ui.theme.OpenJarvisTheme
import com.openjarvis.ui.theme.VoidColor

class FloatingOverlayWidget(private val context: Context) {
    private var windowManager: WindowManager? = null
    private var view: FrameLayout? = null
    private var isExpanded = false

    fun show() {
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            else
                WindowManager.LayoutParams.TYPE_PHONE,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON,
            PixelFormat.TRANSLUCENT
        )
        params.gravity = Gravity.START or Gravity.TOP
        params.x = 24
        params.y = 24

        windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        view = FrameLayout(context)
        view!!.layoutParams = params

        context.applicationContext.startService(
            Intent(context.applicationContext, OverlayService::class.java)
        )

        setContent(expandableOverlay())

        windowManager?.addView(view, params)
    }

    fun hide() {
        view?.let { windowManager?.removeView(it) }
        view = null
        windowManager = null
    }

    fun isShowing(): Boolean = view != null

    private fun setContent(content: @Composable () -> Unit) {
        view?.removeAllViews()
        val composeView = androidx.compose.ui.platform.ComposeView(context)
        composeContext = context
        composeView.setContent {
            OpenJarvisTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = VoidColor.VoidDeep
                ) {
                    content()
                }
            }
        }
        view?.addView(composeView)
    }

    private var composeContext: Context? = null

    private fun expandableOverlay() = with(composeContext ?: context) {
        var expanded by remember { mutableStateOf(isExpanded) }
        var commandText by remember { mutableStateOf("") }
        var voiceRecording by remember { mutableStateOf(false) }
        var agentState by remember { mutableStateOf("Idle") }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .height(if (expanded) 420.dp else 56.dp)
                .clip(RoundedCornerShape(if (expanded) 20.dp else 28.dp))
                .background(VoidColor.VoidSurface)
                .border(1.dp, VoidColor.BorderGlow.copy(alpha = 0.3f), shape = RoundedCornerShape(if (expanded) 20.dp else 28.dp))
                .clickable { expanded = !expanded }
        ) {
            // Header row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Orb
                JarvisOrbOverlay(
                    isActive = agentState == "Running",
                    size = 48.dp
                )

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Jarvis",
                        style = TextStyle(
                            fontFamily = FontFamily.Monospace,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = VoidColor.TextPrimary
                        )
                    )
                    Text(
                        text = if (agentState == "Running") "Processing..." else "Ready",
                        style = TextStyle(
                            fontSize = 11.sp,
                            color = VoidColor.TextSecondary
                        )
                    )
                }

                Spacer(modifier = Modifier.weight(1f))

                IconButton(onClick = { isExpanded = false }) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close",
                        tint = VoidColor.TextSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            if (expanded) {
                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "How can I help?",
                    style = TextStyle(
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Medium,
                        color = VoidColor.TextPrimary
                    )
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Command input
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(VoidColor.VoidSurface2)
                        .border(1.dp, VoidColor.BorderSubtle, shape = RoundedCornerShape(24.dp))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        BasicTextField(
                            value = commandText,
                            onValueChange = { commandText = it },
                            modifier = Modifier.weight(1f),
                            textStyle = TextStyle(
                                fontFamily = FontFamily.Monospace,
                                fontSize = 14.sp,
                                color = VoidColor.TextPrimary
                            ),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                            keyboardActions = KeyboardActions(onSend = {}),
                            decorationBox = { inner ->
                                Box {
                                    if (commandText.isEmpty()) {
                                        Text(
                                            text = "Ask something...",
                                            style = TextStyle(
                                                fontSize = 14.sp,
                                                color = VoidColor.TextDisabled.copy(alpha = 0.5f)
                                            )
                                        )
                                    }
                                    inner()
                                }
                            }
                        )

                        Spacer(modifier = Modifier.width(8.dp))

                        IconButton(
                            onClick = { /* voice */ },
                            enabled = commandText.isNotEmpty()
                        ) {
                            Icon(
                                imageVector = Icons.Filled.KeyboardArrowUp,
                                contentDescription = "Send",
                                tint = VoidColor.Violet,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        IconButton(onClick = { voiceRecording = !voiceRecording }) {
                            Icon(
                                imageVector = Icons.Filled.Mic,
                                contentDescription = if (voiceRecording) "Stop listening" else "Voice input",
                                tint = if (voiceRecording) VoidColor.Red else VoidColor.TextSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Quick actions row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QuickOverlayAction(
                        icon = Icons.Default.CameraAlt,
                        label = "Screen",
                        onClick = {}
                    )
                    QuickOverlayAction(
                        icon = Icons.Default.Image,
                        label = "Photo",
                        onClick = {}
                    )
                    QuickOverlayAction(
                        icon = Icons.Default.Settings,
                        label = "Settings",
                        onClick = {}
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    QuickOverlayAction(
                        icon = Icons.Default.MoreVert,
                        label = "More",
                        onClick = {}
                    )
                }
            }
        }
    }
}

/** Small overlay button with icon. */
@Composable
fun QuickOverlayAction(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit
) {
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
            tint = VoidColor.TextSecondary,
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = label,
            style = TextStyle(
                fontSize = 10.sp,
                color = VoidColor.TextSecondary
            ),
            modifier = Modifier.padding(top = 4.dp)
        )
    }
}

/** Jarvis Orb for floating overlay. */
@Composable
fun JarvisOrbOverlay(
    isActive: Boolean = false,
    size: Dp = 48.dp
) {
    val pulse by rememberInfiniteTransition(label = "orb_overlay").animateFloat(
        initialValue = 0.8f,
        targetValue = 1.2f,
        animationSpec = infiniteRepeatable(
            animation = tween(2500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orb_overlay_pulse"
    )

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
}
