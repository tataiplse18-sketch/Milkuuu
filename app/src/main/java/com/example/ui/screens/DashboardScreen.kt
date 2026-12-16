package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AddShoppingCart
import androidx.compose.material.icons.rounded.CurrencyRupee
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.LocalDrink
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.BillingModel
import com.example.domain.model.DeliveryShift
import com.example.domain.model.DeliveryType
import com.example.domain.model.LedgerEngine
import com.example.ui.components.BentoStatCard
import com.example.ui.components.GlassCard
import com.example.ui.components.ProgressRing
import com.example.ui.theme.AmberSoft
import com.example.ui.theme.AmberText
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.BrightEmerald
import com.example.ui.theme.DeepEmerald
import com.example.ui.theme.MintEmerald
import com.example.ui.theme.RedDanger
import com.example.ui.theme.RedSoft
import com.example.ui.theme.RedText
import com.example.ui.theme.RichEmerald
import com.example.ui.theme.TabularStyle
import com.example.ui.theme.TealAccent
import com.example.ui.viewmodel.DairyUiState

@Composable
fun DashboardScreen(
    uiState: DairyUiState,
    onGoDelivery: () -> Unit,
    onGoPayments: () -> Unit,
    onGoAddCustomer: () -> Unit,
    onGoStock: () -> Unit,
    onGoCustomers: () -> Unit,
    onGoExpenses: () -> Unit,
    onGoReports: () -> Unit,
    onLoadDemoData: () -> Unit,
) {
    val today = remember { LedgerEngine.todayIso() }
    val currentMonth = remember { LedgerEngine.currentYearMonth() }

    val activeCustomers = uiState.activeCustomers
    val todayDeliveries = remember(uiState.deliveries, today) {
        uiState.deliveries.filter {
            it.date == today &&
                it.delivered &&
                (it.typeEnum == DeliveryType.REGULAR || it.typeEnum == DeliveryType.EXTRA)
        }
    }

    val morningExpected = remember(activeCustomers, today) {
        activeCustomers.filter {
            it.scheduleEnum.includesShift(DeliveryShift.MORNING) &&
                (it.startDate.isBlank() || it.startDate <= today)
        }
    }
    val eveningExpected = remember(activeCustomers, today) {
        activeCustomers.filter {
            it.scheduleEnum.includesShift(DeliveryShift.EVENING) &&
                (it.startDate.isBlank() || it.startDate <= today)
        }
    }

    val morningDeliveredIds = remember(todayDeliveries) {
        todayDeliveries.filter { it.shiftEnum == DeliveryShift.MORNING }.map { it.customerId }.toSet()
    }
    val eveningDeliveredIds = remember(todayDeliveries) {
        todayDeliveries.filter { it.shiftEnum == DeliveryShift.EVENING }.map { it.customerId }.toSet()
    }

    val morningDoneCount = morningExpected.count { it.id in morningDeliveredIds }
    val eveningDoneCount = eveningExpected.count { it.id in eveningDeliveredIds }
    val totalSlots = morningExpected.size + eveningExpected.size
    val totalDoneSlots = morningDoneCount + eveningDoneCount

    val expectedLitersToday = remember(morningExpected, eveningExpected) {
        LedgerEngine.round2(
            morningExpected.sumOf { it.dailyQuantity } + eveningExpected.sumOf { it.dailyQuantity }
        )
    }
    val deliveredLitersToday = remember(todayDeliveries) {
        LedgerEngine.round2(todayDeliveries.sumOf { it.quantity })
    }
    val morningLiters = remember(todayDeliveries) {
        LedgerEngine.round2(todayDeliveries.filter { it.shiftEnum == DeliveryShift.MORNING }.sumOf { it.quantity })
    }
    val eveningLiters = remember(todayDeliveries) {
        LedgerEngine.round2(todayDeliveries.filter { it.shiftEnum == DeliveryShift.EVENING }.sumOf { it.quantity })
    }

    val progressFraction = if (totalSlots > 0) totalDoneSlots.toFloat() / totalSlots.toFloat() else 0f

    val todayInventory = uiState.inventoryDays.firstOrNull { it.date == today }
    val stockSummary = remember(today, todayInventory, uiState.deliveries) {
        LedgerEngine.calculateStockSummary(today, todayInventory, uiState.deliveries)
    }

    val totalUdhar = remember(uiState.nonDeletedCustomers, uiState.balances) {
        LedgerEngine.round2(
            uiState.nonDeletedCustomers
                .filter { it.billingEnum == BillingModel.POSTPAID }
                .sumOf { uiState.balances[it.id]?.totalOutstanding ?: 0.0 }
        )
    }
    val totalWallet = remember(uiState.nonDeletedCustomers, uiState.balances) {
        LedgerEngine.round2(
            uiState.nonDeletedCustomers
                .filter { it.billingEnum == BillingModel.PREPAID }
                .sumOf { uiState.balances[it.id]?.walletBalance ?: 0.0 }
        )
    }

    val monthlySummary = remember(currentMonth, uiState.deliveries, uiState.payments, uiState.expenses) {
        LedgerEngine.calculateMonthlySummary(currentMonth, uiState.deliveries, uiState.payments, uiState.expenses)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("dashboard_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        item {
            Column(
                modifier = Modifier.widthIn(max = 700.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Greeting Header
                Column {
                    Text(
                        text = "${LedgerEngine.greetingHinglish()}, ${uiState.profile.ownerName.ifBlank { uiState.profile.dairyName }}",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = "${LedgerEngine.formatDateDisplay(today)} • ${activeCustomers.size} active grahak",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                // Stock Shortage Warning Banner
                if (stockSummary.hasShortageWarning) {
                    Surface(
                        color = RedSoft,
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, RedDanger.copy(alpha = 0.45f)),
                        onClick = onGoStock,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.WarningAmber,
                                contentDescription = "Stock warning",
                                tint = RedDanger,
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Stock Alert: Delivery collection se zyada hai!",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = RedText,
                                )
                                Text(
                                    text = "Collection ${LedgerEngine.formatLiters(stockSummary.totalCollected)} vs Diya gaya ${LedgerEngine.formatLiters(stockSummary.totalDelivered)}. Stock check karein.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = RedText,
                                )
                            }
                        }
                    }
                }

                // Hero Card with Progress Ring & Subah/Shaam Split
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(
                            Brush.linearGradient(
                                colors = listOf(DeepEmerald, RichEmerald, TealAccent)
                            )
                        )
                        .padding(18.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = "Aaj ki Delivery",
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White,
                            )
                            Text(
                                text = "${LedgerEngine.formatLiters(deliveredLitersToday)} / ${LedgerEngine.formatLiters(expectedLitersToday)}",
                                style = MaterialTheme.typography.headlineMedium.merge(TabularStyle),
                                color = MintEmerald,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Surface(
                                    color = Color.White.copy(alpha = 0.14f),
                                    shape = RoundedCornerShape(10.dp),
                                ) {
                                    Text(
                                        text = "Subah: $morningDoneCount/${morningExpected.size} (${LedgerEngine.formatLiters(morningLiters)})",
                                        style = MaterialTheme.typography.labelSmall.merge(TabularStyle),
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                    )
                                }
                            }
                            Surface(
                                color = Color.White.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(10.dp),
                            ) {
                                Text(
                                    text = "Shaam: $eveningDoneCount/${eveningExpected.size} (${LedgerEngine.formatLiters(eveningLiters)})",
                                    style = MaterialTheme.typography.labelSmall.merge(TabularStyle),
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                )
                            }
                        }

                        ProgressRing(
                            progress = progressFraction,
                            size = 96.dp,
                            strokeWidth = 10.dp,
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "${(progressFraction * 100).toInt()}%",
                                    style = MaterialTheme.typography.titleLarge.merge(TabularStyle),
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                )
                                Text(
                                    text = "$totalDoneSlots/$totalSlots",
                                    style = MaterialTheme.typography.labelSmall.merge(TabularStyle),
                                    color = MintEmerald,
                                )
                            }
                        }
                    }
                }

                // Quick Actions Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Button(
                        onClick = onGoDelivery,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = DeepEmerald,
                            contentColor = Color.White,
                        ),
                        shape = RoundedCornerShape(16.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                        modifier = Modifier
                            .weight(1.2f)
                            .height(50.dp)
                            .testTag("quick_mark_delivery"),
                    ) {
                        Icon(Icons.Rounded.LocalDrink, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(6.dp))
                        Text("Delivery Mark", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onGoPayments,
                        shape = RoundedCornerShape(16.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("quick_add_payment"),
                    ) {
                        Icon(Icons.Rounded.Payments, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(4.dp))
                        Text("Jama", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onGoAddCustomer,
                        shape = RoundedCornerShape(16.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("quick_add_customer"),
                    ) {
                        Icon(Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(4.dp))
                        Text("Grahak", maxLines = 1)
                    }
                }

                // First-run onboarding helper if no customers yet
                if (uiState.nonDeletedCustomers.isEmpty()) {
                    GlassCard {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = "Shuruat Karein",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = "Apne pehle doodh grahak add karein ya test karne ke liye sample demo data load karein.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(
                                    onClick = onGoAddCustomer,
                                    colors = ButtonDefaults.buttonColors(containerColor = DeepEmerald),
                                    modifier = Modifier.height(48.dp),
                                ) {
                                    Text("+ Pehla Grahak")
                                }
                                OutlinedButton(
                                    onClick = onLoadDemoData,
                                    modifier = Modifier.height(48.dp),
                                ) {
                                    Text("Demo Data Load")
                                }
                            }
                        }
                    }
                }

                // 8 Bento Stat Cards (2 columns x 4 rows)
                Text(
                    text = "Aaj aur Is Mahine ka Hisab",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    BentoStatCard(
                        title = "Aaj Collection",
                        value = LedgerEngine.formatLiters(stockSummary.totalCollected),
                        subtitle = "Subah ${LedgerEngine.formatLiters(stockSummary.morningCollected)} • Shaam ${LedgerEngine.formatLiters(stockSummary.eveningCollected)}",
                        accentColor = TealAccent,
                        icon = Icons.Rounded.Inventory2,
                        onClick = onGoStock,
                        modifier = Modifier.weight(1f),
                    )
                    BentoStatCard(
                        title = "Diya Gaya",
                        value = LedgerEngine.formatLiters(stockSummary.totalDelivered),
                        subtitle = "Aaj total delivered",
                        accentColor = BrightEmerald,
                        icon = Icons.Rounded.LocalDrink,
                        onClick = onGoDelivery,
                        modifier = Modifier.weight(1f),
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    BentoStatCard(
                        title = "Bacha Stock",
                        value = LedgerEngine.formatLiters(stockSummary.remaining),
                        subtitle = if (stockSummary.hasShortageWarning) "Stock kam pad gaya!" else "Available milk",
                        accentColor = if (stockSummary.hasShortageWarning) RedDanger else DeepEmerald,
                        icon = Icons.Rounded.AddShoppingCart,
                        onClick = onGoStock,
                        modifier = Modifier.weight(1f),
                    )
                    BentoStatCard(
                        title = "Kul Udhar",
                        value = LedgerEngine.formatInr(totalUdhar),
                        subtitle = "Postpaid baaki",
                        accentColor = if (totalUdhar > 0) RedDanger else DeepEmerald,
                        icon = Icons.Rounded.CurrencyRupee,
                        onClick = onGoCustomers,
                        modifier = Modifier.weight(1f),
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    BentoStatCard(
                        title = "Kul Wallet",
                        value = LedgerEngine.formatInr(totalWallet),
                        subtitle = "Prepaid jama",
                        accentColor = if (totalWallet < 0) RedDanger else TealAccent,
                        icon = Icons.Rounded.AccountBalanceWallet,
                        onClick = onGoCustomers,
                        modifier = Modifier.weight(1f),
                    )
                    BentoStatCard(
                        title = "Mahine Ki Kamai",
                        value = LedgerEngine.formatInr(monthlySummary.revenue),
                        subtitle = "${LedgerEngine.formatLiters(monthlySummary.totalLiters)} milk billed",
                        accentColor = DeepEmerald,
                        icon = Icons.Rounded.TrendingUp,
                        onClick = onGoReports,
                        modifier = Modifier.weight(1f),
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    BentoStatCard(
                        title = "Mahine Ka Kharcha",
                        value = LedgerEngine.formatInr(monthlySummary.expenses),
                        subtitle = "Chara, fuel, salary",
                        accentColor = AmberText,
                        icon = Icons.Rounded.ReceiptLong,
                        onClick = onGoExpenses,
                        modifier = Modifier.weight(1f),
                    )
                    BentoStatCard(
                        title = "Munafa (Profit)",
                        value = LedgerEngine.formatInr(monthlySummary.profit),
                        subtitle = "Kamai − Kharcha",
                        accentColor = if (monthlySummary.profit >= 0) DeepEmerald else RedDanger,
                        icon = Icons.Rounded.Payments,
                        onClick = onGoReports,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}
