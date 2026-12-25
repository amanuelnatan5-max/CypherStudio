package com.project365

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        AndroidServices.initialize(applicationContext)
        setContent {
            Project365App(isWindowFocused = true)
        }
    }
}
