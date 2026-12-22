package com.nayarabastida.juntoslauncher

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nayarabastida.juntoslauncher.ui.theme.CardBorder
import com.nayarabastida.juntoslauncher.ui.theme.CardSurface
import com.nayarabastida.juntoslauncher.ui.theme.InkPrimary
import com.nayarabastida.juntoslauncher.ui.theme.InkSecondary
import com.nayarabastida.juntoslauncher.ui.theme.JuntosLauncherTheme
import com.nayarabastida.juntoslauncher.ui.theme.TileAskBg
import com.nayarabastida.juntoslauncher.ui.theme.TileAskBorder
import com.nayarabastida.juntoslauncher.ui.theme.TileAskInk
import com.nayarabastida.juntoslauncher.ui.theme.TileCallBg
import com.nayarabastida.juntoslauncher.ui.theme.TileCallBorder
import com.nayarabastida.juntoslauncher.ui.theme.TileCallInk
import com.nayarabastida.juntoslauncher.ui.theme.WarmBackground
import java.util.Locale

/**
 * Pantalla de alerta a pantalla completa cuando suena un recordatorio de medicina.
 * Muestra el nombre en tamaño gigante, lo lee en voz alta en español con TextToSpeech
 * y ofrece dos botones muy claros: "YA ME LA TOMÉ" y "RECORDAR EN 10 MINUTOS".
 */
class MedicineAlertActivity : ComponentActivity() {

    private var medicineIdState by mutableStateOf("")
    private var medicineNameState by mutableStateOf("")
    private var medicineNoteState by mutableStateOf("")
    private var notificationIdState by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Encendemos y mantenemos activa la pantalla para que la persona mayor vea el aviso al instante
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        readIntentExtras(intent)

        setContent {
            JuntosLauncherTheme {
                MedicineAlertScreen(
                    medicineName = medicineNameState,
                    medicineNote = medicineNoteState,
                    onTakenConfirmed = {
                        dismissNotification()
                        finish()
                    },
                    onSnooze10Minutes = {
                        MedicineAlarmScheduler.scheduleSnooze10Minutes(
                            context = this,
                            medicineId = medicineIdState,
                            medicineName = medicineNameState,
                            medicineNote = medicineNoteState
                        )
                        dismissNotification()
                        Toast.makeText(
                            this,
                            "Te volveremos a avisar en 10 minutos.",
                            Toast.LENGTH_LONG
                        ).show()
                        finish()
                    }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        readIntentExtras(intent)
    }

    private fun readIntentExtras(intent: Intent?) {
        medicineIdState = intent?.getStringExtra(MedicineAlarmReceiver.EXTRA_MEDICINE_ID).orEmpty()
        medicineNameState = intent?.getStringExtra(MedicineAlarmReceiver.EXTRA_MEDICINE_NAME)
            ?.ifBlank { "Tu medicina" } ?: "Tu medicina"
        medicineNoteState = intent?.getStringExtra(MedicineAlarmReceiver.EXTRA_MEDICINE_NOTE).orEmpty()
        notificationIdState = intent?.getIntExtra(
            MedicineAlarmReceiver.EXTRA_NOTIFICATION_ID,
            MedicineAlarmReceiver.notificationIdFor(medicineIdState)
        ) ?: 0
    }

    private fun dismissNotification() {
        if (notificationIdState != 0) {
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            manager?.cancel(notificationIdState)
        }
    }
}

@Composable
private fun MedicineAlertScreen(
    medicineName: String,
    medicineNote: String,
    onTakenConfirmed: () -> Unit,
    onSnooze10Minutes: () -> Unit
) {
    val context = LocalContext.current
    var ttsEngine by remember { mutableStateOf<TextToSpeech?>(null) }
    var ttsReady by remember { mutableStateOf(false) }

    val spokenMessage = remember(medicineName, medicineNote) {
        if (medicineNote.isNotBlank()) {
            "Es hora de tomar $medicineName. Recuerda: $medicineNote."
        } else {
            "Es hora de tomar $medicineName."
        }
    }

    // Evita cerrar el aviso de medicina por error pulsando el botón Atrás
    BackHandler(enabled = true) { }

    // Inicializamos TextToSpeech en español y lo liberamos al salir
    DisposableEffect(context) {
        var engine: TextToSpeech? = null
        engine = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                engine?.language = Locale("es", "ES")
                engine?.setSpeechRate(0.9f)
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

    // Leemos el aviso automáticamente en cuanto el motor de voz esté listo o cambie la medicina
    LaunchedEffect(ttsReady, spokenMessage) {
        if (ttsReady) {
            ttsEngine?.speak(spokenMessage, TextToSpeech.QUEUE_FLUSH, null, "medicine_alert_tts")
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = WarmBackground
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Spacer(modifier = Modifier.height(8.dp))

            // Tarjeta central con el medicamento en tamaño gigante
            Surface(
                modifier = Modifier
                    .widthIn(max = 680.dp)
                    .fillMaxWidth(),
                shape = RoundedCornerShape(30.dp),
                color = CardSurface,
                border = BorderStroke(2.5.dp, TileAskBorder),
                shadowElevation = 6.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 30.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = TileAskBg,
                        border = BorderStroke(1.5.dp, TileAskBorder)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Alarm,
                            contentDescription = null,
                            tint = TileAskInk,
                            modifier = Modifier
                                .padding(18.dp)
                                .size(56.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    Text(
                        text = "HORA DE TU MEDICINA",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = TileAskInk,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = medicineName,
                        fontSize = 40.sp,
                        lineHeight = 46.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = InkPrimary,
                        textAlign = TextAlign.Center
                    )

                    if (medicineNote.isNotBlank()) {
                        Spacer(modifier = Modifier.height(14.dp))
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = WarmBackground,
                            border = BorderStroke(1.5.dp, CardBorder)
                        ) {
                            Text(
                                text = medicineNote,
                                fontSize = 24.sp,
                                lineHeight = 30.sp,
                                fontWeight = FontWeight.Bold,
                                color = InkSecondary,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    OutlinedButton(
                        onClick = {
                            if (ttsReady) {
                                ttsEngine?.speak(
                                    spokenMessage,
                                    TextToSpeech.QUEUE_FLUSH,
                                    null,
                                    "medicine_alert_repeat"
                                )
                            }
                        },
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.5.dp, CardBorder)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VolumeUp,
                            contentDescription = null,
                            tint = InkPrimary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "ESCUCHAR OTRA VEZ",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = InkPrimary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Botones de acción enormes
            Column(
                modifier = Modifier
                    .widthIn(max = 680.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Button(
                    onClick = {
                        ttsEngine?.stop()
                        onTakenConfirmed()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(82.dp),
                    shape = RoundedCornerShape(22.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = TileCallBg,
                        contentColor = TileCallInk
                    ),
                    border = BorderStroke(2.5.dp, TileCallBorder)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        modifier = Modifier.size(34.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "YA ME LA TOMÉ",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                OutlinedButton(
                    onClick = {
                        ttsEngine?.stop()
                        onSnooze10Minutes()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(68.dp),
                    shape = RoundedCornerShape(20.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = CardSurface,
                        contentColor = InkPrimary
                    ),
                    border = BorderStroke(2.dp, CardBorder)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Schedule,
                        contentDescription = null,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "RECORDAR EN 10 MINUTOS",
                        fontSize = 19.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
    }
}