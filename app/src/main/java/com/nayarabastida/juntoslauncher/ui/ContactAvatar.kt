package com.nayarabastida.juntoslauncher.ui

import android.content.Context
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nayarabastida.juntoslauncher.FavoriteContact
import com.nayarabastida.juntoslauncher.ui.theme.JuntosTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Avatar circular reutilizable para contactos:
 * 1. Prioriza la foto local personalizada guardada en filesDir ([FavoriteContact.customPhotoPath]).
 * 2. Si no hay, intenta cargar la foto de la agenda del sistema ([FavoriteContact.systemPhotoUri]).
 * 3. Como respaldo final, muestra la inicial del contacto sobre su paleta legible.
 */
@Composable
fun ContactAvatar(
    contact: FavoriteContact,
    size: Dp,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isInspectionMode = LocalInspectionMode.current
    val colors = JuntosTheme.colors

    var loadedBitmap by remember(contact.customPhotoPath, contact.systemPhotoUri) {
        mutableStateOf<ImageBitmap?>(null)
    }

    if (!isInspectionMode) {
        LaunchedEffect(contact.customPhotoPath, contact.systemPhotoUri) {
            loadedBitmap = withContext(Dispatchers.IO) {
                loadContactBitmap(
                    context = context,
                    customPhotoPath = contact.customPhotoPath,
                    systemPhotoUri = contact.systemPhotoUri,
                    maxSizePx = 256
                )
            }
        }
    }

    val avatarBorderColor = if (colors.isHighContrast) {
        colors.cardBorder
    } else {
        contact.avatarInk.copy(alpha = 0.28f)
    }

    when {
        loadedBitmap != null -> {
            Image(
                bitmap = loadedBitmap!!,
                contentDescription = contact.name,
                contentScale = ContentScale.Crop,
                modifier = modifier
                    .size(size)
                    .clip(CircleShape)
                    .border(2.dp, avatarBorderColor, CircleShape)
            )
        }

        contact.photoRes != null -> {
            Image(
                painter = painterResource(id = contact.photoRes),
                contentDescription = contact.name,
                contentScale = ContentScale.Crop,
                modifier = modifier
                    .size(size)
                    .clip(CircleShape)
                    .border(2.dp, avatarBorderColor, CircleShape)
            )
        }

        else -> {
            Box(
                modifier = modifier
                    .size(size)
                    .clip(CircleShape)
                    .background(contact.avatarBg)
                    .border(2.dp, avatarBorderColor, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = contact.name.firstOrNull()?.uppercase() ?: "?",
                    fontSize = (size.value * 0.43f).sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (colors.isHighContrast) colors.inkPrimary else contact.avatarInk
                )
            }
        }
    }
}

private fun loadContactBitmap(
    context: Context,
    customPhotoPath: String?,
    systemPhotoUri: String?,
    maxSizePx: Int
): ImageBitmap? {
    // 1. Foto personalizada guardada en filesDir
    if (!customPhotoPath.isNullOrBlank()) {
        val file = File(customPhotoPath)
        if (file.exists()) {
            decodeFileDownsampled(file, maxSizePx)?.let { return it }
        }
    }

    // 2. Foto del contacto de Android ContactsContract
    if (!systemPhotoUri.isNullOrBlank()) {
        decodeUriDownsampled(context, Uri.parse(systemPhotoUri), maxSizePx)?.let { return it }
    }

    return null
}

private fun decodeFileDownsampled(file: File, maxSizePx: Int): ImageBitmap? {
    return try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val source = ImageDecoder.createSource(file)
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
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            var sampleSize = 1
            while (bounds.outWidth / sampleSize > maxSizePx ||
                bounds.outHeight / sampleSize > maxSizePx
            ) {
                sampleSize *= 2
            }
            val opts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            BitmapFactory.decodeFile(file.absolutePath, opts)?.asImageBitmap()
        }
    } catch (_: Exception) {
        null
    }
}

private fun decodeUriDownsampled(context: Context, uri: Uri, maxSizePx: Int): ImageBitmap? {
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