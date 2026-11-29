package com.openjarvis.ui.screens

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.media.projection.MediaProjectionManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import com.openjarvis.ui.components.EmptyState
import com.openjarvis.ui.components.VoidCard
import com.openjarvis.ui.components.VoidTopBar
import com.openjarvis.ui.theme.VoidColor
import com.openjarvis.vision.ScreenshotCapture
import com.openjarvis.vision.VisionModule
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun VisionScreen(context: Context, onBack: () -> Unit) {
    val scope = rememberCoroutineScope()
    val capture = remember { ScreenshotCapture.getInstance(context.applicationContext) }
    val vision = remember { VisionModule.getInstance(context.applicationContext) }
    var result by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var status by remember { mutableStateOf<String?>(null) }
    var isLoading by remember { mutableStateOf(false) }

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { activityResult ->
        error = null
        result = null
        status = null
        val projectionIntent = activityResult.data
        if (activityResult.resultCode != Activity.RESULT_OK || projectionIntent == null) {
            error = "Screen capture was cancelled. Tap Capture screen to try again."
            return@rememberLauncherForActivityResult
        }
        scope.launch {
            isLoading = true
            try {
                val manager = context.getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
                val projection = manager.getMediaProjection(activityResult.resultCode, projectionIntent)
                    ?: throw IllegalStateException("Android did not grant screen capture")
                capture.initialize(projection)
                delay(750)
                val bitmap = capture.capture() ?: throw IllegalStateException("No screen frame was available. Try again.")
                try {
                    val extracted = vision.extractText(bitmap)
                    result = extracted.ifBlank { "No readable text was detected on this screen." }
                } finally {
                    bitmap.recycle()
                }
            } catch (exception: Exception) {
                error = exception.message ?: "Screen capture or OCR failed"
            } finally {
                isLoading = false
            }
        }
    }

    Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        VoidTopBar("Screen Vision", status = if (isLoading) "READING" else "OCR", onBack = onBack)
        VoidCard {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Android asks for consent before Jarvis can capture the screen. OCR runs on the captured image.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = VoidColor.TextSecondary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        enabled = !isLoading,
                        onClick = {
                            error = null
                            result = null
                            status = null
                            val manager = context.getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
                            launcher.launch(manager.createScreenCaptureIntent())
                        }
                    ) { Text("Capture screen") }
                    if (isLoading) CircularProgressIndicator()
                }
            }
        }
        error?.let {
            VoidCard { Text(it, modifier = Modifier.padding(14.dp), color = VoidColor.Red) }
        }
        status?.let {
            VoidCard { Text(it, modifier = Modifier.padding(14.dp), color = VoidColor.Green) }
        }
        result?.let { text ->
            VoidCard {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Extracted text", style = MaterialTheme.typography.titleMedium, color = VoidColor.TextPrimary)
                    Text(text, style = MaterialTheme.typography.bodyMedium, color = VoidColor.TextSecondary)
                    OutlinedButton(onClick = {
                        runCatching {
                            val manager = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            manager.setPrimaryClip(ClipData.newPlainText("Jarvis OCR", text))
                            status = "OCR text copied to clipboard"
                        }.onFailure { error = it.message ?: "Clipboard access failed" }
                    }) { Text("Copy OCR text") }
                }
            }
        }
        if (result == null && error == null && !isLoading) {
            VoidCard { EmptyState("No capture yet", "Grant screen capture to extract visible text with ML Kit OCR.") }
        }
    }
}
