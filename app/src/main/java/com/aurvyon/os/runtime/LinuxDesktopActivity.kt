package com.aurvyon.os.runtime

import android.os.Bundle
import android.view.View
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.ByteBuffer

/**
 * A clean, immersive Linux desktop surface. No AURVYON page chrome is rendered here.
 * Android Back finishes this Activity and returns to the still-running Linux page.
 */
class LinuxDesktopActivity : ComponentActivity() {
    private fun applyImmersiveMode() {
        @Suppress("DEPRECATION")
        window.decorView.systemUiVisibility = (
            View.SYSTEM_UI_FLAG_FULLSCREEN or
                View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE or
                View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or
                View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
            )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val framebufferPath = intent.getStringExtra(EXTRA_FRAMEBUFFER_PATH)
        if (framebufferPath.isNullOrBlank()) {
            finish()
            return
        }

        window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        applyImmersiveMode()

        val framebuffer = File(framebufferPath)
        setContent {
            var displayView by remember { mutableStateOf<DirectDisplaySurfaceView?>(null) }

            Box(Modifier.fillMaxSize().background(Color.Black)) {
                AndroidView(
                    factory = { viewContext ->
                        DirectDisplaySurfaceView(viewContext).also { view ->
                            view.onPointerAction = { action, x, y ->
                                LinuxDesktopBridge.onPointer?.invoke(action, x, y)
                            }
                            view.onKeyAction = { key ->
                                LinuxDesktopBridge.onKey?.invoke(key)
                            }
                            view.onTextAction = { value ->
                                LinuxDesktopBridge.onText?.invoke(value)
                            }
                            view.trackpadMode = true
                            displayView = view
                        }
                    },
                    update = { view ->
                        view.onPointerAction = { action, x, y ->
                            LinuxDesktopBridge.onPointer?.invoke(action, x, y)
                        }
                        view.onKeyAction = { key ->
                            LinuxDesktopBridge.onKey?.invoke(key)
                        }
                        view.onTextAction = { value ->
                            LinuxDesktopBridge.onText?.invoke(value)
                        }
                        view.trackpadMode = true
                        if (displayView !== view) displayView = view
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }

            LaunchedEffect(framebuffer, displayView) {
                val surfaceView = displayView ?: return@LaunchedEffect
                val source = XwdFramebufferSource(framebuffer)
                var reusableBuffer: ByteBuffer? = null
                var bufferCapacity = 0

                while (true) {
                    val frame = withContext(Dispatchers.IO) { source.readLatest() }
                    if (frame != null && surfaceView.isRendererAttached) {
                        if (bufferCapacity != frame.rgba.size) {
                            reusableBuffer = ByteBuffer.allocateDirect(frame.rgba.size)
                            bufferCapacity = frame.rgba.size
                        }
                        val buffer = reusableBuffer ?: continue
                        buffer.clear()
                        buffer.put(frame.rgba)
                        buffer.flip()
                        runCatching {
                            surfaceView.submitRgbaFrame(buffer, frame.width, frame.height)
                        }.onFailure {
                            android.util.Log.w(TAG, "Could not submit Linux framebuffer frame", it)
                        }
                    }
                    delay(66)
                }
            }
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) applyImmersiveMode()
    }

    override fun onDestroy() {
        window.clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        super.onDestroy()
    }

    companion object {
        const val EXTRA_FRAMEBUFFER_PATH = "com.aurvyon.os.extra.LINUX_FRAMEBUFFER_PATH"
        private const val TAG = "AurvyonLinuxDesktop"
    }
}
