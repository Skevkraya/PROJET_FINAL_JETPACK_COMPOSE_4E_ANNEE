package com.esgi.sounddeck

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.esgi.sounddeck.ui.navigation.SoundDeckApp
import com.esgi.sounddeck.ui.theme.SoundDeckTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SoundDeckTheme {
                SoundDeckApp()
            }
        }
    }
}