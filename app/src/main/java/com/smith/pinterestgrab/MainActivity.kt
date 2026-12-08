package com.smith.pinterestgrab

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.smith.pinterestgrab.prefs.ThemeMode
import com.smith.pinterestgrab.ui.AppRoot
import com.smith.pinterestgrab.ui.theme.PinterestGrabTheme
import com.smith.pinterestgrab.vm.MainViewModel

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: MainViewModel = viewModel()
            val state by viewModel.state.collectAsStateWithLifecycle()
            val systemDark = isSystemInDarkTheme()
            val dark = when (state.settings.themeMode) {
                ThemeMode.SYSTEM -> systemDark
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            PinterestGrabTheme(
                darkTheme = dark,
                dynamicColor = state.settings.dynamicColor
            ) {
                AppRoot(viewModel)
            }
        }
    }
}
