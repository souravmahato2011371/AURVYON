package com.aurvyon.os.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aurvyon.os.R
import com.aurvyon.os.ui.theme.Carbon
import com.aurvyon.os.ui.theme.ElectricBlue
import com.aurvyon.os.ui.theme.Lime
import com.aurvyon.os.ui.theme.Panel
import com.aurvyon.os.ui.theme.PanelSoft
import com.aurvyon.os.ui.theme.Porcelain
import com.aurvyon.os.ui.theme.PorcelainMuted
import com.aurvyon.os.ui.theme.SignalOrange
import com.aurvyon.os.ui.theme.Steel

enum class DeskSection(val title: String, val iconRes: Int) {
    WORKSPACE("Workspace", R.drawable.ic_home),
    APPLICATIONS("Apps", R.drawable.ic_applications),
    LINUX("Linux", R.drawable.ic_terminal),
    WINDOWS("Windows apps", R.drawable.ic_computer),
    FILES("Files", R.drawable.ic_files),
    CONTROL("Settings", R.drawable.ic_settings)
}

private val primaryNavigationSections = listOf(DeskSection.LINUX, DeskSection.APPLICATIONS, DeskSection.CONTROL)

private fun DeskSection.shortTitle(): String = when (this) {
    DeskSection.WORKSPACE -> "Home"
    DeskSection.APPLICATIONS -> "Apps"
    DeskSection.LINUX -> "Linux"
    DeskSection.WINDOWS -> "Windows"
    DeskSection.FILES -> "Files"
    DeskSection.CONTROL -> "Settings"
}

@Composable
fun Sidebar(selected: DeskSection, onSelect: (DeskSection) -> Unit) {
    Column(
        Modifier.width(224.dp).fillMaxHeight()
            .clip(RoundedCornerShape(22.dp)).background(Panel)
            .padding(horizontal = 13.dp, vertical = 15.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            BrandMark(Modifier.size(43.dp))
            Column(Modifier.padding(start = 10.dp)) {
                Text("AURVYON", color = Porcelain, fontSize = 17.sp,
                    fontWeight = FontWeight.Black, letterSpacing = 1.3.sp)
                Text("OPERATING ENVIRONMENT", color = Steel, fontSize = 7.sp,
                    letterSpacing = 1.05.sp, fontWeight = FontWeight.Bold)
            }
        }
        Spacer(Modifier.height(27.dp))
        Text("WORKSPACE", color = Steel, fontSize = 8.sp, fontWeight = FontWeight.Bold,
            letterSpacing = 1.8.sp, modifier = Modifier.padding(start = 9.dp, bottom = 8.dp))
        primaryNavigationSections.forEach { section ->
            NavigationItem(section, selected == section) { onSelect(section) }
        }
        Spacer(Modifier.weight(1f))
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                .background(Carbon).padding(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(7.dp).clip(RoundedCornerShape(3.dp)).background(Lime))
                Text("  ISOLATED LINUX RUNTIME", color = Porcelain, fontSize = 8.sp,
                    fontWeight = FontWeight.Bold, letterSpacing = 0.45.sp)
            }
            Text("Android remains the host. Debian runs in its own userspace.",
                color = PorcelainMuted, fontSize = 9.sp, lineHeight = 14.sp,
                modifier = Modifier.padding(top = 7.dp))
        }
        Text("AURVYON  /  ARM64", color = Steel, fontSize = 8.sp,
            letterSpacing = 1.sp, modifier = Modifier.padding(start = 4.dp, top = 12.dp))
    }
}

@Composable
private fun NavigationItem(section: DeskSection, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 2.dp)
            .clip(RoundedCornerShape(11.dp))
            .background(if (selected) ElectricBlue else Panel)
            .clickable(onClick = onClick)
            .padding(horizontal = 11.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(29.dp).clip(RoundedCornerShape(8.dp))
                .background(if (selected) Porcelain.copy(alpha = 0.12f) else PanelSoft),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(section.iconRes),
                contentDescription = section.title,
                tint = if (selected) Lime else SignalOrange,
                modifier = Modifier.size(16.dp)
            )
        }
        Text(
            section.title,
            color = if (selected) Porcelain else PorcelainMuted,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            modifier = Modifier.padding(start = 11.dp)
        )
        if (selected) {
            Spacer(Modifier.weight(1f))
            Box(Modifier.size(5.dp).clip(RoundedCornerShape(3.dp)).background(Lime))
        }
    }
}

@Composable
fun CompactNavigationRail(selected: DeskSection, onSelect: (DeskSection) -> Unit) {
    Column(
        Modifier.width(70.dp).fillMaxHeight().clip(RoundedCornerShape(18.dp))
            .background(Panel).padding(horizontal = 6.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        BrandMark(Modifier.padding(bottom = 9.dp).size(36.dp))
        primaryNavigationSections.forEach { section ->
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(11.dp))
                    .background(if (selected == section) ElectricBlue else Panel)
                    .clickable { onSelect(section) }.padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Icon(
                    painter = painterResource(section.iconRes),
                    contentDescription = section.title,
                    tint = if (selected == section) Lime else PorcelainMuted,
                    modifier = Modifier.size(18.dp)
                )
                Text(section.shortTitle(), color = if (selected == section) Porcelain else Steel,
                    fontSize = 7.sp, fontWeight = if (selected == section) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1)
            }
        }
    }
}

@Composable
fun PortraitNavigation(selected: DeskSection, onSelect: (DeskSection) -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Carbon)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        primaryNavigationSections.forEach { section ->
            Row(
                Modifier.weight(1f).clip(RoundedCornerShape(10.dp))
                    .background(if (selected == section) ElectricBlue else Carbon)
                    .clickable { onSelect(section) }
                    .padding(horizontal = 5.dp, vertical = 11.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    painter = painterResource(section.iconRes),
                    contentDescription = section.title,
                    tint = if (selected == section) Lime else PorcelainMuted,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    section.shortTitle(),
                    color = if (selected == section) Porcelain else PorcelainMuted,
                    fontSize = 10.sp,
                    fontWeight = if (selected == section) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1,
                    modifier = Modifier.padding(start = 5.dp)
                )
            }
        }
    }
}

@Composable
fun BottomNavigation(selected: DeskSection, onSelect: (DeskSection) -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(15.dp)).background(Panel)
            .padding(horizontal = 4.dp, vertical = 5.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        primaryNavigationSections.forEach { section ->
            Column(
                Modifier.weight(1f).clip(RoundedCornerShape(10.dp))
                    .background(if (selected == section) ElectricBlue else Panel)
                    .clickable { onSelect(section) }
                    .padding(horizontal = 1.dp, vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Icon(
                    painter = painterResource(section.iconRes),
                    contentDescription = section.title,
                    tint = if (selected == section) Lime else PorcelainMuted,
                    modifier = Modifier.size(17.dp)
                )
                Text(
                    section.shortTitle(),
                    color = if (selected == section) Porcelain else Steel,
                    fontSize = 7.sp,
                    fontWeight = if (selected == section) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1, softWrap = false, overflow = TextOverflow.Clip
                )
            }
        }
    }
}
