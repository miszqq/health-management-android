package com.health.monitor

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.health.monitor.ui.navigation.AppNavigation
import com.health.monitor.ui.theme.HealthMonitorTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as HealthApp
        setContent {
            HealthMonitorTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    AppNavigation(app)
                }
            }
        }
    }
}
