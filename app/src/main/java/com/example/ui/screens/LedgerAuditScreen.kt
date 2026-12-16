package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.LedgerEngine
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GlassCard
import com.example.ui.theme.DeepEmerald
import com.example.ui.theme.RedText
import com.example.ui.theme.TabularStyle
import com.example.ui.viewmodel.DairyUiState

@Composable
fun LedgerAuditScreen(
    uiState: DairyUiState,
    onOpenCustomer: (String) -> Unit,
    onBack: () -> Unit,
) {
    var selectedMonth by remember { mutableStateOf<String?>(LedgerEngine.currentYearMonth()) }
    var selectedCustomerId by remember { mutableStateOf<String?>(null) }

    val entries = remember(uiState.customers, uiState.deliveries, uiState.payments, selectedCustomerId, selectedMonth) {
        LedgerEngine.buildUnifiedLedger(
            customers = uiState.customers,
            deliveries = uiState.deliveries,
            payments = uiState.payments,
            customerIdFilter = selectedCustomerId,
            yearMonthFilter = selectedMonth,
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .testTag("ledger_audit_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        item {
            Column(
                modifier = Modifier.widthIn(max = 700.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Peeche")
                    }
                    Text("Audit Ledger Sheet", style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(48.dp))
                }

                // Month Filter
                GlassCard(contentPadding = PaddingValues(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        IconButton(
                            onClick = {
                                val base = selectedMonth ?: LedgerEngine.currentYearMonth()
                                selectedMonth = LedgerEngine.shiftYearMonth(base, -1)
                            }
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Pichla mahina")
                        }
                        Text(
                            text = selectedMonth?.let { LedgerEngine.formatMonthLabel(it) } ?: "Sab Mahine",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                        IconButton(
                            onClick = {
                                val base = selectedMonth ?: LedgerEngine.currentYearMonth()
                                selectedMonth = LedgerEngine.shiftYearMonth(base, 1)
                            }
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Agla mahina")
                        }
                    }
                }

                // Customer Filter Chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterChip(
                        selected = selectedCustomerId == null,
                        onClick = { selectedCustomerId = null },
                        label = { Text("Sab Grahak") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = DeepEmerald,
                            selectedLabelColor = Color.White,
                        ),
                        modifier = Modifier.height(48.dp),
                    )
                    FilterChip(
                        selected = selectedMonth == null,
                        onClick = { selectedMonth = if (selectedMonth == null) LedgerEngine.currentYearMonth() else null },
                        label = { Text(if (selectedMonth == null) "All Time ✓" else "All Time") },
                        modifier = Modifier.height(48.dp),
                    )
                    uiState.customers.forEach { cust ->
                        FilterChip(
                            selected = selectedCustomerId == cust.id,
                            onClick = { selectedCustomerId = cust.id },
                            label = { Text(cust.name) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = DeepEmerald,
                                selectedLabelColor = Color.White,
                            ),
                            modifier = Modifier.height(48.dp),
                        )
                    }
                }
            }
        }

        if (entries.isEmpty()) {
            item {
                Box(modifier = Modifier.widthIn(max = 700.dp)) {
                    EmptyStateCard(
                        icon = Icons.Rounded.Book,
                        title = "Koi ledger entry nahi mili",
                        subtitle = "Delivery mark karne ya payment jama karne par har rupaye ka proof yahan dikhega.",
                    )
                }
            }
        } else {
            items(entries, key = { "${it.customerId}_${it.id}" }) { entry ->
                Box(modifier = Modifier.widthIn(max = 700.dp)) {
                    GlassCard(
                        onClick = { onOpenCustomer(entry.customerId) },
                        contentPadding = PaddingValues(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${entry.customerName} • ${entry.title}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = "${LedgerEngine.formatDateDisplay(entry.date)} • ${entry.subtitle}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                if (entry.debitAmount > 0) {
                                    Text(
                                        text = "+${LedgerEngine.formatInr(entry.debitAmount)}",
                                        style = MaterialTheme.typography.titleSmall.merge(TabularStyle),
                                        color = RedText,
                                        fontWeight = FontWeight.Bold,
                                    )
                                } else {
                                    Text(
                                        text = "-${LedgerEngine.formatInr(entry.creditAmount)}",
                                        style = MaterialTheme.typography.titleSmall.merge(TabularStyle),
                                        color = DeepEmerald,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                                Text(
                                    text = "Bal: ${LedgerEngine.formatInr(entry.runningBalance)}",
                                    style = MaterialTheme.typography.labelSmall.merge(TabularStyle),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
