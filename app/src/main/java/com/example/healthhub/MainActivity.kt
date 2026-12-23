package com.example.healthhub

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.*
import androidx.compose.ui.graphics.toArgb
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.healthhub.di.HealthApp
import com.example.healthhub.ui.screens.main.MainScreen
import com.example.healthhub.ui.screens.main.MainViewModel
import com.example.healthhub.ui.screens.privacy.PrivacyScreen
import com.example.healthhub.ui.theme.BackgroundDark
import com.example.healthhub.ui.theme.BackgroundLight
import com.example.healthhub.ui.theme.HealthHubTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(BackgroundLight.toArgb(), BackgroundDark.toArgb()),
        )
        val container = (application as HealthApp).container
        val rationale = intent.action == "androidx.health.ACTION_SHOW_PERMISSIONS_RATIONALE" ||
            intent.action == Intent.ACTION_VIEW_PERMISSION_USAGE
        setContent {
            HealthHubTheme {
                Surface {
                    if (rationale) PrivacyScreen()
                    else MainScreen(viewModel(factory = viewModelFactory { initializer { MainViewModel(container) } }), container)
                }
            }
        }
    }
}
