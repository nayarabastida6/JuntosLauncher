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
import com.nayarabastida.juntoslauncher.ui.MoreAppsScreen
import com.nayarabastida.juntoslauncher.ui.PhotosScreen
import com.nayarabastida.juntoslauncher.ui.PinDialog
import com.nayarabastida.juntoslauncher.ui.PlaceholderScreen
import com.nayarabastida.juntoslauncher.ui.RadioScreen
import com.nayarabastida.juntoslauncher.ui.theme.JuntosLauncherTheme

class MainActivity : ComponentActivity() {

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
     * Al pulsar el botón Inicio del sistema (launchMode="singleTask"),
     * devolvemos siempre al usuario a la pantalla principal HomeScreen.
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

    LaunchedEffect(homeKeySignal) {
        if (homeKeySignal > 0) {
            showPinDialog = false
            currentDestination = LauncherDestination.Home
        }
    }

    /**
     * Control reforzado del botón Atrás:
     * - Si está abierto el diálogo de PIN, lo cierra.
     * - Si estamos en cualquier sección o en Administración, vuelve limpiamente a HomeScreen.
     * - En HomeScreen consume el evento para evitar salidas accidentales del lanzador.
     */
    BackHandler(enabled = true) {
        when {
            showPinDialog -> showPinDialog = false
            currentDestination !is LauncherDestination.Home -> {
                currentDestination = LauncherDestination.Home
            }
            else -> {
                // En la pantalla principal no permitimos salir del lanzador con Atrás.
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

        is LauncherDestination.Radio -> {
            RadioScreen(
                onBackHome = { currentDestination = LauncherDestination.Home }
            )
        }

        is LauncherDestination.Camera -> {
            CameraScreen(
                onBackHome = { currentDestination = LauncherDestination.Home }
            )
        }

        is LauncherDestination.MoreApps -> {
            MoreAppsScreen(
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