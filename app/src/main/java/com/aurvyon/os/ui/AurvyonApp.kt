package com.aurvyon.os.ui

import android.app.Activity
import android.app.role.RoleManager
import android.view.WindowManager
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aurvyon.os.data.AndroidAppRepository
import com.aurvyon.os.data.DeviceDiagnostics
import com.aurvyon.os.data.DeviceSnapshot
import com.aurvyon.os.data.LaunchableApp
import com.aurvyon.os.runtime.DirectLinuxDesktopManager
import com.aurvyon.os.runtime.DirectLinuxDesktopConnection
import com.aurvyon.os.runtime.LinuxRuntimeCoordinator
import com.aurvyon.os.runtime.LinuxRuntimeManager
import com.aurvyon.os.runtime.LinuxRuntimeSnapshot
import com.aurvyon.os.runtime.WindowsCompatibilityManager
import com.aurvyon.os.runtime.WindowsCompatibilitySnapshot
import com.aurvyon.os.ui.theme.Carbon
import com.aurvyon.os.ui.theme.Panel
import com.aurvyon.os.ui.theme.Porcelain
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import id.or.oo.pr.engine.ProotLauncher
import java.nio.charset.StandardCharsets
import java.time.LocalTime
import java.time.format.DateTimeFormatter

@Composable
fun AurvyonApp() {
    val context = LocalContext.current
    var isDefaultHome by remember { mutableStateOf(isAurvyonHome(context)) }
    val homeRoleLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        isDefaultHome = isAurvyonHome(context)
    }
    var selectedSection by rememberSaveable { mutableStateOf(DeskSection.LINUX) }
    var launchableApps by remember { mutableStateOf<List<LaunchableApp>>(emptyList()) }
    var loadingApps by remember { mutableStateOf(true) }
    var appLoadError by remember { mutableStateOf<String?>(null) }
    var refreshCounter by remember { mutableIntStateOf(0) }
    val appPreferences = remember { context.getSharedPreferences("aurvyon_preferences", Context.MODE_PRIVATE) }
    var showSystemApps by remember { mutableStateOf(appPreferences.getBoolean("show_system_apps", false)) }
    var compactGrid by remember { mutableStateOf(appPreferences.getBoolean("compact_grid", false)) }
    var keepScreenOn by remember { mutableStateOf(appPreferences.getBoolean("keep_screen_on", false)) }
    var showDeviceDiagnostics by remember { mutableStateOf(appPreferences.getBoolean("show_device_diagnostics", true)) }

    LaunchedEffect(keepScreenOn) {
        val activity = context as? Activity ?: return@LaunchedEffect
        if (keepScreenOn) activity.window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        else activity.window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }

    val deviceSnapshot = remember { DeviceDiagnostics.read(context) }
    var windowsSnapshot by remember { mutableStateOf<WindowsCompatibilitySnapshot?>(null) }
    LaunchedEffect(context) {
        windowsSnapshot = withContext(Dispatchers.Default) {
            WindowsCompatibilityManager.inspect(context)
        }
    }
    val linuxPreferences = remember { context.getSharedPreferences("aurvyon_linux", Context.MODE_PRIVATE) }
    var savedLinuxUsername by remember { mutableStateOf(linuxPreferences.getString("username", null)) }
    var linuxSnapshot by remember { mutableStateOf(LinuxRuntimeManager.inspect(context.filesDir, savedLinuxUsername)) }
    val linuxCoordinator = remember(context) { LinuxRuntimeCoordinator(context) }
    val linuxScope = rememberCoroutineScope()
    val mainHandler = remember { Handler(Looper.getMainLooper()) }
    var linuxActionRunning by remember { mutableStateOf(false) }
    var linuxActionLogs by remember { mutableStateOf("") }
    var linuxActionError by remember { mutableStateOf<String?>(null) }
    var linuxUsername by remember { mutableStateOf(savedLinuxUsername ?: "") }
    var linuxPassword by remember { mutableStateOf("") }
    var linuxPasswordConfirm by remember { mutableStateOf("") }
    var linuxSession by remember { mutableStateOf<ProotLauncher.Session?>(null) }
    var linuxDesktopReady by remember { mutableStateOf(LinuxRuntimeManager.isDesktopInstalled(context.filesDir)) }
    var linuxDesktopConnection by remember { mutableStateOf<DirectLinuxDesktopConnection?>(null) }
    val latestLinuxSession by rememberUpdatedState(linuxSession)
    val latestLinuxDesktopConnection by rememberUpdatedState(linuxDesktopConnection)
    DisposableEffect(Unit) {
        onDispose {
            runCatching { latestLinuxSession?.close() }
            runCatching { latestLinuxDesktopConnection?.close() }
        }
    }
    var linuxTerminalOutput by remember { mutableStateOf("") }
    var linuxTerminalCommand by remember { mutableStateOf("") }
    var linuxPackageResults by remember { mutableStateOf<List<Pair<String, String>>>(emptyList()) }
    var sharedFolderUri by remember {
        mutableStateOf(context.getSharedPreferences("aurvyon_preferences", 0).getString("shared_folder_uri", null))
    }

    fun appendLinuxLog(chunk: String) {
        mainHandler.post {
            linuxActionLogs = (linuxActionLogs + chunk).takeLast(14000)
        }
    }

    fun installDebian() {
        if (linuxActionRunning) return
        linuxScope.launch {
            linuxActionRunning = true
            linuxActionError = null
            linuxActionLogs = ""
            try {
                val result = linuxCoordinator.installDebian13(::appendLinuxLog)
                if (!result.succeeded) {
                    throw IllegalStateException(result.output.takeLast(1200).ifBlank {
                        "Debian installation failed with exit code ${result.exitCode}."
                    })
                }
                linuxActionLogs = "AURVYON_DEBIAN_INSTALL_COMPLETE"
                linuxSnapshot = LinuxRuntimeManager.inspect(context.filesDir, savedLinuxUsername)
            } catch (error: Exception) {
                linuxActionError = error.message ?: "Debian installation failed."
                linuxSnapshot = LinuxRuntimeManager.inspect(context.filesDir, savedLinuxUsername)
            } finally {
                linuxActionRunning = false
            }
        }
    }

    fun createLinuxAccount() {
        val username = linuxUsername.trim()
        val validation = LinuxRuntimeManager.validateUsername(username)
        if (!validation.isValid) {
            linuxActionError = validation.message
            return
        }
        if (linuxPassword != linuxPasswordConfirm) {
            linuxActionError = "The two password entries do not match."
            return
        }
        if (linuxActionRunning) return

        linuxScope.launch {
            linuxActionRunning = true
            linuxActionError = null
            linuxActionLogs = ""
            try {
                val result = linuxCoordinator.createNormalUser(
                    username,
                    linuxPassword,
                    ::appendLinuxLog
                )
                if (!result.succeeded) {
                    throw IllegalStateException(result.output.takeLast(1200).ifBlank {
                        "The Debian account could not be verified."
                    })
                }
                linuxPreferences.edit().putString("username", username).apply()
                savedLinuxUsername = username
                linuxPassword = ""
                linuxPasswordConfirm = ""
                linuxSnapshot = LinuxRuntimeManager.inspect(context.filesDir, username)
                linuxActionLogs = result.output
            } catch (error: Exception) {
                linuxActionError = error.message ?: "Linux account creation failed."
            } finally {
                linuxActionRunning = false
            }
        }
    }



    fun resetIncompleteLinuxInstallation() {
        if (linuxActionRunning) return
        linuxScope.launch {
            linuxActionRunning = true
            linuxActionError = null
            linuxActionLogs = ""
            try {
                withContext(Dispatchers.IO) {
                    LinuxRuntimeManager.resetIncompleteInstallation(context.filesDir)
                }
                linuxPreferences.edit().remove("username").apply()
                savedLinuxUsername = null
                linuxUsername = ""
                linuxPassword = ""
                linuxPasswordConfirm = ""
                linuxSnapshot = LinuxRuntimeManager.inspect(context.filesDir)
                linuxDesktopReady = false
                linuxActionLogs = "Incomplete Debian files were removed. The Android PRoot engine and shared download cache were kept. You can retry the installation."
            } catch (error: Exception) {
                linuxActionError = error.message ?: "Could not reset the incomplete Linux installation."
                linuxSnapshot = LinuxRuntimeManager.inspect(context.filesDir, savedLinuxUsername)
            } finally {
                linuxActionRunning = false
            }
        }
    }

    fun installLinuxDesktop() {
        if (linuxActionRunning) return
        linuxScope.launch {
            linuxActionRunning = true
            linuxActionError = null
            linuxActionLogs = ""
            try {
                val result = linuxCoordinator.installDesktopEnvironment(::appendLinuxLog)
                if (!result.succeeded) {
                    throw IllegalStateException(
                        result.output.takeLast(1400).ifBlank {
                            "XFCE desktop installation failed with exit code ${result.exitCode}."
                        }
                    )
                }
                linuxDesktopReady = LinuxRuntimeManager.isDesktopInstalled(context.filesDir)
                if (!linuxDesktopReady) {
                    throw IllegalStateException("The desktop packages installed but the required direct-display components are missing.")
                }
                linuxActionLogs += "\nAURVYON graphical desktop is ready."
            } catch (error: Exception) {
                linuxActionError = error.message ?: "Could not install the Linux graphical desktop."
                linuxDesktopReady = LinuxRuntimeManager.isDesktopInstalled(context.filesDir)
            } finally {
                linuxActionRunning = false
            }
        }
    }

    fun openLinuxDesktop() {
        val username = savedLinuxUsername ?: return
        if (linuxActionRunning || linuxDesktopConnection != null) return
        linuxScope.launch {
            linuxActionRunning = true
            linuxActionError = null
            linuxActionLogs = ""
            try {
                val connection = withContext(Dispatchers.IO) {
                    DirectLinuxDesktopManager(context, username).start(::appendLinuxLog)
                }
                linuxDesktopConnection = connection
            } catch (error: Exception) {
                linuxActionError = error.message ?: "Could not start the Linux graphical desktop."
            } finally {
                linuxActionRunning = false
            }
        }
    }

    fun sendLinuxPointer(action: String, x: Int, y: Int) {
        val connection = linuxDesktopConnection ?: return
        linuxScope.launch(Dispatchers.IO) {
            synchronized(connection) {
                runCatching { connection.sendPointer(action, x, y) }
                    .onFailure { android.util.Log.w("AurvyonLinuxInput", "Pointer event was not delivered", it) }
            }
        }
    }

    fun sendLinuxKey(key: String) {
        val connection = linuxDesktopConnection ?: return
        linuxScope.launch(Dispatchers.IO) {
            synchronized(connection) {
                runCatching { connection.sendKey(key) }
                    .onFailure { android.util.Log.w("AurvyonLinuxInput", "Keyboard event was not delivered", it) }
            }
        }
    }

    fun sendLinuxText(value: String) {
        val connection = linuxDesktopConnection ?: return
        linuxScope.launch(Dispatchers.IO) {
            synchronized(connection) {
                runCatching { connection.sendText(value) }
                    .onFailure { android.util.Log.w("AurvyonLinuxInput", "Text input was not delivered", it) }
            }
        }
    }

    fun closeLinuxDesktop() {
        val connection = linuxDesktopConnection ?: return
        linuxDesktopConnection = null
        linuxScope.launch(Dispatchers.IO) {
            runCatching { connection.close() }
        }
    }

    LaunchedEffect(linuxDesktopConnection) {
        val connection = linuxDesktopConnection ?: return@LaunchedEffect
        while (linuxDesktopConnection === connection) {
            val result = withContext(Dispatchers.IO) {
                val buffer = ByteArray(4096)
                val count = connection.session.read(buffer)
                count to if (count > 0) String(buffer, 0, count, StandardCharsets.UTF_8) else ""
            }
            if (result.first < 0) break
            if (result.first > 0) {
                appendLinuxLog(result.second)
            } else {
                delay(20)
            }
        }
        if (linuxDesktopConnection === connection) {
            linuxDesktopConnection = null
            appendLinuxLog("\n[Linux graphical desktop session ended]")
        }
    }

    fun searchLinuxPackages(query: String) {
        if (linuxActionRunning) return
        linuxScope.launch {
            linuxActionRunning = true
            linuxActionError = null
            linuxActionLogs = ""
            linuxPackageResults = emptyList()
            try {
                val result = linuxCoordinator.searchPackages(query, ::appendLinuxLog)
                if (!result.succeeded) {
                    throw IllegalStateException(result.output.takeLast(1200).ifBlank {
                        "Debian package search failed with exit code ${result.exitCode}."
                    })
                }
                linuxPackageResults = result.output.lineSequence().mapNotNull { line ->
                    val separator = line.indexOf(" - ")
                    if (separator <= 0) null else {
                        val name = line.substring(0, separator).trim()
                        val description = line.substring(separator + 3).trim()
                        if (Regex("^[a-z0-9][a-z0-9+.-]{0,127}$").matches(name)) name to description else null
                    }
                }.distinctBy { it.first }.take(60).toList()
                if (linuxPackageResults.isEmpty()) {
                    linuxActionLogs = result.output + "\\nNo matching packages were returned. Try a broader search."
                }
            } catch (error: Exception) {
                linuxActionError = error.message ?: "Could not search Debian packages."
            } finally {
                linuxActionRunning = false
            }
        }
    }

    fun installLinuxPackage(packageName: String) {
        if (linuxActionRunning) return
        linuxScope.launch {
            linuxActionRunning = true
            linuxActionError = null
            linuxActionLogs = "Installing $packageName…\\n"
            try {
                val result = linuxCoordinator.installPackage(packageName, ::appendLinuxLog)
                if (!result.succeeded) {
                    throw IllegalStateException(result.output.takeLast(1400).ifBlank {
                        "Package installation failed with exit code ${result.exitCode}."
                    })
                }
                linuxActionLogs += "\\nInstalled $packageName successfully."
            } catch (error: Exception) {
                linuxActionError = error.message ?: "Could not install $packageName."
            } finally {
                linuxActionRunning = false
            }
        }
    }

    fun updateLinuxSystem() {
        if (linuxActionRunning) return
        linuxScope.launch {
            linuxActionRunning = true
            linuxActionError = null
            linuxActionLogs = "Checking Debian repositories and applying available stable updates…\\n"
            try {
                val result = linuxCoordinator.updateSystemPackages(::appendLinuxLog)
                if (!result.succeeded) {
                    throw IllegalStateException(result.output.takeLast(1400).ifBlank {
                        "Debian system update failed with exit code ${result.exitCode}."
                    })
                }
                linuxActionLogs += "\\nDebian package update completed."
            } catch (error: Exception) {
                linuxActionError = error.message ?: "Could not update Debian packages."
            } finally {
                linuxActionRunning = false
            }
        }
    }

    fun launchLinuxPackage(packageName: String) {
        val username = savedLinuxUsername ?: return
        if (linuxActionRunning) return
        val executable = when (packageName) {
            "firefox", "firefox-esr" -> "firefox-esr"
            "vlc" -> "vlc"
            "gimp" -> "gimp"
            "libreoffice", "libreoffice-writer", "libreoffice-calc" -> "libreoffice"
            "thunar" -> "thunar"
            "mousepad" -> "mousepad"
            "xfce4-terminal" -> "xfce4-terminal"
            "evince" -> "evince"
            "ristretto" -> "ristretto"
            else -> packageName
        }
        linuxScope.launch {
            linuxActionRunning = true
            linuxActionError = null
            linuxActionLogs = "Preparing Linux display and launching $packageName…"
            try {
                val activeConnection = linuxDesktopConnection ?: withContext(Dispatchers.IO) {
                    DirectLinuxDesktopManager(context, username).start(::appendLinuxLog)
                }.also { linuxDesktopConnection = it }
                val result = withContext(Dispatchers.IO) {
                    DirectLinuxDesktopManager(context, username)
                        .launchApplication(activeConnection.display, executable)
                }
                linuxActionLogs = result
            } catch (error: Exception) {
                linuxActionError = error.message ?: "Could not launch $packageName."
            } finally {
                linuxActionRunning = false
            }
        }
    }

    fun openLinuxTerminal() {
        val username = savedLinuxUsername ?: return
        if (linuxActionRunning || linuxSession != null) return
        linuxScope.launch {
            linuxActionRunning = true
            linuxActionError = null
            try {
                val session = withContext(Dispatchers.IO) {
                    linuxCoordinator.startNormalUserSession(username)
                } ?: throw IllegalStateException("AURVYON could not start the Linux terminal.")
                linuxTerminalOutput = "AURVYON Linux session: $username\n"
                linuxSession = session
            } catch (error: Exception) {
                linuxActionError = error.message ?: "Could not start the Linux session."
            } finally {
                linuxActionRunning = false
            }
        }
    }

    fun closeLinuxTerminal() {
        linuxSession?.close()
        linuxSession = null
    }

    fun sendLinuxTerminalCommand() {
        val session = linuxSession ?: return
        val command = linuxTerminalCommand
        if (command.isBlank()) return
        linuxTerminalCommand = ""
        linuxScope.launch(Dispatchers.IO) {
            session.write(com.aurvyon.os.runtime.linuxTerminalInput(command))
        }
    }

    LaunchedEffect(linuxSession) {
        val session = linuxSession ?: return@LaunchedEffect
        while (linuxSession === session) {
            val result = withContext(Dispatchers.IO) {
                val buffer = ByteArray(4096)
                val count = session.read(buffer)
                if (count > 0) count to String(buffer, 0, count, StandardCharsets.UTF_8)
                else count to ""
            }
            if (result.first < 0) break
            if (result.first > 0) {
                linuxTerminalOutput = sanitizeTerminalOutput(linuxTerminalOutput + result.second).takeLast(18000)
            } else {
                delay(12)
            }
        }
        if (linuxSession === session) {
            linuxTerminalOutput += "\n[Linux session ended]"
            linuxSession = null
        }
    }

    fun requestHomeRole() {
        try {
            val roleManager = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                context.getSystemService(RoleManager::class.java)
            } else {
                null
            }
            val requestIntent = if (
                roleManager != null &&
                roleManager.isRoleAvailable(RoleManager.ROLE_HOME)
            ) {
                roleManager.createRequestRoleIntent(RoleManager.ROLE_HOME)
            } else {
                Intent("android.settings.HOME_SETTINGS")
            }
            homeRoleLauncher.launch(requestIntent)
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(context, "Open Android Settings and choose AURVYON in Default apps → Home app.", Toast.LENGTH_LONG).show()
        } catch (_: SecurityException) {
            Toast.makeText(context, "Android did not allow the Home app selection request.", Toast.LENGTH_SHORT).show()
        }
    }

    val folderPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                )
                context.getSharedPreferences("aurvyon_preferences", 0).edit()
                    .putString("shared_folder_uri", uri.toString()).apply()
                sharedFolderUri = uri.toString()
                Toast.makeText(context, "Folder permission saved for AURVYON.", Toast.LENGTH_SHORT).show()
            } catch (_: SecurityException) {
                Toast.makeText(context, "Android did not grant persistent folder access.", Toast.LENGTH_LONG).show()
            }
        }
    }

    LaunchedEffect(refreshCounter) {
        loadingApps = true
        appLoadError = null
        try {
            launchableApps = withContext(Dispatchers.IO) {
                AndroidAppRepository(context).loadLaunchableApps()
            }
        } catch (error: Exception) {
            appLoadError = error.message ?: "The Android app catalogue could not be loaded."
        }
        loadingApps = false
    }

    val visibleApps = remember(launchableApps, showSystemApps) {
        if (showSystemApps) launchableApps else launchableApps.filterNot { it.isSystemApp }
    }

    fun openAndroidApp(app: LaunchableApp) {
        try {
            val launchIntent = context.packageManager.getLaunchIntentForPackage(app.packageName)
            if (launchIntent == null) {
                Toast.makeText(context, "Android did not provide a launch activity for " + app.label, Toast.LENGTH_SHORT).show()
            } else {
                launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(launchIntent)
            }
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(context, app.label + " is not available to launch.", Toast.LENGTH_SHORT).show()
        } catch (_: SecurityException) {
            Toast.makeText(context, "Android blocked this launch request.", Toast.LENGTH_SHORT).show()
        }
    }

    BoxWithConstraints(Modifier.fillMaxSize().background(Carbon)) {
        val phoneLayout = maxWidth < 600.dp
        val fullSidebarLayout = maxWidth >= 900.dp

        if (phoneLayout) {
            Column(
                Modifier.fillMaxSize()
                    .padding(horizontal = 4.dp, vertical = 4.dp)
                    .clip(RoundedCornerShape(20.dp)).background(Panel)
                    .padding(horizontal = 10.dp, vertical = 12.dp)
            ) {
                TopBar(deviceSnapshot, compact = true)
                PortraitNavigation(selectedSection) { selectedSection = it }
                Spacer(Modifier.height(10.dp))
                PageContent(
                    section = selectedSection,
                    apps = visibleApps,
                    allAppCount = launchableApps.size,
                    loadingApps = loadingApps,
                    appLoadError = appLoadError,
                    deviceSnapshot = deviceSnapshot,
                    linuxSnapshot = linuxSnapshot,
                    linuxDesktopReady = linuxDesktopReady,
                    directDisplayFile = linuxDesktopConnection?.framebufferFile,
                    onInstallLinuxDesktop = ::installLinuxDesktop,
                    onUpdateLinuxSystem = ::updateLinuxSystem,
                    onOpenLinuxDesktop = ::openLinuxDesktop,
                    onCloseLinuxDesktop = ::closeLinuxDesktop,
                    onLinuxPointer = ::sendLinuxPointer,
                    onLinuxKey = ::sendLinuxKey,
                    onLinuxText = ::sendLinuxText,
                    windowsSnapshot = windowsSnapshot,
                    linuxActionRunning = linuxActionRunning,
                    linuxActionLogs = linuxActionLogs,
                    linuxActionError = linuxActionError,
                    linuxUsername = linuxUsername,
                    linuxPassword = linuxPassword,
                    linuxPasswordConfirm = linuxPasswordConfirm,
                    linuxAccountReady = savedLinuxUsername != null && linuxSnapshot.status == com.aurvyon.os.runtime.LinuxInstallStatus.READY,
                    linuxSessionActive = linuxSession != null,
                    linuxTerminalOutput = linuxTerminalOutput,
                    linuxTerminalCommand = linuxTerminalCommand,
                    linuxPackageResults = linuxPackageResults,
                    onSearchLinuxPackages = ::searchLinuxPackages,
                    onInstallLinuxPackage = ::installLinuxPackage,
                    onLaunchLinuxPackage = ::launchLinuxPackage,
                    onInstallLinux = ::installDebian,
                    onResetLinuxInstallation = ::resetIncompleteLinuxInstallation,
                    onCreateLinuxAccount = ::createLinuxAccount,
                    onLinuxUsernameChange = { linuxUsername = it },
                    onLinuxPasswordChange = { linuxPassword = it },
                    onLinuxPasswordConfirmChange = { linuxPasswordConfirm = it },
                    onOpenLinuxTerminal = ::openLinuxTerminal,
                    onCloseLinuxTerminal = ::closeLinuxTerminal,
                    onLinuxTerminalCommandChange = { linuxTerminalCommand = it },
                    onSendLinuxTerminalCommand = ::sendLinuxTerminalCommand,
                    sharedFolderUri = sharedFolderUri,
                    compactGrid = compactGrid,
                    showSystemApps = showSystemApps,
                    isDefaultHome = isDefaultHome,
                    onSetDefaultHome = ::requestHomeRole,
                    onOpenApp = ::openAndroidApp,
                    onRefreshApps = { refreshCounter++ },
                    onShowApps = { selectedSection = DeskSection.APPLICATIONS },
                    onPickFolder = { folderPicker.launch(null) },
                    onCompactGridChange = { value -> compactGrid = value; appPreferences.edit().putBoolean("compact_grid", value).apply() },
                    onShowSystemAppsChange = { value -> showSystemApps = value; appPreferences.edit().putBoolean("show_system_apps", value).apply() },
                    keepScreenOn = keepScreenOn,
                    showDeviceDiagnostics = showDeviceDiagnostics,
                    onKeepScreenOnChange = { value -> keepScreenOn = value; appPreferences.edit().putBoolean("keep_screen_on", value).apply() },
                    onShowDeviceDiagnosticsChange = { value -> showDeviceDiagnostics = value; appPreferences.edit().putBoolean("show_device_diagnostics", value).apply() },
                    modifier = Modifier.weight(1f)
                )
            }
        } else {
            Row(
                Modifier.fillMaxSize().padding(10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (fullSidebarLayout) {
                    Sidebar(selectedSection) { selectedSection = it }
                } else {
                    CompactNavigationRail(selectedSection) { selectedSection = it }
                }
                Column(
                    Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(24.dp))
                        .background(Panel)
                        .padding(horizontal = if (fullSidebarLayout) 22.dp else 16.dp, vertical = 15.dp)
                ) {
                    TopBar(deviceSnapshot)
                    PageContent(
                        section = selectedSection,
                    apps = visibleApps,
                    allAppCount = launchableApps.size,
                    loadingApps = loadingApps,
                    appLoadError = appLoadError,
                    deviceSnapshot = deviceSnapshot,
                    linuxSnapshot = linuxSnapshot,
                    linuxDesktopReady = linuxDesktopReady,
                    directDisplayFile = linuxDesktopConnection?.framebufferFile,
                    onInstallLinuxDesktop = ::installLinuxDesktop,
                        onUpdateLinuxSystem = ::updateLinuxSystem,
                    onOpenLinuxDesktop = ::openLinuxDesktop,
                    onCloseLinuxDesktop = ::closeLinuxDesktop,
                    onLinuxPointer = ::sendLinuxPointer,
                        onLinuxKey = ::sendLinuxKey,
                    onLinuxText = ::sendLinuxText,
                    windowsSnapshot = windowsSnapshot,
                    linuxActionRunning = linuxActionRunning,
                    linuxActionLogs = linuxActionLogs,
                    linuxActionError = linuxActionError,
                    linuxUsername = linuxUsername,
                    linuxPassword = linuxPassword,
                    linuxPasswordConfirm = linuxPasswordConfirm,
                    linuxAccountReady = savedLinuxUsername != null && linuxSnapshot.status == com.aurvyon.os.runtime.LinuxInstallStatus.READY,
                    linuxSessionActive = linuxSession != null,
                    linuxTerminalOutput = linuxTerminalOutput,
                    linuxTerminalCommand = linuxTerminalCommand,
                    linuxPackageResults = linuxPackageResults,
                    onSearchLinuxPackages = ::searchLinuxPackages,
                    onInstallLinuxPackage = ::installLinuxPackage,
                    onLaunchLinuxPackage = ::launchLinuxPackage,
                    onInstallLinux = ::installDebian,
                    onResetLinuxInstallation = ::resetIncompleteLinuxInstallation,
                    onCreateLinuxAccount = ::createLinuxAccount,
                    onLinuxUsernameChange = { linuxUsername = it },
                    onLinuxPasswordChange = { linuxPassword = it },
                    onLinuxPasswordConfirmChange = { linuxPasswordConfirm = it },
                    onOpenLinuxTerminal = ::openLinuxTerminal,
                    onCloseLinuxTerminal = ::closeLinuxTerminal,
                    onLinuxTerminalCommandChange = { linuxTerminalCommand = it },
                    onSendLinuxTerminalCommand = ::sendLinuxTerminalCommand,
                    sharedFolderUri = sharedFolderUri,
                    compactGrid = compactGrid,
                    showSystemApps = showSystemApps,
                    isDefaultHome = isDefaultHome,
                    onSetDefaultHome = ::requestHomeRole,
                    onOpenApp = ::openAndroidApp,
                    onRefreshApps = { refreshCounter++ },
                    onShowApps = { selectedSection = DeskSection.APPLICATIONS },
                    onPickFolder = { folderPicker.launch(null) },
                    onCompactGridChange = { value -> compactGrid = value; appPreferences.edit().putBoolean("compact_grid", value).apply() },
                    onShowSystemAppsChange = { value -> showSystemApps = value; appPreferences.edit().putBoolean("show_system_apps", value).apply() },
                    keepScreenOn = keepScreenOn,
                    showDeviceDiagnostics = showDeviceDiagnostics,
                    onKeepScreenOnChange = { value -> keepScreenOn = value; appPreferences.edit().putBoolean("keep_screen_on", value).apply() },
                    onShowDeviceDiagnosticsChange = { value -> showDeviceDiagnostics = value; appPreferences.edit().putBoolean("show_device_diagnostics", value).apply() },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun TopBar(deviceSnapshot: DeviceSnapshot, compact: Boolean = false) {
    val time = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"))
    Row(
        Modifier.fillMaxWidth().padding(bottom = if (compact) 10.dp else 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Text("AURVYON  /  DESKTOP", color = Porcelain, fontSize = 10.sp, letterSpacing = 1.5.sp)
            if (!compact) Text(deviceSnapshot.manufacturerAndModel, color = Porcelain.copy(alpha = 0.55f), fontSize = 9.sp)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("●  ANDROID HOST", color = com.aurvyon.os.ui.theme.Lime, fontSize = 9.sp, letterSpacing = 0.6.sp)
            Text(time, color = Porcelain, fontSize = 11.sp)
        }
    }
}


private fun isAurvyonHome(context: Context): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        val roleManager = context.getSystemService(RoleManager::class.java) ?: return false
        roleManager.isRoleAvailable(RoleManager.ROLE_HOME) &&
            roleManager.isRoleHeld(RoleManager.ROLE_HOME)
    } else {
        val homeIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val resolved = context.packageManager.resolveActivity(
            homeIntent,
            PackageManager.MATCH_DEFAULT_ONLY
        )
        resolved?.activityInfo?.packageName == context.packageName
    }
}


private fun sanitizeTerminalOutput(raw: String): String {
    val withoutAnsi = raw
        .replace(Regex("\u001B(?:\\[[0-?]*[ -/]*[@-~]|\\][^\u0007]*(?:\u0007|\u001B\\\\))"), "")
        .replace(Regex("\u001B\\[[0-?]*[ -/]*[@-~]"), "")
    return buildString(withoutAnsi.length) {
        withoutAnsi.forEach { character ->
            if (character == '\n' || character == '\t' || character >= ' ') append(character)
        }
    }.replace("\r", "")
}
