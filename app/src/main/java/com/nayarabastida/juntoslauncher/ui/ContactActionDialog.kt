package com.nayarabastida.juntoslauncher.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.nayarabastida.juntoslauncher.FavoriteContact
import com.nayarabastida.juntoslauncher.LauncherSampleData
import com.nayarabastida.juntoslauncher.ui.theme.JuntosLauncherTheme
import com.nayarabastida.juntoslauncher.ui.theme.JuntosTheme
import com.nayarabastida.juntoslauncher.ui.theme.TileAskBg
import com.nayarabastida.juntoslauncher.ui.theme.TileAskBorder
import com.nayarabastida.juntoslauncher.ui.theme.TileAskInk
import com.nayarabastida.juntoslauncher.ui.theme.TileCallBg
import com.nayarabastida.juntoslauncher.ui.theme.TileCallBorder
import com.nayarabastida.juntoslauncher.ui.theme.TileCallInk

/**
 * Diálogo modal grande y de alto contraste al pulsar sobre un contacto.
 * Respeta el tamaño de texto y el modo alto contraste de la Fase 4.
 */
@Composable
fun ContactActionDialog(
    contact: FavoriteContact,
    onNormalCall: () -> Unit,
    onWhatsAppVideoCall: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = JuntosTheme.colors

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
                val avatarBorderColor = if (colors.isHighContrast) {
                    colors.cardBorder
                } else {
                    contact.avatarInk.copy(alpha = 0.3f)
                }

                if (contact.photoRes != null) {
                    Image(
                        painter = painterResource(id = contact.photoRes),
                        contentDescription = contact.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(84.dp)
                            .clip(CircleShape)
                            .border(2.5.dp, avatarBorderColor, CircleShape)
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(84.dp)
                            .clip(CircleShape)
                            .background(contact.avatarBg)
                            .border(2.5.dp, avatarBorderColor, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = contact.name.firstOrNull()?.uppercase() ?: "?",
                            fontSize = 36.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (colors.isHighContrast) colors.inkPrimary else contact.avatarInk
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = contact.name,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = colors.inkPrimary,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = "¿Cómo quieres contactar?",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Medium,
                    color = colors.inkSecondary,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(22.dp))

                Button(
                    onClick = onNormalCall,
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

                Spacer(modifier = Modifier.height(14.dp))

                Button(
                    onClick = onWhatsAppVideoCall,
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
            onNormalCall = {},
            onWhatsAppVideoCall = {},
            onDismiss = {}
        )
    }
}