package com.nayarabastida.juntoslauncher.ui

import android.Manifest
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.VideoCall
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import com.nayarabastida.juntoslauncher.FavoriteContact
import com.nayarabastida.juntoslauncher.LauncherPreferences
import com.nayarabastida.juntoslauncher.LauncherSampleData
import com.nayarabastida.juntoslauncher.ui.theme.JuntosLauncherTheme
import com.nayarabastida.juntoslauncher.ui.theme.JuntosTheme
import com.nayarabastida.juntoslauncher.ui.theme.TileAskBg
import com.nayarabastida.juntoslauncher.ui.theme.TileAskBorder
import com.nayarabastida.juntoslauncher.ui.theme.TileAskInk
import com.nayarabastida.juntoslauncher.ui.theme.TileCallBg
import com.nayarabastida.juntoslauncher.ui.theme.TileCallBorder
import com.nayarabastida.juntoslauncher.ui.theme.TileCallInk
import com.nayarabastida.juntoslauncher.ui.theme.TileMoreBg
import com.nayarabastida.juntoslauncher.ui.theme.TileMoreBorder
import com.nayarabastida.juntoslauncher.ui.theme.TileMoreInk

/**
 * Diálogo modal grande y de alto contraste al pulsar sobre un contacto.
 * - LLAMADA NORMAL: intenta llamada directa (ACTION_CALL con CALL_PHONE) y hace respaldo a ACTION_DIAL.
 * - VIDEOLLAMADA WHATSAPP: intenta videollamada directa vía ContactsContract o abre el chat del contacto.
 * - VIDEOLLAMADA GOOGLE MEET: visible si Meet está instalado en la tablet.
 */
@Composable
fun ContactActionDialog(
    contact: FavoriteContact,
    onNormalCall: () -> Unit = {},
    onWhatsAppVideoCall: () -> Unit = {},
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val isInspectionMode = LocalInspectionMode.current
    val colors = JuntosTheme.colors

    val showGoogleMeetOption = remember(context, isInspectionMode) {
        isInspectionMode || LauncherPreferences.isGoogleMeetInstalled(context)
    }

    val callPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        onNormalCall()
        onDismiss()
        if (granted) {
            LauncherPreferences.placeDirectVoiceCall(context, contact.phoneNumber)
        } else {
            Toast.makeText(
                context,
                "Sin permiso de llamada directa; abrimos el marcador telefónico.",
                Toast.LENGTH_LONG
            ).show()
            LauncherPreferences.dialPhoneNumber(context, contact.phoneNumber)
        }
    }

    fun triggerDirectOrDialCall() {
        val hasTelephony = context.packageManager.hasSystemFeature(PackageManager.FEATURE_TELEPHONY)
        if (!hasTelephony) {
            onNormalCall()
            onDismiss()
            LauncherPreferences.dialPhoneNumber(context, contact.phoneNumber)
            return
        }

        val hasPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CALL_PHONE
        ) == PackageManager.PERMISSION_GRANTED

        if (hasPermission) {
            onNormalCall()
            onDismiss()
            LauncherPreferences.placeDirectVoiceCall(context, contact.phoneNumber)
        } else {
            callPermissionLauncher.launch(Manifest.permission.CALL_PHONE)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .padding(horizontal = 20.dp, vertical = 16.dp)
                .widthIn(max = 460.dp)
                .fillMaxWidth(),
            shape = RoundedCornerShape(28.dp),
            color = colors.surface,
            border = BorderStroke(colors.borderWidth, colors.cardBorder),
            shadowElevation = 8.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 22.dp, vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                ContactAvatar(
                    contact = contact,
                    size = 86.dp
                )

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = contact.name,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = colors.inkPrimary,
                    textAlign = TextAlign.Center
                )

                if (contact.relation.isNotBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = contact.relation,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.inkSecondary,
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = "¿Cómo quieres contactar?",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Medium,
                    color = colors.inkSecondary,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(20.dp))

                // 1. Llamada de voz directa (ACTION_CALL con respaldo a ACTION_DIAL)
                Button(
                    onClick = { triggerDirectOrDialCall() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(68.dp),
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = TileCallBg,
                        contentColor = if (colors.isHighContrast) colors.inkPrimary else TileCallInk
                    ),
                    border = BorderStroke(
                        width = colors.tileBorderWidth,
                        color = if (colors.isHighContrast) colors.cardBorder else TileCallBorder
                    ),
                    contentPadding = PaddingValues(horizontal = 16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Call,
                            contentDescription = null,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "LLAMADA NORMAL",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // 2. Videollamada directa por WhatsApp (prioritaria)
                Button(
                    onClick = {
                        onWhatsAppVideoCall()
                        onDismiss()
                        LauncherPreferences.startWhatsAppVideoCall(context, contact)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(68.dp),
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = TileAskBg,
                        contentColor = if (colors.isHighContrast) colors.inkPrimary else TileAskInk
                    ),
                    border = BorderStroke(
                        width = colors.tileBorderWidth,
                        color = if (colors.isHighContrast) colors.cardBorder else TileAskBorder
                    ),
                    contentPadding = PaddingValues(horizontal = 16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Videocam,
                            contentDescription = null,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "VIDEOLLAMADA WHATSAPP",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1
                        )
                    }
                }

                // 3. Videollamada por Google Meet (si está disponible en la tablet)
                if (showGoogleMeetOption) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = {
                            onDismiss()
                            LauncherPreferences.startGoogleMeetVideoCall(context, contact)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(64.dp),
                        shape = RoundedCornerShape(18.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = TileMoreBg,
                            contentColor = if (colors.isHighContrast) colors.inkPrimary else TileMoreInk
                        ),
                        border = BorderStroke(
                            width = colors.tileBorderWidth,
                            color = if (colors.isHighContrast) colors.cardBorder else TileMoreBorder
                        ),
                        contentPadding = PaddingValues(horizontal = 16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.VideoCall,
                                contentDescription = null,
                                modifier = Modifier.size(28.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "VIDEOLLAMADA MEET",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(60.dp),
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = colors.background,
                        contentColor = colors.inkPrimary
                    ),
                    border = BorderStroke(colors.borderWidth, colors.cardBorder)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = null,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "CANCELAR",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun ContactActionDialogPreview() {
    JuntosLauncherTheme {
        ContactActionDialog(
            contact = LauncherSampleData.favoriteContacts.first(),
            onDismiss = {}
        )
    }
}