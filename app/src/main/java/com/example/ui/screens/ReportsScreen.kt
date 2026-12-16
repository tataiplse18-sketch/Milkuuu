package com.example.ui.screens

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.BillingModel
import com.example.domain.model.LedgerEngine
import com.example.domain.model.TopUdharItem
import com.example.ui.components.BentoStatCard
import com.example.ui.components.CustomerAvatar
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GlassCard
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.BrightEmerald
import com.example.ui.theme.DeepEmerald
import com.example.ui.theme.RedDanger
import com.example.ui.theme.RedText
import com.example.ui.theme.SoftEmeraldSurface
import com.example.ui.theme.TabularStyle
import com.example.ui.theme.TealAccent
import com.example.ui.viewmodel.DairyUiState
import kotlin.math.max

@Composable
fun ReportsScreen(
    uiState: DairyUiState,
    onOpenCustomer: (String) -> Unit,
    onBack: () -> Unit,
) {
    var selectedMonth by remember { mutableStateOf(LedgerEngine.currentYearMonth()) }

    val summary = remember(selectedMonth, uiState.deliveries, uiState.payments, uiState.expenses) {
        LedgerEngine.calculateMonthlySummary(
            yearMonth = selectedMonth,
            deliveries = uiState.deliveries,
            payments = uiState.payments,
            expenses = uiState.expenses,
        )
    }

    val sixMonths = remember(selectedMonth, uiState.deliveries, uiState.payments, uiState.expenses) {
        LedgerEngine.lastNMonths(6, selectedMonth).map { ym ->
            LedgerEngine.calculateMonthlySummary(ym, uiState.deliveries, uiState.payments, uiState.expenses)
        }
    }

    val topUdharList = remember(uiState.nonDeletedCustomers, uiState.balances) {
        uiState.nonDeletedCustomers
            .filter { it.billingEnum == BillingModel.POSTPAID }
            .mapNotNull { cust ->
                val due = uiState.balances[cust.id]?.totalOutstanding ?: 0.0
                if (due > 0.0) TopUdharItem(cust, due) else null
            }
            .sortedByDescending { it.outstanding }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .testTag("reports_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        item {
            Column(
                modifier = Modifier.widthIn(max = 700.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Peeche")
                    }
                    Text("Monthly Reports", style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(48.dp))
                }

                // Month Selector
                GlassCard(contentPadding = PaddingValues(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        IconButton(onClick = { selectedMonth = LedgerEngine.shiftYearMonth(selectedMonth, -1) }) {
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Pichla mahina")
                        }
                        Text(
                            text = LedgerEngine.formatMonthLabel(selectedMonth),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        IconButton(onClick = { selectedMonth = LedgerEngine.shiftYearMonth(selectedMonth, 1) }) {
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Agla mahina")
                        }
                    }
                }

                // Kamai, Jama, Kharcha, Munafa
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    BentoStatCard(
                        title = "Kamai (Billed)",
                        value = LedgerEngine.formatInr(summary.revenue),
                        accentColor = DeepEmerald,
                        modifier = Modifier.weight(1f),
                    )
                    BentoStatCard(
                        title = "Jama (Wasooli)",
                        value = LedgerEngine.formatInr(summary.paymentsCollected),
                        accentColor = TealAccent,
                        modifier = Modifier.weight(1f),
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    BentoStatCard(
                        title = "Kharcha",
                        value = LedgerEngine.formatInr(summary.expenses),
                        accentColor = RedText,
                        modifier = Modifier.weight(1f),
                    )
                    BentoStatCard(
                        title = "Munafa (Profit)",
                        value = LedgerEngine.formatInr(summary.profit),
                        accentColor = if (summary.profit >= 0) DeepEmerald else RedDanger,
                        modifier = Modifier.weight(1f),
                    )
                }

                // Liters by Milk Type
                GlassCard {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text("Doodh Bikri (Liters)", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = LedgerEngine.formatLiters(summary.totalLiters),
                                style = MaterialTheme.typography.titleMedium.merge(TabularStyle),
                                color = DeepEmerald,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        MilkTypeBreakdownBar("Cow Milk", summary.cowLiters, summary.totalLiters, AmberWarning)
                        MilkTypeBreakdownBar("Buffalo Milk", summary.buffaloLiters, summary.totalLiters, DeepEmerald)
                        MilkTypeBreakdownBar("Mixed Milk", summary.mixedLiters, summary.totalLiters, TealAccent)
                    }
                }

                // 6-Month Bar Chart
                GlassCard {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Pichle 6 Mahine: Kamai vs Kharcha", style = MaterialTheme.typography.titleMedium)
                        val maxVal = max(
                            1.0,
                            sixMonths.maxOf { max(it.revenue, it.expenses) }
                        )
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(150.dp),
                        ) {
                            val groupWidth = size.width / sixMonths.size
                            val barWidth = (groupWidth * 0.28f).coerceAtLeast(8f)
                            val chartBottom = size.height - 8f

                            sixMonths.forEachIndexed { idx, item ->
                                val centerX = idx * groupWidth + groupWidth / 2f
                                val revH = ((item.revenue / maxVal) * (chartBottom - 8f)).toFloat()
                                val expH = ((item.expenses / maxVal) * (chartBottom - 8f)).toFloat()

                                drawRoundRect(
                                    color = BrightEmerald,
                                    topLeft = Offset(centerX - barWidth - 2f, chartBottom - revH),
                                    size = Size(barWidth, revH.coerceAtLeast(3f)),
                                    cornerRadius = CornerRadius(6f, 6f),
                                )
                                drawRoundRect(
                                    color = AmberWarning,
                                    topLeft = Offset(centerX + 2f, chartBottom - expH),
                                    size = Size(barWidth, expH.coerceAtLeast(3f)),
                                    cornerRadius = CornerRadius(6f, 6f),
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                        ) {
                            sixMonths.forEach { item ->
                                Text(
                                    text = LedgerEngine.formatMonthLabel(item.yearMonth).take(3),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }

                Text("Top Udhar List (${topUdharList.size})", style = MaterialTheme.typography.titleMedium)
            }
        }

        if (topUdharList.isEmpty()) {
            item {
                Box(modifier = Modifier.widthIn(max = 700.dp)) {
                    EmptyStateCard(
                        icon = Icons.Rounded.Assessment,
                        title = "Koi udhar baaki nahi",
                        subtitle = "Sabhi postpaid grahakon ka hisab clear hai!",
                    )
                }
            }
        } else {
            items(topUdharList, key = { it.customer.id }) { item ->
                Box(modifier = Modifier.widthIn(max = 700.dp)) {
                    GlassCard(
                        onClick = { onOpenCustomer(item.customer.id) },
                        contentPadding = PaddingValues(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            CustomerAvatar(name = item.customer.name, size = 42.dp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.customer.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(
                                    text = item.customer.phone.ifBlank { item.customer.milkTypeEnum.label },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Text(
                                text = LedgerEngine.formatInr(item.outstanding),
                                style = MaterialTheme.typography.titleMedium.merge(TabularStyle),
                                color = RedText,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MilkTypeBreakdownBar(
    label: String,
    liters: Double,
    total: Double,
    color: androidx.compose.ui.graphics.Color,
) {
    val ratio = if (total > 0) (liters / total).toFloat().coerceIn(0f, 1f) else 0f
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(label, style = MaterialTheme.typography.bodySmall)
            Text(
                text = LedgerEngine.formatLiters(liters),
                style = MaterialTheme.typography.bodySmall.merge(TabularStyle),
                fontWeight = FontWeight.SemiBold,
            )
        }
        LinearProgressIndicator(
            progress = { ratio },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(8.dp)),
            color = color,
            trackColor = SoftEmeraldSurface,
        )
    }
}
