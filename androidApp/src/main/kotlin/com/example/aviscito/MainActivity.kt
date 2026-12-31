package com.example.aviscito

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.tooling.preview.Preview
import com.example.aviscito.features.profile.LocalProfileContent
import com.example.aviscito.reminders.RemindersPanel

class MainActivity : ComponentActivity() {
    private val pillApp get() = application as PillTrackerApp

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        pillApp.reminders.watchSchedules()

        setContent {
            CompositionLocalProvider(LocalProfileContent provides { RemindersPanel(pillApp.reminders) }) {
                App(database = pillApp.database)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        pillApp.reminders.onForeground()
    }
}

@Preview
@Composable
fun AppAndroidPreview() {
    App()
}
