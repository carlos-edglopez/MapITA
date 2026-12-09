package com.roblex.mapita

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import com.roblex.mapita.data.repository.SettingsRepository
import com.roblex.mapita.ui.MapItaApp
import com.roblex.mapita.ui.theme.MapITATheme

// AppCompatActivity (not ComponentActivity): AppCompatDelegate.setApplicationLocales only
// recreates the screen with the new language on API 29-32 when the activity extends it.
class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        SettingsRepository(this).applySavedThemeMode()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MapITATheme {
                MapItaApp()
            }
        }
    }
}
