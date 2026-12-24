package com.milista.app

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.milista.app.ui.MiListaApp
import com.milista.app.ui.theme.MiListaTheme
import com.milista.app.ui.theme.isAppInDarkTheme
import com.milista.app.ui.viewmodel.MiListaViewModel

/**
 * Actividad principal de Mi Lista.
 * Configura pantalla edge-to-edge y sincroniza las barras del sistema con el tema elegido.
 */
class MainActivity : ComponentActivity() {

    private val viewModel: MiListaViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val settings by viewModel.settings.collectAsState()
            val customFonts by viewModel.customFonts.collectAsState()
            val darkTheme = isAppInDarkTheme(settings.themeMode)

            LaunchedEffect(darkTheme) {
                val barStyle = if (darkTheme) {
                    SystemBarStyle.dark(Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                }
                enableEdgeToEdge(
                    statusBarStyle = barStyle,
                    navigationBarStyle = barStyle
                )
            }

            MiListaTheme(
                settings = settings,
                customFonts = customFonts
            ) {
                MiListaApp(viewModel = viewModel)
            }
        }
    }
}
