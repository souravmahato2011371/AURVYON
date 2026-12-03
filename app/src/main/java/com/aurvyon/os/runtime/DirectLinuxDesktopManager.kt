package com.aurvyon.os.runtime

import android.content.Context
import id.or.oo.pr.engine.ProotLauncher
import java.io.File
import java.nio.charset.StandardCharsets

data class DirectLinuxDesktopConnection(
    val session: ProotLauncher.Session,
    val framebufferFile: File,
    val display: String
) {
    fun close() = session.close()
}

/**
 * Starts XFCE on an in-guest Xvfb framebuffer and exposes its XWD mmap file
 * to the Android host. No VNC server, WebSocket bridge, or browser is started.
 */
class DirectLinuxDesktopManager(
    context: Context,
    private val username: String
) {
    private val appContext = context.applicationContext
    private val host = AurvyonProotHost(appContext)
    private val launcher = ProotLauncher(host)

    fun start(onOutput: (String) -> Unit): DirectLinuxDesktopConnection {
        val validation = LinuxRuntimeManager.validateUsername(username)
        require(validation.isValid) { validation.message }
        host.prepare()
        val rootfs = host.rootfsDirectory
        require(rootfs.isDirectory) { "Debian 13 is not installed." }
        val identity = LinuxRuntimeCoordinator(appContext).verifyNormalUserIdentity(username)
        require(identity.uid > 0) { "Refusing to start the Linux desktop as root." }
        require(isDirectDesktopInstalled(rootfs)) {
            "Install the direct-display desktop components before opening XFCE."
        }

        val display = ":100"
        val readyMarker = "AURVYON_DIRECT_X11_READY"
        val framebuffer = File(rootfs, "home/${'$'}username/.cache/aurvyon-framebuffer/Xvfb_screen0")
        val script = """
            set -eu
            export DISPLAY=$display
            export XAUTHORITY="${'/dev/null 2>&1; then
                echo "Application executable '$executable' was not found. Install its Linux package first."
                exit 127
            fi
            nohup '$executable' >/tmp/aurvyon-linux-app.log 2>&1 </dev/null &
            sleep 0.25
            echo AURVYON_APP_LAUNCH_REQUESTED
        """.trimIndent()
        val session = launcher.runCommand(
            listOf(
                "login", AurvyonProotHost.DISTRO_ALIAS,
                "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script
            ),
            rows = 24,
            cols = 100
        ) ?: throw IllegalStateException("AURVYON could not start the Linux application launcher.")
        val output = StringBuilder()
        val buffer = ByteArray(4096)
        try {
            val deadline = System.nanoTime() + 12_000_000_000L
            while (System.nanoTime() < deadline) {
                val count = session.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    session.exitCode?.let { if (it != 0) throw IllegalStateException(output.toString().ifBlank { "Linux application launch failed with exit code $it." }) }
                    Thread.sleep(15)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains("AURVYON_APP_LAUNCH_REQUESTED")) {
                    return "Launch requested: $executable"
                }
                if (output.length > 6000) output.delete(0, output.length - 4000)
            }
            throw IllegalStateException(output.toString().takeLast(1800).ifBlank {
                "Linux application launch timed out."
            })
        } finally {
            session.close()
        }
    }

    companion object {
        fun isDirectDesktopInstalled(rootfs: File): Boolean {
            val required = listOf(
                "usr/bin/Xvfb",
                "usr/bin/xauth",
                "usr/bin/xdotool",
                "usr/bin/startxfce4",
                "usr/bin/dbus-run-session"
            )
            return required.all { File(rootfs, it).isFile }
        }
    }
}
}HOME/.Xauthority"
            export XDG_RUNTIME_DIR="${'/dev/null 2>&1; then
                echo "Application executable '$executable' was not found. Install its Linux package first."
                exit 127
            fi
            nohup '$executable' >/tmp/aurvyon-linux-app.log 2>&1 </dev/null &
            sleep 0.25
            echo AURVYON_APP_LAUNCH_REQUESTED
        """.trimIndent()
        val session = launcher.runCommand(
            listOf(
                "login", AurvyonProotHost.DISTRO_ALIAS,
                "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script
            ),
            rows = 24,
            cols = 100
        ) ?: throw IllegalStateException("AURVYON could not start the Linux application launcher.")
        val output = StringBuilder()
        val buffer = ByteArray(4096)
        try {
            val deadline = System.nanoTime() + 12_000_000_000L
            while (System.nanoTime() < deadline) {
                val count = session.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    session.exitCode?.let { if (it != 0) throw IllegalStateException(output.toString().ifBlank { "Linux application launch failed with exit code $it." }) }
                    Thread.sleep(15)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains("AURVYON_APP_LAUNCH_REQUESTED")) {
                    return "Launch requested: $executable"
                }
                if (output.length > 6000) output.delete(0, output.length - 4000)
            }
            throw IllegalStateException(output.toString().takeLast(1800).ifBlank {
                "Linux application launch timed out."
            })
        } finally {
            session.close()
        }
    }

    companion object {
        fun isDirectDesktopInstalled(rootfs: File): Boolean {
            val required = listOf(
                "usr/bin/Xvfb",
                "usr/bin/xauth",
                "usr/bin/xdotool",
                "usr/bin/startxfce4",
                "usr/bin/dbus-run-session"
            )
            return required.all { File(rootfs, it).isFile }
        }
    }
}
}HOME/.cache/aurvyon-xdg-runtime"
            mkdir -p "${'/dev/null 2>&1; then
                echo "Application executable '$executable' was not found. Install its Linux package first."
                exit 127
            fi
            nohup '$executable' >/tmp/aurvyon-linux-app.log 2>&1 </dev/null &
            sleep 0.25
            echo AURVYON_APP_LAUNCH_REQUESTED
        """.trimIndent()
        val session = launcher.runCommand(
            listOf(
                "login", AurvyonProotHost.DISTRO_ALIAS,
                "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script
            ),
            rows = 24,
            cols = 100
        ) ?: throw IllegalStateException("AURVYON could not start the Linux application launcher.")
        val output = StringBuilder()
        val buffer = ByteArray(4096)
        try {
            val deadline = System.nanoTime() + 12_000_000_000L
            while (System.nanoTime() < deadline) {
                val count = session.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    session.exitCode?.let { if (it != 0) throw IllegalStateException(output.toString().ifBlank { "Linux application launch failed with exit code $it." }) }
                    Thread.sleep(15)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains("AURVYON_APP_LAUNCH_REQUESTED")) {
                    return "Launch requested: $executable"
                }
                if (output.length > 6000) output.delete(0, output.length - 4000)
            }
            throw IllegalStateException(output.toString().takeLast(1800).ifBlank {
                "Linux application launch timed out."
            })
        } finally {
            session.close()
        }
    }

    companion object {
        fun isDirectDesktopInstalled(rootfs: File): Boolean {
            val required = listOf(
                "usr/bin/Xvfb",
                "usr/bin/xauth",
                "usr/bin/xdotool",
                "usr/bin/startxfce4",
                "usr/bin/dbus-run-session"
            )
            return required.all { File(rootfs, it).isFile }
        }
    }
}
}XDG_RUNTIME_DIR"
            chmod 700 "${'/dev/null 2>&1; then
                echo "Application executable '$executable' was not found. Install its Linux package first."
                exit 127
            fi
            nohup '$executable' >/tmp/aurvyon-linux-app.log 2>&1 </dev/null &
            sleep 0.25
            echo AURVYON_APP_LAUNCH_REQUESTED
        """.trimIndent()
        val session = launcher.runCommand(
            listOf(
                "login", AurvyonProotHost.DISTRO_ALIAS,
                "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script
            ),
            rows = 24,
            cols = 100
        ) ?: throw IllegalStateException("AURVYON could not start the Linux application launcher.")
        val output = StringBuilder()
        val buffer = ByteArray(4096)
        try {
            val deadline = System.nanoTime() + 12_000_000_000L
            while (System.nanoTime() < deadline) {
                val count = session.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    session.exitCode?.let { if (it != 0) throw IllegalStateException(output.toString().ifBlank { "Linux application launch failed with exit code $it." }) }
                    Thread.sleep(15)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains("AURVYON_APP_LAUNCH_REQUESTED")) {
                    return "Launch requested: $executable"
                }
                if (output.length > 6000) output.delete(0, output.length - 4000)
            }
            throw IllegalStateException(output.toString().takeLast(1800).ifBlank {
                "Linux application launch timed out."
            })
        } finally {
            session.close()
        }
    }

    companion object {
        fun isDirectDesktopInstalled(rootfs: File): Boolean {
            val required = listOf(
                "usr/bin/Xvfb",
                "usr/bin/xauth",
                "usr/bin/xdotool",
                "usr/bin/startxfce4",
                "usr/bin/dbus-run-session"
            )
            return required.all { File(rootfs, it).isFile }
        }
    }
}
}XDG_RUNTIME_DIR"
            if ! command -v '$executable' >//dev/null 2>&1; then
                echo "Application executable '$executable' was not found. Install its Linux package first."
                exit 127
            fi
            nohup '$executable' >/tmp/aurvyon-linux-app.log 2>&1 </dev/null &
            sleep 0.25
            echo AURVYON_APP_LAUNCH_REQUESTED
        """.trimIndent()
        val session = launcher.runCommand(
            listOf(
                "login", AurvyonProotHost.DISTRO_ALIAS,
                "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script
            ),
            rows = 24,
            cols = 100
        ) ?: throw IllegalStateException("AURVYON could not start the Linux application launcher.")
        val output = StringBuilder()
        val buffer = ByteArray(4096)
        try {
            val deadline = System.nanoTime() + 12_000_000_000L
            while (System.nanoTime() < deadline) {
                val count = session.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    session.exitCode?.let { if (it != 0) throw IllegalStateException(output.toString().ifBlank { "Linux application launch failed with exit code $it." }) }
                    Thread.sleep(15)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains("AURVYON_APP_LAUNCH_REQUESTED")) {
                    return "Launch requested: $executable"
                }
                if (output.length > 6000) output.delete(0, output.length - 4000)
            }
            throw IllegalStateException(output.toString().takeLast(1800).ifBlank {
                "Linux application launch timed out."
            })
        } finally {
            session.close()
        }
    }

    companion object {
        fun isDirectDesktopInstalled(rootfs: File): Boolean {
            val required = listOf(
                "usr/bin/Xvfb",
                "usr/bin/xauth",
                "usr/bin/xdotool",
                "usr/bin/startxfce4",
                "usr/bin/dbus-run-session"
            )
            return required.all { File(rootfs, it).isFile }
        }
    }
}
