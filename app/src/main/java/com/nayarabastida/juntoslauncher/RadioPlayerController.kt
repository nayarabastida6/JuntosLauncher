package com.nayarabastida.juntoslauncher

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlin.math.roundToInt

/**
 * Estados posibles del reproductor de radio para mostrar mensajes claros en pantalla.
 */
sealed interface RadioPlaybackState {
    data object Idle : RadioPlaybackState
    data class Buffering(val station: RadioStation) : RadioPlaybackState
    data class Playing(val station: RadioStation) : RadioPlaybackState
    data class Stopped(val station: RadioStation?) : RadioPlaybackState
    data class Error(val station: RadioStation?, val message: String) : RadioPlaybackState
}

/**
 * Controlador ligero del reproductor de radio basado en MediaPlayer + AudioManager.
 * Gestiona ciclo de vida, comprobación de internet, callbacks asíncronos seguros y volumen.
 */
class RadioPlayerController(private val context: Context) {

    private var mediaPlayer: MediaPlayer? = null
    private var sessionToken: Int = 0

    var playbackState by mutableStateOf<RadioPlaybackState>(RadioPlaybackState.Idle)
        private set

    fun hasInternetConnection(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return false
        val activeNetwork = cm.activeNetwork ?: return false
        val capabilities = cm.getNetworkCapabilities(activeNetwork) ?: return false
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    fun play(station: RadioStation) {
        val url = station.streamUrl.trim()
        if (!url.startsWith("http://", ignoreCase = true) &&
            !url.startsWith("https://", ignoreCase = true)
        ) {
            releaseInternal()
            playbackState = RadioPlaybackState.Error(
                station = station,
                message = "La dirección de ${station.name} no es válida. Revísala en Administración."
            )
            return
        }

        if (!hasInternetConnection()) {
            releaseInternal()
            playbackState = RadioPlaybackState.Error(
                station = station,
                message = "No hay conexión a internet. Comprueba el Wi-Fi o los datos móviles."
            )
            return
        }

        sessionToken++
        val currentToken = sessionToken
        releaseInternal()
        playbackState = RadioPlaybackState.Buffering(station)

        try {
            val player = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                setDataSource(url)
                setOnPreparedListener { preparedPlayer ->
                    if (currentToken == sessionToken) {
                        try {
                            preparedPlayer.start()
                            playbackState = RadioPlaybackState.Playing(station)
                        } catch (_: Exception) {
                            releaseInternal()
                            playbackState = RadioPlaybackState.Error(
                                station = station,
                                message = "No se pudo iniciar el sonido de ${station.name}."
                            )
                        }
                    } else {
                        try {
                            preparedPlayer.release()
                        } catch (_: Exception) {
                        }
                    }
                }
                setOnErrorListener { _, _, _ ->
                    if (currentToken == sessionToken) {
                        releaseInternal()
                        playbackState = RadioPlaybackState.Error(
                            station = station,
                            message = "No se ha podido conectar con ${station.name} ahora mismo. Prueba con otra emisora."
                        )
                    }
                    true
                }
                setOnCompletionListener {
                    if (currentToken == sessionToken) {
                        releaseInternal()
                        playbackState = RadioPlaybackState.Stopped(station)
                    }
                }
            }

            mediaPlayer = player
            player.prepareAsync()
        } catch (_: Exception) {
            if (currentToken == sessionToken) {
                releaseInternal()
                playbackState = RadioPlaybackState.Error(
                    station = station,
                    message = "No se pudo abrir la emisora ${station.name}. Comprueba la conexión o su enlace."
                )
            }
        }
    }

    fun stop(selectedStation: RadioStation? = null) {
        sessionToken++
        releaseInternal()
        playbackState = RadioPlaybackState.Stopped(selectedStation)
    }

    fun reportTimeout(station: RadioStation) {
        if (playbackState is RadioPlaybackState.Buffering) {
            sessionToken++
            releaseInternal()
            playbackState = RadioPlaybackState.Error(
                station = station,
                message = "${station.name} tarda demasiado en responder. Comprueba tu conexión o prueba otra emisora."
            )
        }
    }

    fun release() {
        sessionToken++
        releaseInternal()
    }

    private fun releaseInternal() {
        val player = mediaPlayer
        mediaPlayer = null
        if (player != null) {
            try {
                if (player.isPlaying) {
                    player.stop()
                }
            } catch (_: Exception) {
            }
            try {
                player.reset()
            } catch (_: Exception) {
            }
            try {
                player.release()
            } catch (_: Exception) {
            }
        }
    }

    fun getVolumePercent(): Int {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return 50
        val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
        if (max <= 0) return 50
        val current = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
        return ((current.toFloat() / max.toFloat()) * 100f).roundToInt().coerceIn(0, 100)
    }

    fun increaseVolume(): Int {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return 50
        audioManager.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_RAISE, 0)
        return getVolumePercent()
    }

    fun decreaseVolume(): Int {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return 50
        audioManager.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_LOWER, 0)
        return getVolumePercent()
    }
}