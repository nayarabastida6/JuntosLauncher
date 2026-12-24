package com.nayarabastida.juntoslauncher.ui

import android.Manifest
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.ContactsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Contacts
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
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
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.nayarabastida.juntoslauncher.FavoriteContact
import com.nayarabastida.juntoslauncher.LauncherPreferences
import com.nayarabastida.juntoslauncher.LauncherSampleData
import com.nayarabastida.juntoslauncher.ui.theme.JuntosLauncherTheme
import com.nayarabastida.juntoslauncher.ui.theme.JuntosTheme
import com.nayarabastida.juntoslauncher.ui.theme.StatusWarnBg
import com.nayarabastida.juntoslauncher.ui.theme.StatusWarnInk
import com.nayarabastida.juntoslauncher.ui.theme.TileCallBg
import com.nayarabastida.juntoslauncher.ui.theme.TileCallBorder
import com.nayarabastida.juntoslauncher.ui.theme.TileCallInk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Pantalla LLAMAR sincronizada con la agenda del dispositivo:
 * - Si READ_CONTACTS está concedido, muestra los contactos reales del sistema con su foto o inicial.
 * - Si falta el permiso, muestra aviso claro con botón para concederlo o ir a Ajustes,
 *   manteniendo mientras tanto la lista local de respaldo.
 */
@Composable
fun CallsScreen(
    onBackHome: () -> Unit
) {
    val context = LocalContext.current
    val isInspectionMode = LocalInspectionMode.current
    val colors = JuntosTheme.colors

    var hasContactsPermission by remember {
        mutableStateOf(
            if (isInspectionMode) true else LauncherPreferences.hasReadContactsPermission(context)
        )
    }
    var contactsPermissionDeclined by remember { mutableStateOf(false) }
    var contactsRefreshSignal by remember { mutableIntStateOf(0) }

    var contacts by remember {
        mutableStateOf(
            if (isInspectionMode) LauncherSampleData.phoneBookContacts else emptyList()
        )
    }
    var isLoading by remember { mutableStateOf(!isInspectionMode) }
    var selectedContact by remember { mutableStateOf<FavoriteContact?>(null) }

    val contactsPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasContactsPermission = granted
        contactsPermissionDeclined = !granted
        contactsRefreshSignal++
    }

    if (!isInspectionMode) {
        LaunchedEffect(contactsRefreshSignal, hasContactsPermission) {
            isLoading = true
            contacts = withContext(Dispatchers.IO) {
                LauncherPreferences.getContacts(context)
            }
            isLoading = false
        }

        val lifecycleOwner = LocalLifecycleOwner.current
        DisposableEffect(lifecycleOwner, context) {
            val observer = LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_RESUME) {
                    val granted = LauncherPreferences.hasReadContactsPermission(context)
                    hasContactsPermission = granted
                    if (granted) contactsPermissionDeclined = false
                    contactsRefreshSignal++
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
            val columns = when {
                isTablet && isLandscape -> 3
                isLandscape || isTablet -> 2
                else -> 1
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(if (isTablet) 24.dp else 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "LLAMAR A UN CONTACTO",
                    fontSize = if (isTablet) 30.sp else 24.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = colors.inkPrimary
                )

                Text(
                    text = "Toca sobre la persona con la que quieras hablar.",
                    fontSize = 17.sp,
                    color = colors.inkSecondary
                )

                if (!hasContactsPermission) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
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
                                text = if (contactsPermissionDeclined) {
                                    "Permiso de contactos denegado. Puedes activarlo en Ajustes para ver tu agenda real."
                                } else {
                                    "Estás viendo contactos de ejemplo. Concede el permiso para mostrar los contactos reales de la tablet."
                                },
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = StatusWarnInk
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (!contactsPermissionDeclined) {
                                    OutlinedButton(
                                        onClick = {
                                            contactsPermissionLauncher.launch(
                                                Manifest.permission.READ_CONTACTS
                                            )
                                        }
                                    ) {
                                        Icon(imageVector = Icons.Rounded.Contacts, contentDescription = null)
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Permitir contactos", fontWeight = FontWeight.Bold)
                                    }
                                }
                                OutlinedButton(
                                    onClick = { LauncherPreferences.openAppDetailsSettings(context) }
                                ) {
                                    Icon(imageVector = Icons.Rounded.Settings, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Ajustes", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                when {
                    isLoading -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Cargando agenda…",
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.inkSecondary
                            )
                        }
                    }

                    contacts.isEmpty() -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = "No hay contactos con teléfono en la agenda del dispositivo todavía.",
                                    fontSize = 19.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.inkSecondary,
                                    textAlign = TextAlign.Center
                                )
                                OutlinedButton(
                                    onClick = { LauncherPreferences.openSystemContactsApp(context) },
                                    shape = RoundedCornerShape(16.dp)
                                ) {
                                    Icon(imageVector = Icons.Rounded.Contacts, contentDescription = null)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Abrir Contactos del sistema", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    else -> {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(columns),
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            contentPadding = PaddingValues(vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            items(contacts, key = { it.id }) { contact ->
                                PhoneBookContactCard(
                                    contact = contact,
                                    isTablet = isTablet,
                                    onClick = { selectedContact = contact }
                                )
                            }
                        }
                    }
                }

                Button(
                    onClick = onBackHome,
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
        }
    }

    selectedContact?.let { contact ->
        ContactActionDialog(
            contact = contact,
            onDismiss = {
                selectedContact = null
            }
        )
    }
}

@Composable
private fun PhoneBookContactCard(
    contact: FavoriteContact,
    isTablet: Boolean,
    onClick: () -> Unit
) {
    val colors = JuntosTheme.colors
    val avatarSize = if (isTablet) 72.dp else 62.dp

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(22.dp),
        color = colors.surface,
        border = BorderStroke(colors.borderWidth, colors.cardBorder),
        shadowElevation = 2.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ContactAvatar(
                contact = contact,
                size = avatarSize
            )

            Spacer(modifier = Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = contact.name,
                    fontSize = if (isTablet) 24.sp else 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = colors.inkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (contact.relation.isNotBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = contact.relation,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                        color = colors.inkSecondary
                    )
                }
            }

            Surface(
                shape = CircleShape,
                color = TileCallBg,
                border = BorderStroke(
                    width = colors.borderWidth,
                    color = if (colors.isHighContrast) colors.cardBorder else TileCallBorder
                )
            ) {
                Icon(
                    imageVector = Icons.Rounded.Call,
                    contentDescription = null,
                    tint = if (colors.isHighContrast) colors.inkPrimary else TileCallInk,
                    modifier = Modifier
                        .padding(12.dp)
                        .size(26.dp)
                )
            }
        }
    }
}

@Preview(showBackground = true, widthDp = 400, heightDp = 820)
@Composable
private fun CallsScreenPreview() {
    JuntosLauncherTheme {
        CallsScreen(onBackHome = {})
    }
}