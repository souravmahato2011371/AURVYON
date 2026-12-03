package com.aurvyon.os.runtime

import android.content.Context
import id.or.oo.pr.engine.ProotLauncher
import java.io.File
import java.nio.charset.StandardCharsets

data class DirectLinuxDesktopConnection(
    val session: ProotLauncher.Session,
    val inputSession: ProotLauncher.Session,
    val framebufferFile: File,
    val display: String
) {
    fun sendPointer(action: String, x: Int, y: Int) {
        require(action in setOf("M", "D", "U")) { "Unsupported pointer action." }
        require(x in 0..1279 && y in 0..799) { "Pointer coordinates are outside the Linux display." }
        inputSession.write("$action $x $y\n".toByteArray(StandardCharsets.UTF_8))
    }

    fun close() {
        runCatching { inputSession.close() }
        runCatching { session.close() }
    }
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
            export XAUTHORITY="${'$'}HOME/.Xauthority"
            export XDG_RUNTIME_DIR="${'$'}HOME/.cache/aurvyon-xdg-runtime"
            export XDG_CURRENT_DESKTOP=XFCE
            export XDG_SESSION_TYPE=x11
            fbdir="${'$'}HOME/.cache/aurvyon-framebuffer"
            log_file="${'$'}HOME/.cache/aurvyon-xfce-direct.log"
            mkdir -p "${'$'}XDG_RUNTIME_DIR" "${'$'}fbdir" /tmp/.X11-unix
            chmod 700 "${'$'}XDG_RUNTIME_DIR" "${'$'}fbdir"
            rm -f "${'$'}fbdir/Xvfb_screen0" /tmp/.X100-lock /tmp/.X11-unix/X100
            cookie="${'$'}(od -An -N16 -tx1 /dev/urandom | tr -d ' \\n')"
            xauth -f "${'$'}XAUTHORITY" add "${'$'}display" MIT-MAGIC-COOKIE-1 "${'$'}cookie"
            chmod 600 "${'$'}XAUTHORITY"
            Xvfb "${'$'}display" -screen 0 1280x800x24 -fbdir "${'$'}fbdir" \\
                -nolisten tcp -noreset -auth "${'$'}XAUTHORITY" >"${'$'}log_file" 2>&1 &
            xvfb_pid=${'$'}!
            desktop_pid=
            cleanup() {
                [ -n "${'$'}desktop_pid" ] && kill "${'$'}desktop_pid" 2>/dev/null || true
                [ -n "${'$'}xvfb_pid" ] && kill "${'$'}xvfb_pid" 2>/dev/null || true
                wait "${'$'}desktop_pid" 2>/dev/null || true
                wait "${'$'}xvfb_pid" 2>/dev/null || true
                rm -f /tmp/.X100-lock /tmp/.X11-unix/X100
            }
            trap cleanup EXIT INT TERM
            ready=false
            for attempt in $(seq 1 120); do
                if [ -S /tmp/.X11-unix/X100 ] && [ -s "${'$'}fbdir/Xvfb_screen0" ]; then
                    ready=true
                    break
                fi
                kill -0 "${'$'}xvfb_pid" 2>/dev/null || { cat "${'$'}log_file"; exit 1; }
                sleep 0.1
            done
            [ "${'$'}ready" = true ] || { cat "${'$'}log_file"; exit 1; }
            dbus-run-session -- startxfce4 >>"${'$'}log_file" 2>&1 &
            desktop_pid=${'$'}!
            sleep 1
            kill -0 "${'$'}desktop_pid" 2>/dev/null || { cat "${'$'}log_file"; exit 1; }
            echo "$readyMarker"
            if wait -n "${'$'}xvfb_pid" "${'$'}desktop_pid"; then
                service_status=0
            else
                service_status=${'$'}?
            fi
            cat "${'$'}log_file"
            exit "${'$'}service_status"
        """.trimIndent()

        val args = listOf(
            "login", AurvyonProotHost.DISTRO_ALIAS,
            "--user", "root",
            "--", "/bin/su", "-l", username, "-c", script
        )
        val session = launcher.runCommand(args, rows = 40, cols = 120)
            ?: throw IllegalStateException("AURVYON could not start the direct Linux display process.")
        val output = StringBuilder()
        val buffer = ByteArray(8192)
        try {
            val deadline = System.nanoTime() + 90_000_000_000L
            while (System.nanoTime() < deadline) {
                val count = session.read(buffer)
                if (count < 0) {
                    throw IllegalStateException(output.toString().takeLast(2500).ifBlank {
                        "The direct Linux display process exited before it became ready."
                    })
                }
                if (count == 0) {
                    session.exitCode?.let { throw IllegalStateException("Direct Linux display exited with code $it.") }
                    Thread.sleep(20)
                    continue
                }
                val chunk = String(buffer, 0, count, StandardCharsets.UTF_8)
                output.append(chunk)
                if (output.length > 24000) output.delete(0, output.length - 18000)
                onOutput(chunk)
                if (output.contains(readyMarker)) {
                    val frameDeadline = System.nanoTime() + 10_000_000_000L
                    while (System.nanoTime() < frameDeadline) {
                        if (framebuffer.isFile && framebuffer.length() >= 100L) {
                            val inputSession = startPointerInput(display)
                            return DirectLinuxDesktopConnection(session, inputSession, framebuffer, display)
                        }
                        Thread.sleep(50)
                    }
                    throw IllegalStateException("Xvfb started but its direct framebuffer file was not created.")
                }
            }
            throw IllegalStateException("Direct Linux display startup timed out.\n" + output.toString().takeLast(2500))
        } catch (error: Throwable) {
            session.close()
            throw error
        }
    }

    private fun startPointerInput(display: String): ProotLauncher.Session {
        val marker = "AURVYON_POINTER_INPUT_READY"
        val home = "/home/$username"
        val script = """
            set -eu
            export DISPLAY=$display
            export XAUTHORITY="$home/.Xauthority"
            stty -echo 2>/dev/null || true
            echo "$marker"
            while IFS=' ' read -r action x y; do
                case "${':${'" in
                    *[!0-9:]*|:*) continue ;;
                esac
                [ "$x" -ge 0 ] && [ "$x" -le 1279 ] || continue
                [ "$y" -ge 0 ] && [ "$y" -le 799 ] || continue
                case "$action" in
                    M) xdotool mousemove "$x" "$y" >/dev/null 2>&1 ;;
                    D) xdotool mousemove "$x" "$y" >/dev/null 2>&1; xdotool mousedown 1 >/dev/null 2>&1 ;;
                    U) xdotool mousemove "$x" "$y" >/dev/null 2>&1; xdotool mouseup 1 >/dev/null 2>&1 ;;
                esac
            done
        """.trimIndent()
        val input = launcher.runCommand(
            listOf("login", AurvyonProotHost.DISTRO_ALIAS, "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script),
            rows = 24, cols = 80
        ) ?: throw IllegalStateException("AURVYON could not start Linux pointer input.")
        val buffer = ByteArray(512)
        val output = StringBuilder()
        val deadline = System.nanoTime() + 5_000_000_000L
        try {
            while (System.nanoTime() < deadline) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    input.exitCode?.let { throw IllegalStateException("Linux pointer input exited with code $it.") }
                    Thread.sleep(10)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains(marker)) return input
            }
            throw IllegalStateException(output.toString().takeLast(800).ifBlank {
                "Linux pointer input did not become ready."
            })
        } catch (error: Throwable) {
            input.close()
            throw error
        }
    }

}x:$y" in
                    *[!0-9:]*|:*) continue ;;
                esac
                [ "${'" -ge 0 ] && [ "$x" -le 1279 ] || continue
                [ "$y" -ge 0 ] && [ "$y" -le 799 ] || continue
                case "$action" in
                    M) xdotool mousemove "$x" "$y" >/dev/null 2>&1 ;;
                    D) xdotool mousemove "$x" "$y" >/dev/null 2>&1; xdotool mousedown 1 >/dev/null 2>&1 ;;
                    U) xdotool mousemove "$x" "$y" >/dev/null 2>&1; xdotool mouseup 1 >/dev/null 2>&1 ;;
                esac
            done
        """.trimIndent()
        val input = launcher.runCommand(
            listOf("login", AurvyonProotHost.DISTRO_ALIAS, "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script),
            rows = 24, cols = 80
        ) ?: throw IllegalStateException("AURVYON could not start Linux pointer input.")
        val buffer = ByteArray(512)
        val output = StringBuilder()
        val deadline = System.nanoTime() + 5_000_000_000L
        try {
            while (System.nanoTime() < deadline) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    input.exitCode?.let { throw IllegalStateException("Linux pointer input exited with code $it.") }
                    Thread.sleep(10)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains(marker)) return input
            }
            throw IllegalStateException(output.toString().takeLast(800).ifBlank {
                "Linux pointer input did not become ready."
            })
        } catch (error: Throwable) {
            input.close()
            throw error
        }
    }

}x" -ge 0 ] && [ "${'" -le 1279 ] || continue
                [ "$y" -ge 0 ] && [ "$y" -le 799 ] || continue
                case "$action" in
                    M) xdotool mousemove "$x" "$y" >/dev/null 2>&1 ;;
                    D) xdotool mousemove "$x" "$y" >/dev/null 2>&1; xdotool mousedown 1 >/dev/null 2>&1 ;;
                    U) xdotool mousemove "$x" "$y" >/dev/null 2>&1; xdotool mouseup 1 >/dev/null 2>&1 ;;
                esac
            done
        """.trimIndent()
        val input = launcher.runCommand(
            listOf("login", AurvyonProotHost.DISTRO_ALIAS, "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script),
            rows = 24, cols = 80
        ) ?: throw IllegalStateException("AURVYON could not start Linux pointer input.")
        val buffer = ByteArray(512)
        val output = StringBuilder()
        val deadline = System.nanoTime() + 5_000_000_000L
        try {
            while (System.nanoTime() < deadline) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    input.exitCode?.let { throw IllegalStateException("Linux pointer input exited with code $it.") }
                    Thread.sleep(10)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains(marker)) return input
            }
            throw IllegalStateException(output.toString().takeLast(800).ifBlank {
                "Linux pointer input did not become ready."
            })
        } catch (error: Throwable) {
            input.close()
            throw error
        }
    }

}x" -le 1279 ] || continue
                [ "$y" -ge 0 ] && [ "$y" -le 799 ] || continue
                case "$action" in
                    M) xdotool mousemove "${'" "$y" >/dev/null 2>&1 ;;
                    D) xdotool mousemove "$x" "$y" >/dev/null 2>&1; xdotool mousedown 1 >/dev/null 2>&1 ;;
                    U) xdotool mousemove "$x" "$y" >/dev/null 2>&1; xdotool mouseup 1 >/dev/null 2>&1 ;;
                esac
            done
        """.trimIndent()
        val input = launcher.runCommand(
            listOf("login", AurvyonProotHost.DISTRO_ALIAS, "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script),
            rows = 24, cols = 80
        ) ?: throw IllegalStateException("AURVYON could not start Linux pointer input.")
        val buffer = ByteArray(512)
        val output = StringBuilder()
        val deadline = System.nanoTime() + 5_000_000_000L
        try {
            while (System.nanoTime() < deadline) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    input.exitCode?.let { throw IllegalStateException("Linux pointer input exited with code $it.") }
                    Thread.sleep(10)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains(marker)) return input
            }
            throw IllegalStateException(output.toString().takeLast(800).ifBlank {
                "Linux pointer input did not become ready."
            })
        } catch (error: Throwable) {
            input.close()
            throw error
        }
    }

}x" "$y" >/dev/null 2>&1 ;;
                    D) xdotool mousemove "${'" "$y" >/dev/null 2>&1; xdotool mousedown 1 >/dev/null 2>&1 ;;
                    U) xdotool mousemove "$x" "$y" >/dev/null 2>&1; xdotool mouseup 1 >/dev/null 2>&1 ;;
                esac
            done
        """.trimIndent()
        val input = launcher.runCommand(
            listOf("login", AurvyonProotHost.DISTRO_ALIAS, "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script),
            rows = 24, cols = 80
        ) ?: throw IllegalStateException("AURVYON could not start Linux pointer input.")
        val buffer = ByteArray(512)
        val output = StringBuilder()
        val deadline = System.nanoTime() + 5_000_000_000L
        try {
            while (System.nanoTime() < deadline) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    input.exitCode?.let { throw IllegalStateException("Linux pointer input exited with code $it.") }
                    Thread.sleep(10)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains(marker)) return input
            }
            throw IllegalStateException(output.toString().takeLast(800).ifBlank {
                "Linux pointer input did not become ready."
            })
        } catch (error: Throwable) {
            input.close()
            throw error
        }
    }

}x" "$y" >/dev/null 2>&1; xdotool mousedown 1 >/dev/null 2>&1 ;;
                    U) xdotool mousemove "${'" "$y" >/dev/null 2>&1; xdotool mouseup 1 >/dev/null 2>&1 ;;
                esac
            done
        """.trimIndent()
        val input = launcher.runCommand(
            listOf("login", AurvyonProotHost.DISTRO_ALIAS, "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script),
            rows = 24, cols = 80
        ) ?: throw IllegalStateException("AURVYON could not start Linux pointer input.")
        val buffer = ByteArray(512)
        val output = StringBuilder()
        val deadline = System.nanoTime() + 5_000_000_000L
        try {
            while (System.nanoTime() < deadline) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    input.exitCode?.let { throw IllegalStateException("Linux pointer input exited with code $it.") }
                    Thread.sleep(10)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains(marker)) return input
            }
            throw IllegalStateException(output.toString().takeLast(800).ifBlank {
                "Linux pointer input did not become ready."
            })
        } catch (error: Throwable) {
            input.close()
            throw error
        }
    }

}x" "$y" >/dev/null 2>&1; xdotool mouseup 1 >/dev/null 2>&1 ;;
                esac
            done
        """.trimIndent()
        val input = launcher.runCommand(
            listOf("login", AurvyonProotHost.DISTRO_ALIAS, "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script),
            rows = 24, cols = 80
        ) ?: throw IllegalStateException("AURVYON could not start Linux pointer input.")
        val buffer = ByteArray(512)
        val output = StringBuilder()
        val deadline = System.nanoTime() + 5_000_000_000L
        try {
            while (System.nanoTime() < deadline) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    input.exitCode?.let { throw IllegalStateException("Linux pointer input exited with code $it.") }
                    Thread.sleep(10)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains(marker)) return input
            }
            throw IllegalStateException(output.toString().takeLast(800).ifBlank {
                "Linux pointer input did not become ready."
            })
        } catch (error: Throwable) {
            input.close()
            throw error
        }
    }

}y" in
                    *[!0-9:]*|:*) continue ;;
                esac
                [ "$x" -ge 0 ] && [ "$x" -le 1279 ] || continue
                [ "${'" -ge 0 ] && [ "$y" -le 799 ] || continue
                case "$action" in
                    M) xdotool mousemove "$x" "$y" >/dev/null 2>&1 ;;
                    D) xdotool mousemove "$x" "$y" >/dev/null 2>&1; xdotool mousedown 1 >/dev/null 2>&1 ;;
                    U) xdotool mousemove "$x" "$y" >/dev/null 2>&1; xdotool mouseup 1 >/dev/null 2>&1 ;;
                esac
            done
        """.trimIndent()
        val input = launcher.runCommand(
            listOf("login", AurvyonProotHost.DISTRO_ALIAS, "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script),
            rows = 24, cols = 80
        ) ?: throw IllegalStateException("AURVYON could not start Linux pointer input.")
        val buffer = ByteArray(512)
        val output = StringBuilder()
        val deadline = System.nanoTime() + 5_000_000_000L
        try {
            while (System.nanoTime() < deadline) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    input.exitCode?.let { throw IllegalStateException("Linux pointer input exited with code $it.") }
                    Thread.sleep(10)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains(marker)) return input
            }
            throw IllegalStateException(output.toString().takeLast(800).ifBlank {
                "Linux pointer input did not become ready."
            })
        } catch (error: Throwable) {
            input.close()
            throw error
        }
    }

}x:$y" in
                    *[!0-9:]*|:*) continue ;;
                esac
                [ "${'" -ge 0 ] && [ "$x" -le 1279 ] || continue
                [ "$y" -ge 0 ] && [ "$y" -le 799 ] || continue
                case "$action" in
                    M) xdotool mousemove "$x" "$y" >/dev/null 2>&1 ;;
                    D) xdotool mousemove "$x" "$y" >/dev/null 2>&1; xdotool mousedown 1 >/dev/null 2>&1 ;;
                    U) xdotool mousemove "$x" "$y" >/dev/null 2>&1; xdotool mouseup 1 >/dev/null 2>&1 ;;
                esac
            done
        """.trimIndent()
        val input = launcher.runCommand(
            listOf("login", AurvyonProotHost.DISTRO_ALIAS, "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script),
            rows = 24, cols = 80
        ) ?: throw IllegalStateException("AURVYON could not start Linux pointer input.")
        val buffer = ByteArray(512)
        val output = StringBuilder()
        val deadline = System.nanoTime() + 5_000_000_000L
        try {
            while (System.nanoTime() < deadline) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    input.exitCode?.let { throw IllegalStateException("Linux pointer input exited with code $it.") }
                    Thread.sleep(10)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains(marker)) return input
            }
            throw IllegalStateException(output.toString().takeLast(800).ifBlank {
                "Linux pointer input did not become ready."
            })
        } catch (error: Throwable) {
            input.close()
            throw error
        }
    }

}x" -ge 0 ] && [ "${'" -le 1279 ] || continue
                [ "$y" -ge 0 ] && [ "$y" -le 799 ] || continue
                case "$action" in
                    M) xdotool mousemove "$x" "$y" >/dev/null 2>&1 ;;
                    D) xdotool mousemove "$x" "$y" >/dev/null 2>&1; xdotool mousedown 1 >/dev/null 2>&1 ;;
                    U) xdotool mousemove "$x" "$y" >/dev/null 2>&1; xdotool mouseup 1 >/dev/null 2>&1 ;;
                esac
            done
        """.trimIndent()
        val input = launcher.runCommand(
            listOf("login", AurvyonProotHost.DISTRO_ALIAS, "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script),
            rows = 24, cols = 80
        ) ?: throw IllegalStateException("AURVYON could not start Linux pointer input.")
        val buffer = ByteArray(512)
        val output = StringBuilder()
        val deadline = System.nanoTime() + 5_000_000_000L
        try {
            while (System.nanoTime() < deadline) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    input.exitCode?.let { throw IllegalStateException("Linux pointer input exited with code $it.") }
                    Thread.sleep(10)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains(marker)) return input
            }
            throw IllegalStateException(output.toString().takeLast(800).ifBlank {
                "Linux pointer input did not become ready."
            })
        } catch (error: Throwable) {
            input.close()
            throw error
        }
    }

}x" -le 1279 ] || continue
                [ "$y" -ge 0 ] && [ "$y" -le 799 ] || continue
                case "$action" in
                    M) xdotool mousemove "${'" "$y" >/dev/null 2>&1 ;;
                    D) xdotool mousemove "$x" "$y" >/dev/null 2>&1; xdotool mousedown 1 >/dev/null 2>&1 ;;
                    U) xdotool mousemove "$x" "$y" >/dev/null 2>&1; xdotool mouseup 1 >/dev/null 2>&1 ;;
                esac
            done
        """.trimIndent()
        val input = launcher.runCommand(
            listOf("login", AurvyonProotHost.DISTRO_ALIAS, "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script),
            rows = 24, cols = 80
        ) ?: throw IllegalStateException("AURVYON could not start Linux pointer input.")
        val buffer = ByteArray(512)
        val output = StringBuilder()
        val deadline = System.nanoTime() + 5_000_000_000L
        try {
            while (System.nanoTime() < deadline) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    input.exitCode?.let { throw IllegalStateException("Linux pointer input exited with code $it.") }
                    Thread.sleep(10)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains(marker)) return input
            }
            throw IllegalStateException(output.toString().takeLast(800).ifBlank {
                "Linux pointer input did not become ready."
            })
        } catch (error: Throwable) {
            input.close()
            throw error
        }
    }

}x" "$y" >/dev/null 2>&1 ;;
                    D) xdotool mousemove "${'" "$y" >/dev/null 2>&1; xdotool mousedown 1 >/dev/null 2>&1 ;;
                    U) xdotool mousemove "$x" "$y" >/dev/null 2>&1; xdotool mouseup 1 >/dev/null 2>&1 ;;
                esac
            done
        """.trimIndent()
        val input = launcher.runCommand(
            listOf("login", AurvyonProotHost.DISTRO_ALIAS, "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script),
            rows = 24, cols = 80
        ) ?: throw IllegalStateException("AURVYON could not start Linux pointer input.")
        val buffer = ByteArray(512)
        val output = StringBuilder()
        val deadline = System.nanoTime() + 5_000_000_000L
        try {
            while (System.nanoTime() < deadline) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    input.exitCode?.let { throw IllegalStateException("Linux pointer input exited with code $it.") }
                    Thread.sleep(10)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains(marker)) return input
            }
            throw IllegalStateException(output.toString().takeLast(800).ifBlank {
                "Linux pointer input did not become ready."
            })
        } catch (error: Throwable) {
            input.close()
            throw error
        }
    }

}x" "$y" >/dev/null 2>&1; xdotool mousedown 1 >/dev/null 2>&1 ;;
                    U) xdotool mousemove "${'" "$y" >/dev/null 2>&1; xdotool mouseup 1 >/dev/null 2>&1 ;;
                esac
            done
        """.trimIndent()
        val input = launcher.runCommand(
            listOf("login", AurvyonProotHost.DISTRO_ALIAS, "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script),
            rows = 24, cols = 80
        ) ?: throw IllegalStateException("AURVYON could not start Linux pointer input.")
        val buffer = ByteArray(512)
        val output = StringBuilder()
        val deadline = System.nanoTime() + 5_000_000_000L
        try {
            while (System.nanoTime() < deadline) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    input.exitCode?.let { throw IllegalStateException("Linux pointer input exited with code $it.") }
                    Thread.sleep(10)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains(marker)) return input
            }
            throw IllegalStateException(output.toString().takeLast(800).ifBlank {
                "Linux pointer input did not become ready."
            })
        } catch (error: Throwable) {
            input.close()
            throw error
        }
    }

}x" "$y" >/dev/null 2>&1; xdotool mouseup 1 >/dev/null 2>&1 ;;
                esac
            done
        """.trimIndent()
        val input = launcher.runCommand(
            listOf("login", AurvyonProotHost.DISTRO_ALIAS, "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script),
            rows = 24, cols = 80
        ) ?: throw IllegalStateException("AURVYON could not start Linux pointer input.")
        val buffer = ByteArray(512)
        val output = StringBuilder()
        val deadline = System.nanoTime() + 5_000_000_000L
        try {
            while (System.nanoTime() < deadline) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    input.exitCode?.let { throw IllegalStateException("Linux pointer input exited with code $it.") }
                    Thread.sleep(10)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains(marker)) return input
            }
            throw IllegalStateException(output.toString().takeLast(800).ifBlank {
                "Linux pointer input did not become ready."
            })
        } catch (error: Throwable) {
            input.close()
            throw error
        }
    }

}y" -ge 0 ] && [ "${'" -le 799 ] || continue
                case "$action" in
                    M) xdotool mousemove "$x" "$y" >/dev/null 2>&1 ;;
                    D) xdotool mousemove "$x" "$y" >/dev/null 2>&1; xdotool mousedown 1 >/dev/null 2>&1 ;;
                    U) xdotool mousemove "$x" "$y" >/dev/null 2>&1; xdotool mouseup 1 >/dev/null 2>&1 ;;
                esac
            done
        """.trimIndent()
        val input = launcher.runCommand(
            listOf("login", AurvyonProotHost.DISTRO_ALIAS, "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script),
            rows = 24, cols = 80
        ) ?: throw IllegalStateException("AURVYON could not start Linux pointer input.")
        val buffer = ByteArray(512)
        val output = StringBuilder()
        val deadline = System.nanoTime() + 5_000_000_000L
        try {
            while (System.nanoTime() < deadline) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    input.exitCode?.let { throw IllegalStateException("Linux pointer input exited with code $it.") }
                    Thread.sleep(10)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains(marker)) return input
            }
            throw IllegalStateException(output.toString().takeLast(800).ifBlank {
                "Linux pointer input did not become ready."
            })
        } catch (error: Throwable) {
            input.close()
            throw error
        }
    }

}x:$y" in
                    *[!0-9:]*|:*) continue ;;
                esac
                [ "${'" -ge 0 ] && [ "$x" -le 1279 ] || continue
                [ "$y" -ge 0 ] && [ "$y" -le 799 ] || continue
                case "$action" in
                    M) xdotool mousemove "$x" "$y" >/dev/null 2>&1 ;;
                    D) xdotool mousemove "$x" "$y" >/dev/null 2>&1; xdotool mousedown 1 >/dev/null 2>&1 ;;
                    U) xdotool mousemove "$x" "$y" >/dev/null 2>&1; xdotool mouseup 1 >/dev/null 2>&1 ;;
                esac
            done
        """.trimIndent()
        val input = launcher.runCommand(
            listOf("login", AurvyonProotHost.DISTRO_ALIAS, "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script),
            rows = 24, cols = 80
        ) ?: throw IllegalStateException("AURVYON could not start Linux pointer input.")
        val buffer = ByteArray(512)
        val output = StringBuilder()
        val deadline = System.nanoTime() + 5_000_000_000L
        try {
            while (System.nanoTime() < deadline) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    input.exitCode?.let { throw IllegalStateException("Linux pointer input exited with code $it.") }
                    Thread.sleep(10)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains(marker)) return input
            }
            throw IllegalStateException(output.toString().takeLast(800).ifBlank {
                "Linux pointer input did not become ready."
            })
        } catch (error: Throwable) {
            input.close()
            throw error
        }
    }

}x" -ge 0 ] && [ "${'" -le 1279 ] || continue
                [ "$y" -ge 0 ] && [ "$y" -le 799 ] || continue
                case "$action" in
                    M) xdotool mousemove "$x" "$y" >/dev/null 2>&1 ;;
                    D) xdotool mousemove "$x" "$y" >/dev/null 2>&1; xdotool mousedown 1 >/dev/null 2>&1 ;;
                    U) xdotool mousemove "$x" "$y" >/dev/null 2>&1; xdotool mouseup 1 >/dev/null 2>&1 ;;
                esac
            done
        """.trimIndent()
        val input = launcher.runCommand(
            listOf("login", AurvyonProotHost.DISTRO_ALIAS, "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script),
            rows = 24, cols = 80
        ) ?: throw IllegalStateException("AURVYON could not start Linux pointer input.")
        val buffer = ByteArray(512)
        val output = StringBuilder()
        val deadline = System.nanoTime() + 5_000_000_000L
        try {
            while (System.nanoTime() < deadline) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    input.exitCode?.let { throw IllegalStateException("Linux pointer input exited with code $it.") }
                    Thread.sleep(10)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains(marker)) return input
            }
            throw IllegalStateException(output.toString().takeLast(800).ifBlank {
                "Linux pointer input did not become ready."
            })
        } catch (error: Throwable) {
            input.close()
            throw error
        }
    }

}x" -le 1279 ] || continue
                [ "$y" -ge 0 ] && [ "$y" -le 799 ] || continue
                case "$action" in
                    M) xdotool mousemove "${'" "$y" >/dev/null 2>&1 ;;
                    D) xdotool mousemove "$x" "$y" >/dev/null 2>&1; xdotool mousedown 1 >/dev/null 2>&1 ;;
                    U) xdotool mousemove "$x" "$y" >/dev/null 2>&1; xdotool mouseup 1 >/dev/null 2>&1 ;;
                esac
            done
        """.trimIndent()
        val input = launcher.runCommand(
            listOf("login", AurvyonProotHost.DISTRO_ALIAS, "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script),
            rows = 24, cols = 80
        ) ?: throw IllegalStateException("AURVYON could not start Linux pointer input.")
        val buffer = ByteArray(512)
        val output = StringBuilder()
        val deadline = System.nanoTime() + 5_000_000_000L
        try {
            while (System.nanoTime() < deadline) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    input.exitCode?.let { throw IllegalStateException("Linux pointer input exited with code $it.") }
                    Thread.sleep(10)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains(marker)) return input
            }
            throw IllegalStateException(output.toString().takeLast(800).ifBlank {
                "Linux pointer input did not become ready."
            })
        } catch (error: Throwable) {
            input.close()
            throw error
        }
    }

}x" "$y" >/dev/null 2>&1 ;;
                    D) xdotool mousemove "${'" "$y" >/dev/null 2>&1; xdotool mousedown 1 >/dev/null 2>&1 ;;
                    U) xdotool mousemove "$x" "$y" >/dev/null 2>&1; xdotool mouseup 1 >/dev/null 2>&1 ;;
                esac
            done
        """.trimIndent()
        val input = launcher.runCommand(
            listOf("login", AurvyonProotHost.DISTRO_ALIAS, "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script),
            rows = 24, cols = 80
        ) ?: throw IllegalStateException("AURVYON could not start Linux pointer input.")
        val buffer = ByteArray(512)
        val output = StringBuilder()
        val deadline = System.nanoTime() + 5_000_000_000L
        try {
            while (System.nanoTime() < deadline) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    input.exitCode?.let { throw IllegalStateException("Linux pointer input exited with code $it.") }
                    Thread.sleep(10)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains(marker)) return input
            }
            throw IllegalStateException(output.toString().takeLast(800).ifBlank {
                "Linux pointer input did not become ready."
            })
        } catch (error: Throwable) {
            input.close()
            throw error
        }
    }

}x" "$y" >/dev/null 2>&1; xdotool mousedown 1 >/dev/null 2>&1 ;;
                    U) xdotool mousemove "${'" "$y" >/dev/null 2>&1; xdotool mouseup 1 >/dev/null 2>&1 ;;
                esac
            done
        """.trimIndent()
        val input = launcher.runCommand(
            listOf("login", AurvyonProotHost.DISTRO_ALIAS, "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script),
            rows = 24, cols = 80
        ) ?: throw IllegalStateException("AURVYON could not start Linux pointer input.")
        val buffer = ByteArray(512)
        val output = StringBuilder()
        val deadline = System.nanoTime() + 5_000_000_000L
        try {
            while (System.nanoTime() < deadline) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    input.exitCode?.let { throw IllegalStateException("Linux pointer input exited with code $it.") }
                    Thread.sleep(10)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains(marker)) return input
            }
            throw IllegalStateException(output.toString().takeLast(800).ifBlank {
                "Linux pointer input did not become ready."
            })
        } catch (error: Throwable) {
            input.close()
            throw error
        }
    }

}x" "$y" >/dev/null 2>&1; xdotool mouseup 1 >/dev/null 2>&1 ;;
                esac
            done
        """.trimIndent()
        val input = launcher.runCommand(
            listOf("login", AurvyonProotHost.DISTRO_ALIAS, "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script),
            rows = 24, cols = 80
        ) ?: throw IllegalStateException("AURVYON could not start Linux pointer input.")
        val buffer = ByteArray(512)
        val output = StringBuilder()
        val deadline = System.nanoTime() + 5_000_000_000L
        try {
            while (System.nanoTime() < deadline) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    input.exitCode?.let { throw IllegalStateException("Linux pointer input exited with code $it.") }
                    Thread.sleep(10)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains(marker)) return input
            }
            throw IllegalStateException(output.toString().takeLast(800).ifBlank {
                "Linux pointer input did not become ready."
            })
        } catch (error: Throwable) {
            input.close()
            throw error
        }
    }

}y" -le 799 ] || continue
                case "$action" in
                    M) xdotool mousemove "$x" "${'" >/dev/null 2>&1 ;;
                    D) xdotool mousemove "$x" "$y" >/dev/null 2>&1; xdotool mousedown 1 >/dev/null 2>&1 ;;
                    U) xdotool mousemove "$x" "$y" >/dev/null 2>&1; xdotool mouseup 1 >/dev/null 2>&1 ;;
                esac
            done
        """.trimIndent()
        val input = launcher.runCommand(
            listOf("login", AurvyonProotHost.DISTRO_ALIAS, "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script),
            rows = 24, cols = 80
        ) ?: throw IllegalStateException("AURVYON could not start Linux pointer input.")
        val buffer = ByteArray(512)
        val output = StringBuilder()
        val deadline = System.nanoTime() + 5_000_000_000L
        try {
            while (System.nanoTime() < deadline) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    input.exitCode?.let { throw IllegalStateException("Linux pointer input exited with code $it.") }
                    Thread.sleep(10)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains(marker)) return input
            }
            throw IllegalStateException(output.toString().takeLast(800).ifBlank {
                "Linux pointer input did not become ready."
            })
        } catch (error: Throwable) {
            input.close()
            throw error
        }
    }

}x:$y" in
                    *[!0-9:]*|:*) continue ;;
                esac
                [ "${'" -ge 0 ] && [ "$x" -le 1279 ] || continue
                [ "$y" -ge 0 ] && [ "$y" -le 799 ] || continue
                case "$action" in
                    M) xdotool mousemove "$x" "$y" >/dev/null 2>&1 ;;
                    D) xdotool mousemove "$x" "$y" >/dev/null 2>&1; xdotool mousedown 1 >/dev/null 2>&1 ;;
                    U) xdotool mousemove "$x" "$y" >/dev/null 2>&1; xdotool mouseup 1 >/dev/null 2>&1 ;;
                esac
            done
        """.trimIndent()
        val input = launcher.runCommand(
            listOf("login", AurvyonProotHost.DISTRO_ALIAS, "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script),
            rows = 24, cols = 80
        ) ?: throw IllegalStateException("AURVYON could not start Linux pointer input.")
        val buffer = ByteArray(512)
        val output = StringBuilder()
        val deadline = System.nanoTime() + 5_000_000_000L
        try {
            while (System.nanoTime() < deadline) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    input.exitCode?.let { throw IllegalStateException("Linux pointer input exited with code $it.") }
                    Thread.sleep(10)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains(marker)) return input
            }
            throw IllegalStateException(output.toString().takeLast(800).ifBlank {
                "Linux pointer input did not become ready."
            })
        } catch (error: Throwable) {
            input.close()
            throw error
        }
    }

}x" -ge 0 ] && [ "${'" -le 1279 ] || continue
                [ "$y" -ge 0 ] && [ "$y" -le 799 ] || continue
                case "$action" in
                    M) xdotool mousemove "$x" "$y" >/dev/null 2>&1 ;;
                    D) xdotool mousemove "$x" "$y" >/dev/null 2>&1; xdotool mousedown 1 >/dev/null 2>&1 ;;
                    U) xdotool mousemove "$x" "$y" >/dev/null 2>&1; xdotool mouseup 1 >/dev/null 2>&1 ;;
                esac
            done
        """.trimIndent()
        val input = launcher.runCommand(
            listOf("login", AurvyonProotHost.DISTRO_ALIAS, "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script),
            rows = 24, cols = 80
        ) ?: throw IllegalStateException("AURVYON could not start Linux pointer input.")
        val buffer = ByteArray(512)
        val output = StringBuilder()
        val deadline = System.nanoTime() + 5_000_000_000L
        try {
            while (System.nanoTime() < deadline) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    input.exitCode?.let { throw IllegalStateException("Linux pointer input exited with code $it.") }
                    Thread.sleep(10)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains(marker)) return input
            }
            throw IllegalStateException(output.toString().takeLast(800).ifBlank {
                "Linux pointer input did not become ready."
            })
        } catch (error: Throwable) {
            input.close()
            throw error
        }
    }

}x" -le 1279 ] || continue
                [ "$y" -ge 0 ] && [ "$y" -le 799 ] || continue
                case "$action" in
                    M) xdotool mousemove "${'" "$y" >/dev/null 2>&1 ;;
                    D) xdotool mousemove "$x" "$y" >/dev/null 2>&1; xdotool mousedown 1 >/dev/null 2>&1 ;;
                    U) xdotool mousemove "$x" "$y" >/dev/null 2>&1; xdotool mouseup 1 >/dev/null 2>&1 ;;
                esac
            done
        """.trimIndent()
        val input = launcher.runCommand(
            listOf("login", AurvyonProotHost.DISTRO_ALIAS, "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script),
            rows = 24, cols = 80
        ) ?: throw IllegalStateException("AURVYON could not start Linux pointer input.")
        val buffer = ByteArray(512)
        val output = StringBuilder()
        val deadline = System.nanoTime() + 5_000_000_000L
        try {
            while (System.nanoTime() < deadline) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    input.exitCode?.let { throw IllegalStateException("Linux pointer input exited with code $it.") }
                    Thread.sleep(10)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains(marker)) return input
            }
            throw IllegalStateException(output.toString().takeLast(800).ifBlank {
                "Linux pointer input did not become ready."
            })
        } catch (error: Throwable) {
            input.close()
            throw error
        }
    }

}x" "$y" >/dev/null 2>&1 ;;
                    D) xdotool mousemove "${'" "$y" >/dev/null 2>&1; xdotool mousedown 1 >/dev/null 2>&1 ;;
                    U) xdotool mousemove "$x" "$y" >/dev/null 2>&1; xdotool mouseup 1 >/dev/null 2>&1 ;;
                esac
            done
        """.trimIndent()
        val input = launcher.runCommand(
            listOf("login", AurvyonProotHost.DISTRO_ALIAS, "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script),
            rows = 24, cols = 80
        ) ?: throw IllegalStateException("AURVYON could not start Linux pointer input.")
        val buffer = ByteArray(512)
        val output = StringBuilder()
        val deadline = System.nanoTime() + 5_000_000_000L
        try {
            while (System.nanoTime() < deadline) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    input.exitCode?.let { throw IllegalStateException("Linux pointer input exited with code $it.") }
                    Thread.sleep(10)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains(marker)) return input
            }
            throw IllegalStateException(output.toString().takeLast(800).ifBlank {
                "Linux pointer input did not become ready."
            })
        } catch (error: Throwable) {
            input.close()
            throw error
        }
    }

}x" "$y" >/dev/null 2>&1; xdotool mousedown 1 >/dev/null 2>&1 ;;
                    U) xdotool mousemove "${'" "$y" >/dev/null 2>&1; xdotool mouseup 1 >/dev/null 2>&1 ;;
                esac
            done
        """.trimIndent()
        val input = launcher.runCommand(
            listOf("login", AurvyonProotHost.DISTRO_ALIAS, "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script),
            rows = 24, cols = 80
        ) ?: throw IllegalStateException("AURVYON could not start Linux pointer input.")
        val buffer = ByteArray(512)
        val output = StringBuilder()
        val deadline = System.nanoTime() + 5_000_000_000L
        try {
            while (System.nanoTime() < deadline) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    input.exitCode?.let { throw IllegalStateException("Linux pointer input exited with code $it.") }
                    Thread.sleep(10)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains(marker)) return input
            }
            throw IllegalStateException(output.toString().takeLast(800).ifBlank {
                "Linux pointer input did not become ready."
            })
        } catch (error: Throwable) {
            input.close()
            throw error
        }
    }

}x" "$y" >/dev/null 2>&1; xdotool mouseup 1 >/dev/null 2>&1 ;;
                esac
            done
        """.trimIndent()
        val input = launcher.runCommand(
            listOf("login", AurvyonProotHost.DISTRO_ALIAS, "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script),
            rows = 24, cols = 80
        ) ?: throw IllegalStateException("AURVYON could not start Linux pointer input.")
        val buffer = ByteArray(512)
        val output = StringBuilder()
        val deadline = System.nanoTime() + 5_000_000_000L
        try {
            while (System.nanoTime() < deadline) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    input.exitCode?.let { throw IllegalStateException("Linux pointer input exited with code $it.") }
                    Thread.sleep(10)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains(marker)) return input
            }
            throw IllegalStateException(output.toString().takeLast(800).ifBlank {
                "Linux pointer input did not become ready."
            })
        } catch (error: Throwable) {
            input.close()
            throw error
        }
    }

}y" >/dev/null 2>&1 ;;
                    D) xdotool mousemove "$x" "${'" >/dev/null 2>&1; xdotool mousedown 1 >/dev/null 2>&1 ;;
                    U) xdotool mousemove "$x" "$y" >/dev/null 2>&1; xdotool mouseup 1 >/dev/null 2>&1 ;;
                esac
            done
        """.trimIndent()
        val input = launcher.runCommand(
            listOf("login", AurvyonProotHost.DISTRO_ALIAS, "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script),
            rows = 24, cols = 80
        ) ?: throw IllegalStateException("AURVYON could not start Linux pointer input.")
        val buffer = ByteArray(512)
        val output = StringBuilder()
        val deadline = System.nanoTime() + 5_000_000_000L
        try {
            while (System.nanoTime() < deadline) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    input.exitCode?.let { throw IllegalStateException("Linux pointer input exited with code $it.") }
                    Thread.sleep(10)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains(marker)) return input
            }
            throw IllegalStateException(output.toString().takeLast(800).ifBlank {
                "Linux pointer input did not become ready."
            })
        } catch (error: Throwable) {
            input.close()
            throw error
        }
    }

}x:$y" in
                    *[!0-9:]*|:*) continue ;;
                esac
                [ "${'" -ge 0 ] && [ "$x" -le 1279 ] || continue
                [ "$y" -ge 0 ] && [ "$y" -le 799 ] || continue
                case "$action" in
                    M) xdotool mousemove "$x" "$y" >/dev/null 2>&1 ;;
                    D) xdotool mousemove "$x" "$y" >/dev/null 2>&1; xdotool mousedown 1 >/dev/null 2>&1 ;;
                    U) xdotool mousemove "$x" "$y" >/dev/null 2>&1; xdotool mouseup 1 >/dev/null 2>&1 ;;
                esac
            done
        """.trimIndent()
        val input = launcher.runCommand(
            listOf("login", AurvyonProotHost.DISTRO_ALIAS, "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script),
            rows = 24, cols = 80
        ) ?: throw IllegalStateException("AURVYON could not start Linux pointer input.")
        val buffer = ByteArray(512)
        val output = StringBuilder()
        val deadline = System.nanoTime() + 5_000_000_000L
        try {
            while (System.nanoTime() < deadline) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    input.exitCode?.let { throw IllegalStateException("Linux pointer input exited with code $it.") }
                    Thread.sleep(10)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains(marker)) return input
            }
            throw IllegalStateException(output.toString().takeLast(800).ifBlank {
                "Linux pointer input did not become ready."
            })
        } catch (error: Throwable) {
            input.close()
            throw error
        }
    }

}x" -ge 0 ] && [ "${'" -le 1279 ] || continue
                [ "$y" -ge 0 ] && [ "$y" -le 799 ] || continue
                case "$action" in
                    M) xdotool mousemove "$x" "$y" >/dev/null 2>&1 ;;
                    D) xdotool mousemove "$x" "$y" >/dev/null 2>&1; xdotool mousedown 1 >/dev/null 2>&1 ;;
                    U) xdotool mousemove "$x" "$y" >/dev/null 2>&1; xdotool mouseup 1 >/dev/null 2>&1 ;;
                esac
            done
        """.trimIndent()
        val input = launcher.runCommand(
            listOf("login", AurvyonProotHost.DISTRO_ALIAS, "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script),
            rows = 24, cols = 80
        ) ?: throw IllegalStateException("AURVYON could not start Linux pointer input.")
        val buffer = ByteArray(512)
        val output = StringBuilder()
        val deadline = System.nanoTime() + 5_000_000_000L
        try {
            while (System.nanoTime() < deadline) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    input.exitCode?.let { throw IllegalStateException("Linux pointer input exited with code $it.") }
                    Thread.sleep(10)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains(marker)) return input
            }
            throw IllegalStateException(output.toString().takeLast(800).ifBlank {
                "Linux pointer input did not become ready."
            })
        } catch (error: Throwable) {
            input.close()
            throw error
        }
    }

}x" -le 1279 ] || continue
                [ "$y" -ge 0 ] && [ "$y" -le 799 ] || continue
                case "$action" in
                    M) xdotool mousemove "${'" "$y" >/dev/null 2>&1 ;;
                    D) xdotool mousemove "$x" "$y" >/dev/null 2>&1; xdotool mousedown 1 >/dev/null 2>&1 ;;
                    U) xdotool mousemove "$x" "$y" >/dev/null 2>&1; xdotool mouseup 1 >/dev/null 2>&1 ;;
                esac
            done
        """.trimIndent()
        val input = launcher.runCommand(
            listOf("login", AurvyonProotHost.DISTRO_ALIAS, "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script),
            rows = 24, cols = 80
        ) ?: throw IllegalStateException("AURVYON could not start Linux pointer input.")
        val buffer = ByteArray(512)
        val output = StringBuilder()
        val deadline = System.nanoTime() + 5_000_000_000L
        try {
            while (System.nanoTime() < deadline) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    input.exitCode?.let { throw IllegalStateException("Linux pointer input exited with code $it.") }
                    Thread.sleep(10)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains(marker)) return input
            }
            throw IllegalStateException(output.toString().takeLast(800).ifBlank {
                "Linux pointer input did not become ready."
            })
        } catch (error: Throwable) {
            input.close()
            throw error
        }
    }

}x" "$y" >/dev/null 2>&1 ;;
                    D) xdotool mousemove "${'" "$y" >/dev/null 2>&1; xdotool mousedown 1 >/dev/null 2>&1 ;;
                    U) xdotool mousemove "$x" "$y" >/dev/null 2>&1; xdotool mouseup 1 >/dev/null 2>&1 ;;
                esac
            done
        """.trimIndent()
        val input = launcher.runCommand(
            listOf("login", AurvyonProotHost.DISTRO_ALIAS, "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script),
            rows = 24, cols = 80
        ) ?: throw IllegalStateException("AURVYON could not start Linux pointer input.")
        val buffer = ByteArray(512)
        val output = StringBuilder()
        val deadline = System.nanoTime() + 5_000_000_000L
        try {
            while (System.nanoTime() < deadline) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    input.exitCode?.let { throw IllegalStateException("Linux pointer input exited with code $it.") }
                    Thread.sleep(10)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains(marker)) return input
            }
            throw IllegalStateException(output.toString().takeLast(800).ifBlank {
                "Linux pointer input did not become ready."
            })
        } catch (error: Throwable) {
            input.close()
            throw error
        }
    }

}x" "$y" >/dev/null 2>&1; xdotool mousedown 1 >/dev/null 2>&1 ;;
                    U) xdotool mousemove "${'" "$y" >/dev/null 2>&1; xdotool mouseup 1 >/dev/null 2>&1 ;;
                esac
            done
        """.trimIndent()
        val input = launcher.runCommand(
            listOf("login", AurvyonProotHost.DISTRO_ALIAS, "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script),
            rows = 24, cols = 80
        ) ?: throw IllegalStateException("AURVYON could not start Linux pointer input.")
        val buffer = ByteArray(512)
        val output = StringBuilder()
        val deadline = System.nanoTime() + 5_000_000_000L
        try {
            while (System.nanoTime() < deadline) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    input.exitCode?.let { throw IllegalStateException("Linux pointer input exited with code $it.") }
                    Thread.sleep(10)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains(marker)) return input
            }
            throw IllegalStateException(output.toString().takeLast(800).ifBlank {
                "Linux pointer input did not become ready."
            })
        } catch (error: Throwable) {
            input.close()
            throw error
        }
    }

}x" "$y" >/dev/null 2>&1; xdotool mouseup 1 >/dev/null 2>&1 ;;
                esac
            done
        """.trimIndent()
        val input = launcher.runCommand(
            listOf("login", AurvyonProotHost.DISTRO_ALIAS, "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script),
            rows = 24, cols = 80
        ) ?: throw IllegalStateException("AURVYON could not start Linux pointer input.")
        val buffer = ByteArray(512)
        val output = StringBuilder()
        val deadline = System.nanoTime() + 5_000_000_000L
        try {
            while (System.nanoTime() < deadline) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    input.exitCode?.let { throw IllegalStateException("Linux pointer input exited with code $it.") }
                    Thread.sleep(10)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains(marker)) return input
            }
            throw IllegalStateException(output.toString().takeLast(800).ifBlank {
                "Linux pointer input did not become ready."
            })
        } catch (error: Throwable) {
            input.close()
            throw error
        }
    }

}y" >/dev/null 2>&1; xdotool mousedown 1 >/dev/null 2>&1 ;;
                    U) xdotool mousemove "$x" "${'" >/dev/null 2>&1; xdotool mouseup 1 >/dev/null 2>&1 ;;
                esac
            done
        """.trimIndent()
        val input = launcher.runCommand(
            listOf("login", AurvyonProotHost.DISTRO_ALIAS, "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script),
            rows = 24, cols = 80
        ) ?: throw IllegalStateException("AURVYON could not start Linux pointer input.")
        val buffer = ByteArray(512)
        val output = StringBuilder()
        val deadline = System.nanoTime() + 5_000_000_000L
        try {
            while (System.nanoTime() < deadline) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    input.exitCode?.let { throw IllegalStateException("Linux pointer input exited with code $it.") }
                    Thread.sleep(10)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains(marker)) return input
            }
            throw IllegalStateException(output.toString().takeLast(800).ifBlank {
                "Linux pointer input did not become ready."
            })
        } catch (error: Throwable) {
            input.close()
            throw error
        }
    }

}x:$y" in
                    *[!0-9:]*|:*) continue ;;
                esac
                [ "${'" -ge 0 ] && [ "$x" -le 1279 ] || continue
                [ "$y" -ge 0 ] && [ "$y" -le 799 ] || continue
                case "$action" in
                    M) xdotool mousemove "$x" "$y" >/dev/null 2>&1 ;;
                    D) xdotool mousemove "$x" "$y" >/dev/null 2>&1; xdotool mousedown 1 >/dev/null 2>&1 ;;
                    U) xdotool mousemove "$x" "$y" >/dev/null 2>&1; xdotool mouseup 1 >/dev/null 2>&1 ;;
                esac
            done
        """.trimIndent()
        val input = launcher.runCommand(
            listOf("login", AurvyonProotHost.DISTRO_ALIAS, "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script),
            rows = 24, cols = 80
        ) ?: throw IllegalStateException("AURVYON could not start Linux pointer input.")
        val buffer = ByteArray(512)
        val output = StringBuilder()
        val deadline = System.nanoTime() + 5_000_000_000L
        try {
            while (System.nanoTime() < deadline) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    input.exitCode?.let { throw IllegalStateException("Linux pointer input exited with code $it.") }
                    Thread.sleep(10)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains(marker)) return input
            }
            throw IllegalStateException(output.toString().takeLast(800).ifBlank {
                "Linux pointer input did not become ready."
            })
        } catch (error: Throwable) {
            input.close()
            throw error
        }
    }

}x" -ge 0 ] && [ "${'" -le 1279 ] || continue
                [ "$y" -ge 0 ] && [ "$y" -le 799 ] || continue
                case "$action" in
                    M) xdotool mousemove "$x" "$y" >/dev/null 2>&1 ;;
                    D) xdotool mousemove "$x" "$y" >/dev/null 2>&1; xdotool mousedown 1 >/dev/null 2>&1 ;;
                    U) xdotool mousemove "$x" "$y" >/dev/null 2>&1; xdotool mouseup 1 >/dev/null 2>&1 ;;
                esac
            done
        """.trimIndent()
        val input = launcher.runCommand(
            listOf("login", AurvyonProotHost.DISTRO_ALIAS, "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script),
            rows = 24, cols = 80
        ) ?: throw IllegalStateException("AURVYON could not start Linux pointer input.")
        val buffer = ByteArray(512)
        val output = StringBuilder()
        val deadline = System.nanoTime() + 5_000_000_000L
        try {
            while (System.nanoTime() < deadline) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    input.exitCode?.let { throw IllegalStateException("Linux pointer input exited with code $it.") }
                    Thread.sleep(10)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains(marker)) return input
            }
            throw IllegalStateException(output.toString().takeLast(800).ifBlank {
                "Linux pointer input did not become ready."
            })
        } catch (error: Throwable) {
            input.close()
            throw error
        }
    }

}x" -le 1279 ] || continue
                [ "$y" -ge 0 ] && [ "$y" -le 799 ] || continue
                case "$action" in
                    M) xdotool mousemove "${'" "$y" >/dev/null 2>&1 ;;
                    D) xdotool mousemove "$x" "$y" >/dev/null 2>&1; xdotool mousedown 1 >/dev/null 2>&1 ;;
                    U) xdotool mousemove "$x" "$y" >/dev/null 2>&1; xdotool mouseup 1 >/dev/null 2>&1 ;;
                esac
            done
        """.trimIndent()
        val input = launcher.runCommand(
            listOf("login", AurvyonProotHost.DISTRO_ALIAS, "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script),
            rows = 24, cols = 80
        ) ?: throw IllegalStateException("AURVYON could not start Linux pointer input.")
        val buffer = ByteArray(512)
        val output = StringBuilder()
        val deadline = System.nanoTime() + 5_000_000_000L
        try {
            while (System.nanoTime() < deadline) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    input.exitCode?.let { throw IllegalStateException("Linux pointer input exited with code $it.") }
                    Thread.sleep(10)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains(marker)) return input
            }
            throw IllegalStateException(output.toString().takeLast(800).ifBlank {
                "Linux pointer input did not become ready."
            })
        } catch (error: Throwable) {
            input.close()
            throw error
        }
    }

}x" "$y" >/dev/null 2>&1 ;;
                    D) xdotool mousemove "${'" "$y" >/dev/null 2>&1; xdotool mousedown 1 >/dev/null 2>&1 ;;
                    U) xdotool mousemove "$x" "$y" >/dev/null 2>&1; xdotool mouseup 1 >/dev/null 2>&1 ;;
                esac
            done
        """.trimIndent()
        val input = launcher.runCommand(
            listOf("login", AurvyonProotHost.DISTRO_ALIAS, "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script),
            rows = 24, cols = 80
        ) ?: throw IllegalStateException("AURVYON could not start Linux pointer input.")
        val buffer = ByteArray(512)
        val output = StringBuilder()
        val deadline = System.nanoTime() + 5_000_000_000L
        try {
            while (System.nanoTime() < deadline) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    input.exitCode?.let { throw IllegalStateException("Linux pointer input exited with code $it.") }
                    Thread.sleep(10)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains(marker)) return input
            }
            throw IllegalStateException(output.toString().takeLast(800).ifBlank {
                "Linux pointer input did not become ready."
            })
        } catch (error: Throwable) {
            input.close()
            throw error
        }
    }

}x" "$y" >/dev/null 2>&1; xdotool mousedown 1 >/dev/null 2>&1 ;;
                    U) xdotool mousemove "${'" "$y" >/dev/null 2>&1; xdotool mouseup 1 >/dev/null 2>&1 ;;
                esac
            done
        """.trimIndent()
        val input = launcher.runCommand(
            listOf("login", AurvyonProotHost.DISTRO_ALIAS, "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script),
            rows = 24, cols = 80
        ) ?: throw IllegalStateException("AURVYON could not start Linux pointer input.")
        val buffer = ByteArray(512)
        val output = StringBuilder()
        val deadline = System.nanoTime() + 5_000_000_000L
        try {
            while (System.nanoTime() < deadline) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    input.exitCode?.let { throw IllegalStateException("Linux pointer input exited with code $it.") }
                    Thread.sleep(10)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains(marker)) return input
            }
            throw IllegalStateException(output.toString().takeLast(800).ifBlank {
                "Linux pointer input did not become ready."
            })
        } catch (error: Throwable) {
            input.close()
            throw error
        }
    }

}x" "$y" >/dev/null 2>&1; xdotool mouseup 1 >/dev/null 2>&1 ;;
                esac
            done
        """.trimIndent()
        val input = launcher.runCommand(
            listOf("login", AurvyonProotHost.DISTRO_ALIAS, "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script),
            rows = 24, cols = 80
        ) ?: throw IllegalStateException("AURVYON could not start Linux pointer input.")
        val buffer = ByteArray(512)
        val output = StringBuilder()
        val deadline = System.nanoTime() + 5_000_000_000L
        try {
            while (System.nanoTime() < deadline) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    input.exitCode?.let { throw IllegalStateException("Linux pointer input exited with code $it.") }
                    Thread.sleep(10)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains(marker)) return input
            }
            throw IllegalStateException(output.toString().takeLast(800).ifBlank {
                "Linux pointer input did not become ready."
            })
        } catch (error: Throwable) {
            input.close()
            throw error
        }
    }

}y" >/dev/null 2>&1; xdotool mouseup 1 >/dev/null 2>&1 ;;
                esac
            done
        """.trimIndent()
        val input = launcher.runCommand(
            listOf("login", AurvyonProotHost.DISTRO_ALIAS, "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script),
            rows = 24, cols = 80
        ) ?: throw IllegalStateException("AURVYON could not start Linux pointer input.")
        val buffer = ByteArray(512)
        val output = StringBuilder()
        val deadline = System.nanoTime() + 5_000_000_000L
        try {
            while (System.nanoTime() < deadline) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    input.exitCode?.let { throw IllegalStateException("Linux pointer input exited with code $it.") }
                    Thread.sleep(10)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains(marker)) return input
            }
            throw IllegalStateException(output.toString().takeLast(800).ifBlank {
                "Linux pointer input did not become ready."
            })
        } catch (error: Throwable) {
            input.close()
            throw error
        }
    }

}x:${'" in
                    *[!0-9:]*|:*) continue ;;
                esac
                [ "${'" -ge 0 ] && [ "$x" -le 1279 ] || continue
                [ "$y" -ge 0 ] && [ "$y" -le 799 ] || continue
                case "$action" in
                    M) xdotool mousemove "$x" "$y" >/dev/null 2>&1 ;;
                    D) xdotool mousemove "$x" "$y" >/dev/null 2>&1; xdotool mousedown 1 >/dev/null 2>&1 ;;
                    U) xdotool mousemove "$x" "$y" >/dev/null 2>&1; xdotool mouseup 1 >/dev/null 2>&1 ;;
                esac
            done
        """.trimIndent()
        val input = launcher.runCommand(
            listOf("login", AurvyonProotHost.DISTRO_ALIAS, "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script),
            rows = 24, cols = 80
        ) ?: throw IllegalStateException("AURVYON could not start Linux pointer input.")
        val buffer = ByteArray(512)
        val output = StringBuilder()
        val deadline = System.nanoTime() + 5_000_000_000L
        try {
            while (System.nanoTime() < deadline) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    input.exitCode?.let { throw IllegalStateException("Linux pointer input exited with code $it.") }
                    Thread.sleep(10)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains(marker)) return input
            }
            throw IllegalStateException(output.toString().takeLast(800).ifBlank {
                "Linux pointer input did not become ready."
            })
        } catch (error: Throwable) {
            input.close()
            throw error
        }
    }

}x" -ge 0 ] && [ "${'" -le 1279 ] || continue
                [ "$y" -ge 0 ] && [ "$y" -le 799 ] || continue
                case "$action" in
                    M) xdotool mousemove "$x" "$y" >/dev/null 2>&1 ;;
                    D) xdotool mousemove "$x" "$y" >/dev/null 2>&1; xdotool mousedown 1 >/dev/null 2>&1 ;;
                    U) xdotool mousemove "$x" "$y" >/dev/null 2>&1; xdotool mouseup 1 >/dev/null 2>&1 ;;
                esac
            done
        """.trimIndent()
        val input = launcher.runCommand(
            listOf("login", AurvyonProotHost.DISTRO_ALIAS, "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script),
            rows = 24, cols = 80
        ) ?: throw IllegalStateException("AURVYON could not start Linux pointer input.")
        val buffer = ByteArray(512)
        val output = StringBuilder()
        val deadline = System.nanoTime() + 5_000_000_000L
        try {
            while (System.nanoTime() < deadline) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    input.exitCode?.let { throw IllegalStateException("Linux pointer input exited with code $it.") }
                    Thread.sleep(10)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains(marker)) return input
            }
            throw IllegalStateException(output.toString().takeLast(800).ifBlank {
                "Linux pointer input did not become ready."
            })
        } catch (error: Throwable) {
            input.close()
            throw error
        }
    }

}x" -le 1279 ] || continue
                [ "$y" -ge 0 ] && [ "$y" -le 799 ] || continue
                case "$action" in
                    M) xdotool mousemove "${'" "$y" >/dev/null 2>&1 ;;
                    D) xdotool mousemove "$x" "$y" >/dev/null 2>&1; xdotool mousedown 1 >/dev/null 2>&1 ;;
                    U) xdotool mousemove "$x" "$y" >/dev/null 2>&1; xdotool mouseup 1 >/dev/null 2>&1 ;;
                esac
            done
        """.trimIndent()
        val input = launcher.runCommand(
            listOf("login", AurvyonProotHost.DISTRO_ALIAS, "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script),
            rows = 24, cols = 80
        ) ?: throw IllegalStateException("AURVYON could not start Linux pointer input.")
        val buffer = ByteArray(512)
        val output = StringBuilder()
        val deadline = System.nanoTime() + 5_000_000_000L
        try {
            while (System.nanoTime() < deadline) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    input.exitCode?.let { throw IllegalStateException("Linux pointer input exited with code $it.") }
                    Thread.sleep(10)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains(marker)) return input
            }
            throw IllegalStateException(output.toString().takeLast(800).ifBlank {
                "Linux pointer input did not become ready."
            })
        } catch (error: Throwable) {
            input.close()
            throw error
        }
    }

}x" "$y" >/dev/null 2>&1 ;;
                    D) xdotool mousemove "${'" "$y" >/dev/null 2>&1; xdotool mousedown 1 >/dev/null 2>&1 ;;
                    U) xdotool mousemove "$x" "$y" >/dev/null 2>&1; xdotool mouseup 1 >/dev/null 2>&1 ;;
                esac
            done
        """.trimIndent()
        val input = launcher.runCommand(
            listOf("login", AurvyonProotHost.DISTRO_ALIAS, "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script),
            rows = 24, cols = 80
        ) ?: throw IllegalStateException("AURVYON could not start Linux pointer input.")
        val buffer = ByteArray(512)
        val output = StringBuilder()
        val deadline = System.nanoTime() + 5_000_000_000L
        try {
            while (System.nanoTime() < deadline) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    input.exitCode?.let { throw IllegalStateException("Linux pointer input exited with code $it.") }
                    Thread.sleep(10)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains(marker)) return input
            }
            throw IllegalStateException(output.toString().takeLast(800).ifBlank {
                "Linux pointer input did not become ready."
            })
        } catch (error: Throwable) {
            input.close()
            throw error
        }
    }

}x" "$y" >/dev/null 2>&1; xdotool mousedown 1 >/dev/null 2>&1 ;;
                    U) xdotool mousemove "${'" "$y" >/dev/null 2>&1; xdotool mouseup 1 >/dev/null 2>&1 ;;
                esac
            done
        """.trimIndent()
        val input = launcher.runCommand(
            listOf("login", AurvyonProotHost.DISTRO_ALIAS, "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script),
            rows = 24, cols = 80
        ) ?: throw IllegalStateException("AURVYON could not start Linux pointer input.")
        val buffer = ByteArray(512)
        val output = StringBuilder()
        val deadline = System.nanoTime() + 5_000_000_000L
        try {
            while (System.nanoTime() < deadline) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    input.exitCode?.let { throw IllegalStateException("Linux pointer input exited with code $it.") }
                    Thread.sleep(10)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains(marker)) return input
            }
            throw IllegalStateException(output.toString().takeLast(800).ifBlank {
                "Linux pointer input did not become ready."
            })
        } catch (error: Throwable) {
            input.close()
            throw error
        }
    }

}x" "$y" >/dev/null 2>&1; xdotool mouseup 1 >/dev/null 2>&1 ;;
                esac
            done
        """.trimIndent()
        val input = launcher.runCommand(
            listOf("login", AurvyonProotHost.DISTRO_ALIAS, "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script),
            rows = 24, cols = 80
        ) ?: throw IllegalStateException("AURVYON could not start Linux pointer input.")
        val buffer = ByteArray(512)
        val output = StringBuilder()
        val deadline = System.nanoTime() + 5_000_000_000L
        try {
            while (System.nanoTime() < deadline) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    input.exitCode?.let { throw IllegalStateException("Linux pointer input exited with code $it.") }
                    Thread.sleep(10)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains(marker)) return input
            }
            throw IllegalStateException(output.toString().takeLast(800).ifBlank {
                "Linux pointer input did not become ready."
            })
        } catch (error: Throwable) {
            input.close()
            throw error
        }
    }

}y" in
                    *[!0-9:]*|:*) continue ;;
                esac
                [ "${'" -ge 0 ] && [ "$x" -le 1279 ] || continue
                [ "${'" -ge 0 ] && [ "$y" -le 799 ] || continue
                case "$action" in
                    M) xdotool mousemove "$x" "$y" >/dev/null 2>&1 ;;
                    D) xdotool mousemove "$x" "$y" >/dev/null 2>&1; xdotool mousedown 1 >/dev/null 2>&1 ;;
                    U) xdotool mousemove "$x" "$y" >/dev/null 2>&1; xdotool mouseup 1 >/dev/null 2>&1 ;;
                esac
            done
        """.trimIndent()
        val input = launcher.runCommand(
            listOf("login", AurvyonProotHost.DISTRO_ALIAS, "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script),
            rows = 24, cols = 80
        ) ?: throw IllegalStateException("AURVYON could not start Linux pointer input.")
        val buffer = ByteArray(512)
        val output = StringBuilder()
        val deadline = System.nanoTime() + 5_000_000_000L
        try {
            while (System.nanoTime() < deadline) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    input.exitCode?.let { throw IllegalStateException("Linux pointer input exited with code $it.") }
                    Thread.sleep(10)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains(marker)) return input
            }
            throw IllegalStateException(output.toString().takeLast(800).ifBlank {
                "Linux pointer input did not become ready."
            })
        } catch (error: Throwable) {
            input.close()
            throw error
        }
    }

}x" -ge 0 ] && [ "${'" -le 1279 ] || continue
                [ "$y" -ge 0 ] && [ "$y" -le 799 ] || continue
                case "$action" in
                    M) xdotool mousemove "$x" "$y" >/dev/null 2>&1 ;;
                    D) xdotool mousemove "$x" "$y" >/dev/null 2>&1; xdotool mousedown 1 >/dev/null 2>&1 ;;
                    U) xdotool mousemove "$x" "$y" >/dev/null 2>&1; xdotool mouseup 1 >/dev/null 2>&1 ;;
                esac
            done
        """.trimIndent()
        val input = launcher.runCommand(
            listOf("login", AurvyonProotHost.DISTRO_ALIAS, "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script),
            rows = 24, cols = 80
        ) ?: throw IllegalStateException("AURVYON could not start Linux pointer input.")
        val buffer = ByteArray(512)
        val output = StringBuilder()
        val deadline = System.nanoTime() + 5_000_000_000L
        try {
            while (System.nanoTime() < deadline) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    input.exitCode?.let { throw IllegalStateException("Linux pointer input exited with code $it.") }
                    Thread.sleep(10)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains(marker)) return input
            }
            throw IllegalStateException(output.toString().takeLast(800).ifBlank {
                "Linux pointer input did not become ready."
            })
        } catch (error: Throwable) {
            input.close()
            throw error
        }
    }

}x" -le 1279 ] || continue
                [ "$y" -ge 0 ] && [ "$y" -le 799 ] || continue
                case "$action" in
                    M) xdotool mousemove "${'" "$y" >/dev/null 2>&1 ;;
                    D) xdotool mousemove "$x" "$y" >/dev/null 2>&1; xdotool mousedown 1 >/dev/null 2>&1 ;;
                    U) xdotool mousemove "$x" "$y" >/dev/null 2>&1; xdotool mouseup 1 >/dev/null 2>&1 ;;
                esac
            done
        """.trimIndent()
        val input = launcher.runCommand(
            listOf("login", AurvyonProotHost.DISTRO_ALIAS, "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script),
            rows = 24, cols = 80
        ) ?: throw IllegalStateException("AURVYON could not start Linux pointer input.")
        val buffer = ByteArray(512)
        val output = StringBuilder()
        val deadline = System.nanoTime() + 5_000_000_000L
        try {
            while (System.nanoTime() < deadline) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    input.exitCode?.let { throw IllegalStateException("Linux pointer input exited with code $it.") }
                    Thread.sleep(10)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains(marker)) return input
            }
            throw IllegalStateException(output.toString().takeLast(800).ifBlank {
                "Linux pointer input did not become ready."
            })
        } catch (error: Throwable) {
            input.close()
            throw error
        }
    }

}x" "$y" >/dev/null 2>&1 ;;
                    D) xdotool mousemove "${'" "$y" >/dev/null 2>&1; xdotool mousedown 1 >/dev/null 2>&1 ;;
                    U) xdotool mousemove "$x" "$y" >/dev/null 2>&1; xdotool mouseup 1 >/dev/null 2>&1 ;;
                esac
            done
        """.trimIndent()
        val input = launcher.runCommand(
            listOf("login", AurvyonProotHost.DISTRO_ALIAS, "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script),
            rows = 24, cols = 80
        ) ?: throw IllegalStateException("AURVYON could not start Linux pointer input.")
        val buffer = ByteArray(512)
        val output = StringBuilder()
        val deadline = System.nanoTime() + 5_000_000_000L
        try {
            while (System.nanoTime() < deadline) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    input.exitCode?.let { throw IllegalStateException("Linux pointer input exited with code $it.") }
                    Thread.sleep(10)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains(marker)) return input
            }
            throw IllegalStateException(output.toString().takeLast(800).ifBlank {
                "Linux pointer input did not become ready."
            })
        } catch (error: Throwable) {
            input.close()
            throw error
        }
    }

}x" "$y" >/dev/null 2>&1; xdotool mousedown 1 >/dev/null 2>&1 ;;
                    U) xdotool mousemove "${'" "$y" >/dev/null 2>&1; xdotool mouseup 1 >/dev/null 2>&1 ;;
                esac
            done
        """.trimIndent()
        val input = launcher.runCommand(
            listOf("login", AurvyonProotHost.DISTRO_ALIAS, "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script),
            rows = 24, cols = 80
        ) ?: throw IllegalStateException("AURVYON could not start Linux pointer input.")
        val buffer = ByteArray(512)
        val output = StringBuilder()
        val deadline = System.nanoTime() + 5_000_000_000L
        try {
            while (System.nanoTime() < deadline) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    input.exitCode?.let { throw IllegalStateException("Linux pointer input exited with code $it.") }
                    Thread.sleep(10)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains(marker)) return input
            }
            throw IllegalStateException(output.toString().takeLast(800).ifBlank {
                "Linux pointer input did not become ready."
            })
        } catch (error: Throwable) {
            input.close()
            throw error
        }
    }

}x" "$y" >/dev/null 2>&1; xdotool mouseup 1 >/dev/null 2>&1 ;;
                esac
            done
        """.trimIndent()
        val input = launcher.runCommand(
            listOf("login", AurvyonProotHost.DISTRO_ALIAS, "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script),
            rows = 24, cols = 80
        ) ?: throw IllegalStateException("AURVYON could not start Linux pointer input.")
        val buffer = ByteArray(512)
        val output = StringBuilder()
        val deadline = System.nanoTime() + 5_000_000_000L
        try {
            while (System.nanoTime() < deadline) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    input.exitCode?.let { throw IllegalStateException("Linux pointer input exited with code $it.") }
                    Thread.sleep(10)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains(marker)) return input
            }
            throw IllegalStateException(output.toString().takeLast(800).ifBlank {
                "Linux pointer input did not become ready."
            })
        } catch (error: Throwable) {
            input.close()
            throw error
        }
    }

}y" -ge 0 ] && [ "${'" -le 799 ] || continue
                case "$action" in
                    M) xdotool mousemove "$x" "$y" >/dev/null 2>&1 ;;
                    D) xdotool mousemove "$x" "$y" >/dev/null 2>&1; xdotool mousedown 1 >/dev/null 2>&1 ;;
                    U) xdotool mousemove "$x" "$y" >/dev/null 2>&1; xdotool mouseup 1 >/dev/null 2>&1 ;;
                esac
            done
        """.trimIndent()
        val input = launcher.runCommand(
            listOf("login", AurvyonProotHost.DISTRO_ALIAS, "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script),
            rows = 24, cols = 80
        ) ?: throw IllegalStateException("AURVYON could not start Linux pointer input.")
        val buffer = ByteArray(512)
        val output = StringBuilder()
        val deadline = System.nanoTime() + 5_000_000_000L
        try {
            while (System.nanoTime() < deadline) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    input.exitCode?.let { throw IllegalStateException("Linux pointer input exited with code $it.") }
                    Thread.sleep(10)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains(marker)) return input
            }
            throw IllegalStateException(output.toString().takeLast(800).ifBlank {
                "Linux pointer input did not become ready."
            })
        } catch (error: Throwable) {
            input.close()
            throw error
        }
    }

}x" -ge 0 ] && [ "${'" -le 1279 ] || continue
                [ "$y" -ge 0 ] && [ "$y" -le 799 ] || continue
                case "$action" in
                    M) xdotool mousemove "$x" "$y" >/dev/null 2>&1 ;;
                    D) xdotool mousemove "$x" "$y" >/dev/null 2>&1; xdotool mousedown 1 >/dev/null 2>&1 ;;
                    U) xdotool mousemove "$x" "$y" >/dev/null 2>&1; xdotool mouseup 1 >/dev/null 2>&1 ;;
                esac
            done
        """.trimIndent()
        val input = launcher.runCommand(
            listOf("login", AurvyonProotHost.DISTRO_ALIAS, "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script),
            rows = 24, cols = 80
        ) ?: throw IllegalStateException("AURVYON could not start Linux pointer input.")
        val buffer = ByteArray(512)
        val output = StringBuilder()
        val deadline = System.nanoTime() + 5_000_000_000L
        try {
            while (System.nanoTime() < deadline) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    input.exitCode?.let { throw IllegalStateException("Linux pointer input exited with code $it.") }
                    Thread.sleep(10)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains(marker)) return input
            }
            throw IllegalStateException(output.toString().takeLast(800).ifBlank {
                "Linux pointer input did not become ready."
            })
        } catch (error: Throwable) {
            input.close()
            throw error
        }
    }

}x" -le 1279 ] || continue
                [ "$y" -ge 0 ] && [ "$y" -le 799 ] || continue
                case "$action" in
                    M) xdotool mousemove "${'" "$y" >/dev/null 2>&1 ;;
                    D) xdotool mousemove "$x" "$y" >/dev/null 2>&1; xdotool mousedown 1 >/dev/null 2>&1 ;;
                    U) xdotool mousemove "$x" "$y" >/dev/null 2>&1; xdotool mouseup 1 >/dev/null 2>&1 ;;
                esac
            done
        """.trimIndent()
        val input = launcher.runCommand(
            listOf("login", AurvyonProotHost.DISTRO_ALIAS, "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script),
            rows = 24, cols = 80
        ) ?: throw IllegalStateException("AURVYON could not start Linux pointer input.")
        val buffer = ByteArray(512)
        val output = StringBuilder()
        val deadline = System.nanoTime() + 5_000_000_000L
        try {
            while (System.nanoTime() < deadline) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    input.exitCode?.let { throw IllegalStateException("Linux pointer input exited with code $it.") }
                    Thread.sleep(10)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains(marker)) return input
            }
            throw IllegalStateException(output.toString().takeLast(800).ifBlank {
                "Linux pointer input did not become ready."
            })
        } catch (error: Throwable) {
            input.close()
            throw error
        }
    }

}x" "$y" >/dev/null 2>&1 ;;
                    D) xdotool mousemove "${'" "$y" >/dev/null 2>&1; xdotool mousedown 1 >/dev/null 2>&1 ;;
                    U) xdotool mousemove "$x" "$y" >/dev/null 2>&1; xdotool mouseup 1 >/dev/null 2>&1 ;;
                esac
            done
        """.trimIndent()
        val input = launcher.runCommand(
            listOf("login", AurvyonProotHost.DISTRO_ALIAS, "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script),
            rows = 24, cols = 80
        ) ?: throw IllegalStateException("AURVYON could not start Linux pointer input.")
        val buffer = ByteArray(512)
        val output = StringBuilder()
        val deadline = System.nanoTime() + 5_000_000_000L
        try {
            while (System.nanoTime() < deadline) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    input.exitCode?.let { throw IllegalStateException("Linux pointer input exited with code $it.") }
                    Thread.sleep(10)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains(marker)) return input
            }
            throw IllegalStateException(output.toString().takeLast(800).ifBlank {
                "Linux pointer input did not become ready."
            })
        } catch (error: Throwable) {
            input.close()
            throw error
        }
    }

}x" "$y" >/dev/null 2>&1; xdotool mousedown 1 >/dev/null 2>&1 ;;
                    U) xdotool mousemove "${'" "$y" >/dev/null 2>&1; xdotool mouseup 1 >/dev/null 2>&1 ;;
                esac
            done
        """.trimIndent()
        val input = launcher.runCommand(
            listOf("login", AurvyonProotHost.DISTRO_ALIAS, "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script),
            rows = 24, cols = 80
        ) ?: throw IllegalStateException("AURVYON could not start Linux pointer input.")
        val buffer = ByteArray(512)
        val output = StringBuilder()
        val deadline = System.nanoTime() + 5_000_000_000L
        try {
            while (System.nanoTime() < deadline) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    input.exitCode?.let { throw IllegalStateException("Linux pointer input exited with code $it.") }
                    Thread.sleep(10)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains(marker)) return input
            }
            throw IllegalStateException(output.toString().takeLast(800).ifBlank {
                "Linux pointer input did not become ready."
            })
        } catch (error: Throwable) {
            input.close()
            throw error
        }
    }

}x" "$y" >/dev/null 2>&1; xdotool mouseup 1 >/dev/null 2>&1 ;;
                esac
            done
        """.trimIndent()
        val input = launcher.runCommand(
            listOf("login", AurvyonProotHost.DISTRO_ALIAS, "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script),
            rows = 24, cols = 80
        ) ?: throw IllegalStateException("AURVYON could not start Linux pointer input.")
        val buffer = ByteArray(512)
        val output = StringBuilder()
        val deadline = System.nanoTime() + 5_000_000_000L
        try {
            while (System.nanoTime() < deadline) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    input.exitCode?.let { throw IllegalStateException("Linux pointer input exited with code $it.") }
                    Thread.sleep(10)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains(marker)) return input
            }
            throw IllegalStateException(output.toString().takeLast(800).ifBlank {
                "Linux pointer input did not become ready."
            })
        } catch (error: Throwable) {
            input.close()
            throw error
        }
    }

}y" -le 799 ] || continue
                case "$action" in
                    M) xdotool mousemove "$x" "${'" >/dev/null 2>&1 ;;
                    D) xdotool mousemove "$x" "$y" >/dev/null 2>&1; xdotool mousedown 1 >/dev/null 2>&1 ;;
                    U) xdotool mousemove "$x" "$y" >/dev/null 2>&1; xdotool mouseup 1 >/dev/null 2>&1 ;;
                esac
            done
        """.trimIndent()
        val input = launcher.runCommand(
            listOf("login", AurvyonProotHost.DISTRO_ALIAS, "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script),
            rows = 24, cols = 80
        ) ?: throw IllegalStateException("AURVYON could not start Linux pointer input.")
        val buffer = ByteArray(512)
        val output = StringBuilder()
        val deadline = System.nanoTime() + 5_000_000_000L
        try {
            while (System.nanoTime() < deadline) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    input.exitCode?.let { throw IllegalStateException("Linux pointer input exited with code $it.") }
                    Thread.sleep(10)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains(marker)) return input
            }
            throw IllegalStateException(output.toString().takeLast(800).ifBlank {
                "Linux pointer input did not become ready."
            })
        } catch (error: Throwable) {
            input.close()
            throw error
        }
    }

}x" -ge 0 ] && [ "${'" -le 1279 ] || continue
                [ "$y" -ge 0 ] && [ "$y" -le 799 ] || continue
                case "$action" in
                    M) xdotool mousemove "$x" "$y" >/dev/null 2>&1 ;;
                    D) xdotool mousemove "$x" "$y" >/dev/null 2>&1; xdotool mousedown 1 >/dev/null 2>&1 ;;
                    U) xdotool mousemove "$x" "$y" >/dev/null 2>&1; xdotool mouseup 1 >/dev/null 2>&1 ;;
                esac
            done
        """.trimIndent()
        val input = launcher.runCommand(
            listOf("login", AurvyonProotHost.DISTRO_ALIAS, "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script),
            rows = 24, cols = 80
        ) ?: throw IllegalStateException("AURVYON could not start Linux pointer input.")
        val buffer = ByteArray(512)
        val output = StringBuilder()
        val deadline = System.nanoTime() + 5_000_000_000L
        try {
            while (System.nanoTime() < deadline) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    input.exitCode?.let { throw IllegalStateException("Linux pointer input exited with code $it.") }
                    Thread.sleep(10)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains(marker)) return input
            }
            throw IllegalStateException(output.toString().takeLast(800).ifBlank {
                "Linux pointer input did not become ready."
            })
        } catch (error: Throwable) {
            input.close()
            throw error
        }
    }

}x" -le 1279 ] || continue
                [ "$y" -ge 0 ] && [ "$y" -le 799 ] || continue
                case "$action" in
                    M) xdotool mousemove "${'" "$y" >/dev/null 2>&1 ;;
                    D) xdotool mousemove "$x" "$y" >/dev/null 2>&1; xdotool mousedown 1 >/dev/null 2>&1 ;;
                    U) xdotool mousemove "$x" "$y" >/dev/null 2>&1; xdotool mouseup 1 >/dev/null 2>&1 ;;
                esac
            done
        """.trimIndent()
        val input = launcher.runCommand(
            listOf("login", AurvyonProotHost.DISTRO_ALIAS, "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script),
            rows = 24, cols = 80
        ) ?: throw IllegalStateException("AURVYON could not start Linux pointer input.")
        val buffer = ByteArray(512)
        val output = StringBuilder()
        val deadline = System.nanoTime() + 5_000_000_000L
        try {
            while (System.nanoTime() < deadline) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    input.exitCode?.let { throw IllegalStateException("Linux pointer input exited with code $it.") }
                    Thread.sleep(10)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains(marker)) return input
            }
            throw IllegalStateException(output.toString().takeLast(800).ifBlank {
                "Linux pointer input did not become ready."
            })
        } catch (error: Throwable) {
            input.close()
            throw error
        }
    }

}x" "$y" >/dev/null 2>&1 ;;
                    D) xdotool mousemove "${'" "$y" >/dev/null 2>&1; xdotool mousedown 1 >/dev/null 2>&1 ;;
                    U) xdotool mousemove "$x" "$y" >/dev/null 2>&1; xdotool mouseup 1 >/dev/null 2>&1 ;;
                esac
            done
        """.trimIndent()
        val input = launcher.runCommand(
            listOf("login", AurvyonProotHost.DISTRO_ALIAS, "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script),
            rows = 24, cols = 80
        ) ?: throw IllegalStateException("AURVYON could not start Linux pointer input.")
        val buffer = ByteArray(512)
        val output = StringBuilder()
        val deadline = System.nanoTime() + 5_000_000_000L
        try {
            while (System.nanoTime() < deadline) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    input.exitCode?.let { throw IllegalStateException("Linux pointer input exited with code $it.") }
                    Thread.sleep(10)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains(marker)) return input
            }
            throw IllegalStateException(output.toString().takeLast(800).ifBlank {
                "Linux pointer input did not become ready."
            })
        } catch (error: Throwable) {
            input.close()
            throw error
        }
    }

}x" "$y" >/dev/null 2>&1; xdotool mousedown 1 >/dev/null 2>&1 ;;
                    U) xdotool mousemove "${'" "$y" >/dev/null 2>&1; xdotool mouseup 1 >/dev/null 2>&1 ;;
                esac
            done
        """.trimIndent()
        val input = launcher.runCommand(
            listOf("login", AurvyonProotHost.DISTRO_ALIAS, "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script),
            rows = 24, cols = 80
        ) ?: throw IllegalStateException("AURVYON could not start Linux pointer input.")
        val buffer = ByteArray(512)
        val output = StringBuilder()
        val deadline = System.nanoTime() + 5_000_000_000L
        try {
            while (System.nanoTime() < deadline) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    input.exitCode?.let { throw IllegalStateException("Linux pointer input exited with code $it.") }
                    Thread.sleep(10)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains(marker)) return input
            }
            throw IllegalStateException(output.toString().takeLast(800).ifBlank {
                "Linux pointer input did not become ready."
            })
        } catch (error: Throwable) {
            input.close()
            throw error
        }
    }

}x" "$y" >/dev/null 2>&1; xdotool mouseup 1 >/dev/null 2>&1 ;;
                esac
            done
        """.trimIndent()
        val input = launcher.runCommand(
            listOf("login", AurvyonProotHost.DISTRO_ALIAS, "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script),
            rows = 24, cols = 80
        ) ?: throw IllegalStateException("AURVYON could not start Linux pointer input.")
        val buffer = ByteArray(512)
        val output = StringBuilder()
        val deadline = System.nanoTime() + 5_000_000_000L
        try {
            while (System.nanoTime() < deadline) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    input.exitCode?.let { throw IllegalStateException("Linux pointer input exited with code $it.") }
                    Thread.sleep(10)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains(marker)) return input
            }
            throw IllegalStateException(output.toString().takeLast(800).ifBlank {
                "Linux pointer input did not become ready."
            })
        } catch (error: Throwable) {
            input.close()
            throw error
        }
    }

}y" >/dev/null 2>&1 ;;
                    D) xdotool mousemove "$x" "${'" >/dev/null 2>&1; xdotool mousedown 1 >/dev/null 2>&1 ;;
                    U) xdotool mousemove "$x" "$y" >/dev/null 2>&1; xdotool mouseup 1 >/dev/null 2>&1 ;;
                esac
            done
        """.trimIndent()
        val input = launcher.runCommand(
            listOf("login", AurvyonProotHost.DISTRO_ALIAS, "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script),
            rows = 24, cols = 80
        ) ?: throw IllegalStateException("AURVYON could not start Linux pointer input.")
        val buffer = ByteArray(512)
        val output = StringBuilder()
        val deadline = System.nanoTime() + 5_000_000_000L
        try {
            while (System.nanoTime() < deadline) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    input.exitCode?.let { throw IllegalStateException("Linux pointer input exited with code $it.") }
                    Thread.sleep(10)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains(marker)) return input
            }
            throw IllegalStateException(output.toString().takeLast(800).ifBlank {
                "Linux pointer input did not become ready."
            })
        } catch (error: Throwable) {
            input.close()
            throw error
        }
    }

}x" -ge 0 ] && [ "${'" -le 1279 ] || continue
                [ "$y" -ge 0 ] && [ "$y" -le 799 ] || continue
                case "$action" in
                    M) xdotool mousemove "$x" "$y" >/dev/null 2>&1 ;;
                    D) xdotool mousemove "$x" "$y" >/dev/null 2>&1; xdotool mousedown 1 >/dev/null 2>&1 ;;
                    U) xdotool mousemove "$x" "$y" >/dev/null 2>&1; xdotool mouseup 1 >/dev/null 2>&1 ;;
                esac
            done
        """.trimIndent()
        val input = launcher.runCommand(
            listOf("login", AurvyonProotHost.DISTRO_ALIAS, "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script),
            rows = 24, cols = 80
        ) ?: throw IllegalStateException("AURVYON could not start Linux pointer input.")
        val buffer = ByteArray(512)
        val output = StringBuilder()
        val deadline = System.nanoTime() + 5_000_000_000L
        try {
            while (System.nanoTime() < deadline) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    input.exitCode?.let { throw IllegalStateException("Linux pointer input exited with code $it.") }
                    Thread.sleep(10)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains(marker)) return input
            }
            throw IllegalStateException(output.toString().takeLast(800).ifBlank {
                "Linux pointer input did not become ready."
            })
        } catch (error: Throwable) {
            input.close()
            throw error
        }
    }

}x" -le 1279 ] || continue
                [ "$y" -ge 0 ] && [ "$y" -le 799 ] || continue
                case "$action" in
                    M) xdotool mousemove "${'" "$y" >/dev/null 2>&1 ;;
                    D) xdotool mousemove "$x" "$y" >/dev/null 2>&1; xdotool mousedown 1 >/dev/null 2>&1 ;;
                    U) xdotool mousemove "$x" "$y" >/dev/null 2>&1; xdotool mouseup 1 >/dev/null 2>&1 ;;
                esac
            done
        """.trimIndent()
        val input = launcher.runCommand(
            listOf("login", AurvyonProotHost.DISTRO_ALIAS, "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script),
            rows = 24, cols = 80
        ) ?: throw IllegalStateException("AURVYON could not start Linux pointer input.")
        val buffer = ByteArray(512)
        val output = StringBuilder()
        val deadline = System.nanoTime() + 5_000_000_000L
        try {
            while (System.nanoTime() < deadline) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    input.exitCode?.let { throw IllegalStateException("Linux pointer input exited with code $it.") }
                    Thread.sleep(10)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains(marker)) return input
            }
            throw IllegalStateException(output.toString().takeLast(800).ifBlank {
                "Linux pointer input did not become ready."
            })
        } catch (error: Throwable) {
            input.close()
            throw error
        }
    }

}x" "$y" >/dev/null 2>&1 ;;
                    D) xdotool mousemove "${'" "$y" >/dev/null 2>&1; xdotool mousedown 1 >/dev/null 2>&1 ;;
                    U) xdotool mousemove "$x" "$y" >/dev/null 2>&1; xdotool mouseup 1 >/dev/null 2>&1 ;;
                esac
            done
        """.trimIndent()
        val input = launcher.runCommand(
            listOf("login", AurvyonProotHost.DISTRO_ALIAS, "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script),
            rows = 24, cols = 80
        ) ?: throw IllegalStateException("AURVYON could not start Linux pointer input.")
        val buffer = ByteArray(512)
        val output = StringBuilder()
        val deadline = System.nanoTime() + 5_000_000_000L
        try {
            while (System.nanoTime() < deadline) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    input.exitCode?.let { throw IllegalStateException("Linux pointer input exited with code $it.") }
                    Thread.sleep(10)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains(marker)) return input
            }
            throw IllegalStateException(output.toString().takeLast(800).ifBlank {
                "Linux pointer input did not become ready."
            })
        } catch (error: Throwable) {
            input.close()
            throw error
        }
    }

}x" "$y" >/dev/null 2>&1; xdotool mousedown 1 >/dev/null 2>&1 ;;
                    U) xdotool mousemove "${'" "$y" >/dev/null 2>&1; xdotool mouseup 1 >/dev/null 2>&1 ;;
                esac
            done
        """.trimIndent()
        val input = launcher.runCommand(
            listOf("login", AurvyonProotHost.DISTRO_ALIAS, "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script),
            rows = 24, cols = 80
        ) ?: throw IllegalStateException("AURVYON could not start Linux pointer input.")
        val buffer = ByteArray(512)
        val output = StringBuilder()
        val deadline = System.nanoTime() + 5_000_000_000L
        try {
            while (System.nanoTime() < deadline) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    input.exitCode?.let { throw IllegalStateException("Linux pointer input exited with code $it.") }
                    Thread.sleep(10)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains(marker)) return input
            }
            throw IllegalStateException(output.toString().takeLast(800).ifBlank {
                "Linux pointer input did not become ready."
            })
        } catch (error: Throwable) {
            input.close()
            throw error
        }
    }

}x" "$y" >/dev/null 2>&1; xdotool mouseup 1 >/dev/null 2>&1 ;;
                esac
            done
        """.trimIndent()
        val input = launcher.runCommand(
            listOf("login", AurvyonProotHost.DISTRO_ALIAS, "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script),
            rows = 24, cols = 80
        ) ?: throw IllegalStateException("AURVYON could not start Linux pointer input.")
        val buffer = ByteArray(512)
        val output = StringBuilder()
        val deadline = System.nanoTime() + 5_000_000_000L
        try {
            while (System.nanoTime() < deadline) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    input.exitCode?.let { throw IllegalStateException("Linux pointer input exited with code $it.") }
                    Thread.sleep(10)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains(marker)) return input
            }
            throw IllegalStateException(output.toString().takeLast(800).ifBlank {
                "Linux pointer input did not become ready."
            })
        } catch (error: Throwable) {
            input.close()
            throw error
        }
    }

}y" >/dev/null 2>&1; xdotool mousedown 1 >/dev/null 2>&1 ;;
                    U) xdotool mousemove "$x" "${'" >/dev/null 2>&1; xdotool mouseup 1 >/dev/null 2>&1 ;;
                esac
            done
        """.trimIndent()
        val input = launcher.runCommand(
            listOf("login", AurvyonProotHost.DISTRO_ALIAS, "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script),
            rows = 24, cols = 80
        ) ?: throw IllegalStateException("AURVYON could not start Linux pointer input.")
        val buffer = ByteArray(512)
        val output = StringBuilder()
        val deadline = System.nanoTime() + 5_000_000_000L
        try {
            while (System.nanoTime() < deadline) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    input.exitCode?.let { throw IllegalStateException("Linux pointer input exited with code $it.") }
                    Thread.sleep(10)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains(marker)) return input
            }
            throw IllegalStateException(output.toString().takeLast(800).ifBlank {
                "Linux pointer input did not become ready."
            })
        } catch (error: Throwable) {
            input.close()
            throw error
        }
    }

}x" -ge 0 ] && [ "${'" -le 1279 ] || continue
                [ "$y" -ge 0 ] && [ "$y" -le 799 ] || continue
                case "$action" in
                    M) xdotool mousemove "$x" "$y" >/dev/null 2>&1 ;;
                    D) xdotool mousemove "$x" "$y" >/dev/null 2>&1; xdotool mousedown 1 >/dev/null 2>&1 ;;
                    U) xdotool mousemove "$x" "$y" >/dev/null 2>&1; xdotool mouseup 1 >/dev/null 2>&1 ;;
                esac
            done
        """.trimIndent()
        val input = launcher.runCommand(
            listOf("login", AurvyonProotHost.DISTRO_ALIAS, "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script),
            rows = 24, cols = 80
        ) ?: throw IllegalStateException("AURVYON could not start Linux pointer input.")
        val buffer = ByteArray(512)
        val output = StringBuilder()
        val deadline = System.nanoTime() + 5_000_000_000L
        try {
            while (System.nanoTime() < deadline) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    input.exitCode?.let { throw IllegalStateException("Linux pointer input exited with code $it.") }
                    Thread.sleep(10)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains(marker)) return input
            }
            throw IllegalStateException(output.toString().takeLast(800).ifBlank {
                "Linux pointer input did not become ready."
            })
        } catch (error: Throwable) {
            input.close()
            throw error
        }
    }

}x" -le 1279 ] || continue
                [ "$y" -ge 0 ] && [ "$y" -le 799 ] || continue
                case "$action" in
                    M) xdotool mousemove "${'" "$y" >/dev/null 2>&1 ;;
                    D) xdotool mousemove "$x" "$y" >/dev/null 2>&1; xdotool mousedown 1 >/dev/null 2>&1 ;;
                    U) xdotool mousemove "$x" "$y" >/dev/null 2>&1; xdotool mouseup 1 >/dev/null 2>&1 ;;
                esac
            done
        """.trimIndent()
        val input = launcher.runCommand(
            listOf("login", AurvyonProotHost.DISTRO_ALIAS, "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script),
            rows = 24, cols = 80
        ) ?: throw IllegalStateException("AURVYON could not start Linux pointer input.")
        val buffer = ByteArray(512)
        val output = StringBuilder()
        val deadline = System.nanoTime() + 5_000_000_000L
        try {
            while (System.nanoTime() < deadline) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    input.exitCode?.let { throw IllegalStateException("Linux pointer input exited with code $it.") }
                    Thread.sleep(10)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains(marker)) return input
            }
            throw IllegalStateException(output.toString().takeLast(800).ifBlank {
                "Linux pointer input did not become ready."
            })
        } catch (error: Throwable) {
            input.close()
            throw error
        }
    }

}x" "$y" >/dev/null 2>&1 ;;
                    D) xdotool mousemove "${'" "$y" >/dev/null 2>&1; xdotool mousedown 1 >/dev/null 2>&1 ;;
                    U) xdotool mousemove "$x" "$y" >/dev/null 2>&1; xdotool mouseup 1 >/dev/null 2>&1 ;;
                esac
            done
        """.trimIndent()
        val input = launcher.runCommand(
            listOf("login", AurvyonProotHost.DISTRO_ALIAS, "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script),
            rows = 24, cols = 80
        ) ?: throw IllegalStateException("AURVYON could not start Linux pointer input.")
        val buffer = ByteArray(512)
        val output = StringBuilder()
        val deadline = System.nanoTime() + 5_000_000_000L
        try {
            while (System.nanoTime() < deadline) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    input.exitCode?.let { throw IllegalStateException("Linux pointer input exited with code $it.") }
                    Thread.sleep(10)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains(marker)) return input
            }
            throw IllegalStateException(output.toString().takeLast(800).ifBlank {
                "Linux pointer input did not become ready."
            })
        } catch (error: Throwable) {
            input.close()
            throw error
        }
    }

}x" "$y" >/dev/null 2>&1; xdotool mousedown 1 >/dev/null 2>&1 ;;
                    U) xdotool mousemove "${'" "$y" >/dev/null 2>&1; xdotool mouseup 1 >/dev/null 2>&1 ;;
                esac
            done
        """.trimIndent()
        val input = launcher.runCommand(
            listOf("login", AurvyonProotHost.DISTRO_ALIAS, "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script),
            rows = 24, cols = 80
        ) ?: throw IllegalStateException("AURVYON could not start Linux pointer input.")
        val buffer = ByteArray(512)
        val output = StringBuilder()
        val deadline = System.nanoTime() + 5_000_000_000L
        try {
            while (System.nanoTime() < deadline) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    input.exitCode?.let { throw IllegalStateException("Linux pointer input exited with code $it.") }
                    Thread.sleep(10)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains(marker)) return input
            }
            throw IllegalStateException(output.toString().takeLast(800).ifBlank {
                "Linux pointer input did not become ready."
            })
        } catch (error: Throwable) {
            input.close()
            throw error
        }
    }

}x" "$y" >/dev/null 2>&1; xdotool mouseup 1 >/dev/null 2>&1 ;;
                esac
            done
        """.trimIndent()
        val input = launcher.runCommand(
            listOf("login", AurvyonProotHost.DISTRO_ALIAS, "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script),
            rows = 24, cols = 80
        ) ?: throw IllegalStateException("AURVYON could not start Linux pointer input.")
        val buffer = ByteArray(512)
        val output = StringBuilder()
        val deadline = System.nanoTime() + 5_000_000_000L
        try {
            while (System.nanoTime() < deadline) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    input.exitCode?.let { throw IllegalStateException("Linux pointer input exited with code $it.") }
                    Thread.sleep(10)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains(marker)) return input
            }
            throw IllegalStateException(output.toString().takeLast(800).ifBlank {
                "Linux pointer input did not become ready."
            })
        } catch (error: Throwable) {
            input.close()
            throw error
        }
    }

}y" >/dev/null 2>&1; xdotool mouseup 1 >/dev/null 2>&1 ;;
                esac
            done
        """.trimIndent()
        val input = launcher.runCommand(
            listOf("login", AurvyonProotHost.DISTRO_ALIAS, "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script),
            rows = 24, cols = 80
        ) ?: throw IllegalStateException("AURVYON could not start Linux pointer input.")
        val buffer = ByteArray(512)
        val output = StringBuilder()
        val deadline = System.nanoTime() + 5_000_000_000L
        try {
            while (System.nanoTime() < deadline) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    input.exitCode?.let { throw IllegalStateException("Linux pointer input exited with code $it.") }
                    Thread.sleep(10)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains(marker)) return input
            }
            throw IllegalStateException(output.toString().takeLast(800).ifBlank {
                "Linux pointer input did not become ready."
            })
        } catch (error: Throwable) {
            input.close()
            throw error
        }
    }

}x" -ge 0 ] && [ "${'" -le 1279 ] || continue
                [ "${'" -ge 0 ] && [ "$y" -le 799 ] || continue
                case "$action" in
                    M) xdotool mousemove "$x" "$y" >/dev/null 2>&1 ;;
                    D) xdotool mousemove "$x" "$y" >/dev/null 2>&1; xdotool mousedown 1 >/dev/null 2>&1 ;;
                    U) xdotool mousemove "$x" "$y" >/dev/null 2>&1; xdotool mouseup 1 >/dev/null 2>&1 ;;
                esac
            done
        """.trimIndent()
        val input = launcher.runCommand(
            listOf("login", AurvyonProotHost.DISTRO_ALIAS, "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script),
            rows = 24, cols = 80
        ) ?: throw IllegalStateException("AURVYON could not start Linux pointer input.")
        val buffer = ByteArray(512)
        val output = StringBuilder()
        val deadline = System.nanoTime() + 5_000_000_000L
        try {
            while (System.nanoTime() < deadline) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    input.exitCode?.let { throw IllegalStateException("Linux pointer input exited with code $it.") }
                    Thread.sleep(10)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains(marker)) return input
            }
            throw IllegalStateException(output.toString().takeLast(800).ifBlank {
                "Linux pointer input did not become ready."
            })
        } catch (error: Throwable) {
            input.close()
            throw error
        }
    }

}x" -le 1279 ] || continue
                [ "$y" -ge 0 ] && [ "$y" -le 799 ] || continue
                case "$action" in
                    M) xdotool mousemove "${'" "$y" >/dev/null 2>&1 ;;
                    D) xdotool mousemove "$x" "$y" >/dev/null 2>&1; xdotool mousedown 1 >/dev/null 2>&1 ;;
                    U) xdotool mousemove "$x" "$y" >/dev/null 2>&1; xdotool mouseup 1 >/dev/null 2>&1 ;;
                esac
            done
        """.trimIndent()
        val input = launcher.runCommand(
            listOf("login", AurvyonProotHost.DISTRO_ALIAS, "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script),
            rows = 24, cols = 80
        ) ?: throw IllegalStateException("AURVYON could not start Linux pointer input.")
        val buffer = ByteArray(512)
        val output = StringBuilder()
        val deadline = System.nanoTime() + 5_000_000_000L
        try {
            while (System.nanoTime() < deadline) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    input.exitCode?.let { throw IllegalStateException("Linux pointer input exited with code $it.") }
                    Thread.sleep(10)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains(marker)) return input
            }
            throw IllegalStateException(output.toString().takeLast(800).ifBlank {
                "Linux pointer input did not become ready."
            })
        } catch (error: Throwable) {
            input.close()
            throw error
        }
    }

}x" "$y" >/dev/null 2>&1 ;;
                    D) xdotool mousemove "${'" "$y" >/dev/null 2>&1; xdotool mousedown 1 >/dev/null 2>&1 ;;
                    U) xdotool mousemove "$x" "$y" >/dev/null 2>&1; xdotool mouseup 1 >/dev/null 2>&1 ;;
                esac
            done
        """.trimIndent()
        val input = launcher.runCommand(
            listOf("login", AurvyonProotHost.DISTRO_ALIAS, "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script),
            rows = 24, cols = 80
        ) ?: throw IllegalStateException("AURVYON could not start Linux pointer input.")
        val buffer = ByteArray(512)
        val output = StringBuilder()
        val deadline = System.nanoTime() + 5_000_000_000L
        try {
            while (System.nanoTime() < deadline) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    input.exitCode?.let { throw IllegalStateException("Linux pointer input exited with code $it.") }
                    Thread.sleep(10)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains(marker)) return input
            }
            throw IllegalStateException(output.toString().takeLast(800).ifBlank {
                "Linux pointer input did not become ready."
            })
        } catch (error: Throwable) {
            input.close()
            throw error
        }
    }

}x" "$y" >/dev/null 2>&1; xdotool mousedown 1 >/dev/null 2>&1 ;;
                    U) xdotool mousemove "${'" "$y" >/dev/null 2>&1; xdotool mouseup 1 >/dev/null 2>&1 ;;
                esac
            done
        """.trimIndent()
        val input = launcher.runCommand(
            listOf("login", AurvyonProotHost.DISTRO_ALIAS, "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script),
            rows = 24, cols = 80
        ) ?: throw IllegalStateException("AURVYON could not start Linux pointer input.")
        val buffer = ByteArray(512)
        val output = StringBuilder()
        val deadline = System.nanoTime() + 5_000_000_000L
        try {
            while (System.nanoTime() < deadline) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    input.exitCode?.let { throw IllegalStateException("Linux pointer input exited with code $it.") }
                    Thread.sleep(10)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains(marker)) return input
            }
            throw IllegalStateException(output.toString().takeLast(800).ifBlank {
                "Linux pointer input did not become ready."
            })
        } catch (error: Throwable) {
            input.close()
            throw error
        }
    }

}x" "$y" >/dev/null 2>&1; xdotool mouseup 1 >/dev/null 2>&1 ;;
                esac
            done
        """.trimIndent()
        val input = launcher.runCommand(
            listOf("login", AurvyonProotHost.DISTRO_ALIAS, "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script),
            rows = 24, cols = 80
        ) ?: throw IllegalStateException("AURVYON could not start Linux pointer input.")
        val buffer = ByteArray(512)
        val output = StringBuilder()
        val deadline = System.nanoTime() + 5_000_000_000L
        try {
            while (System.nanoTime() < deadline) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    input.exitCode?.let { throw IllegalStateException("Linux pointer input exited with code $it.") }
                    Thread.sleep(10)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains(marker)) return input
            }
            throw IllegalStateException(output.toString().takeLast(800).ifBlank {
                "Linux pointer input did not become ready."
            })
        } catch (error: Throwable) {
            input.close()
            throw error
        }
    }

}y" -ge 0 ] && [ "${'" -le 799 ] || continue
                case "$action" in
                    M) xdotool mousemove "$x" "$y" >/dev/null 2>&1 ;;
                    D) xdotool mousemove "$x" "$y" >/dev/null 2>&1; xdotool mousedown 1 >/dev/null 2>&1 ;;
                    U) xdotool mousemove "$x" "$y" >/dev/null 2>&1; xdotool mouseup 1 >/dev/null 2>&1 ;;
                esac
            done
        """.trimIndent()
        val input = launcher.runCommand(
            listOf("login", AurvyonProotHost.DISTRO_ALIAS, "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script),
            rows = 24, cols = 80
        ) ?: throw IllegalStateException("AURVYON could not start Linux pointer input.")
        val buffer = ByteArray(512)
        val output = StringBuilder()
        val deadline = System.nanoTime() + 5_000_000_000L
        try {
            while (System.nanoTime() < deadline) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    input.exitCode?.let { throw IllegalStateException("Linux pointer input exited with code $it.") }
                    Thread.sleep(10)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains(marker)) return input
            }
            throw IllegalStateException(output.toString().takeLast(800).ifBlank {
                "Linux pointer input did not become ready."
            })
        } catch (error: Throwable) {
            input.close()
            throw error
        }
    }

}x" -le 1279 ] || continue
                [ "$y" -ge 0 ] && [ "$y" -le 799 ] || continue
                case "$action" in
                    M) xdotool mousemove "${'" "$y" >/dev/null 2>&1 ;;
                    D) xdotool mousemove "$x" "$y" >/dev/null 2>&1; xdotool mousedown 1 >/dev/null 2>&1 ;;
                    U) xdotool mousemove "$x" "$y" >/dev/null 2>&1; xdotool mouseup 1 >/dev/null 2>&1 ;;
                esac
            done
        """.trimIndent()
        val input = launcher.runCommand(
            listOf("login", AurvyonProotHost.DISTRO_ALIAS, "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script),
            rows = 24, cols = 80
        ) ?: throw IllegalStateException("AURVYON could not start Linux pointer input.")
        val buffer = ByteArray(512)
        val output = StringBuilder()
        val deadline = System.nanoTime() + 5_000_000_000L
        try {
            while (System.nanoTime() < deadline) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    input.exitCode?.let { throw IllegalStateException("Linux pointer input exited with code $it.") }
                    Thread.sleep(10)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains(marker)) return input
            }
            throw IllegalStateException(output.toString().takeLast(800).ifBlank {
                "Linux pointer input did not become ready."
            })
        } catch (error: Throwable) {
            input.close()
            throw error
        }
    }

}x" "$y" >/dev/null 2>&1 ;;
                    D) xdotool mousemove "${'" "$y" >/dev/null 2>&1; xdotool mousedown 1 >/dev/null 2>&1 ;;
                    U) xdotool mousemove "$x" "$y" >/dev/null 2>&1; xdotool mouseup 1 >/dev/null 2>&1 ;;
                esac
            done
        """.trimIndent()
        val input = launcher.runCommand(
            listOf("login", AurvyonProotHost.DISTRO_ALIAS, "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script),
            rows = 24, cols = 80
        ) ?: throw IllegalStateException("AURVYON could not start Linux pointer input.")
        val buffer = ByteArray(512)
        val output = StringBuilder()
        val deadline = System.nanoTime() + 5_000_000_000L
        try {
            while (System.nanoTime() < deadline) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    input.exitCode?.let { throw IllegalStateException("Linux pointer input exited with code $it.") }
                    Thread.sleep(10)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains(marker)) return input
            }
            throw IllegalStateException(output.toString().takeLast(800).ifBlank {
                "Linux pointer input did not become ready."
            })
        } catch (error: Throwable) {
            input.close()
            throw error
        }
    }

}x" "$y" >/dev/null 2>&1; xdotool mousedown 1 >/dev/null 2>&1 ;;
                    U) xdotool mousemove "${'" "$y" >/dev/null 2>&1; xdotool mouseup 1 >/dev/null 2>&1 ;;
                esac
            done
        """.trimIndent()
        val input = launcher.runCommand(
            listOf("login", AurvyonProotHost.DISTRO_ALIAS, "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script),
            rows = 24, cols = 80
        ) ?: throw IllegalStateException("AURVYON could not start Linux pointer input.")
        val buffer = ByteArray(512)
        val output = StringBuilder()
        val deadline = System.nanoTime() + 5_000_000_000L
        try {
            while (System.nanoTime() < deadline) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    input.exitCode?.let { throw IllegalStateException("Linux pointer input exited with code $it.") }
                    Thread.sleep(10)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains(marker)) return input
            }
            throw IllegalStateException(output.toString().takeLast(800).ifBlank {
                "Linux pointer input did not become ready."
            })
        } catch (error: Throwable) {
            input.close()
            throw error
        }
    }

}x" "$y" >/dev/null 2>&1; xdotool mouseup 1 >/dev/null 2>&1 ;;
                esac
            done
        """.trimIndent()
        val input = launcher.runCommand(
            listOf("login", AurvyonProotHost.DISTRO_ALIAS, "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script),
            rows = 24, cols = 80
        ) ?: throw IllegalStateException("AURVYON could not start Linux pointer input.")
        val buffer = ByteArray(512)
        val output = StringBuilder()
        val deadline = System.nanoTime() + 5_000_000_000L
        try {
            while (System.nanoTime() < deadline) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    input.exitCode?.let { throw IllegalStateException("Linux pointer input exited with code $it.") }
                    Thread.sleep(10)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains(marker)) return input
            }
            throw IllegalStateException(output.toString().takeLast(800).ifBlank {
                "Linux pointer input did not become ready."
            })
        } catch (error: Throwable) {
            input.close()
            throw error
        }
    }

}y" -le 799 ] || continue
                case "$action" in
                    M) xdotool mousemove "$x" "${'" >/dev/null 2>&1 ;;
                    D) xdotool mousemove "$x" "$y" >/dev/null 2>&1; xdotool mousedown 1 >/dev/null 2>&1 ;;
                    U) xdotool mousemove "$x" "$y" >/dev/null 2>&1; xdotool mouseup 1 >/dev/null 2>&1 ;;
                esac
            done
        """.trimIndent()
        val input = launcher.runCommand(
            listOf("login", AurvyonProotHost.DISTRO_ALIAS, "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script),
            rows = 24, cols = 80
        ) ?: throw IllegalStateException("AURVYON could not start Linux pointer input.")
        val buffer = ByteArray(512)
        val output = StringBuilder()
        val deadline = System.nanoTime() + 5_000_000_000L
        try {
            while (System.nanoTime() < deadline) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    input.exitCode?.let { throw IllegalStateException("Linux pointer input exited with code $it.") }
                    Thread.sleep(10)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains(marker)) return input
            }
            throw IllegalStateException(output.toString().takeLast(800).ifBlank {
                "Linux pointer input did not become ready."
            })
        } catch (error: Throwable) {
            input.close()
            throw error
        }
    }

}x" -le 1279 ] || continue
                [ "$y" -ge 0 ] && [ "$y" -le 799 ] || continue
                case "$action" in
                    M) xdotool mousemove "${'" "$y" >/dev/null 2>&1 ;;
                    D) xdotool mousemove "$x" "$y" >/dev/null 2>&1; xdotool mousedown 1 >/dev/null 2>&1 ;;
                    U) xdotool mousemove "$x" "$y" >/dev/null 2>&1; xdotool mouseup 1 >/dev/null 2>&1 ;;
                esac
            done
        """.trimIndent()
        val input = launcher.runCommand(
            listOf("login", AurvyonProotHost.DISTRO_ALIAS, "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script),
            rows = 24, cols = 80
        ) ?: throw IllegalStateException("AURVYON could not start Linux pointer input.")
        val buffer = ByteArray(512)
        val output = StringBuilder()
        val deadline = System.nanoTime() + 5_000_000_000L
        try {
            while (System.nanoTime() < deadline) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    input.exitCode?.let { throw IllegalStateException("Linux pointer input exited with code $it.") }
                    Thread.sleep(10)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains(marker)) return input
            }
            throw IllegalStateException(output.toString().takeLast(800).ifBlank {
                "Linux pointer input did not become ready."
            })
        } catch (error: Throwable) {
            input.close()
            throw error
        }
    }

}x" "$y" >/dev/null 2>&1 ;;
                    D) xdotool mousemove "${'" "$y" >/dev/null 2>&1; xdotool mousedown 1 >/dev/null 2>&1 ;;
                    U) xdotool mousemove "$x" "$y" >/dev/null 2>&1; xdotool mouseup 1 >/dev/null 2>&1 ;;
                esac
            done
        """.trimIndent()
        val input = launcher.runCommand(
            listOf("login", AurvyonProotHost.DISTRO_ALIAS, "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script),
            rows = 24, cols = 80
        ) ?: throw IllegalStateException("AURVYON could not start Linux pointer input.")
        val buffer = ByteArray(512)
        val output = StringBuilder()
        val deadline = System.nanoTime() + 5_000_000_000L
        try {
            while (System.nanoTime() < deadline) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    input.exitCode?.let { throw IllegalStateException("Linux pointer input exited with code $it.") }
                    Thread.sleep(10)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains(marker)) return input
            }
            throw IllegalStateException(output.toString().takeLast(800).ifBlank {
                "Linux pointer input did not become ready."
            })
        } catch (error: Throwable) {
            input.close()
            throw error
        }
    }

}x" "$y" >/dev/null 2>&1; xdotool mousedown 1 >/dev/null 2>&1 ;;
                    U) xdotool mousemove "${'" "$y" >/dev/null 2>&1; xdotool mouseup 1 >/dev/null 2>&1 ;;
                esac
            done
        """.trimIndent()
        val input = launcher.runCommand(
            listOf("login", AurvyonProotHost.DISTRO_ALIAS, "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script),
            rows = 24, cols = 80
        ) ?: throw IllegalStateException("AURVYON could not start Linux pointer input.")
        val buffer = ByteArray(512)
        val output = StringBuilder()
        val deadline = System.nanoTime() + 5_000_000_000L
        try {
            while (System.nanoTime() < deadline) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    input.exitCode?.let { throw IllegalStateException("Linux pointer input exited with code $it.") }
                    Thread.sleep(10)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains(marker)) return input
            }
            throw IllegalStateException(output.toString().takeLast(800).ifBlank {
                "Linux pointer input did not become ready."
            })
        } catch (error: Throwable) {
            input.close()
            throw error
        }
    }

}x" "$y" >/dev/null 2>&1; xdotool mouseup 1 >/dev/null 2>&1 ;;
                esac
            done
        """.trimIndent()
        val input = launcher.runCommand(
            listOf("login", AurvyonProotHost.DISTRO_ALIAS, "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script),
            rows = 24, cols = 80
        ) ?: throw IllegalStateException("AURVYON could not start Linux pointer input.")
        val buffer = ByteArray(512)
        val output = StringBuilder()
        val deadline = System.nanoTime() + 5_000_000_000L
        try {
            while (System.nanoTime() < deadline) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    input.exitCode?.let { throw IllegalStateException("Linux pointer input exited with code $it.") }
                    Thread.sleep(10)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains(marker)) return input
            }
            throw IllegalStateException(output.toString().takeLast(800).ifBlank {
                "Linux pointer input did not become ready."
            })
        } catch (error: Throwable) {
            input.close()
            throw error
        }
    }

}y" >/dev/null 2>&1 ;;
                    D) xdotool mousemove "$x" "${'" >/dev/null 2>&1; xdotool mousedown 1 >/dev/null 2>&1 ;;
                    U) xdotool mousemove "$x" "$y" >/dev/null 2>&1; xdotool mouseup 1 >/dev/null 2>&1 ;;
                esac
            done
        """.trimIndent()
        val input = launcher.runCommand(
            listOf("login", AurvyonProotHost.DISTRO_ALIAS, "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script),
            rows = 24, cols = 80
        ) ?: throw IllegalStateException("AURVYON could not start Linux pointer input.")
        val buffer = ByteArray(512)
        val output = StringBuilder()
        val deadline = System.nanoTime() + 5_000_000_000L
        try {
            while (System.nanoTime() < deadline) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    input.exitCode?.let { throw IllegalStateException("Linux pointer input exited with code $it.") }
                    Thread.sleep(10)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains(marker)) return input
            }
            throw IllegalStateException(output.toString().takeLast(800).ifBlank {
                "Linux pointer input did not become ready."
            })
        } catch (error: Throwable) {
            input.close()
            throw error
        }
    }

}x" -le 1279 ] || continue
                [ "$y" -ge 0 ] && [ "$y" -le 799 ] || continue
                case "$action" in
                    M) xdotool mousemove "${'" "$y" >/dev/null 2>&1 ;;
                    D) xdotool mousemove "$x" "$y" >/dev/null 2>&1; xdotool mousedown 1 >/dev/null 2>&1 ;;
                    U) xdotool mousemove "$x" "$y" >/dev/null 2>&1; xdotool mouseup 1 >/dev/null 2>&1 ;;
                esac
            done
        """.trimIndent()
        val input = launcher.runCommand(
            listOf("login", AurvyonProotHost.DISTRO_ALIAS, "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script),
            rows = 24, cols = 80
        ) ?: throw IllegalStateException("AURVYON could not start Linux pointer input.")
        val buffer = ByteArray(512)
        val output = StringBuilder()
        val deadline = System.nanoTime() + 5_000_000_000L
        try {
            while (System.nanoTime() < deadline) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    input.exitCode?.let { throw IllegalStateException("Linux pointer input exited with code $it.") }
                    Thread.sleep(10)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains(marker)) return input
            }
            throw IllegalStateException(output.toString().takeLast(800).ifBlank {
                "Linux pointer input did not become ready."
            })
        } catch (error: Throwable) {
            input.close()
            throw error
        }
    }

}x" "$y" >/dev/null 2>&1 ;;
                    D) xdotool mousemove "${'" "$y" >/dev/null 2>&1; xdotool mousedown 1 >/dev/null 2>&1 ;;
                    U) xdotool mousemove "$x" "$y" >/dev/null 2>&1; xdotool mouseup 1 >/dev/null 2>&1 ;;
                esac
            done
        """.trimIndent()
        val input = launcher.runCommand(
            listOf("login", AurvyonProotHost.DISTRO_ALIAS, "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script),
            rows = 24, cols = 80
        ) ?: throw IllegalStateException("AURVYON could not start Linux pointer input.")
        val buffer = ByteArray(512)
        val output = StringBuilder()
        val deadline = System.nanoTime() + 5_000_000_000L
        try {
            while (System.nanoTime() < deadline) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    input.exitCode?.let { throw IllegalStateException("Linux pointer input exited with code $it.") }
                    Thread.sleep(10)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains(marker)) return input
            }
            throw IllegalStateException(output.toString().takeLast(800).ifBlank {
                "Linux pointer input did not become ready."
            })
        } catch (error: Throwable) {
            input.close()
            throw error
        }
    }

}x" "$y" >/dev/null 2>&1; xdotool mousedown 1 >/dev/null 2>&1 ;;
                    U) xdotool mousemove "${'" "$y" >/dev/null 2>&1; xdotool mouseup 1 >/dev/null 2>&1 ;;
                esac
            done
        """.trimIndent()
        val input = launcher.runCommand(
            listOf("login", AurvyonProotHost.DISTRO_ALIAS, "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script),
            rows = 24, cols = 80
        ) ?: throw IllegalStateException("AURVYON could not start Linux pointer input.")
        val buffer = ByteArray(512)
        val output = StringBuilder()
        val deadline = System.nanoTime() + 5_000_000_000L
        try {
            while (System.nanoTime() < deadline) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    input.exitCode?.let { throw IllegalStateException("Linux pointer input exited with code $it.") }
                    Thread.sleep(10)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains(marker)) return input
            }
            throw IllegalStateException(output.toString().takeLast(800).ifBlank {
                "Linux pointer input did not become ready."
            })
        } catch (error: Throwable) {
            input.close()
            throw error
        }
    }

}x" "$y" >/dev/null 2>&1; xdotool mouseup 1 >/dev/null 2>&1 ;;
                esac
            done
        """.trimIndent()
        val input = launcher.runCommand(
            listOf("login", AurvyonProotHost.DISTRO_ALIAS, "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script),
            rows = 24, cols = 80
        ) ?: throw IllegalStateException("AURVYON could not start Linux pointer input.")
        val buffer = ByteArray(512)
        val output = StringBuilder()
        val deadline = System.nanoTime() + 5_000_000_000L
        try {
            while (System.nanoTime() < deadline) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    input.exitCode?.let { throw IllegalStateException("Linux pointer input exited with code $it.") }
                    Thread.sleep(10)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains(marker)) return input
            }
            throw IllegalStateException(output.toString().takeLast(800).ifBlank {
                "Linux pointer input did not become ready."
            })
        } catch (error: Throwable) {
            input.close()
            throw error
        }
    }

}y" >/dev/null 2>&1; xdotool mousedown 1 >/dev/null 2>&1 ;;
                    U) xdotool mousemove "$x" "${'" >/dev/null 2>&1; xdotool mouseup 1 >/dev/null 2>&1 ;;
                esac
            done
        """.trimIndent()
        val input = launcher.runCommand(
            listOf("login", AurvyonProotHost.DISTRO_ALIAS, "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script),
            rows = 24, cols = 80
        ) ?: throw IllegalStateException("AURVYON could not start Linux pointer input.")
        val buffer = ByteArray(512)
        val output = StringBuilder()
        val deadline = System.nanoTime() + 5_000_000_000L
        try {
            while (System.nanoTime() < deadline) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    input.exitCode?.let { throw IllegalStateException("Linux pointer input exited with code $it.") }
                    Thread.sleep(10)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains(marker)) return input
            }
            throw IllegalStateException(output.toString().takeLast(800).ifBlank {
                "Linux pointer input did not become ready."
            })
        } catch (error: Throwable) {
            input.close()
            throw error
        }
    }

}x" -le 1279 ] || continue
                [ "$y" -ge 0 ] && [ "$y" -le 799 ] || continue
                case "$action" in
                    M) xdotool mousemove "${'" "$y" >/dev/null 2>&1 ;;
                    D) xdotool mousemove "$x" "$y" >/dev/null 2>&1; xdotool mousedown 1 >/dev/null 2>&1 ;;
                    U) xdotool mousemove "$x" "$y" >/dev/null 2>&1; xdotool mouseup 1 >/dev/null 2>&1 ;;
                esac
            done
        """.trimIndent()
        val input = launcher.runCommand(
            listOf("login", AurvyonProotHost.DISTRO_ALIAS, "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script),
            rows = 24, cols = 80
        ) ?: throw IllegalStateException("AURVYON could not start Linux pointer input.")
        val buffer = ByteArray(512)
        val output = StringBuilder()
        val deadline = System.nanoTime() + 5_000_000_000L
        try {
            while (System.nanoTime() < deadline) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    input.exitCode?.let { throw IllegalStateException("Linux pointer input exited with code $it.") }
                    Thread.sleep(10)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains(marker)) return input
            }
            throw IllegalStateException(output.toString().takeLast(800).ifBlank {
                "Linux pointer input did not become ready."
            })
        } catch (error: Throwable) {
            input.close()
            throw error
        }
    }

}x" "$y" >/dev/null 2>&1 ;;
                    D) xdotool mousemove "${'" "$y" >/dev/null 2>&1; xdotool mousedown 1 >/dev/null 2>&1 ;;
                    U) xdotool mousemove "$x" "$y" >/dev/null 2>&1; xdotool mouseup 1 >/dev/null 2>&1 ;;
                esac
            done
        """.trimIndent()
        val input = launcher.runCommand(
            listOf("login", AurvyonProotHost.DISTRO_ALIAS, "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script),
            rows = 24, cols = 80
        ) ?: throw IllegalStateException("AURVYON could not start Linux pointer input.")
        val buffer = ByteArray(512)
        val output = StringBuilder()
        val deadline = System.nanoTime() + 5_000_000_000L
        try {
            while (System.nanoTime() < deadline) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    input.exitCode?.let { throw IllegalStateException("Linux pointer input exited with code $it.") }
                    Thread.sleep(10)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains(marker)) return input
            }
            throw IllegalStateException(output.toString().takeLast(800).ifBlank {
                "Linux pointer input did not become ready."
            })
        } catch (error: Throwable) {
            input.close()
            throw error
        }
    }

}x" "$y" >/dev/null 2>&1; xdotool mousedown 1 >/dev/null 2>&1 ;;
                    U) xdotool mousemove "${'" "$y" >/dev/null 2>&1; xdotool mouseup 1 >/dev/null 2>&1 ;;
                esac
            done
        """.trimIndent()
        val input = launcher.runCommand(
            listOf("login", AurvyonProotHost.DISTRO_ALIAS, "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script),
            rows = 24, cols = 80
        ) ?: throw IllegalStateException("AURVYON could not start Linux pointer input.")
        val buffer = ByteArray(512)
        val output = StringBuilder()
        val deadline = System.nanoTime() + 5_000_000_000L
        try {
            while (System.nanoTime() < deadline) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    input.exitCode?.let { throw IllegalStateException("Linux pointer input exited with code $it.") }
                    Thread.sleep(10)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains(marker)) return input
            }
            throw IllegalStateException(output.toString().takeLast(800).ifBlank {
                "Linux pointer input did not become ready."
            })
        } catch (error: Throwable) {
            input.close()
            throw error
        }
    }

}x" "$y" >/dev/null 2>&1; xdotool mouseup 1 >/dev/null 2>&1 ;;
                esac
            done
        """.trimIndent()
        val input = launcher.runCommand(
            listOf("login", AurvyonProotHost.DISTRO_ALIAS, "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script),
            rows = 24, cols = 80
        ) ?: throw IllegalStateException("AURVYON could not start Linux pointer input.")
        val buffer = ByteArray(512)
        val output = StringBuilder()
        val deadline = System.nanoTime() + 5_000_000_000L
        try {
            while (System.nanoTime() < deadline) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    input.exitCode?.let { throw IllegalStateException("Linux pointer input exited with code $it.") }
                    Thread.sleep(10)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains(marker)) return input
            }
            throw IllegalStateException(output.toString().takeLast(800).ifBlank {
                "Linux pointer input did not become ready."
            })
        } catch (error: Throwable) {
            input.close()
            throw error
        }
    }

}y" >/dev/null 2>&1; xdotool mouseup 1 >/dev/null 2>&1 ;;
                esac
            done
        """.trimIndent()
        val input = launcher.runCommand(
            listOf("login", AurvyonProotHost.DISTRO_ALIAS, "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script),
            rows = 24, cols = 80
        ) ?: throw IllegalStateException("AURVYON could not start Linux pointer input.")
        val buffer = ByteArray(512)
        val output = StringBuilder()
        val deadline = System.nanoTime() + 5_000_000_000L
        try {
            while (System.nanoTime() < deadline) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    input.exitCode?.let { throw IllegalStateException("Linux pointer input exited with code $it.") }
                    Thread.sleep(10)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains(marker)) return input
            }
            throw IllegalStateException(output.toString().takeLast(800).ifBlank {
                "Linux pointer input did not become ready."
            })
        } catch (error: Throwable) {
            input.close()
            throw error
        }
    }

}x" -le 1279 ] || continue
                [ "${'" -ge 0 ] && [ "$y" -le 799 ] || continue
                case "$action" in
                    M) xdotool mousemove "${'" "$y" >/dev/null 2>&1 ;;
                    D) xdotool mousemove "$x" "$y" >/dev/null 2>&1; xdotool mousedown 1 >/dev/null 2>&1 ;;
                    U) xdotool mousemove "$x" "$y" >/dev/null 2>&1; xdotool mouseup 1 >/dev/null 2>&1 ;;
                esac
            done
        """.trimIndent()
        val input = launcher.runCommand(
            listOf("login", AurvyonProotHost.DISTRO_ALIAS, "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script),
            rows = 24, cols = 80
        ) ?: throw IllegalStateException("AURVYON could not start Linux pointer input.")
        val buffer = ByteArray(512)
        val output = StringBuilder()
        val deadline = System.nanoTime() + 5_000_000_000L
        try {
            while (System.nanoTime() < deadline) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    input.exitCode?.let { throw IllegalStateException("Linux pointer input exited with code $it.") }
                    Thread.sleep(10)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains(marker)) return input
            }
            throw IllegalStateException(output.toString().takeLast(800).ifBlank {
                "Linux pointer input did not become ready."
            })
        } catch (error: Throwable) {
            input.close()
            throw error
        }
    }

}x" "$y" >/dev/null 2>&1 ;;
                    D) xdotool mousemove "${'" "$y" >/dev/null 2>&1; xdotool mousedown 1 >/dev/null 2>&1 ;;
                    U) xdotool mousemove "$x" "$y" >/dev/null 2>&1; xdotool mouseup 1 >/dev/null 2>&1 ;;
                esac
            done
        """.trimIndent()
        val input = launcher.runCommand(
            listOf("login", AurvyonProotHost.DISTRO_ALIAS, "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script),
            rows = 24, cols = 80
        ) ?: throw IllegalStateException("AURVYON could not start Linux pointer input.")
        val buffer = ByteArray(512)
        val output = StringBuilder()
        val deadline = System.nanoTime() + 5_000_000_000L
        try {
            while (System.nanoTime() < deadline) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    input.exitCode?.let { throw IllegalStateException("Linux pointer input exited with code $it.") }
                    Thread.sleep(10)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains(marker)) return input
            }
            throw IllegalStateException(output.toString().takeLast(800).ifBlank {
                "Linux pointer input did not become ready."
            })
        } catch (error: Throwable) {
            input.close()
            throw error
        }
    }

}x" "$y" >/dev/null 2>&1; xdotool mousedown 1 >/dev/null 2>&1 ;;
                    U) xdotool mousemove "${'" "$y" >/dev/null 2>&1; xdotool mouseup 1 >/dev/null 2>&1 ;;
                esac
            done
        """.trimIndent()
        val input = launcher.runCommand(
            listOf("login", AurvyonProotHost.DISTRO_ALIAS, "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script),
            rows = 24, cols = 80
        ) ?: throw IllegalStateException("AURVYON could not start Linux pointer input.")
        val buffer = ByteArray(512)
        val output = StringBuilder()
        val deadline = System.nanoTime() + 5_000_000_000L
        try {
            while (System.nanoTime() < deadline) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    input.exitCode?.let { throw IllegalStateException("Linux pointer input exited with code $it.") }
                    Thread.sleep(10)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains(marker)) return input
            }
            throw IllegalStateException(output.toString().takeLast(800).ifBlank {
                "Linux pointer input did not become ready."
            })
        } catch (error: Throwable) {
            input.close()
            throw error
        }
    }

}x" "$y" >/dev/null 2>&1; xdotool mouseup 1 >/dev/null 2>&1 ;;
                esac
            done
        """.trimIndent()
        val input = launcher.runCommand(
            listOf("login", AurvyonProotHost.DISTRO_ALIAS, "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script),
            rows = 24, cols = 80
        ) ?: throw IllegalStateException("AURVYON could not start Linux pointer input.")
        val buffer = ByteArray(512)
        val output = StringBuilder()
        val deadline = System.nanoTime() + 5_000_000_000L
        try {
            while (System.nanoTime() < deadline) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    input.exitCode?.let { throw IllegalStateException("Linux pointer input exited with code $it.") }
                    Thread.sleep(10)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains(marker)) return input
            }
            throw IllegalStateException(output.toString().takeLast(800).ifBlank {
                "Linux pointer input did not become ready."
            })
        } catch (error: Throwable) {
            input.close()
            throw error
        }
    }

}y" -ge 0 ] && [ "${'" -le 799 ] || continue
                case "$action" in
                    M) xdotool mousemove "${'" "$y" >/dev/null 2>&1 ;;
                    D) xdotool mousemove "$x" "$y" >/dev/null 2>&1; xdotool mousedown 1 >/dev/null 2>&1 ;;
                    U) xdotool mousemove "$x" "$y" >/dev/null 2>&1; xdotool mouseup 1 >/dev/null 2>&1 ;;
                esac
            done
        """.trimIndent()
        val input = launcher.runCommand(
            listOf("login", AurvyonProotHost.DISTRO_ALIAS, "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script),
            rows = 24, cols = 80
        ) ?: throw IllegalStateException("AURVYON could not start Linux pointer input.")
        val buffer = ByteArray(512)
        val output = StringBuilder()
        val deadline = System.nanoTime() + 5_000_000_000L
        try {
            while (System.nanoTime() < deadline) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    input.exitCode?.let { throw IllegalStateException("Linux pointer input exited with code $it.") }
                    Thread.sleep(10)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains(marker)) return input
            }
            throw IllegalStateException(output.toString().takeLast(800).ifBlank {
                "Linux pointer input did not become ready."
            })
        } catch (error: Throwable) {
            input.close()
            throw error
        }
    }

}x" "$y" >/dev/null 2>&1 ;;
                    D) xdotool mousemove "${'" "$y" >/dev/null 2>&1; xdotool mousedown 1 >/dev/null 2>&1 ;;
                    U) xdotool mousemove "$x" "$y" >/dev/null 2>&1; xdotool mouseup 1 >/dev/null 2>&1 ;;
                esac
            done
        """.trimIndent()
        val input = launcher.runCommand(
            listOf("login", AurvyonProotHost.DISTRO_ALIAS, "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script),
            rows = 24, cols = 80
        ) ?: throw IllegalStateException("AURVYON could not start Linux pointer input.")
        val buffer = ByteArray(512)
        val output = StringBuilder()
        val deadline = System.nanoTime() + 5_000_000_000L
        try {
            while (System.nanoTime() < deadline) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    input.exitCode?.let { throw IllegalStateException("Linux pointer input exited with code $it.") }
                    Thread.sleep(10)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains(marker)) return input
            }
            throw IllegalStateException(output.toString().takeLast(800).ifBlank {
                "Linux pointer input did not become ready."
            })
        } catch (error: Throwable) {
            input.close()
            throw error
        }
    }

}x" "$y" >/dev/null 2>&1; xdotool mousedown 1 >/dev/null 2>&1 ;;
                    U) xdotool mousemove "${'" "$y" >/dev/null 2>&1; xdotool mouseup 1 >/dev/null 2>&1 ;;
                esac
            done
        """.trimIndent()
        val input = launcher.runCommand(
            listOf("login", AurvyonProotHost.DISTRO_ALIAS, "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script),
            rows = 24, cols = 80
        ) ?: throw IllegalStateException("AURVYON could not start Linux pointer input.")
        val buffer = ByteArray(512)
        val output = StringBuilder()
        val deadline = System.nanoTime() + 5_000_000_000L
        try {
            while (System.nanoTime() < deadline) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    input.exitCode?.let { throw IllegalStateException("Linux pointer input exited with code $it.") }
                    Thread.sleep(10)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains(marker)) return input
            }
            throw IllegalStateException(output.toString().takeLast(800).ifBlank {
                "Linux pointer input did not become ready."
            })
        } catch (error: Throwable) {
            input.close()
            throw error
        }
    }

}x" "$y" >/dev/null 2>&1; xdotool mouseup 1 >/dev/null 2>&1 ;;
                esac
            done
        """.trimIndent()
        val input = launcher.runCommand(
            listOf("login", AurvyonProotHost.DISTRO_ALIAS, "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script),
            rows = 24, cols = 80
        ) ?: throw IllegalStateException("AURVYON could not start Linux pointer input.")
        val buffer = ByteArray(512)
        val output = StringBuilder()
        val deadline = System.nanoTime() + 5_000_000_000L
        try {
            while (System.nanoTime() < deadline) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    input.exitCode?.let { throw IllegalStateException("Linux pointer input exited with code $it.") }
                    Thread.sleep(10)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains(marker)) return input
            }
            throw IllegalStateException(output.toString().takeLast(800).ifBlank {
                "Linux pointer input did not become ready."
            })
        } catch (error: Throwable) {
            input.close()
            throw error
        }
    }

}y" -le 799 ] || continue
                case "$action" in
                    M) xdotool mousemove "${'" "${'" >/dev/null 2>&1 ;;
                    D) xdotool mousemove "$x" "$y" >/dev/null 2>&1; xdotool mousedown 1 >/dev/null 2>&1 ;;
                    U) xdotool mousemove "$x" "$y" >/dev/null 2>&1; xdotool mouseup 1 >/dev/null 2>&1 ;;
                esac
            done
        """.trimIndent()
        val input = launcher.runCommand(
            listOf("login", AurvyonProotHost.DISTRO_ALIAS, "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script),
            rows = 24, cols = 80
        ) ?: throw IllegalStateException("AURVYON could not start Linux pointer input.")
        val buffer = ByteArray(512)
        val output = StringBuilder()
        val deadline = System.nanoTime() + 5_000_000_000L
        try {
            while (System.nanoTime() < deadline) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    input.exitCode?.let { throw IllegalStateException("Linux pointer input exited with code $it.") }
                    Thread.sleep(10)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains(marker)) return input
            }
            throw IllegalStateException(output.toString().takeLast(800).ifBlank {
                "Linux pointer input did not become ready."
            })
        } catch (error: Throwable) {
            input.close()
            throw error
        }
    }

}x" "$y" >/dev/null 2>&1 ;;
                    D) xdotool mousemove "${'" "$y" >/dev/null 2>&1; xdotool mousedown 1 >/dev/null 2>&1 ;;
                    U) xdotool mousemove "$x" "$y" >/dev/null 2>&1; xdotool mouseup 1 >/dev/null 2>&1 ;;
                esac
            done
        """.trimIndent()
        val input = launcher.runCommand(
            listOf("login", AurvyonProotHost.DISTRO_ALIAS, "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script),
            rows = 24, cols = 80
        ) ?: throw IllegalStateException("AURVYON could not start Linux pointer input.")
        val buffer = ByteArray(512)
        val output = StringBuilder()
        val deadline = System.nanoTime() + 5_000_000_000L
        try {
            while (System.nanoTime() < deadline) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    input.exitCode?.let { throw IllegalStateException("Linux pointer input exited with code $it.") }
                    Thread.sleep(10)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains(marker)) return input
            }
            throw IllegalStateException(output.toString().takeLast(800).ifBlank {
                "Linux pointer input did not become ready."
            })
        } catch (error: Throwable) {
            input.close()
            throw error
        }
    }

}x" "$y" >/dev/null 2>&1; xdotool mousedown 1 >/dev/null 2>&1 ;;
                    U) xdotool mousemove "${'" "$y" >/dev/null 2>&1; xdotool mouseup 1 >/dev/null 2>&1 ;;
                esac
            done
        """.trimIndent()
        val input = launcher.runCommand(
            listOf("login", AurvyonProotHost.DISTRO_ALIAS, "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script),
            rows = 24, cols = 80
        ) ?: throw IllegalStateException("AURVYON could not start Linux pointer input.")
        val buffer = ByteArray(512)
        val output = StringBuilder()
        val deadline = System.nanoTime() + 5_000_000_000L
        try {
            while (System.nanoTime() < deadline) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    input.exitCode?.let { throw IllegalStateException("Linux pointer input exited with code $it.") }
                    Thread.sleep(10)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains(marker)) return input
            }
            throw IllegalStateException(output.toString().takeLast(800).ifBlank {
                "Linux pointer input did not become ready."
            })
        } catch (error: Throwable) {
            input.close()
            throw error
        }
    }

}x" "$y" >/dev/null 2>&1; xdotool mouseup 1 >/dev/null 2>&1 ;;
                esac
            done
        """.trimIndent()
        val input = launcher.runCommand(
            listOf("login", AurvyonProotHost.DISTRO_ALIAS, "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script),
            rows = 24, cols = 80
        ) ?: throw IllegalStateException("AURVYON could not start Linux pointer input.")
        val buffer = ByteArray(512)
        val output = StringBuilder()
        val deadline = System.nanoTime() + 5_000_000_000L
        try {
            while (System.nanoTime() < deadline) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    input.exitCode?.let { throw IllegalStateException("Linux pointer input exited with code $it.") }
                    Thread.sleep(10)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains(marker)) return input
            }
            throw IllegalStateException(output.toString().takeLast(800).ifBlank {
                "Linux pointer input did not become ready."
            })
        } catch (error: Throwable) {
            input.close()
            throw error
        }
    }

}y" >/dev/null 2>&1 ;;
                    D) xdotool mousemove "$x" "${'" >/dev/null 2>&1; xdotool mousedown 1 >/dev/null 2>&1 ;;
                    U) xdotool mousemove "$x" "$y" >/dev/null 2>&1; xdotool mouseup 1 >/dev/null 2>&1 ;;
                esac
            done
        """.trimIndent()
        val input = launcher.runCommand(
            listOf("login", AurvyonProotHost.DISTRO_ALIAS, "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script),
            rows = 24, cols = 80
        ) ?: throw IllegalStateException("AURVYON could not start Linux pointer input.")
        val buffer = ByteArray(512)
        val output = StringBuilder()
        val deadline = System.nanoTime() + 5_000_000_000L
        try {
            while (System.nanoTime() < deadline) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    input.exitCode?.let { throw IllegalStateException("Linux pointer input exited with code $it.") }
                    Thread.sleep(10)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains(marker)) return input
            }
            throw IllegalStateException(output.toString().takeLast(800).ifBlank {
                "Linux pointer input did not become ready."
            })
        } catch (error: Throwable) {
            input.close()
            throw error
        }
    }

}x" "$y" >/dev/null 2>&1 ;;
                    D) xdotool mousemove "${'" "$y" >/dev/null 2>&1; xdotool mousedown 1 >/dev/null 2>&1 ;;
                    U) xdotool mousemove "$x" "$y" >/dev/null 2>&1; xdotool mouseup 1 >/dev/null 2>&1 ;;
                esac
            done
        """.trimIndent()
        val input = launcher.runCommand(
            listOf("login", AurvyonProotHost.DISTRO_ALIAS, "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script),
            rows = 24, cols = 80
        ) ?: throw IllegalStateException("AURVYON could not start Linux pointer input.")
        val buffer = ByteArray(512)
        val output = StringBuilder()
        val deadline = System.nanoTime() + 5_000_000_000L
        try {
            while (System.nanoTime() < deadline) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    input.exitCode?.let { throw IllegalStateException("Linux pointer input exited with code $it.") }
                    Thread.sleep(10)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains(marker)) return input
            }
            throw IllegalStateException(output.toString().takeLast(800).ifBlank {
                "Linux pointer input did not become ready."
            })
        } catch (error: Throwable) {
            input.close()
            throw error
        }
    }

}x" "$y" >/dev/null 2>&1; xdotool mousedown 1 >/dev/null 2>&1 ;;
                    U) xdotool mousemove "${'" "$y" >/dev/null 2>&1; xdotool mouseup 1 >/dev/null 2>&1 ;;
                esac
            done
        """.trimIndent()
        val input = launcher.runCommand(
            listOf("login", AurvyonProotHost.DISTRO_ALIAS, "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script),
            rows = 24, cols = 80
        ) ?: throw IllegalStateException("AURVYON could not start Linux pointer input.")
        val buffer = ByteArray(512)
        val output = StringBuilder()
        val deadline = System.nanoTime() + 5_000_000_000L
        try {
            while (System.nanoTime() < deadline) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    input.exitCode?.let { throw IllegalStateException("Linux pointer input exited with code $it.") }
                    Thread.sleep(10)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains(marker)) return input
            }
            throw IllegalStateException(output.toString().takeLast(800).ifBlank {
                "Linux pointer input did not become ready."
            })
        } catch (error: Throwable) {
            input.close()
            throw error
        }
    }

}x" "$y" >/dev/null 2>&1; xdotool mouseup 1 >/dev/null 2>&1 ;;
                esac
            done
        """.trimIndent()
        val input = launcher.runCommand(
            listOf("login", AurvyonProotHost.DISTRO_ALIAS, "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script),
            rows = 24, cols = 80
        ) ?: throw IllegalStateException("AURVYON could not start Linux pointer input.")
        val buffer = ByteArray(512)
        val output = StringBuilder()
        val deadline = System.nanoTime() + 5_000_000_000L
        try {
            while (System.nanoTime() < deadline) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    input.exitCode?.let { throw IllegalStateException("Linux pointer input exited with code $it.") }
                    Thread.sleep(10)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains(marker)) return input
            }
            throw IllegalStateException(output.toString().takeLast(800).ifBlank {
                "Linux pointer input did not become ready."
            })
        } catch (error: Throwable) {
            input.close()
            throw error
        }
    }

}y" >/dev/null 2>&1; xdotool mousedown 1 >/dev/null 2>&1 ;;
                    U) xdotool mousemove "$x" "${'" >/dev/null 2>&1; xdotool mouseup 1 >/dev/null 2>&1 ;;
                esac
            done
        """.trimIndent()
        val input = launcher.runCommand(
            listOf("login", AurvyonProotHost.DISTRO_ALIAS, "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script),
            rows = 24, cols = 80
        ) ?: throw IllegalStateException("AURVYON could not start Linux pointer input.")
        val buffer = ByteArray(512)
        val output = StringBuilder()
        val deadline = System.nanoTime() + 5_000_000_000L
        try {
            while (System.nanoTime() < deadline) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    input.exitCode?.let { throw IllegalStateException("Linux pointer input exited with code $it.") }
                    Thread.sleep(10)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains(marker)) return input
            }
            throw IllegalStateException(output.toString().takeLast(800).ifBlank {
                "Linux pointer input did not become ready."
            })
        } catch (error: Throwable) {
            input.close()
            throw error
        }
    }

}x" "$y" >/dev/null 2>&1 ;;
                    D) xdotool mousemove "${'" "$y" >/dev/null 2>&1; xdotool mousedown 1 >/dev/null 2>&1 ;;
                    U) xdotool mousemove "$x" "$y" >/dev/null 2>&1; xdotool mouseup 1 >/dev/null 2>&1 ;;
                esac
            done
        """.trimIndent()
        val input = launcher.runCommand(
            listOf("login", AurvyonProotHost.DISTRO_ALIAS, "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script),
            rows = 24, cols = 80
        ) ?: throw IllegalStateException("AURVYON could not start Linux pointer input.")
        val buffer = ByteArray(512)
        val output = StringBuilder()
        val deadline = System.nanoTime() + 5_000_000_000L
        try {
            while (System.nanoTime() < deadline) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    input.exitCode?.let { throw IllegalStateException("Linux pointer input exited with code $it.") }
                    Thread.sleep(10)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains(marker)) return input
            }
            throw IllegalStateException(output.toString().takeLast(800).ifBlank {
                "Linux pointer input did not become ready."
            })
        } catch (error: Throwable) {
            input.close()
            throw error
        }
    }

}x" "$y" >/dev/null 2>&1; xdotool mousedown 1 >/dev/null 2>&1 ;;
                    U) xdotool mousemove "${'" "$y" >/dev/null 2>&1; xdotool mouseup 1 >/dev/null 2>&1 ;;
                esac
            done
        """.trimIndent()
        val input = launcher.runCommand(
            listOf("login", AurvyonProotHost.DISTRO_ALIAS, "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script),
            rows = 24, cols = 80
        ) ?: throw IllegalStateException("AURVYON could not start Linux pointer input.")
        val buffer = ByteArray(512)
        val output = StringBuilder()
        val deadline = System.nanoTime() + 5_000_000_000L
        try {
            while (System.nanoTime() < deadline) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    input.exitCode?.let { throw IllegalStateException("Linux pointer input exited with code $it.") }
                    Thread.sleep(10)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains(marker)) return input
            }
            throw IllegalStateException(output.toString().takeLast(800).ifBlank {
                "Linux pointer input did not become ready."
            })
        } catch (error: Throwable) {
            input.close()
            throw error
        }
    }

}x" "$y" >/dev/null 2>&1; xdotool mouseup 1 >/dev/null 2>&1 ;;
                esac
            done
        """.trimIndent()
        val input = launcher.runCommand(
            listOf("login", AurvyonProotHost.DISTRO_ALIAS, "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script),
            rows = 24, cols = 80
        ) ?: throw IllegalStateException("AURVYON could not start Linux pointer input.")
        val buffer = ByteArray(512)
        val output = StringBuilder()
        val deadline = System.nanoTime() + 5_000_000_000L
        try {
            while (System.nanoTime() < deadline) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    input.exitCode?.let { throw IllegalStateException("Linux pointer input exited with code $it.") }
                    Thread.sleep(10)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains(marker)) return input
            }
            throw IllegalStateException(output.toString().takeLast(800).ifBlank {
                "Linux pointer input did not become ready."
            })
        } catch (error: Throwable) {
            input.close()
            throw error
        }
    }

}y" >/dev/null 2>&1; xdotool mouseup 1 >/dev/null 2>&1 ;;
                esac
            done
        """.trimIndent()
        val input = launcher.runCommand(
            listOf("login", AurvyonProotHost.DISTRO_ALIAS, "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script),
            rows = 24, cols = 80
        ) ?: throw IllegalStateException("AURVYON could not start Linux pointer input.")
        val buffer = ByteArray(512)
        val output = StringBuilder()
        val deadline = System.nanoTime() + 5_000_000_000L
        try {
            while (System.nanoTime() < deadline) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    input.exitCode?.let { throw IllegalStateException("Linux pointer input exited with code $it.") }
                    Thread.sleep(10)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains(marker)) return input
            }
            throw IllegalStateException(output.toString().takeLast(800).ifBlank {
                "Linux pointer input did not become ready."
            })
        } catch (error: Throwable) {
            input.close()
            throw error
        }
    }

}x" "${'" >/dev/null 2>&1 ;;
                    D) xdotool mousemove "${'" "$y" >/dev/null 2>&1; xdotool mousedown 1 >/dev/null 2>&1 ;;
                    U) xdotool mousemove "$x" "$y" >/dev/null 2>&1; xdotool mouseup 1 >/dev/null 2>&1 ;;
                esac
            done
        """.trimIndent()
        val input = launcher.runCommand(
            listOf("login", AurvyonProotHost.DISTRO_ALIAS, "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script),
            rows = 24, cols = 80
        ) ?: throw IllegalStateException("AURVYON could not start Linux pointer input.")
        val buffer = ByteArray(512)
        val output = StringBuilder()
        val deadline = System.nanoTime() + 5_000_000_000L
        try {
            while (System.nanoTime() < deadline) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    input.exitCode?.let { throw IllegalStateException("Linux pointer input exited with code $it.") }
                    Thread.sleep(10)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains(marker)) return input
            }
            throw IllegalStateException(output.toString().takeLast(800).ifBlank {
                "Linux pointer input did not become ready."
            })
        } catch (error: Throwable) {
            input.close()
            throw error
        }
    }

}x" "$y" >/dev/null 2>&1; xdotool mousedown 1 >/dev/null 2>&1 ;;
                    U) xdotool mousemove "${'" "$y" >/dev/null 2>&1; xdotool mouseup 1 >/dev/null 2>&1 ;;
                esac
            done
        """.trimIndent()
        val input = launcher.runCommand(
            listOf("login", AurvyonProotHost.DISTRO_ALIAS, "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script),
            rows = 24, cols = 80
        ) ?: throw IllegalStateException("AURVYON could not start Linux pointer input.")
        val buffer = ByteArray(512)
        val output = StringBuilder()
        val deadline = System.nanoTime() + 5_000_000_000L
        try {
            while (System.nanoTime() < deadline) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    input.exitCode?.let { throw IllegalStateException("Linux pointer input exited with code $it.") }
                    Thread.sleep(10)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains(marker)) return input
            }
            throw IllegalStateException(output.toString().takeLast(800).ifBlank {
                "Linux pointer input did not become ready."
            })
        } catch (error: Throwable) {
            input.close()
            throw error
        }
    }

}x" "$y" >/dev/null 2>&1; xdotool mouseup 1 >/dev/null 2>&1 ;;
                esac
            done
        """.trimIndent()
        val input = launcher.runCommand(
            listOf("login", AurvyonProotHost.DISTRO_ALIAS, "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script),
            rows = 24, cols = 80
        ) ?: throw IllegalStateException("AURVYON could not start Linux pointer input.")
        val buffer = ByteArray(512)
        val output = StringBuilder()
        val deadline = System.nanoTime() + 5_000_000_000L
        try {
            while (System.nanoTime() < deadline) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    input.exitCode?.let { throw IllegalStateException("Linux pointer input exited with code $it.") }
                    Thread.sleep(10)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains(marker)) return input
            }
            throw IllegalStateException(output.toString().takeLast(800).ifBlank {
                "Linux pointer input did not become ready."
            })
        } catch (error: Throwable) {
            input.close()
            throw error
        }
    }

}y" >/dev/null 2>&1 ;;
                    D) xdotool mousemove "${'" "${'" >/dev/null 2>&1; xdotool mousedown 1 >/dev/null 2>&1 ;;
                    U) xdotool mousemove "$x" "$y" >/dev/null 2>&1; xdotool mouseup 1 >/dev/null 2>&1 ;;
                esac
            done
        """.trimIndent()
        val input = launcher.runCommand(
            listOf("login", AurvyonProotHost.DISTRO_ALIAS, "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script),
            rows = 24, cols = 80
        ) ?: throw IllegalStateException("AURVYON could not start Linux pointer input.")
        val buffer = ByteArray(512)
        val output = StringBuilder()
        val deadline = System.nanoTime() + 5_000_000_000L
        try {
            while (System.nanoTime() < deadline) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    input.exitCode?.let { throw IllegalStateException("Linux pointer input exited with code $it.") }
                    Thread.sleep(10)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains(marker)) return input
            }
            throw IllegalStateException(output.toString().takeLast(800).ifBlank {
                "Linux pointer input did not become ready."
            })
        } catch (error: Throwable) {
            input.close()
            throw error
        }
    }

}x" "$y" >/dev/null 2>&1; xdotool mousedown 1 >/dev/null 2>&1 ;;
                    U) xdotool mousemove "${'" "$y" >/dev/null 2>&1; xdotool mouseup 1 >/dev/null 2>&1 ;;
                esac
            done
        """.trimIndent()
        val input = launcher.runCommand(
            listOf("login", AurvyonProotHost.DISTRO_ALIAS, "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script),
            rows = 24, cols = 80
        ) ?: throw IllegalStateException("AURVYON could not start Linux pointer input.")
        val buffer = ByteArray(512)
        val output = StringBuilder()
        val deadline = System.nanoTime() + 5_000_000_000L
        try {
            while (System.nanoTime() < deadline) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    input.exitCode?.let { throw IllegalStateException("Linux pointer input exited with code $it.") }
                    Thread.sleep(10)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains(marker)) return input
            }
            throw IllegalStateException(output.toString().takeLast(800).ifBlank {
                "Linux pointer input did not become ready."
            })
        } catch (error: Throwable) {
            input.close()
            throw error
        }
    }

}x" "$y" >/dev/null 2>&1; xdotool mouseup 1 >/dev/null 2>&1 ;;
                esac
            done
        """.trimIndent()
        val input = launcher.runCommand(
            listOf("login", AurvyonProotHost.DISTRO_ALIAS, "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script),
            rows = 24, cols = 80
        ) ?: throw IllegalStateException("AURVYON could not start Linux pointer input.")
        val buffer = ByteArray(512)
        val output = StringBuilder()
        val deadline = System.nanoTime() + 5_000_000_000L
        try {
            while (System.nanoTime() < deadline) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    input.exitCode?.let { throw IllegalStateException("Linux pointer input exited with code $it.") }
                    Thread.sleep(10)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains(marker)) return input
            }
            throw IllegalStateException(output.toString().takeLast(800).ifBlank {
                "Linux pointer input did not become ready."
            })
        } catch (error: Throwable) {
            input.close()
            throw error
        }
    }

}y" >/dev/null 2>&1; xdotool mousedown 1 >/dev/null 2>&1 ;;
                    U) xdotool mousemove "$x" "${'" >/dev/null 2>&1; xdotool mouseup 1 >/dev/null 2>&1 ;;
                esac
            done
        """.trimIndent()
        val input = launcher.runCommand(
            listOf("login", AurvyonProotHost.DISTRO_ALIAS, "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script),
            rows = 24, cols = 80
        ) ?: throw IllegalStateException("AURVYON could not start Linux pointer input.")
        val buffer = ByteArray(512)
        val output = StringBuilder()
        val deadline = System.nanoTime() + 5_000_000_000L
        try {
            while (System.nanoTime() < deadline) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    input.exitCode?.let { throw IllegalStateException("Linux pointer input exited with code $it.") }
                    Thread.sleep(10)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains(marker)) return input
            }
            throw IllegalStateException(output.toString().takeLast(800).ifBlank {
                "Linux pointer input did not become ready."
            })
        } catch (error: Throwable) {
            input.close()
            throw error
        }
    }

}x" "$y" >/dev/null 2>&1; xdotool mousedown 1 >/dev/null 2>&1 ;;
                    U) xdotool mousemove "${'" "$y" >/dev/null 2>&1; xdotool mouseup 1 >/dev/null 2>&1 ;;
                esac
            done
        """.trimIndent()
        val input = launcher.runCommand(
            listOf("login", AurvyonProotHost.DISTRO_ALIAS, "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script),
            rows = 24, cols = 80
        ) ?: throw IllegalStateException("AURVYON could not start Linux pointer input.")
        val buffer = ByteArray(512)
        val output = StringBuilder()
        val deadline = System.nanoTime() + 5_000_000_000L
        try {
            while (System.nanoTime() < deadline) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    input.exitCode?.let { throw IllegalStateException("Linux pointer input exited with code $it.") }
                    Thread.sleep(10)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains(marker)) return input
            }
            throw IllegalStateException(output.toString().takeLast(800).ifBlank {
                "Linux pointer input did not become ready."
            })
        } catch (error: Throwable) {
            input.close()
            throw error
        }
    }

}x" "$y" >/dev/null 2>&1; xdotool mouseup 1 >/dev/null 2>&1 ;;
                esac
            done
        """.trimIndent()
        val input = launcher.runCommand(
            listOf("login", AurvyonProotHost.DISTRO_ALIAS, "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script),
            rows = 24, cols = 80
        ) ?: throw IllegalStateException("AURVYON could not start Linux pointer input.")
        val buffer = ByteArray(512)
        val output = StringBuilder()
        val deadline = System.nanoTime() + 5_000_000_000L
        try {
            while (System.nanoTime() < deadline) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    input.exitCode?.let { throw IllegalStateException("Linux pointer input exited with code $it.") }
                    Thread.sleep(10)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains(marker)) return input
            }
            throw IllegalStateException(output.toString().takeLast(800).ifBlank {
                "Linux pointer input did not become ready."
            })
        } catch (error: Throwable) {
            input.close()
            throw error
        }
    }

}y" >/dev/null 2>&1; xdotool mouseup 1 >/dev/null 2>&1 ;;
                esac
            done
        """.trimIndent()
        val input = launcher.runCommand(
            listOf("login", AurvyonProotHost.DISTRO_ALIAS, "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script),
            rows = 24, cols = 80
        ) ?: throw IllegalStateException("AURVYON could not start Linux pointer input.")
        val buffer = ByteArray(512)
        val output = StringBuilder()
        val deadline = System.nanoTime() + 5_000_000_000L
        try {
            while (System.nanoTime() < deadline) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    input.exitCode?.let { throw IllegalStateException("Linux pointer input exited with code $it.") }
                    Thread.sleep(10)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains(marker)) return input
            }
            throw IllegalStateException(output.toString().takeLast(800).ifBlank {
                "Linux pointer input did not become ready."
            })
        } catch (error: Throwable) {
            input.close()
            throw error
        }
    }

}x" "${'" >/dev/null 2>&1; xdotool mousedown 1 >/dev/null 2>&1 ;;
                    U) xdotool mousemove "${'" "$y" >/dev/null 2>&1; xdotool mouseup 1 >/dev/null 2>&1 ;;
                esac
            done
        """.trimIndent()
        val input = launcher.runCommand(
            listOf("login", AurvyonProotHost.DISTRO_ALIAS, "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script),
            rows = 24, cols = 80
        ) ?: throw IllegalStateException("AURVYON could not start Linux pointer input.")
        val buffer = ByteArray(512)
        val output = StringBuilder()
        val deadline = System.nanoTime() + 5_000_000_000L
        try {
            while (System.nanoTime() < deadline) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    input.exitCode?.let { throw IllegalStateException("Linux pointer input exited with code $it.") }
                    Thread.sleep(10)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains(marker)) return input
            }
            throw IllegalStateException(output.toString().takeLast(800).ifBlank {
                "Linux pointer input did not become ready."
            })
        } catch (error: Throwable) {
            input.close()
            throw error
        }
    }

}x" "$y" >/dev/null 2>&1; xdotool mouseup 1 >/dev/null 2>&1 ;;
                esac
            done
        """.trimIndent()
        val input = launcher.runCommand(
            listOf("login", AurvyonProotHost.DISTRO_ALIAS, "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script),
            rows = 24, cols = 80
        ) ?: throw IllegalStateException("AURVYON could not start Linux pointer input.")
        val buffer = ByteArray(512)
        val output = StringBuilder()
        val deadline = System.nanoTime() + 5_000_000_000L
        try {
            while (System.nanoTime() < deadline) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    input.exitCode?.let { throw IllegalStateException("Linux pointer input exited with code $it.") }
                    Thread.sleep(10)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains(marker)) return input
            }
            throw IllegalStateException(output.toString().takeLast(800).ifBlank {
                "Linux pointer input did not become ready."
            })
        } catch (error: Throwable) {
            input.close()
            throw error
        }
    }

}y" >/dev/null 2>&1; xdotool mousedown 1 >/dev/null 2>&1 ;;
                    U) xdotool mousemove "${'" "${'" >/dev/null 2>&1; xdotool mouseup 1 >/dev/null 2>&1 ;;
                esac
            done
        """.trimIndent()
        val input = launcher.runCommand(
            listOf("login", AurvyonProotHost.DISTRO_ALIAS, "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script),
            rows = 24, cols = 80
        ) ?: throw IllegalStateException("AURVYON could not start Linux pointer input.")
        val buffer = ByteArray(512)
        val output = StringBuilder()
        val deadline = System.nanoTime() + 5_000_000_000L
        try {
            while (System.nanoTime() < deadline) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    input.exitCode?.let { throw IllegalStateException("Linux pointer input exited with code $it.") }
                    Thread.sleep(10)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains(marker)) return input
            }
            throw IllegalStateException(output.toString().takeLast(800).ifBlank {
                "Linux pointer input did not become ready."
            })
        } catch (error: Throwable) {
            input.close()
            throw error
        }
    }

}x" "$y" >/dev/null 2>&1; xdotool mouseup 1 >/dev/null 2>&1 ;;
                esac
            done
        """.trimIndent()
        val input = launcher.runCommand(
            listOf("login", AurvyonProotHost.DISTRO_ALIAS, "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script),
            rows = 24, cols = 80
        ) ?: throw IllegalStateException("AURVYON could not start Linux pointer input.")
        val buffer = ByteArray(512)
        val output = StringBuilder()
        val deadline = System.nanoTime() + 5_000_000_000L
        try {
            while (System.nanoTime() < deadline) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    input.exitCode?.let { throw IllegalStateException("Linux pointer input exited with code $it.") }
                    Thread.sleep(10)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains(marker)) return input
            }
            throw IllegalStateException(output.toString().takeLast(800).ifBlank {
                "Linux pointer input did not become ready."
            })
        } catch (error: Throwable) {
            input.close()
            throw error
        }
    }

}y" >/dev/null 2>&1; xdotool mouseup 1 >/dev/null 2>&1 ;;
                esac
            done
        """.trimIndent()
        val input = launcher.runCommand(
            listOf("login", AurvyonProotHost.DISTRO_ALIAS, "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script),
            rows = 24, cols = 80
        ) ?: throw IllegalStateException("AURVYON could not start Linux pointer input.")
        val buffer = ByteArray(512)
        val output = StringBuilder()
        val deadline = System.nanoTime() + 5_000_000_000L
        try {
            while (System.nanoTime() < deadline) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    input.exitCode?.let { throw IllegalStateException("Linux pointer input exited with code $it.") }
                    Thread.sleep(10)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains(marker)) return input
            }
            throw IllegalStateException(output.toString().takeLast(800).ifBlank {
                "Linux pointer input did not become ready."
            })
        } catch (error: Throwable) {
            input.close()
            throw error
        }
    }

}x" "${'" >/dev/null 2>&1; xdotool mouseup 1 >/dev/null 2>&1 ;;
                esac
            done
        """.trimIndent()
        val input = launcher.runCommand(
            listOf("login", AurvyonProotHost.DISTRO_ALIAS, "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script),
            rows = 24, cols = 80
        ) ?: throw IllegalStateException("AURVYON could not start Linux pointer input.")
        val buffer = ByteArray(512)
        val output = StringBuilder()
        val deadline = System.nanoTime() + 5_000_000_000L
        try {
            while (System.nanoTime() < deadline) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    input.exitCode?.let { throw IllegalStateException("Linux pointer input exited with code $it.") }
                    Thread.sleep(10)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains(marker)) return input
            }
            throw IllegalStateException(output.toString().takeLast(800).ifBlank {
                "Linux pointer input did not become ready."
            })
        } catch (error: Throwable) {
            input.close()
            throw error
        }
    }

}y" >/dev/null 2>&1; xdotool mouseup 1 >/dev/null 2>&1 ;;
                esac
            done
        """.trimIndent()
        val input = launcher.runCommand(
            listOf("login", AurvyonProotHost.DISTRO_ALIAS, "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script),
            rows = 24, cols = 80
        ) ?: throw IllegalStateException("AURVYON could not start Linux pointer input.")
        val buffer = ByteArray(512)
        val output = StringBuilder()
        val deadline = System.nanoTime() + 5_000_000_000L
        try {
            while (System.nanoTime() < deadline) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    input.exitCode?.let { throw IllegalStateException("Linux pointer input exited with code $it.") }
                    Thread.sleep(10)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains(marker)) return input
            }
            throw IllegalStateException(output.toString().takeLast(800).ifBlank {
                "Linux pointer input did not become ready."
            })
        } catch (error: Throwable) {
            input.close()
            throw error
        }
    }

    fun launchApplication(display: String, executable: String): String {
        require(display == ":100") { "The Linux display session is not valid." }
        require(Regex("^[A-Za-z0-9._+-]{1,96}$").matches(executable)) {
            "Choose a valid Linux application executable name."
        }
        host.prepare()
        require(host.rootfsDirectory.isDirectory) { "Debian 13 is not installed." }
        val marker = "AURVYON_APP_LAUNCH_REQUESTED"
        val home = "/home/$username"
        val script = """
            set -eu
            export DISPLAY=$display
            export XAUTHORITY="$home/.Xauthority"
            export XDG_RUNTIME_DIR="$home/.cache/aurvyon-xdg-runtime"
            mkdir -p "$home/.cache/aurvyon-xdg-runtime"
            chmod 700 "$home/.cache/aurvyon-xdg-runtime"
            if ! command -v '$executable' >/dev/null 2>&1; then
                echo "Application executable '$executable' was not found. Install its Linux package first."
                exit 127
            fi
            nohup '$executable' >/tmp/aurvyon-linux-app.log 2>&1 </dev/null &
            sleep 0.25
            echo $marker
        """.trimIndent()
        val session = launcher.runCommand(
            listOf("login", AurvyonProotHost.DISTRO_ALIAS, "--user", "root",
                "--", "/bin/su", "-l", username, "-c", script),
            rows = 24, cols = 100
        ) ?: throw IllegalStateException("AURVYON could not start the Linux application launcher.")
        val output = StringBuilder()
        val buffer = ByteArray(4096)
        try {
            val deadline = System.nanoTime() + 12_000_000_000L
            while (System.nanoTime() < deadline) {
                val count = session.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    session.exitCode?.let { code ->
                        if (code != 0) throw IllegalStateException(output.toString().takeLast(1800)
                            .ifBlank { "Linux application launch failed with exit code $code." })
                    }
                    Thread.sleep(15)
                    continue
                }
                output.append(String(buffer, 0, count, StandardCharsets.UTF_8))
                if (output.contains(marker)) return "Launch requested: $executable"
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
