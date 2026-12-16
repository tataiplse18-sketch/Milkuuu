package com.example.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.domain.model.Expense
import com.example.domain.model.ExpenseCategory
import com.example.domain.model.LedgerEngine
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GlassCard
import com.example.ui.theme.AmberSoft
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.DeepEmerald
import com.example.ui.theme.RedDanger
import com.example.ui.theme.RedText
import com.example.ui.theme.TabularStyle
import com.example.ui.viewmodel.DairyUiState

@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
fun ExpensesScreen(
    uiState: DairyUiState,
    openAddImmediately: Boolean = false,
    onAddExpense: (amount: Double, category: ExpenseCategory, description: String, date: String) -> Boolean,
    onDeleteExpense: (String) -> Unit,
    onBack: () -> Unit,
) {
    var selectedMonth by remember { mutableStateOf(LedgerEngine.currentYearMonth()) }
    var showAddDialog by remember(openAddImmediately) { mutableStateOf(openAddImmediately) }
    var deleteCandidate by remember { mutableStateOf<Expense?>(null) }

    val monthExpenses = remember(uiState.expenses, selectedMonth) {
        uiState.expenses.filter { it.date.startsWith(selectedMonth) }
    }
    val monthTotal = remember(monthExpenses) {
        LedgerEngine.round2(monthExpenses.sumOf { it.amount })
    }
    val categoryTotals = remember(monthExpenses) {
        ExpenseCategory.entries.mapNotNull { cat ->
            val sum = LedgerEngine.round2(monthExpenses.filter { it.categoryEnum == cat }.sumOf { it.amount })
            if (sum > 0) cat to sum else null
        }.sortedByDescending { it.second }
    }

    if (showAddDialog) {
        AddExpenseModal(
            onDismiss = { showAddDialog = false },
            onSave = { amt, cat, desc, date ->
                if (onAddExpense(amt, cat, desc, date)) showAddDialog = false
            },
        )
    }

    if (deleteCandidate != null) {
        val exp = deleteCandidate!!
        AlertDialog(
            onDismissRequest = { deleteCandidate = null },
            title = { Text("Kharcha Delete Karein?") },
            text = { Text("${exp.categoryEnum.label} • ${LedgerEngine.formatInr(exp.amount)} delete ho jayega.") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteExpense(exp.id)
                        deleteCandidate = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RedDanger),
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { deleteCandidate = null }) { Text("Cancel") }
            },
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .testTag("expenses_screen"),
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
                    Text("Kharcha Tracker", style = MaterialTheme.typography.titleLarge)
                    Button(
                        onClick = { showAddDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = DeepEmerald),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.height(48.dp).testTag("expenses_add_button"),
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null)
                        Text("Add")
                    }
                }

                // Month Selector + Total
                GlassCard {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            IconButton(onClick = { selectedMonth = LedgerEngine.shiftYearMonth(selectedMonth, -1) }) {
                                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Pichla mahina")
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(LedgerEngine.formatMonthLabel(selectedMonth), style = MaterialTheme.typography.labelLarge)
                                Text(
                                    text = LedgerEngine.formatInr(monthTotal),
                                    style = MaterialTheme.typography.headlineMedium.merge(TabularStyle),
                                    color = RedText,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            IconButton(onClick = { selectedMonth = LedgerEngine.shiftYearMonth(selectedMonth, 1) }) {
                                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Agla mahina")
                            }
                        }

                        if (categoryTotals.isNotEmpty() && monthTotal > 0) {
                            categoryTotals.forEach { (cat, sum) ->
                                val ratio = (sum / monthTotal).toFloat().coerceIn(0f, 1f)
                                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(cat.label, style = MaterialTheme.typography.bodySmall)
                                        Text(
                                            text = LedgerEngine.formatInr(sum),
                                            style = MaterialTheme.typography.bodySmall.merge(TabularStyle),
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                    }
                                    LinearProgressIndicator(
                                        progress = { ratio },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(7.dp)
                                            .clip(RoundedCornerShape(6.dp)),
                                        color = AmberWarning,
                                        trackColor = AmberSoft,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (monthExpenses.isEmpty()) {
            item {
                Box(modifier = Modifier.widthIn(max = 700.dp)) {
                    EmptyStateCard(
                        icon = Icons.Rounded.ReceiptLong,
                        title = "Is mahine koi kharcha nahi",
                        subtitle = "Chara, petrol, bijli ya staff salary darj karne ke liye Add dabayein.",
                        ctaLabel = "+ Kharcha Darj Karein",
                        onCtaClick = { showAddDialog = true },
                    )
                }
            }
        } else {
            items(monthExpenses, key = { it.id }) { exp ->
                Box(modifier = Modifier.widthIn(max = 700.dp)) {
                    GlassCard(contentPadding = PaddingValues(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(exp.categoryEnum.label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(
                                    text = LedgerEngine.formatDateDisplay(exp.date) +
                                        if (!exp.description.isNullOrBlank()) " • ${exp.description}" else "",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = LedgerEngine.formatInr(exp.amount),
                                    style = MaterialTheme.typography.titleMedium.merge(TabularStyle),
                                    color = RedText,
                                    fontWeight = FontWeight.Bold,
                                )
                                IconButton(onClick = { deleteCandidate = exp }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete expense")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddExpenseModal(
    onDismiss: () -> Unit,
    onSave: (Double, ExpenseCategory, String, String) -> Unit,
) {
    var amountText by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(ExpenseCategory.FODDER) }
    var description by remember { mutableStateOf("") }
    var date by remember { mutableStateOf(LedgerEngine.todayIso()) }
    var err by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Kharcha Darj Karein") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = amountText,
                    onValueChange = {
                        amountText = it
                        err = null
                    },
                    label = { Text("Rashi (₹) *") },
                    isError = err != null,
                    supportingText = err?.let { { Text(it) } },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("expense_amount_input"),
                )

                Text("Category", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    ExpenseCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = DeepEmerald,
                                selectedLabelColor = Color.White,
                            ),
                            modifier = Modifier.height(48.dp),
                        )
                    }
                }

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Note / Vivaran") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = date,
                    onValueChange = { date = it },
                    label = { Text("Date (YYYY-MM-DD)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amt = amountText.toDoubleOrNull()
                    if (amt == null || amt <= 0) {
                        err = "Sahi amount dalein"
                    } else {
                        onSave(amt, category, description, date.trim().ifBlank { LedgerEngine.todayIso() })
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = DeepEmerald),
                modifier = Modifier.testTag("expense_save_button"),
            ) { Text("Save Karein") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}
