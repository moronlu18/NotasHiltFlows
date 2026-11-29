package com.example.notas

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import com.example.notas.ui.navigation.AppNavHost
import dagger.hilt.android.AndroidEntryPoint

/**
 * MAINACTIVITY: PUNTO DE ENTRADA DE LA APP
 *
 * @AndroidEntryPoint: Hilt puede inyectar dependencias en esta Activity y en todo lo
 * que cuelga de ella (las pantallas piden sus ViewModels con hiltViewModel()).
 * Sin esta anotación, hiltViewModel() falla al arrancar.
 */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                AppNavHost()
            }
        }
    }
}
