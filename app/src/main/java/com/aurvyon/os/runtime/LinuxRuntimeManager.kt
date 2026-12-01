package com.aurvyon.os.runtime

import java.io.File

enum class LinuxInstallStatus { NOT_INSTALLED, INCOMPLETE }

data class LinuxRuntimeSnapshot(
    val status: LinuxInstallStatus,
    val title: String,
    val detail: String,
    val expectedRootfsPath: String
)

object LinuxRuntimeManager {
    fun inspect(appFilesDirectory: File): LinuxRuntimeSnapshot {
        val rootfsDirectory = File(appFilesDirectory, "linux/debian-13-arm64")
        val hasPartialFiles = rootfsDirectory.exists() &&
            (rootfsDirectory.listFiles()?.isNotEmpty() == true)

        return if (hasPartialFiles) {
            LinuxRuntimeSnapshot(
                LinuxInstallStatus.INCOMPLETE,
                "Setup needs verification",
                "Files exist in the Linux staging directory, but this build has no verified installer. They will not be executed.",
                rootfsDirectory.absolutePath
            )
        } else {
            LinuxRuntimeSnapshot(
                LinuxInstallStatus.NOT_INSTALLED,
                "Debian is not installed",
                "The Debian 13 ARM64 installer and PRoot execution backend are not connected in this build.",
                rootfsDirectory.absolutePath
            )
        }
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
}

data class UsernameValidation(val isValid: Boolean, val message: String)
