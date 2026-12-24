package com.milista.app.ui.components

import android.graphics.Canvas
import android.graphics.ImageDecoder
import android.graphics.Movie
import android.graphics.RenderEffect
import android.graphics.Shader
import android.graphics.SurfaceTexture
import android.graphics.drawable.AnimatedImageDrawable
import android.media.MediaPlayer
import android.os.Build
import android.os.SystemClock
import android.view.Surface
import android.view.TextureView
import android.view.View
import android.widget.ImageView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.milista.app.model.AppSettings
import com.milista.app.model.BackgroundType
import java.io.File

/**
 * Capa de fondo personalizable que soporta:
 * - Imágenes estáticas (PNG, JPG, WebP)
 * - GIFs animados (ImageDecoder en API 28+ y Movie en API 26-27)
 * - Videos en bucle con MediaPlayer + TextureView, silenciados por defecto
 *   y pausados automáticamente cuando la app pasa a segundo plano.
 */
@Composable
fun CustomBackgroundLayer(
    settings: AppSettings,
    modifier: Modifier = Modifier
) {
    val baseColor = MaterialTheme.colorScheme.background
    val bgPath = settings.backgroundPath
    val bgFile = remember(bgPath) { bgPath?.let { File(it) }?.takeIf { it.exists() } }

    Box(modifier = modifier.fillMaxSize().background(baseColor)) {
        if (bgFile != null && settings.backgroundType != BackgroundType.NONE) {
            when (settings.backgroundType) {
                BackgroundType.IMAGE, BackgroundType.GIF -> {
                    ImageOrGifBackground(
                        file = bgFile,
                        isGif = settings.backgroundType == BackgroundType.GIF,
                        opacity = settings.backgroundOpacity,
                        blurRadius = settings.backgroundBlur
                    )
                }

                BackgroundType.VIDEO -> {
                    LoopingVideoBackground(
                        file = bgFile,
                        opacity = settings.backgroundOpacity,
                        blurRadius = settings.backgroundBlur,
                        isMuted = settings.backgroundVideoMuted
                    )
                }

                BackgroundType.NONE -> Unit
            }

            // Velo adaptativo según opacidad y desenfoque para asegurar la legibilidad del texto
            val extraScrim = (settings.backgroundBlur / 25f) * 0.14f
            val scrimAlpha = (1f - settings.backgroundOpacity * 0.65f + extraScrim).coerceIn(0.20f, 0.90f)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(baseColor.copy(alpha = scrimAlpha))
            )
        }
    }
}

/**
 * Aplica desenfoque real por GPU (RenderEffect) en Android 12+ (API 31+).
 */
private fun applyBlurIfSupported(view: View, blurRadius: Float) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        if (blurRadius > 0.5f) {
            val px = (blurRadius * view.resources.displayMetrics.density).coerceAtMost(80f)
            view.setRenderEffect(
                RenderEffect.createBlurEffect(px, px, Shader.TileMode.CLAMP)
            )
        } else {
            view.setRenderEffect(null)
        }
    }
}

@Composable
private fun ImageOrGifBackground(
    file: File,
    isGif: Boolean,
    opacity: Float,
    blurRadius: Float
) {
    if (isGif && Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
        // Fallback de GIF animado para Android 8.0 / 8.1
        AndroidView(
            modifier = Modifier
                .fillMaxSize()
                .alpha(opacity.coerceIn(0f, 1f)),
            factory = { ctx ->
                LegacyGifView(ctx, file)
            },
            update = { view ->
                applyBlurIfSupported(view, blurRadius)
            }
        )
        return
    }

    AndroidView(
        modifier = Modifier
            .fillMaxSize()
            .alpha(opacity.coerceIn(0f, 1f)),
        factory = { ctx ->
            ImageView(ctx).apply {
                scaleType = ImageView.ScaleType.CENTER_CROP
            }
        },
        update = { imageView ->
            // Recarga el archivo solo si cambió la ruta
            if (imageView.tag != file.absolutePath) {
                imageView.tag = file.absolutePath
                runCatching {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                        val source = ImageDecoder.createSource(file)
                        val drawable = ImageDecoder.decodeDrawable(source)
                        imageView.setImageDrawable(drawable)
                        if (drawable is AnimatedImageDrawable) {
                            drawable.repeatCount = AnimatedImageDrawable.REPEAT_INFINITE
                            drawable.start()
                        }
                    } else {
                        val bmp = android.graphics.BitmapFactory.decodeFile(file.absolutePath)
                        imageView.setImageBitmap(bmp)
                    }
                }
            }
            applyBlurIfSupported(imageView, blurRadius)
        }
    )
}

@Suppress("DEPRECATION")
private class LegacyGifView(
    context: android.content.Context,
    file: File
) : View(context) {
    private val movie: Movie? = runCatching { Movie.decodeFile(file.absolutePath) }.getOrNull()
    private var movieStart: Long = 0L

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val m = movie ?: return
        val now = SystemClock.uptimeMillis()
        if (movieStart == 0L) movieStart = now
        val duration = m.duration().takeIf { it > 0 } ?: 1000
        m.setTime(((now - movieStart) % duration).toInt())

        val scaleX = width.toFloat() / m.width().coerceAtLeast(1)
        val scaleY = height.toFloat() / m.height().coerceAtLeast(1)
        val scale = maxOf(scaleX, scaleY)
        val dx = (width - m.width() * scale) / 2f
        val dy = (height - m.height() * scale) / 2f
        canvas.save()
        canvas.translate(dx, dy)
        canvas.scale(scale, scale)
        m.draw(canvas, 0f, 0f)
        canvas.restore()
        postInvalidateOnAnimation()
    }
}

/**
 * Reproductor de video en bucle mediante TextureView y MediaPlayer.
 * Permite silenciar/activar audio dinámicamente y pausa/reanuda según el ciclo de vida.
 */
@Composable
private fun LoopingVideoBackground(
    file: File,
    opacity: Float,
    blurRadius: Float,
    isMuted: Boolean
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    var mediaPlayer by remember { mutableStateOf<MediaPlayer?>(null) }
    var activeSurface by remember { mutableStateOf<Surface?>(null) }
    var isPrepared by remember { mutableStateOf(false) }

    // Actualiza el volumen inmediatamente al cambiar el interruptor de sonido
    LaunchedEffect(isMuted, mediaPlayer, isPrepared) {
        if (isPrepared) {
            val vol = if (isMuted) 0f else 1f
            runCatching { mediaPlayer?.setVolume(vol, vol) }
        }
    }

    // Maneja el ciclo de vida: pausa cuando la app pasa a segundo plano y reanuda al volver
    DisposableEffect(lifecycleOwner, mediaPlayer, isPrepared) {
        val observer = LifecycleEventObserver { _, event ->
            val player = mediaPlayer ?: return@LifecycleEventObserver
            if (!isPrepared) return@LifecycleEventObserver
            when (event) {
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> {
                    runCatching {
                        if (player.isPlaying) player.pause()
                    }
                }
                Lifecycle.Event.ON_RESUME -> {
                    runCatching {
                        if (!player.isPlaying) player.start()
                    }
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // Libera recursos de MediaPlayer y Surface al salir de la composición
    DisposableEffect(file.absolutePath) {
        onDispose {
            runCatching {
                mediaPlayer?.stop()
                mediaPlayer?.release()
            }
            mediaPlayer = null
            isPrepared = false
            runCatching { activeSurface?.release() }
            activeSurface = null
        }
    }

    AndroidView(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .alpha(opacity.coerceIn(0f, 1f)),
        factory = { ctx ->
            TextureView(ctx).apply {
                surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                    override fun onSurfaceTextureAvailable(
                        surfaceTexture: SurfaceTexture,
                        width: Int,
                        height: Int
                    ) {
                        val surface = Surface(surfaceTexture)
                        activeSurface = surface
                        startMediaPlayer(
                            textureView = this@apply,
                            surface = surface,
                            file = file,
                            isMuted = isMuted,
                            onReady = { player ->
                                mediaPlayer = player
                                isPrepared = true
                                // Respeta el estado actual del ciclo de vida al preparar
                                if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                                    runCatching { player.start() }
                                }
                            }
                        )
                    }

                    override fun onSurfaceTextureSizeChanged(
                        surfaceTexture: SurfaceTexture,
                        width: Int,
                        height: Int
                    ) {
                        mediaPlayer?.let { updateVideoCenterCrop(this@apply, it) }
                    }

                    override fun onSurfaceTextureDestroyed(surfaceTexture: SurfaceTexture): Boolean {
                        runCatching {
                            mediaPlayer?.stop()
                            mediaPlayer?.release()
                        }
                        mediaPlayer = null
                        isPrepared = false
                        runCatching { activeSurface?.release() }
                        activeSurface = null
                        return true
                    }

                    override fun onSurfaceTextureUpdated(surfaceTexture: SurfaceTexture) = Unit
                }
            }
        },
        update = { textureView ->
            applyBlurIfSupported(textureView, blurRadius)
            if (textureView.tag != file.absolutePath && activeSurface != null) {
                textureView.tag = file.absolutePath
                runCatching {
                    mediaPlayer?.stop()
                    mediaPlayer?.release()
                }
                mediaPlayer = null
                isPrepared = false
                startMediaPlayer(
                    textureView = textureView,
                    surface = activeSurface!!,
                    file = file,
                    isMuted = isMuted,
                    onReady = { player ->
                        mediaPlayer = player
                        isPrepared = true
                        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                            runCatching { player.start() }
                        }
                    }
                )
            } else {
                textureView.tag = file.absolutePath
            }
        }
    )
}

private fun startMediaPlayer(
    textureView: TextureView,
    surface: Surface,
    file: File,
    isMuted: Boolean,
    onReady: (MediaPlayer) -> Unit
) {
    runCatching {
        val player = MediaPlayer().apply {
            setDataSource(file.absolutePath)
            setSurface(surface)
            isLooping = true
            val vol = if (isMuted) 0f else 1f
            setVolume(vol, vol)
            setOnVideoSizeChangedListener { mp, _, _ ->
                updateVideoCenterCrop(textureView, mp)
            }
            setOnPreparedListener { mp ->
                mp.isLooping = true
                updateVideoCenterCrop(textureView, mp)
                onReady(mp)
            }
            prepareAsync()
        }
        player
    }
}

/**
 * Escala la matriz del TextureView para llenar la pantalla sin deformar el video (center crop).
 */
private fun updateVideoCenterCrop(textureView: TextureView, player: MediaPlayer) {
    val viewW = textureView.width.toFloat()
    val viewH = textureView.height.toFloat()
    val videoW = player.videoWidth.toFloat()
    val videoH = player.videoHeight.toFloat()
    if (viewW <= 0f || viewH <= 0f || videoW <= 0f || videoH <= 0f) return

    val viewRatio = viewW / viewH
    val videoRatio = videoW / videoH
    val finalScaleX: Float
    val finalScaleY: Float
    if (videoRatio > viewRatio) {
        finalScaleX = videoRatio / viewRatio
        finalScaleY = 1f
    } else {
        finalScaleX = 1f
        finalScaleY = viewRatio / videoRatio
    }
    val matrix = android.graphics.Matrix().apply {
        setScale(finalScaleX, finalScaleY, viewW / 2f, viewH / 2f)
    }
    textureView.setTransform(matrix)
}
