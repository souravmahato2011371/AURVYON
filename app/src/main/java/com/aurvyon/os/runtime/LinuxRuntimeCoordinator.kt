package com.aurvyon.os.runtime

import android.content.Context
import id.or.oo.pr.engine.ProotLauncher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.nio.charset.StandardCharsets

data class LinuxCommandResult(
    val exitCode: Int,
    val output: String
) {
    val succeeded: Boolean get() = exitCode == 0
}

class LinuxRuntimeCoordinator(context: Context) {
    private val host = AurvyonProotHost(context)
    private val launcher = ProotLauncher(host)

    suspend fun installDebian13(onOutput: (String) -> Unit): LinuxCommandResult =
        withContext(Dispatchers.IO) {
            host.prepare()
            runCommand(
                listOf(
                    "install",
                    AurvyonProotHost.OCI_REFERENCE,
                    "--override-alias",
                    AurvyonProotHost.DISTRO_ALIAS
                ),
                onOutput
            )
        }

    suspend fun installDesktopEnvironment(onOutput: (String) -> Unit): LinuxCommandResult =
        withContext(Dispatchers.IO) {
            host.prepare()
            require(host.rootfsDirectory.isDirectory) { "Debian 13 is not installed." }
            val script = """
                set -e
                export DEBIAN_FRONTEND=noninteractive
                apt-get update
                apt-get install -y --no-install-recommends \
                    xfce4 \
                    tigervnc-standalone-server \
                    tigervnc-tools \
                    dbus-daemon \
                    dbus-x11 \
                    xfce4-terminal \
                    xfonts-base \
                    novnc \
                    websockify \
                    xdg-utils \
                    x11-xserver-utils
                mkdir -p /usr/share/aurvyon
                echo 'AURVYON_XFCE_VNC_V1' > /usr/share/aurvyon/desktop-environment
                apt-get clean
                rm -rf /var/lib/apt/lists/*
            """.trimIndent()
            runCommand(
                listOf(
                    "login", AurvyonProotHost.DISTRO_ALIAS,
                    "--user", "root",
                    "--", "/bin/bash", "-lc", script
                ),
                onOutput
            )
        }

    suspend fun createNormalUser(
        username: String,
        password: String,
        onOutput: (String) -> Unit
    ): LinuxCommandResult = withContext(Dispatchers.IO) {
        val validation = LinuxRuntimeManager.validateUsername(username)
        require(validation.isValid) { validation.message }
        require(password.length >= 8) { "Use a Linux password with at least 8 characters." }
        require(password.any(Char::isLetter) && password.any(Char::isDigit)) {
            "Use a password containing both letters and numbers."
        }
        require(password.none { it == ':' || it == '\n' || it == '\r' }) {
            "A Linux password cannot contain a colon or a line break."
        }

        host.prepare()
        require(host.rootfsDirectory.isDirectory) { "Debian 13 is not installed." }

        val readyMarker = "AURVYON_PASSWORD_INPUT_READY"
        val savedMarker = "AURVYON_PASSWORD_SAVED"
        val script = """
            set -e
            export DEBIAN_FRONTEND=noninteractive
            if ! command -v useradd >/dev/null 2>&1 || ! command -v chpasswd >/dev/null 2>&1; then
                apt-get update
                apt-get install -y --no-install-recommends passwd util-linux
            fi
            if ! id -u '$username' >/dev/null 2>&1; then
                useradd --create-home --shell /bin/bash --user-group '$username'
            fi
            stty -echo
            printf '\n$readyMarker\n'
            if chpasswd; then
                stty echo
            else
                password_status=$?
                stty echo
                exit "${'
            fi
            passwd -l root >/dev/null 2>&1 || true
            printf '\n$savedMarker\n'
        """.trimIndent()

        val args = listOf(
            "login", AurvyonProotHost.DISTRO_ALIAS,
            "--user", "root",
            "--", "/bin/bash", "-lc", script
        )

        val result = runInteractiveCommand(args, onOutput) { currentOutput, session ->
            if (currentOutput.contains(readyMarker)) {
                val passwordInput = chpasswdInput(username, password)
                val written = session.write(passwordInput)
                if (written != passwordInput.size) {
                    throw IllegalStateException("Could not complete password input to Debian's password utility.")
                }
            }
        }

        if (!result.succeeded || !result.output.contains(savedMarker)) {
            throw IllegalStateException(
                result.output.takeLast(1200).ifBlank { "Linux account creation failed (exit ${result.exitCode})." }
            )
        }

        val verify = runCommand(
            listOf(
                "login", AurvyonProotHost.DISTRO_ALIAS,
                "--user", "root",
                "--", "/bin/su", "-l", username,
                "-c", "id -u; id -un"
            ),
            onOutput
        )

        val values = verify.output
            .lineSequence()
            .map { it.trim().replace("\u001B\\[[;\\d]*m".toRegex(), "") }
            .filter { it.isNotEmpty() }
            .toList()
        val numericUid = values.firstNotNullOfOrNull { it.toIntOrNull() }
        val usernameVerified = values.any { it == username }
        if (!verify.succeeded || numericUid == null || numericUid == 0 || !usernameVerified) {
            throw IllegalStateException(
                "Debian did not prove a non-root login for '$username'. The normal session is disabled."
            )
        }

        LinuxCommandResult(0, result.output + "\nVerified guest identity: $username (UID $numericUid).")
    }

    fun verifyNormalUserIdentity(username: String): LinuxIdentityVerification {
        val validation = LinuxRuntimeManager.validateUsername(username)
        require(validation.isValid) { validation.message }
        host.prepare()
        require(host.rootfsDirectory.isDirectory) { "Debian 13 is not installed." }

        val result = runCommand(
            listOf(
                "login", AurvyonProotHost.DISTRO_ALIAS,
                "--user", "root",
                "--", "/bin/su", "-l", username,
                "-c", "id -u; id -un"
            ),
            onOutput = {}
        )
        if (!result.succeeded) {
            throw IllegalStateException(
                result.output.takeLast(1000).ifBlank { "Could not verify the Linux account." }
            )
        }

        val cleanLines = result.output.lineSequence()
            .map { it.trim().replace("\u001B\\[[;\\d]*m".toRegex(), "") }
            .filter { it.isNotEmpty() }
            .toList()
        val uid = cleanLines.firstNotNullOfOrNull { it.toIntOrNull() }
        val reportedUsername = cleanLines.firstOrNull { it == username }
        if (uid == null || uid == 0 || reportedUsername == null) {
            throw IllegalStateException(
                "The Linux account did not verify as a non-root user. Interactive session is disabled."
            )
        }
        return LinuxIdentityVerification(username = reportedUsername, uid = uid)
    }

    fun startNormalUserSession(username: String): ProotLauncher.Session? {
        val validation = LinuxRuntimeManager.validateUsername(username)
        require(validation.isValid) { validation.message }
        val identity = verifyNormalUserIdentity(username)
        require(identity.uid != 0) { "Refusing to start a root Linux session." }
        host.prepare()
        return launcher.runCommand(
            listOf(
                "login", AurvyonProotHost.DISTRO_ALIAS,
                "--user", "root",
                "--", "/bin/su", "-l", username
            ),
            rows = 32,
            cols = 100
        )
    }

    private fun runCommand(
        args: List<String>,
        onOutput: (String) -> Unit
    ): LinuxCommandResult = runInteractiveCommand(args, onOutput, null)

    private fun runInteractiveCommand(
        args: List<String>,
        onOutput: (String) -> Unit,
        inputWhen: ((String, ProotLauncher.Session) -> Unit)?
    ): LinuxCommandResult {
        val session = launcher.runCommand(args, rows = 40, cols = 110)
            ?: throw IllegalStateException("AURVYON could not start its PRoot process.")
        val output = StringBuilder()
        val buffer = ByteArray(8192)
        var inputSent = false
        var inputFailure: Throwable? = null

        try {
            while (true) {
                val count = session.read(buffer)
                if (count < 0) break
                if (count == 0) continue

                val chunk = String(buffer, 0, count, StandardCharsets.UTF_8)
                output.append(chunk)
                if (output.length > 120_000) {
                    output.delete(0, output.length - 90_000)
                }
                onOutput(chunk)

                if (!inputSent && inputWhen != null && output.contains("AURVYON_PASSWORD_INPUT_READY")) {
                    try {
                        inputWhen(output.toString(), session)
                        inputSent = true
                    } catch (error: Throwable) {
                        inputFailure = error
                        break
                    }
                }
            }
        } finally {
            session.close()
        }

        inputFailure?.let { throw it }

        val deadline = System.nanoTime() + 5_000_000_000L
        while (session.exitCode == null && System.nanoTime() < deadline) {
            Thread.sleep(20)
        }

        return LinuxCommandResult(session.exitCode ?: 124, output.toString())
    }
}

data class LinuxIdentityVerification(
    val username: String,
    val uid: Int
)

internal fun chpasswdInput(username: String, password: String): ByteArray =
    "$username:$password\n\u0004".toByteArray(StandardCharsets.UTF_8)

internal fun linuxTerminalInput(command: String): ByteArray =
    (command + "\n").toByteArray(StandardCharsets.UTF_8)
}password_status"
            fi
            passwd -l root >/dev/null 2>&1 || true
            printf '\n$savedMarker\n'
        """.trimIndent()

        val args = listOf(
            "login", AurvyonProotHost.DISTRO_ALIAS,
            "--user", "root",
            "--", "/bin/bash", "-lc", script
        )

        val result = runInteractiveCommand(args, onOutput) { currentOutput, session ->
            if (currentOutput.contains(readyMarker)) {
                val passwordInput = chpasswdInput(username, password)
                val written = session.write(passwordInput)
                if (written != passwordInput.size) {
                    throw IllegalStateException("Could not complete password input to Debian's password utility.")
                }
            }
        }

        if (!result.succeeded || !result.output.contains(savedMarker)) {
            throw IllegalStateException(
                result.output.takeLast(1200).ifBlank { "Linux account creation failed (exit ${result.exitCode})." }
            )
        }

        val verify = runCommand(
            listOf(
                "login", AurvyonProotHost.DISTRO_ALIAS,
                "--user", "root",
                "--", "/bin/su", "-l", username,
                "-c", "id -u; id -un"
            ),
            onOutput
        )

        val values = verify.output
            .lineSequence()
            .map { it.trim().replace("\u001B\\[[;\\d]*m".toRegex(), "") }
            .filter { it.isNotEmpty() }
            .toList()
        val numericUid = values.firstNotNullOfOrNull { it.toIntOrNull() }
        val usernameVerified = values.any { it == username }
        if (!verify.succeeded || numericUid == null || numericUid == 0 || !usernameVerified) {
            throw IllegalStateException(
                "Debian did not prove a non-root login for '$username'. The normal session is disabled."
            )
        }

        LinuxCommandResult(0, result.output + "\nVerified guest identity: $username (UID $numericUid).")
    }

    fun verifyNormalUserIdentity(username: String): LinuxIdentityVerification {
        val validation = LinuxRuntimeManager.validateUsername(username)
        require(validation.isValid) { validation.message }
        host.prepare()
        require(host.rootfsDirectory.isDirectory) { "Debian 13 is not installed." }

        val result = runCommand(
            listOf(
                "login", AurvyonProotHost.DISTRO_ALIAS,
                "--user", "root",
                "--", "/bin/su", "-l", username,
                "-c", "id -u; id -un"
            ),
            onOutput = {}
        )
        if (!result.succeeded) {
            throw IllegalStateException(
                result.output.takeLast(1000).ifBlank { "Could not verify the Linux account." }
            )
        }

        val cleanLines = result.output.lineSequence()
            .map { it.trim().replace("\u001B\\[[;\\d]*m".toRegex(), "") }
            .filter { it.isNotEmpty() }
            .toList()
        val uid = cleanLines.firstNotNullOfOrNull { it.toIntOrNull() }
        val reportedUsername = cleanLines.firstOrNull { it == username }
        if (uid == null || uid == 0 || reportedUsername == null) {
            throw IllegalStateException(
                "The Linux account did not verify as a non-root user. Interactive session is disabled."
            )
        }
        return LinuxIdentityVerification(username = reportedUsername, uid = uid)
    }

    fun startNormalUserSession(username: String): ProotLauncher.Session? {
        val validation = LinuxRuntimeManager.validateUsername(username)
        require(validation.isValid) { validation.message }
        val identity = verifyNormalUserIdentity(username)
        require(identity.uid != 0) { "Refusing to start a root Linux session." }
        host.prepare()
        return launcher.runCommand(
            listOf(
                "login", AurvyonProotHost.DISTRO_ALIAS,
                "--user", "root",
                "--", "/bin/su", "-l", username
            ),
            rows = 32,
            cols = 100
        )
    }

    private fun runCommand(
        args: List<String>,
        onOutput: (String) -> Unit
    ): LinuxCommandResult = runInteractiveCommand(args, onOutput, null)

    private fun runInteractiveCommand(
        args: List<String>,
        onOutput: (String) -> Unit,
        inputWhen: ((String, ProotLauncher.Session) -> Unit)?
    ): LinuxCommandResult {
        val session = launcher.runCommand(args, rows = 40, cols = 110)
            ?: throw IllegalStateException("AURVYON could not start its PRoot process.")
        val output = StringBuilder()
        val buffer = ByteArray(8192)
        var inputSent = false
        var inputFailure: Throwable? = null

        try {
            while (true) {
                val count = session.read(buffer)
                if (count < 0) break
                if (count == 0) continue

                val chunk = String(buffer, 0, count, StandardCharsets.UTF_8)
                output.append(chunk)
                if (output.length > 120_000) {
                    output.delete(0, output.length - 90_000)
                }
                onOutput(chunk)

                if (!inputSent && inputWhen != null && output.contains("AURVYON_PASSWORD_INPUT_READY")) {
                    try {
                        inputWhen(output.toString(), session)
                        inputSent = true
                    } catch (error: Throwable) {
                        inputFailure = error
                        break
                    }
                }
            }
        } finally {
            session.close()
        }

        inputFailure?.let { throw it }

        val deadline = System.nanoTime() + 5_000_000_000L
        while (session.exitCode == null && System.nanoTime() < deadline) {
            Thread.sleep(20)
        }

        return LinuxCommandResult(session.exitCode ?: 124, output.toString())
    }
}

data class LinuxIdentityVerification(
    val username: String,
    val uid: Int
)

internal fun chpasswdInput(username: String, password: String): ByteArray =
    "$username:$password\n\u0004".toByteArray(StandardCharsets.UTF_8)

internal fun linuxTerminalInput(command: String): ByteArray =
    (command + "\n").toByteArray(StandardCharsets.UTF_8)
