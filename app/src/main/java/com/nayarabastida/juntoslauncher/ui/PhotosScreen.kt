package com.nayarabastida.juntoslauncher.ui

import android.content.Context
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.util.Size
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.PhotoLibrary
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
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.nayarabastida.juntoslauncher.DevicePhotoItem
import com.nayarabastida.juntoslauncher.LauncherPreferences
import com.nayarabastida.juntoslauncher.ui.theme.JuntosLauncherTheme
import com.nayarabastida.juntoslauncher.ui.theme.JuntosTheme
import com.nayarabastida.juntoslauncher.ui.theme.StatusWarnBg
import com.nayarabastida.juntoslauncher.ui.theme.StatusWarnInk
import com.nayarabastida.juntoslauncher.ui.theme.TilePhotosBg
import com.nayarabastida.juntoslauncher.ui.theme.TilePhotosBorder
import com.nayarabastida.juntoslauncher.ui.theme.TilePhotosInk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Pantalla FOTOS con carga automática de toda la galería local del dispositivo vía MediaStore:
 * - Ordenada de más recientes a más antiguas.
 * - Miniaturas cargadas de forma asíncrona para no bloquear la interfaz.
 * - Gestión segura de READ_MEDIA_IMAGES / READ_MEDIA_VISUAL_USER_SELECTED / READ_EXTERNAL_STORAGE.
 */
@Composable
fun PhotosScreen(
    onBackHome: () -> Unit
) {
    val context = LocalContext.current
    val isInspectionMode = LocalInspectionMode.current
    val colors = JuntosTheme.colors

    var hasAccess by remember {
        mutableStateOf(if (isInspectionMode) true else LauncherPreferences.hasImagesAccess(context))
    }
    var hasPartialAccessOnly by remember {
        mutableStateOf(
            if (isInspectionMode) false else LauncherPreferences.hasOnlyPartialImagesAccess(context)
        )
    }
    var permissionDeclined by remember { mutableStateOf(false) }
    var permissionAutoRequested by remember { mutableStateOf(false) }
    var refreshSignal by remember { mutableIntStateOf(0) }

    var devicePhotos by remember { mutableStateOf<List<DevicePhotoItem>>(emptyList()) }
    var isLoadingGallery by remember { mutableStateOf(!isInspectionMode) }
    var currentIndex by remember { mutableIntStateOf(0) }
    var showGridView by remember { mutableStateOf(false) }
    var mainBitmap by remember { mutableStateOf<ImageBitmap?>(null) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val currentAccess = LauncherPreferences.hasImagesAccess(context)
        hasAccess = granted || currentAccess
        hasPartialAccessOnly = LauncherPreferences.hasOnlyPartialImagesAccess(context)
        permissionDeclined = !hasAccess
        refreshSignal++
    }

    if (!isInspectionMode) {
        // Pedimos el permiso de galería automáticamente la primera vez si aún no está concedido
        LaunchedEffect(Unit) {
            if (!hasAccess && !permissionAutoRequested) {
                permissionAutoRequested = true
                permissionLauncher.launch(LauncherPreferences.requiredImagesPermission())
            }
        }

        LaunchedEffect(hasAccess, refreshSignal) {
            if (hasAccess) {
                isLoadingGallery = true
                devicePhotos = withContext(Dispatchers.IO) {
                    LauncherPreferences.loadAllDevicePhotos(context)
                }
                if (currentIndex >= devicePhotos.size) {
                    currentIndex = 0
                }
                isLoadingGallery = false
            } else {
                devicePhotos = emptyList()
                isLoadingGallery = false
            }
        }

        val lifecycleOwner = LocalLifecycleOwner.current
        DisposableEffect(lifecycleOwner) {
            val observer = LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_RESUME) {
                    val accessNow = LauncherPreferences.hasImagesAccess(context)
                    hasAccess = accessNow
                    hasPartialAccessOnly = LauncherPreferences.hasOnlyPartialImagesAccess(context)
                    if (accessNow) {
                        permissionDeclined = false
                        refreshSignal++
                    }
                }
            }
            lifecycleOwner.lifecycle.addObserver(observer)
            onDispose {
                lifecycleOwner.lifecycle.removeObserver(observer)
            }
        }
    }

    val totalCount = devicePhotos.size
    val safeIndex = if (totalCount > 0) currentIndex.coerceIn(0, totalCount - 1) else 0
    val thumbnailListState = rememberLazyListState()

    if (!isInspectionMode) {
        LaunchedEffect(devicePhotos, safeIndex, showGridView) {
            mainBitmap = if (!showGridView && devicePhotos.isNotEmpty()) {
                val uri = devicePhotos[safeIndex].uri
                withContext(Dispatchers.IO) {
                    decodeFullPhotoFromUri(context, uri, maxSizePx = 1400)
                }
            } else {
                null
            }
        }

        LaunchedEffect(safeIndex, showGridView, totalCount) {
            if (!showGridView && totalCount > 0) {
                thumbnailListState.animateScrollToItem(safeIndex)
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
            val gridColumns = when {
                isTablet && isLandscape -> 4
                isTablet || isLandscape -> 3
                else -> 2
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(if (isTablet) 24.dp else 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Cabecera
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (totalCount > 0) {
                                "FOTOS (${safeIndex + 1} de $totalCount)"
                            } else {
                                "FOTOS"
                            },
                            fontSize = if (isTablet) 28.sp else 22.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = colors.inkPrimary
                        )
                        Text(
                            text = if (hasAccess) {
                                "Galería automática de la tablet (más recientes primero)"
                            } else {
                                "Permiso necesario para mostrar tus fotos"
                            },
                            fontSize = 15.sp,
                            color = colors.inkSecondary
                        )
                    }

                    if (totalCount > 0) {
                        Button(
                            onClick = { showGridView = !showGridView },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = TilePhotosBg,
                                contentColor = if (colors.isHighContrast) colors.inkPrimary else TilePhotosInk
                            ),
                            border = BorderStroke(
                                width = colors.borderWidth,
                                color = if (colors.isHighContrast) colors.cardBorder else TilePhotosBorder
                            )
                        ) {
                            Icon(
                                imageVector = if (showGridView) Icons.Rounded.Image else Icons.Rounded.GridView,
                                contentDescription = null
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (showGridView) "VER GRANDE" else "VER TODAS",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }

                // Aviso si el usuario eligió acceso limitado en Android 14–16
                if (hasPartialAccessOnly) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = StatusWarnBg,
                        border = BorderStroke(1.dp, StatusWarnInk.copy(alpha = 0.4f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Solo se muestran las fotos seleccionadas. Puedes permitir acceso completo en Ajustes.",
                                fontSize = 13.sp,
                                color = StatusWarnInk,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            OutlinedButton(
                                onClick = { LauncherPreferences.openAppDetailsSettings(context) }
                            ) {
                                Text("Ajustes", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                when {
                    !hasAccess -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            Surface(
                                modifier = Modifier
                                    .widthIn(max = 560.dp)
                                    .fillMaxWidth(),
                                shape = RoundedCornerShape(26.dp),
                                color = colors.surface,
                                border = BorderStroke(colors.borderWidth, colors.cardBorder)
                            ) {
                                Column(
                                    modifier = Modifier.padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(20.dp),
                                        color = TilePhotosBg,
                                        border = BorderStroke(colors.borderWidth, TilePhotosBorder)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.PhotoLibrary,
                                            contentDescription = null,
                                            tint = if (colors.isHighContrast) colors.inkPrimary else TilePhotosInk,
                                            modifier = Modifier
                                                .padding(16.dp)
                                                .size(52.dp)
                                        )
                                    }

                                    Text(
                                        text = "Necesitamos permiso para ver tus fotos",
                                        fontSize = 22.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = colors.inkPrimary,
                                        textAlign = TextAlign.Center
                                    )

                                    Text(
                                        text = if (permissionDeclined) {
                                            "El permiso de fotos está denegado. Pulsa «Abrir Ajustes» → Permisos → Fotos y vídeos para activarlo."
                                        } else {
                                            "Al conceder permiso, aparecerán automáticamente todas las fotos guardadas en la tablet."
                                        },
                                        fontSize = 16.sp,
                                        color = colors.inkSecondary,
                                        textAlign = TextAlign.Center
                                    )

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        if (!permissionDeclined) {
                                            Button(
                                                onClick = {
                                                    permissionLauncher.launch(
                                                        LauncherPreferences.requiredImagesPermission()
                                                    )
                                                },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(56.dp),
                                                shape = RoundedCornerShape(16.dp)
                                            ) {
                                                Text("Permitir fotos", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                            }
                                        }

                                        OutlinedButton(
                                            onClick = { LauncherPreferences.openAppDetailsSettings(context) },
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(56.dp),
                                            shape = RoundedCornerShape(16.dp),
                                            border = BorderStroke(colors.borderWidth, colors.cardBorder)
                                        ) {
                                            Icon(imageVector = Icons.Rounded.Settings, contentDescription = null)
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Abrir Ajustes", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    isLoadingGallery -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Cargando fotos de la tablet…",
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.inkSecondary
                            )
                        }
                    }

                    devicePhotos.isEmpty() -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            Surface(
                                modifier = Modifier
                                    .widthIn(max = 560.dp)
                                    .fillMaxWidth(),
                                shape = RoundedCornerShape(26.dp),
                                color = colors.surface,
                                border = BorderStroke(colors.borderWidth, colors.cardBorder)
                            ) {
                                Column(
                                    modifier = Modifier.padding(28.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PhotoLibrary,
                                        contentDescription = null,
                                        tint = colors.inkSecondary,
                                        modifier = Modifier.size(56.dp)
                                    )
                                    Text(
                                        text = "No hay fotos todavía en la galería",
                                        fontSize = 22.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = colors.inkPrimary,
                                        textAlign = TextAlign.Center
                                    )
                                    Text(
                                        text = "Cuando hagas fotos con la cámara o recibas imágenes en la tablet, aparecerán aquí automáticamente.",
                                        fontSize = 17.sp,
                                        color = colors.inkSecondary,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }

                    showGridView -> {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(gridColumns),
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            contentPadding = PaddingValues(vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            itemsIndexed(devicePhotos, key = { _, item -> item.id }) { index, item ->
                                AsyncGalleryThumbnail(
                                    photoItem = item,
                                    isSelected = index == safeIndex,
                                    onClick = {
                                        currentIndex = index
                                        showGridView = false
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(1f)
                                )
                            }
                        }
                    }

                    else -> {
                        // Visor en grande de la foto seleccionada
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            shape = RoundedCornerShape(26.dp),
                            color = colors.surface,
                            border = BorderStroke(colors.borderWidth, colors.cardBorder),
                            shadowElevation = 2.dp
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                val bitmap = mainBitmap
                                if (bitmap != null) {
                                    Image(
                                        bitmap = bitmap,
                                        contentDescription = devicePhotos[safeIndex].displayName,
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(RoundedCornerShape(18.dp))
                                    )
                                } else {
                                    Text(
                                        text = "Cargando foto…",
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.inkSecondary
                                    )
                                }
                            }
                        }

                        // Tira rápida de miniaturas asíncronas
                        LazyRow(
                            state = thumbnailListState,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(if (isTablet) 96.dp else 76.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            itemsIndexed(devicePhotos, key = { _, item -> item.id }) { index, item ->
                                AsyncGalleryThumbnail(
                                    photoItem = item,
                                    isSelected = index == safeIndex,
                                    onClick = { currentIndex = index },
                                    modifier = Modifier
                                        .size(if (isTablet) 96.dp else 76.dp)
                                )
                            }
                        }

                        // Botones grandes ANTERIOR y SIGUIENTE
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    currentIndex = if (safeIndex == 0) totalCount - 1 else safeIndex - 1
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(62.dp),
                                shape = RoundedCornerShape(18.dp),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = colors.surface,
                                    contentColor = colors.inkPrimary
                                ),
                                border = BorderStroke(colors.borderWidth, colors.cardBorder)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = null,
                                    modifier = Modifier.size(26.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "ANTERIOR",
                                    fontSize = if (isTablet) 20.sp else 16.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }

                            OutlinedButton(
                                onClick = {
                                    currentIndex = (safeIndex + 1) % totalCount
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(62.dp),
                                shape = RoundedCornerShape(18.dp),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = colors.surface,
                                    contentColor = colors.inkPrimary
                                ),
                                border = BorderStroke(colors.borderWidth, colors.cardBorder)
                            ) {
                                Text(
                                    text = "SIGUIENTE",
                                    fontSize = if (isTablet) 20.sp else 16.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                    contentDescription = null,
                                    modifier = Modifier.size(26.dp)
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
}

@Composable
private fun AsyncGalleryThumbnail(
    photoItem: DevicePhotoItem,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isInspectionMode = LocalInspectionMode.current
    val colors = JuntosTheme.colors

    var thumbBitmap by remember(photoItem.id) { mutableStateOf<ImageBitmap?>(null) }

    if (!isInspectionMode) {
        LaunchedEffect(photoItem.id) {
            thumbBitmap = withContext(Dispatchers.IO) {
                loadThumbnailBitmap(context, photoItem.uri)
            }
        }
    }

    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = colors.surface,
        border = BorderStroke(
            width = if (isSelected) 3.5.dp else colors.borderWidth,
            color = if (isSelected) MaterialTheme.colorScheme.primary else colors.cardBorder
        )
    ) {
        val bitmap = thumbBitmap
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = photoItem.displayName,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(colors.background),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Image,
                    contentDescription = null,
                    tint = colors.inkSecondary
                )
            }
        }
    }
}

private fun loadThumbnailBitmap(context: Context, uri: Uri): ImageBitmap? {
    return try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            context.contentResolver.loadThumbnail(uri, Size(300, 300), null).asImageBitmap()
        } else {
            decodeFullPhotoFromUri(context, uri, maxSizePx = 300)
        }
    } catch (_: Exception) {
        decodeFullPhotoFromUri(context, uri, maxSizePx = 300)
    }
}

private fun decodeFullPhotoFromUri(
    context: Context,
    uri: Uri,
    maxSizePx: Int
): ImageBitmap? {
    return try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val source = ImageDecoder.createSource(context.contentResolver, uri)
            ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                val maxDim = maxOf(info.size.width, info.size.height)
                if (maxDim > maxSizePx && maxDim > 0) {
                    val ratio = maxSizePx.toFloat() / maxDim.toFloat()
                    decoder.setTargetSize(
                        (info.size.width * ratio).toInt().coerceAtLeast(1),
                        (info.size.height * ratio).toInt().coerceAtLeast(1)
                    )
                }
            }.asImageBitmap()
        } else {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            }
            var sampleSize = 1
            while (bounds.outWidth / sampleSize > maxSizePx ||
                bounds.outHeight / sampleSize > maxSizePx
            ) {
                sampleSize *= 2
            }
            val opts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, opts)?.asImageBitmap()
            }
        }
    } catch (_: Exception) {
        null
    }
}

@Preview(showBackground = true, widthDp = 400, heightDp = 820)
@Composable
private fun PhotosScreenPreview() {
    JuntosLauncherTheme {
        PhotosScreen(onBackHome = {})
    }
}