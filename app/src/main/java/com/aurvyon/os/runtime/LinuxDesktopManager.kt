package com.aurvyon.os.runtime

import android.content.Context
import android.net.Uri
import id.or.oo.pr.engine.ProotLauncher
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket
import java.nio.charset.StandardCharsets
import java.security.SecureRandom
import java.io.File

internal data class LinuxDesktopPorts(val vncPort: Int, val webPort: Int)

internal fun chooseLinuxDesktopPorts(): LinuxDesktopPorts {
    ServerSocket(0, 1, InetAddress.getByName("127.0.0.1")).use { vncSocket ->
        ServerSocket(0, 1, InetAddress.getByName("127.0.0.1")).use { webSocket ->
            return LinuxDesktopPorts(vncPort = vncSocket.localPort, webPort = webSocket.localPort)
        }
    }
}
data class LinuxDesktopConnection(
    val session: ProotLauncher.Session,
    val url: String,
    val vncPort: Int,
    val webPort: Int,
    val password: String
) {
    fun close() = session.close()
}

class LinuxDesktopManager(
    context: Context,
    private val username: String
) {
    private val appContext = context.applicationContext
    private val host = AurvyonProotHost(appContext)
    private val launcher = ProotLauncher(host)

    fun start(onOutput: (String) -> Unit): LinuxDesktopConnection {
        val validation = LinuxRuntimeManager.validateUsername(username)
        require(validation.isValid) { validation.message }
        host.prepare()
        require(host.rootfsDirectory.isDirectory) { "Debian 13 is not installed." }
        val identity = LinuxRuntimeCoordinator(appContext).verifyNormalUserIdentity(username)
        require(identity.uid != 0) { "Refusing to start the Linux desktop as root." }
        require(isDesktopEnvironmentInstalled(host.rootfsDirectory)) {
            "Install the Linux graphical desktop packages before opening XFCE."
        }

        val password = loadOrCreateVncPassword()
        val display = 100
        val ports = chooseLinuxDesktopPorts()
        val vncPort = ports.vncPort
        val webPort = ports.webPort
        val passwordReady = "AURVYON_VNC_PASSWORD_READY"
        val guiReady = "AURVYON_GUI_READY"

        val script = """
            set -eu
            export DISPLAY=:$display
            export XDG_RUNTIME_DIR="${'$'}HOME/.cache/aurvyon-xdg-runtime"
            export XDG_CURRENT_DESKTOP=XFCE
            export XDG_SESSION_TYPE=x11
            mkdir -p "${'$'}XDG_RUNTIME_DIR" "${'$'}HOME/.vnc" /tmp/.X11-unix
            chmod 700 "${'$'}XDG_RUNTIME_DIR"
            password_file="${'$'}HOME/.vnc/aurvyon.passwd"
            log_file="${'$'}HOME/.vnc/aurvyon.log"
            rm -f /tmp/.X100-lock /tmp/.X11-unix/X100
            stty -echo
            echo "$passwordReady"
            tigervncpasswd -f > "${'$'}password_file"
            stty echo
            chmod 600 "${'$'}password_file"
            Xtigervnc :$display -rfbport $vncPort -geometry 1280x800 -depth 24 \
                -SecurityTypes VncAuth -PasswordFile "${'$'}password_file" -localhost \
                > "${'$'}log_file" 2>&1 &
            vnc_pid=${'$'}!
            desktop_pid=
            web_pid=
            cleanup() {
                [ -n "${'$'}web_pid" ] && kill "${'$'}web_pid" 2>/dev/null || true
                [ -n "${'$'}desktop_pid" ] && kill "${'$'}desktop_pid" 2>/dev/null || true
                [ -n "${'$'
