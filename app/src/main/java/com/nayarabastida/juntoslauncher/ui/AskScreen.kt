package com.nayarabastida.juntoslauncher.ui

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.QuestionAnswer
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.VolumeUp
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nayarabastida.juntoslauncher.FavoriteContact
import com.nayarabastida.juntoslauncher.LauncherDestination
import com.nayarabastida.juntoslauncher.LauncherPreferences
import com.nayarabastida.juntoslauncher.ui.theme.JuntosLauncherTheme
import com.nayarabastida.juntoslauncher.ui.theme.JuntosTheme
import com.nayarabastida.juntoslauncher.ui.theme.StatusWarnBg
import com.nayarabastida.juntoslauncher.ui.theme.StatusWarnInk
import com.nayarabastida.juntoslauncher.ui.theme.TileAskBg
import com.nayarabastida.juntoslauncher.ui.theme.TileAskBorder
import com.nayarabastida.juntoslauncher.ui.theme.TileAskInk
import kotlinx.coroutines.delay
import java.text.Normalizer
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private data class LocalAskResult(
    val answerText: String,
    val contactToDial: FavoriteContact? = null,
    val navigateTo: LauncherDestination? = null
)

/**
 * Pantalla PREGUNTAR (100 % local, sin IA externa ni internet):
 * - Botón enorme "TOCA Y HABLA" con RecognizerIntent en español
 * - Botones rápidos (hora, día, batería, radio, fotos, medicinas si están activas y ayuda)
 * - Reglas locales por palabras clave que responden por voz (TextToSpeech)
 *   y abren contactos, radio, fotos o cámara al momento
 */
@Composable
fun AskScreen(
    onBackHome: () -> Unit,
    onNavigateToSection: (LauncherDestination) -> Unit = {}
) {
    val context = LocalContext.current
    val isInspectionMode = LocalInspectionMode.current
    val colors = JuntosTheme.colors

    val medicinesEnabled = remember {
        if (isInspectionMode) false else LauncherPreferences.isMedicinesEnabled(context)
    }

    var lastHeardQuestion by remember { mutableStateOf<String?>(null) }
    var answerText by remember {
        mutableStateOf(
            "Pulsa el botón azul «TOCA Y HABLA» o elige una de las opciones rápidas."
        )
    }
    var showVoiceSettingsHelp by remember { mutableStateOf(false) }
    var contactForActionDialog by remember { mutableStateOf<FavoriteContact?>(null) }
    var pendingNavigation by remember { mutableStateOf<LauncherDestination?>(null) }

    var ttsEngine by remember { mutableStateOf<TextToSpeech?>(null) }
    var ttsReady by remember { mutableStateOf(false) }

    fun speakAnswer(text: String) {
        if (ttsReady) {
            ttsEngine?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "ask_screen_tts")
        }
    }

    fun handleQuery(rawQuery: String, showAsHeard: Boolean) {
        showVoiceSettingsHelp = false
        if (showAsHeard) {
            lastHeardQuestion = rawQuery
        }
        val result = evaluateLocalAskQuery(context, rawQuery)
        answerText = result.answerText
        speakAnswer(result.answerText)
        if (result.contactToDial != null) {
            contactForActionDialog = result.contactToDial
        }
        if (result.navigateTo != null) {
            pendingNavigation = result.navigateTo
        }
    }

    // Damos un breve margen para que termine de pronunciar "Abriendo la radio/fotos..." antes de cambiar de pantalla
    LaunchedEffect(pendingNavigation) {
        val target = pendingNavigation ?: return@LaunchedEffect
        delay(if (ttsReady) 950L else 150L)
        pendingNavigation = null
        ttsEngine?.stop()
        onNavigateToSection(target)
    }

    if (!isInspectionMode) {
        DisposableEffect(context) {
            var engine: TextToSpeech? = null
            engine = TextToSpeech(context) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    engine?.language = Locale("es", "ES")
                    engine?.setSpeechRate(0.92f)
                    ttsReady = true
                }
            }
            ttsEngine = engine

            onDispose {
                engine.stop()
                engine.shutdown()
                ttsEngine = null
            }
        }
    }

    val speechLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { activityResult ->
        when (activityResult.resultCode) {
            Activity.RESULT_OK -> {
                val matches = activityResult.data
                    ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                val spoken = matches?.firstOrNull()?.trim()
                if (!spoken.isNullOrBlank()) {
                    handleQuery(spoken, showAsHeard = true)
                } else {
                    val retryMsg = "No he podido entenderte bien. Inténtalo de nuevo o usa un botón."
                    answerText = retryMsg
                    speakAnswer(retryMsg)
                }
            }
            Activity.RESULT_CANCELED -> {
                // El usuario cerró el micrófono sin hablar
            }
            else -> {
                showVoiceSettingsHelp = true
                val audioErrorMsg =
                    "No se pudo usar el micrófono en este momento. Comprueba los permisos o usa los botones rápidos."
                answerText = audioErrorMsg
                speakAnswer(audioErrorMsg)
            }
        }
    }

    fun startVoiceRecognition() {
        ttsEngine?.stop()
        showVoiceSettingsHelp = false

        val speechIntent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "es-ES")
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "es-ES")
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Dime qué necesitas…")
        }

        try {
            speechLauncher.launch(speechIntent)
        } catch (_: ActivityNotFoundException) {
            showVoiceSettingsHelp = true
            val noVoiceMsg =
                "Este dispositivo no tiene servicio de voz disponible ahora mismo. Puedes usar los botones rápidos o revisar Ajustes."
            answerText = noVoiceMsg
            speakAnswer(noVoiceMsg)
        } catch (_: SecurityException) {
            showVoiceSettingsHelp = true
            val permMsg =
                "Falta permiso para usar el micrófono. Puedes activarlo en los ajustes de la aplicación."
            answerText = permMsg
            speakAnswer(permMsg)
        } catch (_: Exception) {
            showVoiceSettingsHelp = true
            val errorMsg = "No se pudo abrir el reconocimiento de voz. Prueba con los botones."
            answerText = errorMsg
            speakAnswer(errorMsg)
        }
    }

    val quickQuestions = remember(medicinesEnabled) {
        buildList {
            add("¿QUÉ HORA ES?" to "¿Qué hora es?")
            add("¿QUÉ DÍA ES?" to "¿Qué día es?")
            add("¿CUÁNTA BATERÍA QUEDA?" to "¿Cuánta batería queda?")
            add("PON LA RADIO" to "Pon la radio")
            add("ABRE FOTOS" to "Abre fotos")
            if (medicinesEnabled) {
                add("¿TENGO MEDICINAS?" to "¿Tengo medicinas?")
            }
            add("¿QUÉ PUEDO PEDIRTE?" to "¿Qué puedo pedirte?")
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = colors.background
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
                            .weight(0.48f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "PREGUNTAR",
                            fontSize = if (isTablet) 30.sp else 24.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = colors.inkPrimary
                        )

                        TalkButton(
                            isTablet = isTablet,
                            onClick = { startVoiceRecognition() }
                        )

                        QuickQuestionsGrid(
                            questions = quickQuestions,
                            isTablet = isTablet,
                            onQuestionClick = { query ->
                                handleQuery(query, showAsHeard = false)
                            }
                        )

                        Spacer(modifier = Modifier.weight(1f, fill = false))

                        BackHomeBigButton(
                            onClick = {
                                pendingNavigation = null
                                ttsEngine?.stop()
                                onBackHome()
                            }
                        )
                    }

                    AnswerCard(
                        lastHeardQuestion = lastHeardQuestion,
                        answerText = answerText,
                        showVoiceSettingsHelp = showVoiceSettingsHelp,
                        isTablet = isTablet,
                        onRepeatVoice = { speakAnswer(answerText) },
                        onOpenAppSettings = { LauncherPreferences.openAppDetailsSettings(context) },
                        modifier = Modifier
                            .weight(0.52f)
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
                        text = "PREGUNTAR",
                        fontSize = if (isTablet) 30.sp else 24.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = colors.inkPrimary
                    )

                    TalkButton(
                        isTablet = isTablet,
                        onClick = { startVoiceRecognition() }
                    )

                    QuickQuestionsGrid(
                        questions = quickQuestions,
                        isTablet = isTablet,
                        onQuestionClick = { query ->
                            handleQuery(query, showAsHeard = false)
                        }
                    )

                    AnswerCard(
                        lastHeardQuestion = lastHeardQuestion,
                        answerText = answerText,
                        showVoiceSettingsHelp = showVoiceSettingsHelp,
                        isTablet = isTablet,
                        onRepeatVoice = { speakAnswer(answerText) },
                        onOpenAppSettings = { LauncherPreferences.openAppDetailsSettings(context) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    )

                    BackHomeBigButton(
                        onClick = {
                            pendingNavigation = null
                            ttsEngine?.stop()
                            onBackHome()
                        }
                    )
                }
            }
        }
    }

    contactForActionDialog?.let { contact ->
        ContactActionDialog(
            contact = contact,
            onDismiss = {
                contactForActionDialog = null
            }
        )
    }
}

@Composable
private fun TalkButton(
    isTablet: Boolean,
    onClick: () -> Unit
) {
    val colors = JuntosTheme.colors
    Button(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .height(if (isTablet) 84.dp else 72.dp),
        shape = RoundedCornerShape(22.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = TileAskBg,
            contentColor = if (colors.isHighContrast) colors.inkPrimary else TileAskInk
        ),
        border = BorderStroke(
            width = colors.tileBorderWidth,
            color = if (colors.isHighContrast) colors.cardBorder else TileAskBorder
        )
    ) {
        Icon(
            imageVector = Icons.Rounded.Mic,
            contentDescription = null,
            modifier = Modifier.size(if (isTablet) 38.dp else 32.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = "TOCA Y HABLA",
            fontSize = if (isTablet) 24.sp else 20.sp,
            fontWeight = FontWeight.ExtraBold
        )
    }
}

@Composable
private fun QuickQuestionsGrid(
    questions: List<Pair<String, String>>,
    isTablet: Boolean,
    onQuestionClick: (String) -> Unit
) {
    val colors = JuntosTheme.colors
    val rows = remember(questions) { questions.chunked(2) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        rows.forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                rowItems.forEach { (label, query) ->
                    OutlinedButton(
                        onClick = { onQuestionClick(query) },
                        modifier = Modifier
                            .weight(1f)
                            .height(if (isTablet) 58.dp else 50.dp),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = colors.surface,
                            contentColor = colors.inkPrimary
                        ),
                        border = BorderStroke(colors.borderWidth, colors.cardBorder)
                    ) {
                        Text(
                            text = label,
                            fontSize = if (isTablet) 15.sp else 13.sp,
                            fontWeight = FontWeight.ExtraBold,
                            textAlign = TextAlign.Center,
                            maxLines = 2
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AnswerCard(
    lastHeardQuestion: String?,
    answerText: String,
    showVoiceSettingsHelp: Boolean,
    isTablet: Boolean,
    onRepeatVoice: () -> Unit,
    onOpenAppSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = JuntosTheme.colors
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = colors.surface,
        border = BorderStroke(colors.borderWidth, colors.cardBorder),
        shadowElevation = 2.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(18.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.QuestionAnswer,
                            contentDescription = null,
                            tint = colors.accentPrimary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "TE RESPONDO",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = colors.accentPrimary
                        )
                    }

                    OutlinedButton(
                        onClick = onRepeatVoice,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(colors.borderWidth, colors.cardBorder)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VolumeUp,
                            contentDescription = null,
                            tint = colors.inkPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "ESCUCHAR",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.inkPrimary
                        )
                    }
                }

                if (!lastHeardQuestion.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Has dicho: «$lastHeardQuestion»",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.inkSecondary
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = answerText,
                    fontSize = if (isTablet) 24.sp else 20.sp,
                    lineHeight = if (isTablet) 32.sp else 28.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.inkPrimary
                )

                if (showVoiceSettingsHelp) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = StatusWarnBg,
                        border = BorderStroke(1.5.dp, StatusWarnInk.copy(alpha = 0.4f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Si deseas usar el micrófono, revisa que los permisos o servicios de voz estén activos.",
                                fontSize = 14.sp,
                                color = StatusWarnInk,
                                fontWeight = FontWeight.Medium
                            )
                            OutlinedButton(onClick = onOpenAppSettings) {
                                Icon(imageVector = Icons.Rounded.Settings, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Abrir permisos de la app", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BackHomeBigButton(onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .height(64.dp),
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

/**
 * Motor local de reglas por palabras clave (sin internet ni IA externa).
 */
private fun evaluateLocalAskQuery(context: Context, rawQuery: String): LocalAskResult {
    val normalized = normalizeSpanish(rawQuery)
    val localeEs = Locale("es", "ES")
    val savedContacts = LauncherPreferences.getContacts(context)

    fun findMatchingContact(): FavoriteContact? {
        return savedContacts
            .sortedByDescending { it.name.length }
            .firstOrNull { contact ->
                val normalizedName = normalizeSpanish(contact.name)
                normalizedName.isNotBlank() && normalized.contains(normalizedName)
            }
    }

    // 1. Si pide explícitamente llamar/videollamar, priorizamos la agenda
    val asksToCall = normalized.contains("llamar") || normalized.contains("llama") ||
            normalized.contains("videollamada") || normalized.contains("whatsapp") ||
            normalized.contains("meet") || normalized.contains("telefono")

    if (asksToCall) {
        val matched = findMatchingContact()
        if (matched != null) {
            return LocalAskResult(
                answerText = "De acuerdo, te abro las opciones para hablar con ${matched.name}.",
                contactToDial = matched
            )
        }
        val examples = savedContacts.take(3).joinToString(", ") { "llamar a ${it.name}" }
        val hintText = if (examples.isNotBlank()) {
            "¿A quién quieres llamar? Puedes decir por ejemplo: $examples."
        } else {
            "No hay contactos guardados todavía. Un familiar puede añadirlos en Administración."
        }
        return LocalAskResult(answerText = hintText)
    }

    // 2. Abrir la radio
    if (normalized.contains("radio") || normalized.contains("emisora")) {
        return LocalAskResult(
            answerText = "Abriendo la radio.",
            navigateTo = LauncherDestination.Radio
        )
    }

    // 3. Abrir cámara o linterna
    if (normalized.contains("camara") || normalized.contains("linterna") ||
        normalized.contains("hacer foto") || normalized.contains("hacer una foto") ||
        normalized.contains("sacar foto") || normalized.contains("sacar una foto")
    ) {
        return LocalAskResult(
            answerText = "Abriendo la cámara y la linterna.",
            navigateTo = LauncherDestination.Camera
        )
    }

    // 4. Abrir fotos / galería
    if (normalized.contains("foto") || normalized.contains("galeria") ||
        normalized.contains("imagen") || normalized.contains("recuerdo")
    ) {
        return LocalAskResult(
            answerText = "Abriendo tus fotos.",
            navigateTo = LauncherDestination.Photos
        )
    }

    // 5. Consultar batería real de la tablet
    if (normalized.contains("bateria") || normalized.contains("carga") ||
        normalized.contains("pila")
    ) {
        return LocalAskResult(answerText = readBatteryStatusSentence(context))
    }

    // 6. Si dijo directamente el nombre de un contacto (ej. "Ana" o "Enfermero")
    findMatchingContact()?.let { matched ->
        return LocalAskResult(
            answerText = "De acuerdo, te abro las opciones para hablar con ${matched.name}.",
            contactToDial = matched
        )
    }

    // 7. Hora actual
    if (normalized.contains("hora") || normalized.contains("reloj")) {
        val now = LocalDateTime.now()
        val timeText = now.format(DateTimeFormatter.ofPattern("HH:mm", localeEs))
        return LocalAskResult(answerText = "Son las $timeText.")
    }

    // 8. Fecha y día actual
    if (normalized.contains("dia") || normalized.contains("fecha") ||
        normalized.contains("hoy") || normalized.contains("mes") ||
        normalized.contains("semana") || normalized.contains("ano")
    ) {
        val now = LocalDateTime.now()
        val dateText = now.format(
            DateTimeFormatter.ofPattern("EEEE, d 'de' MMMM 'de' yyyy", localeEs)
        )
        return LocalAskResult(answerText = "Hoy es $dateText.")
    }

    // 9. Recordatorios de medicinas (solo si medicinesEnabled es true)
    if (normalized.contains("medicina") || normalized.contains("pastilla") ||
        normalized.contains("medicamento") || normalized.contains("toma")
    ) {
        if (!LauncherPreferences.isMedicinesEnabled(context)) {
            return LocalAskResult(
                answerText = "Los recordatorios de medicinas están desactivados ahora mismo. Un familiar puede activarlos desde Administración."
            )
        }
        val activeMedicines = LauncherPreferences.getMedicines(context).filter { it.isEnabled }
        if (activeMedicines.isEmpty()) {
            return LocalAskResult(
                answerText = "Tienes el módulo de medicinas activo, pero todavía no hay ninguna toma guardada."
            )
        }

        val now = LocalDateTime.now()
        val currentMinutes = now.hour * 60 + now.minute
        val nextToday = activeMedicines.firstOrNull { (it.hour * 60 + it.minute) >= currentMinutes }
        val nextMed = nextToday ?: activeMedicines.first()
        val whenLabel = if (nextToday != null) {
            "hoy a las ${nextMed.formattedTime()}"
        } else {
            "mañana a las ${nextMed.formattedTime()}"
        }
        val noteSuffix = if (nextMed.note.isNotBlank()) " (${nextMed.note})" else ""
        val summaryAll = activeMedicines.joinToString(", ") { "${it.name} a las ${it.formattedTime()}" }

        return LocalAskResult(
            answerText = "Tu próxima medicina es ${nextMed.name}$noteSuffix, $whenLabel. Tus tomas activas son: $summaryAll."
        )
    }

    // 10. Ayuda / ejemplos
    val sampleName = savedContacts.firstOrNull()?.name ?: "Ana"
    if (normalized.contains("puedo") || normalized.contains("pedir") ||
        normalized.contains("ayuda") || normalized.contains("ejemplo") ||
        normalized.contains("hacer")
    ) {
        val medHint = if (LauncherPreferences.isMedicinesEnabled(context)) {
            "• «¿Tengo medicinas?»\n"
        } else {
            ""
        }
        return LocalAskResult(
            answerText = "Puedes pedirme cosas como:\n" +
                    "• «¿Qué hora es?» o «¿Qué día es hoy?»\n" +
                    "• «¿Cuánta batería queda?»\n" +
                    "• «Pon la radio», «Abre fotos» o «Abre la cámara»\n" +
                    "• «Llamar a $sampleName» o «Videollamada a $sampleName»\n" +
                    medHint
        )
    }

    // 11. Respuesta por defecto
    return LocalAskResult(
        answerText = "No estoy seguro de cómo ayudarte con eso. Prueba a decirme: qué hora es, cuánta batería queda, pon la radio, abre fotos, o llamar a $sampleName."
    )
}

private fun readBatteryStatusSentence(context: Context): String {
    val batteryIntent = try {
        context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
    } catch (_: Exception) {
        null
    }
    val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
    val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
    if (level < 0 || scale <= 0) {
        return "No he podido comprobar el nivel de batería en este momento."
    }

    val percentage = ((level * 100f) / scale).toInt().coerceIn(0, 100)
    val status = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
    val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL

    return when {
        isCharging -> "La tablet tiene un $percentage por ciento de batería y se está cargando."
        percentage <= 20 -> "Queda un $percentage por ciento de batería. Conviene poner a cargar la tablet."
        else -> "Queda un $percentage por ciento de batería."
    }
}

private fun normalizeSpanish(input: String): String {
    val decomposed = Normalizer.normalize(input.lowercase(Locale("es", "ES")), Normalizer.Form.NFD)
    return decomposed.replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
}

@Preview(showBackground = true, widthDp = 400, heightDp = 820)
@Composable
private fun AskScreenPreview() {
    JuntosLauncherTheme {
        AskScreen(onBackHome = {})
    }
}