package com.nayarabastida.juntoslauncher.ui

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import com.nayarabastida.juntoslauncher.LauncherPreferences
import com.nayarabastida.juntoslauncher.ui.theme.CardBorder
import com.nayarabastida.juntoslauncher.ui.theme.CardSurface
import com.nayarabastida.juntoslauncher.ui.theme.InkPrimary
import com.nayarabastida.juntoslauncher.ui.theme.InkSecondary
import com.nayarabastida.juntoslauncher.ui.theme.JuntosLauncherTheme
import com.nayarabastida.juntoslauncher.ui.theme.TileAskBg
import com.nayarabastida.juntoslauncher.ui.theme.TileAskBorder
import com.nayarabastida.juntoslauncher.ui.theme.TileAskInk
import com.nayarabastida.juntoslauncher.ui.theme.WarmBackground
import java.text.Normalizer
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private data class LocalAskResult(
    val answerText: String,
    val contactToDial: FavoriteContact? = null
)

/**
 * Pantalla PREGUNTAR (100 % local, sin IA externa ni conexión a internet):
 * - Botón enorme "TOCA Y HABLA" con RecognizerIntent nativo en español
 * - Botones rápidos de consulta frecuente
 * - Cuadro "TE RESPONDO" con lectura automática mediante TextToSpeech
 * - Busca contactos en la lista dinámica guardada en LauncherPreferences
 */
@Composable
fun AskScreen(
    onBackHome: () -> Unit
) {
    val context = LocalContext.current
    val isInspectionMode = LocalInspectionMode.current

    val medicinesEnabled = remember {
        if (isInspectionMode) false else LauncherPreferences.isMedicinesEnabled(context)
    }

    var lastHeardQuestion by remember { mutableStateOf<String?>(null) }
    var answerText by remember {
        mutableStateOf(
            "Pulsa el botón azul «TOCA Y HABLA» o elige una de las preguntas rápidas."
        )
    }
    var contactForActionDialog by remember { mutableStateOf<FavoriteContact?>(null) }

    var ttsEngine by remember { mutableStateOf<TextToSpeech?>(null) }
    var ttsReady by remember { mutableStateOf(false) }

    fun speakAnswer(text: String) {
        if (ttsReady) {
            ttsEngine?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "ask_screen_tts")
        }
    }

    fun handleQuery(rawQuery: String, showAsHeard: Boolean) {
        if (showAsHeard) {
            lastHeardQuestion = rawQuery
        }
        val result = evaluateLocalAskQuery(context, rawQuery)
        answerText = result.answerText
        speakAnswer(result.answerText)
        if (result.contactToDial != null) {
            contactForActionDialog = result.contactToDial
        }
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
        if (activityResult.resultCode == Activity.RESULT_OK) {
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
    }

    fun startVoiceRecognition() {
        ttsEngine?.stop()

        val speechIntent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "es-ES")
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "es-ES")
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Dime qué necesitas…")
        }

        try {
            speechLauncher.launch(speechIntent)
        } catch (_: ActivityNotFoundException) {
            val noVoiceMsg =
                "Este dispositivo no tiene servicio de micrófono por voz disponible ahora mismo. Puedes usar los botones rápidos."
            answerText = noVoiceMsg
            speakAnswer(noVoiceMsg)
        } catch (_: Exception) {
            val errorMsg = "No se pudo abrir el reconocimiento de voz. Prueba con los botones."
            answerText = errorMsg
            speakAnswer(errorMsg)
        }
    }

    val quickQuestions = remember(medicinesEnabled) {
        buildList {
            add("¿QUÉ HORA ES?" to "¿Qué hora es?")
            add("¿QUÉ DÍA ES?" to "¿Qué día es?")
            if (medicinesEnabled) {
                add("¿TENGO MEDICINAS?" to "¿Tengo medicinas?")
            }
            add("¿QUÉ PUEDO PEDIRTE?" to "¿Qué puedo pedirte?")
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
            val outerPadding = if (isTablet) 24.dp else 16.dp

            if (isLandscape) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(outerPadding),
                    horizontalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .weight(0.46f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "PREGUNTAR",
                            fontSize = if (isTablet) 30.sp else 24.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = InkPrimary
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
                                ttsEngine?.stop()
                                onBackHome()
                            }
                        )
                    }

                    AnswerCard(
                        lastHeardQuestion = lastHeardQuestion,
                        answerText = answerText,
                        isTablet = isTablet,
                        onRepeatVoice = { speakAnswer(answerText) },
                        modifier = Modifier
                            .weight(0.54f)
                            .fillMaxHeight()
                    )
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(outerPadding),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = "PREGUNTAR",
                        fontSize = if (isTablet) 30.sp else 24.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = InkPrimary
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
                        isTablet = isTablet,
                        onRepeatVoice = { speakAnswer(answerText) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    )

                    BackHomeBigButton(
                        onClick = {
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
            onNormalCall = {
                contactForActionDialog = null
                LauncherPreferences.dialPhoneNumber(context, contact.phoneNumber)
            },
            onWhatsAppVideoCall = {
                contactForActionDialog = null
                LauncherPreferences.openWhatsAppChat(context, contact.phoneNumber)
            },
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
    Button(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .height(if (isTablet) 90.dp else 78.dp),
        shape = RoundedCornerShape(22.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = TileAskBg,
            contentColor = TileAskInk
        ),
        border = BorderStroke(2.5.dp, TileAskBorder)
    ) {
        Icon(
            imageVector = Icons.Rounded.Mic,
            contentDescription = null,
            modifier = Modifier.size(if (isTablet) 40.dp else 34.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = "TOCA Y HABLA",
            fontSize = if (isTablet) 26.sp else 22.sp,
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
    val rows = remember(questions) { questions.chunked(2) }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        rows.forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                rowItems.forEach { (label, query) ->
                    OutlinedButton(
                        onClick = { onQuestionClick(query) },
                        modifier = Modifier
                            .weight(1f)
                            .height(if (isTablet) 64.dp else 56.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = CardSurface,
                            contentColor = InkPrimary
                        ),
                        border = BorderStroke(1.5.dp, CardBorder)
                    ) {
                        Text(
                            text = label,
                            fontSize = if (isTablet) 16.sp else 14.sp,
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
    isTablet: Boolean,
    onRepeatVoice: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = CardSurface,
        border = BorderStroke(2.dp, CardBorder),
        shadowElevation = 2.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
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
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "TE RESPONDO",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    OutlinedButton(
                        onClick = onRepeatVoice,
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VolumeUp,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("ESCUCHAR", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    }
                }

                if (!lastHeardQuestion.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Has dicho: «$lastHeardQuestion»",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = InkSecondary
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = answerText,
                    fontSize = if (isTablet) 26.sp else 22.sp,
                    lineHeight = if (isTablet) 35.sp else 30.sp,
                    fontWeight = FontWeight.Bold,
                    color = InkPrimary
                )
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
            .height(68.dp),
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
 * Motor local de reglas por palabras clave (sin internet ni modelos externos).
 * Busca los contactos directamente en la lista guardada en LauncherPreferences.
 */
private fun evaluateLocalAskQuery(context: Context, rawQuery: String): LocalAskResult {
    val normalized = normalizeSpanish(rawQuery)
    val localeEs = Locale("es", "ES")
    val savedContacts = LauncherPreferences.getContacts(context)

    // 1. Regla: Contactar / llamar / videollamar a cualquier contacto guardado
    val matchedContact = savedContacts
        .sortedByDescending { it.name.length }
        .firstOrNull { contact ->
            val normalizedName = normalizeSpanish(contact.name)
            normalizedName.isNotBlank() && normalized.contains(normalizedName)
        }
    if (matchedContact != null) {
        return LocalAskResult(
            answerText = "De acuerdo, te abro las opciones para hablar con ${matchedContact.name}.",
            contactToDial = matchedContact
        )
    }
    if (normalized.contains("llamar") || normalized.contains("llama") ||
        normalized.contains("videollamada") || normalized.contains("whatsapp")
    ) {
        val examples = savedContacts.take(3).joinToString(", ") { "llamar a ${it.name}" }
        val hintText = if (examples.isNotBlank()) {
            "¿A quién quieres llamar? Puedes decir por ejemplo: $examples."
        } else {
            "No hay contactos guardados todavía. Un familiar puede añadirlos en Administración."
        }
        return LocalAskResult(answerText = hintText)
    }

    // 2. Regla: Hora actual
    if (normalized.contains("hora") || normalized.contains("reloj")) {
        val now = LocalDateTime.now()
        val timeText = now.format(DateTimeFormatter.ofPattern("HH:mm", localeEs))
        return LocalAskResult(
            answerText = "Son las $timeText."
        )
    }

    // 3. Regla: Fecha y día actual
    if (normalized.contains("dia") || normalized.contains("fecha") ||
        normalized.contains("hoy") || normalized.contains("mes") ||
        normalized.contains("semana") || normalized.contains("ano")
    ) {
        val now = LocalDateTime.now()
        val dateText = now.format(
            DateTimeFormatter.ofPattern("EEEE, d 'de' MMMM 'de' yyyy", localeEs)
        )
        return LocalAskResult(
            answerText = "Hoy es $dateText."
        )
    }

    // 4. Regla: Recordatorios de medicinas (solo si medicinesEnabled es true)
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

    // 5. Regla: Ayuda / ejemplos
    if (normalized.contains("puedo") || normalized.contains("pedir") ||
        normalized.contains("ayuda") || normalized.contains("ejemplo") ||
        normalized.contains("hacer")
    ) {
        val sampleName = savedContacts.firstOrNull()?.name ?: "Ana"
        val medHint = if (LauncherPreferences.isMedicinesEnabled(context)) {
            "• «¿Tengo medicinas?»\n"
        } else {
            ""
        }
        return LocalAskResult(
            answerText = "Puedes preguntarme cosas sencillas como:\n" +
                    "• «¿Qué hora es?»\n" +
                    "• «¿Qué día es hoy?»\n" +
                    "• «Llamar a $sampleName» o «Videollamada a $sampleName»\n" +
                    medHint
        )
    }

    // 6. Respuesta por defecto si no coincide ninguna regla local
    val sampleName = savedContacts.firstOrNull()?.name ?: "Ana"
    return LocalAskResult(
        answerText = "No estoy seguro de cómo ayudarte con eso. Prueba a preguntarme qué hora es, qué día es hoy, o dime: llamar a $sampleName."
    )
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