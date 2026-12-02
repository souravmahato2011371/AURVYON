package com.aurvyon.os.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import com.aurvyon.os.ui.theme.Porcelain
import com.aurvyon.os.ui.theme.PorcelainMuted
import com.aurvyon.os.ui.theme.SignalOrange
import com.aurvyon.os.ui.theme.Steel

enum class DeskSection(val title: String, val iconRes: Int) {
    WORKSPACE("Workspace", R.drawable.ic_home),
    APPLICATIONS("Applications", R.drawable.ic_applications),
    LINUX("Linux system", R.drawable.ic_terminal),
    WINDOWS("Windows apps", R.drawable.ic_computer),
    FILES("Files", R.drawable.ic_files),
    CONTROL("Control", R.drawable.ic_settings)
}

@Composable
fun Sidebar(selected: DeskSection, onSelect: (DeskSection) -> Unit) {
    Column(
        Modifier.width(218.dp).fillMaxHeight().clip(RoundedCornerShape(26.dp))
            .background(Panel).padding(15.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            BrandMark(Modifier.size(42.dp))
            Column(Modifier.padding(start = 10.dp)) {
                Text("AURVYON", color = Porcelain, fontSize = 17.sp, fontWeight = FontWeight.Black, letterSpacing = 1.3.sp)
                Text("DESKTOP ENVIRONMENT", color = Steel, fontSize = 8.sp, letterSpacing = 1.2.sp, fontWeight = FontWeight.Bold)
            }
        }
        Spacer(Modifier.height(34.dp))
        Text("YOUR SPACE", color = Steel, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.8.sp, modifier = Modifier.padding(start = 10.dp, bottom = 10.dp))
        DeskSection.entries.forEach { section ->
            NavigationItem(section, selected == section) { onSelect(section) }
        }
        Spacer(Modifier.weight(1f))
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(17.dp)).background(Carbon).padding(13.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(color = Lime, shape = RoundedCornerShape(4.dp), modifier = Modifier.size(7.dp)) {}
                Text("  ROOTLESS BY DESIGN", color = Porcelain, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.7.sp)
            }
            Text("Android stays in control. Linux runs in its own userspace.", color = PorcelainMuted, fontSize = 10.sp, lineHeight = 15.sp, modifier = Modifier.padding(top = 8.dp))
        }
        Text("AURVYON  /  BUILD 001", color = Steel, fontSize = 8.sp, letterSpacing = 1.1.sp, modifier = Modifier.padding(start = 4.dp, top = 14.dp))
    }
}

@Composable
private fun NavigationItem(section: DeskSection, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 3.dp).clip(RoundedCornerShape(14.dp))
            .background(if (selected) ElectricBlue else Panel).clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painter = painterResource(section.iconRes),
            contentDescription = section.title,
            tint = if (selected) Lime else SignalOrange,
            modifier = Modifier.size(19.dp)
        )
        Text(section.title, color = if (selected) Porcelain else PorcelainMuted, fontSize = 12.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium, modifier = Modifier.padding(start = 12.dp))
    }
}

@Composable
fun CompactNavigationRail(selected: DeskSection, onSelect: (DeskSection) -> Unit) {
    Column(
        Modifier.width(76.dp).fillMaxHeight().clip(RoundedCornerShape(20.dp))
            .background(Panel).padding(horizontal = 7.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        BrandMark(Modifier.padding(bottom = 10.dp).size(38.dp))
        DeskSection.entries.forEach { section ->
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(13.dp))
                    .background(if (selected == section) ElectricBlue else Panel)
                    .clickable { onSelect(section) }.padding(vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    painter = painterResource(section.iconRes),
                    contentDescription = section.title,
                    tint = if (selected == section) Lime else PorcelainMuted,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    when (section) {
                        DeskSection.WORKSPACE -> "Home"
                        DeskSection.APPLICATIONS -> "Apps"
                        DeskSection.LINUX -> "Linux"
                        DeskSection.WINDOWS -> "Win"
                        DeskSection.FILES -> "Files"
                        DeskSection.CONTROL -> "More"
                    },
                    color = if (selected == section) Porcelain else Steel,
                    fontSize = 8.sp,
                    fontWeight = if (selected == section) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun BottomNavigation(selected: DeskSection, onSelect: (DeskSection) -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Panel)
            .padding(horizontal = 3.dp, vertical = 5.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        DeskSection.entries.forEach { section ->
            Column(
                Modifier.weight(1f).clip(RoundedCornerShape(12.dp))
                    .background(if (selected == section) ElectricBlue else Panel)
                    .clickable { onSelect(section) }
                    .padding(horizontal = 1.dp, vertical = 7.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Icon(
                    painter = painterResource(section.iconRes),
                    contentDescription = section.title,
                    tint = if (selected == section) Lime else PorcelainMuted,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    when (section) {
                        DeskSection.WORKSPACE -> "Home"
                        DeskSection.APPLICATIONS -> "Apps"
                        DeskSection.LINUX -> "Linux"
                        DeskSection.WINDOWS -> "Win"
                        DeskSection.FILES -> "Files"
                        DeskSection.CONTROL -> "More"
                    },
                    color = if (selected == section) Porcelain else Steel,
                    fontSize = 8.sp,
                    fontWeight = if (selected == section) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Clip
                )
            }
        }
    }
}
