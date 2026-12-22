package com.nayarabastida.juntoslauncher

import androidx.annotation.DrawableRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocalFlorist
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.QuestionAnswer
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import com.nayarabastida.juntoslauncher.ui.theme.AvatarAnaBg
import com.nayarabastida.juntoslauncher.ui.theme.AvatarAnaInk
import com.nayarabastida.juntoslauncher.ui.theme.AvatarEnfermeroBg
import com.nayarabastida.juntoslauncher.ui.theme.AvatarEnfermeroInk
import com.nayarabastida.juntoslauncher.ui.theme.AvatarMirellaBg
import com.nayarabastida.juntoslauncher.ui.theme.AvatarMirellaInk
import com.nayarabastida.juntoslauncher.ui.theme.TileAskBg
import com.nayarabastida.juntoslauncher.ui.theme.TileAskBorder
import com.nayarabastida.juntoslauncher.ui.theme.TileAskInk
import com.nayarabastida.juntoslauncher.ui.theme.TileCallBg
import com.nayarabastida.juntoslauncher.ui.theme.TileCallBorder
import com.nayarabastida.juntoslauncher.ui.theme.TileCallInk
import com.nayarabastida.juntoslauncher.ui.theme.TileCameraBg
import com.nayarabastida.juntoslauncher.ui.theme.TileCameraBorder
import com.nayarabastida.juntoslauncher.ui.theme.TileCameraInk
import com.nayarabastida.juntoslauncher.ui.theme.TileMoreBg
import com.nayarabastida.juntoslauncher.ui.theme.TileMoreBorder
import com.nayarabastida.juntoslauncher.ui.theme.TileMoreInk
import com.nayarabastida.juntoslauncher.ui.theme.TilePhotosBg
import com.nayarabastida.juntoslauncher.ui.theme.TilePhotosBorder
import com.nayarabastida.juntoslauncher.ui.theme.TilePhotosInk
import com.nayarabastida.juntoslauncher.ui.theme.TileRadioBg
import com.nayarabastida.juntoslauncher.ui.theme.TileRadioBorder
import com.nayarabastida.juntoslauncher.ui.theme.TileRadioInk

/**
 * Contacto utilizado en la pantalla principal (si [isFavorite] es true)
 * y en la agenda completa de LLAMAR.
 * Para añadir una foto real en res/drawable, basta con asignar su id en [photoRes].
 */
data class FavoriteContact(
    val id: String,
    val name: String,
    val phoneNumber: String,
    val avatarBg: Color,
    val avatarInk: Color,
    val relation: String = "",
    val isFavorite: Boolean = false,
    @DrawableRes val photoRes: Int? = null
)

/**
 * Recordatorio local de medicina guardado en SharedPreferences.
 */
data class MedicineReminder(
    val id: String,
    val name: String,
    val hour: Int,
    val minute: Int,
    val note: String = "",
    val isEnabled: Boolean = true
) {
    /** Hora formateada en 24 horas (ej. "09:05"). */
    fun formattedTime(): String = String.format("%02d:%02d", hour, minute)
}

/**
 * Emisora de radio configurable desde Administración y guardada localmente en JSON.
 */
data class RadioStation(
    val id: String,
    val name: String,
    val streamUrl: String,
    val subtitle: String = "",
    val isEnabled: Boolean = true
)

/**
 * Información de una aplicación o juego instalado en el dispositivo para MÁS COSAS.
 */
data class InstalledAppInfo(
    val packageName: String,
    val label: String,
    val icon: ImageBitmap?
)

/**
 * Elemento de ejemplo para la galería local de FOTOS (sin internet).
 */
data class LocalPhotoItem(
    val id: String,
    val title: String,
    val caption: String,
    val dateLabel: String,
    val backgroundColor: Color,
    val accentColor: Color,
    val icon: ImageVector,
    @DrawableRes val photoRes: Int? = null
)

/**
 * Cada uno de los 6 botones grandes de la pantalla principal.
 */
data class LauncherSection(
    val id: String,
    val title: String,
    val icon: ImageVector,
    val backgroundColor: Color,
    val borderColor: Color,
    val contentColor: Color,
    val phase2Summary: String
)

/**
 * Destinos de navegación completos en la Fase 3.
 */
sealed interface LauncherDestination {
    data object Home : LauncherDestination
    data object Calls : LauncherDestination
    data object Photos : LauncherDestination
    data object Ask : LauncherDestination
    data object Radio : LauncherDestination
    data object Camera : LauncherDestination
    data object MoreApps : LauncherDestination
    data class Placeholder(val section: LauncherSection) : LauncherDestination
    data object Admin : LauncherDestination
}

/**
 * Datos locales iniciales (100 % offline).
 * Cuando aún no hay contactos o emisoras guardadas en SharedPreferences, se carga esta lista por defecto.
 */
object LauncherSampleData {

    /**
     * Paleta de colores de alto contraste para asignar automáticamente a nuevos contactos.
     */
    val contactAvatarPalette: List<Pair<Color, Color>> = listOf(
        AvatarAnaBg to AvatarAnaInk,
        AvatarMirellaBg to AvatarMirellaInk,
        AvatarEnfermeroBg to AvatarEnfermeroInk,
        Color(0xFFFFF0D9) to Color(0xFF7A4100),
        Color(0xFFEBE4FA) to Color(0xFF421F7A),
        Color(0xFFE1F5F2) to Color(0xFF0E4F46)
    )

    /**
     * Los 3 contactos favoritos iniciales de la pantalla principal.
     */
    val favoriteContacts = listOf(
        FavoriteContact(
            id = "ana",
            name = "Ana",
            phoneNumber = "600000001",
            avatarBg = AvatarAnaBg,
            avatarInk = AvatarAnaInk,
            relation = "Hija",
            isFavorite = true
        ),
        FavoriteContact(
            id = "mirella",
            name = "Mirella",
            phoneNumber = "600000002",
            avatarBg = AvatarMirellaBg,
            avatarInk = AvatarMirellaInk,
            relation = "Hija",
            isFavorite = true
        ),
        FavoriteContact(
            id = "enfermero",
            name = "Enfermero",
            phoneNumber = "600000003",
            avatarBg = AvatarEnfermeroBg,
            avatarInk = AvatarEnfermeroInk,
            relation = "Médico",
            isFavorite = true
        )
    )

    /**
     * Lista inicial completa por defecto (favoritos + otros contactos útiles para la agenda).
     */
    val phoneBookContacts = favoriteContacts + listOf(
        FavoriteContact(
            id = "carmen",
            name = "Carmen",
            phoneNumber = "600000004",
            avatarBg = Color(0xFFEBE4FA),
            avatarInk = Color(0xFF421F7A),
            relation = "Vecina",
            isFavorite = false
        ),
        FavoriteContact(
            id = "centro_salud",
            name = "Centro de Salud",
            phoneNumber = "910000005",
            avatarBg = Color(0xFFE1F5F2),
            avatarInk = Color(0xFF0E4F46),
            relation = "Urgencias",
            isFavorite = false
        ),
        FavoriteContact(
            id = "farmacia",
            name = "Farmacia",
            phoneNumber = "910000006",
            avatarBg = Color(0xFFFFF0D9),
            avatarInk = Color(0xFF7A4100),
            relation = "Cerca de casa",
            isFavorite = false
        )
    )

    /**
     * Emisoras españolas conocidas precargadas por defecto (editables desde Administración).
     */
    val defaultRadioStations = listOf(
        RadioStation(
            id = "rne_1",
            name = "RNE Nacional",
            streamUrl = "https://rtvelivestream.rtve.es/rtvesec/rne/rne_r1_main.m3u8",
            subtitle = "Noticias, tertulias y actualidad",
            isEnabled = true
        ),
        RadioStation(
            id = "rne_clasica",
            name = "RNE Radio Clásica",
            streamUrl = "https://rtvelivestream.rtve.es/rtvesec/rne/rne_r2_main.m3u8",
            subtitle = "Música clásica tranquila",
            isEnabled = true
        ),
        RadioStation(
            id = "rne_5",
            name = "RNE Radio 5",
            streamUrl = "https://rtvelivestream.rtve.es/rtvesec/rne/rne_r5_madrid_main.m3u8",
            subtitle = "Todo noticias",
            isEnabled = true
        ),
        RadioStation(
            id = "cadena_ser",
            name = "Cadena SER",
            streamUrl = "https://playerservices.streamtheworld.com/api/livestream-redirect/CADENASER.mp3",
            subtitle = "Información y programas",
            isEnabled = true
        ),
        RadioStation(
            id = "cadena_dial",
            name = "Cadena Dial",
            streamUrl = "https://playerservices.streamtheworld.com/api/livestream-redirect/CADENADIAL.mp3",
            subtitle = "Música en español",
            isEnabled = true
        ),
        RadioStation(
            id = "radiole",
            name = "Radiolé",
            streamUrl = "https://playerservices.streamtheworld.com/api/livestream-redirect/RADIOLE.mp3",
            subtitle = "Copla, flamenco y canción española",
            isEnabled = true
        ),
        RadioStation(
            id = "cope",
            name = "COPE",
            streamUrl = "https://flucast-m04-06.flumotion.com/cope/net1.mp3",
            subtitle = "Actualidad y deportes",
            isEnabled = true
        )
    )

    val sampleLocalPhotos = listOf(
        LocalPhotoItem(
            id = "foto_1",
            title = "Comida en familia",
            caption = "Domingo todos juntos en casa",
            dateLabel = "Foto de recuerdo 1",
            backgroundColor = Color(0xFFFDF1D6),
            accentColor = Color(0xFF8C5300),
            icon = Icons.Rounded.Favorite
        ),
        LocalPhotoItem(
            id = "foto_2",
            title = "Paseo por el parque",
            caption = "Una mañana muy soleada y tranquila",
            dateLabel = "Foto de recuerdo 2",
            backgroundColor = Color(0xFFE2EEFC),
            accentColor = Color(0xFF14427A),
            icon = Icons.Rounded.WbSunny
        ),
        LocalPhotoItem(
            id = "foto_3",
            title = "Flores del balcón",
            caption = "Los geranios recién regados",
            dateLabel = "Foto de recuerdo 3",
            backgroundColor = Color(0xFFE3F4E8),
            accentColor = Color(0xFF14532D),
            icon = Icons.Rounded.LocalFlorist
        ),
        LocalPhotoItem(
            id = "foto_4",
            title = "Reunión en el pueblo",
            caption = "Tarde de charla en el patio",
            dateLabel = "Foto de recuerdo 4",
            backgroundColor = Color(0xFFFCE8E6),
            accentColor = Color(0xFF7A1C14),
            icon = Icons.Rounded.Home
        )
    )

    val mainSections = listOf(
        LauncherSection(
            id = "llamar",
            title = "LLAMAR",
            icon = Icons.Rounded.Call,
            backgroundColor = TileCallBg,
            borderColor = TileCallBorder,
            contentColor = TileCallInk,
            phase2Summary = "Agenda simplificada de llamadas y videollamadas."
        ),
        LauncherSection(
            id = "fotos",
            title = "FOTOS",
            icon = Icons.Rounded.PhotoLibrary,
            backgroundColor = TilePhotosBg,
            borderColor = TilePhotosBorder,
            contentColor = TilePhotosInk,
            phase2Summary = "Álbum sencillo y visor de fotos de la tablet."
        ),
        LauncherSection(
            id = "preguntar",
            title = "PREGUNTAR",
            icon = Icons.Rounded.QuestionAnswer,
            backgroundColor = TileAskBg,
            borderColor = TileAskBorder,
            contentColor = TileAskInk,
            phase2Summary = "Asistente local por voz y botones rápidos sin internet."
        ),
        LauncherSection(
            id = "radio",
            title = "RADIO",
            icon = Icons.Rounded.Radio,
            backgroundColor = TileRadioBg,
            borderColor = TileRadioBorder,
            contentColor = TileRadioInk,
            phase2Summary = "Emisoras de radio españolas con controles grandes."
        ),
        LauncherSection(
            id = "camara",
            title = "CÁMARA",
            icon = Icons.Rounded.PhotoCamera,
            backgroundColor = TileCameraBg,
            borderColor = TileCameraBorder,
            contentColor = TileCameraInk,
            phase2Summary = "Cámara sencilla y botón de linterna."
        ),
        LauncherSection(
            id = "mas_cosas",
            title = "MÁS COSAS",
            icon = Icons.Rounded.Apps,
            backgroundColor = TileMoreBg,
            borderColor = TileMoreBorder,
            contentColor = TileMoreInk,
            phase2Summary = "Aplicaciones y juegos aprobados por el administrador."
        )
    )

    fun destinationForSection(section: LauncherSection): LauncherDestination {
        return when (section.id) {
            "llamar" -> LauncherDestination.Calls
            "fotos" -> LauncherDestination.Photos
            "preguntar" -> LauncherDestination.Ask
            "radio" -> LauncherDestination.Radio
            "camara" -> LauncherDestination.Camera
            "mas_cosas" -> LauncherDestination.MoreApps
            else -> LauncherDestination.Placeholder(section)
        }
    }
}