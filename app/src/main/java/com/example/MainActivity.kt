package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.ai.configureAppCheck
import com.example.ui.BydCockpitApp
import com.example.ui.theme.BydCockpitTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Mandatory Firebase App Check wiring with launch intent before any UI or ViewModel
        configureAppCheck(this, intent)

        // STEP 2: Edge-to-edge cockpit UI (animated Day/Night theme driven by BydCockpitApp)
        enableEdgeToEdge()
        setContent {
            BydCockpitApp()
        }
    }
}
