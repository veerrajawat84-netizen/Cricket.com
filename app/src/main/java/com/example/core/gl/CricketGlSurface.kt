package com.example.core.gl

import android.content.Context
import android.opengl.GLSurfaceView
import android.view.MotionEvent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.core.model.CricketPlayer
import com.example.core.model.GraphicsSettings
import com.example.core.model.MatchState
import javax.microedition.khronos.egl.EGL10
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.egl.EGLDisplay
import kotlin.math.hypot

/**
 * Composable wrapper around OpenGL ES 3.0 GLSurfaceView with:
 * - MSAA 2x/4x fallback EGL config chooser
 * - Dynamic resolution scaling (65%-100%)
 * - Automatic lifecycle pause/resume to prevent overheating and battery drain
 * - Direct swipe gesture callback for batting controls
 */
@Composable
fun CricketGlSurface(
    modifier: Modifier = Modifier,
    matchState: MatchState?,
    graphicsSettings: GraphicsSettings,
    isCustomizationPreview: Boolean = false,
    previewPlayer: CricketPlayer? = null,
    previewTeamPrimaryHex: Long = 0xFF1D4ED8L,
    previewTeamSecondaryHex: Long = 0xFF0F2B70L,
    previewTurntableAngle: Float = 0f,
    onSwipeShot: (Float, Float) -> Unit = { _, _ -> },
    onTurntableDrag: (Float) -> Unit = {}
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    val renderer = remember(isCustomizationPreview) {
        CricketSceneRenderer(isCustomizationPreview = isCustomizationPreview)
    }

    var glViewRef: GLSurfaceView? = remember { null }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> glViewRef?.onPause()
                Lifecycle.Event.ON_RESUME -> glViewRef?.onResume()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            glViewRef?.onPause()
        }
    }

    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            CricketTouchGlView(
                ctx = ctx,
                renderer = renderer,
                aaSamples = graphicsSettings.antiAliasing,
                onSwipeShot = onSwipeShot,
                onTurntableDrag = onTurntableDrag,
                isTurntable = isCustomizationPreview
            ).also {
                glViewRef = it
            }
        },
        update = { view ->
            renderer.matchState = matchState
            renderer.graphicsSettings = graphicsSettings
            renderer.previewPlayer = previewPlayer
            renderer.previewTeamPrimaryHex = previewTeamPrimaryHex
            renderer.previewTeamSecondaryHex = previewTeamSecondaryHex
            renderer.previewTurntableAngle = previewTurntableAngle
            view.updateResolutionScale(graphicsSettings.resolutionScale)
        }
    )
}

private class CricketTouchGlView(
    ctx: Context,
    renderer: CricketSceneRenderer,
    aaSamples: Int,
    private val onSwipeShot: (Float, Float) -> Unit,
    private val onTurntableDrag: (Float) -> Unit,
    private val isTurntable: Boolean
) : GLSurfaceView(ctx) {

    private var downX = 0f
    private var downY = 0f
    private var lastScale = -1f

    init {
        setEGLContextClientVersion(3)
        if (aaSamples > 0) {
            setEGLConfigChooser(SafeMsaaConfigChooser(aaSamples))
        } else {
            setEGLConfigChooser(8, 8, 8, 8, 16, 0)
        }
        preserveEGLContextOnPause = true
        setRenderer(renderer)
        renderMode = RENDERMODE_CONTINUOUSLY
    }

    fun updateResolutionScale(scale: Float) {
        val clamped = scale.coerceIn(0.60f, 1.0f)
        if (kotlin.math.abs(clamped - lastScale) < 0.02f) return
        val w = width
        val h = height
        if (w > 0 && h > 0) {
            lastScale = clamped
            if (clamped >= 0.99f) {
                holder.setSizeFromLayout()
            } else {
                holder.setFixedSize((w * clamped).toInt().coerceAtLeast(320), (h * clamped).toInt().coerceAtLeast(240))
            }
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = event.x
                downY = event.y
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                if (isTurntable) {
                    val dx = event.x - downX
                    downX = event.x
                    onTurntableDrag(dx * 0.012f)
                    return true
                }
            }
            MotionEvent.ACTION_UP -> {
                if (!isTurntable) {
                    val dx = event.x - downX
                    val dy = event.y - downY
                    if (hypot(dx, dy) >= 24f) {
                        onSwipeShot(dx, dy)
                        performClick()
                    }
                }
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    override fun performClick(): Boolean = super.performClick()
}

private class SafeMsaaConfigChooser(private val samples: Int) : GLSurfaceView.EGLConfigChooser {
    override fun chooseConfig(egl: EGL10, display: EGLDisplay): EGLConfig {
        val attribs = intArrayOf(
            EGL10.EGL_RED_SIZE, 8,
            EGL10.EGL_GREEN_SIZE, 8,
            EGL10.EGL_BLUE_SIZE, 8,
            EGL10.EGL_ALPHA_SIZE, 8,
            EGL10.EGL_DEPTH_SIZE, 16,
            EGL10.EGL_SAMPLE_BUFFERS, 1,
            EGL10.EGL_SAMPLES, samples,
            EGL10.EGL_RENDERABLE_TYPE, 0x0040, // EGL_OPENGL_ES3_BIT_KHR
            EGL10.EGL_NONE
        )
        val numConfig = IntArray(1)
        val configs = arrayOfNulls<EGLConfig>(1)
        if (egl.eglChooseConfig(display, attribs, configs, 1, numConfig) && numConfig[0] > 0) {
            return configs[0]!!
        }
        // Fallback without MSAA so emulators & budget GPUs never crash
        val fallback = intArrayOf(
            EGL10.EGL_RED_SIZE, 8,
            EGL10.EGL_GREEN_SIZE, 8,
            EGL10.EGL_BLUE_SIZE, 8,
            EGL10.EGL_DEPTH_SIZE, 16,
            EGL10.EGL_NONE
        )
        egl.eglChooseConfig(display, fallback, configs, 1, numConfig)
        return configs[0]!!
    }
}
