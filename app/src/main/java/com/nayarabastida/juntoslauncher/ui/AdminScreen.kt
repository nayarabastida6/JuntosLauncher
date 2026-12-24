package com.nayarabastida.juntoslauncher.ui

import android.Manifest
import android.app.TimePickerDialog
import android.content.pm.PackageManager
import android.database.ContentObserver
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.ContactsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Contacts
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
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.TextButton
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

    // -------------------------------------------------------------------------
    // CONTACTOS SINCRONIZADOS, FAVORITOS Y FOTOS EN filesDir
    // -------------------------------------------------------------------------
    var hasContactsPermission by remember {
        mutableStateOf(if (isInspectionMode) true else LauncherPreferences.hasReadContactsPermission(context))
    }
    var contactsPermissionDeclined by remember { mutableStateOf(false) }
    var contactsRefreshSignal by remember { mutableIntStateOf(0) }
    var contactsList by remember {
        mutableStateOf(if (isInspectionMode) LauncherSampleData.phoneBookContacts else emptyList())
    }
    var contactSearchQuery by remember { mutableStateOf("") }

    // Formulario local de respaldo (solo cuando falta READ_CONTACTS)
    var editingLocalContactId by remember { mutableStateOf<String?>(null) }
    var contactNameInput by remember { mutableStateOf("") }
    var contactPhoneInput by remember { mutableStateOf("") }
    var contactRelationInput by remember { mutableStateOf("") }
    var contactIsFavoriteInput by remember { mutableStateOf(false) }
    var contactFormFeedback by remember { mutableStateOf<Pair<Boolean, String>?>(null) }

    // Diálogo rápido para editar rol/relación en contactos sincronizados
    var relationDialogContact by remember { mutableStateOf<FavoriteContact?>(null) }
    var relationDialogText by remember { mutableStateOf("") }

    // Selector de foto personalizada para cualquier contacto (guardada en filesDir)
    var photoTargetContact by remember { mutableStateOf<FavoriteContact?>(null) }
    val contactPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        val target = photoTargetContact
        photoTargetContact = null
        if (uri != null && target != null) {
            contactsList = LauncherPreferences.saveContactCustomPhoto(context, target, uri)
        }
    }

    val contactsPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasContactsPermission = granted
        contactsPermissionDeclined = !granted
        contactsRefreshSignal++
    }

    val topThreeFavoriteIds = remember(contactsList) {
        contactsList.filter { it.isFavorite }.take(3).map { it.id }.toSet()
    }

    val filteredContacts = remember(contactsList, contactSearchQuery) {
        val q = contactSearchQuery.trim().lowercase(Locale("es", "ES"))
        if (q.isEmpty()) contactsList
        else contactsList.filter {
            it.name.lowercase(Locale("es", "ES")).contains(q) ||
                    it.phoneNumber.contains(q) ||
                    it.relation.lowercase(Locale("es", "ES")).contains(q)
        }
    }

    fun clearLocalContactForm() {
        editingLocalContactId = null
        contactNameInput = ""
        contactPhoneInput = ""
        contactRelationInput = ""
        contactIsFavoriteInput = false
    }

    if (!isInspectionMode) {
        LaunchedEffect(contactsRefreshSignal, hasContactsPermission) {
            contactsList = withContext(Dispatchers.IO) {
                LauncherPreferences.getContacts(context)
            }
        }
    }

    // -------------------------------------------------------------------------
    // MEDICINAS
    // -------------------------------------------------------------------------
    var medicinesEnabled by remember {
        mutableStateOf(if (isInspectionMode) false else LauncherPreferences.isMedicinesEnabled(context))
    }
    var medicinesList by remember {
        mutableStateOf(if (isInspectionMode) emptyList() else LauncherPreferences.getMedicines(context))
    }
    var hasNotificationPermission by remember {
        mutableStateOf(
            if (isInspectionMode || Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) true
            else ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                    PackageManager.PERMISSION_GRANTED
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

    // -------------------------------------------------------------------------
    // RADIO Y MÁS COSAS
    // -------------------------------------------------------------------------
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

    var installedApps by remember {
        mutableStateOf(
            if (isInspectionMode) {
                listOf(InstalledAppInfo("com.ejemplo.brisca", "La Brisca", null))
            } else {
                emptyList()
            }
        )
    }
    var isLoadingApps by remember { mutableStateOf(!isInspectionMode) }
    var approvedPackages by remember {
        mutableStateOf(
            if (isInspectionMode) emptySet()
            else LauncherPreferences.getApprovedAppPackages(context)
        )
    }
    var appSearchQuery by remember { mutableStateOf("") }
    var appsRefreshSignal by remember { mutableIntStateOf(0) }

    val filteredApps = remember(installedApps, appSearchQuery) {
        val q = appSearchQuery.trim().lowercase(Locale("es", "ES"))
        if (q.isEmpty()) installedApps
        else installedApps.filter {
            it.label.lowercase(Locale("es", "ES")).contains(q) ||
                    it.packageName.lowercase(Locale.ROOT).contains(q)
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
        DisposableEffect(lifecycleOwner, context) {
            val observer = LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_RESUME) {
                    isDefaultLauncher = LauncherPreferences.isDefaultLauncher(context)
                    isIgnoringBatteryOpt = LauncherPreferences.isIgnoringBatteryOptimizations(context)
                    canExactAlarms = MedicineAlarmScheduler.canScheduleExactAlarms(context)
                    hasNotificationPermission =
                        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) true
                        else ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                                PackageManager.PERMISSION_GRANTED
                    if (hasNotificationPermission) notificationPermissionDeclined = false

                    val contactsGranted = LauncherPreferences.hasReadContactsPermission(context)
                    hasContactsPermission = contactsGranted
                    if (contactsGranted) contactsPermissionDeclined = false
                    contactsRefreshSignal++
                    appsRefreshSignal++
                }
            }
            lifecycleOwner.lifecycle.addObserver(observer)

            var contactsObserver: ContentObserver? = null
            if (LauncherPreferences.hasReadContactsPermission(context)) {
                contactsObserver = object : ContentObserver(Handler(Looper.getMainLooper())) {
                    override fun onChange(selfChange: Boolean) {
                        contactsRefreshSignal++
                    }
                }
                try {
                    context.contentResolver.registerContentObserver(
                        ContactsContract.Contacts.CONTENT_URI,
                        true,
                        contactsObserver
                    )
                } catch (_: SecurityException) {
                    contactsObserver = null
                }
            }

            onDispose {
                lifecycleOwner.lifecycle.removeObserver(observer)
                contactsObserver?.let {
                    try {
                        context.contentResolver.unregisterContentObserver(it)
                    } catch (_: Exception) {
                    }
                }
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
                                Icon(Icons.Rounded.Warning, null, tint = StatusWarnInk, modifier = Modifier.size(28.dp))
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
                            colors.borderWidth,
                            if (isDefaultLauncher) StatusOkInk.copy(alpha = 0.45f) else StatusWarnInk.copy(alpha = 0.45f)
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
                                Icon(Icons.Rounded.AccessibilityNew, null, tint = colors.accentPrimary, modifier = Modifier.size(28.dp))
                                Spacer(modifier = Modifier.width(10.dp))
                                Text("Accesibilidad visual", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = colors.inkPrimary)
                            }

                            Text("Tamaño de texto", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = colors.inkPrimary)

                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
                                            if (selected) 2.dp else colors.borderWidth,
                                            if (selected) MaterialTheme.colorScheme.primary else colors.cardBorder
                                        )
                                    ) {
                                        Text(option.label, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center, maxLines = 1)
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
                                    Text("Modo alto contraste", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = colors.inkPrimary)
                                    Text("Refuerza bordes y contraste entre fondo y texto", fontSize = 13.sp, color = colors.inkSecondary)
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Switch(checked = highContrastEnabled, onCheckedChange = onHighContrastChange)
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
                            Text("Configuración del sistema", fontSize = 19.sp, fontWeight = FontWeight.Bold, color = colors.inkPrimary)

                            Button(
                                onClick = { LauncherPreferences.openHomeLauncherSettings(context) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(56.dp),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(Icons.Rounded.Home, null)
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
                                Icon(Icons.Rounded.Settings, null)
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
                                Icon(Icons.Rounded.BatterySaver, null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Ajustes de batería de la app", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                            }

                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = colors.background,
                                border = BorderStroke(1.dp, colors.cardBorder)
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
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

                    // 4. Contactos sincronizados, favoritos y foto opcional en filesDir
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
                                Icon(Icons.Rounded.People, null, tint = colors.accentPrimary, modifier = Modifier.size(28.dp))
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text("Contactos y favoritos", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = colors.inkPrimary)
                                    Text(
                                        text = "Mostrando ${topThreeFavoriteIds.size} de 3 favoritos en Inicio",
                                        fontSize = 14.sp,
                                        color = colors.inkSecondary
                                    )
                                }
                            }

                            if (!hasContactsPermission) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = StatusWarnBg,
                                    border = BorderStroke(1.dp, StatusWarnInk.copy(alpha = 0.4f))
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = if (contactsPermissionDeclined) {
                                                "Permiso de contactos denegado. Estás viendo contactos locales de ejemplo; actívalo en Ajustes para sincronizar la agenda real."
                                            } else {
                                                "Permiso de contactos pendiente: concédelo para sincronizar automáticamente la agenda de la tablet."
                                            },
                                            fontSize = 14.sp,
                                            color = StatusWarnInk,
                                            fontWeight = FontWeight.Medium
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            if (!contactsPermissionDeclined) {
                                                OutlinedButton(
                                                    onClick = { contactsPermissionLauncher.launch(Manifest.permission.READ_CONTACTS) }
                                                ) {
                                                    Icon(Icons.Rounded.Contacts, null)
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Text("Permitir contactos", fontWeight = FontWeight.Bold)
                                                }
                                            }
                                            OutlinedButton(
                                                onClick = { LauncherPreferences.openAppDetailsSettings(context) }
                                            ) {
                                                Text("Abrir Ajustes", fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }
                            } else {
                                OutlinedButton(
                                    onClick = { LauncherPreferences.openSystemContactsApp(context) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(52.dp),
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(colors.borderWidth, colors.cardBorder)
                                ) {
                                    Icon(Icons.Rounded.Contacts, null)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Añadir o editar en Contactos del sistema", fontSize = 15.sp, fontWeight = FontWeight.Bold)
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = colors.background,
                                border = BorderStroke(1.dp, colors.cardBorder)
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = "Los 3 primeros marcados como favoritos salen arriba en Inicio. Puedes asignar una foto a cada uno (guardada en local) o usar la de su ficha.",
                                        fontSize = 13.sp,
                                        color = colors.inkSecondary
                                    )
                                    Text(
                                        text = "Contactos de la SIM: si la tablet no los muestra directamente, ábrelos primero en la app nativa de Contactos del sistema e impórtalos a la agenda del dispositivo.",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = colors.inkSecondary
                                    )
                                }
                            }

                            // Si falta permiso de agenda, mantenemos también el formulario local editable
                            if (!hasContactsPermission) {
                                Text(
                                    text = if (editingLocalContactId == null) "Añadir contacto local" else "Editando contacto local",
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
                                    label = { Text("Parentesco o rol opcional (ej. Hija, Médico)") },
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
                                    Text("Mostrar en pantalla principal", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = colors.inkPrimary)
                                    Switch(checked = contactIsFavoriteInput, onCheckedChange = { contactIsFavoriteInput = it })
                                }

                                if (contactFormFeedback != null) {
                                    val (isOk, msg) = contactFormFeedback!!
                                    Text(msg, color = if (isOk) StatusOkInk else DangerRed, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                                }

                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    if (editingLocalContactId != null) {
                                        OutlinedButton(
                                            onClick = {
                                                clearLocalContactForm()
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
                                            when {
                                                cleanName.isBlank() -> contactFormFeedback = false to "Escribe el nombre del contacto."
                                                cleanPhone.count { it.isDigit() } < 3 -> contactFormFeedback = false to "Introduce un número válido."
                                                else -> {
                                                    val targetId = editingLocalContactId ?: UUID.randomUUID().toString()
                                                    val existing = contactsList.firstOrNull { it.id == targetId }
                                                    val (bgColor, inkColor) = if (existing != null) {
                                                        existing.avatarBg to existing.avatarInk
                                                    } else {
                                                        LauncherPreferences.pickAvatarColors(contactsList.size)
                                                    }
                                                    val updated = FavoriteContact(
                                                        id = targetId,
                                                        name = cleanName,
                                                        phoneNumber = cleanPhone,
                                                        avatarBg = bgColor,
                                                        avatarInk = inkColor,
                                                        relation = contactRelationInput.trim(),
                                                        isFavorite = contactIsFavoriteInput,
                                                        customPhotoPath = existing?.customPhotoPath,
                                                        photoRes = existing?.photoRes
                                                    )
                                                    contactsList = LauncherPreferences.upsertLocalContact(context, updated)
                                                    val wasEditing = editingLocalContactId != null
                                                    clearLocalContactForm()
                                                    contactFormFeedback = true to if (wasEditing) "Contacto actualizado." else "Contacto añadido."
                                                }
                                            }
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(52.dp),
                                        shape = RoundedCornerShape(14.dp)
                                    ) {
                                        Icon(Icons.Rounded.PersonAdd, null)
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = if (editingLocalContactId == null) "Guardar contacto" else "Guardar cambios",
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }

                            HorizontalDivider(color = colors.cardBorder)

                            OutlinedTextField(
                                value = contactSearchQuery,
                                onValueChange = { contactSearchQuery = it },
                                label = { Text("Buscar contacto") },
                                leadingIcon = { Icon(Icons.Rounded.Search, null) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )

                            Text(
                                text = if (hasContactsPermission) {
                                    "Contactos sincronizados (${filteredContacts.size})"
                                } else {
                                    "Contactos locales (${filteredContacts.size})"
                                },
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.inkPrimary
                            )

                            if (filteredContacts.isEmpty()) {
                                Text(
                                    text = "No se encontraron contactos. Puedes añadirlos en Contactos del sistema.",
                                    fontSize = 15.sp,
                                    color = colors.inkSecondary
                                )
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    filteredContacts.forEach { contact ->
                                        ContactAdminRow(
                                            contact = contact,
                                            isShownOnHome = contact.id in topThreeFavoriteIds,
                                            isSyncedContact = contact.systemContactId != null,
                                            onToggleFavorite = { checked ->
                                                contactsList = LauncherPreferences.setContactFavorite(context, contact, checked)
                                            },
                                            onPickPhoto = {
                                                photoTargetContact = contact
                                                contactPhotoPicker.launch(
                                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                                )
                                            },
                                            onRemovePhoto = {
                                                contactsList = LauncherPreferences.removeContactCustomPhoto(context, contact)
                                            },
                                            onEdit = {
                                                if (contact.systemContactId != null) {
                                                    relationDialogContact = contact
                                                    relationDialogText = contact.relation
                                                } else {
                                                    editingLocalContactId = contact.id
                                                    contactNameInput = contact.name
                                                    contactPhoneInput = contact.phoneNumber
                                                    contactRelationInput = contact.relation
                                                    contactIsFavoriteInput = contact.isFavorite
                                                    contactFormFeedback = null
                                                }
                                            },
                                            onDeleteLocal = {
                                                contactsList = LauncherPreferences.deleteLocalContact(context, contact.id)
                                                if (editingLocalContactId == contact.id) clearLocalContactForm()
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
                                Icon(Icons.Rounded.Apps, null, tint = colors.accentPrimary, modifier = Modifier.size(28.dp))
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text("Aplicaciones y juegos en MÁS COSAS", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = colors.inkPrimary)
                                    Text("${approvedPackages.size} aprobadas para mostrarse al usuario", fontSize = 14.sp, color = colors.inkSecondary)
                                }
                            }

                            OutlinedTextField(
                                value = appSearchQuery,
                                onValueChange = { appSearchQuery = it },
                                label = { Text("Buscar aplicación o juego") },
                                leadingIcon = { Icon(Icons.Rounded.Search, null) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )

                            when {
                                isLoadingApps -> Text("Cargando aplicaciones instaladas…", fontSize = 15.sp, color = colors.inkSecondary)
                                filteredApps.isEmpty() -> Text("No se encontraron aplicaciones con ese nombre.", fontSize = 15.sp, color = colors.inkSecondary)
                                else -> {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        filteredApps.forEach { app ->
                                            val isApproved = app.packageName in approvedPackages
                                            ApprovedAppAdminRow(
                                                app = app,
                                                isApproved = isApproved,
                                                onToggleApproved = { checked ->
                                                    approvedPackages = LauncherPreferences.setAppApproved(context, app.packageName, checked)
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
                                Icon(Icons.Rounded.Radio, null, tint = colors.accentPrimary, modifier = Modifier.size(28.dp))
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text("Emisoras de radio", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = colors.inkPrimary)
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
                                Text(msg, color = if (isOk) StatusOkInk else DangerRed, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                            }

                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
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
                                            cleanName.isBlank() -> stationFormFeedback = false to "Escribe el nombre de la emisora."
                                            !isValidUrl -> stationFormFeedback = false to "La URL debe empezar por https:// o http://"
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
                                                stationFormFeedback = true to if (wasEditing) "Emisora actualizada." else "Emisora añadida."
                                            }
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(52.dp),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Icon(Icons.Rounded.Add, null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(if (editingStationId == null) "Guardar emisora" else "Guardar cambios", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                }
                            }

                            HorizontalDivider(color = colors.cardBorder)

                            if (radioStationsList.isEmpty()) {
                                Text("No hay emisoras guardadas.", fontSize = 15.sp, color = colors.inkSecondary)
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    radioStationsList.forEach { station ->
                                        RadioStationAdminRow(
                                            station = station,
                                            onToggleEnabled = { checked ->
                                                radioStationsList = LauncherPreferences.upsertRadioStation(
                                                    context,
                                                    station.copy(isEnabled = checked)
                                                )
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
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Icon(Icons.Rounded.Medication, null, tint = colors.accentPrimary, modifier = Modifier.size(28.dp))
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text("Recordatorios de medicinas", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = colors.inkPrimary)
                                        Text(
                                            text = if (medicinesEnabled) "Módulo activo con avisos por voz y alarma." else "Desactivado. Actívalo para programar tomas.",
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
                                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotificationPermission) {
                                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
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
                                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.Info, null, tint = colors.inkSecondary, modifier = Modifier.size(20.dp))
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
                                        Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Text(
                                                text = if (notificationPermissionDeclined) {
                                                    "Las notificaciones fueron denegadas. Actívalas en los ajustes de notificaciones."
                                                } else {
                                                    "Permiso de notificaciones pendiente para avisar con la tablet bloqueada."
                                                },
                                                fontSize = 14.sp,
                                                color = StatusWarnInk,
                                                fontWeight = FontWeight.Medium
                                            )
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                if (!notificationPermissionDeclined) {
                                                    OutlinedButton(
                                                        onClick = { notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }
                                                    ) {
                                                        Icon(Icons.Rounded.NotificationsActive, null)
                                                        Spacer(modifier = Modifier.width(6.dp))
                                                        Text("Permitir", fontWeight = FontWeight.Bold)
                                                    }
                                                }
                                                OutlinedButton(onClick = { LauncherPreferences.openAppNotificationSettings(context) }) {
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
                                        Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Text(
                                                text = "Alarmas exactas no autorizadas: funcionarán con respaldo aproximado del sistema hasta conceder el permiso.",
                                                fontSize = 14.sp,
                                                color = StatusWarnInk,
                                                fontWeight = FontWeight.Medium
                                            )
                                            OutlinedButton(onClick = { LauncherPreferences.openExactAlarmSettings(context) }) {
                                                Icon(Icons.Rounded.Schedule, null)
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("Permitir alarmas exactas", fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }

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
                                    Icon(Icons.Rounded.Schedule, null)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Hora de la toma: ${String.format("%02d:%02d", medHourInput, medMinuteInput)}",
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                if (medFormFeedback != null) {
                                    val (isOk, msg) = medFormFeedback!!
                                    Text(msg, color = if (isOk) StatusOkInk else DangerRed, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                                }

                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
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
                                            if (reminder.isEnabled) MedicineAlarmScheduler.scheduleMedicine(context, reminder)
                                            else MedicineAlarmScheduler.cancelMedicine(context, reminder.id)
                                            val wasEditing = editingMedicineId != null
                                            clearMedicineForm()
                                            medFormFeedback = true to if (wasEditing) "Toma actualizada." else "Toma añadida."
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(52.dp),
                                        shape = RoundedCornerShape(14.dp)
                                    ) {
                                        Icon(Icons.Rounded.Add, null)
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(if (editingMedicineId == null) "Guardar medicina" else "Guardar cambios", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                    }
                                }

                                HorizontalDivider(color = colors.cardBorder)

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
                                                    if (checked) MedicineAlarmScheduler.scheduleMedicine(context, updated)
                                                    else MedicineAlarmScheduler.cancelMedicine(context, updated.id)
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
                                Icon(Icons.Rounded.Lock, null, tint = colors.inkPrimary)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Cambiar PIN de administración", fontSize = 19.sp, fontWeight = FontWeight.Bold, color = colors.inkPrimary)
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
                                    text = "PIN propio configurado (cifrado local SHA-256). Introduce uno nuevo si deseas cambiarlo.",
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
                                Text(message, color = if (isSuccess) StatusOkInk else DangerRed, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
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
                        Icon(Icons.Rounded.Home, null, modifier = Modifier.size(28.dp))
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("VOLVER AL INICIO", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }
    }

    // Diálogo sencillo para editar el parentesco/rol de un contacto sincronizado
    relationDialogContact?.let { target ->
        AlertDialog(
            onDismissRequest = { relationDialogContact = null },
            title = { Text("Rol de ${target.name}", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Opcional: añade una etiqueta visible debajo del nombre (ej. Hija, Médico).")
                    OutlinedTextField(
                        value = relationDialogText,
                        onValueChange = { relationDialogText = it },
                        label = { Text("Parentesco o rol") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        contactsList = LauncherPreferences.updateContactRelation(context, target, relationDialogText)
                        relationDialogContact = null
                    }
                ) {
                    Text("Guardar")
                }
            },
            dismissButton = {
                TextButton(onClick = { relationDialogContact = null }) {
                    Text("Cancelar")
                }
            }
        )
    }
}

@Composable
private fun ContactAdminRow(
    contact: FavoriteContact,
    isShownOnHome: Boolean,
    isSyncedContact: Boolean,
    onToggleFavorite: (Boolean) -> Unit,
    onPickPhoto: () -> Unit,
    onRemovePhoto: () -> Unit,
    onEdit: () -> Unit,
    onDeleteLocal: () -> Unit
) {
    val colors = JuntosTheme.colors
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = colors.background,
        border = BorderStroke(1.dp, colors.cardBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ContactAvatar(contact = contact, size = 48.dp)

                Spacer(modifier = Modifier.width(10.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(contact.name, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = colors.inkPrimary)
                    val subtitle = if (contact.relation.isNotBlank()) {
                        "${contact.phoneNumber} · ${contact.relation}"
                    } else {
                        contact.phoneNumber
                    }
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
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onPickPhoto,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Rounded.AddAPhoto, null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (contact.customPhotoPath != null) "Cambiar foto" else "Foto",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                if (contact.customPhotoPath != null) {
                    OutlinedButton(
                        onClick = onRemovePhoto,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.Close, null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Quitar foto", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                }

                Spacer(modifier = Modifier.weight(1f))

                IconButton(onClick = onEdit) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = if (isSyncedContact) "Editar rol de ${contact.name}" else "Editar ${contact.name}",
                        tint = colors.accentPrimary
                    )
                }

                if (!isSyncedContact) {
                    IconButton(onClick = onDeleteLocal) {
                        Icon(Icons.Rounded.Delete, contentDescription = "Eliminar ${contact.name}", tint = DangerRed)
                    }
                }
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
                Icon(Icons.Rounded.Apps, null, tint = colors.accentPrimary, modifier = Modifier.size(38.dp))
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(app.label, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = colors.inkPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(app.packageName, fontSize = 12.sp, color = colors.inkSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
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
                Text(station.streamUrl, fontSize = 12.sp, color = colors.inkSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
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
                Text("${medicine.formattedTime()} · ${medicine.name}", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = colors.inkPrimary)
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