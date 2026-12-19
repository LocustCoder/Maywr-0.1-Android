package com.maywr.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.viewmodel.compose.viewModel
import com.maywr.app.ui.AppViewModel
import com.maywr.app.ui.navigation.MaywrNavHost
import com.maywr.app.ui.theme.MaywrTheme

/**
 * Единственная Activity приложения: весь UI строится на Compose.
 */
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Рисуем под системными панелями, отступы учитывают сами экраны
        enableEdgeToEdge()
        setContent {
            val appViewModel: AppViewModel = viewModel()
            val uiSkin by appViewModel.uiSkin.collectAsState()

            MaywrTheme(skin = uiSkin) {
                MaywrNavHost(appViewModel = appViewModel)
            }
        }
    }
}
