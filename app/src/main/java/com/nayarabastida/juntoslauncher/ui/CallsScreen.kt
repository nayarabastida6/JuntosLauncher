package com.nayarabastida.juntoslauncher.ui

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
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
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
import com.nayarabastida.juntoslauncher.ui.theme.TileCallBg
import com.nayarabastida.juntoslauncher.ui.theme.TileCallBorder
import com.nayarabastida.juntoslauncher.ui.theme.TileCallInk

@Composable
fun CallsScreen(
    onBackHome: () -> Unit
) {
    val context = LocalContext.current
    val isInspectionMode = LocalInspectionMode.current
    val colors = JuntosTheme.colors

    var contacts by remember {
        mutableStateOf(
            if (isInspectionMode) LauncherSampleData.phoneBookContacts
            else LauncherPreferences.getContacts(context)
        )
    }
    var selectedContact by remember { mutableStateOf<FavoriteContact?>(null) }

    if (!isInspectionMode) {
        val lifecycleOwner = LocalLifecycleOwner.current
        DisposableEffect(lifecycleOwner) {
            val observer = LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_RESUME) {
                    contacts = LauncherPreferences.getContacts(context)
                }
            }
            lifecycleOwner.lifecycle.addObserver(observer)
            onDispose {
                lifecycleOwner.lifecycle.removeObserver(observer)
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
                verticalArrangement = Arrangement.spacedBy(14.dp)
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

                if (contacts.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No hay contactos guardados todavía.\nUn familiar puede añadirlos desde Administración.",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.inkSecondary,
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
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
            onNormalCall = {
                selectedContact = null
                LauncherPreferences.dialPhoneNumber(context, contact.phoneNumber)
            },
            onWhatsAppVideoCall = {
                selectedContact = null
                LauncherPreferences.openWhatsAppChat(context, contact.phoneNumber)
            },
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
    val avatarBorder = if (colors.isHighContrast) colors.cardBorder else contact.avatarInk.copy(alpha = 0.25f)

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
            if (contact.photoRes != null) {
                Image(
                    painter = painterResource(id = contact.photoRes),
                    contentDescription = contact.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(avatarSize)
                        .clip(CircleShape)
                        .border(2.dp, avatarBorder, CircleShape)
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(avatarSize)
                        .clip(CircleShape)
                        .background(contact.avatarBg)
                        .border(2.dp, avatarBorder, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = contact.name.firstOrNull()?.uppercase() ?: "?",
                        fontSize = 28.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (colors.isHighContrast) colors.inkPrimary else contact.avatarInk
                    )
                }
            }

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