package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PauseCircleOutline
import androidx.compose.material.icons.rounded.PlayCircleOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.domain.model.BillingModel
import com.example.domain.model.Customer
import com.example.domain.model.DeliverySchedule
import com.example.domain.model.LedgerEngine
import com.example.domain.model.MilkType
import com.example.ui.components.GlassCard
import com.example.ui.theme.DeepEmerald
import com.example.ui.theme.RedDanger
import com.example.ui.theme.RedSoft
import com.example.ui.theme.RedText

@Composable
fun CustomerFormScreen(
    existingCustomer: Customer?,
    onSaveNew: (
        name: String,
        phone: String,
        address: String,
        dailyQuantity: Double,
        milkType: MilkType,
        schedule: DeliverySchedule,
        billingModel: BillingModel,
        startDate: String,
        openingAmount: Double,
    ) -> Boolean,
    onSaveEdit: (
        customerId: String,
        name: String,
        phone: String,
        address: String,
        dailyQuantity: Double,
        milkType: MilkType,
        schedule: DeliverySchedule,
        billingModel: BillingModel,
        startDate: String,
    ) -> Boolean,
    onToggleActive: (String, Boolean) -> Unit,
    onSoftDelete: (String) -> Unit,
    onBack: () -> Unit,
) {
    val isEdit = existingCustomer != null
    var name by remember(existingCustomer) { mutableStateOf(existingCustomer?.name.orEmpty()) }
    var phone by remember(existingCustomer) { mutableStateOf(existingCustomer?.phone.orEmpty()) }
    var address by remember(existingCustomer) { mutableStateOf(existingCustomer?.address.orEmpty()) }
    var qtyText by remember(existingCustomer) {
        mutableStateOf((existingCustomer?.dailyQuantity ?: 1.0).toString())
    }
    var milkType by remember(existingCustomer) {
        mutableStateOf(existingCustomer?.milkTypeEnum ?: MilkType.COW)
    }
    var schedule by remember(existingCustomer) {
        mutableStateOf(existingCustomer?.scheduleEnum ?: DeliverySchedule.MORNING)
    }
    var billingModel by remember(existingCustomer) {
        mutableStateOf(existingCustomer?.billingEnum ?: BillingModel.POSTPAID)
    }
    var startDate by remember(existingCustomer) {
        mutableStateOf(existingCustomer?.startDate?.ifBlank { LedgerEngine.todayIso() } ?: LedgerEngine.todayIso())
    }
    var openingAmountText by remember { mutableStateOf("0") }

    var nameError by remember { mutableStateOf<String?>(null) }
    var qtyError by remember { mutableStateOf<String?>(null) }
    var openingError by remember { mutableStateOf<String?>(null) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    if (showDeleteDialog && existingCustomer != null) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Grahak Remove Karein?") },
            text = {
                Text("${existingCustomer.name} ko inactive/deleted mark kar diya jayega. Purana ledger aur bill history safe rahegi.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteDialog = false
                        onSoftDelete(existingCustomer.id)
                        onBack()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RedDanger),
                ) { Text("Haan, Remove") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) { Text("Cancel") }
            },
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
            .testTag("customer_form_screen"),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            modifier = Modifier.widthIn(max = 600.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("customer_form_back")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Peeche jayein")
                }
                Text(
                    text = if (isEdit) "Grahak Edit Karein" else "Naya Grahak Jodein",
                    style = MaterialTheme.typography.headlineSmall,
                )
            }

            GlassCard {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = {
                            name = it
                            if (it.isNotBlank()) nameError = null
                        },
                        label = { Text("Grahak ka Naam *") },
                        isError = nameError != null,
                        supportingText = nameError?.let { { Text(it) } },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("customer_name_input"),
                    )

                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text("Mobile Number (WhatsApp ke liye)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("customer_phone_input"),
                    )

                    OutlinedTextField(
                        value = address,
                        onValueChange = { address = it },
                        label = { Text("Ghar / Mohalla Pata") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            GlassCard {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Rozana Doodh Setup",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )

                    OutlinedTextField(
                        value = qtyText,
                        onValueChange = {
                            qtyText = it
                            qtyError = null
                        },
                        label = { Text("Daily Quantity (Liters) *") },
                        isError = qtyError != null,
                        supportingText = qtyError?.let { { Text(it) } },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("customer_qty_input"),
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(0.5, 1.0, 1.5, 2.0, 3.0).forEach { preset ->
                            FilterChip(
                                selected = qtyText.toDoubleOrNull() == preset,
                                onClick = {
                                    qtyText = preset.toString()
                                    qtyError = null
                                },
                                label = { Text(LedgerEngine.formatLiters(preset)) },
                                modifier = Modifier.height(48.dp),
                            )
                        }
                    }

                    Text("Doodh ka Prakar", style = MaterialTheme.typography.labelLarge)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        MilkType.entries.forEach { type ->
                            FilterChip(
                                selected = milkType == type,
                                onClick = { milkType = type },
                                label = { Text(type.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = DeepEmerald,
                                    selectedLabelColor = Color.White,
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("milk_type_${type.name}"),
                            )
                        }
                    }

                    Text("Delivery Shift", style = MaterialTheme.typography.labelLarge)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        DeliverySchedule.entries.forEach { sched ->
                            FilterChip(
                                selected = schedule == sched,
                                onClick = { schedule = sched },
                                label = { Text(sched.label, maxLines = 1) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = DeepEmerald,
                                    selectedLabelColor = Color.White,
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("schedule_${sched.name}"),
                            )
                        }
                    }
                }
            }

            GlassCard {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Hisab Model (Prepaid / Postpaid)",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        BillingModel.entries.forEach { model ->
                            val selected = billingModel == model
                            Surface(
                                onClick = { billingModel = model },
                                color = if (selected) DeepEmerald else MaterialTheme.colorScheme.surfaceVariant,
                                contentColor = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                                shape = RoundedCornerShape(16.dp),
                                border = if (selected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("billing_${model.name}"),
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = model.label,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(
                                        text = model.hinglishHint,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) Color.White.copy(alpha = 0.85f)
                                        else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = startDate,
                        onValueChange = { startDate = it },
                        label = { Text("Shuruat Date (YYYY-MM-DD)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )

                    if (!isEdit) {
                        val openingLabel = if (billingModel == BillingModel.POSTPAID) {
                            "Purana Opening Udhar (₹)"
                        } else {
                            "Opening Wallet Jama (₹)"
                        }
                        OutlinedTextField(
                            value = openingAmountText,
                            onValueChange = {
                                openingAmountText = it
                                openingError = null
                            },
                            label = { Text(openingLabel) },
                            isError = openingError != null,
                            supportingText = {
                                Text(
                                    openingError ?: if (billingModel == BillingModel.POSTPAID) {
                                        "Ledger mein 'Initial Dues' entry banegi"
                                    } else {
                                        "Ledger mein 'Initial Deposit' entry banegi"
                                    }
                                )
                            },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("customer_opening_balance_input"),
                        )
                    }
                }
            }

            Button(
                onClick = {
                    val cleanName = name.trim()
                    val qty = qtyText.toDoubleOrNull()
                    val opening = if (isEdit) 0.0 else (openingAmountText.trim().ifBlank { "0" }.toDoubleOrNull())

                    var hasError = false
                    if (cleanName.isEmpty()) {
                        nameError = "Grahak ka naam likhna zaroori hai"
                        hasError = true
                    }
                    if (qty == null || qty < 0.25 || qty > 500.0) {
                        qtyError = "Quantity 0.25L se 500L ke beech honi chahiye"
                        hasError = true
                    }
                    if (!isEdit && (opening == null || opening < 0.0)) {
                        openingError = "Opening balance 0 ya usse zyada hona chahiye"
                        hasError = true
                    }
                    if (!hasError && qty != null) {
                        val ok = if (isEdit && existingCustomer != null) {
                            onSaveEdit(
                                existingCustomer.id,
                                cleanName,
                                phone,
                                address,
                                qty,
                                milkType,
                                schedule,
                                billingModel,
                                startDate.trim().ifBlank { LedgerEngine.todayIso() },
                            )
                        } else {
                            onSaveNew(
                                cleanName,
                                phone,
                                address,
                                qty,
                                milkType,
                                schedule,
                                billingModel,
                                startDate.trim().ifBlank { LedgerEngine.todayIso() },
                                opening ?: 0.0,
                            )
                        }
                        if (ok) onBack()
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = DeepEmerald,
                    contentColor = Color.White,
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("customer_save_button"),
            ) {
                Text(
                    text = if (isEdit) "Badlav Save Karein" else "Grahak Save Karein",
                    fontWeight = FontWeight.Bold,
                )
            }

            if (isEdit && existingCustomer != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = {
                            onToggleActive(existingCustomer.id, !existingCustomer.active)
                            onBack()
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                    ) {
                        Icon(
                            imageVector = if (existingCustomer.active) Icons.Rounded.PauseCircleOutline else Icons.Rounded.PlayCircleOutline,
                            contentDescription = null,
                        )
                        Spacer(Modifier.padding(3.dp))
                        Text(if (existingCustomer.active) "Band Karein" else "Chalu Karein")
                    }

                    Button(
                        onClick = { showDeleteDialog = true },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = RedSoft,
                            contentColor = RedText,
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = null)
                        Spacer(Modifier.padding(3.dp))
                        Text("Remove")
                    }
                }
            }

            Spacer(Modifier.height(24.dp))
        }
    }
}
