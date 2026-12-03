package com.aurvyon.os.runtime

import android.content.Context
import android.util.AttributeSet
import android.view.Surface
import android.view.SurfaceHolder
import android.view.SurfaceView
import android.view.MotionEvent
import java.nio.ByteBuffer

/**
 * Android-native display surface.
 *
 * The native renderer owns EGL/GLES and accepts tightly packed RGBA frames.
 * A Linux compositor/frame transport is still required to supply those frames.
 */
class DirectDisplaySurfaceView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : SurfaceView(context, attrs), SurfaceHolder.Callback {
    @Volatile private var rendererAttached = false
    @Volatile var onPointerAction: ((String, Int, Int) -> Unit)? = null
    val isRendererAttached: Boolean get() = rendererAttached

    init {
        holder.addCallback(this)
        setWillNotDraw(true)
    }

    override fun surfaceCreated(holder: SurfaceHolder) {
        attachRenderer(holder.surface)
    }

    override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
        if (!rendererAttached && holder.surface.isValid) attachRenderer(holder.surface)
    }

    override fun surfaceDestroyed(holder: SurfaceHolder) {
        detachRenderer()
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (!rendererAttached || width <= 0 || height <= 0) return false
        val x = (event.x / width.toFloat() * 1280f).toInt().coerceIn(0, 1279)
        val y = (event.y / height.toFloat() * 800f).toInt().coerceIn(0, 799)
        val action = when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                parent?.requestDisallowInterceptTouchEvent(true)
                "D"
            }
            MotionEvent.ACTION_MOVE -> "M"
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> "U"
            else -> return true
        }
        runCatching { onPointerAction?.invoke(action, x, y) }
            .onFailure { android.util.Log.w(TAG, "Could not forward Linux pointer input", it) }
        if (event.actionMasked == MotionEvent.ACTION_UP || event.actionMasked == MotionEvent.ACTION_CANCEL) {
            parent?.requestDisallowInterceptTouchEvent(false)
        }
        return true
    }

    private fun attachRenderer(surface: Surface) {
        if (rendererAttached || !surface.isValid) return
        runCatching {
            nativeStart(surface)
            rendererAttached = true
        }.onFailure {
            android.util.Log.e(TAG, "Could not start native display surface", it)
        }
    }

    /**
     * Submit one tightly packed RGBA8888 frame to the native renderer.
     * The buffer must be direct and contain at least width * height * 4 bytes.
     * The native side copies the bytes before this method returns.
     */
    fun submitRgbaFrame(buffer: ByteBuffer, width: Int, height: Int) {
        require(width > 0 && height > 0) { "Frame dimensions must be positive." }
        require(buffer.isDirect) { "Frame buffer must be a direct ByteBuffer." }
        require(buffer.remaining().toLong() >= width.toLong() * height.toLong() * 4L) {
            "RGBA frame buffer is too small."
        }
        check(rendererAttached) { "Direct display surface is not attached." }
        nativeSubmitFrame(buffer, width, height)
    }

    private fun detachRenderer() {
        if (!rendererAttached) return
        rendererAttached = false
        runCatching { nativeStop() }
            .onFailure { android.util.Log.e(TAG, "Could not stop native display surface", it) }
    }

    override fun onDetachedFromWindow() {
        detachRenderer()
        super.onDetachedFromWindow()
    }

    private external fun nativeStart(surface: Surface)
    private external fun nativeSubmitFrame(buffer: ByteBuffer, width: Int, height: Int)
    private external fun nativeStop()

    companion object {
        private const val TAG = "AurvyonDirectDisplay"
        init { System.loadLibrary("aurvyon_display") }
    }
}
