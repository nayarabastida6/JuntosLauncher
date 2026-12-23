package com.nayarabastida.juntoslauncher.ui

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FlashlightOff
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.PhotoCamera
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.nayarabastida.juntoslauncher.LauncherPreferences
import com.nayarabastida.juntoslauncher.ui.theme.JuntosLauncherTheme
import com.nayarabastida.juntoslauncher.ui.theme.JuntosTheme
import com.nayarabastida.juntoslauncher.ui.theme.StatusWarnBg
import com.nayarabastida.juntoslauncher.ui.theme.StatusWarnInk
import com.nayarabastida.juntoslauncher.ui.theme.TileCameraBg
import com.nayarabastida.juntoslauncher.ui.theme.TileCameraBorder
import com.nayarabastida.juntoslauncher.ui.theme.TileCameraInk
import com.nayarabastida.juntoslauncher.ui.theme.TilePhotosBg
import com.nayarabastida.juntoslauncher.ui.theme.TilePhotosBorder
import com.nayarabastida.juntoslauncher.ui.theme.TilePhotosInk

/**
 * Pantalla CÁMARA sencilla con 2 botones gigantes y respaldo amigable si falta permiso de cámara.
 */
@Composable
fun CameraScreen(
    onBackHome: () -> Unit
) {
    val context = LocalContext.current
    val isInspectionMode = LocalInspectionMode.current
    val colors = JuntosTheme.colors

    val cameraManager = remember(context) {
        if (isInspectionMode) null
        else context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
    }
    val torchCameraId = remember(cameraManager) {
        findFlashCameraId(cameraManager)
    }

    var isTorchOn by remember { mutableStateOf(false) }
    var cameraPermissionDenied by remember { mutableStateOf(false) }

    if (!isInspectionMode) {
        val lifecycleOwner = LocalLifecycleOwner.current
        DisposableEffect(lifecycleOwner) {
            val observer = LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_RESUME) {
                    val granted = ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.CAMERA
                    ) == PackageManager.PERMISSION_GRANTED
                    if (granted) {
                        cameraPermissionDenied = false
                    }
                }
            }
            lifecycleOwner.lifecycle.addObserver(observer)
            onDispose {
                lifecycleOwner.lifecycle.removeObserver(observer)
            }
        }
    }

    if (!isInspectionMode && cameraManager != null && torchCameraId != null) {
        DisposableEffect(cameraManager, torchCameraId) {
            val callback = object : CameraManager.TorchCallback() {
                override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
                    if (cameraId == torchCameraId) {
                        isTorchOn = enabled
                    }
                }
            }
            cameraManager.registerTorchCallback(callback, Handler(Looper.getMainLooper()))
            onDispose {
                cameraManager.unregisterTorchCallback(callback)
            }
        }
    }

    fun launchSystemCamera() {
        val cameraIntent = Intent(MediaStore.ACTION_IMAGE_CAPTURE)
        try {
            context.startActivity(cameraIntent)
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(
                context,
                "No se encontró ninguna aplicación de cámara en este dispositivo.",
                Toast.LENGTH_LONG
            ).show()
        } catch (_: SecurityException) {
            cameraPermissionDenied = true
            Toast.makeText(
                context,
                "Necesitas conceder el permiso de cámara para hacer fotos.",
                Toast.LENGTH_LONG
            ).show()
        } catch (_: Exception) {
            Toast.makeText(
                context,
                "No se pudo abrir la cámara en este momento.",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            cameraPermissionDenied = false
            launchSystemCamera()
        } else {
            cameraPermissionDenied = true
            Toast.makeText(
                context,
                "Sin permiso de cámara no se puede abrir para hacer fotos.",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    fun onOpenCameraClick() {
        val hasPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED

        if (hasPermission) {
            cameraPermissionDenied = false
            launchSystemCamera()
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    fun onToggleTorchClick() {
        val hasFlashFeature = context.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_FLASH)
        if (!hasFlashFeature || cameraManager == null || torchCameraId == null) {
            Toast.makeText(
                context,
                "Este dispositivo no dispone de flash para usar la linterna.",
                Toast.LENGTH_LONG
            ).show()
            return
        }

        val targetState = !isTorchOn
        try {
            cameraManager.setTorchMode(torchCameraId, targetState)
            isTorchOn = targetState
        } catch (_: Exception) {
            Toast.makeText(
                context,
                "No se pudo cambiar el estado de la linterna en este dispositivo.",
                Toast.LENGTH_LONG
            ).show()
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

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(if (isTablet) 28.dp else 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 760.dp)
                        .fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "CÁMARA Y LINTERNA",
                        fontSize = if (isTablet) 32.sp else 25.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = colors.inkPrimary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Elige si quieres hacer una foto o encender la luz.",
                        fontSize = 18.sp,
                        color = colors.inkSecondary,
                        textAlign = TextAlign.Center
                    )

                    if (cameraPermissionDenied) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = StatusWarnBg,
                            border = BorderStroke(1.5.dp, StatusWarnInk.copy(alpha = 0.4f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Permiso de cámara denegado. Puedes activarlo en Ajustes.",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = StatusWarnInk,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                OutlinedButton(
                                    onClick = { LauncherPreferences.openAppDetailsSettings(context) }
                                ) {
                                    Icon(imageVector = Icons.Rounded.Settings, contentDescription = null)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Permisos", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                if (isLandscape) {
                    Row(
                        modifier = Modifier
                            .widthIn(max = 860.dp)
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(vertical = 18.dp),
                        horizontalArrangement = Arrangement.spacedBy(20.dp)
                    ) {
                        CameraActionBigTile(
                            title = "ABRIR CÁMARA",
                            subtitle = "Hacer una foto",
                            icon = Icons.Rounded.PhotoCamera,
                            backgroundColor = TileCameraBg,
                            borderColor = if (colors.isHighContrast) colors.cardBorder else TileCameraBorder,
                            contentColor = if (colors.isHighContrast) colors.inkPrimary else TileCameraInk,
                            isTablet = isTablet,
                            onClick = { onOpenCameraClick() },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize()
                        )

                        CameraActionBigTile(
                            title = if (isTorchOn) "LINTERNA ENCENDIDA" else "LINTERNA APAGADA",
                            subtitle = if (isTorchOn) "Toca para apagar" else "Toca para encender",
                            icon = if (isTorchOn) Icons.Rounded.FlashlightOn else Icons.Rounded.FlashlightOff,
                            backgroundColor = if (isTorchOn) TilePhotosBg else colors.surface,
                            borderColor = when {
                                colors.isHighContrast -> colors.cardBorder
                                isTorchOn -> TilePhotosBorder
                                else -> colors.cardBorder
                            },
                            contentColor = if (colors.isHighContrast) {
                                colors.inkPrimary
                            } else if (isTorchOn) {
                                TilePhotosInk
                            } else {
                                colors.inkPrimary
                            },
                            isTablet = isTablet,
                            onClick = { onToggleTorchClick() },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize()
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .widthIn(max = 600.dp)
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(vertical = 18.dp),
                        verticalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        CameraActionBigTile(
                            title = "ABRIR CÁMARA",
                            subtitle = "Hacer una foto",
                            icon = Icons.Rounded.PhotoCamera,
                            backgroundColor = TileCameraBg,
                            borderColor = if (colors.isHighContrast) colors.cardBorder else TileCameraBorder,
                            contentColor = if (colors.isHighContrast) colors.inkPrimary else TileCameraInk,
                            isTablet = isTablet,
                            onClick = { onOpenCameraClick() },
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                        )

                        CameraActionBigTile(
                            title = if (isTorchOn) "LINTERNA ENCENDIDA" else "LINTERNA APAGADA",
                            subtitle = if (isTorchOn) "Toca para apagar" else "Toca para encender",
                            icon = if (isTorchOn) Icons.Rounded.FlashlightOn else Icons.Rounded.FlashlightOff,
                            backgroundColor = if (isTorchOn) TilePhotosBg else colors.surface,
                            borderColor = when {
                                colors.isHighContrast -> colors.cardBorder
                                isTorchOn -> TilePhotosBorder
                                else -> colors.cardBorder
                            },
                            contentColor = if (colors.isHighContrast) {
                                colors.inkPrimary
                            } else if (isTorchOn) {
                                TilePhotosInk
                            } else {
                                colors.inkPrimary
                            },
                            isTablet = isTablet,
                            onClick = { onToggleTorchClick() },
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                        )
                    }
                }

                Button(
                    onClick = onBackHome,
                    modifier = Modifier
                        .widthIn(max = 760.dp)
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
private fun CameraActionBigTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    backgroundColor: Color,
    borderColor: Color,
    contentColor: Color,
    isTablet: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = JuntosTheme.colors
    Button(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(28.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = backgroundColor,
            contentColor = contentColor
        ),
        border = BorderStroke(colors.tileBorderWidth, borderColor)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(12.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(if (isTablet) 68.dp else 54.dp)
            )
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = title,
                fontSize = if (isTablet) 26.sp else 21.sp,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = subtitle,
                fontSize = if (isTablet) 18.sp else 16.sp,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center
            )
        }
    }
}

private fun findFlashCameraId(cameraManager: CameraManager?): String? {
    if (cameraManager == null) return null
    return try {
        val ids = cameraManager.cameraIdList
        val backWithFlash = ids.firstOrNull { id ->
            val chars = cameraManager.getCameraCharacteristics(id)
            val hasFlash = chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            val isBack = chars.get(CameraCharacteristics.LENS_FACING) ==
                    CameraCharacteristics.LENS_FACING_BACK
            hasFlash && isBack
        }
        backWithFlash ?: ids.firstOrNull { id ->
            cameraManager.getCameraCharacteristics(id)
                .get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
        }
    } catch (_: Exception) {
        null
    }
}

@Preview(showBackground = true, widthDp = 400, heightDp = 820)
@Composable
private fun CameraScreenPreview() {
    JuntosLauncherTheme {
        CameraScreen(onBackHome = {})
    }
}