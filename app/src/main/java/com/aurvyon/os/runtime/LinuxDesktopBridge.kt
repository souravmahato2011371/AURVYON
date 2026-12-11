package com.aurvyon.os.runtime

/**
 * Callbacks shared by the Linux page and its dedicated fullscreen Activity.
 * The Linux page remains alive underneath the Activity, so its runtime handlers
 * continue to own input routing.
 */
object LinuxDesktopBridge {
    @Volatile var onPointer: ((String, Int, Int) -> Unit)? = null
    @Volatile var onKey: ((String) -> Unit)? = null
    @Volatile var onText: ((String) -> Unit)? = null
}
