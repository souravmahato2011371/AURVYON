package com.aurvyon.os.runtime

import android.content.Context
import android.content.pm.PackageManager
import android.opengl.EGL14
import android.opengl.EGLConfig
import android.opengl.GLES20
import android.os.Build

enum class WindowsGraphicsProfile {
    ADRENO_VULKAN_CANDIDATE,
    NON_ADRENO_EXPERIMENTAL,
    LIMITED_GRAPHICS,
    UNKNOWN
}

data class WindowsCompatibilitySnapshot(
    val androidVersion: String,
    val primaryAbi: String,
    val isArm64: Boolean,
    val vulkanVersion: String?,
    val vulkanHardwareLevel: Int?,
    val glRenderer: String,
    val glVendor: String,
    val graphicsProfile: WindowsGraphicsProfile,
    val wineRuntimeInstalled: Boolean = false,
    val protonRuntimeInstalled: Boolean = false
) {
    val runtimeLabel: String
        get() = when (graphicsProfile) {
            WindowsGraphicsProfile.ADRENO_VULKAN_CANDIDATE -> "Adreno / Vulkan candidate"
            WindowsGraphicsProfile.NON_ADRENO_EXPERIMENTAL -> "Non-Adreno / experimental"
            WindowsGraphicsProfile.LIMITED_GRAPHICS -> "Limited graphics capability"
            WindowsGraphicsProfile.UNKNOWN -> "Graphics capabilities unknown"
        }

    val runtimeDetail: String
        get() = when (graphicsProfile) {
            WindowsGraphicsProfile.ADRENO_VULKAN_CANDIDATE ->
                "The reported graphics features match a common Wine + Box64 baseline. This does not prove that a particular Windows application will run."
            WindowsGraphicsProfile.NON_ADRENO_EXPERIMENTAL ->
                "A non-Adreno renderer was detected. Some community compatibility paths are experimental; application and graphics support must be tested individually."
            WindowsGraphicsProfile.LIMITED_GRAPHICS ->
                "The device does not report Vulkan 1.1 or better. Modern Direct3D translation is not considered ready, though some older or 2D applications may have different requirements."
            WindowsGraphicsProfile.UNKNOWN ->
                "AURVYON could not identify the GPU renderer or a usable Vulkan feature level."
        }
}

object WindowsCompatibilityManager {
    fun inspect(context: Context): WindowsCompatibilitySnapshot {
        val packageManager = context.packageManager
        val features = packageManager.systemAvailableFeatures.orEmpty()
        val vulkanVersion = features.firstOrNull {
            it.name == PackageManager.FEATURE_VULKAN_HARDWARE_VERSION
        }?.version
        val vulkanLevel = features.firstOrNull {
            it.name == PackageManager.FEATURE_VULKAN_HARDWARE_LEVEL
        }?.version

        val gpu = readGlIdentity()
        val decoded = vulkanVersion?.let(::decodeVulkanVersion)
        val hasVulkan11 = decoded?.let {
            it.first > 1 || (it.first == 1 && it.second >= 1)
        } == true
        val renderer = gpu.renderer.lowercase()
        val profile = when {
            renderer.contains("adreno") && hasVulkan11 ->
                WindowsGraphicsProfile.ADRENO_VULKAN_CANDIDATE
            renderer.contains("mali") || renderer.contains("immortalis") ||
                renderer.contains("powervr") || renderer.contains("rogue") ->
                if (hasVulkan11) WindowsGraphicsProfile.NON_ADRENO_EXPERIMENTAL
                else WindowsGraphicsProfile.LIMITED_GRAPHICS
            vulkanVersion != null && !hasVulkan11 ->
                WindowsGraphicsProfile.LIMITED_GRAPHICS
            renderer == "unavailable" || renderer.isBlank() ->
                WindowsGraphicsProfile.UNKNOWN
            else ->
                WindowsGraphicsProfile.UNKNOWN
        }

        return WindowsCompatibilitySnapshot(
            androidVersion = Build.VERSION.RELEASE ?: "Unknown",
            primaryAbi = Build.SUPPORTED_ABIS.firstOrNull() ?: "Unknown",
            isArm64 = Build.SUPPORTED_ABIS.any { it == "arm64-v8a" },
            vulkanVersion = decoded?.let { "${it.first}.${it.second}.${it.third}" },
            vulkanHardwareLevel = vulkanLevel,
            glRenderer = gpu.renderer,
            glVendor = gpu.vendor,
            graphicsProfile = profile
        )
    }

    internal fun decodeVulkanVersion(version: Int): Triple<Int, Int, Int> {
        val major = (version shr 22) and 0x7f
        val minor = (version shr 12) and 0x3ff
        val patch = version and 0xfff
        return Triple(major, minor, patch)
    }

    private data class GlIdentity(val renderer: String, val vendor: String)

    private fun readGlIdentity(): GlIdentity {
        var display = EGL14.EGL_NO_DISPLAY
        var context: android.opengl.EGLContext? = null
        var surface: android.opengl.EGLSurface? = null
        var initialized = false

        return try {
            display = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY)
            if (display == EGL14.EGL_NO_DISPLAY) return GlIdentity("Unavailable", "Unavailable")

            val versions = IntArray(2)
            initialized = EGL14.eglInitialize(display, versions, 0, versions, 1)
            if (!initialized) return GlIdentity("Unavailable", "Unavailable")

            val configAttributes = intArrayOf(
                EGL14.EGL_RENDERABLE_TYPE, EGL14.EGL_OPENGL_ES2_BIT,
                EGL14.EGL_SURFACE_TYPE, EGL14.EGL_PBUFFER_BIT,
                EGL14.EGL_NONE
            )
            val configs = arrayOfNulls<EGLConfig>(1)
            val configCount = IntArray(1)
            val chosen = EGL14.eglChooseConfig(
                display,
                configAttributes, 0,
                configs, 0, configs.size,
                configCount, 0
            )
            val config = configs.firstOrNull()
            if (!chosen || config == null || configCount[0] < 1) {
                return GlIdentity("Unavailable", "Unavailable")
            }

            surface = EGL14.eglCreatePbufferSurface(
                display,
                config,
                intArrayOf(EGL14.EGL_WIDTH, 1, EGL14.EGL_HEIGHT, 1, EGL14.EGL_NONE),
                0
            )
            if (surface == EGL14.EGL_NO_SURFACE) return GlIdentity("Unavailable", "Unavailable")

            context = EGL14.eglCreateContext(
                display,
                config,
                EGL14.EGL_NO_CONTEXT,
                intArrayOf(EGL14.EGL_CONTEXT_CLIENT_VERSION, 2, EGL14.EGL_NONE),
                0
            )
            if (context == EGL14.EGL_NO_CONTEXT) return GlIdentity("Unavailable", "Unavailable")
            if (!EGL14.eglMakeCurrent(display, surface, surface, context)) {
                return GlIdentity("Unavailable", "Unavailable")
            }

            GlIdentity(
                renderer = GLES20.glGetString(GLES20.GL_RENDERER) ?: "Unavailable",
                vendor = GLES20.glGetString(GLES20.GL_VENDOR) ?: "Unavailable"
            )
        } catch (_: Throwable) {
            GlIdentity("Unavailable", "Unavailable")
        } finally {
            if (display != EGL14.EGL_NO_DISPLAY) {
                runCatching {
                    EGL14.eglMakeCurrent(
                        display,
                        EGL14.EGL_NO_SURFACE,
                        EGL14.EGL_NO_SURFACE,
                        EGL14.EGL_NO_CONTEXT
                    )
                }
                if (surface != null && surface != EGL14.EGL_NO_SURFACE) {
                    runCatching { EGL14.eglDestroySurface(display, surface) }
                }
                if (context != null && context != EGL14.EGL_NO_CONTEXT) {
                    runCatching { EGL14.eglDestroyContext(display, context) }
                }
                if (initialized) runCatching { EGL14.eglTerminate(display) }
            }
        }
    }
}
