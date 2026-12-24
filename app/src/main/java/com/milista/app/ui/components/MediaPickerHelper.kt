package com.milista.app.ui.components

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import java.io.File

/**
 * Controlador reutilizable para elegir imágenes desde galería o tomar fotos con cámara,
 * gestionando los permisos de lectura de medios y cámara en tiempo de ejecución.
 */
class MediaPickerState(
    val pickFromGallery: () -> Unit,
    val takeFromCamera: () -> Unit
)

@Composable
fun rememberImagePicker(
    createTempCameraFile: () -> File,
    onImageSelected: (Uri) -> Unit,
    onPermissionDenied: (String) -> Unit = {}
): MediaPickerState {
    val context = LocalContext.current
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) onImageSelected(uri)
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        if (success) {
            pendingCameraUri?.let(onImageSelected)
        }
    }

    val mediaPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { _ ->
        // Incluso si el permiso amplio es denegado, GetContent / selector del sistema sigue operando
        galleryLauncher.launch("image/*")
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            launchCamera(context, createTempCameraFile, onReady = { uri ->
                pendingCameraUri = uri
                cameraLauncher.launch(uri)
            })
        } else {
            onPermissionDenied("Se necesita permiso de cámara para tomar fotos")
        }
    }

    return remember {
        MediaPickerState(
            pickFromGallery = {
                val permissions = getImageReadPermissions()
                if (hasAllPermissions(context, permissions)) {
                    galleryLauncher.launch("image/*")
                } else {
                    mediaPermissionLauncher.launch(permissions)
                }
            },
            takeFromCamera = {
                if (ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.CAMERA
                    ) == PackageManager.PERMISSION_GRANTED
                ) {
                    launchCamera(context, createTempCameraFile, onReady = { uri ->
                        pendingCameraUri = uri
                        cameraLauncher.launch(uri)
                    })
                } else {
                    cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                }
            }
        )
    }
}

/**
 * Selector para fondos personalizados (PNG, JPG, WebP, GIF animado o video MP4/WebM).
 */
@Composable
fun rememberBackgroundMediaPicker(
    onMediaSelected: (Uri) -> Unit
): () -> Unit {
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onMediaSelected(uri)
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { _ ->
        launcher.launch(arrayOf("image/*", "video/*"))
    }

    return remember {
        {
            val perms = getImageAndVideoReadPermissions()
            if (hasAllPermissions(context, perms)) {
                launcher.launch(arrayOf("image/*", "video/*"))
            } else {
                permissionLauncher.launch(perms)
            }
        }
    }
}

/**
 * Selector de archivos de fuente personalizados (.ttf o .otf).
 */
@Composable
fun rememberFontFilePicker(
    onFontSelected: (Uri) -> Unit
): () -> Unit {
    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onFontSelected(uri)
    }

    return remember {
        {
            launcher.launch(
                arrayOf(
                    "font/ttf",
                    "font/otf",
                    "application/x-font-ttf",
                    "application/x-font-opentype",
                    "application/font-sfnt",
                    "application/octet-stream",
                    "*/*"
                )
            )
        }
    }
}

private fun launchCamera(
    context: Context,
    createTempCameraFile: () -> File,
    onReady: (Uri) -> Unit
) {
    val file = createTempCameraFile()
    val uri = FileProvider.getUriForFile(
        context,
        "${context.packageName}.fileprovider",
        file
    )
    onReady(uri)
}

private fun getImageReadPermissions(): Array<String> {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        arrayOf(Manifest.permission.READ_MEDIA_IMAGES)
    } else {
        arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
    }
}

private fun getImageAndVideoReadPermissions(): Array<String> {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        arrayOf(
            Manifest.permission.READ_MEDIA_IMAGES,
            Manifest.permission.READ_MEDIA_VIDEO
        )
    } else {
        arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
    }
}

private fun hasAllPermissions(context: Context, permissions: Array<String>): Boolean {
    return permissions.all {
        ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
    }
}
