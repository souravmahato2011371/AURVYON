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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aurvyon.os.R
import com.aurvyon.os.data.DeviceSnapshot
import com.aurvyon.os.data.LaunchableApp
import com.aurvyon.os.runtime.LinuxInstallStatus
import com.aurvyon.os.runtime.LinuxRuntimeSnapshot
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
    sharedFolderUri: String?,
    compactGrid: Boolean,
    showSystemApps: Boolean,
    isDefaultHome: Boolean,
    onSetDefaultHome: () -> Unit,
    onOpenApp: (LaunchableApp) -> Unit,
    onRefreshApps: () -> Unit,
    onShowApps: () -> Unit,
    onPickFolder: () -> Unit,
    onCompactGridChange: (Boolean) -> Unit,
    onShowSystemAppsChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    when (section) {
        DeskSection.WORKSPACE -> WorkspacePage(apps, deviceSnapshot, linuxSnapshot, isDefaultHome, onSetDefaultHome, onOpenApp, onShowApps, modifier)
        DeskSection.APPLICATIONS -> ApplicationsPage(apps, allAppCount, loadingApps, appLoadError, compactGrid, onOpenApp, onRefreshApps, modifier)
        DeskSection.LINUX -> LinuxPage(linuxSnapshot, modifier)
        DeskSection.FILES -> FilesPage(deviceSnapshot, sharedFolderUri, onPickFolder, modifier)
        DeskSection.CONTROL -> ControlPage(deviceSnapshot, allAppCount, compactGrid, showSystemApps, onCompactGridChange, onShowSystemAppsChange, onRefreshApps, modifier)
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
    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(18.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.SpaceBetween) {
            Column {
                Eyebrow("PERSONAL COMPUTING  /  001")
                Text("Make room for\nwhat matters.", color = Porcelain, fontSize = 34.sp, lineHeight = 37.sp, fontWeight = FontWeight.Black, letterSpacing = (-1.1).sp, modifier = Modifier.padding(top = 8.dp))
            }
            Column(horizontalAlignment = Alignment.End) {
                StatusChip("HOST ONLINE", Lime)
                Text("BUILD 0.1.0", color = Steel, fontSize = 9.sp, letterSpacing = 1.sp, modifier = Modifier.padding(top = 7.dp))
            }
        }
        HeroPanel()
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(19.dp)).background(CarbonRaised).padding(15.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(Modifier.weight(1f)) {
                Eyebrow(if (isDefaultHome) "DESKTOP INTEGRATION  /  ACTIVE" else "DESKTOP INTEGRATION")
                Text(
                    if (isDefaultHome) "AURVYON is your Home" else "Make AURVYON your Home",
                    color = Porcelain,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 4.dp)
                )
                Text(
                    if (isDefaultHome) "Your desktop opens when you press the Home button."
                    else "Choose AURVYON in Android's system Home app confirmation.",
                    color = PorcelainMuted,
                    fontSize = 10.sp,
                    lineHeight = 14.sp,
                    modifier = Modifier.padding(top = 3.dp)
                )
            }
            if (isDefaultHome) {
                StatusChip("ACTIVE", Lime)
            } else {
                Button(
                    onClick = onSetDefaultHome,
                    colors = ButtonDefaults.buttonColors(containerColor = SignalOrange, contentColor = Carbon),
                    shape = RoundedCornerShape(11.dp)
                ) {
                    Text("Set as Home", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MetricCard(Modifier.weight(1f), "ANDROID APPS", apps.size.toString(), "Ready to launch", SignalOrange)
            MetricCard(Modifier.weight(1f), "LINUX SYSTEM", if (linux.status == LinuxInstallStatus.NOT_INSTALLED) "PENDING" else "CHECK", "Debian 13 ARM64", ElectricBlue)
            MetricCard(Modifier.weight(1f), "MEMORY", if (device.totalMemoryMb > 0) (device.availableMemoryMb / 1024L).toString() + " GB" else "—", "Currently available", Lime)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column {
                Eyebrow("YOUR APPLICATIONS")
                Text("Quick launch", color = Porcelain, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            }
            Text("VIEW ALL  ↗", color = Lime, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp, modifier = Modifier.clickable(onClick = onShowApps).padding(8.dp))
        }
        if (apps.isEmpty()) {
            EmptyPanel("Your launch space is clear.", "Installable Android apps will appear here when the catalogue finishes scanning.")
        } else {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(apps.take(8), key = { it.packageName }) { app ->
                    AppTile(app, { onOpenApp(app) }, 112.dp)
                }
            }
        }
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(CarbonRaised).padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(36.dp).clip(RoundedCornerShape(11.dp)).background(Lavender), contentAlignment = Alignment.Center) {
                Text("A", color = Carbon, fontWeight = FontWeight.Black, fontSize = 20.sp)
            }
            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                Text("One desktop. Two app worlds.", color = Porcelain, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                Text("Android-native now. Debian userspace is the next runtime milestone.", color = PorcelainMuted, fontSize = 10.sp)
            }
            Text("01", color = SignalOrange, fontWeight = FontWeight.Black, fontSize = 17.sp)
        }
    }
}

@Composable
private fun HeroPanel() {
    Box(Modifier.fillMaxWidth().height(205.dp).clip(RoundedCornerShape(24.dp)).background(ElectricBlue)) {
        Box(Modifier.align(Alignment.CenterEnd).padding(end = 26.dp).size(150.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.08f)))
        Box(Modifier.align(Alignment.CenterEnd).padding(end = 55.dp).size(92.dp).clip(RoundedCornerShape(26.dp)).background(SignalOrange))
        Box(Modifier.align(Alignment.CenterEnd).padding(end = 88.dp).size(42.dp).clip(CircleShape).background(Lime))
        Column(Modifier.fillMaxHeight().fillMaxWidth(0.72f).padding(22.dp), verticalArrangement = Arrangement.SpaceBetween) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(color = Carbon, shape = RoundedCornerShape(5.dp)) {
                    Text("A / 001", color = Lime, fontSize = 9.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp))
                }
                Text("  THE NEW DESKTOP", color = Porcelain, fontSize = 9.sp, letterSpacing = 1.2.sp, fontWeight = FontWeight.Bold)
            }
            Column {
                Text("Your space.\nReconfigured.", color = Porcelain, fontSize = 27.sp, lineHeight = 30.sp, fontWeight = FontWeight.Black, letterSpacing = (-0.6).sp)
                Text("A new dimension of computing.", color = Porcelain.copy(alpha = 0.85f), fontSize = 11.sp, modifier = Modifier.padding(top = 8.dp))
            }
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
private fun LinuxPage(snapshot: LinuxRuntimeSnapshot, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        PageHeading("SECOND APP ECOSYSTEM  /  LINUX", "Linux system", "Debian 13 ARM64, hosted beside Android.")
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(CarbonRaised).padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(58.dp).clip(RoundedCornerShape(18.dp)).background(PanelSoft), contentAlignment = Alignment.Center) {
                Icon(
                    painter = painterResource(R.drawable.ic_terminal),
                    contentDescription = "Linux terminal",
                    tint = Lavender,
                    modifier = Modifier.size(28.dp)
                )
            }
            Column(Modifier.weight(1f).padding(start = 14.dp)) {
                Eyebrow("DEBIAN 13  /  ARM64")
                Text(snapshot.title, color = Porcelain, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                Text(snapshot.detail, color = PorcelainMuted, fontSize = 11.sp, lineHeight = 16.sp, modifier = Modifier.padding(top = 5.dp))
            }
            StatusChip(if (snapshot.status == LinuxInstallStatus.NOT_INSTALLED) "NOT INSTALLED" else "INCOMPLETE", Warning)
        }
        SectionLabel("INSTALLATION ROADMAP")
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Panel).padding(17.dp), verticalArrangement = Arrangement.spacedBy(15.dp)) {
            RuntimeStep("01", "Verify Debian root filesystem", "Signed manifest, archive paths and hashes")
            RuntimeStep("02", "Create your Linux account", "A normal user and home directory; root is not the default session")
            RuntimeStep("03", "Start PRoot userspace", "Capability checks and a user-space process supervisor")
            RuntimeStep("04", "Connect Linux applications", "Display backend and unified app launcher")
        }
        SectionLabel("DEFAULT SESSION POLICY")
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Panel).padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(Lime), contentAlignment = Alignment.Center) {
                Text("✓", color = Carbon, fontSize = 19.sp, fontWeight = FontWeight.Black)
            }
            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                Text("A named, unprivileged user", color = Porcelain, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Text("First-run setup must create the account. The normal session will refuse to start as root.", color = PorcelainMuted, fontSize = 10.sp, lineHeight = 15.sp, modifier = Modifier.padding(top = 4.dp))
            }
        }
        Text("This screen is the runtime control surface, not proof that Linux is installed. The installer and PRoot backend are still under development.", color = Steel, fontSize = 10.sp, lineHeight = 15.sp)
    }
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
    onRefreshApps: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        PageHeading("PREFERENCES  /  SYSTEM", "Control", "The host is Android. AURVYON shapes the workspace around it.")
        SectionLabel("WORKSPACE")
        SettingRow("Compact application grid", "Use smaller tiles in the application catalogue.", compactGrid, onCompactGridChange)
        SettingRow("Show system applications", "Include launcher-visible Android system apps in the catalogue.", showSystemApps, onShowSystemAppsChange)
        OutlinedButton(onClick = onRefreshApps, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(13.dp)) {
            Text("Refresh Android app catalogue", fontSize = 11.sp, fontWeight = FontWeight.Bold)
        }
        SectionLabel("DEVICE DIAGNOSTICS")
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Panel).padding(17.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
            DiagnosticLine("Device", device.manufacturerAndModel)
            DiagnosticLine("Android", device.androidRelease + "  /  API " + device.apiLevel)
            DiagnosticLine("Primary ABI", device.architecture)
            DiagnosticLine("Physical memory", if (device.totalMemoryMb > 0) (device.totalMemoryMb / 1024L).toString() + " GB" else "Unavailable")
            DiagnosticLine("Available memory", if (device.availableMemoryMb > 0) (device.availableMemoryMb / 1024L).toString() + " GB" else "Unavailable")
            DiagnosticLine("Launcher-visible apps", appCount.toString())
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
