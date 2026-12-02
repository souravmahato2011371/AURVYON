package com.aurvyon.os.runtime

import android.content.Context
import android.net.Uri
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import id.or.oo.pr.engine.ProotLauncher
import java.io.File
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket
import java.nio.charset.StandardCharsets
import java.security.KeyStore
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

internal data class LinuxDesktopPorts(val vncPort: Int, val webPort: Int)

internal fun chooseLinuxDesktopPorts(): LinuxDesktopPorts {
    ServerSocket(0, 1, InetAddress.getByName("127.0.0.1")).use { vncSocket ->
        ServerSocket(0, 1, InetAddress.getByName("127.0.0.1")).use { webSocket ->
            require(vncSocket.localPort != webSocket.localPort) {
                "Could not allocate distinct local desktop ports."
            }
            return LinuxDesktopPorts(vncSocket.localPort, webSocket.localPort)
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

    /**
     * Prepares the app-private Wayland socket directory and its Debian PRoot bind target.
     * The compositor must be started separately before a guest session uses this path.
     */
    internal fun prepareDirectWaylandRuntimePaths(): DirectWaylandRuntimePaths {
        val validation = LinuxRuntimeManager.validateUsername(username)
        require(validation.isValid) { validation.message }
        host.prepare()
        require(host.rootfsDirectory.isDirectory) { "Debian 13 is not installed." }
        val identity = LinuxRuntimeCoordinator(appContext).verifyNormalUserIdentity(username)
        require(identity.uid != 0) { "Refusing to prepare a desktop session for root." }
        return DirectWaylandRuntime.prepare(appContext.filesDir, host.rootfsDirectory, username)
    }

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
                [ -n "${'$'}vnc_pid" ] && kill "${'$'}vnc_pid" 2>/dev/null || true
                rm -f /tmp/.X100-lock /tmp/.X11-unix/X100
            }
            trap cleanup EXIT INT TERM
            ready=false
            for attempt in $(seq 1 100); do
                if [ -S /tmp/.X11-unix/X100 ]; then
                    ready=true
                    break
                fi
                kill -0 "${'$'}vnc_pid" 2>/dev/null || { cat "${'$'}log_file"; exit 1; }
                sleep 0.1
            done
            [ "${'$'}ready" = true ] || { cat "${'$'}log_file"; exit 1; }
            dbus-run-session -- startxfce4 >> "${'$'}log_file" 2>&1 &
            desktop_pid=${'$'}!
            sleep 1
            kill -0 "${'$'}desktop_pid" 2>/dev/null || { cat "${'$'}log_file"; exit 1; }
            websockify --web=/usr/share/novnc 127.0.0.1:$webPort 127.0.0.1:$vncPort >> "${'$'}log_file" 2>&1 &
            web_pid=${'$'}!
            sleep 0.4
            kill -0 "${'$'}web_pid" 2>/dev/null || { cat "${'$'}log_file"; exit 1; }
            echo "$guiReady"
            if wait -n "${'$'}vnc_pid" "${'$'}desktop_pid" "${'$'}web_pid"; then
                service_status=0
            else
                service_status=${'$'}?
            fi
            echo "AURVYON desktop service exited."
            cat "${'$'}log_file"
            exit "${'$'}service_status"
        """.trimIndent()

        val args = listOf(
            "login", AurvyonProotHost.DISTRO_ALIAS,
            "--user", "root",
            "--", "/bin/su", "-l", username,
            "-c", script
        )
        val session = launcher.runCommand(args, rows = 40, cols = 120)
            ?: throw IllegalStateException("AURVYON could not start the Linux desktop process.")
        val output = StringBuilder()
        val buffer = ByteArray(8192)
        var passwordSent = false

        try {
            val deadline = System.nanoTime() + 90_000_000_000L
            while (System.nanoTime() < deadline) {
                val count = session.read(buffer)
                if (count < 0) {
                    throw IllegalStateException(
                        output.toString().takeLast(3000).ifBlank {
                            "Linux desktop process exited before it became ready."
                        }
                    )
                }
                if (count == 0) {
                    session.exitCode?.let {
                        throw IllegalStateException("Linux desktop exited with code $it.")
                    }
                    continue
                }
                val chunk = String(buffer, 0, count, StandardCharsets.UTF_8)
                output.append(chunk)
                if (output.length > 24000) output.delete(0, output.length - 18000)
                onOutput(chunk)

                if (!passwordSent && output.contains(passwordReady)) {
                    val input = (password + "\n").toByteArray(StandardCharsets.UTF_8)
                    val written = session.write(input)
                    require(written == input.size) {
                        "Could not provide the VNC password to TigerVNC."
                    }
                    passwordSent = true
                }

                if (output.contains(guiReady)) {
                    waitForLocalPort(webPort, 10_000L)
                    val options = "autoconnect=1&reconnect=1&resize=scale&shared=1"
                    val credentials = "password=${Uri.encode(password)}"
                    return LinuxDesktopConnection(
                        session = session,
                        url = "http://localhost:$webPort/vnc.html?$options#$credentials",
                        vncPort = vncPort,
                        webPort = webPort,
                        password = password
                    )
                }
            }
            throw IllegalStateException(
                "Linux desktop startup timed out.\n" + output.toString().takeLast(3000)
            )
        } catch (error: Throwable) {
            session.close()
            throw error
        }
    }

    private fun waitForLocalPort(port: Int, timeoutMs: Long) {
        val deadline = System.nanoTime() + timeoutMs * 1_000_000L
        var lastError: Throwable? = null
        while (System.nanoTime() < deadline) {
            try {
                Socket().use { socket ->
                    socket.connect(InetSocketAddress("127.0.0.1", port), 350)
                }
                return
            } catch (error: Throwable) {
                lastError = error
                Thread.sleep(100)
            }
        }
        throw IllegalStateException(
            "The local noVNC service did not start on port $port.",
            lastError
        )
    }

    private fun loadOrCreateVncPassword(): String {
        val preferences = appContext.getSharedPreferences("aurvyon_linux", Context.MODE_PRIVATE)
        val encrypted = preferences.getString(VNC_PASSWORD_KEY, null)
        if (!encrypted.isNullOrBlank()) {
            runCatching { decryptVncPassword(encrypted) }
                .getOrNull()
                ?.takeIf { it.length == 8 }
                ?.let { return it }
        }

        // Migrate credentials created by earlier AURVYON builds, then remove plaintext.
        val legacy = preferences.getString("vnc_password", null)
            ?.takeIf { it.length == 8 }
        val password = legacy ?: generateVncPassword()
        val saved = preferences.edit()
            .putString(VNC_PASSWORD_KEY, encryptVncPassword(password))
            .remove("vnc_password")
            .commit()
        check(saved) { "Could not securely save the local VNC credential." }
        return password
    }

    private fun generateVncPassword(): String {
        val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789"
        val random = SecureRandom()
        return buildString(8) {
            repeat(8) { append(alphabet[random.nextInt(alphabet.length)]) }
        }
    }

    private fun vncSecretKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEY_STORE).apply { load(null) }
        (keyStore.getEntry(VNC_KEY_ALIAS, null) as? KeyStore.SecretKeyEntry)
            ?.secretKey
            ?.let { return it }

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEY_STORE)
        generator.init(
            KeyGenParameterSpec.Builder(
                VNC_KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .setRandomizedEncryptionRequired(true)
                .build()
        )
        return generator.generateKey()
    }

    private fun encryptVncPassword(password: String): String {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, vncSecretKey())
        val ciphertext = cipher.doFinal(password.toByteArray(StandardCharsets.UTF_8))
        return ENCRYPTED_PREFIX +
            Base64.encodeToString(cipher.iv, Base64.NO_WRAP) + "." +
            Base64.encodeToString(ciphertext, Base64.NO_WRAP)
    }

    private fun decryptVncPassword(value: String): String {
        require(value.startsWith(ENCRYPTED_PREFIX)) { "Unsupported VNC credential format." }
        val parts = value.removePrefix(ENCRYPTED_PREFIX).split('.', limit = 2)
        require(parts.size == 2) { "Stored VNC credential is malformed." }
        val iv = Base64.decode(parts[0], Base64.NO_WRAP)
        val ciphertext = Base64.decode(parts[1], Base64.NO_WRAP)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, vncSecretKey(), GCMParameterSpec(128, iv))
        return String(cipher.doFinal(ciphertext), StandardCharsets.UTF_8)
    }

    companion object {
        private const val ANDROID_KEY_STORE = "AndroidKeyStore"
        private const val VNC_KEY_ALIAS = "com.aurvyon.os.linux.vnc"
        private const val VNC_PASSWORD_KEY = "vnc_password_encrypted"
        private const val ENCRYPTED_PREFIX = "v1:"

        fun isDesktopEnvironmentInstalled(rootfs: File): Boolean {
            val required = listOf(
                "usr/bin/Xtigervnc",
                "usr/bin/tigervncpasswd",
                "usr/bin/startxfce4",
                "usr/bin/xfce4-terminal",
                "usr/bin/websockify",
                "usr/share/novnc/vnc.html",
                "usr/bin/dbus-run-session"
            )
            return required.all { File(rootfs, it).isFile }
        }
    }
}
