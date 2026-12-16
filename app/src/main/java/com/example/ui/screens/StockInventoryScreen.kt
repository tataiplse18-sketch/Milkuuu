package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.domain.model.LedgerEngine
import com.example.ui.components.BentoStatCard
import com.example.ui.components.GlassCard
import com.example.ui.theme.DeepEmerald
import com.example.ui.theme.RedDanger
import com.example.ui.theme.RedSoft
import com.example.ui.theme.RedText
import com.example.ui.theme.TealAccent
import com.example.ui.viewmodel.DairyUiState

@Composable
fun StockInventoryScreen(
    uiState: DairyUiState,
    onSaveInventory: (date: String, morning: Double, evening: Double, notes: String) -> Boolean,
    onBack: () -> Unit,
) {
    val today = remember { LedgerEngine.todayIso() }
    var selectedDate by remember { mutableStateOf(today) }

    val existingDay = remember(uiState.inventoryDays, selectedDate) {
        uiState.inventoryDays.firstOrNull { it.date == selectedDate }
    }

    var morningText by remember { mutableStateOf("") }
    var eveningText by remember { mutableStateOf("") }
    var notesText by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(selectedDate, existingDay) {
        morningText = existingDay?.morningCollected?.takeIf { it > 0 }?.toString() ?: ""
        eveningText = existingDay?.eveningCollected?.takeIf { it > 0 }?.toString() ?: ""
        notesText = existingDay?.notes.orEmpty()
    }

    val liveMorning = morningText.toDoubleOrNull() ?: 0.0
    val liveEvening = eveningText.toDoubleOrNull() ?: 0.0
    val previewDay = existingDay?.copy(morningCollected = liveMorning, eveningCollected = liveEvening, notes = notesText)
        ?: com.example.domain.model.InventoryDay(date = selectedDate, morningCollected = liveMorning, eveningCollected = liveEvening, notes = notesText)

    val summary = remember(selectedDate, previewDay, uiState.deliveries) {
        LedgerEngine.calculateStockSummary(selectedDate, previewDay, uiState.deliveries)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .testTag("stock_inventory_screen"),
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
                    Text("Doodh Stock / Inventory", style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(48.dp))
                }

                // Date Picker
                GlassCard(contentPadding = PaddingValues(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        IconButton(onClick = { selectedDate = LedgerEngine.shiftDate(selectedDate, -1) }) {
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Pichli date")
                        }
                        Text(
                            text = if (selectedDate == today) "Aaj • ${LedgerEngine.formatDateDisplay(selectedDate)}" else LedgerEngine.formatDateDisplay(selectedDate),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                        IconButton(
                            onClick = {
                                val next = LedgerEngine.shiftDate(selectedDate, 1)
                                if (!LedgerEngine.isFutureDate(next)) selectedDate = next
                            }
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Agli date")
                        }
                    }
                }

                if (summary.hasShortageWarning) {
                    Surface(
                        color = RedSoft,
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, RedDanger.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth().testTag("stock_shortage_warning"),
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = RedDanger)
                            Text(
                                text = "Warning: Diya gaya doodh (${LedgerEngine.formatLiters(summary.totalDelivered)}) kul collection (${LedgerEngine.formatLiters(summary.totalCollected)}) se zyada hai!",
                                style = MaterialTheme.typography.bodyMedium,
                                color = RedText,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    BentoStatCard(
                        title = "Kul Collection",
                        value = LedgerEngine.formatLiters(summary.totalCollected),
                        accentColor = TealAccent,
                        modifier = Modifier.weight(1f),
                    )
                    BentoStatCard(
                        title = "Diya Gaya (Auto)",
                        value = LedgerEngine.formatLiters(summary.totalDelivered),
                        subtitle = "Subah ${LedgerEngine.formatLiters(summary.morningDelivered)} • Shaam ${LedgerEngine.formatLiters(summary.eveningDelivered)}",
                        accentColor = DeepEmerald,
                        modifier = Modifier.weight(1f),
                    )
                }

                BentoStatCard(
                    title = "Bacha Hua Stock",
                    value = LedgerEngine.formatLiters(summary.remaining),
                    subtitle = if (summary.hasShortageWarning) "Kami dikh rahi hai" else "Collection - Delivered",
                    accentColor = if (summary.hasShortageWarning) RedDanger else DeepEmerald,
                    modifier = Modifier.fillMaxWidth(),
                )

                GlassCard {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = "Collection Entry (Liters)",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            OutlinedTextField(
                                value = morningText,
                                onValueChange = {
                                    morningText = it
                                    errorMsg = null
                                },
                                label = { Text("Subah Collection (L)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f).testTag("stock_morning_input"),
                            )
                            OutlinedTextField(
                                value = eveningText,
                                onValueChange = {
                                    eveningText = it
                                    errorMsg = null
                                },
                                label = { Text("Shaam Collection (L)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f).testTag("stock_evening_input"),
                            )
                        }
                        OutlinedTextField(
                            value = notesText,
                            onValueChange = { notesText = it },
                            label = { Text("Notes (e.g. Fatehpur farm se aaya)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        if (errorMsg != null) {
                            Text(errorMsg ?: "", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                        }
                        Button(
                            onClick = {
                                val m = morningText.trim().ifBlank { "0" }.toDoubleOrNull()
                                val e = eveningText.trim().ifBlank { "0" }.toDoubleOrNull()
                                if (m == null || m < 0 || e == null || e < 0) {
                                    errorMsg = "Sahi liter number dalein"
                                } else {
                                    onSaveInventory(selectedDate, m, e, notesText)
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = DeepEmerald, contentColor = Color.White),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("stock_save_button"),
                        ) {
                            Text("Stock Save Karein", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
