package com.aurvyon.os.ui

import android.app.role.RoleManager
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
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
import com.aurvyon.os.runtime.LinuxRuntimeManager
import com.aurvyon.os.runtime.LinuxRuntimeSnapshot
import com.aurvyon.os.ui.theme.Carbon
import com.aurvyon.os.ui.theme.Panel
import com.aurvyon.os.ui.theme.Porcelain
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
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
    var selectedSection by rememberSaveable { mutableStateOf(DeskSection.WORKSPACE) }
    var launchableApps by remember { mutableStateOf<List<LaunchableApp>>(emptyList()) }
    var loadingApps by remember { mutableStateOf(true) }
    var appLoadError by remember { mutableStateOf<String?>(null) }
    var refreshCounter by remember { mutableIntStateOf(0) }
    var showSystemApps by rememberSaveable { mutableStateOf(false) }
    var compactGrid by rememberSaveable { mutableStateOf(false) }

    val deviceSnapshot = remember { DeviceDiagnostics.read(context) }
    val linuxSnapshot = remember { LinuxRuntimeManager.inspect(context.filesDir) }
    var sharedFolderUri by remember {
        mutableStateOf(context.getSharedPreferences("aurvyon_preferences", 0).getString("shared_folder_uri", null))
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

    BoxWithConstraints(Modifier.fillMaxSize().background(Carbon).padding(10.dp)) {
        val desktopLayout = maxWidth >= 820.dp
        if (desktopLayout) {
            Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Sidebar(selectedSection) { selectedSection = it }
                Column(
                    Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(26.dp))
                        .background(Panel).padding(horizontal = 22.dp, vertical = 16.dp)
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
                        sharedFolderUri = sharedFolderUri,
                        compactGrid = compactGrid,
                        showSystemApps = showSystemApps,
                        isDefaultHome = isDefaultHome,
                        onSetDefaultHome = ::requestHomeRole,
                        onOpenApp = ::openAndroidApp,
                        onRefreshApps = { refreshCounter++ },
                        onShowApps = { selectedSection = DeskSection.APPLICATIONS },
                        onPickFolder = { folderPicker.launch(null) },
                        onCompactGridChange = { compactGrid = it },
                        onShowSystemAppsChange = { showSystemApps = it },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        } else {
            Column(Modifier.fillMaxSize().clip(RoundedCornerShape(23.dp)).background(Panel).padding(horizontal = 14.dp, vertical = 12.dp)) {
                TopBar(deviceSnapshot, compact = true)
                PageContent(
                    section = selectedSection,
                    apps = visibleApps,
                    allAppCount = launchableApps.size,
                    loadingApps = loadingApps,
                    appLoadError = appLoadError,
                    deviceSnapshot = deviceSnapshot,
                    linuxSnapshot = linuxSnapshot,
                    sharedFolderUri = sharedFolderUri,
                    compactGrid = compactGrid,
                    showSystemApps = showSystemApps,
                    isDefaultHome = isDefaultHome,
                    onSetDefaultHome = ::requestHomeRole,
                    onOpenApp = ::openAndroidApp,
                    onRefreshApps = { refreshCounter++ },
                    onShowApps = { selectedSection = DeskSection.APPLICATIONS },
                    onPickFolder = { folderPicker.launch(null) },
                    onCompactGridChange = { compactGrid = it },
                    onShowSystemAppsChange = { showSystemApps = it },
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.padding(top = 8.dp))
                BottomNavigation(selectedSection) { selectedSection = it }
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
