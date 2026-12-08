package com.roblex.mapita

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.roblex.mapita.ui.MapItaApp
import com.roblex.mapita.ui.theme.MapITATheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MapITATheme {
                MapItaApp()
            }
        }
    }
}
