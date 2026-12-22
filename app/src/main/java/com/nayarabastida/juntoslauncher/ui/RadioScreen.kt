package com.nayarabastida.juntoslauncher.ui

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.VolumeDown
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.nayarabastida.juntoslauncher.LauncherPreferences
import com.nayarabastida.juntoslauncher.LauncherSampleData
import com.nayarabastida.juntoslauncher.RadioPlaybackState
import com.nayarabastida.juntoslauncher.RadioPlayerController
import com.nayarabastida.juntoslauncher.RadioStation
import com.nayarabastida.juntoslauncher.ui.theme.CardBorder
import com.nayarabastida.juntoslauncher.ui.theme.CardSurface
import com.nayarabastida.juntoslauncher.ui.theme.InkPrimary
import com.nayarabastida.juntoslauncher.ui.theme.InkSecondary
import com.nayarabastida.juntoslauncher.ui.theme.JuntosLauncherTheme
import com.nayarabastida.juntoslauncher.ui.theme.StatusWarnBg
import com.nayarabastida.juntoslauncher.ui.theme.StatusWarnInk
import com.nayarabastida.juntoslauncher.ui.theme.TileAskBg
import com.nayarabastida.juntoslauncher.ui.theme.TileAskBorder
import com.nayarabastida.juntoslauncher.ui.theme.TileAskInk
import com.nayarabastida.juntoslauncher.ui.theme.TileCallBg
import com.nayarabastida.juntoslauncher.ui.theme.TileCallBorder
import com.nayarabastida.juntoslauncher.ui.theme.TileCallInk
import com.nayarabastida.juntoslauncher.ui.theme.TileCameraBg
import com.nayarabastida.juntoslauncher.ui.theme.TileCameraBorder
import com.nayarabastida.juntoslauncher.ui.theme.TileCameraInk
import com.nayarabastida.juntoslauncher.ui.theme.TileRadioBg
import com.nayarabastida.juntoslauncher.ui.theme.TileRadioBorder
import com.nayarabastida.juntoslauncher.ui.theme.TileRadioInk
import com.nayarabastida.juntoslauncher.ui.theme.WarmBackground
import kotlinx.coroutines.delay

/**
 * Pantalla RADIO pensada para personas mayores:
 * - Emisoras españolas precargadas y configurables desde Administración
 * - Controles grandes PLAY / STOP y volumen (- / +)
 * - Liberación segura del MediaPlayer al salir de la pantalla
 */
@Composable
fun RadioScreen(
    onBackHome: () -> Unit
) {
    val context = LocalContext.current
    val isInspectionMode = LocalInspectionMode.current

    var stations by remember {
        mutableStateOf(
            if (isInspectionMode) LauncherSampleData.defaultRadioStations
            else LauncherPreferences.getActiveRadioStations(context)
        )
    }
    var selectedStation by remember {
        mutableStateOf(stations.firstOrNull())
    }

    val controller = remember(context) { RadioPlayerController(context) }
    var volumePercent by remember {
        mutableIntStateOf(if (isInspectionMode) 65 else controller.getVolumePercent())
    }

    // Liberamos el reproductor automáticamente al salir de RadioScreen para evitar fugas
    if (!isInspectionMode) {
        DisposableEffect(controller) {
            onDispose {
                controller.release()
            }
        }

        // Sincronizamos emisoras y volumen si el usuario vuelve desde fuera o pulsa botones físicos
        val lifecycleOwner = LocalLifecycleOwner.current
        DisposableEffect(lifecycleOwner, context) {
            val observer = LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_RESUME) {
                    val refreshed = LauncherPreferences.getActiveRadioStations(context)
                    stations = refreshed
                    if (selectedStation == null || refreshed.none { it.id == selectedStation?.id }) {
                        selectedStation = refreshed.firstOrNull()
                    }
                    volumePercent = controller.getVolumePercent()
                }
            }
            lifecycleOwner.lifecycle.addObserver(observer)

            val volumeReceiver = object : BroadcastReceiver() {
                override fun onReceive(ctx: Context?, intent: Intent?) {
                    volumePercent = controller.getVolumePercent()
                }
            }
            ContextCompat.registerReceiver(
                context,
                volumeReceiver,
                IntentFilter("android.media.VOLUME_CHANGED_ACTION"),
                ContextCompat.RECEIVER_NOT_EXPORTED
            )

            onDispose {
                lifecycleOwner.lifecycle.removeObserver(observer)
                try {
                    context.unregisterReceiver(volumeReceiver)
                } catch (_: IllegalArgumentException) {
                }
            }
        }
    }

    // Tiempo máximo de espera al conectar para evitar que quede conectando indefinidamente
    val playbackState = controller.playbackState
    LaunchedEffect(playbackState) {
        if (playbackState is RadioPlaybackState.Buffering) {
            delay(18_000L)
            controller.reportTimeout(playbackState.station)
        }
    }

    val isPlayingOrBuffering =
        playbackState is RadioPlaybackState.Playing || playbackState is RadioPlaybackState.Buffering

    fun onPlayStopClick() {
        if (isPlayingOrBuffering) {
            controller.stop(selectedStation)
        } else {
            val target = selectedStation ?: stations.firstOrNull()
            if (target != null) {
                selectedStation = target
                controller.play(target)
            }
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = WarmBackground
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
        ) {
            val isLandscape = maxWidth > maxHeight
            val isTablet = minOf(maxWidth, maxHeight) >= 600.dp
            val outerPadding = if (isTablet) 24.dp else 14.dp

            if (isLandscape) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(outerPadding),
                    horizontalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .weight(0.44f)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = "RADIO",
                                fontSize = if (isTablet) 30.sp else 24.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = InkPrimary
                            )

                            RadioStatusCard(
                                playbackState = playbackState,
                                selectedStation = selectedStation,
                                isTablet = isTablet
                            )
                        }

                        RadioControlsPanel(
                            isPlayingOrBuffering = isPlayingOrBuffering,
                            hasStations = stations.isNotEmpty(),
                            volumePercent = volumePercent,
                            isTablet = isTablet,
                            onPlayStopClick = { onPlayStopClick() },
                            onVolumeDown = { volumePercent = controller.decreaseVolume() },
                            onVolumeUp = { volumePercent = controller.increaseVolume() }
                        )

                        RadioBackHomeButton(
                            onClick = {
                                controller.release()
                                onBackHome()
                            }
                        )
                    }

                    StationsGrid(
                        stations = stations,
                        selectedStationId = selectedStation?.id,
                        playbackState = playbackState,
                        columns = if (isTablet) 2 else 1,
                        isTablet = isTablet,
                        onStationClick = { station ->
                            selectedStation = station
                            controller.play(station)
                        },
                        modifier = Modifier
                            .weight(0.56f)
                            .fillMaxHeight()
                    )
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(outerPadding),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "RADIO",
                        fontSize = if (isTablet) 30.sp else 24.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = InkPrimary
                    )

                    RadioStatusCard(
                        playbackState = playbackState,
                        selectedStation = selectedStation,
                        isTablet = isTablet
                    )

                    StationsGrid(
                        stations = stations,
                        selectedStationId = selectedStation?.id,
                        playbackState = playbackState,
                        columns = if (isTablet) 2 else 1,
                        isTablet = isTablet,
                        onStationClick = { station ->
                            selectedStation = station
                            controller.play(station)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    )

                    RadioControlsPanel(
                        isPlayingOrBuffering = isPlayingOrBuffering,
                        hasStations = stations.isNotEmpty(),
                        volumePercent = volumePercent,
                        isTablet = isTablet,
                        onPlayStopClick = { onPlayStopClick() },
                        onVolumeDown = { volumePercent = controller.decreaseVolume() },
                        onVolumeUp = { volumePercent = controller.increaseVolume() }
                    )

                    RadioBackHomeButton(
                        onClick = {
                            controller.release()
                            onBackHome()
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun RadioStatusCard(
    playbackState: RadioPlaybackState,
    selectedStation: RadioStation?,
    isTablet: Boolean
) {
    val bgColor = when (playbackState) {
        is RadioPlaybackState.Playing -> TileCallBg
        is RadioPlaybackState.Buffering -> TileAskBg
        is RadioPlaybackState.Error -> StatusWarnBg
        else -> CardSurface
    }
    val borderColor = when (playbackState) {
        is RadioPlaybackState.Playing -> TileCallBorder
        is RadioPlaybackState.Buffering -> TileAskBorder
        is RadioPlaybackState.Error -> StatusWarnInk.copy(alpha = 0.5f)
        else -> CardBorder
    }
    val textColor = when (playbackState) {
        is RadioPlaybackState.Playing -> TileCallInk
        is RadioPlaybackState.Buffering -> TileAskInk
        is RadioPlaybackState.Error -> StatusWarnInk
        else -> InkPrimary
    }
    val icon = when (playbackState) {
        is RadioPlaybackState.Playing -> Icons.Rounded.GraphicEq
        is RadioPlaybackState.Error -> Icons.Rounded.Warning
        else -> Icons.Rounded.Radio
    }
    val statusText = when (playbackState) {
        is RadioPlaybackState.Idle -> {
            if (selectedStation != null) {
                "Lista seleccionada: ${selectedStation.name}. Toca una emisora o pulsa PLAY."
            } else {
                "No hay ninguna emisora activa."
            }
        }
        is RadioPlaybackState.Buffering -> "Conectando con ${playbackState.station.name}…"
        is RadioPlaybackState.Playing -> "Escuchando ahora: ${playbackState.station.name}"
        is RadioPlaybackState.Stopped -> {
            if (playbackState.station != null) {
                "Radio detenida (${playbackState.station.name})."
            } else {
                "Reproducción detenida."
            }
        }
        is RadioPlaybackState.Error -> playbackState.message
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = bgColor,
        border = BorderStroke(1.5.dp, borderColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = textColor,
                modifier = Modifier.size(if (isTablet) 32.dp else 26.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = statusText,
                fontSize = if (isTablet) 18.sp else 16.sp,
                fontWeight = FontWeight.Bold,
                color = textColor
            )
        }
    }
}

@Composable
private fun StationsGrid(
    stations: List<RadioStation>,
    selectedStationId: String?,
    playbackState: RadioPlaybackState,
    columns: Int,
    isTablet: Boolean,
    onStationClick: (RadioStation) -> Unit,
    modifier: Modifier = Modifier
) {
    if (stations.isEmpty()) {
        Box(
            modifier = modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "No hay emisoras activas.\nUn familiar puede añadirlas o activarlas en Administración.",
                fontSize = 19.sp,
                fontWeight = FontWeight.SemiBold,
                color = InkSecondary,
                textAlign = TextAlign.Center
            )
        }
        return
    }

    LazyVerticalGrid(
        columns = GridCells.Fixed(columns),
        modifier = modifier,
        contentPadding = PaddingValues(vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(stations, key = { it.id }) { station ->
            val isPlayingThis = playbackState is RadioPlaybackState.Playing &&
                    playbackState.station.id == station.id
            val isBufferingThis = playbackState is RadioPlaybackState.Buffering &&
                    playbackState.station.id == station.id
            val isSelected = station.id == selectedStationId

            val cardBg = if (isPlayingThis || isBufferingThis || isSelected) TileRadioBg else CardSurface
            val cardBorder = if (isPlayingThis || isBufferingThis || isSelected) TileRadioBorder else CardBorder
            val titleInk = if (isPlayingThis || isBufferingThis || isSelected) TileRadioInk else InkPrimary

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .clickable { onStationClick(station) },
                shape = RoundedCornerShape(20.dp),
                color = cardBg,
                border = BorderStroke(
                    width = if (isPlayingThis || isSelected) 2.5.dp else 1.5.dp,
                    color = cardBorder
                ),
                shadowElevation = 2.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (isPlayingThis) Icons.Rounded.GraphicEq else Icons.Rounded.Radio,
                        contentDescription = null,
                        tint = titleInk,
                        modifier = Modifier.size(if (isTablet) 36.dp else 30.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = station.name,
                            fontSize = if (isTablet) 22.sp else 19.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = titleInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (station.subtitle.isNotBlank()) {
                            Text(
                                text = station.subtitle,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                color = InkSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (isPlayingThis || isBufferingThis) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = TileRadioInk
                        ) {
                            Text(
                                text = if (isPlayingThis) "SONANDO" else "CONECTANDO",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = CardSurface,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RadioControlsPanel(
    isPlayingOrBuffering: Boolean,
    hasStations: Boolean,
    volumePercent: Int,
    isTablet: Boolean,
    onPlayStopClick: () -> Unit,
    onVolumeDown: () -> Unit,
    onVolumeUp: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Button(
            onClick = onPlayStopClick,
            enabled = hasStations,
            modifier = Modifier
                .fillMaxWidth()
                .height(if (isTablet) 72.dp else 64.dp),
            shape = RoundedCornerShape(20.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (isPlayingOrBuffering) TileCameraBg else TileCallBg,
                contentColor = if (isPlayingOrBuffering) TileCameraInk else TileCallInk
            ),
            border = BorderStroke(
                width = 2.5.dp,
                color = if (isPlayingOrBuffering) TileCameraBorder else TileCallBorder
            )
        ) {
            Icon(
                imageVector = if (isPlayingOrBuffering) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                contentDescription = null,
                modifier = Modifier.size(34.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = if (isPlayingOrBuffering) "STOP · DETENER" else "PLAY · ESCUCHAR",
                fontSize = if (isTablet) 22.sp else 19.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onVolumeDown,
                modifier = Modifier
                    .weight(1f)
                    .height(58.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = CardSurface,
                    contentColor = InkPrimary
                ),
                border = BorderStroke(2.dp, CardBorder)
            ) {
                Icon(imageVector = Icons.Rounded.VolumeDown, contentDescription = null)
                Spacer(modifier = Modifier.width(4.dp))
                Text("BAJAR -", fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = CardSurface,
                border = BorderStroke(1.5.dp, CardBorder)
            ) {
                Text(
                    text = "$volumePercent%",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = InkPrimary,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp)
                )
            }

            OutlinedButton(
                onClick = onVolumeUp,
                modifier = Modifier
                    .weight(1f)
                    .height(58.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = CardSurface,
                    contentColor = InkPrimary
                ),
                border = BorderStroke(2.dp, CardBorder)
            ) {
                Icon(imageVector = Icons.Rounded.VolumeUp, contentDescription = null)
                Spacer(modifier = Modifier.width(4.dp))
                Text("SUBIR +", fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
            }
        }
    }
}

@Composable
private fun RadioBackHomeButton(onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .height(66.dp),
        shape = RoundedCornerShape(20.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary
        )
    ) {
        Icon(
            imageVector = Icons.Rounded.Home,
            contentDescription = null,
            modifier = Modifier.size(28.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = "VOLVER AL INICIO",
            fontSize = 20.sp,
            fontWeight = FontWeight.ExtraBold
        )
    }
}

@Preview(showBackground = true, widthDp = 400, heightDp = 820)
@Composable
private fun RadioScreenPreview() {
    JuntosLauncherTheme {
        RadioScreen(onBackHome = {})
    }
}