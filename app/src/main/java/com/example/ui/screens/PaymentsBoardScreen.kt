package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.domain.model.Customer
import com.example.domain.model.LedgerEngine
import com.example.domain.model.Payment
import com.example.domain.model.PaymentMode
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GlassCard
import com.example.ui.theme.DeepEmerald
import com.example.ui.theme.MintEmerald
import com.example.ui.theme.RedDanger
import com.example.ui.theme.RichEmerald
import com.example.ui.theme.TabularStyle
import com.example.ui.theme.TealAccent
import com.example.ui.viewmodel.DairyUiState

@Composable
fun PaymentsBoardScreen(
    uiState: DairyUiState,
    openAddImmediately: Boolean = false,
    onAddPayment: (customerId: String, amount: Double, date: String, mode: PaymentMode, note: String) -> Boolean,
    onDeletePayment: (String) -> Unit,
    onOpenCustomer: (String) -> Unit,
) {
    val today = remember { LedgerEngine.todayIso() }
    var showAddDialog by remember(openAddImmediately) { mutableStateOf(openAddImmediately) }
    var deleteCandidate by remember { mutableStateOf<Payment?>(null) }

    val customersById = remember(uiState.customers) { uiState.customers.associateBy { it.id } }

    val todayTotal = remember(uiState.payments, today) {
        LedgerEngine.round2(
            uiState.payments
                .filter { it.date == today && it.modeEnum != PaymentMode.INITIAL_DEPOSIT }
                .sumOf { it.amount }
        )
    }

    val groupedPayments = remember(uiState.payments) {
        uiState.payments
            .sortedWith(compareByDescending<Payment> { it.date }.thenByDescending { it.createdAt?.toDate()?.time ?: 0L })
            .groupBy { it.date }
    }

    if (showAddDialog) {
        AddPaymentModal(
            customers = uiState.nonDeletedCustomers,
            onDismiss = { showAddDialog = false },
            onSave = { customerId, amount, date, mode, note ->
                if (onAddPayment(customerId, amount, date, mode, note)) {
                    showAddDialog = false
                }
            },
        )
    }

    if (deleteCandidate != null) {
        val pay = deleteCandidate!!
        AlertDialog(
            onDismissRequest = { deleteCandidate = null },
            title = { Text("Payment Delete Karein?") },
            text = {
                Text("${LedgerEngine.formatInr(pay.amount)} (${customersById[pay.customerId]?.name ?: "Grahak"}) delete karne par customer ka balance dobara calculate hoga.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeletePayment(pay.id)
                        deleteCandidate = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RedDanger),
                ) { Text("Delete Karein") }
            },
            dismissButton = {
                TextButton(onClick = { deleteCandidate = null }) { Text("Cancel") }
            },
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("payments_board_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        item {
            Column(
                modifier = Modifier.widthIn(max = 700.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(Brush.linearGradient(listOf(DeepEmerald, RichEmerald, TealAccent)))
                        .padding(18.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column {
                            Text(
                                text = "Aaj ki Kul Wasooli",
                                style = MaterialTheme.typography.labelLarge,
                                color = MintEmerald,
                            )
                            Text(
                                text = LedgerEngine.formatInr(todayTotal),
                                style = MaterialTheme.typography.displaySmall.merge(TabularStyle),
                                color = Color.White,
                            )
                            Text(
                                text = LedgerEngine.formatDateDisplay(today),
                                style = MaterialTheme.typography.bodySmall,
                                color = MintEmerald,
                            )
                        }
                        Button(
                            onClick = { showAddDialog = true },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.White,
                                contentColor = DeepEmerald,
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("payments_add_button"),
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text("Jama", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        if (groupedPayments.isEmpty()) {
            item {
                Box(modifier = Modifier.widthIn(max = 700.dp)) {
                    EmptyStateCard(
                        icon = Icons.Rounded.Payments,
                        title = "Abhi koi payment jama nahi hai",
                        subtitle = "Grahak se Cash, UPI ya Bank Transfer milne par '+ Jama' par tap karein.",
                        ctaLabel = "+ Payment Jama Karo",
                        onCtaClick = { showAddDialog = true },
                    )
                }
            }
        } else {
            groupedPayments.forEach { (dateIso, dayPayments) ->
                item(key = "hdr_$dateIso") {
                    val daySum = LedgerEngine.round2(dayPayments.sumOf { it.amount })
                    Row(
                        modifier = Modifier
                            .widthIn(max = 700.dp)
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = if (dateIso == today) "Aaj • ${LedgerEngine.formatDateDisplay(dateIso)}" else LedgerEngine.formatDateDisplay(dateIso),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = LedgerEngine.formatInr(daySum),
                            style = MaterialTheme.typography.titleSmall.merge(TabularStyle),
                            color = DeepEmerald,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }

                items(dayPayments, key = { it.id }) { pay ->
                    val custName = customersById[pay.customerId]?.name ?: "Grahak"
                    Box(modifier = Modifier.widthIn(max = 700.dp)) {
                        GlassCard(
                            onClick = { onOpenCustomer(pay.customerId) },
                            contentPadding = PaddingValues(12.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = custName,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(
                                        text = pay.modeEnum.label + if (!pay.note.isNullOrBlank()) " • ${pay.note}" else "",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "+${LedgerEngine.formatInr(pay.amount)}",
                                        style = MaterialTheme.typography.titleMedium.merge(TabularStyle),
                                        color = DeepEmerald,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    IconButton(
                                        onClick = { deleteCandidate = pay },
                                        modifier = Modifier.testTag("delete_payment_${pay.id}"),
                                    ) {
                                        Icon(
                                            Icons.Rounded.DeleteOutline,
                                            contentDescription = "Payment delete karein",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AddPaymentModal(
    customers: List<Customer>,
    onDismiss: () -> Unit,
    onSave: (customerId: String, amount: Double, date: String, mode: PaymentMode, note: String) -> Unit,
) {
    var search by remember { mutableStateOf("") }
    var selectedCustomer by remember { mutableStateOf<Customer?>(customers.firstOrNull()) }
    var amountText by remember { mutableStateOf("") }
    var mode by remember { mutableStateOf(PaymentMode.CASH) }
    var date by remember { mutableStateOf(LedgerEngine.todayIso()) }
    var note by remember { mutableStateOf("") }
    var err by remember { mutableStateOf<String?>(null) }

    val matchingCustomers = remember(customers, search) {
        val q = search.trim()
        if (q.isEmpty()) customers else customers.filter {
            it.name.contains(q, ignoreCase = true) || it.phone.contains(q)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Payment Jama Karo") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    label = { Text("Grahak khojein") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 130.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    items(matchingCustomers, key = { it.id }) { cust ->
                        val isSelected = selectedCustomer?.id == cust.id
                        Surface(
                            color = if (isSelected) DeepEmerald else MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedCustomer = cust },
                        ) {
                            Text(
                                text = "${cust.name} (${cust.billingEnum.label})",
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                            )
                        }
                    }
                }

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
                    modifier = Modifier.fillMaxWidth().testTag("modal_payment_amount"),
                )

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(PaymentMode.CASH, PaymentMode.UPI, PaymentMode.BANK_TRANSFER).forEach { m ->
                        FilterChip(
                            selected = mode == m,
                            onClick = { mode = m },
                            label = { Text(m.label, maxLines = 1) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = DeepEmerald,
                                selectedLabelColor = Color.White,
                            ),
                            modifier = Modifier.height(48.dp),
                        )
                    }
                }

                OutlinedTextField(
                    value = date,
                    onValueChange = { date = it },
                    label = { Text("Date (YYYY-MM-DD)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Note (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cust = selectedCustomer
                    val amt = amountText.toDoubleOrNull()
                    when {
                        cust == null -> err = "Grahak chunein"
                        amt == null || amt <= 0 -> err = "0 se zyada amount dalein"
                        else -> onSave(cust.id, amt, date.trim().ifBlank { LedgerEngine.todayIso() }, mode, note)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = DeepEmerald),
                modifier = Modifier.testTag("modal_payment_save"),
            ) { Text("Jama Karein") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}
