package com.openjarvis.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.openjarvis.intelligence.ClipboardIntelligence
import com.openjarvis.ui.components.EmptyState
import com.openjarvis.ui.components.VoidCard
import com.openjarvis.ui.components.VoidTopBar
import com.openjarvis.ui.theme.VoidColor

@Composable
fun ClipboardScreen(context: Context, onBack: () -> Unit) {
    val clipboard = remember { ClipboardIntelligence(context) }
    var content by remember { mutableStateOf<ClipboardIntelligence.ClipboardContent?>(null) }
    var rawText by remember { mutableStateOf<String?>(null) }
    var status by remember { mutableStateOf<String?>(null) }

    fun refresh() {
        status = null
        runCatching {
            rawText = clipboard.read()
            content = clipboard.analyze()
        }.onFailure { error ->
            status = error.message ?: "Clipboard access was denied"
            rawText = null
            content = null
        }
    }

    androidx.compose.runtime.LaunchedEffect(Unit) { refresh() }

    Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        VoidTopBar("Clipboard Intelligence", status = "LOCAL", onBack = onBack)
        status?.let {
            VoidCard { Text(it, modifier = Modifier.padding(14.dp), color = VoidColor.Cyan) }
        }
        when (val value = content) {
            null, ClipboardIntelligence.ClipboardContent.Empty -> {
                VoidCard { EmptyState("Clipboard empty", "Copy text in another app, then return and refresh.") }
            }
            else -> {
                VoidCard {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(value.typeName(), style = MaterialTheme.typography.titleMedium, color = VoidColor.TextPrimary)
                        Text(value.preview(), style = MaterialTheme.typography.bodyMedium, color = VoidColor.TextSecondary)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = {
                                runCatching {
                                    clipboard.write(rawText.orEmpty())
                                    status = "Copied to clipboard"
                                    refresh()
                                }.onFailure { status = it.message ?: "Copy failed" }
                            }) { Text("Copy") }
                            OutlinedButton(onClick = { refresh() }) { Text("Refresh") }
                        }
                        val actionIntent = when (value) {
                            is ClipboardIntelligence.ClipboardContent.Url ->
                                Intent(Intent.ACTION_VIEW, Uri.parse(value.url))
                            is ClipboardIntelligence.ClipboardContent.Email ->
                                Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:${value.address}"))
                            is ClipboardIntelligence.ClipboardContent.PhoneNumber ->
                                Intent(Intent.ACTION_DIAL, Uri.parse("tel:${value.number}"))
                            else -> null
                        }
                        if (actionIntent != null) {
                            OutlinedButton(onClick = {
                                runCatching {
                                    actionIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    context.startActivity(actionIntent)
                                }.onFailure { status = "No installed app can handle this content." }
                            }) {
                                Text(
                                    when (value) {
                                        is ClipboardIntelligence.ClipboardContent.Url -> "Open link"
                                        is ClipboardIntelligence.ClipboardContent.Email -> "Compose email"
                                        else -> "Open dialer"
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun ClipboardIntelligence.ClipboardContent.typeName(): String = when (this) {
    is ClipboardIntelligence.ClipboardContent.Url -> "URL"
    is ClipboardIntelligence.ClipboardContent.Email -> "Email"
    is ClipboardIntelligence.ClipboardContent.PhoneNumber -> "Phone number"
    is ClipboardIntelligence.ClipboardContent.LongText -> "Long text"
    is ClipboardIntelligence.ClipboardContent.ShortText -> "Text"
    ClipboardIntelligence.ClipboardContent.Empty -> "Empty"
}

private fun ClipboardIntelligence.ClipboardContent.preview(): String = when (this) {
    is ClipboardIntelligence.ClipboardContent.Url -> url
    is ClipboardIntelligence.ClipboardContent.Email -> address
    is ClipboardIntelligence.ClipboardContent.PhoneNumber -> number
    is ClipboardIntelligence.ClipboardContent.LongText -> preview
    is ClipboardIntelligence.ClipboardContent.ShortText -> text
    ClipboardIntelligence.ClipboardContent.Empty -> ""
}
