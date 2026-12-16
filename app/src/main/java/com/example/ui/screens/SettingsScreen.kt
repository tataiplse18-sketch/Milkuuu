package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Science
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.export.CsvExporter
import com.example.ui.components.GlassCard
import com.example.ui.theme.DeepEmerald
import com.example.ui.theme.RedDanger
import com.example.ui.theme.RedSoft
import com.example.ui.theme.RedText
import com.example.ui.viewmodel.DairyUiState

@Composable
fun SettingsScreen(
    uiState: DairyUiState,
    darkThemeOverride: Boolean?,
    onSetDarkTheme: (Boolean?) -> Unit,
    onSaveProfileAndRates: (
        dairyName: String,
        ownerName: String,
        phone: String,
        address: String,
        cowRate: Double,
        buffaloRate: Double,
        mixedRate: Double,
    ) -> Boolean,
    onLoadDemoData: () -> Unit,
    onResetAllData: () -> Unit,
    onSignOut: () -> Unit,
    onBack: () -> Unit,
    onToast: (String) -> Unit,
) {
    val context = LocalContext.current
    val profile = uiState.profile

    var dairyName by remember { mutableStateOf(profile.dairyName) }
    var ownerName by remember { mutableStateOf(profile.ownerName) }
    var phone by remember { mutableStateOf(profile.phone) }
    var address by remember { mutableStateOf(profile.address) }
    var cowRate by remember { mutableStateOf(profile.cowRate.toString()) }
    var buffaloRate by remember { mutableStateOf(profile.buffaloRate.toString()) }
    var mixedRate by remember { mutableStateOf(profile.mixedRate.toString()) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    var showResetDialog by remember { mutableStateOf(false) }
    var resetConfirmText by remember { mutableStateOf("") }

    LaunchedEffect(profile) {
        dairyName = profile.dairyName
        ownerName = profile.ownerName
        phone = profile.phone
        address = profile.address
        cowRate = profile.cowRate.toString()
        buffaloRate = profile.buffaloRate.toString()
        mixedRate = profile.mixedRate.toString()
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = {
                showResetDialog = false
                resetConfirmText = ""
            },
            title = { Text("Saara Data Reset Karein?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Isse aapke saare customers, deliveries, payments, expenses aur stock hamesha ke liye delete ho jayenge.")
                    OutlinedTextField(
                        value = resetConfirmText,
                        onValueChange = { resetConfirmText = it },
                        label = { Text("Confirm karne ke liye RESET likhein") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("reset_confirm_input"),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showResetDialog = false
                        resetConfirmText = ""
                        onResetAllData()
                    },
                    enabled = resetConfirmText.trim() == "RESET",
                    colors = ButtonDefaults.buttonColors(containerColor = RedDanger),
                    modifier = Modifier.testTag("reset_confirm_button"),
                ) { Text("Sab Delete Karein") }
            },
            dismissButton = {
                TextButton(onClick = {
                    showResetDialog = false
                    resetConfirmText = ""
                }) { Text("Cancel") }
            },
        )
    }

    val customersById = remember(uiState.customers) { uiState.customers.associateBy { it.id } }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .testTag("settings_screen"),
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
                    Text("Settings & Rates", style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(48.dp))
                }

                // Profile & Milk Rates
                GlassCard {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Dairy Profile aur Rates", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                        OutlinedTextField(
                            value = dairyName,
                            onValueChange = { dairyName = it },
                            label = { Text("Dairy Name *") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = ownerName,
                            onValueChange = { ownerName = it },
                            label = { Text("Owner Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = phone,
                            onValueChange = { phone = it },
                            label = { Text("Phone") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = address,
                            onValueChange = { address = it },
                            label = { Text("Address") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = cowRate,
                                onValueChange = { cowRate = it },
                                label = { Text("Cow ₹/L") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                            OutlinedTextField(
                                value = buffaloRate,
                                onValueChange = { buffaloRate = it },
                                label = { Text("Buffalo ₹/L") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                            OutlinedTextField(
                                value = mixedRate,
                                onValueChange = { mixedRate = it },
                                label = { Text("Mixed ₹/L") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                        }

                        if (errorMsg != null) {
                            Text(errorMsg ?: "", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                        }

                        Button(
                            onClick = {
                                val c = cowRate.toDoubleOrNull()
                                val b = buffaloRate.toDoubleOrNull()
                                val m = mixedRate.toDoubleOrNull()
                                when {
                                    dairyName.isBlank() -> errorMsg = "Dairy ka naam zaroori hai"
                                    c == null || c <= 0 || b == null || b <= 0 || m == null || m <= 0 ->
                                        errorMsg = "Rates 0 se zyada honi chahiye"
                                    else -> {
                                        errorMsg = null
                                        onSaveProfileAndRates(dairyName, ownerName, phone, address, c, b, m)
                                    }
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = DeepEmerald),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("settings_save_button"),
                        ) {
                            Text("Profile & Rates Save Karein", fontWeight = FontWeight.Bold)
                        }
                    }
                }

                // Theme Switcher
                GlassCard {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("App Theme", style = MaterialTheme.typography.titleMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(
                                null to "System",
                                false to "Light",
                                true to "Dark",
                            ).forEach { (value, label) ->
                                FilterChip(
                                    selected = darkThemeOverride == value,
                                    onClick = { onSetDarkTheme(value) },
                                    label = { Text(label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = DeepEmerald,
                                        selectedLabelColor = Color.White,
                                    ),
                                    modifier = Modifier.weight(1f).height(48.dp),
                                )
                            }
                        }
                    }
                }

                // CSV Export
                GlassCard {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("CSV Data Export", style = MaterialTheme.typography.titleMedium)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedButton(
                                onClick = {
                                    CsvExporter.exportCustomersCsv(context, uiState.customers, uiState.balances)
                                        .onFailure { onToast("Export fail hua") }
                                },
                                modifier = Modifier.weight(1f).height(48.dp),
                            ) {
                                Icon(Icons.Rounded.Download, contentDescription = null)
                                Text("Customers", maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = {
                                    CsvExporter.exportDeliveriesCsv(context, uiState.deliveries, customersById)
                                        .onFailure { onToast("Export fail hua") }
                                },
                                modifier = Modifier.weight(1f).height(48.dp),
                            ) {
                                Icon(Icons.Rounded.Download, contentDescription = null)
                                Text("Deliveries", maxLines = 1)
                            }
                        }
                        OutlinedButton(
                            onClick = {
                                CsvExporter.exportPaymentsCsv(context, uiState.payments, customersById)
                                    .onFailure { onToast("Export fail hua") }
                            },
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null)
                            Text("Payments CSV Export")
                        }
                    }
                }

                // Testing / Demo Data & Reset
                GlassCard {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Testing & Account", style = MaterialTheme.typography.titleMedium)
                        OutlinedButton(
                            onClick = onLoadDemoData,
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("settings_load_demo"),
                        ) {
                            Icon(Icons.Rounded.Science, contentDescription = null)
                            Spacer(Modifier.padding(4.dp))
                            Text("Load Demo Data (Sample Khata)")
                        }
                        Button(
                            onClick = { showResetDialog = true },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = RedSoft,
                                contentColor = RedText,
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("settings_reset_button"),
                        ) {
                            Icon(Icons.Rounded.DeleteForever, contentDescription = null)
                            Spacer(Modifier.padding(4.dp))
                            Text("Reset All Data", fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = onSignOut,
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("settings_sign_out_button"),
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null)
                            Spacer(Modifier.padding(4.dp))
                            Text("Sign Out")
                        }
                    }
                }

                Spacer(Modifier.height(24.dp))
            }
        }
    }
}
