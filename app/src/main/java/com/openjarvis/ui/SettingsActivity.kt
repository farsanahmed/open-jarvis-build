package com.openjarvis.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.openjarvis.ui.theme.OpenJarvisTheme
import com.openjarvis.ui.theme.VoidColor

class SettingsActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            OpenJarvisTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = VoidColor.VoidBlack
                ) {
                    SettingsScreen(
                        onNavigateBack = { finish() },
                        onSaveProvider = { name, baseUrl, apiKey, model ->
                            com.openjarvis.llm.UniversalAdapter(this@SettingsActivity)
                                .saveSettings(name, baseUrl, apiKey, model)
                        }
                    )
                }
            }
        }
    }
}
