package com.example.ui.screens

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.export.InvoicePdfGenerator
import com.example.data.export.WhatsAppHelper
import com.example.domain.model.BillingModel
import com.example.domain.model.Customer
import com.example.domain.model.LedgerEngine
import com.example.ui.components.GlassCard
import com.example.ui.theme.DeepEmerald
import com.example.ui.theme.MintEmerald
import com.example.ui.theme.TabularStyle
import com.example.ui.viewmodel.DairyUiState

@Composable
fun InvoiceScreen(
    customer: Customer,
    initialMonth: String,
    uiState: DairyUiState,
    onBack: () -> Unit,
    onToast: (String) -> Unit,
) {
    val context = LocalContext.current
    var selectedMonth by remember(initialMonth) { mutableStateOf(initialMonth) }

    val invoice = remember(uiState.profile, customer, selectedMonth, uiState.deliveries, uiState.payments) {
        LedgerEngine.buildInvoiceData(
            profile = uiState.profile,
            customer = customer,
            yearMonth = selectedMonth,
            deliveries = uiState.deliveries,
            payments = uiState.payments,
        )
    }
    val balance = uiState.balances[customer.id]
        ?: LedgerEngine.calculateCustomerBalance(customer, uiState.deliveries, uiState.payments)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .testTag("invoice_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 36.dp),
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
                    Text("Monthly Bill / Invoice", style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.size(48.dp))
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

                // Actions: Print / PDF / WhatsApp
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = { InvoicePdfGenerator.printInvoice(context, invoice) },
                        colors = ButtonDefaults.buttonColors(containerColor = DeepEmerald),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("invoice_print_pdf"),
                    ) {
                        Icon(Icons.Rounded.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Print / PDF")
                    }
                    OutlinedButton(
                        onClick = {
                            InvoicePdfGenerator.shareInvoicePdf(context, invoice).onFailure {
                                onToast("PDF share nahi ho paya")
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("invoice_share_pdf"),
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Share PDF")
                    }
                }

                OutlinedButton(
                    onClick = {
                        WhatsAppHelper.sendBillOnWhatsApp(
                            context, customer, uiState.profile, balance, selectedMonth
                        ).onFailure { onToast("WhatsApp nahi khul paya") }
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("invoice_whatsapp_button"),
                ) {
                    Icon(Icons.Rounded.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("WhatsApp par Bill Bhejein")
                }

                // Printable Bill Preview
                GlassCard(contentPadding = PaddingValues(0.dp)) {
                    Column {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp))
                                .background(DeepEmerald)
                                .padding(18.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column {
                                    Text(
                                        text = invoice.profile.dairyName.ifBlank { "DairyLedger" },
                                        style = MaterialTheme.typography.titleLarge,
                                        color = Color.White,
                                    )
                                    if (invoice.profile.ownerName.isNotBlank() || invoice.profile.phone.isNotBlank()) {
                                        Text(
                                            text = listOfNotNull(
                                                invoice.profile.ownerName.takeIf { it.isNotBlank() },
                                                invoice.profile.phone.takeIf { it.isNotBlank() },
                                            ).joinToString(" • "),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MintEmerald,
                                        )
                                    }
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text("MONTHLY BILL", style = MaterialTheme.typography.labelLarge, color = Color.White)
                                    Text(
                                        LedgerEngine.formatMonthLabel(selectedMonth),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MintEmerald,
                                    )
                                }
                            }
                        }

                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column {
                                    Text(customer.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Text(
                                        text = "${customer.phone.ifBlank { "-" }} • ${customer.billingEnum.label}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    val openLabel = if (customer.billingEnum == BillingModel.POSTPAID) "Purana Udhar" else "Opening Wallet"
                                    Text(openLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(
                                        text = LedgerEngine.formatInr(invoice.openingDuesOrCredit),
                                        style = MaterialTheme.typography.titleSmall.merge(TabularStyle),
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }

                            HorizontalDivider()

                            // Table Header
                            Row(modifier = Modifier.fillMaxWidth()) {
                                Text("Date", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1.3f))
                                Text("Particulars", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(2f))
                                Text("Qty", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, textAlign = TextAlign.End, modifier = Modifier.weight(1f))
                                Text("Rate", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, textAlign = TextAlign.End, modifier = Modifier.weight(1f))
                                Text("Amt", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, textAlign = TextAlign.End, modifier = Modifier.weight(1.2f))
                            }

                            if (invoice.rows.isEmpty()) {
                                Text(
                                    text = "Is mahine koi delivery nahi hai.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(vertical = 8.dp),
                                )
                            } else {
                                invoice.rows.forEach { row ->
                                    Row(modifier = Modifier.fillMaxWidth()) {
                                        Text(
                                            text = LedgerEngine.formatShortDate(row.date),
                                            style = MaterialTheme.typography.bodySmall,
                                            modifier = Modifier.weight(1.3f),
                                        )
                                        Text(
                                            text = row.description,
                                            style = MaterialTheme.typography.bodySmall,
                                            modifier = Modifier.weight(2f),
                                        )
                                        Text(
                                            text = LedgerEngine.formatLiters(row.quantity),
                                            style = MaterialTheme.typography.bodySmall.merge(TabularStyle),
                                            textAlign = TextAlign.End,
                                            modifier = Modifier.weight(1f),
                                        )
                                        Text(
                                            text = LedgerEngine.formatInr(row.rate),
                                            style = MaterialTheme.typography.bodySmall.merge(TabularStyle),
                                            textAlign = TextAlign.End,
                                            modifier = Modifier.weight(1f),
                                        )
                                        Text(
                                            text = LedgerEngine.formatInr(row.amount),
                                            style = MaterialTheme.typography.bodySmall.merge(TabularStyle),
                                            fontWeight = FontWeight.SemiBold,
                                            textAlign = TextAlign.End,
                                            modifier = Modifier.weight(1.2f),
                                        )
                                    }
                                }
                            }

                            HorizontalDivider()

                            SummaryLine("Kul Doodh (${LedgerEngine.formatLiters(invoice.totalLitersInMonth)})", LedgerEngine.formatInr(invoice.totalMilkCostInMonth))
                            SummaryLine("Jama Payments (${invoice.paymentsInMonth.size})", LedgerEngine.formatInr(invoice.totalPaidInMonth))
                            HorizontalDivider()
                            val closingTitle = if (customer.billingEnum == BillingModel.POSTPAID) {
                                if (invoice.closingOutstanding > 0) "Bacha Kul Udhar" else "Advance Jama"
                            } else {
                                "Bacha Wallet Balance"
                            }
                            val closingVal = if (customer.billingEnum == BillingModel.POSTPAID) {
                                if (invoice.closingOutstanding > 0) invoice.closingOutstanding else invoice.closingWallet
                            } else {
                                invoice.closingWallet
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(closingTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(
                                    text = LedgerEngine.formatInr(closingVal),
                                    style = MaterialTheme.typography.titleLarge.merge(TabularStyle),
                                    fontWeight = FontWeight.Bold,
                                    color = DeepEmerald,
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
private fun SummaryLine(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyMedium.merge(TabularStyle), fontWeight = FontWeight.SemiBold)
    }
}
