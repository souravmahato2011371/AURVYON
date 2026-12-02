package com.aurvyon.os.runtime

import java.io.File
import java.io.IOException
import java.nio.file.Files

/**
 * Filesystem bridge for the future in-process Wayland compositor.
 *
 * The compositor will own the host-side Unix socket. PRoot receives only this
 * private directory through pr-cli's --custom-bind option. This class does not
 * start a compositor or create a Wayland socket by itself.
 */
internal data class DirectWaylandRuntimePaths(
    val hostDirectory: File,
    val guestDirectory: String,
    val waylandDisplay: String = "wayland-0"
) {
    val customBindArgument: String
        get() = "${hostDirectory.absolutePath}:$guestDirectory"

    val guestEnvironment: Map<String, String>
        get() = mapOf(
            "XDG_RUNTIME_DIR" to guestDirectory,
            "WAYLAND_DISPLAY" to waylandDisplay,
            "XDG_SESSION_TYPE" to "wayland"
        )

    // Insert these arguments after login/user options and before the "--" command separator.
    val prootLoginArguments: List<String>
        get() = listOf("--custom-bind", customBindArgument)

    fun addToProotLoginArguments(arguments: List<String>): List<String> {
        val separator = arguments.indexOf("--")
        require(separator >= 0) { "PRoot login arguments must contain the command separator." }
        return arguments.take(separator) + prootLoginArguments + arguments.drop(separator)
    }
}

internal object DirectWaylandRuntime {
    private const val GUEST_RUNTIME_DIRECTORY = "tmp/aurvyon-wayland"

    fun prepare(
        appFilesDirectory: File,
        rootfsDirectory: File,
        username: String
    ): DirectWaylandRuntimePaths {
        val validation = LinuxRuntimeManager.validateUsername(username)
        require(validation.isValid) { validation.message }

        val rootfs = rootfsDirectory.canonicalFile
        require(rootfs.isDirectory) { "Debian root filesystem is unavailable." }

        val guestParent = File(rootfs, "tmp")
        require(!Files.isSymbolicLink(guestParent.toPath()) && guestParent.isDirectory) {
            "Debian /tmp must be a real directory before creating the Wayland runtime mount."
        }

        val guestTarget = File(guestParent, "aurvyon-wayland")
        if (Files.isSymbolicLink(guestTarget.toPath())) {
            throw IOException("Refusing to use a symbolic link as the Wayland mount target.")
        }
        if (!guestTarget.exists() && !guestTarget.mkdirs()) {
            throw IOException("Could not create the Debian Wayland mount target.")
        }
        require(guestTarget.canonicalFile.parentFile == guestParent.canonicalFile) {
            "Wayland mount target escaped Debian /tmp."
        }

        val hostParent = File(appFilesDirectory, "linux/wayland")
        if (Files.isSymbolicLink(hostParent.toPath())) {
            throw IOException("Refusing to use a symbolic link as the private Wayland parent.")
        }
        if (!hostParent.exists() && !hostParent.mkdirs()) {
            throw IOException("Could not create AURVYON's private Wayland parent directory.")
        }
        val hostDirectory = File(hostParent, username)
        if (Files.isSymbolicLink(hostDirectory.toPath())) {
            throw IOException("Refusing to use a symbolic link as the private Wayland directory.")
        }
        if (!hostDirectory.exists() && !hostDirectory.mkdirs()) {
            throw IOException("Could not create AURVYON's private Wayland directory.")
        }
        require(hostDirectory.canonicalFile.parentFile == hostParent.canonicalFile) {
            "Wayland host directory escaped AURVYON app storage."
        }
        require(':' !in hostDirectory.absolutePath) {
            "Wayland host path cannot contain ':' because of PRoot bind syntax."
        }

        hostDirectory.setReadable(false, false)
        hostDirectory.setWritable(false, false)
        hostDirectory.setExecutable(false, false)
        check(hostDirectory.setReadable(true, true)) { "Could not secure Wayland directory read access." }
        check(hostDirectory.setWritable(true, true)) { "Could not secure Wayland directory write access." }
        check(hostDirectory.setExecutable(true, true)) { "Could not secure Wayland directory traversal." }

        return DirectWaylandRuntimePaths(
            hostDirectory = hostDirectory.canonicalFile,
            guestDirectory = "/$GUEST_RUNTIME_DIRECTORY"
        )
    }
}
