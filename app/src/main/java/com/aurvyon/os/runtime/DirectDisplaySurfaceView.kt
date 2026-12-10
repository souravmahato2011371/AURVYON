package com.aurvyon.os.runtime

import android.content.Context
import android.util.AttributeSet
import android.view.Surface
import android.view.SurfaceHolder
import android.view.SurfaceView
import android.view.MotionEvent
import android.view.KeyEvent
import android.view.inputmethod.BaseInputConnection
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection
import android.view.inputmethod.InputMethodManager
import android.content.Context.INPUT_METHOD_SERVICE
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
    @Volatile var onKeyAction: ((String) -> Unit)? = null
    @Volatile var onTextAction: ((String) -> Unit)? = null
    @Volatile var trackpadMode: Boolean = false
    private var pointerX = 512
    private var pointerY = 320
    private var lastTouchX = 0f
    private var lastTouchY = 0f
    private var trackpadMoved = false
    private var lastScrollY = 0f
    val isRendererAttached: Boolean get() = rendererAttached

    init {
        holder.addCallback(this)
        isFocusable = true
        isFocusableInTouchMode = true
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
        if (trackpadMode) {
            when (event.actionMasked) {
                MotionEvent.ACTION_POINTER_DOWN -> {
                    if (event.pointerCount >= 2) lastScrollY = (event.getY(0) + event.getY(1)) / 2f
                    return true
                }
                MotionEvent.ACTION_DOWN -> {
                    requestFocus()
                    lastTouchX = event.x
                    lastTouchY = event.y
                    trackpadMoved = false
                    runCatching { onPointerAction?.invoke("D", pointerX, pointerY) }
                    return true
                }
                MotionEvent.ACTION_MOVE -> {
                    if (event.pointerCount >= 2) {
                        val currentScrollY = (event.getY(0) + event.getY(1)) / 2f
                        val delta = currentScrollY - lastScrollY
                        if (kotlin.math.abs(delta) > 6f) {
                            runCatching { onPointerAction?.invoke("W", if (delta > 0f) 1 else -1, 0) }
                            lastScrollY = currentScrollY
                        }
                        return true
                    }
                    val dx = event.x - lastTouchX
                    val dy = event.y - lastTouchY
                    if (kotlin.math.abs(dx) + kotlin.math.abs(dy) > 1.5f) trackpadMoved = true
                    pointerX = (pointerX + (dx * 2.0f).toInt()).coerceIn(0, 1023)
                    pointerY = (pointerY + (dy * 2.0f).toInt()).coerceIn(0, 639)
                    lastTouchX = event.x
                    lastTouchY = event.y
                    runCatching { onPointerAction?.invoke("M", pointerX, pointerY) }
                    return true
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    runCatching { onPointerAction?.invoke("U", pointerX, pointerY) }
                    performClick()
                    return true
                }
            }
            return true
        }
        val x = (event.x / width.toFloat() * 1024f).toInt().coerceIn(0, 1023)
        val y = (event.y / height.toFloat() * 640f).toInt().coerceIn(0, 639)
        val action = when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                requestFocus()
                "D"
            }
            MotionEvent.ACTION_MOVE -> "M"
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> "U"
            else -> return true
        }
        runCatching { onPointerAction?.invoke(action, x, y) }
            .onFailure { android.util.Log.w(TAG, "Could not forward Linux pointer input", it) }
        if (event.actionMasked == MotionEvent.ACTION_UP) performClick()
        return true
    }

    override fun performClick(): Boolean {
        super.performClick()
        return true
    }

    override fun onGenericMotionEvent(event: MotionEvent): Boolean {
        if (event.action == MotionEvent.ACTION_SCROLL && trackpadMode) {
            val direction = if (event.getAxisValue(MotionEvent.AXIS_VSCROLL) > 0f) 1 else -1
            runCatching { onPointerAction?.invoke("W", direction, 0) }
            return true
        }
        return super.onGenericMotionEvent(event)
    }

    override fun onCheckIsTextEditor(): Boolean = true

    override fun onCreateInputConnection(outAttrs: EditorInfo): InputConnection {
        outAttrs.inputType = android.text.InputType.TYPE_CLASS_TEXT or
            android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
        outAttrs.imeOptions = EditorInfo.IME_ACTION_NONE or EditorInfo.IME_FLAG_NO_EXTRACT_UI
        return object : BaseInputConnection(this, false) {
            override fun commitText(text: CharSequence?, newCursorPosition: Int): Boolean {
                text?.toString()?.takeIf { it.isNotEmpty() }?.let { onTextAction?.invoke(it) }
                return true
            }

            override fun deleteSurroundingText(beforeLength: Int, afterLength: Int): Boolean {
                if (beforeLength > 0) onKeyAction?.invoke("BackSpace")
                return true
            }

            override fun sendKeyEvent(event: KeyEvent): Boolean {
                if (event.action == KeyEvent.ACTION_DOWN) return onKeyDown(event.keyCode, event)
                return true
            }
        }
    }

    fun showKeyboard() {
        requestFocus()
        (context.getSystemService(INPUT_METHOD_SERVICE) as? InputMethodManager)
            ?.showSoftInput(this, InputMethodManager.SHOW_IMPLICIT)
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        val base = when {
            keyCode in KeyEvent.KEYCODE_A..KeyEvent.KEYCODE_Z ->
                ('a'.code + keyCode - KeyEvent.KEYCODE_A).toChar().toString()
            keyCode in KeyEvent.KEYCODE_0..KeyEvent.KEYCODE_9 ->
                ('0'.code + keyCode - KeyEvent.KEYCODE_0).toChar().toString()
            keyCode in KeyEvent.KEYCODE_F1..KeyEvent.KEYCODE_F12 ->
                "F${keyCode - KeyEvent.KEYCODE_F1 + 1}"
            else -> when (keyCode) {
                KeyEvent.KEYCODE_ENTER -> "Return"
                KeyEvent.KEYCODE_DEL -> "BackSpace"
                KeyEvent.KEYCODE_FORWARD_DEL -> "Delete"
                KeyEvent.KEYCODE_TAB -> "Tab"
                KeyEvent.KEYCODE_ESCAPE -> "Escape"
                KeyEvent.KEYCODE_SPACE -> "space"
                KeyEvent.KEYCODE_MOVE_HOME -> "Home"
                KeyEvent.KEYCODE_MOVE_END -> "End"
                KeyEvent.KEYCODE_DPAD_LEFT -> "Left"
                KeyEvent.KEYCODE_DPAD_RIGHT -> "Right"
                KeyEvent.KEYCODE_DPAD_UP -> "Up"
                KeyEvent.KEYCODE_DPAD_DOWN -> "Down"
                KeyEvent.KEYCODE_PAGE_UP -> "Page_Up"
                KeyEvent.KEYCODE_PAGE_DOWN -> "Page_Down"
                KeyEvent.KEYCODE_INSERT -> "Insert"
                else -> null
            }
        } ?: return super.onKeyDown(keyCode, event)
        val modifiers = buildList {
            if (event.isCtrlPressed) add("ctrl")
            if (event.isAltPressed) add("alt")
            if (event.isShiftPressed) add("shift")
            if (event.isMetaPressed) add("super")
        }
        val key = (modifiers + base).joinToString("+")
        runCatching { onKeyAction?.invoke(key) }
            .onFailure { android.util.Log.w(TAG, "Could not forward Linux keyboard input", it) }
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
