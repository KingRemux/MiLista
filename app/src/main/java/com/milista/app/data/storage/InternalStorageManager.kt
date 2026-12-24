package com.milista.app.data.storage

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.graphics.Typeface
import android.media.ExifInterface
import android.net.Uri
import android.provider.OpenableColumns
import com.milista.app.model.BackgroundType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

/**
 * Administra todos los archivos guardados en el almacenamiento interno de la app:
 * imágenes de productos, copias de imágenes en notas, fondos (PNG/GIF/video) y fuentes (.ttf/.otf).
 */
class InternalStorageManager(private val context: Context) {

    private val activeImagesDir = File(context.filesDir, "active_images").apply { mkdirs() }
    private val noteImagesDir = File(context.filesDir, "note_images").apply { mkdirs() }
    private val backgroundsDir = File(context.filesDir, "backgrounds").apply { mkdirs() }
    private val fontsDir = File(context.filesDir, "fonts").apply { mkdirs() }
    private val cameraTempDir = File(context.filesDir, "camera_temp").apply { mkdirs() }

    /**
     * Crea un archivo temporal dentro de filesDir para capturas de cámara con FileProvider.
     */
    fun createCameraTempFile(): File {
        return File(cameraTempDir, "cam_${UUID.randomUUID()}.jpg")
    }

    /**
     * Copia una imagen seleccionada desde galería o cámara al directorio interno de la lista activa,
     * aplicando rotación EXIF y compresión razonable para mantener el almacenamiento ágil.
     */
    suspend fun saveItemImageFromUri(uri: Uri, forNote: Boolean = false): String? =
        withContext(Dispatchers.IO) {
            val targetDir = if (forNote) noteImagesDir else activeImagesDir
            val destFile = File(targetDir, "img_${UUID.randomUUID()}.jpg")
            runCatching {
                val bitmap = decodeScaledBitmap(uri, maxDimension = 1024) ?: return@withContext null
                FileOutputStream(destFile).use { out ->
                    bitmap.compress(Bitmap.CompressFormat.JPEG, 86, out)
                }
                bitmap.recycle()
                destFile.absolutePath
            }.onFailure {
                if (destFile.exists()) destFile.delete()
            }.getOrNull()
        }

    /**
     * Copia una imagen existente dentro del almacenamiento interno hacia note_images,
     * para que al guardar una lista como nota quede desacoplada de la lista activa.
     */
    suspend fun copyImageForNote(sourcePath: String?): String? = withContext(Dispatchers.IO) {
        if (sourcePath.isNullOrBlank()) return@withContext null
        val src = File(sourcePath)
        if (!src.exists()) return@withContext null
        val dest = File(noteImagesDir, "note_img_${UUID.randomUUID()}.jpg")
        runCatching {
            src.copyTo(dest, overwrite = true)
            dest.absolutePath
        }.getOrNull()
    }

    /**
     * Copia un archivo de imagen existente (usado para editar notas o duplicar referencias).
     */
    suspend fun copyImageFile(sourcePath: String?, toActive: Boolean): String? =
        withContext(Dispatchers.IO) {
            if (sourcePath.isNullOrBlank()) return@withContext null
            val src = File(sourcePath)
            if (!src.exists()) return@withContext null
            val targetDir = if (toActive) activeImagesDir else noteImagesDir
            val dest = File(targetDir, "copy_${UUID.randomUUID()}.jpg")
            runCatching {
                src.copyTo(dest, overwrite = true)
                dest.absolutePath
            }.getOrNull()
        }

    /**
     * Guarda un archivo de fondo (imagen estática, GIF animado o video) en el almacenamiento interno.
     * Devuelve el par (rutaInterna, tipoDetectado).
     */
    suspend fun saveBackgroundFromUri(uri: Uri): Pair<String, BackgroundType>? =
        withContext(Dispatchers.IO) {
            val mime = context.contentResolver.getType(uri)?.lowercase().orEmpty()
            val displayName = getDisplayName(uri)?.lowercase().orEmpty()

            val bgType = when {
                mime.startsWith("video/") || displayName.endsWith(".mp4") ||
                    displayName.endsWith(".mkv") || displayName.endsWith(".webm") ||
                    displayName.endsWith(".mov") -> BackgroundType.VIDEO

                mime == "image/gif" || displayName.endsWith(".gif") -> BackgroundType.GIF

                mime.startsWith("image/") || displayName.endsWith(".png") ||
                    displayName.endsWith(".jpg") || displayName.endsWith(".jpeg") ||
                    displayName.endsWith(".webp") -> BackgroundType.IMAGE

                else -> BackgroundType.IMAGE
            }

            val ext = when (bgType) {
                BackgroundType.VIDEO -> displayName.substringAfterLast('.', "mp4").take(4)
                BackgroundType.GIF -> "gif"
                BackgroundType.IMAGE -> displayName.substringAfterLast('.', "png").take(4)
                BackgroundType.NONE -> "bin"
            }

            val destFile = File(backgroundsDir, "bg_${UUID.randomUUID()}.$ext")
            runCatching {
                context.contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(destFile).use { output ->
                        input.copyTo(output)
                    }
                } ?: return@withContext null

                // Verifica que el archivo no esté vacío
                if (destFile.length() == 0L) {
                    destFile.delete()
                    return@withContext null
                }
                destFile.absolutePath to bgType
            }.onFailure {
                if (destFile.exists()) destFile.delete()
            }.getOrNull()
        }

    /**
     * Importa un archivo de fuente .ttf o .otf, valida que Android pueda cargarlo
     * y lo guarda en filesDir/fonts. Devuelve el par (nombreVisible, rutaInterna).
     */
    suspend fun saveFontFromUri(uri: Uri): Pair<String, String>? = withContext(Dispatchers.IO) {
        val rawName = getDisplayName(uri) ?: "Fuente_${System.currentTimeMillis()}.ttf"
        val ext = rawName.substringAfterLast('.', "").lowercase()
        val finalExt = if (ext == "ttf" || ext == "otf") ext else "ttf"
        val cleanName = rawName.substringBeforeLast('.').ifBlank { "Fuente personalizada" }

        val destFile = File(fontsDir, "font_${UUID.randomUUID()}.$finalExt")
        runCatching {
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(destFile).use { output ->
                    input.copyTo(output)
                }
            } ?: return@withContext null

            // Valida la integridad del archivo de fuente antes de registrarlo
            if (destFile.length() < 64L) {
                destFile.delete()
                return@withContext null
            }
            val testTypeface = Typeface.createFromFile(destFile)
            if (testTypeface == null || testTypeface == Typeface.DEFAULT) {
                // Algunos dispositivos devuelven Typeface.DEFAULT si el archivo es corrupto
                if (ext != "ttf" && ext != "otf") {
                    destFile.delete()
                    return@withContext null
                }
            }
            cleanName to destFile.absolutePath
        }.onFailure {
            if (destFile.exists()) destFile.delete()
        }.getOrNull()
    }

    /**
     * Elimina de forma segura un archivo dentro del almacenamiento interno.
     */
    suspend fun deleteFile(path: String?) = withContext(Dispatchers.IO) {
        if (path.isNullOrBlank()) return@withContext
        runCatching {
            val file = File(path)
            if (file.exists() && file.canonicalPath.startsWith(context.filesDir.canonicalPath)) {
                file.delete()
            }
        }
    }

    /**
     * Obtiene el nombre original de un documento a partir de su URI.
     */
    private fun getDisplayName(uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) cursor.getString(idx) else null
                } else null
            }
        }.getOrNull()
    }

    /**
     * Decodifica un Bitmap escalado y con orientación EXIF corregida para evitar OutOfMemoryError.
     */
    private fun decodeScaledBitmap(uri: Uri, maxDimension: Int): Bitmap? {
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, boundsOpts)
        }
        val origW = boundsOpts.outWidth
        val origH = boundsOpts.outHeight
        if (origW <= 0 || origH <= 0) return null

        var sampleSize = 1
        while (origW / sampleSize > maxDimension * 2 || origH / sampleSize > maxDimension * 2) {
            sampleSize *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOpts)
        } ?: return null

        // Corrige rotación EXIF habitual en fotos tomadas con la cámara
        val rotationDegrees = runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val exif = ExifInterface(stream)
                when (
                    exif.getAttributeInt(
                        ExifInterface.TAG_ORIENTATION,
                        ExifInterface.ORIENTATION_NORMAL
                    )
                ) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                    ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                    ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                    else -> 0f
                }
            } ?: 0f
        }.getOrDefault(0f)

        val maxCurrent = maxOf(decoded.width, decoded.height)
        val scale = if (maxCurrent > maxDimension) maxDimension.toFloat() / maxCurrent else 1f

        if (rotationDegrees == 0f && scale == 1f) return decoded

        val matrix = Matrix().apply {
            if (scale < 1f) postScale(scale, scale)
            if (rotationDegrees != 0f) postRotate(rotationDegrees)
        }
        val transformed = Bitmap.createBitmap(
            decoded, 0, 0, decoded.width, decoded.height, matrix, true
        )
        if (transformed != decoded) decoded.recycle()
        return transformed
    }
}
