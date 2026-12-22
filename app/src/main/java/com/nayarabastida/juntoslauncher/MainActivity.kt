package com.nayarabastida.juntoslauncher

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.nayarabastida.juntoslauncher.ui.AdminScreen
import com.nayarabastida.juntoslauncher.ui.AskScreen
import com.nayarabastida.juntoslauncher.ui.CallsScreen
import com.nayarabastida.juntoslauncher.ui.CameraScreen
import com.nayarabastida.juntoslauncher.ui.HomeScreen
import com.nayarabastida.juntoslauncher.ui.PhotosScreen
import com.nayarabastida.juntoslauncher.ui.PinDialog
import com.nayarabastida.juntoslauncher.ui.PlaceholderScreen
import com.nayarabastida.juntoslauncher.ui.theme.JuntosLauncherTheme

class MainActivity : ComponentActivity() {

    // Contador simple para detectar cuando el sistema pulsa el botón Home (onNewIntent)
    private var homeKeySignal by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            JuntosLauncherTheme {
                JuntosLauncherApp(homeKeySignal = homeKeySignal)
            }
        }
    }

    /**
     * Como MainActivity usa launchMode="singleTask", cuando ya es el lanzador predeterminado
     * y el usuario pulsa el botón Inicio/Home estando dentro de una subpantalla,
     * Android invoca onNewIntent. Incrementar homeKeySignal nos devuelve a la pantalla principal.
     */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.hasCategory(Intent.CATEGORY_HOME)) {
            homeKeySignal++
        }
    }
}

@Composable
fun JuntosLauncherApp(homeKeySignal: Int) {
    var currentDestination by remember { mutableStateOf<LauncherDestination>(LauncherDestination.Home) }
    var showPinDialog by remember { mutableStateOf(false) }

    // Si el usuario pulsa la tecla física/gestual Home mientras ve otra pantalla, volvemos al inicio
    LaunchedEffect(homeKeySignal) {
        if (homeKeySignal > 0) {
            showPinDialog = false
            currentDestination = LauncherDestination.Home
        }
    }

    /**
     * Gestión del botón Atrás del sistema:
     * - En HomeScreen consumimos el evento para que la persona mayor nunca salga del lanzador por accidente.
     * - En cualquier subpantalla (LLAMAR, FOTOS, PREGUNTAR, CÁMARA, Admin o Placeholder) volvemos a HomeScreen.
     */
    BackHandler(enabled = true) {
        when {
            showPinDialog -> showPinDialog = false
            currentDestination !is LauncherDestination.Home -> {
                currentDestination = LauncherDestination.Home
            }
            else -> {
                // En Home no salimos del lanzador intencionadamente.
            }
        }
    }

    when (val destination = currentDestination) {
        is LauncherDestination.Home -> {
            HomeScreen(
                onSectionClick = { section ->
                    currentDestination = LauncherSampleData.destinationForSection(section)
                },
                onOpenAdminRequest = {
                    showPinDialog = true
                }
            )
        }

        is LauncherDestination.Calls -> {
            CallsScreen(
                onBackHome = { currentDestination = LauncherDestination.Home }
            )
        }

        is LauncherDestination.Photos -> {
            PhotosScreen(
                onBackHome = { currentDestination = LauncherDestination.Home }
            )
        }

        is LauncherDestination.Ask -> {
            AskScreen(
                onBackHome = { currentDestination = LauncherDestination.Home }
            )
        }

        is LauncherDestination.Camera -> {
            CameraScreen(
                onBackHome = { currentDestination = LauncherDestination.Home }
            )
        }

        is LauncherDestination.Placeholder -> {
            PlaceholderScreen(
                section = destination.section,
                onBackHome = {
                    currentDestination = LauncherDestination.Home
                }
            )
        }

        is LauncherDestination.Admin -> {
            AdminScreen(
                onBackHome = {
                    currentDestination = LauncherDestination.Home
                }
            )
        }
    }

    if (showPinDialog) {
        PinDialog(
            onDismiss = { showPinDialog = false },
            onPinCorrect = {
                showPinDialog = false
                currentDestination = LauncherDestination.Admin
            }
        )
    }
}