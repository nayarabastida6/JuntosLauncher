package com.nayarabastida.juntoslauncher.ui

import android.Manifest
import android.app.TimePickerDialog
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Medication
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.nayarabastida.juntoslauncher.FavoriteContact
import com.nayarabastida.juntoslauncher.InstalledAppInfo
import com.nayarabastida.juntoslauncher.LauncherPreferences
import com.nayarabastida.juntoslauncher.LauncherSampleData
import com.nayarabastida.juntoslauncher.MedicineAlarmScheduler
import com.nayarabastida.juntoslauncher.MedicineReminder
import com.nayarabastida.juntoslauncher.RadioStation
import com.nayarabastida.juntoslauncher.TextScaleOption
import com.nayarabastida.juntoslauncher.ui.theme.DangerRed
import com.nayarabastida.juntoslauncher.ui.theme.JuntosLauncherTheme
import com.nayarabastida.juntoslauncher.ui.theme.JuntosTheme
import com.nayarabastida.juntoslauncher.ui.theme.StatusOkBg
import com.nayarabastida.juntoslauncher.ui.theme.StatusOkInk
import com.nayarabastida.juntoslauncher.ui.theme.StatusWarnBg
import com.nayarabastida.juntoslauncher.ui.theme.StatusWarnInk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale
import java.util.UUID

@Composable
fun AdminScreen(
    textScaleOption: TextScaleOption = JuntosTheme.textScale,
    highContrastEnabled: Boolean = JuntosTheme.colors.isHighContrast,
    onTextScaleChange: (TextScaleOption) -> Unit = {},
    onHighContrastChange: (Boolean) -> Unit = {},
    onBackHome: () -> Unit
) {
    val context = LocalContext.current
    val isInspectionMode = LocalInspectionMode.current
    val colors = JuntosTheme.colors

    var isDefaultLauncher by remember {
        mutableStateOf(if (isInspectionMode) false else LauncherPreferences.isDefaultLauncher(context))
    }
    var isIgnoringBatteryOpt by remember {
        mutableStateOf(if (isInspectionMode) false else LauncherPreferences.isIgnoringBatteryOptimizations(context))
    }
    var isUsingDefaultPin by remember {
        mutableStateOf(if (isInspectionMode) true else LauncherPreferences.isUsingDefaultPin(context))
    }

    // Contactos y favoritos
    var contactsList by remember {
        mutableStateOf(
            if (isInspectionMode) LauncherSampleData.phoneBookContacts
            else LauncherPreferences.getContacts(context)
        )
    }
    var editingContactId by remember { mutableStateOf<String?>(null) }
    var contactNameInput by remember { mutableStateOf("") }
    var contactPhoneInput by remember { mutableStateOf("") }
    var contactRelationInput by remember { mutableStateOf("") }
    var contactIsFavoriteInput by remember { mutableStateOf(false) }
    var contactFormFeedback by remember { mutableStateOf<Pair<Boolean, String>?>(null) }

    val topThreeFavoriteIds = remember(contactsList) {
        contactsList.filter { it.isFavorite }.take(3).map { it.id }.toSet()
    }

    fun clearContactForm() {
        editingContactId = null
        contactNameInput = ""
        contactPhoneInput = ""
        contactRelationInput = ""
        contactIsFavoriteInput = false
    }

    // Medicinas
    var medicinesEnabled by remember {
        mutableStateOf(if (isInspectionMode) false else LauncherPreferences.isMedicinesEnabled(context))
    }
    var medicinesList by remember {
        mutableStateOf(if (isInspectionMode) emptyList() else LauncherPreferences.getMedicines(context))
    }
    var hasNotificationPermission by remember {
        mutableStateOf(
            if (isInspectionMode || Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                true
            } else {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            }
        )
    }
    var notificationPermissionDeclined by remember { mutableStateOf(false) }
    var canExactAlarms by remember {
        mutableStateOf(if (isInspectionMode) true else MedicineAlarmScheduler.canScheduleExactAlarms(context))
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotificationPermission = granted
        notificationPermissionDeclined = !granted
    }

    var editingMedicineId by remember { mutableStateOf<String?>(null) }
    var medNameInput by remember { mutableStateOf("") }
    var medHourInput by remember { mutableIntStateOf(9) }
    var medMinuteInput by remember { mutableIntStateOf(0) }
    var medNoteInput by remember { mutableStateOf("") }
    var medFormFeedback by remember { mutableStateOf<Pair<Boolean, String>?>(null) }

    fun clearMedicineForm() {
        editingMedicineId = null
        medNameInput = ""
        medHourInput = 9
        medMinuteInput = 0
        medNoteInput = ""
    }

    // Emisoras de radio
    var radioStationsList by remember {
        mutableStateOf(
            if (isInspectionMode) LauncherSampleData.defaultRadioStations
            else LauncherPreferences.getRadioStations(context)
        )
    }
    var editingStationId by remember { mutableStateOf<String?>(null) }
    var stationNameInput by remember { mutableStateOf("") }
    var stationUrlInput by remember { mutableStateOf("") }
    var stationSubtitleInput by remember { mutableStateOf("") }
    var stationFormFeedback by remember { mutableStateOf<Pair<Boolean, String>?>(null) }

    fun clearStationForm() {
        editingStationId = null
        stationNameInput = ""
        stationUrlInput = ""
        stationSubtitleInput = ""
    }

    // Aplicaciones y juegos en MÁS COSAS
    var installedApps by remember {
        mutableStateOf(
            if (isInspectionMode) {
                listOf(
                    InstalledAppInfo("com.ejemplo.brisca", "La Brisca", null),
                    InstalledAppInfo("com.ejemplo.ajedrez", "Ajedrez", null)
                )
            } else {
                emptyList()
            }
        )
    }
    var isLoadingApps by remember { mutableStateOf(!isInspectionMode) }
    var approvedPackages by remember {
        mutableStateOf(
            if (isInspectionMode) setOf("com.ejemplo.brisca")
            else LauncherPreferences.getApprovedAppPackages(context)
        )
    }
    var appSearchQuery by remember { mutableStateOf("") }
    var appsRefreshSignal by remember { mutableIntStateOf(0) }

    val filteredApps = remember(installedApps, appSearchQuery) {
        val query = appSearchQuery.trim().lowercase(Locale("es", "ES"))
        if (query.isEmpty()) {
            installedApps
        } else {
            installedApps.filter {
                it.label.lowercase(Locale("es", "ES")).contains(query) ||
                        it.packageName.lowercase(Locale.ROOT).contains(query)
            }
        }
    }

    if (!isInspectionMode) {
        LaunchedEffect(appsRefreshSignal) {
            isLoadingApps = true
            installedApps = withContext(Dispatchers.IO) {
                LauncherPreferences.loadLaunchableApps(context)
            }
            isLoadingApps = false
        }
    }

    // Cambio de PIN
    var newPin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var pinFeedback by remember { mutableStateOf<Pair<Boolean, String>?>(null) }

    if (!isInspectionMode) {
        val lifecycleOwner = LocalLifecycleOwner.current
        DisposableEffect(lifecycleOwner) {
            val observer = LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_RESUME) {
                    isDefaultLauncher = LauncherPreferences.isDefaultLauncher(context)
                    isIgnoringBatteryOpt = LauncherPreferences.isIgnoringBatteryOptimizations(context)
                    canExactAlarms = MedicineAlarmScheduler.canScheduleExactAlarms(context)
                    hasNotificationPermission =
                        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                            true
                        } else {
                            ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.POST_NOTIFICATIONS
                            ) == PackageManager.PERMISSION_GRANTED
                        }
                    if (hasNotificationPermission) {
                        notificationPermissionDeclined = false
                    }
                    appsRefreshSignal++
                }
            }
            lifecycleOwner.lifecycle.addObserver(observer)
            onDispose {
                lifecycleOwner.lifecycle.removeObserver(observer)
            }
        }
    }

    Surface(modifier = Modifier.fillMaxSize(), color = colors.background) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .imePadding()
        ) {
            val isTablet = minOf(maxWidth, maxHeight) >= 600.dp

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(if (isTablet) 28.dp else 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 780.dp)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        text = "Administración de JuntosLauncher",
                        fontSize = if (isTablet) 30.sp else 24.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = colors.inkPrimary
                    )

                    if (isUsingDefaultPin) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            color = StatusWarnBg,
                            border = BorderStroke(colors.borderWidth, StatusWarnInk.copy(alpha = 0.45f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Warning,
                                    contentDescription = null,
                                    tint = StatusWarnInk,
                                    modifier = Modifier.size(28.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = "Sigues usando el PIN por defecto (1234). Te recomendamos cambiarlo por uno propio al final de esta pantalla.",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = StatusWarnInk
                                )
                            }
                        }
                    }

                    // 1. Lanzador predeterminado
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        color = if (isDefaultLauncher) StatusOkBg else StatusWarnBg,
                        border = BorderStroke(
                            width = colors.borderWidth,
                            color = if (isDefaultLauncher) StatusOkInk.copy(alpha = 0.45f) else StatusWarnInk.copy(alpha = 0.45f)
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (isDefaultLauncher) Icons.Rounded.CheckCircle else Icons.Rounded.Warning,
                                contentDescription = null,
                                tint = if (isDefaultLauncher) StatusOkInk else StatusWarnInk,
                                modifier = Modifier.size(32.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = if (isDefaultLauncher) "Lanzador predeterminado ACTIVO" else "Lanzador predeterminado NO configurado",
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isDefaultLauncher) StatusOkInk else StatusWarnInk
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = if (isDefaultLauncher) {
                                        "JuntosLauncher se abrirá al pulsar el botón Inicio del dispositivo."
                                    } else {
                                        "Pulsa el botón inferior para elegir JuntosLauncher como aplicación de inicio."
                                    },
                                    fontSize = 14.sp,
                                    color = if (isDefaultLauncher) StatusOkInk else StatusWarnInk
                                )
                            }
                        }
                    }

                    // 2. Accesibilidad visual
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        color = colors.surface,
                        border = BorderStroke(colors.borderWidth, colors.cardBorder)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.AccessibilityNew,
                                    contentDescription = null,
                                    tint = colors.accentPrimary,
                                    modifier = Modifier.size(28.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "Accesibilidad visual",
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.inkPrimary
                                )
                            }

                            Text(
                                text = "Tamaño de texto",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.inkPrimary
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                TextScaleOption.entries.forEach { option ->
                                    val selected = option == textScaleOption
                                    OutlinedButton(
                                        onClick = { onTextScaleChange(option) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(52.dp),
                                        shape = RoundedCornerShape(14.dp),
                                        contentPadding = PaddingValues(horizontal = 6.dp),
                                        colors = ButtonDefaults.outlinedButtonColors(
                                            containerColor = if (selected) MaterialTheme.colorScheme.primary else colors.background,
                                            contentColor = if (selected) MaterialTheme.colorScheme.onPrimary else colors.inkPrimary
                                        ),
                                        border = BorderStroke(
                                            width = if (selected) 2.dp else colors.borderWidth,
                                            color = if (selected) MaterialTheme.colorScheme.primary else colors.cardBorder
                                        )
                                    ) {
                                        Text(
                                            text = option.label,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            textAlign = TextAlign.Center,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onHighContrastChange(!highContrastEnabled) }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Modo alto contraste",
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.inkPrimary
                                    )
                                    Text(
                                        text = "Refuerza bordes y contraste entre fondo y texto",
                                        fontSize = 13.sp,
                                        color = colors.inkSecondary
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Switch(
                                    checked = highContrastEnabled,
                                    onCheckedChange = onHighContrastChange
                                )
                            }
                        }
                    }

                    // 3. Configuración del sistema y batería
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        color = colors.surface,
                        border = BorderStroke(colors.borderWidth, colors.cardBorder)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "Configuración del sistema",
                                fontSize = 19.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.inkPrimary
                            )

                            Button(
                                onClick = { LauncherPreferences.openHomeLauncherSettings(context) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(56.dp),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(imageVector = Icons.Rounded.Home, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Elegir lanzador predeterminado", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                            }

                            OutlinedButton(
                                onClick = { LauncherPreferences.openGeneralSettings(context) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(56.dp),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(colors.borderWidth, colors.cardBorder)
                            ) {
                                Icon(imageVector = Icons.Rounded.Settings, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Abrir Ajustes del sistema", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                            }

                            OutlinedButton(
                                onClick = { LauncherPreferences.openBatterySettings(context) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(56.dp),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(colors.borderWidth, colors.cardBorder)
                            ) {
                                Icon(imageVector = Icons.Rounded.BatterySaver, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Ajustes de batería de la app", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                            }

                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = colors.background,
                                border = BorderStroke(1.dp, colors.cardBorder)
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = if (isIgnoringBatteryOpt) {
                                            "Batería sin restricciones activa: buen ajuste para recordatorios puntuales."
                                        } else {
                                            "Consejo de batería: si activas recordatorios de medicinas, conviene poner JuntosLauncher en «Sin restricciones» en los ajustes de batería para que Android no retrase ni detenga las alarmas en reposo."
                                        },
                                        fontSize = 13.sp,
                                        color = colors.inkSecondary
                                    )
                                    Text(
                                        text = "Nota: La barra superior de notificaciones del sistema se deja por defecto para evitar conflictos al abrir otras aplicaciones o juegos.",
                                        fontSize = 13.sp,
                                        color = colors.inkSecondary
                                    )
                                }
                            }
                        }
                    }

                    // 4. Contactos y favoritos
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        color = colors.surface,
                        border = BorderStroke(colors.borderWidth, colors.cardBorder)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.People,
                                    contentDescription = null,
                                    tint = colors.accentPrimary,
                                    modifier = Modifier.size(28.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "Contactos y favoritos",
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.inkPrimary
                                    )
                                    Text(
                                        text = "Mostrando ${topThreeFavoriteIds.size} de 3 favoritos en Inicio",
                                        fontSize = 14.sp,
                                        color = colors.inkSecondary
                                    )
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = colors.background,
                                border = BorderStroke(1.dp, colors.cardBorder)
                            ) {
                                Text(
                                    text = "Los 3 primeros contactos marcados como favoritos («Mostrar en pantalla principal») son los que aparecerán arriba en Inicio. Todos saldrán en LLAMAR y en PREGUNTAR.",
                                    fontSize = 14.sp,
                                    color = colors.inkSecondary,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }

                            Text(
                                text = if (editingContactId == null) "Añadir contacto nuevo" else "Editando contacto seleccionado",
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.inkPrimary
                            )

                            OutlinedTextField(
                                value = contactNameInput,
                                onValueChange = {
                                    contactNameInput = it
                                    contactFormFeedback = null
                                },
                                label = { Text("Nombre (ej. Ana)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )

                            OutlinedTextField(
                                value = contactPhoneInput,
                                onValueChange = { value ->
                                    if (value.length <= 20) {
                                        contactPhoneInput = value
                                        contactFormFeedback = null
                                    }
                                },
                                label = { Text("Número de teléfono (ej. 600000001)") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                modifier = Modifier.fillMaxWidth()
                            )

                            OutlinedTextField(
                                value = contactRelationInput,
                                onValueChange = { contactRelationInput = it },
                                label = { Text("Parentesco o nota opcional (ej. Hija, Médico)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { contactIsFavoriteInput = !contactIsFavoriteInput }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Mostrar en pantalla principal",
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.inkPrimary
                                    )
                                    Text(
                                        text = "Marcar como favorito en Inicio (máximo 3 visibles)",
                                        fontSize = 13.sp,
                                        color = colors.inkSecondary
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Switch(
                                    checked = contactIsFavoriteInput,
                                    onCheckedChange = { contactIsFavoriteInput = it }
                                )
                            }

                            if (contactFormFeedback != null) {
                                val (isOk, msg) = contactFormFeedback!!
                                Text(
                                    text = msg,
                                    color = if (isOk) StatusOkInk else DangerRed,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                if (editingContactId != null) {
                                    OutlinedButton(
                                        onClick = {
                                            clearContactForm()
                                            contactFormFeedback = null
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(52.dp),
                                        shape = RoundedCornerShape(14.dp)
                                    ) {
                                        Text("Cancelar", fontWeight = FontWeight.Bold)
                                    }
                                }

                                Button(
                                    onClick = {
                                        val cleanName = contactNameInput.trim()
                                        val cleanPhone = contactPhoneInput.trim()
                                        val digitCount = cleanPhone.count { it.isDigit() }

                                        when {
                                            cleanName.isBlank() -> {
                                                contactFormFeedback = false to "Escribe el nombre del contacto."
                                            }
                                            digitCount < 3 -> {
                                                contactFormFeedback = false to "Introduce un número de teléfono válido."
                                            }
                                            else -> {
                                                val targetId = editingContactId ?: UUID.randomUUID().toString()
                                                val existing = contactsList.firstOrNull { it.id == targetId }
                                                val (bgColor, inkColor) = if (existing != null) {
                                                    existing.avatarBg to existing.avatarInk
                                                } else {
                                                    LauncherPreferences.pickAvatarColors(contactsList.size)
                                                }

                                                val updatedContact = FavoriteContact(
                                                    id = targetId,
                                                    name = cleanName,
                                                    phoneNumber = cleanPhone,
                                                    avatarBg = bgColor,
                                                    avatarInk = inkColor,
                                                    relation = contactRelationInput.trim(),
                                                    isFavorite = contactIsFavoriteInput,
                                                    photoRes = existing?.photoRes
                                                )

                                                contactsList = LauncherPreferences.upsertContact(context, updatedContact)
                                                val wasEditing = editingContactId != null
                                                clearContactForm()
                                                contactFormFeedback = true to if (wasEditing) {
                                                    "Contacto actualizado."
                                                } else {
                                                    "Contacto añadido correctamente."
                                                }
                                            }
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(52.dp),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Icon(imageVector = Icons.Rounded.PersonAdd, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (editingContactId == null) "Guardar contacto" else "Guardar cambios",
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            HorizontalDivider(color = colors.cardBorder)

                            Text(
                                text = "Contactos guardados (${contactsList.size})",
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.inkPrimary
                            )

                            if (contactsList.isEmpty()) {
                                Text("No hay contactos guardados todavía.", fontSize = 15.sp, color = colors.inkSecondary)
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    contactsList.forEach { contact ->
                                        ContactAdminRow(
                                            contact = contact,
                                            isShownOnHome = contact.id in topThreeFavoriteIds,
                                            onToggleFavorite = { checked ->
                                                val updated = contact.copy(isFavorite = checked)
                                                contactsList = LauncherPreferences.upsertContact(context, updated)
                                                if (editingContactId == contact.id) {
                                                    contactIsFavoriteInput = checked
                                                }
                                            },
                                            onEdit = {
                                                editingContactId = contact.id
                                                contactNameInput = contact.name
                                                contactPhoneInput = contact.phoneNumber
                                                contactRelationInput = contact.relation
                                                contactIsFavoriteInput = contact.isFavorite
                                                contactFormFeedback = null
                                            },
                                            onDelete = {
                                                contactsList = LauncherPreferences.deleteContact(context, contact.id)
                                                if (editingContactId == contact.id) clearContactForm()
                                                contactFormFeedback = null
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 5. Aplicaciones y juegos en MÁS COSAS
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        color = colors.surface,
                        border = BorderStroke(colors.borderWidth, colors.cardBorder)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.Apps,
                                    contentDescription = null,
                                    tint = colors.accentPrimary,
                                    modifier = Modifier.size(28.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "Aplicaciones y juegos en MÁS COSAS",
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.inkPrimary
                                    )
                                    Text(
                                        text = "${approvedPackages.size} aprobadas para mostrarse al usuario",
                                        fontSize = 14.sp,
                                        color = colors.inkSecondary
                                    )
                                }
                            }

                            Text(
                                text = "Marca las aplicaciones o juegos instalados que quieres que aparezcan dentro de MÁS COSAS.",
                                fontSize = 14.sp,
                                color = colors.inkSecondary
                            )

                            OutlinedTextField(
                                value = appSearchQuery,
                                onValueChange = { appSearchQuery = it },
                                label = { Text("Buscar aplicación o juego") },
                                leadingIcon = { Icon(imageVector = Icons.Rounded.Search, contentDescription = null) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )

                            when {
                                isLoadingApps -> {
                                    Text("Cargando aplicaciones instaladas…", fontSize = 15.sp, color = colors.inkSecondary)
                                }
                                filteredApps.isEmpty() -> {
                                    Text("No se encontraron aplicaciones con ese nombre.", fontSize = 15.sp, color = colors.inkSecondary)
                                }
                                else -> {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        filteredApps.forEach { app ->
                                            val isApproved = app.packageName in approvedPackages
                                            ApprovedAppAdminRow(
                                                app = app,
                                                isApproved = isApproved,
                                                onToggleApproved = { checked ->
                                                    approvedPackages = LauncherPreferences.setAppApproved(
                                                        context = context,
                                                        packageName = app.packageName,
                                                        approved = checked
                                                    )
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 6. Emisoras de radio
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        color = colors.surface,
                        border = BorderStroke(colors.borderWidth, colors.cardBorder)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.Radio,
                                    contentDescription = null,
                                    tint = colors.accentPrimary,
                                    modifier = Modifier.size(28.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "Emisoras de radio",
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.inkPrimary
                                    )
                                    Text(
                                        text = "${radioStationsList.count { it.isEnabled }} activas de ${radioStationsList.size} guardadas",
                                        fontSize = 14.sp,
                                        color = colors.inkSecondary
                                    )
                                }
                            }

                            Text(
                                text = if (editingStationId == null) "Añadir nueva emisora" else "Editando emisora seleccionada",
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.inkPrimary
                            )

                            OutlinedTextField(
                                value = stationNameInput,
                                onValueChange = {
                                    stationNameInput = it
                                    stationFormFeedback = null
                                },
                                label = { Text("Nombre (ej. RNE Nacional)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )

                            OutlinedTextField(
                                value = stationUrlInput,
                                onValueChange = {
                                    stationUrlInput = it
                                    stationFormFeedback = null
                                },
                                label = { Text("URL de emisión (https://...)") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                                modifier = Modifier.fillMaxWidth()
                            )

                            OutlinedTextField(
                                value = stationSubtitleInput,
                                onValueChange = { stationSubtitleInput = it },
                                label = { Text("Descripción opcional (ej. Música y noticias)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )

                            if (stationFormFeedback != null) {
                                val (isOk, msg) = stationFormFeedback!!
                                Text(
                                    text = msg,
                                    color = if (isOk) StatusOkInk else DangerRed,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                if (editingStationId != null) {
                                    OutlinedButton(
                                        onClick = {
                                            clearStationForm()
                                            stationFormFeedback = null
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(52.dp),
                                        shape = RoundedCornerShape(14.dp)
                                    ) {
                                        Text("Cancelar", fontWeight = FontWeight.Bold)
                                    }
                                }

                                Button(
                                    onClick = {
                                        val cleanName = stationNameInput.trim()
                                        val cleanUrl = stationUrlInput.trim()
                                        val isValidUrl = cleanUrl.startsWith("https://", ignoreCase = true) ||
                                                cleanUrl.startsWith("http://", ignoreCase = true)

                                        when {
                                            cleanName.isBlank() -> {
                                                stationFormFeedback = false to "Escribe el nombre de la emisora."
                                            }
                                            !isValidUrl -> {
                                                stationFormFeedback = false to "La URL debe empezar por https:// o http://"
                                            }
                                            else -> {
                                                val targetId = editingStationId ?: UUID.randomUUID().toString()
                                                val existing = radioStationsList.firstOrNull { it.id == targetId }
                                                val updatedStation = RadioStation(
                                                    id = targetId,
                                                    name = cleanName,
                                                    streamUrl = cleanUrl,
                                                    subtitle = stationSubtitleInput.trim(),
                                                    isEnabled = existing?.isEnabled ?: true
                                                )

                                                radioStationsList = LauncherPreferences.upsertRadioStation(context, updatedStation)
                                                val wasEditing = editingStationId != null
                                                clearStationForm()
                                                stationFormFeedback = true to if (wasEditing) {
                                                    "Emisora actualizada."
                                                } else {
                                                    "Emisora añadida correctamente."
                                                }
                                            }
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(52.dp),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Icon(imageVector = Icons.Rounded.Add, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (editingStationId == null) "Guardar emisora" else "Guardar cambios",
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            HorizontalDivider(color = colors.cardBorder)

                            Text(
                                text = "Emisoras guardadas (${radioStationsList.size})",
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.inkPrimary
                            )

                            if (radioStationsList.isEmpty()) {
                                Text("No hay emisoras guardadas.", fontSize = 15.sp, color = colors.inkSecondary)
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    radioStationsList.forEach { station ->
                                        RadioStationAdminRow(
                                            station = station,
                                            onToggleEnabled = { checked ->
                                                val updated = station.copy(isEnabled = checked)
                                                radioStationsList = LauncherPreferences.upsertRadioStation(context, updated)
                                            },
                                            onEdit = {
                                                editingStationId = station.id
                                                stationNameInput = station.name
                                                stationUrlInput = station.streamUrl
                                                stationSubtitleInput = station.subtitle
                                                stationFormFeedback = null
                                            },
                                            onDelete = {
                                                radioStationsList = LauncherPreferences.deleteRadioStation(context, station.id)
                                                if (editingStationId == station.id) clearStationForm()
                                                stationFormFeedback = null
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 7. Recordatorios de medicinas
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        color = colors.surface,
                        border = BorderStroke(colors.borderWidth, colors.cardBorder)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Medication,
                                        contentDescription = null,
                                        tint = colors.accentPrimary,
                                        modifier = Modifier.size(28.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            text = "Recordatorios de medicinas",
                                            fontSize = 20.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = colors.inkPrimary
                                        )
                                        Text(
                                            text = if (medicinesEnabled) {
                                                "Módulo activo con avisos por voz y alarma."
                                            } else {
                                                "Desactivado. Actívalo para programar tomas."
                                            },
                                            fontSize = 14.sp,
                                            color = colors.inkSecondary
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.width(12.dp))

                                Switch(
                                    checked = medicinesEnabled,
                                    onCheckedChange = { enabled ->
                                        medicinesEnabled = enabled
                                        LauncherPreferences.setMedicinesEnabled(context, enabled)
                                        if (enabled) {
                                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                                !hasNotificationPermission
                                            ) {
                                                notificationPermissionLauncher.launch(
                                                    Manifest.permission.POST_NOTIFICATIONS
                                                )
                                            }
                                            MedicineAlarmScheduler.rescheduleAllActiveMedicines(context)
                                        } else {
                                            MedicineAlarmScheduler.cancelAllMedicines(context)
                                            medFormFeedback = null
                                        }
                                    }
                                )
                            }

                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = colors.background,
                                border = BorderStroke(1.dp, colors.cardBorder)
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Info,
                                        contentDescription = null,
                                        tint = colors.inkSecondary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Es una herramienta de recordatorio personal y no sustituye un sistema médico ni supervisión sanitaria.",
                                        fontSize = 13.sp,
                                        color = colors.inkSecondary
                                    )
                                }
                            }

                            if (medicinesEnabled) {
                                HorizontalDivider(color = colors.cardBorder)

                                if (!hasNotificationPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = StatusWarnBg,
                                        border = BorderStroke(1.dp, StatusWarnInk.copy(alpha = 0.35f))
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(
                                                text = if (notificationPermissionDeclined) {
                                                    "Las notificaciones fueron denegadas. Actívalas en los ajustes de notificaciones para recibir los avisos."
                                                } else {
                                                    "Permiso de notificaciones pendiente: sin él, el aviso no aparecerá si la tablet está bloqueada."
                                                },
                                                fontSize = 14.sp,
                                                color = StatusWarnInk,
                                                fontWeight = FontWeight.Medium
                                            )
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                if (!notificationPermissionDeclined) {
                                                    OutlinedButton(
                                                        onClick = {
                                                            notificationPermissionLauncher.launch(
                                                                Manifest.permission.POST_NOTIFICATIONS
                                                            )
                                                        }
                                                    ) {
                                                        Icon(imageVector = Icons.Rounded.NotificationsActive, contentDescription = null)
                                                        Spacer(modifier = Modifier.width(6.dp))
                                                        Text("Permitir", fontWeight = FontWeight.Bold)
                                                    }
                                                }
                                                OutlinedButton(
                                                    onClick = { LauncherPreferences.openAppNotificationSettings(context) }
                                                ) {
                                                    Text("Ajustes de notificaciones", fontWeight = FontWeight.Bold)
                                                }
                                            }
                                        }
                                    }
                                }

                                if (!canExactAlarms) {
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = StatusWarnBg,
                                        border = BorderStroke(1.dp, StatusWarnInk.copy(alpha = 0.35f))
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(
                                                text = "Alarmas exactas no autorizadas: funcionarán con respaldo aproximado del sistema hasta que concedas el permiso.",
                                                fontSize = 14.sp,
                                                color = StatusWarnInk,
                                                fontWeight = FontWeight.Medium
                                            )
                                            OutlinedButton(
                                                onClick = { LauncherPreferences.openExactAlarmSettings(context) }
                                            ) {
                                                Icon(imageVector = Icons.Rounded.Schedule, contentDescription = null)
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("Permitir alarmas exactas", fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }

                                Text(
                                    text = if (editingMedicineId == null) "Añadir nueva toma" else "Editando toma seleccionada",
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.inkPrimary
                                )

                                OutlinedTextField(
                                    value = medNameInput,
                                    onValueChange = {
                                        medNameInput = it
                                        medFormFeedback = null
                                    },
                                    label = { Text("Nombre del medicamento (ej. Sintrom)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )

                                OutlinedTextField(
                                    value = medNoteInput,
                                    onValueChange = { medNoteInput = it },
                                    label = { Text("Nota opcional (ej. Con el desayuno)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )

                                OutlinedButton(
                                    onClick = {
                                        TimePickerDialog(
                                            context,
                                            { _, selectedHour, selectedMinute ->
                                                medHourInput = selectedHour
                                                medMinuteInput = selectedMinute
                                            },
                                            medHourInput,
                                            medMinuteInput,
                                            true
                                        ).show()
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(54.dp),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Icon(imageVector = Icons.Rounded.Schedule, contentDescription = null)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Hora de la toma: ${
                                            String.format("%02d:%02d", medHourInput, medMinuteInput)
                                        } (toca para cambiar)",
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                if (medFormFeedback != null) {
                                    val (isOk, msg) = medFormFeedback!!
                                    Text(
                                        text = msg,
                                        color = if (isOk) StatusOkInk else DangerRed,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    if (editingMedicineId != null) {
                                        OutlinedButton(
                                            onClick = {
                                                clearMedicineForm()
                                                medFormFeedback = null
                                            },
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(52.dp),
                                            shape = RoundedCornerShape(14.dp)
                                        ) {
                                            Text("Cancelar", fontWeight = FontWeight.Bold)
                                        }
                                    }

                                    Button(
                                        onClick = {
                                            val cleanName = medNameInput.trim()
                                            if (cleanName.isBlank()) {
                                                medFormFeedback = false to "Escribe el nombre del medicamento."
                                                return@Button
                                            }

                                            val targetId = editingMedicineId ?: UUID.randomUUID().toString()
                                            val currentExisting = medicinesList.firstOrNull { it.id == targetId }
                                            val reminder = MedicineReminder(
                                                id = targetId,
                                                name = cleanName,
                                                hour = medHourInput,
                                                minute = medMinuteInput,
                                                note = medNoteInput.trim(),
                                                isEnabled = currentExisting?.isEnabled ?: true
                                            )

                                            medicinesList = LauncherPreferences.upsertMedicine(context, reminder)
                                            if (reminder.isEnabled) {
                                                MedicineAlarmScheduler.scheduleMedicine(context, reminder)
                                            } else {
                                                MedicineAlarmScheduler.cancelMedicine(context, reminder.id)
                                            }

                                            val wasEditing = editingMedicineId != null
                                            clearMedicineForm()
                                            medFormFeedback = true to if (wasEditing) {
                                                "Toma actualizada y programada."
                                            } else {
                                                "Toma añadida y programada."
                                            }
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(52.dp),
                                        shape = RoundedCornerShape(14.dp)
                                    ) {
                                        Icon(imageVector = Icons.Rounded.Add, contentDescription = null)
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = if (editingMedicineId == null) "Guardar medicina" else "Guardar cambios",
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }

                                HorizontalDivider(color = colors.cardBorder)

                                Text(
                                    text = "Tomas guardadas (${medicinesList.size})",
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.inkPrimary
                                )

                                if (medicinesList.isEmpty()) {
                                    Text("Todavía no hay ninguna medicina añadida.", fontSize = 15.sp, color = colors.inkSecondary)
                                } else {
                                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        medicinesList.forEach { medicine ->
                                            MedicineAdminRow(
                                                medicine = medicine,
                                                onToggleEnabled = { checked ->
                                                    val updated = medicine.copy(isEnabled = checked)
                                                    medicinesList = LauncherPreferences.upsertMedicine(context, updated)
                                                    if (checked) {
                                                        MedicineAlarmScheduler.scheduleMedicine(context, updated)
                                                    } else {
                                                        MedicineAlarmScheduler.cancelMedicine(context, updated.id)
                                                    }
                                                },
                                                onEdit = {
                                                    editingMedicineId = medicine.id
                                                    medNameInput = medicine.name
                                                    medHourInput = medicine.hour
                                                    medMinuteInput = medicine.minute
                                                    medNoteInput = medicine.note
                                                    medFormFeedback = null
                                                },
                                                onDelete = {
                                                    MedicineAlarmScheduler.cancelMedicine(context, medicine.id)
                                                    medicinesList = LauncherPreferences.deleteMedicine(context, medicine.id)
                                                    if (editingMedicineId == medicine.id) clearMedicineForm()
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 8. Cambio de PIN (SHA-256 + salt)
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        color = colors.surface,
                        border = BorderStroke(colors.borderWidth, colors.cardBorder)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(imageVector = Icons.Rounded.Lock, contentDescription = null, tint = colors.inkPrimary)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Cambiar PIN de administración",
                                    fontSize = 19.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.inkPrimary
                                )
                            }

                            if (isUsingDefaultPin) {
                                Text(
                                    text = "Aviso: Estás usando el PIN por defecto (1234). Cámbialo por un código numérico propio de al menos 4 cifras.",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = StatusWarnInk
                                )
                            } else {
                                Text(
                                    text = "PIN propio configurado (guardado con cifrado local SHA-256). Introduce uno nuevo si deseas cambiarlo.",
                                    fontSize = 14.sp,
                                    color = colors.inkSecondary
                                )
                            }

                            OutlinedTextField(
                                value = newPin,
                                onValueChange = { value ->
                                    if (value.length <= 8 && value.all { it.isDigit() }) {
                                        newPin = value
                                        pinFeedback = null
                                    }
                                },
                                label = { Text("Nuevo PIN") },
                                singleLine = true,
                                visualTransformation = PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                                modifier = Modifier.fillMaxWidth()
                            )

                            OutlinedTextField(
                                value = confirmPin,
                                onValueChange = { value ->
                                    if (value.length <= 8 && value.all { it.isDigit() }) {
                                        confirmPin = value
                                        pinFeedback = null
                                    }
                                },
                                label = { Text("Repetir nuevo PIN") },
                                singleLine = true,
                                visualTransformation = PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                                modifier = Modifier.fillMaxWidth()
                            )

                            if (pinFeedback != null) {
                                val (isSuccess, message) = pinFeedback!!
                                Text(
                                    text = message,
                                    color = if (isSuccess) StatusOkInk else DangerRed,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }

                            Button(
                                onClick = {
                                    when {
                                        newPin.length < 4 -> pinFeedback = false to "El PIN debe tener al menos 4 dígitos."
                                        newPin != confirmPin -> pinFeedback = false to "Los dos PIN no coinciden."
                                        else -> {
                                            LauncherPreferences.saveAdminPin(context, newPin)
                                            isUsingDefaultPin = LauncherPreferences.isUsingDefaultPin(context)
                                            newPin = ""
                                            confirmPin = ""
                                            pinFeedback = true to "PIN actualizado de forma segura."
                                        }
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Text("Guardar nuevo PIN", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    // 9. Volver al inicio
                    Button(
                        onClick = onBackHome,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(68.dp),
                        shape = RoundedCornerShape(18.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Icon(imageVector = Icons.Rounded.Home, contentDescription = null, modifier = Modifier.size(28.dp))
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("VOLVER AL INICIO", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun ContactAdminRow(
    contact: FavoriteContact,
    isShownOnHome: Boolean,
    onToggleFavorite: (Boolean) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val colors = JuntosTheme.colors
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = colors.background,
        border = BorderStroke(1.dp, colors.cardBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(contact.avatarBg)
                    .border(1.5.dp, contact.avatarInk.copy(alpha = 0.3f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = contact.name.firstOrNull()?.uppercase() ?: "?",
                    fontSize = 19.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (colors.isHighContrast) colors.inkPrimary else contact.avatarInk
                )
            }

            Spacer(modifier = Modifier.width(10.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(contact.name, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = colors.inkPrimary)
                val subtitle = if (contact.relation.isNotBlank()) "${contact.phoneNumber} · ${contact.relation}" else contact.phoneNumber
                Text(subtitle, fontSize = 14.sp, color = colors.inkSecondary)

                if (isShownOnHome) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Surface(shape = RoundedCornerShape(50), color = StatusOkBg) {
                        Text(
                            text = "EN INICIO",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = StatusOkInk,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                } else if (contact.isFavorite) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Surface(shape = RoundedCornerShape(50), color = StatusWarnBg) {
                        Text(
                            text = "FAVORITO (en espera, ya hay 3)",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = StatusWarnInk,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            Switch(checked = contact.isFavorite, onCheckedChange = onToggleFavorite)
            IconButton(onClick = onEdit) {
                Icon(Icons.Rounded.Edit, contentDescription = "Editar ${contact.name}", tint = colors.accentPrimary)
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Rounded.Delete, contentDescription = "Eliminar ${contact.name}", tint = DangerRed)
            }
        }
    }
}

@Composable
private fun ApprovedAppAdminRow(
    app: InstalledAppInfo,
    isApproved: Boolean,
    onToggleApproved: (Boolean) -> Unit
) {
    val colors = JuntosTheme.colors
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable { onToggleApproved(!isApproved) },
        shape = RoundedCornerShape(14.dp),
        color = colors.background,
        border = BorderStroke(1.dp, colors.cardBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (app.icon != null) {
                Image(
                    bitmap = app.icon,
                    contentDescription = app.label,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(10.dp))
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.Apps,
                    contentDescription = null,
                    tint = colors.accentPrimary,
                    modifier = Modifier.size(38.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = app.label,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.inkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = app.packageName,
                    fontSize = 12.sp,
                    color = colors.inkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(8.dp))
            Switch(checked = isApproved, onCheckedChange = onToggleApproved)
        }
    }
}

@Composable
private fun RadioStationAdminRow(
    station: RadioStation,
    onToggleEnabled: (Boolean) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val colors = JuntosTheme.colors
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = colors.background,
        border = BorderStroke(1.dp, colors.cardBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(station.name, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = colors.inkPrimary)
                if (station.subtitle.isNotBlank()) {
                    Text(station.subtitle, fontSize = 14.sp, color = colors.inkSecondary)
                }
                Text(
                    text = station.streamUrl,
                    fontSize = 12.sp,
                    color = colors.inkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Switch(checked = station.isEnabled, onCheckedChange = onToggleEnabled)
            IconButton(onClick = onEdit) {
                Icon(Icons.Rounded.Edit, contentDescription = "Editar ${station.name}", tint = colors.accentPrimary)
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Rounded.Delete, contentDescription = "Eliminar ${station.name}", tint = DangerRed)
            }
        }
    }
}

@Composable
private fun MedicineAdminRow(
    medicine: MedicineReminder,
    onToggleEnabled: (Boolean) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val colors = JuntosTheme.colors
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = colors.background,
        border = BorderStroke(1.dp, colors.cardBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${medicine.formattedTime()} · ${medicine.name}",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.inkPrimary
                )
                if (medicine.note.isNotBlank()) {
                    Text(medicine.note, fontSize = 14.sp, color = colors.inkSecondary)
                }
            }

            Switch(checked = medicine.isEnabled, onCheckedChange = onToggleEnabled)
            IconButton(onClick = onEdit) {
                Icon(Icons.Rounded.Edit, contentDescription = "Editar ${medicine.name}", tint = colors.accentPrimary)
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Rounded.Delete, contentDescription = "Eliminar ${medicine.name}", tint = DangerRed)
            }
        }
    }
}

@Preview(showBackground = true, widthDp = 420, heightDp = 980)
@Composable
private fun AdminScreenPreview() {
    JuntosLauncherTheme {
        AdminScreen(onBackHome = {})
    }
}