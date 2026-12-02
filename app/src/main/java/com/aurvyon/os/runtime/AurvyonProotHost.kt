package com.aurvyon.os.runtime

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import id.or.oo.pr.engine.ProotHost
import java.io.File
import java.io.IOException
import java.nio.file.Files

class AurvyonProotHost(context: Context) : ProotHost {
    private val appContext = context.applicationContext
    override val prefixDir = File(appContext.filesDir, "linux/usr")
    override val homeDir = File(appContext.filesDir, "linux/home")
    override val packageName: String = appContext.packageName
    override val cacheDir = File(appContext.filesDir, "cache")

    override val dnsServers: List<String>
        get() = runCatching {
            val manager = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
            val network = manager.activeNetwork ?: return@runCatching emptyList()
            val capabilities = manager.getNetworkCapabilities(network) ?: return@runCatching emptyList()
            if (!capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)) {
                return@runCatching emptyList()
            }
            manager.getLinkProperties(network)?.dnsServers
                ?.mapNotNull { it.hostAddress }
                ?.distinct()
                .orEmpty()
        }.getOrDefault(emptyList())

    val rootfsDirectory: File
        get() = File(prefixDir, "var/lib/pr/containers/$DISTRO_ALIAS/rootfs")

    fun prepare() {
        val directories = listOf(
            File(prefixDir, "bin"),
            File(prefixDir, "tmp"),
            File(prefixDir, "etc/pr"),
            File(prefixDir, "var/lib/pr/installed-rootfs"),
            File(prefixDir, "var/lib/pr/containers"),
            File(prefixDir, "var/lib/pr/dlcache"),
            homeDir,
            cacheDir,
            File(appContext.filesDir, "cache")
        )
        directories.forEach { directory ->
            if (!directory.mkdirs() && !directory.isDirectory) {
                throw IOException("Cannot create AURVYON Linux directory: ${directory.absolutePath}")
            }
        }

        val nativeDirectory = File(appContext.applicationInfo.nativeLibraryDir)
        val requiredLibraries = listOf(
            "libproot.so",
            "libproot-loader.so",
            "libpr-cli.so",
            "libptyjni.so"
        )
        requiredLibraries.forEach { name ->
            val file = File(nativeDirectory, name)
            if (!file.isFile || file.length() == 0L) {
                throw IOException("The Android PRoot engine is missing $name")
            }
        }

        linkExecutable(File(prefixDir, "bin/proot"), File(nativeDirectory, "libproot.so"))
        linkExecutable(File(prefixDir, "bin/pr-cli"), File(nativeDirectory, "libpr-cli.so"))
    }

    private fun linkExecutable(link: File, target: File) {
        val targetPath = target.canonicalFile.toPath()
        val linkPath = link.toPath()
        if (Files.isSymbolicLink(linkPath)) {
            val existing = runCatching { Files.readSymbolicLink(linkPath) }.getOrNull()
            if (existing == targetPath) return
        }
        Files.deleteIfExists(linkPath)
        Files.createSymbolicLink(linkPath, targetPath)
    }

    companion object {
        const val DISTRO_ALIAS = "aurvyon-debian13"
        const val OCI_REFERENCE = "docker.io/library/debian:trixie-20261123@sha256:5f7804931eafcc35b5b18ed000c1858c88a5773ff78e1316e6bb6d10d0615fa0"
    }
}
