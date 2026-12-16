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
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.export.WhatsAppHelper
import com.example.domain.model.BillingModel
import com.example.domain.model.Customer
import com.example.domain.model.LedgerEngine
import com.example.domain.model.PaymentMode
import com.example.ui.components.CustomerAvatar
import com.example.ui.components.GlassCard
import com.example.ui.components.MilkTypeChip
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
import com.example.ui.theme.SoftEmeraldSurface
import com.example.ui.theme.TabularStyle
import com.example.ui.viewmodel.DairyUiState

@Composable
fun CustomerProfileScreen(
    customer: Customer,
    uiState: DairyUiState,
    onBack: () -> Unit,
    onEditCustomer: () -> Unit,
    onOpenInvoice: (String) -> Unit,
    onAddPayment: (customerId: String, amount: Double, date: String, mode: PaymentMode, note: String) -> Boolean,
    onAdjustBalance: (customer: Customer, newBalance: Double, note: String) -> Boolean,
    onToast: (String) -> Unit,
) {
    val context = LocalContext.current
    var selectedMonth by remember { mutableStateOf(LedgerEngine.currentYearMonth()) }
    var showPaymentDialog by remember { mutableStateOf(false) }
    var showAdjustDialog by remember { mutableStateOf(false) }

    val balance = uiState.balances[customer.id]
        ?: LedgerEngine.calculateCustomerBalance(customer, uiState.deliveries, uiState.payments)

    val calendarCells = remember(customer, selectedMonth, uiState.deliveries, uiState.payments) {
        LedgerEngine.buildMonthlyCalendar(
            customerId = customer.id,
            yearMonth = selectedMonth,
            customer = customer,
            deliveries = uiState.deliveries,
            payments = uiState.payments,
        )
    }

    val ledgerEntries = remember(customer, uiState.deliveries, uiState.payments) {
        LedgerEngine.buildCustomerLedger(customer, uiState.deliveries, uiState.payments).reversed()
    }

    val customerPayments = remember(customer.id, uiState.payments) {
        uiState.payments.filter { it.customerId == customer.id }.sortedByDescending { it.date }
    }

    if (showPaymentDialog) {
        QuickPaymentDialog(
            customerName = customer.name,
            onDismiss = { showPaymentDialog = false },
            onSubmit = { amount, mode, note ->
                val ok = onAddPayment(customer.id, amount, LedgerEngine.todayIso(), mode, note)
                if (ok) showPaymentDialog = false
            },
        )
    }

    if (showAdjustDialog) {
        val currentTargetValue = when (customer.billingEnum) {
            BillingModel.POSTPAID -> balance.totalOutstanding
            BillingModel.PREPAID -> balance.walletBalance
        }
        BalanceAdjustDialog(
            billingModel = customer.billingEnum,
            currentBalance = currentTargetValue,
            onDismiss = { showAdjustDialog = false },
            onSubmit = { newVal, note ->
                val ok = onAdjustBalance(customer, newVal, note)
                if (ok) showAdjustDialog = false
            },
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .testTag("customer_profile_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 40.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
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
                    IconButton(onClick = onBack, modifier = Modifier.testTag("profile_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Peeche jayein")
                    }
                    Text(
                        text = "Grahak Profile",
                        style = MaterialTheme.typography.titleLarge,
                    )
                    IconButton(onClick = onEditCustomer, modifier = Modifier.testTag("profile_edit_button")) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Edit karein")
                    }
                }

                // Balance Hero Card
                val heroGradient = when {
                    customer.billingEnum == BillingModel.PREPAID && balance.isWalletExhausted ->
                        listOf(RedDanger, Color(0xFFB91C1C))
                    customer.billingEnum == BillingModel.POSTPAID && balance.totalOutstanding > 0.0 ->
                        listOf(DeepEmerald, RichEmerald)
                    else -> listOf(DeepEmerald, Color(0xFF0D9488))
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(Brush.linearGradient(heroGradient))
                        .padding(18.dp),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            CustomerAvatar(name = customer.name, size = 54.dp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = customer.name,
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = Color.White,
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    MilkTypeChip(milkType = customer.milkTypeEnum)
                                    Text(
                                        text = "${LedgerEngine.formatLiters(customer.dailyQuantity)} • ${customer.scheduleEnum.label}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MintEmerald,
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom,
                        ) {
                            Column {
                                val balTitle = when (customer.billingEnum) {
                                    BillingModel.POSTPAID -> if (balance.totalOutstanding > 0) "Kul Baaki Udhar" else if (balance.advanceCredit > 0) "Advance Jama" else "Hisab Clear"
                                    BillingModel.PREPAID -> if (balance.isWalletExhausted) "Wallet Khatm Warning" else "Prepaid Wallet Balance"
                                }
                                val balAmount = when (customer.billingEnum) {
                                    BillingModel.POSTPAID -> if (balance.totalOutstanding > 0) balance.totalOutstanding else balance.advanceCredit
                                    BillingModel.PREPAID -> balance.walletBalance
                                }
                                Text(
                                    text = balTitle,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MintEmerald,
                                )
                                Text(
                                    text = LedgerEngine.formatInr(balAmount),
                                    style = MaterialTheme.typography.displaySmall.merge(TabularStyle),
                                    color = Color.White,
                                    modifier = Modifier.testTag("profile_balance_amount"),
                                )
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                IconButton(
                                    onClick = {
                                        WhatsAppHelper.dialCustomer(context, customer.phone).onFailure {
                                            onToast(it.localizedMessage ?: "Phone number nahi hai")
                                        }
                                    },
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.18f)),
                                ) {
                                    Icon(Icons.Rounded.Call, contentDescription = "Call karein", tint = Color.White)
                                }
                                IconButton(
                                    onClick = {
                                        WhatsAppHelper.sendBillOnWhatsApp(
                                            context = context,
                                            customer = customer,
                                            profile = uiState.profile,
                                            balance = balance,
                                            yearMonth = selectedMonth,
                                        ).onFailure {
                                            onToast("WhatsApp nahi khul paya")
                                        }
                                    },
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.18f)),
                                ) {
                                    Icon(Icons.Rounded.Chat, contentDescription = "WhatsApp Bill", tint = Color.White)
                                }
                            }
                        }
                    }
                }

                // 4 Quick Action Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = { showPaymentDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = DeepEmerald),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("profile_add_payment_button"),
                    ) {
                        Icon(Icons.Rounded.Payments, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Jama Karo", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { onOpenInvoice(selectedMonth) },
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("profile_invoice_button"),
                    ) {
                        Icon(Icons.Rounded.Description, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Invoice", maxLines = 1)
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = {
                            WhatsAppHelper.sendBillOnWhatsApp(
                                context, customer, uiState.profile, balance, selectedMonth
                            ).onFailure { onToast("WhatsApp nahi khul paya") }
                        },
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                    ) {
                        Icon(Icons.Rounded.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Bill Bhejo", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { showAdjustDialog = true },
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("profile_adjust_button"),
                    ) {
                        Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Adjust", maxLines = 1)
                    }
                }

                // Monthly Calendar Grid
                GlassCard {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            IconButton(onClick = { selectedMonth = LedgerEngine.shiftYearMonth(selectedMonth, -1) }) {
                                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Pichla mahina")
                            }
                            Text(
                                text = "Doodh Calendar • ${LedgerEngine.formatMonthLabel(selectedMonth)}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                            )
                            IconButton(onClick = { selectedMonth = LedgerEngine.shiftYearMonth(selectedMonth, 1) }) {
                                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Agla mahina")
                            }
                        }

                        // Legend
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            LegendDot(BrightEmerald, "Delivered")
                            LegendDot(AmberWarning, "Payment Jama")
                            LegendDot(Color.LightGray, "Nahi diya")
                        }

                        val rows = calendarCells.chunked(7)
                        rows.forEach { week ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                week.forEach { cell ->
                                    val cellBg = when {
                                        cell.hasDeliveredMilk -> SoftEmeraldSurface
                                        cell.paymentAmount > 0 -> AmberSoft
                                        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                    }
                                    val cellBorder = when {
                                        cell.hasDeliveredMilk -> BrightEmerald.copy(alpha = 0.6f)
                                        cell.paymentAmount > 0 -> AmberWarning.copy(alpha = 0.7f)
                                        else -> Color.Transparent
                                    }
                                    Surface(
                                        color = cellBg,
                                        shape = RoundedCornerShape(10.dp),
                                        border = if (cellBorder != Color.Transparent) BorderStroke(1.dp, cellBorder) else null,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(54.dp),
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(3.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            Text(
                                                text = cell.dayOfMonth.toString(),
                                                style = MaterialTheme.typography.labelSmall.merge(TabularStyle),
                                                fontWeight = FontWeight.Bold,
                                            )
                                            if (cell.hasDeliveredMilk) {
                                                Text(
                                                    text = LedgerEngine.formatLiters(cell.totalLiters),
                                                    style = MaterialTheme.typography.labelSmall.merge(TabularStyle),
                                                    color = DeepEmerald,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1,
                                                )
                                            } else {
                                                Box(
                                                    modifier = Modifier
                                                        .size(5.dp)
                                                        .clip(CircleShape)
                                                        .background(
                                                            if (cell.isScheduledNotDelivered) Color.Gray.copy(alpha = 0.4f)
                                                            else Color.Transparent
                                                        )
                                                )
                                            }
                                            if (cell.paymentAmount > 0) {
                                                Text(
                                                    text = "₹${cell.paymentAmount.toInt()}",
                                                    style = MaterialTheme.typography.labelSmall.merge(TabularStyle),
                                                    color = AmberText,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1,
                                                )
                                            }
                                        }
                                    }
                                }
                                repeat(7 - week.size) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }

                // Recent Payments Summary
                if (customerPayments.isNotEmpty()) {
                    GlassCard {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Jama Payments (${customerPayments.size})",
                                style = MaterialTheme.typography.titleMedium,
                            )
                            customerPayments.take(5).forEach { pay ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Column {
                                        Text(
                                            text = "${pay.modeEnum.label} • ${LedgerEngine.formatDateDisplay(pay.date)}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium,
                                        )
                                        if (!pay.note.isNullOrBlank()) {
                                            Text(
                                                text = pay.note,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                    Text(
                                        text = "+${LedgerEngine.formatInr(pay.amount)}",
                                        style = MaterialTheme.typography.titleSmall.merge(TabularStyle),
                                        color = DeepEmerald,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                        }
                    }
                }

                Text(
                    text = "Poora Ledger Statement (${ledgerEntries.size})",
                    style = MaterialTheme.typography.titleMedium,
                )
            }
        }

        if (ledgerEntries.isEmpty()) {
            item {
                Box(modifier = Modifier.widthIn(max = 700.dp)) {
                    GlassCard {
                        Text(
                            text = "Abhi tak koi delivery ya payment darj nahi hai.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        } else {
            items(ledgerEntries, key = { it.id }) { entry ->
                Box(modifier = Modifier.widthIn(max = 700.dp)) {
                    GlassCard(contentPadding = PaddingValues(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = entry.title,
                                    style = MaterialTheme.typography.titleSmall,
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

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color),
        )
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun QuickPaymentDialog(
    customerName: String,
    onDismiss: () -> Unit,
    onSubmit: (Double, PaymentMode, String) -> Unit,
) {
    var amountText by remember { mutableStateOf("") }
    var mode by remember { mutableStateOf(PaymentMode.CASH) }
    var note by remember { mutableStateOf("") }
    var err by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Payment Jama • $customerName") },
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
                    modifier = Modifier.fillMaxWidth().testTag("dialog_payment_amount"),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(PaymentMode.CASH, PaymentMode.UPI, PaymentMode.BANK_TRANSFER).forEach { m ->
                        FilterChip(
                            selected = mode == m,
                            onClick = { mode = m },
                            label = { Text(m.label, maxLines = 1) },
                            modifier = Modifier.height(48.dp),
                        )
                    }
                }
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
                    val amt = amountText.toDoubleOrNull()
                    if (amt == null || amt <= 0.0) {
                        err = "Sahi amount dalein"
                    } else {
                        onSubmit(amt, mode, note)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = DeepEmerald),
                modifier = Modifier.testTag("dialog_payment_save"),
            ) { Text("Save Karein") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@Composable
private fun BalanceAdjustDialog(
    billingModel: BillingModel,
    currentBalance: Double,
    onDismiss: () -> Unit,
    onSubmit: (Double, String) -> Unit,
) {
    var targetText by remember { mutableStateOf(currentBalance.toString()) }
    var note by remember { mutableStateOf("") }
    var err by remember { mutableStateOf<String?>(null) }

    val label = if (billingModel == BillingModel.POSTPAID) "Naya Udhar Balance (₹)" else "Naya Wallet Balance (₹)"

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Balance Adjust Karein") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Purana hisab edit nahi hoga; difference ke liye ledger mein Adjustment entry add hogi.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = targetText,
                    onValueChange = {
                        targetText = it
                        err = null
                    },
                    label = { Text(label) },
                    isError = err != null,
                    supportingText = err?.let { { Text(it) } },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Wajah / Note") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val target = targetText.toDoubleOrNull()
                    if (target == null || (billingModel == BillingModel.POSTPAID && target < 0.0)) {
                        err = "Sahi balance dalein"
                    } else {
                        onSubmit(target, note)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = DeepEmerald),
            ) { Text("Adjust Karein") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}
