package com.example.aviscito.features.profile

import androidx.compose.runtime.Composable
import com.example.aviscito.theme.EmptyPanel
import com.example.aviscito.theme.PageHeading
import com.example.aviscito.theme.ScreenList

@Composable
fun ProfileScreen() {
    ScreenList {
        item { PageHeading("Profile", "About Aviscito") }
        item {
            EmptyPanel("Local medication log", "Your pill schedules and dose history are stored on this device.")
        }
    }
}
