package com.nayarabastida.juntoslauncher.ui

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.nayarabastida.juntoslauncher.FavoriteContact
import com.nayarabastida.juntoslauncher.LauncherPreferences
import com.nayarabastida.juntoslauncher.LauncherSampleData
import com.nayarabastida.juntoslauncher.LauncherSection
import com.nayarabastida.juntoslauncher.ui.theme.BatteryGoodBg
import com.nayarabastida.juntoslauncher.ui.theme.BatteryGoodInk
import com.nayarabastida.juntoslauncher.ui.theme.BatteryLowBg
import com.nayarabastida.juntoslauncher.ui.theme.BatteryLowInk
import com.nayarabastida.juntoslauncher.ui.theme.CardBorder
import com.nayarabastida.juntoslauncher.ui.theme.CardSurface
import com.nayarabastida.juntoslauncher.ui.theme.InkPrimary
import com.nayarabastida.juntoslauncher.ui.theme.InkSecondary
import com.nayarabastida.juntoslauncher.ui.theme.JuntosLauncherTheme
import com.nayarabastida.juntoslauncher.ui.theme.PeriodBg
import com.nayarabastida.juntoslauncher.ui.theme.PeriodInk
import com.nayarabastida.juntoslauncher.ui.theme.WarmBackground
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private data class ClockUiState(
    val timeText: String,
    val dateText: String,
    val dayPeriodText: String
)

private data class BatteryUiState(
    val percentage: Int = 100,
    val isCharging: Boolean = false
)

@Composable
fun HomeScreen(
    onSectionClick: (LauncherSection) -> Unit,
    onOpenAdminRequest: () -> Unit,
    sections: List<LauncherSection> = LauncherSampleData.mainSections
) {
    val context = LocalContext.current
    val isInspectionMode = LocalInspectionMode.current
    val clockState by rememberLiveClockState()
    val batteryState by rememberLiveBatteryState()

    // Cargamos dinámicamente hasta los 3 primeros contactos marcados como favoritos en SharedPreferences
    var favoriteContacts by remember {
        mutableStateOf(
            if (isInspectionMode) LauncherSampleData.favoriteContacts
            else LauncherPreferences.getFavoriteContactsForHome(context)
        )
    }

    // Actualizamos los favoritos también al reanudar la actividad
    if (!isInspectionMode) {
        val lifecycleOwner = LocalLifecycleOwner.current
        DisposableEffect(lifecycleOwner) {
            val observer = LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_RESUME) {
                    favoriteContacts = LauncherPreferences.getFavoriteContactsForHome(context)
                }
            }
            lifecycleOwner.lifecycle.addObserver(observer)
            onDispose {
                lifecycleOwner.lifecycle.removeObserver(observer)
            }
        }
    }

    var selectedContact by remember { mutableStateOf<FavoriteContact?>(null) }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = WarmBackground
    ) {
        /**
         * Diseño 100 % adaptativo mediante BoxWithConstraints:
         * se adapta automáticamente a móvil o tablet y a orientación vertical u horizontal.
         */
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
        ) {
            val isLandscape = maxWidth > maxHeight
            val isTablet = minOf(maxWidth, maxHeight) >= 600.dp
            val isCompactHeight = maxHeight < 480.dp

            val outerPadding = when {
                isTablet -> 24.dp
                isCompactHeight -> 10.dp
                else -> 14.dp
            }
            val blockSpacing = when {
                isTablet -> 20.dp
                isCompactHeight -> 10.dp
                else -> 12.dp
            }

            if (isLandscape) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(outerPadding),
                    horizontalArrangement = Arrangement.spacedBy(blockSpacing)
                ) {
                    Column(
                        modifier = Modifier
                            .weight(0.41f)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(blockSpacing)
                    ) {
                        HeaderCard(
                            clockState = clockState,
                            batteryState = batteryState,
                            isTablet = isTablet,
                            isCompactHeight = isCompactHeight,
                            fillHeight = true,
                            onAdminTrigger = onOpenAdminRequest,
                            modifier = Modifier.weight(
                                if (favoriteContacts.isNotEmpty()) 0.55f else 1f
                            )
                        )

                        if (favoriteContacts.isNotEmpty()) {
                            ContactsRow(
                                contacts = favoriteContacts,
                                isTablet = isTablet,
                                isCompact = isCompactHeight || !isTablet,
                                fillHeight = true,
                                onContactClick = { contact ->
                                    selectedContact = contact
                                },
                                modifier = Modifier.weight(0.45f)
                            )
                        }
                    }

                    ActionButtonsGrid(
                        sections = sections,
                        columns = 3,
                        isTablet = isTablet,
                        isCompact = isCompactHeight,
                        spacing = blockSpacing,
                        onSectionClick = onSectionClick,
                        modifier = Modifier
                            .weight(0.59f)
                            .fillMaxHeight()
                    )
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(outerPadding),
                    verticalArrangement = Arrangement.spacedBy(blockSpacing)
                ) {
                    HeaderCard(
                        clockState = clockState,
                        batteryState = batteryState,
                        isTablet = isTablet,
                        isCompactHeight = false,
                        fillHeight = false,
                        onAdminTrigger = onOpenAdminRequest,
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (favoriteContacts.isNotEmpty()) {
                        ContactsRow(
                            contacts = favoriteContacts,
                            isTablet = isTablet,
                            isCompact = false,
                            fillHeight = false,
                            onContactClick = { contact ->
                                selectedContact = contact
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    ActionButtonsGrid(
                        sections = sections,
                        columns = 2,
                        isTablet = isTablet,
                        isCompact = false,
                        spacing = blockSpacing,
                        onSectionClick = onSectionClick,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    )
                }
            }
        }
    }

    // Diálogo modal para elegir Llamada normal o Videollamada WhatsApp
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
private fun HeaderCard(
    clockState: ClockUiState,
    batteryState: BatteryUiState,
    isTablet: Boolean,
    isCompactHeight: Boolean,
    fillHeight: Boolean,
    onAdminTrigger: () -> Unit,
    modifier: Modifier = Modifier
) {
    val coroutineScope = rememberCoroutineScope()

    val clockFontSize: TextUnit = when {
        isTablet && isCompactHeight -> 52.sp
        isTablet -> 64.sp
        isCompactHeight -> 34.sp
        else -> 48.sp
    }
    val dateFontSize: TextUnit = when {
        isTablet -> 22.sp
        isCompactHeight -> 14.sp
        else -> 19.sp
    }
    val badgeFontSize: TextUnit = when {
        isTablet -> 16.sp
        isCompactHeight -> 11.sp
        else -> 14.sp
    }
    val cardPadding = when {
        isTablet -> 20.dp
        isCompactHeight -> 10.dp
        else -> 14.dp
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = CardSurface,
        border = BorderStroke(1.5.dp, CardBorder),
        shadowElevation = 2.dp
    ) {
        val boxModifier = if (fillHeight) {
            Modifier
                .fillMaxSize()
                .padding(cardPadding)
        } else {
            Modifier
                .fillMaxWidth()
                .padding(cardPadding)
        }

        Box(modifier = boxModifier) {
            IconButton(
                onClick = onAdminTrigger,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(40.dp)
                    .alpha(0.35f)
                    .semantics {
                        contentDescription = "Ajustes de administración protegidos por PIN"
                    }
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = InkSecondary,
                    modifier = Modifier.size(20.dp)
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.CenterStart),
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = clockState.timeText,
                    fontSize = clockFontSize,
                    fontWeight = FontWeight.ExtraBold,
                    color = InkPrimary,
                    lineHeight = clockFontSize,
                    maxLines = 1,
                    modifier = Modifier.pointerInput(Unit) {
                        detectTapGestures(
                            onPress = {
                                val holdJob = coroutineScope.launch {
                                    delay(3000L)
                                    onAdminTrigger()
                                }
                                tryAwaitRelease()
                                holdJob.cancel()
                            }
                        )
                    }
                )

                Spacer(modifier = Modifier.height(if (isCompactHeight) 2.dp else 4.dp))

                Text(
                    text = clockState.dateText,
                    fontSize = dateFontSize,
                    fontWeight = FontWeight.SemiBold,
                    color = InkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(if (isCompactHeight) 6.dp else 10.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = PeriodBg
                    ) {
                        Text(
                            text = clockState.dayPeriodText,
                            fontSize = badgeFontSize,
                            fontWeight = FontWeight.Bold,
                            color = PeriodInk,
                            maxLines = 1,
                            modifier = Modifier.padding(
                                horizontal = if (isCompactHeight) 8.dp else 12.dp,
                                vertical = if (isCompactHeight) 4.dp else 6.dp
                            )
                        )
                    }

                    val isLowBattery = batteryState.percentage <= 20 && !batteryState.isCharging
                    val batteryBg = if (isLowBattery) BatteryLowBg else BatteryGoodBg
                    val batteryInk = if (isLowBattery) BatteryLowInk else BatteryGoodInk
                    val batteryIcon = if (batteryState.isCharging) {
                        Icons.Rounded.BatteryChargingFull
                    } else {
                        Icons.Rounded.BatteryStd
                    }

                    Surface(
                        shape = RoundedCornerShape(50),
                        color = batteryBg
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(
                                horizontal = if (isCompactHeight) 8.dp else 12.dp,
                                vertical = if (isCompactHeight) 4.dp else 6.dp
                            )
                        ) {
                            Icon(
                                imageVector = batteryIcon,
                                contentDescription = null,
                                tint = batteryInk,
                                modifier = Modifier.size(if (isCompactHeight) 14.dp else 18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (batteryState.isCharging) {
                                    "${batteryState.percentage}% cargando"
                                } else {
                                    "${batteryState.percentage}%"
                                },
                                fontSize = badgeFontSize,
                                fontWeight = FontWeight.Bold,
                                color = batteryInk,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ContactsRow(
    contacts: List<FavoriteContact>,
    isTablet: Boolean,
    isCompact: Boolean,
    fillHeight: Boolean,
    onContactClick: (FavoriteContact) -> Unit,
    modifier: Modifier = Modifier
) {
    val spacing = if (isTablet) 14.dp else 10.dp

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(spacing)
    ) {
        contacts.take(3).forEach { contact ->
            FavoriteContactCard(
                contact = contact,
                isTablet = isTablet,
                isCompact = isCompact,
                fillHeight = fillHeight,
                onClick = { onContactClick(contact) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun FavoriteContactCard(
    contact: FavoriteContact,
    isTablet: Boolean,
    isCompact: Boolean,
    fillHeight: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val avatarSize: Dp = when {
        isTablet && isCompact -> 52.dp
        isTablet -> 72.dp
        isCompact -> 38.dp
        else -> 52.dp
    }
    val nameFontSize: TextUnit = when {
        isTablet -> 21.sp
        isCompact -> 13.sp
        else -> 16.sp
    }
    val roleFontSize: TextUnit = when {
        isTablet -> 15.sp
        isCompact -> 11.sp
        else -> 13.sp
    }
    val verticalPadding = when {
        isTablet -> 12.dp
        isCompact -> 5.dp
        else -> 9.dp
    }

    val cardModifier = if (fillHeight) {
        modifier.fillMaxHeight()
    } else {
        modifier
    }

    val contentColumnModifier = if (fillHeight) {
        Modifier
            .fillMaxSize()
            .padding(horizontal = 6.dp, vertical = verticalPadding)
    } else {
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp, vertical = verticalPadding)
    }

    val accessibilityLabel = if (contact.relation.isNotBlank()) {
        "Contactar con ${contact.name}, ${contact.relation}"
    } else {
        "Contactar con ${contact.name}"
    }

    Surface(
        modifier = cardModifier
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .semantics { contentDescription = accessibilityLabel },
        shape = RoundedCornerShape(20.dp),
        color = CardSurface,
        border = BorderStroke(1.5.dp, CardBorder),
        shadowElevation = 2.dp
    ) {
        Column(
            modifier = contentColumnModifier,
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(contentAlignment = Alignment.BottomEnd) {
                if (contact.photoRes != null) {
                    Image(
                        painter = painterResource(id = contact.photoRes),
                        contentDescription = contact.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(avatarSize)
                            .clip(CircleShape)
                            .border(2.dp, contact.avatarInk.copy(alpha = 0.25f), CircleShape)
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(avatarSize)
                            .clip(CircleShape)
                            .background(contact.avatarBg)
                            .border(2.dp, contact.avatarInk.copy(alpha = 0.25f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = contact.name.firstOrNull()?.uppercase() ?: "?",
                            fontSize = (avatarSize.value * 0.44f).sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = contact.avatarInk
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .size(if (isCompact) 17.dp else 21.dp)
                        .clip(CircleShape)
                        .background(TileCallBadgeColor)
                        .border(1.5.dp, CardSurface, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Call,
                        contentDescription = null,
                        tint = CardSurface,
                        modifier = Modifier.size(if (isCompact) 10.dp else 12.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(if (isCompact) 3.dp else 6.dp))

            Text(
                text = contact.name,
                fontSize = nameFontSize,
                fontWeight = FontWeight.Bold,
                color = InkPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )

            // Mostramos el rol (ej. "Hija" o "Médico") de forma discreta y legible si está definido
            if (contact.relation.isNotBlank()) {
                Text(
                    text = contact.relation,
                    fontSize = roleFontSize,
                    fontWeight = FontWeight.Medium,
                    color = InkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

private val TileCallBadgeColor = Color(0xFF1F7A45)

@Composable
private fun ActionButtonsGrid(
    sections: List<LauncherSection>,
    columns: Int,
    isTablet: Boolean,
    isCompact: Boolean,
    spacing: Dp,
    onSectionClick: (LauncherSection) -> Unit,
    modifier: Modifier = Modifier
) {
    val rows = remember(sections, columns) { sections.chunked(columns) }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(spacing)
    ) {
        rows.forEach { rowSections ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.spacedBy(spacing)
            ) {
                rowSections.forEach { section ->
                    LargeSectionTile(
                        section = section,
                        isTablet = isTablet,
                        isCompact = isCompact,
                        onClick = { onSectionClick(section) },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                }
            }
        }
    }
}

@Composable
private fun LargeSectionTile(
    section: LauncherSection,
    isTablet: Boolean,
    isCompact: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val iconSize: Dp = when {
        isTablet -> 54.dp
        isCompact -> 34.dp
        else -> 42.dp
    }
    val labelSize: TextUnit = when {
        isTablet -> 23.sp
        isCompact -> 15.sp
        else -> 18.sp
    }

    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(24.dp))
            .clickable(onClick = onClick)
            .semantics { contentDescription = section.title },
        shape = RoundedCornerShape(24.dp),
        color = section.backgroundColor,
        border = BorderStroke(2.dp, section.borderColor),
        shadowElevation = 2.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = section.icon,
                contentDescription = null,
                tint = section.contentColor,
                modifier = Modifier.size(iconSize)
            )

            Spacer(modifier = Modifier.height(if (isCompact) 6.dp else 10.dp))

            Text(
                text = section.title,
                fontSize = labelSize,
                fontWeight = FontWeight.ExtraBold,
                color = section.contentColor,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun rememberLiveClockState(): State<ClockUiState> {
    val localeEs = remember { Locale("es", "ES") }
    val timeFormatter = remember { DateTimeFormatter.ofPattern("HH:mm", localeEs) }
    val dateFormatter = remember { DateTimeFormatter.ofPattern("EEEE, d 'de' MMMM", localeEs) }

    fun readNow(): ClockUiState {
        val now = LocalDateTime.now()
        val rawDate = now.format(dateFormatter)
        val formattedDate = rawDate.replaceFirstChar { char ->
            if (char.isLowerCase()) char.titlecase(localeEs) else char.toString()
        }
        val period = when (now.hour) {
            in 6..13 -> "POR LA MAÑANA"
            in 14..20 -> "POR LA TARDE"
            else -> "POR LA NOCHE"
        }
        return ClockUiState(
            timeText = now.format(timeFormatter),
            dateText = formattedDate,
            dayPeriodText = period
        )
    }

    val state = remember { mutableStateOf(readNow()) }

    LaunchedEffect(Unit) {
        while (true) {
            state.value = readNow()
            delay(1000L)
        }
    }

    return state
}

@Composable
private fun rememberLiveBatteryState(): State<BatteryUiState> {
    val context = LocalContext.current
    val isInspectionMode = LocalInspectionMode.current
    val batteryState = remember {
        mutableStateOf(
            if (isInspectionMode) BatteryUiState(percentage = 85, isCharging = false)
            else BatteryUiState(percentage = 100, isCharging = false)
        )
    }

    if (!isInspectionMode) {
        DisposableEffect(context) {
            fun parseBatteryIntent(intent: Intent?): BatteryUiState? {
                if (intent == null) return null
                val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
                val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
                val percentage = if (level >= 0 && scale > 0) {
                    ((level * 100f) / scale).toInt().coerceIn(0, 100)
                } else {
                    batteryState.value.percentage
                }
                val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
                val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                        status == BatteryManager.BATTERY_STATUS_FULL
                return BatteryUiState(percentage = percentage, isCharging = isCharging)
            }

            val receiver = object : BroadcastReceiver() {
                override fun onReceive(ctx: Context?, intent: Intent?) {
                    parseBatteryIntent(intent)?.let { updated ->
                        batteryState.value = updated
                    }
                }
            }

            val filter = IntentFilter(Intent.ACTION_BATTERY_CHANGED)
            val initialIntent = ContextCompat.registerReceiver(
                context,
                receiver,
                filter,
                ContextCompat.RECEIVER_NOT_EXPORTED
            )
            parseBatteryIntent(initialIntent)?.let { initial ->
                batteryState.value = initial
            }

            onDispose {
                try {
                    context.unregisterReceiver(receiver)
                } catch (_: IllegalArgumentException) {
                    // Evita fallos si el receptor ya hubiese sido liberado
                }
            }
        }
    }

    return batteryState
}

@Preview(showBackground = true, widthDp = 390, heightDp = 800, name = "Móvil Vertical")
@Composable
private fun HomeScreenPhonePortraitPreview() {
    JuntosLauncherTheme {
        HomeScreen(onSectionClick = {}, onOpenAdminRequest = {})
    }
}

@Preview(showBackground = true, widthDp = 1100, heightDp = 700, name = "Tablet Horizontal")
@Composable
private fun HomeScreenTabletLandscapePreview() {
    JuntosLauncherTheme {
        HomeScreen(onSectionClick = {}, onOpenAdminRequest = {})
    }
}