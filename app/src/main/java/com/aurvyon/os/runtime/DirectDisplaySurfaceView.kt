package com.aurvyon.os.runtime

import android.content.Context
import android.util.AttributeSet
import android.view.Surface
import android.view.SurfaceHolder
import android.view.SurfaceView

/**
 * Android-native display surface foundation.
 * This validates Android Surface -> EGL -> GLES only; it is not a Wayland compositor.
 */
class DirectDisplaySurfaceView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : SurfaceView(context, attrs), SurfaceHolder.Callback {
    @Volatile private var rendererAttached = false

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

    private fun attachRenderer(surface: Surface) {
        if (rendererAttached || !surface.isValid) return
        runCatching {
            nativeStart(surface)
            rendererAttached = true
        }.onFailure {
            android.util.Log.e(TAG, "Could not start native display surface", it)
        }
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
    private external fun nativeStop()

    companion object {
        private const val TAG = "AurvyonDirectDisplay"
        init { System.loadLibrary("aurvyon_display") }
    }
}
