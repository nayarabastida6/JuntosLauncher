package com.nayarabastida.juntoslauncher.ui

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nayarabastida.juntoslauncher.LauncherSampleData
import com.nayarabastida.juntoslauncher.LocalPhotoItem
import com.nayarabastida.juntoslauncher.ui.theme.CardBorder
import com.nayarabastida.juntoslauncher.ui.theme.CardSurface
import com.nayarabastida.juntoslauncher.ui.theme.InkPrimary
import com.nayarabastida.juntoslauncher.ui.theme.InkSecondary
import com.nayarabastida.juntoslauncher.ui.theme.JuntosLauncherTheme
import com.nayarabastida.juntoslauncher.ui.theme.TilePhotosBg
import com.nayarabastida.juntoslauncher.ui.theme.TilePhotosBorder
import com.nayarabastida.juntoslauncher.ui.theme.TilePhotosInk
import com.nayarabastida.juntoslauncher.ui.theme.WarmBackground
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Pantalla FOTOS sencilla y segura (sin permisos invasivos ni internet):
 * - Permite ver la colección local de ejemplo con botones grandes de ANTERIOR y SIGUIENTE.
 * - Incluye un botón claro para elegir fotos reales de la tablet mediante el selector oficial del sistema
 *   (Photo Picker) y verlas en el mismo visor grande.
 */
@Composable
fun PhotosScreen(
    onBackHome: () -> Unit,
    samplePhotos: List<LocalPhotoItem> = LauncherSampleData.sampleLocalPhotos
) {
    val context = LocalContext.current

    var pickedUris by remember { mutableStateOf<List<Uri>>(emptyList()) }
    var currentIndex by remember { mutableIntStateOf(0) }
    var loadedBitmap by remember { mutableStateOf<ImageBitmap?>(null) }

    val showingPickedPhotos = pickedUris.isNotEmpty()
    val totalCount = if (showingPickedPhotos) pickedUris.size else samplePhotos.size
    val safeIndex = if (totalCount > 0) currentIndex.coerceIn(0, totalCount - 1) else 0

    // Selector moderno del sistema que no requiere permisos de almacenamiento en Android 13–16
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 25)
    ) { uris ->
        if (uris.isNotEmpty()) {
            pickedUris = uris
            currentIndex = 0
        }
    }

    // Decodificamos en segundo plano la foto actual de la tablet cuando el usuario ha elegido imágenes
    LaunchedEffect(pickedUris, safeIndex) {
        loadedBitmap = if (showingPickedPhotos) {
            val uri = pickedUris[safeIndex]
            withContext(Dispatchers.IO) {
                decodeSampledBitmapFromUri(context, uri, maxSizePx = 1280)
            }
        } else {
            null
        }
    }

    fun openTabletGalleryPicker() {
        try {
            photoPickerLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
        } catch (_: Exception) {
            Toast.makeText(
                context,
                "No se pudo abrir el selector de fotos en este dispositivo.",
                Toast.LENGTH_LONG
            ).show()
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

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(if (isTablet) 24.dp else 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "FOTOS (${safeIndex + 1} de $totalCount)",
                            fontSize = if (isTablet) 28.sp else 22.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = InkPrimary
                        )
                        Text(
                            text = if (showingPickedPhotos) {
                                "Fotos elegidas de la tablet"
                            } else {
                                "Álbum de recuerdos de ejemplo"
                            },
                            fontSize = 15.sp,
                            color = InkSecondary
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (showingPickedPhotos) {
                            OutlinedButton(
                                onClick = {
                                    pickedUris = emptyList()
                                    currentIndex = 0
                                },
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(imageVector = Icons.Rounded.Refresh, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Ejemplos", fontWeight = FontWeight.Bold)
                            }
                        }

                        Button(
                            onClick = { openTabletGalleryPicker() },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = TilePhotosBg,
                                contentColor = TilePhotosInk
                            ),
                            border = BorderStroke(1.5.dp, TilePhotosBorder)
                        ) {
                            Icon(imageVector = Icons.Rounded.PhotoLibrary, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isLandscape || isTablet) "FOTOS DE LA TABLET" else "GALERÍA",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }

                // Visor central amplio
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    shape = RoundedCornerShape(26.dp),
                    color = CardSurface,
                    border = BorderStroke(2.dp, CardBorder),
                    shadowElevation = 2.dp
                ) {
                    if (showingPickedPhotos) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            val bitmap = loadedBitmap
                            if (bitmap != null) {
                                Image(
                                    bitmap = bitmap,
                                    contentDescription = "Foto ${safeIndex + 1}",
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
                                    color = InkSecondary
                                )
                            }
                        }
                    } else if (samplePhotos.isNotEmpty()) {
                        val item = samplePhotos[safeIndex]
                        SamplePhotoCardContent(
                            item = item,
                            isTablet = isTablet,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                // Controles grandes ANTERIOR y SIGUIENTE
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            if (totalCount > 0) {
                                currentIndex = if (safeIndex == 0) totalCount - 1 else safeIndex - 1
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(64.dp),
                        shape = RoundedCornerShape(18.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = CardSurface,
                            contentColor = InkPrimary
                        ),
                        border = BorderStroke(2.dp, CardBorder)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = null,
                            modifier = Modifier.size(26.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "ANTERIOR",
                            fontSize = if (isTablet) 20.sp else 17.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            if (totalCount > 0) {
                                currentIndex = (safeIndex + 1) % totalCount
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(64.dp),
                        shape = RoundedCornerShape(18.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = CardSurface,
                            contentColor = InkPrimary
                        ),
                        border = BorderStroke(2.dp, CardBorder)
                    ) {
                        Text(
                            text = "SIGUIENTE",
                            fontSize = if (isTablet) 20.sp else 17.sp,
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

                // Botón grande de volver al inicio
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
private fun SamplePhotoCardContent(
    item: LocalPhotoItem,
    isTablet: Boolean,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .padding(16.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(item.backgroundColor)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        if (item.photoRes != null) {
            Image(
                painter = painterResource(id = item.photoRes),
                contentDescription = item.title,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(16.dp))
            )
            Spacer(modifier = Modifier.height(14.dp))
        } else {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = CardSurface.copy(alpha = 0.85f)
            ) {
                Icon(
                    imageVector = item.icon,
                    contentDescription = null,
                    tint = item.accentColor,
                    modifier = Modifier
                        .padding(26.dp)
                        .size(if (isTablet) 96.dp else 74.dp)
                )
            }
            Spacer(modifier = Modifier.height(20.dp))
        }

        Text(
            text = item.title,
            fontSize = if (isTablet) 30.sp else 25.sp,
            fontWeight = FontWeight.ExtraBold,
            color = item.accentColor,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = item.caption,
            fontSize = if (isTablet) 21.sp else 18.sp,
            fontWeight = FontWeight.SemiBold,
            color = InkPrimary,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = item.dateLabel,
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium,
            color = InkSecondary,
            textAlign = TextAlign.Center
        )
    }
}

/**
 * Decodifica una imagen desde su Uri reduciendo su resolución de forma segura para evitar errores de memoria.
 */
private fun decodeSampledBitmapFromUri(
    context: Context,
    uri: Uri,
    maxSizePx: Int
): ImageBitmap? {
    return try {
        val boundsOptions = BitmapFactory.Options().apply {
            inJustDecodeBounds = true
        }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, boundsOptions)
        }

        var sampleSize = 1
        while (boundsOptions.outWidth / sampleSize > maxSizePx ||
            boundsOptions.outHeight / sampleSize > maxSizePx
        ) {
            sampleSize *= 2
        }

        val decodeOptions = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
        }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOptions)?.asImageBitmap()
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