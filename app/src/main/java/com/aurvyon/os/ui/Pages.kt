package com.aurvyon.os.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.viewinterop.AndroidView
import com.aurvyon.os.runtime.DirectDisplaySurfaceView
import com.aurvyon.os.runtime.XwdFramebufferSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.ByteBuffer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.TextButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aurvyon.os.R
import com.aurvyon.os.data.DeviceSnapshot
import com.aurvyon.os.data.LaunchableApp
import com.aurvyon.os.runtime.LinuxInstallStatus
import com.aurvyon.os.runtime.LinuxRuntimeSnapshot
import com.aurvyon.os.runtime.WindowsCompatibilitySnapshot
import com.aurvyon.os.runtime.WindowsGraphicsProfile
import com.aurvyon.os.ui.theme.AurvyonMono
import com.aurvyon.os.ui.theme.Carbon
import com.aurvyon.os.ui.theme.CarbonRaised
import com.aurvyon.os.ui.theme.ElectricBlue
import com.aurvyon.os.ui.theme.Lavender
import com.aurvyon.os.ui.theme.Lime
import com.aurvyon.os.ui.theme.Panel
import com.aurvyon.os.ui.theme.PanelSoft
import com.aurvyon.os.ui.theme.Porcelain
import com.aurvyon.os.ui.theme.PorcelainMuted
import com.aurvyon.os.ui.theme.SignalOrange
import com.aurvyon.os.ui.theme.Steel
import com.aurvyon.os.ui.theme.Warning

@Composable
fun PageContent(
    section: DeskSection,
    apps: List<LaunchableApp>,
    allAppCount: Int,
    loadingApps: Boolean,
    appLoadError: String?,
    deviceSnapshot: DeviceSnapshot,
    linuxSnapshot: LinuxRuntimeSnapshot,
    linuxDesktopReady: Boolean,
    directDisplayFile: File?,
    onInstallLinuxDesktop: () -> Unit,
    onUpdateLinuxSystem: () -> Unit,
    onOpenLinuxDesktop: () -> Unit,
    onCloseLinuxDesktop: () -> Unit,
    onLinuxPointer: (String, Int, Int) -> Unit,
    onLinuxKey: (String) -> Unit,
    onLinuxText: (String) -> Unit,
    windowsSnapshot: WindowsCompatibilitySnapshot?,
    sharedFolderUri: String?,
    compactGrid: Boolean,
    showSystemApps: Boolean,
    isDefaultHome: Boolean,
    onSetDefaultHome: () -> Unit,
    linuxActionRunning: Boolean,
    linuxActionLogs: String,
    linuxActionError: String?,
    linuxUsername: String,
    linuxPassword: String,
    linuxPasswordConfirm: String,
    linuxAccountReady: Boolean,
    linuxSessionActive: Boolean,
    linuxTerminalOutput: String,
    linuxTerminalCommand: String,
    linuxPackageResults: List<Pair<String, String>>,
    onSearchLinuxPackages: (String) -> Unit,
    onInstallLinuxPackage: (String) -> Unit,
    onLaunchLinuxPackage: (String) -> Unit,
    onInstallLinux: () -> Unit,
    onResetLinuxInstallation: () -> Unit,
    onCreateLinuxAccount: () -> Unit,
    onLinuxUsernameChange: (String) -> Unit,
    onLinuxPasswordChange: (String) -> Unit,
    onLinuxPasswordConfirmChange: (String) -> Unit,
    onOpenLinuxTerminal: () -> Unit,
    onCloseLinuxTerminal: () -> Unit,
    onLinuxTerminalCommandChange: (String) -> Unit,
    onSendLinuxTerminalCommand: () -> Unit,
    onOpenApp: (LaunchableApp) -> Unit,
    onRefreshApps: () -> Unit,
    onShowApps: () -> Unit,
    onPickFolder: () -> Unit,
    onCompactGridChange: (Boolean) -> Unit,
    onShowSystemAppsChange: (Boolean) -> Unit,
    keepScreenOn: Boolean,
    showDeviceDiagnostics: Boolean,
    onKeepScreenOnChange: (Boolean) -> Unit,
    onShowDeviceDiagnosticsChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    when (section) {
        DeskSection.WORKSPACE -> WorkspacePage(apps, deviceSnapshot, linuxSnapshot, isDefaultHome, onSetDefaultHome, onOpenApp, onShowApps, modifier)
        DeskSection.APPLICATIONS -> ApplicationsPage(apps, allAppCount, loadingApps, appLoadError, compactGrid, onOpenApp, onRefreshApps, modifier)
        DeskSection.WINDOWS -> WindowsPage(windowsSnapshot, modifier)
        DeskSection.LINUX -> LinuxPage(
            snapshot = linuxSnapshot,
            actionRunning = linuxActionRunning,
            actionLogs = linuxActionLogs,
            actionError = linuxActionError,
            username = linuxUsername,
            password = linuxPassword,
            passwordConfirm = linuxPasswordConfirm,
            accountReady = linuxAccountReady,
            desktopReady = linuxDesktopReady,
            directDisplayFile = directDisplayFile,
            onInstallDesktop = onInstallLinuxDesktop,
            onUpdateSystem = onUpdateLinuxSystem,
            onOpenDesktop = onOpenLinuxDesktop,
            onCloseDesktop = onCloseLinuxDesktop,
            onPointer = onLinuxPointer,
            onKey = onLinuxKey,
            onText = onLinuxText,
            sessionActive = linuxSessionActive,
            terminalOutput = linuxTerminalOutput,
            terminalCommand = linuxTerminalCommand,
            packageResults = linuxPackageResults,
            onSearchPackages = onSearchLinuxPackages,
            onInstallPackage = onInstallLinuxPackage,
            onLaunchPackage = onLaunchLinuxPackage,
            onInstall = onInstallLinux,
            onResetIncomplete = onResetLinuxInstallation,
            onCreateAccount = onCreateLinuxAccount,
            onUsernameChange = onLinuxUsernameChange,
            onPasswordChange = onLinuxPasswordChange,
            onPasswordConfirmChange = onLinuxPasswordConfirmChange,
            onOpenTerminal = onOpenLinuxTerminal,
            onCloseTerminal = onCloseLinuxTerminal,
            onTerminalCommandChange = onLinuxTerminalCommandChange,
            onSendTerminalCommand = onSendLinuxTerminalCommand,
            modifier = modifier
        )
        DeskSection.FILES -> FilesPage(deviceSnapshot, sharedFolderUri, onPickFolder, modifier)
        DeskSection.CONTROL -> ControlPage(deviceSnapshot, allAppCount, compactGrid, showSystemApps, onCompactGridChange, onShowSystemAppsChange, keepScreenOn, showDeviceDiagnostics, onKeepScreenOnChange, onShowDeviceDiagnosticsChange, onRefreshApps, modifier)
    }
}

@Composable
private fun WorkspacePage(
    apps: List<LaunchableApp>,
    device: DeviceSnapshot,
    linux: LinuxRuntimeSnapshot,
    isDefaultHome: Boolean,
    onSetDefaultHome: () -> Unit,
    onOpenApp: (LaunchableApp) -> Unit,
    onShowApps: () -> Unit,
    modifier: Modifier = Modifier
) {
    val linuxLabel = when (linux.status) {
        LinuxInstallStatus.NOT_INSTALLED -> "NOT INSTALLED"
        LinuxInstallStatus.ROOTFS_READY -> "ACCOUNT NEEDED"
        LinuxInstallStatus.READY -> "READY"
        else -> linux.status.name.replace('_', ' ')
    }
    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Eyebrow("AURVYON OS  /  PERSONAL COMPUTING")
                Text(
                    "Your workspace.",
                    color = Porcelain,
                    fontSize = 31.sp,
                    lineHeight = 36.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = (-1.1).sp,
                    modifier = Modifier.padding(top = 5.dp)
                )
                Text("One place for Android and Linux.", color = PorcelainMuted, fontSize = 12.sp)
            }
            Column(horizontalAlignment = Alignment.End) {
                StatusChip("ANDROID ONLINE", Lime)
                Text("ARM64  /  TABLET", color = Steel, fontSize = 8.sp, letterSpacing = 1.sp,
                    modifier = Modifier.padding(top = 7.dp))
            }
        }

        Box(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp))
                .background(CarbonRaised).padding(18.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(13.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(34.dp).clip(RoundedCornerShape(10.dp)).background(SignalOrange),
                        contentAlignment = Alignment.Center) {
                        Text("A", color = Carbon, fontSize = 21.sp, fontWeight = FontWeight.Black)
                    }
                    Column(Modifier.weight(1f).padding(start = 10.dp)) {
                        Text("AURVYON", color = Porcelain, fontSize = 15.sp,
                            fontWeight = FontWeight.Black, letterSpacing = 1.4.sp)
                        Text("THE PERSONAL COMPUTING LAYER", color = Steel, fontSize = 8.sp,
                            letterSpacing = 1.sp)
                    }
                    StatusChip("PREVIEW", Warning)
                }
                Text(
                    "Your device.\nYour environments.",
                    color = Porcelain,
                    fontSize = 30.sp,
                    lineHeight = 33.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = (-0.8).sp
                )
                Text(
                    "Launch Android apps, build a Debian Linux workspace, and manage the system from one interface.",
                    color = PorcelainMuted,
                    fontSize = 11.sp,
                    lineHeight = 16.sp
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(color = ElectricBlue, shape = RoundedCornerShape(7.dp)) {
                        Text("ANDROID", color = Porcelain, fontSize = 8.sp, fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp))
                    }
                    Surface(color = PanelSoft, shape = RoundedCornerShape(7.dp)) {
                        Text("DEBIAN 13", color = Porcelain, fontSize = 8.sp, fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp))
                    }
                    Surface(color = PanelSoft, shape = RoundedCornerShape(7.dp)) {
                        Text("ARM64", color = Porcelain, fontSize = 8.sp, fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp))
                    }
                }
            }
        }

        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                .background(Panel).padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(Modifier.size(38.dp).clip(RoundedCornerShape(11.dp)).background(if (isDefaultHome) Lime else ElectricBlue),
                contentAlignment = Alignment.Center) {
                Text(if (isDefaultHome) "✓" else "⌂", color = Carbon, fontSize = 20.sp, fontWeight = FontWeight.Black)
            }
            Column(Modifier.weight(1f)) {
                Text(if (isDefaultHome) "Default launcher enabled" else "Make AURVYON your launcher",
                    color = Porcelain, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Text(if (isDefaultHome) "AURVYON is selected as the Android Home app."
                    else "Set AURVYON as Home to use this workspace as your launcher.",
                    color = PorcelainMuted, fontSize = 10.sp, lineHeight = 14.sp)
            }
            if (!isDefaultHome) {
                Button(onClick = onSetDefaultHome,
                    colors = ButtonDefaults.buttonColors(containerColor = SignalOrange, contentColor = Carbon),
                    shape = RoundedCornerShape(10.dp)) {
                    Text("Set up", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            MetricCard(Modifier.weight(1f), "ANDROID APPS", apps.size.toString(), "Detected", SignalOrange)
            MetricCard(Modifier.weight(1f), "LINUX STATUS", linuxLabel, "Debian 13 ARM64", ElectricBlue)
            MetricCard(Modifier.weight(1f), "FREE MEMORY",
                if (device.totalMemoryMb > 0) "${device.availableMemoryMb / 1024L} GB" else "—",
                "Currently available", Lime)
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically) {
            Column {
                Eyebrow("APP LIBRARY")
                Text("Recently available", color = Porcelain, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            }
            Text("ALL APPS  ↗", color = Lime, fontSize = 9.sp, fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp, modifier = Modifier.clickable(onClick = onShowApps).padding(8.dp))
        }
        if (apps.isEmpty()) {
            EmptyPanel("No apps in the launcher yet", "Android apps will appear here after the app catalogue scan completes.")
        } else {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(apps.take(10), key = { it.packageName }) { app ->
                    AppTile(app, { onOpenApp(app) }, 112.dp)
                }
            }
        }

        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(17.dp)).background(Panel).padding(15.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Eyebrow("SYSTEM PRINCIPLES")
            Text("A native Android shell. A real Linux userspace.",
                color = Porcelain, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            Text("Linux runs in an isolated PRoot environment. Android remains the host operating system; desktop integration is being built and validated separately.",
                color = PorcelainMuted, fontSize = 10.sp, lineHeight = 15.sp)
            Text("AURVYON  /  EARLY ACCESS BUILD", color = SignalOrange, fontSize = 8.sp,
                fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
        }
    }
}

@Composable
private fun ApplicationsPage(
    apps: List<LaunchableApp>,
    allAppCount: Int,
    loading: Boolean,
    error: String?,
    compactGrid: Boolean,
    onOpenApp: (LaunchableApp) -> Unit,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier
) {
    var query by rememberSaveable { mutableStateOf("") }
    val filtered = remember(apps, query) {
        if (query.isBlank()) apps else apps.filter {
            it.label.contains(query.trim(), true) || it.packageName.contains(query.trim(), true)
        }
    }
    Column(modifier.fillMaxSize().padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        PageHeading("APP ECOSYSTEM  /  ANDROID", "Applications", "Native Android apps, launched by Android itself.")
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(CarbonRaised).padding(horizontal = 13.dp, vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("⌕", color = Steel, fontSize = 23.sp)
            BasicTextField(
                value = query,
                onValueChange = { query = it },
                singleLine = true,
                textStyle = androidx.compose.ui.text.TextStyle(color = Porcelain, fontSize = 12.sp),
                modifier = Modifier.weight(1f).padding(horizontal = 10.dp, vertical = 13.dp),
                decorationBox = { inner ->
                    Box {
                        if (query.isEmpty()) Text("Search installed applications", color = Steel, fontSize = 12.sp)
                        inner()
                    }
                }
            )
            Text("↻", color = Lime, fontSize = 19.sp, modifier = Modifier.clickable(onClick = onRefresh).padding(6.dp))
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(filtered.size.toString() + " SHOWN  /  " + allAppCount + " DETECTED", color = Steel, fontSize = 9.sp, letterSpacing = 1.sp)
            Text("ANDROID RUNTIME", color = Lime, fontSize = 9.sp, letterSpacing = 1.sp)
        }
        when {
            loading -> EmptyPanel("Scanning Android apps…", "AURVYON is reading launcher-visible activities.")
            error != null -> EmptyPanel("Catalogue unavailable", error)
            filtered.isEmpty() -> EmptyPanel("No matching applications", "Try another name, or refresh the Android catalogue.")
            else -> LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = if (compactGrid) 112.dp else 148.dp),
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filtered, key = { it.packageName }) { app -> AppTile(app, { onOpenApp(app) }, null) }
            }
        }
    }
}

@Composable
private fun LinuxPage(
    snapshot: LinuxRuntimeSnapshot,
    actionRunning: Boolean,
    actionLogs: String,
    actionError: String?,
    username: String,
    password: String,
    passwordConfirm: String,
    accountReady: Boolean,
    desktopReady: Boolean,
    directDisplayFile: File?,
    onInstallDesktop: () -> Unit,
    onUpdateSystem: () -> Unit,
    onOpenDesktop: () -> Unit,
    onCloseDesktop: () -> Unit,
    onPointer: (String, Int, Int) -> Unit,
    onKey: (String) -> Unit,
    onText: (String) -> Unit,
    sessionActive: Boolean,
    terminalOutput: String,
    terminalCommand: String,
    packageResults: List<Pair<String, String>>,
    onSearchPackages: (String) -> Unit,
    onInstallPackage: (String) -> Unit,
    onLaunchPackage: (String) -> Unit,
    onInstall: () -> Unit,
    onResetIncomplete: () -> Unit,
    onCreateAccount: () -> Unit,
    onUsernameChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onPasswordConfirmChange: (String) -> Unit,
    onOpenTerminal: () -> Unit,
    onCloseTerminal: () -> Unit,
    onTerminalCommandChange: (String) -> Unit,
    onSendTerminalCommand: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showResetConfirmation by rememberSaveable { mutableStateOf(false) }
    val terminalScrollState = rememberScrollState()
    LaunchedEffect(terminalOutput) {
        terminalScrollState.animateScrollTo(terminalScrollState.maxValue)
    }
    var packageQuery by rememberSaveable { mutableStateOf("") }
    var trackpadMode by rememberSaveable { mutableStateOf(true) }
    var desktopFullscreen by rememberSaveable { mutableStateOf(false) }
    var ctrlHeld by rememberSaveable { mutableStateOf(false) }
    var altHeld by rememberSaveable { mutableStateOf(false) }
    var shiftHeld by rememberSaveable { mutableStateOf(false) }
    var superHeld by rememberSaveable { mutableStateOf(false) }
    var linuxTab by rememberSaveable { mutableStateOf("Desktop") }
    val ready = snapshot.status == LinuxInstallStatus.READY && accountReady
    val rootfsReady = snapshot.status == LinuxInstallStatus.ROOTFS_READY
    val directDisplayView = remember(directDisplayFile) { mutableStateOf<DirectDisplaySurfaceView?>(null) }
    val softTextHandler: (String) -> Unit = { value ->
        val modifiers = buildList {
            if (ctrlHeld) add("ctrl")
            if (altHeld) add("alt")
            if (shiftHeld) add("shift")
            if (superHeld) add("super")
        }
        if (modifiers.isEmpty()) {
            onText(value)
        } else {
            value.forEach { character ->
                if (character.isLetterOrDigit()) onKey((modifiers + character.toString()).joinToString("+"))
                else onText(character.toString())
            }
            ctrlHeld = false
            altHeld = false
            shiftHeld = false
            superHeld = false
        }
    }

    LaunchedEffect(directDisplayFile, directDisplayView.value) {
        val framebuffer = directDisplayFile ?: return@LaunchedEffect
        val surfaceView = directDisplayView.value ?: return@LaunchedEffect
        val source = XwdFramebufferSource(framebuffer)
        var reusableBuffer: ByteBuffer? = null
        var bufferCapacity = 0
        while (true) {
            val frame = withContext(Dispatchers.IO) { source.readLatest() }
            if (frame != null && surfaceView.isRendererAttached) {
                if (bufferCapacity != frame.rgba.size) {
                    reusableBuffer = ByteBuffer.allocateDirect(frame.rgba.size)
                    bufferCapacity = frame.rgba.size
                }
                val buffer = reusableBuffer ?: continue
                buffer.clear()
                buffer.put(frame.rgba)
                buffer.flip()
                runCatching { surfaceView.submitRgbaFrame(buffer, frame.width, frame.height) }
            }
            delay(66)
        }
    }

    if (showResetConfirmation) {
        AlertDialog(
            onDismissRequest = { showResetConfirmation = false },
            title = { Text("Reset incomplete Debian installation?") },
            text = {
                Text("This removes only the incomplete AURVYON Debian distribution files. The Android PRoot engine and its shared download cache are kept.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showResetConfirmation = false
                        onResetIncomplete()
                    }
                ) {
                    Text("Reset installation")
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirmation = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(top = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        PageHeading(
            "LINUX ENVIRONMENT  /  DEBIAN 13 ARM64",
            "Linux",
            "Your Debian desktop, terminal and Linux app library."
        )
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(CarbonRaised).padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            listOf("Desktop", "Terminal", "Apps").forEach { tab ->
                Box(
                    Modifier.weight(1f).clip(RoundedCornerShape(10.dp))
                        .background(if (linuxTab == tab) ElectricBlue else CarbonRaised)
                        .clickable { linuxTab = tab }.padding(vertical = 11.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(tab, color = if (linuxTab == tab) Porcelain else PorcelainMuted,
                        fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        if (linuxTab == "Desktop") {
        when {
            snapshot.status == LinuxInstallStatus.NOT_INSTALLED ||
                snapshot.status == LinuxInstallStatus.INCOMPLETE -> {
                Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Panel).padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Eyebrow("DEBIAN 13  /  ARM64")
                        StatusChip(if (snapshot.status == LinuxInstallStatus.NOT_INSTALLED) "NOT INSTALLED" else "CHECK REQUIRED", Warning)
                    }
                    SectionLabel(if (snapshot.status == LinuxInstallStatus.NOT_INSTALLED) "LINUX DESKTOP SETUP" else "INSTALLATION RECOVERY")
                    Text(
                        if (snapshot.status == LinuxInstallStatus.NOT_INSTALLED) "Install Debian 13" else "Review Linux installation",
                        color = Porcelain,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        if (snapshot.status == LinuxInstallStatus.NOT_INSTALLED)
                            "AURVYON will download the ARM64 Debian image, verify OCI layer digests, and install it into private app storage. A network connection is required."
                        else
                            "AURVYON found incomplete or unverified Linux files. This build will not start them. Remove the incomplete data before trying a fresh installation.",
                        color = PorcelainMuted,
                        fontSize = 11.sp,
                        lineHeight = 16.sp
                    )
                    Button(
                        onClick = onInstall,
                        enabled = !actionRunning && snapshot.status == LinuxInstallStatus.NOT_INSTALLED,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(13.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = SignalOrange, contentColor = Carbon)
                    ) {
                        if (actionRunning) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = Carbon
                            )
                            Text("  Installing Debian…", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        } else {
                            Text("Install Debian 13 ARM64", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    if (actionRunning || actionLogs.contains("AURVYON_DEBIAN_INSTALL_COMPLETE")) {
                        DebianInstallCheckpoints(
                            output = actionLogs,
                            running = actionRunning
                        )
                    }
                    if (snapshot.status == LinuxInstallStatus.INCOMPLETE) {
                        OutlinedButton(
                            onClick = { showResetConfirmation = true },
                            enabled = !actionRunning,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(13.dp)
                        ) {
                            Text("Reset incomplete installation", fontSize = 11.sp)
                        }
                    }
                }
            }

            rootfsReady && !ready -> {
                Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Panel).padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Eyebrow("DEBIAN 13  /  ARM64")
                        StatusChip("ACCOUNT NEEDED", Warning)
                    }
                    SectionLabel("CONTINUE DESKTOP SETUP")
                    Text("Choose your Linux identity", color = Porcelain, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    Text(
                        "This creates a normal Debian user. AURVYON verifies the actual guest UID and username before enabling the interactive session.",
                        color = PorcelainMuted,
                        fontSize = 11.sp,
                        lineHeight = 16.sp
                    )
                    OutlinedTextField(
                        value = username,
                        onValueChange = onUsernameChange,
                        label = { Text("Linux username") },
                        singleLine = true,
                        enabled = !actionRunning,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = password,
                        onValueChange = onPasswordChange,
                        label = { Text("Linux password") },
                        singleLine = true,
                        enabled = !actionRunning,
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = passwordConfirm,
                        onValueChange = onPasswordConfirmChange,
                        label = { Text("Confirm password") },
                        singleLine = true,
                        enabled = !actionRunning,
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = onCreateAccount,
                        enabled = !actionRunning && username.isNotBlank() && password.isNotEmpty() && passwordConfirm.isNotEmpty(),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(13.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Lime, contentColor = Carbon)
                    ) {
                        if (actionRunning) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = Carbon)
                            Text("  Verifying account…", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        } else {
                            Text("Create and verify account", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            ready -> {
                Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Panel).padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Eyebrow("DEBIAN 13  /  ARM64")
                        StatusChip(if (desktopReady) "DESKTOP READY" else "LINUX READY", Lime)
                    }
                    SectionLabel("LINUX DESKTOP")
                    Text("Linux is ready", color = Porcelain, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    Text(
                        "Configured account: ${snapshot.username ?: username}. The first-run account flow verified the guest identity. AURVYON opens the shell through su as this user.",
                        color = PorcelainMuted,
                        fontSize = 11.sp,
                        lineHeight = 16.sp
                    )
                    if (!desktopReady) {
                        Button(
                            onClick = onInstallDesktop,
                            enabled = !actionRunning,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(13.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue, contentColor = Porcelain)
                        ) {
                            Text(if (actionRunning) "Installing XFCE…" else "Install graphical desktop", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        Text(
                            "Installs XFCE, an Xvfb framebuffer and Box64 for compatible x86_64 Linux applications. Run an AMD64 app from the Linux terminal with aurvyon-run-amd64 /path/to/app. AURVYON renders the desktop directly without VNC. Requires network access and extra storage.",
                            color = Steel,
                            fontSize = 9.sp,
                            lineHeight = 13.sp
                        )
                    } else if (directDisplayFile == null) {
                        Button(
                            onClick = onOpenDesktop,
                            enabled = !actionRunning,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(13.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue, contentColor = Porcelain)
                        ) {
                            Text(if (actionRunning) "Starting desktop…" else "Open Linux desktop", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    } else {
                        StatusChip("XFCE READY", Lime)
                        OutlinedButton(
                            onClick = onCloseDesktop,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(13.dp)
                        ) {
                            Text("Close graphical desktop", fontSize = 11.sp)
                        }
                    }
                }
            }
        }
        }


        if (linuxTab == "Apps" && ready) {
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Panel).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(11.dp)
            ) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Eyebrow("DEBIAN REPOSITORIES  /  ARM64 PACKAGES")
                        Text("Linux App Store", color = Porcelain, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    }
                    StatusChip("APT", Lime)
                }
                Text(
                    "Find and install apps from Debian's official package repositories. Packages are selected for this Debian ARM64 system.",
                    color = PorcelainMuted,
                    fontSize = 10.sp,
                    lineHeight = 15.sp
                )
                OutlinedButton(
                    onClick = onUpdateSystem,
                    enabled = !actionRunning,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("Update Debian system packages", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
                OutlinedTextField(
                    value = packageQuery,
                    onValueChange = { packageQuery = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text("Search Linux apps or packages") },
                    placeholder = { Text("e.g. firefox, gimp, vlc") },
                    enabled = !actionRunning
                )
                Button(
                    onClick = { onSearchPackages(packageQuery) },
                    enabled = !actionRunning && packageQuery.trim().length >= 2,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue, contentColor = Porcelain)
                ) {
                    if (actionRunning) {
                        CircularProgressIndicator(modifier = Modifier.size(15.dp), strokeWidth = 2.dp, color = Porcelain)
                        Text("  Working…", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    } else {
                        Text("Search Debian packages", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Text("QUICK CATEGORIES", color = Steel, fontSize = 8.sp, fontWeight = FontWeight.Bold, fontFamily = AurvyonMono)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("browser", "editor", "media").forEach { category ->
                        OutlinedButton(
                            onClick = {
                                packageQuery = category
                                onSearchPackages(category)
                            },
                            enabled = !actionRunning,
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 9.dp, vertical = 4.dp)
                        ) {
                            Text(category.replaceFirstChar { it.uppercase() }, fontSize = 9.sp)
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("development", "terminal", "file manager").forEach { category ->
                        OutlinedButton(
                            onClick = {
                                packageQuery = category
                                onSearchPackages(category)
                            },
                            enabled = !actionRunning,
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 9.dp, vertical = 4.dp)
                        ) {
                            Text(category.replaceFirstChar { it.uppercase() }, fontSize = 9.sp)
                        }
                    }
                }
                if (packageResults.isNotEmpty()) {
                    SectionLabel("SEARCH RESULTS  /  ${packageResults.size}")
                    packageResults.forEach { (name, description) ->
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(13.dp)).background(CarbonRaised).padding(11.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(name, color = Porcelain, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                Text(description, color = PorcelainMuted, fontSize = 9.sp, lineHeight = 13.sp)
                            }
                            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                OutlinedButton(
                                    onClick = { onLaunchPackage(name) },
                                    enabled = !actionRunning && desktopReady,
                                    shape = RoundedCornerShape(9.dp)
                                ) {
                                    Text("Launch", fontSize = 9.sp)
                                }
                                OutlinedButton(
                                onClick = { onInstallPackage(name) },
                                enabled = !actionRunning,
                                shape = RoundedCornerShape(9.dp)
                            ) {
                                Text("Install", fontSize = 9.sp)
                                }
                            }
                        }
                    }
                }
                Text(
                    "The terminal below runs commands as your normal Linux user. Package installation from this store uses Debian's package manager with administrator privileges inside the isolated PRoot Debian environment.",
                    color = Steel,
                    fontSize = 9.sp,
                    lineHeight = 13.sp
                )
            }
        }}


        if (linuxTab == "Desktop") {
        if (directDisplayFile != null) {
            Column(
                Modifier.fillMaxWidth().then(if (desktopFullscreen) Modifier.fillMaxSize() else Modifier.fillMaxWidth())
                    .clip(RoundedCornerShape(if (desktopFullscreen) 0.dp else 20.dp))
                    .background(CarbonRaised).padding(if (desktopFullscreen) 0.dp else 10.dp),
                verticalArrangement = Arrangement.spacedBy(if (desktopFullscreen) 0.dp else 8.dp)
            ) {
                if (!desktopFullscreen) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column {
                            Eyebrow("DIRECT ANDROID SURFACE  /  X11 FRAMEBUFFER")
                            Text("XFCE desktop", color = Porcelain, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        }
                        StatusChip("NO VNC", Lime)
                    }
                }
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = { desktopFullscreen = !desktopFullscreen },
                        shape = RoundedCornerShape(9.dp),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 11.dp, vertical = 7.dp)
                    ) {
                        Text(if (desktopFullscreen) "Exit fullscreen" else "Fullscreen", fontSize = 10.sp)
                    }
                    if (!desktopFullscreen) {
                    OutlinedButton(
                        onClick = { trackpadMode = !trackpadMode },
                        shape = RoundedCornerShape(9.dp),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 11.dp, vertical = 7.dp)
                    ) {
                        Text(if (trackpadMode) "Trackpad: ON" else "Touch: ON", fontSize = 10.sp)
                    }
                    OutlinedButton(
                        onClick = { directDisplayView.value?.showKeyboard() },
                        shape = RoundedCornerShape(9.dp),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 11.dp, vertical = 7.dp)
                    ) {
                        Text("Keyboard", fontSize = 10.sp)
                    }
                    }
                }
                if (!desktopFullscreen) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    items(listOf("Ctrl", "Alt", "Shift", "Super", "Esc", "Tab", "Bksp", "Space", "↑", "↓", "←", "→", "Home", "End", "PgUp", "PgDn", "Del", "Ins", "Enter", "F1", "F2", "F3", "F4", "F5", "F6", "F7", "F8", "F9", "F10", "F11", "F12")) { key ->
                        val modifierKey = key in setOf("Ctrl", "Alt", "Shift", "Super")
                        val selected = when (key) {
                            "Ctrl" -> ctrlHeld
                            "Alt" -> altHeld
                            "Shift" -> shiftHeld
                            "Super" -> superHeld
                            else -> false
                        }
                        OutlinedButton(
                            onClick = {
                                when (key) {
                                    "Ctrl" -> ctrlHeld = !ctrlHeld
                                    "Alt" -> altHeld = !altHeld
                                    "Shift" -> shiftHeld = !shiftHeld
                                    "Super" -> superHeld = !superHeld
                                    else -> {
                                        val linuxKey = when (key) {
                                            "Esc" -> "Escape"
                                            "↑" -> "Up"
                                            "↓" -> "Down"
                                            "←" -> "Left"
                                            "→" -> "Right"
                                            "PgUp" -> "Page_Up"
                                            "PgDn" -> "Page_Down"
                                            "Del" -> "Delete"
                                            "Ins" -> "Insert"
                                            "Bksp" -> "BackSpace"
                                            "Space" -> "space"
                                            else -> key
                                        }
                                        val modifiers = buildList {
                                            if (ctrlHeld) add("ctrl")
                                            if (altHeld) add("alt")
                                            if (shiftHeld) add("shift")
                                            if (superHeld) add("super")
                                        }
                                        onKey((modifiers + linuxKey).joinToString("+"))
                                        ctrlHeld = false
                                        altHeld = false
                                        shiftHeld = false
                                        superHeld = false
                                    }
                                }
                            },
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 5.dp),
                            colors = if (selected) ButtonDefaults.outlinedButtonColors(containerColor = ElectricBlue.copy(alpha = 0.25f)) else ButtonDefaults.outlinedButtonColors()
                        ) {
                            Text(if (modifierKey && selected) "$key ✓" else key, fontSize = 9.sp)
                        }
                    }
                }
                }
                AndroidView(
                    factory = { viewContext ->
                        DirectDisplaySurfaceView(viewContext).also { view ->
                            view.onPointerAction = onPointer
                            view.onKeyAction = onKey
                            view.onTextAction = softTextHandler
                            view.trackpadMode = trackpadMode
                            directDisplayView.value = view
                        }
                    },
                    update = { view ->
                        view.onPointerAction = onPointer
                        view.onKeyAction = onKey
                        view.onTextAction = onText
                        view.trackpadMode = trackpadMode
                        if (directDisplayView.value !== view) directDisplayView.value = view
                    },
                    modifier = Modifier.fillMaxWidth().height(if (desktopFullscreen) 760.dp else 520.dp)
                )
                if (!desktopFullscreen) {
                Text(
                    "Linux draws into an Xvfb memory-mapped framebuffer. AURVYON renders those frames on this native Android surface without a VNC server or browser bridge.",
                    color = Steel,
                    fontSize = 9.sp,
                    lineHeight = 13.sp
                )
                OutlinedButton(
                    onClick = onCloseDesktop,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("Close graphical desktop", fontSize = 11.sp)
                }
                }
            }
        }
        }


        if (linuxTab == "Desktop") {
            if (actionRunning) {
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(CarbonRaised).padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = Lime)
                    Text("Preparing Linux in the background…", color = PorcelainMuted, fontSize = 10.sp)
                }
            }

            if (actionError != null) {
                Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(15.dp)).background(Warning.copy(alpha = 0.10f)).padding(14.dp)
                ) {
                    Text("LINUX SETUP NEEDS ATTENTION", color = Warning, fontSize = 9.sp, fontWeight = FontWeight.Black, fontFamily = AurvyonMono)
                    Text(actionError, color = Porcelain, fontSize = 11.sp, lineHeight = 16.sp, modifier = Modifier.padding(top = 5.dp))
                }
            }
        }

        if (linuxTab == "Terminal") {
            if (!sessionActive) {
                Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Panel).padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Eyebrow("DEBIAN 13  /  ${snapshot.username ?: username}")
                    Text("Linux terminal", color = Porcelain, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    Text("Run commands as your normal Debian user. The terminal session stays inside AURVYON.",
                        color = PorcelainMuted, fontSize = 11.sp, lineHeight = 16.sp)
                    Button(onClick = onOpenTerminal, enabled = ready && !actionRunning,
                        modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(13.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue, contentColor = Porcelain)) {
                        Text(if (actionRunning) "Starting Linux…" else "Open terminal", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    if (!ready) Text("Install Debian and create your Linux account first.", color = Steel, fontSize = 10.sp)
                }
            } else {
                Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(CarbonRaised).padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Eyebrow("DEBIAN 13  /  ${snapshot.username ?: username}")
                        Text("Terminal", color = Porcelain, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(onClick = onCloseTerminal, shape = RoundedCornerShape(10.dp)) {
                        Text("Close", fontSize = 10.sp)
                    }
                }
                Text(
                    terminalOutput.takeLast(12000).ifBlank { "Connecting to Debian…" },
                    color = Porcelain,
                    fontFamily = AurvyonMono,
                    fontSize = 10.sp,
                    lineHeight = 14.sp,
                    modifier = Modifier.fillMaxWidth().height(250.dp).verticalScroll(terminalScrollState)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = terminalCommand,
                        onValueChange = onTerminalCommandChange,
                        singleLine = true,
                        label = { Text("Command") },
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = onSendTerminalCommand,
                        enabled = terminalCommand.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue, contentColor = Porcelain)
                    ) {
                        Text("Send", fontSize = 11.sp)
                    }
                }
                }
            }
        }


    }

@Composable
private fun WindowsPage(snapshot: WindowsCompatibilitySnapshot?, modifier: Modifier = Modifier) {
    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(top = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        PageHeading(
            "THIRD APP ECOSYSTEM  /  WINDOWS",
            "Windows applications",
            "A compatibility environment for selected Windows software on ARM64 Android."
        )
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(CarbonRaised).padding(18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(Modifier.size(58.dp).clip(RoundedCornerShape(18.dp)).background(PanelSoft), contentAlignment = Alignment.Center) {
                Icon(
                    painter = painterResource(R.drawable.ic_computer),
                    contentDescription = "Windows applications",
                    tint = ElectricBlue,
                    modifier = Modifier.size(30.dp)
                )
            }
            Column(Modifier.weight(1f).padding(start = 14.dp)) {
                Eyebrow("WINE  /  BOX64  /  GRAPHICS TRANSLATION")
                Text("Runtime not installed", color = Porcelain, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Text(
                    "AURVYON has not yet bundled or enabled a Windows execution runtime. No .exe will be shown as launchable until the runtime and graphics path pass tests.",
                    color = PorcelainMuted,
                    fontSize = 10.sp,
                    lineHeight = 15.sp,
                    modifier = Modifier.padding(top = 5.dp)
                )
            }
            StatusChip("NOT READY", Warning)
        }

        SectionLabel("DEVICE COMPATIBILITY CHECK")
        if (snapshot == null) {
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Panel).padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Lime)
                Text("  Reading Android graphics capabilities…", color = PorcelainMuted, fontSize = 11.sp)
            }
        } else {
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Panel).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(snapshot.runtimeLabel, color = Porcelain, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    StatusChip(
                        when (snapshot.graphicsProfile) {
                            WindowsGraphicsProfile.ADRENO_VULKAN_CANDIDATE -> "CANDIDATE"
                            WindowsGraphicsProfile.NON_ADRENO_EXPERIMENTAL -> "EXPERIMENTAL"
                            WindowsGraphicsProfile.LIMITED_GRAPHICS -> "LIMITED"
                            WindowsGraphicsProfile.UNKNOWN -> "UNKNOWN"
                        },
                        if (snapshot.graphicsProfile == WindowsGraphicsProfile.ADRENO_VULKAN_CANDIDATE) Lime else Warning
                    )
                }
                Text(snapshot.runtimeDetail, color = PorcelainMuted, fontSize = 10.sp, lineHeight = 15.sp)
                DividerLine()
                DiagnosticLine("Android release", snapshot.androidVersion)
                DiagnosticLine("Primary ABI", snapshot.primaryAbi)
                DiagnosticLine("ARM64 support", if (snapshot.isArm64) "Available" else "Unavailable")
                DiagnosticLine("Vulkan API", snapshot.vulkanVersion ?: "Not reported")
                DiagnosticLine("Vulkan hardware level", snapshot.vulkanHardwareLevel?.toString() ?: "Not reported")
                DiagnosticLine("GL renderer", snapshot.glRenderer)
                DiagnosticLine("GL vendor", snapshot.glVendor)
            }
        }

        SectionLabel("COMPATIBILITY ROUTES")
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(CarbonRaised).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CompatibilityRoute(
                title = "Wine + Box64",
                subtitle = "Primary route for selected x86-64 Windows desktop applications.",
                status = "NOT INTEGRATED"
            )
            DividerLine()
            CompatibilityRoute(
                title = "Proton",
                subtitle = "A separate game-focused Wine distribution. It is not a drop-in Android runtime.",
                status = "NOT INTEGRATED"
            )
            DividerLine()
            CompatibilityRoute(
                title = "DXVK / VKD3D",
                subtitle = "Graphics translation layers; support depends on Vulkan drivers, extensions and the individual application.",
                status = "NOT TESTED"
            )
        }

        SectionLabel("APPLICATION SUPPORT")
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Panel).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            CompatibilityLine("2D / classic desktop apps", "NOT TESTED")
            CompatibilityLine("x86-64 Windows software", "NOT TESTED")
            CompatibilityLine("Direct3D 9 / 11", "NOT TESTED")
            CompatibilityLine("Direct3D 12 / modern games", "NOT TESTED")
            CompatibilityLine("Per-app profiles and save data", "NOT IMPLEMENTED")
        }

        Text(
            "A detected Vulkan version is only a system capability signal. Driver extensions, memory, thermal behavior and actual application tests determine whether a Windows program works. AURVYON will not claim compatibility based on GPU name alone.",
            color = Steel,
            fontSize = 10.sp,
            lineHeight = 15.sp
        )
    }
}

@Composable
private fun CompatibilityRoute(title: String, subtitle: String, status: String) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, color = Porcelain, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Text(subtitle, color = PorcelainMuted, fontSize = 10.sp, lineHeight = 14.sp, modifier = Modifier.padding(top = 3.dp))
        }
        StatusChip(status, Steel)
    }
}

@Composable
private fun CompatibilityLine(label: String, status: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = PorcelainMuted, fontSize = 10.sp)
        Text(status, color = Steel, fontSize = 8.sp, fontFamily = AurvyonMono, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun DividerLine() {
    androidx.compose.material3.HorizontalDivider(color = Steel.copy(alpha = 0.24f))
}

@Composable
private fun FilesPage(device: DeviceSnapshot, sharedFolderUri: String?, onPickFolder: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        PageHeading("STORAGE  /  PERMISSION FIRST", "Files", "Your Android data stays yours. Share only what you choose.")
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(CarbonRaised).padding(18.dp)) {
            Eyebrow("AURVYON APP STORAGE")
            Text("Private workspace", color = Porcelain, fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 5.dp))
            Text("Linux root filesystem data will live inside AURVYON's private app directory. It is not exposed as a shared Android folder.", color = PorcelainMuted, fontSize = 11.sp, lineHeight = 16.sp, modifier = Modifier.padding(top = 7.dp))
            Text(String.format(java.util.Locale.US, "%.2f GB available to the app's storage volume", device.appStorageAvailableGb), color = Lime, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 14.dp))
        }
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Panel).padding(17.dp)) {
            Eyebrow("USER-GRANTED ACCESS")
            Text("Shared folder connection", color = Porcelain, fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 5.dp))
            Text(
                if (sharedFolderUri == null) "No folder has been selected. Choose one through Android's system picker when you are ready."
                else "A folder permission is saved on this device. The future Linux file bridge is not connected yet.",
                color = PorcelainMuted, fontSize = 11.sp, lineHeight = 16.sp, modifier = Modifier.padding(top = 6.dp)
            )
            if (sharedFolderUri != null) Text(sharedFolderUri, color = Steel, fontSize = 9.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 8.dp))
            Button(onClick = onPickFolder, modifier = Modifier.padding(top = 14.dp), colors = ButtonDefaults.buttonColors(containerColor = SignalOrange, contentColor = Carbon)) {
                Text(if (sharedFolderUri == null) "Choose a shared folder" else "Change shared folder", fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }
        Text("A folder grant is not a Linux mount. AURVYON will not expose Android private app data to the Linux environment.", color = Steel, fontSize = 10.sp, lineHeight = 15.sp)
    }
}

@Composable
private fun ControlPage(
    device: DeviceSnapshot,
    appCount: Int,
    compactGrid: Boolean,
    showSystemApps: Boolean,
    onCompactGridChange: (Boolean) -> Unit,
    onShowSystemAppsChange: (Boolean) -> Unit,
    keepScreenOn: Boolean,
    showDeviceDiagnostics: Boolean,
    onKeepScreenOnChange: (Boolean) -> Unit,
    onShowDeviceDiagnosticsChange: (Boolean) -> Unit,
    onRefreshApps: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        PageHeading("PREFERENCES  /  SYSTEM", "Settings", "Configure the AURVYON workspace and Linux experience.")
        SectionLabel("WORKSPACE")
        SettingRow("Compact application grid", "Use smaller tiles in the application catalogue.", compactGrid, onCompactGridChange)
        SettingRow("Show system applications", "Include launcher-visible Android system apps in the catalogue.", showSystemApps, onShowSystemAppsChange)
        SectionLabel("DISPLAY")
        SettingRow("Keep screen awake", "Prevent Android from sleeping while AURVYON is open.", keepScreenOn, onKeepScreenOnChange)
        SectionLabel("DIAGNOSTICS")
        SettingRow("Show device diagnostics", "Display device and runtime information in Settings.", showDeviceDiagnostics, onShowDeviceDiagnosticsChange)
        OutlinedButton(onClick = onRefreshApps, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(13.dp)) {
            Text("Refresh Android app catalogue", fontSize = 11.sp, fontWeight = FontWeight.Bold)
        }
        if (showDeviceDiagnostics) {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Panel).padding(17.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
                DiagnosticLine("Device", device.manufacturerAndModel)
                DiagnosticLine("Android", device.androidRelease + "  /  API " + device.apiLevel)
                DiagnosticLine("Primary ABI", device.architecture)
                DiagnosticLine("Physical memory", if (device.totalMemoryMb > 0) (device.totalMemoryMb / 1024L).toString() + " GB" else "Unavailable")
                DiagnosticLine("Available memory", if (device.availableMemoryMb > 0) (device.availableMemoryMb / 1024L).toString() + " GB" else "Unavailable")
                DiagnosticLine("Launcher-visible apps", appCount.toString())
            }
        }
        SectionLabel("PROJECT PRINCIPLES")
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(CarbonRaised).padding(17.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            PrincipleLine("01", "Rootless host", "No bootloader, kernel or system-partition changes.")
            PrincipleLine("02", "Two app worlds", "Android apps and Linux apps keep their correct runtimes.")
            PrincipleLine("03", "Permission-led files", "Only user-selected folders may be shared.")
            PrincipleLine("04", "Honest compatibility", "Later platforms require real compatibility testing.")
        }
    }
}

@Composable
private fun PageHeading(eyebrow: String, title: String, subtitle: String) {
    Column {
        Eyebrow(eyebrow)
        Text(title, color = Porcelain, fontSize = 28.sp, lineHeight = 32.sp, fontWeight = FontWeight.Black, letterSpacing = (-0.7).sp, modifier = Modifier.padding(top = 4.dp))
        Text(subtitle, color = PorcelainMuted, fontSize = 11.sp, lineHeight = 16.sp, modifier = Modifier.padding(top = 5.dp))
    }
}

@Composable
private fun Eyebrow(text: String) {
    Text(text, color = Steel, fontSize = 9.sp, fontWeight = FontWeight.Bold, fontFamily = AurvyonMono, letterSpacing = 1.1.sp)
}

@Composable
private fun SectionLabel(text: String) {
    Text(text, color = Steel, fontSize = 9.sp, fontWeight = FontWeight.Bold, fontFamily = AurvyonMono, letterSpacing = 1.1.sp)
}

@Composable
private fun StatusChip(text: String, color: Color) {
    Surface(color = color.copy(alpha = 0.14f), shape = RoundedCornerShape(7.dp)) {
        Text(text, color = color, fontSize = 8.sp, fontWeight = FontWeight.Black, fontFamily = AurvyonMono, letterSpacing = 0.6.sp, modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp))
    }
}

@Composable
private fun MetricCard(modifier: Modifier, label: String, value: String, note: String, accent: Color) {
    Column(modifier.clip(RoundedCornerShape(17.dp)).background(CarbonRaised).padding(13.dp)) {
        Box(Modifier.size(6.dp).clip(CircleShape).background(accent))
        Text(label, color = Steel, fontSize = 8.sp, letterSpacing = 0.5.sp, fontWeight = FontWeight.Bold, fontFamily = AurvyonMono, modifier = Modifier.padding(top = 10.dp))
        Text(value, color = Porcelain, fontSize = 20.sp, fontWeight = FontWeight.Black, modifier = Modifier.padding(top = 3.dp))
        Text(note, color = PorcelainMuted, fontSize = 9.sp, modifier = Modifier.padding(top = 3.dp))
    }
}

@Composable
private fun AppTile(app: LaunchableApp, onClick: () -> Unit, width: Dp?) {
    Column(
        Modifier.then(if (width != null) Modifier.width(width) else Modifier.fillMaxWidth())
            .clip(RoundedCornerShape(17.dp)).background(CarbonRaised).clickable(onClick = onClick).padding(12.dp),
        horizontalAlignment = Alignment.Start
    ) {
        val iconBitmap = remember(app.icon) { app.icon?.asImageBitmap() }
        Box(Modifier.size(44.dp).clip(RoundedCornerShape(13.dp)).background(PanelSoft), contentAlignment = Alignment.Center) {
            if (iconBitmap != null) Image(iconBitmap, contentDescription = app.label, modifier = Modifier.fillMaxSize().padding(5.dp))
            else Text(app.label.take(2).uppercase(), color = Lime, fontSize = 15.sp, fontWeight = FontWeight.Black)
        }
        Text(app.label, color = Porcelain, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 9.dp))
        Text(if (app.isSystemApp) "ANDROID  /  SYSTEM" else "ANDROID  /  NATIVE", color = Steel, fontSize = 7.sp, letterSpacing = 0.6.sp, maxLines = 1, modifier = Modifier.padding(top = 3.dp))
    }
}

@Composable
private fun EmptyPanel(title: String, description: String) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(CarbonRaised).padding(18.dp)) {
        Text(title, color = Porcelain, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        Text(description, color = PorcelainMuted, fontSize = 10.sp, lineHeight = 15.sp, modifier = Modifier.padding(top = 5.dp))
    }
}

@Composable
private fun RuntimeStep(number: String, title: String, description: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(35.dp).clip(RoundedCornerShape(10.dp)).background(CarbonRaised), contentAlignment = Alignment.Center) {
            Text(number, color = Lavender, fontSize = 11.sp, fontWeight = FontWeight.Black)
        }
        Column(Modifier.weight(1f).padding(start = 11.dp)) {
            Text(title, color = Porcelain, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Text(description, color = Steel, fontSize = 9.sp, modifier = Modifier.padding(top = 3.dp))
        }
        Text("PLANNED", color = Steel, fontSize = 8.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun SettingRow(title: String, description: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(17.dp)).background(Panel).padding(horizontal = 15.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, color = Porcelain, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Text(description, color = PorcelainMuted, fontSize = 9.sp, lineHeight = 14.sp, modifier = Modifier.padding(top = 3.dp))
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun DiagnosticLine(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = Steel, fontSize = 10.sp)
        Text(value, color = Porcelain, fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun PrincipleLine(number: String, title: String, detail: String) {
    Row(verticalAlignment = Alignment.Top) {
        Text(number, color = SignalOrange, fontSize = 10.sp, fontWeight = FontWeight.Black)
        Column(Modifier.padding(start = 11.dp)) {
            Text(title, color = Porcelain, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Text(detail, color = PorcelainMuted, fontSize = 9.sp, lineHeight = 14.sp)
        }
    }
}

@Composable
fun BrandMark(modifier: Modifier = Modifier) {
    androidx.compose.foundation.Canvas(modifier) {
        val w = size.width
        val h = size.height
        val shape = Path().apply {
            moveTo(w * 0.08f, h * 0.90f)
            lineTo(w * 0.43f, h * 0.08f)
            lineTo(w * 0.57f, h * 0.08f)
            lineTo(w * 0.28f, h * 0.90f)
            close()
        }
        drawPath(shape, SignalOrange)
        val cross = Path().apply {
            moveTo(w * 0.48f, h * 0.08f)
            lineTo(w * 0.94f, h * 0.90f)
            lineTo(w * 0.77f, h * 0.90f)
            lineTo(w * 0.41f, h * 0.28f)
        }
        drawPath(cross, ElectricBlue, style = Stroke(width = w * 0.12f))
        drawCircle(Lime, radius = w * 0.09f, center = androidx.compose.ui.geometry.Offset(w * 0.56f, h * 0.69f))
    }
}



@Composable
private fun DebianInstallCheckpoints(output: String, running: Boolean) {
    val normalized = output.lowercase()
    val complete = output.contains("AURVYON_DEBIAN_INSTALL_COMPLETE")
    val activeStep = when {
        complete -> 4
        "finished." in normalized -> 3
        "creating file" in normalized || "writing file" in normalized -> 2
        "downloading oci layer" in normalized || "installing oci image" in normalized -> 1
        else -> 0
    }
    val steps = listOf(
        "Prepare Android Linux runtime",
        "Download and verify Debian 13 ARM64 image",
        "Extract Debian filesystem",
        "Finalize installation"
    )
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
            .background(CarbonRaised).padding(15.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("INSTALLATION CHECKPOINTS", color = Steel, fontSize = 9.sp,
                fontWeight = FontWeight.Bold, fontFamily = AurvyonMono, letterSpacing = 1.sp)
            Text(
                if (complete) "COMPLETE" else if (running) "IN PROGRESS" else "READY",
                color = if (complete) Lime else PorcelainMuted,
                fontSize = 9.sp, fontWeight = FontWeight.Bold
            )
        }
        steps.forEachIndexed { index, label ->
            val done = complete || index < activeStep
            val current = !complete && index == activeStep && running
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(11.dp)
            ) {
                Box(
                    Modifier.size(23.dp).clip(RoundedCornerShape(50))
                        .background(if (done) Lime.copy(alpha = 0.16f) else if (current) ElectricBlue.copy(alpha = 0.18f) else Panel),
                    contentAlignment = Alignment.Center
                ) {
                    if (done) {
                        Text("✓", color = Lime, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    } else if (current) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(13.dp),
                            strokeWidth = 1.7.dp,
                            color = ElectricBlue
                        )
                    } else {
                        Text((index + 1).toString(), color = Steel, fontSize = 9.sp,
                            fontWeight = FontWeight.Bold)
                    }
                }
                Text(
                    label,
                    modifier = Modifier.weight(1f),
                    color = if (done) PorcelainMuted else if (current) Porcelain else Steel,
                    fontSize = 11.sp,
                    fontWeight = if (current) FontWeight.SemiBold else FontWeight.Normal
                )
                if (done) Text("DONE", color = Lime, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                else if (current) Text("NOW", color = ElectricBlue, fontSize = 8.sp, fontWeight = FontWeight.Bold)
            }
        }
        if (!complete && running) {
            Text(
                "AURVYON is working in the background. This can take several minutes depending on your connection and storage speed.",
                color = Steel, fontSize = 9.sp, lineHeight = 13.sp
            )
        }
    }
}
