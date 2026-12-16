package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.components.GlassCard
import com.example.ui.theme.AmberText
import com.example.ui.theme.DeepEmerald
import com.example.ui.theme.TealAccent

@Composable
fun MoreMenuScreen(
    onOpenStock: () -> Unit,
    onOpenExpenses: () -> Unit,
    onOpenReports: () -> Unit,
    onOpenLedger: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("more_menu_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        item {
            Column(
                modifier = Modifier.widthIn(max = 700.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text("Aur Suvidhayein", style = MaterialTheme.typography.headlineSmall)

                MoreRowCard(
                    icon = Icons.Rounded.Inventory2,
                    tint = TealAccent,
                    title = "Stock / Collection",
                    subtitle = "Subah-Shaam collection, diya gaya aur bacha doodh",
                    onClick = onOpenStock,
                    testTag = "more_stock",
                )
                MoreRowCard(
                    icon = Icons.Rounded.ReceiptLong,
                    tint = AmberText,
                    title = "Kharcha (Expenses)",
                    subtitle = "Chara, petrol, bijli, staff salary tracker",
                    onClick = onOpenExpenses,
                    testTag = "more_expenses",
                )
                MoreRowCard(
                    icon = Icons.Rounded.Assessment,
                    tint = DeepEmerald,
                    title = "Reports & Top Udhar",
                    subtitle = "Mahine ki kamai, munafa, 6-month chart aur udhar list",
                    onClick = onOpenReports,
                    testTag = "more_reports",
                )
                MoreRowCard(
                    icon = Icons.Rounded.Book,
                    tint = DeepEmerald,
                    title = "Audit Ledger Sheet",
                    subtitle = "Har delivery, payment aur adjustment ka pakka proof",
                    onClick = onOpenLedger,
                    testTag = "more_ledger",
                )
                MoreRowCard(
                    icon = Icons.Rounded.Settings,
                    tint = TealAccent,
                    title = "Settings, Rates & Export",
                    subtitle = "Dairy info, doodh rates, CSV backup, theme aur sign out",
                    onClick = onOpenSettings,
                    testTag = "more_settings",
                )
            }
        }
    }
}

@Composable
private fun MoreRowCard(
    icon: ImageVector,
    tint: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    testTag: String,
) {
    GlassCard(
        onClick = onClick,
        modifier = Modifier.testTag(testTag),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(tint.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(24.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
