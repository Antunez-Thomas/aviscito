package com.example.aviscito.features.profile

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import com.example.aviscito.theme.EmptyPanel
import com.example.aviscito.theme.PageHeading
import com.example.aviscito.theme.ScreenList

val LocalProfileContent = staticCompositionLocalOf<(@Composable () -> Unit)?> { null }

@Composable
fun ProfileScreen() {
    val platformContent = LocalProfileContent.current
    ScreenList {
        item { PageHeading("Profile", "About Aviscito") }
        if (platformContent != null) item { platformContent() }
        item {
            EmptyPanel("Local medication log", "Your pill schedules and dose history are stored on this device.")
        }
    }
}
