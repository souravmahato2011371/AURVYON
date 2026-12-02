package com.aurvyon.os.runtime

import java.io.File
import java.io.IOException
import java.nio.file.FileVisitResult
import java.nio.file.Files
import java.nio.file.SimpleFileVisitor
import java.nio.file.attribute.BasicFileAttributes

enum class LinuxInstallStatus {
    NOT_INSTALLED,
    ROOTFS_READY,
    READY,
    INCOMPLETE
}

data class LinuxRuntimeSnapshot(
    val status: LinuxInstallStatus,
    val title: String,
    val detail: String,
    val expectedRootfsPath: String,
    val username: String? = null
)

object LinuxRuntimeManager {
    fun inspect(appFilesDirectory: File, username: String? = null): LinuxRuntimeSnapshot {
        val prefix = File(appFilesDirectory, "linux/usr")
        val rootfsDirectory = File(prefix, "var/lib/pr/containers/${AurvyonProotHost.DISTRO_ALIAS}/rootfs")
        val legacyRootfs = File(prefix, "var/lib/pr/installed-rootfs/${AurvyonProotHost.DISTRO_ALIAS}")
        val containerDirectory = File(prefix, "var/lib/pr/containers/${AurvyonProotHost.DISTRO_ALIAS}")
        val rootfs = if (rootfsDirectory.isDirectory) rootfsDirectory else legacyRootfs
        val osRelease = File(rootfs, "etc/os-release")

        if (!rootfs.isDirectory) {
            val partial = pathExistsOrLink(containerDirectory) || pathExistsOrLink(legacyRootfs)
            return LinuxRuntimeSnapshot(
                if (partial) LinuxInstallStatus.INCOMPLETE else LinuxInstallStatus.NOT_INSTALLED,
                if (partial) "Linux setup needs recovery" else "Debian is not installed",
                if (partial) {
                    "A partial Debian installation was found. Reset its incomplete files before retrying."
                } else {
                    "Install the verified Debian 13 ARM64 image through AURVYON."
                },
                rootfsDirectory.absolutePath
            )
        }

        val release = runCatching { osRelease.readText() }.getOrDefault("")
        val isDebian13 = release.contains("ID=debian") &&
            (release.contains("VERSION_ID=\\"13\\"") || release.contains("VERSION_ID=13"))
        if (!isDebian13) {
            return LinuxRuntimeSnapshot(
                LinuxInstallStatus.INCOMPLETE,
                "Root filesystem verification required",
                "The installed root filesystem is not verified as Debian 13. It will not be launched.",
                rootfs.absolutePath
            )
        }

        return if (username.isNullOrBlank()) {
            LinuxRuntimeSnapshot(
                LinuxInstallStatus.ROOTFS_READY,
                "Debian 13 is installed",
                "Create your normal Linux account before starting the desktop or terminal session.",
                rootfs.absolutePath
            )
        } else {
            LinuxRuntimeSnapshot(
                LinuxInstallStatus.READY,
                "Debian 13 is ready",
                "The configured normal-user account is $username. AURVYON still verifies the guest identity when opening sessions.",
                rootfs.absolutePath,
                username
            )
        }
    }

    /**
     * Removes only the AURVYON Debian distribution directory after an explicit
     * user recovery action. Shared PRoot binaries and download caches are kept.
     */
    fun resetIncompleteInstallation(appFilesDirectory: File) {
        val snapshot = inspect(appFilesDirectory)
        require(snapshot.status == LinuxInstallStatus.INCOMPLETE) {
            "There is no incomplete Linux installation to reset."
        }

        val prefix = File(appFilesDirectory, "linux/usr")
        deleteChildSafely(
            File(prefix, "var/lib/pr/containers"),
            AurvyonProotHost.DISTRO_ALIAS
        )
        deleteChildSafely(
            File(prefix, "var/lib/pr/installed-rootfs"),
            AurvyonProotHost.DISTRO_ALIAS
        )

        val afterReset = inspect(appFilesDirectory)
        check(afterReset.status == LinuxInstallStatus.NOT_INSTALLED) {
            "The incomplete Debian files could not be fully reset."
        }
    }

    fun isDesktopInstalled(appFilesDirectory: File): Boolean {
        val prefix = File(appFilesDirectory, "linux/usr")
        val rootfs = File(prefix, "var/lib/pr/containers/${AurvyonProotHost.DISTRO_ALIAS}/rootfs")
        val legacy = File(prefix, "var/lib/pr/installed-rootfs/${AurvyonProotHost.DISTRO_ALIAS}")
        val actualRootfs = if (rootfs.isDirectory) rootfs else legacy
        val marker = File(actualRootfs, "usr/share/aurvyon/desktop-environment")
        return marker.isFile && LinuxDesktopManager.isDesktopEnvironmentInstalled(actualRootfs)
    }

    fun validateUsername(input: String): UsernameValidation {
        val username = input.trim()
        if (username.isEmpty()) return UsernameValidation(false, "Choose a Linux username.")
        if (username.length > 32) return UsernameValidation(false, "Use 32 characters or fewer.")
        if (!Regex("^[a-z_][a-z0-9_-]*$").matches(username)) {
            return UsernameValidation(false, "Use lowercase letters, digits, underscores, or hyphens. Start with a letter or underscore.")
        }
        val reserved = setOf(
            "root", "daemon", "bin", "sys", "sync", "games", "man", "lp",
            "mail", "news", "uucp", "proxy", "www-data", "backup", "list",
            "irc", "_apt", "nobody"
        )
        if (username in reserved) return UsernameValidation(false, "That username is reserved by the Linux system.")
        return UsernameValidation(true, "Username format is valid.")
    }

    private fun pathExistsOrLink(file: File): Boolean =
        file.exists() || Files.isSymbolicLink(file.toPath())

    private fun deleteChildSafely(parent: File, childName: String) {
        require(childName == AurvyonProotHost.DISTRO_ALIAS) {
            "Refusing to reset an unexpected Linux directory."
        }
        val target = File(parent, childName)
        if (!pathExistsOrLink(target)) return

        if (Files.isSymbolicLink(target.toPath())) {
            Files.delete(target.toPath())
            return
        }

        val canonicalParent = parent.canonicalFile
        val canonicalTarget = target.canonicalFile
        if (canonicalTarget.parentFile != canonicalParent) {
            throw IOException("Refusing to delete a Linux path outside AURVYON's runtime directory.")
        }

        Files.walkFileTree(target.toPath(), object : SimpleFileVisitor<java.nio.file.Path>() {
            override fun visitFile(file: java.nio.file.Path, attrs: BasicFileAttributes): FileVisitResult {
                Files.delete(file)
                return FileVisitResult.CONTINUE
            }

            override fun postVisitDirectory(dir: java.nio.file.Path, error: IOException?): FileVisitResult {
                if (error != null) throw error
                Files.delete(dir)
                return FileVisitResult.CONTINUE
            }
        })
    }
}

data class UsernameValidation(val isValid: Boolean, val message: String)
