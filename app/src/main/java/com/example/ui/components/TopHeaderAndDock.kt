package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.FormatListBulleted
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.TrackChanges
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.AppDestination
import com.example.ui.theme.LimeAccent
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceHigh
import com.example.ui.theme.TextOnLime
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary

@Composable
fun StickyTopHeader(
    title: String,
    syncLabel: String,
    isProMode: Boolean,
    showBackButton: Boolean,
    onBack: () -> Unit,
    onToggleProMode: () -> Unit,
    onLockApp: () -> Unit,
    onExportBackup: () -> Unit,
    onLoadDemo: () -> Unit,
    onResetDemo: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(ObsidianBg.copy(alpha = 0.94f))
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Left round back button (48.dp touch target)
            Surface(
                shape = CircleShape,
                color = ObsidianSurface,
                modifier = Modifier
                    .size(48.dp)
                    .border(1.dp, ObsidianBorder, CircleShape)
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("header_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = if (showBackButton) "Kembali" else "Ke Analitik",
                        tint = if (showBackButton) TextPrimary else TextSecondary
                    )
                }
            }

            // Center title + sync status pill
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(2.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(100.dp))
                        .background(ObsidianSurface)
                        .border(1.dp, ObsidianBorder, RoundedCornerShape(100.dp))
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Icon(
                        imageVector = if (syncLabel.startsWith("Tersinkron")) Icons.Default.CheckCircle else Icons.Default.CloudOff,
                        contentDescription = null,
                        tint = if (syncLabel.startsWith("Tersinkron")) LimeAccent else TextSecondary,
                        modifier = Modifier.size(11.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "$syncLabel · ${if (isProMode) "Mode Pro" else "Harian"}",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = if (isProMode) LimeAccent else TextSecondary
                    )
                }
            }

            // Right round overflow button
            Box {
                Surface(
                    shape = CircleShape,
                    color = ObsidianSurface,
                    modifier = Modifier
                        .size(48.dp)
                        .border(1.dp, ObsidianBorder, CircleShape)
                ) {
                    IconButton(
                        onClick = { menuExpanded = true },
                        modifier = Modifier.testTag("header_more_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.MoreHoriz,
                            contentDescription = "Aksi Cepat",
                            tint = TextPrimary
                        )
                    }
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                    modifier = Modifier
                        .background(ObsidianSurfaceHigh)
                        .border(1.dp, ObsidianBorder, RoundedCornerShape(12.dp))
                ) {
                    DropdownMenuItem(
                        text = { Text(if (isProMode) "Beralih ke Mode Harian" else "Aktifkan Mode Pro / Kekayaan", color = LimeAccent) },
                        onClick = { menuExpanded = false; onToggleProMode() }
                    )
                    DropdownMenuItem(
                        text = { Text("Kunci Layar (PIN)", color = TextPrimary) },
                        onClick = { menuExpanded = false; onLockApp() }
                    )
                    DropdownMenuItem(
                        text = { Text("Ekspor Backup JSON", color = TextPrimary) },
                        onClick = { menuExpanded = false; onExportBackup() }
                    )
                    DropdownMenuItem(
                        text = { Text("Muat Ulang Data Demo", color = TextPrimary) },
                        onClick = { menuExpanded = false; onLoadDemo() }
                    )
                    DropdownMenuItem(
                        text = { Text("Hapus Semua Data Demo", color = MaterialTheme.colorScheme.error) },
                        onClick = { menuExpanded = false; onResetDemo() }
                    )
                }
            }
        }
    }
}

@Composable
fun FloatingBottomDock(
    current: AppDestination,
    onSelect: (AppDestination) -> Unit,
    onQuickAdd: () -> Unit,
    onOpenMenu: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(36.dp),
            color = ObsidianSurfaceHigh.copy(alpha = 0.94f),
            tonalElevation = 8.dp,
            modifier = Modifier
                .shadow(20.dp, RoundedCornerShape(36.dp), ambientColor = Color.Black, spotColor = Color.Black)
                .border(1.dp, ObsidianBorder.copy(alpha = 0.9f), RoundedCornerShape(36.dp))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                DockIconButton(
                    icon = Icons.Default.Home,
                    label = "Analitik",
                    selected = current is AppDestination.Analytics,
                    tag = "dock_analytics",
                    onClick = { onSelect(AppDestination.Analytics) }
                )
                DockIconButton(
                    icon = Icons.Default.FormatListBulleted,
                    label = "Transaksi",
                    selected = current is AppDestination.Transactions,
                    tag = "dock_transactions",
                    onClick = { onSelect(AppDestination.Transactions) }
                )

                // Center Lime FAB "+"
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(listOf(LimeAccent, Color(0xFFB3EA4B)))
                        )
                        .clickable { onQuickAdd() }
                        .testTag("dock_quick_add"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Tambah Transaksi",
                        tint = TextOnLime,
                        modifier = Modifier.size(26.dp)
                    )
                }

                DockIconButton(
                    icon = Icons.Default.TrackChanges,
                    label = "Tabungan",
                    selected = current is AppDestination.SavingsInvest,
                    tag = "dock_savings",
                    onClick = { onSelect(AppDestination.SavingsInvest) }
                )
                DockIconButton(
                    icon = Icons.Default.Menu,
                    label = "Menu",
                    selected = !current.isPrimaryDock,
                    tag = "dock_menu",
                    onClick = onOpenMenu
                )
            }
        }
    }
}

@Composable
private fun DockIconButton(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    tag: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(if (selected) LimeAccent.copy(alpha = 0.14f) else Color.Transparent)
            .clickable { onClick() }
            .testTag(tag),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (selected) LimeAccent else TextTertiary,
            modifier = Modifier.size(23.dp)
        )
    }
}

@Composable
fun DesktopNavigationRail(
    current: AppDestination,
    isProMode: Boolean,
    onSelect: (AppDestination) -> Unit,
    onQuickAdd: () -> Unit,
    onOpenMenu: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .width(88.dp)
            .background(ObsidianSurface)
            .border(width = 1.dp, color = ObsidianBorder, shape = RoundedCornerShape(topEnd = 0.dp, bottomEnd = 0.dp))
            .navigationBarsPadding()
            .padding(vertical = 16.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Brand pill
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(LimeAccent.copy(alpha = 0.14f))
                .border(1.dp, LimeAccent.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                .padding(horizontal = 8.dp, vertical = 6.dp)
        ) {
            Text(
                text = "NK",
                style = MaterialTheme.typography.titleSmall,
                color = LimeAccent,
                fontWeight = FontWeight.Bold
            )
        }

        // Primary Add button
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(Brush.linearGradient(listOf(LimeAccent, Color(0xFFB3EA4B))))
                .clickable { onQuickAdd() }
                .testTag("rail_quick_add"),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.Add, contentDescription = "Tambah Transaksi", tint = TextOnLime, modifier = Modifier.size(24.dp))
        }

        Spacer(Modifier.height(6.dp))

        RailItem(Icons.Default.Home, "Analitik", current is AppDestination.Analytics, "rail_analytics") { onSelect(AppDestination.Analytics) }
        RailItem(Icons.Default.FormatListBulleted, "Transaksi", current is AppDestination.Transactions, "rail_transactions") { onSelect(AppDestination.Transactions) }
        RailItem(Icons.Default.TrackChanges, "Tabungan", current is AppDestination.SavingsInvest, "rail_savings") { onSelect(AppDestination.SavingsInvest) }
        RailItem(Icons.Default.Menu, "Menu", !current.isPrimaryDock, "rail_menu", onOpenMenu)

        Spacer(Modifier.weight(1f))

        Text(
            text = if (isProMode) "PRO" else "LITE",
            style = MaterialTheme.typography.labelSmall,
            color = if (isProMode) LimeAccent else TextTertiary,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun RailItem(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    tag: String,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .width(72.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(if (selected) LimeAccent.copy(alpha = 0.14f) else Color.Transparent)
            .clickable { onClick() }
            .padding(vertical = 8.dp)
            .testTag(tag),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (selected) LimeAccent else TextTertiary,
            modifier = Modifier.size(22.dp)
        )
        Spacer(Modifier.height(3.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = if (selected) LimeAccent else TextSecondary,
            maxLines = 1
        )
    }
}

