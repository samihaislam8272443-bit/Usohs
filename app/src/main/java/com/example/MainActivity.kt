package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.prefs.ThemePreferences
import com.example.ui.AppNavigation
import com.example.ui.theme.CircleBookTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val prefs = remember { ThemePreferences(applicationContext) }
            val scope = rememberCoroutineScope()
            val systemDark = isSystemInDarkTheme()
            val darkTheme by prefs.isDarkMode.collectAsStateWithLifecycle(initialValue = systemDark)

            CircleBookTheme(darkTheme = darkTheme) {
                AppNavigation(
                    isDarkTheme = darkTheme,
                    onToggleDarkTheme = { enabled ->
                        scope.launch { prefs.setDarkMode(enabled) }
                    }
                )
            }
        }
    }
}
