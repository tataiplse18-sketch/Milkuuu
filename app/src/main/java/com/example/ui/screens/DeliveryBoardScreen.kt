package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.LocalDrink
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.BillingModel
import com.example.domain.model.Customer
import com.example.domain.model.CustomerBalance
import com.example.domain.model.Delivery
import com.example.domain.model.DeliveryShift
import com.example.domain.model.LedgerEngine
import com.example.ui.components.CustomerAvatar
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.MilkTypeChip
import com.example.ui.theme.AmberSoft
import com.example.ui.theme.AmberText
import com.example.ui.theme.BrightEmerald
import com.example.ui.theme.DeepEmerald
import com.example.ui.theme.MintEmerald
import com.example.ui.theme.RedDanger
import com.example.ui.theme.RedSoft
import com.example.ui.theme.RedText
import com.example.ui.theme.SoftEmeraldSurface
import com.example.ui.theme.TabularStyle
import com.example.ui.viewmodel.DairyUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeliveryBoardScreen(
    uiState: DairyUiState,
    onToggleDelivery: (Customer, String, DeliveryShift) -> Unit,
    onStepQuantity: (Customer, String, DeliveryShift, Double) -> Unit,
    onBlockedFutureDate: () -> Unit,
    onAddCustomer: () -> Unit,
) {
    val today = remember { LedgerEngine.todayIso() }
    var selectedDate by remember { mutableStateOf(today) }
    var selectedShift by remember { mutableStateOf(LedgerEngine.defaultShiftForHour()) }
    var searchQuery by remember { mutableStateOf("") }
    var showDatePicker by remember { mutableStateOf(false) }

    val scheduledCustomers = remember(uiState.activeCustomers, selectedDate, selectedShift, searchQuery) {
        uiState.activeCustomers.filter { customer ->
            val shiftMatch = customer.scheduleEnum.includesShift(selectedShift)
            val dateStarted = customer.startDate.isBlank() || customer.startDate <= selectedDate
            val queryMatch = searchQuery.isBlank() ||
                customer.name.contains(searchQuery.trim(), ignoreCase = true) ||
                customer.phone.contains(searchQuery.trim())
            shiftMatch && dateStarted && queryMatch
        }
    }

    val deliveriesMap = remember(uiState.deliveries, selectedDate, selectedShift) {
        uiState.deliveries
            .filter { it.date == selectedDate && it.shiftEnum == selectedShift && it.delivered }
            .associateBy { it.customerId }
    }

    val doneCount = scheduledCustomers.count { deliveriesMap.containsKey(it.id) }
    val totalCount = scheduledCustomers.size
    val totalLiters = LedgerEngine.round2(
        scheduledCustomers.sumOf { cust -> deliveriesMap[cust.id]?.quantity ?: 0.0 }
    )

    if (showDatePicker) {
        val pickerState = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val millis = pickerState.selectedDateMillis
                        if (millis != null) {
                            val picked = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(millis))
                            if (LedgerEngine.isFutureDate(picked)) {
                                onBlockedFutureDate()
                            } else {
                                selectedDate = picked
                            }
                        }
                        showDatePicker = false
                    }
                ) { Text("Chunein") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            },
        ) {
            DatePicker(state = pickerState)
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("delivery_board_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        item {
            Column(
                modifier = Modifier.widthIn(max = 700.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // Date Picker Row
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        IconButton(
                            onClick = { selectedDate = LedgerEngine.shiftDate(selectedDate, -1) },
                            modifier = Modifier.testTag("delivery_prev_date"),
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Pichli date")
                        }

                        Surface(
                            onClick = { showDatePicker = true },
                            color = Color.Transparent,
                            modifier = Modifier.height(48.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(horizontal = 12.dp),
                            ) {
                                Icon(
                                    Icons.Rounded.CalendarToday,
                                    contentDescription = "Date chunein",
                                    tint = DeepEmerald,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = if (selectedDate == today) "Aaj • ${LedgerEngine.formatDateDisplay(selectedDate)}"
                                    else LedgerEngine.formatDateDisplay(selectedDate),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }

                        IconButton(
                            onClick = {
                                val next = LedgerEngine.shiftDate(selectedDate, 1)
                                if (LedgerEngine.isFutureDate(next)) {
                                    onBlockedFutureDate()
                                } else {
                                    selectedDate = next
                                }
                            },
                            modifier = Modifier.testTag("delivery_next_date"),
                        ) {
                            Icon(
                                Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = "Agli date",
                                tint = if (selectedDate >= today) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }

                // Segmented Subah / Shaam Tabs
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        DeliveryShift.entries.forEach { shift ->
                            val selected = selectedShift == shift
                            Surface(
                                onClick = { selectedShift = shift },
                                color = if (selected) DeepEmerald else Color.Transparent,
                                contentColor = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("shift_tab_${shift.name}"),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                ) {
                                    Icon(
                                        imageVector = if (shift == DeliveryShift.MORNING) Icons.Rounded.WbSunny else Icons.Rounded.NightsStay,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = shift.label,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                        }
                    }
                }

                // Progress bar "7/12 ho gaya"
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "$doneCount/$totalCount ho gaya",
                                style = MaterialTheme.typography.titleSmall.merge(TabularStyle),
                                color = DeepEmerald,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "${LedgerEngine.formatLiters(totalLiters)} delivered",
                                style = MaterialTheme.typography.labelMedium.merge(TabularStyle),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        LinearProgressIndicator(
                            progress = { if (totalCount > 0) doneCount.toFloat() / totalCount else 0f },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(8.dp)),
                            color = BrightEmerald,
                            trackColor = SoftEmeraldSurface,
                        )
                    }
                }

                // Search Bar
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Grahak naam ya phone khojein...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("delivery_search_input"),
                )
            }
        }

        if (scheduledCustomers.isEmpty()) {
            item {
                Box(modifier = Modifier.widthIn(max = 700.dp)) {
                    EmptyStateCard(
                        icon = Icons.Rounded.LocalDrink,
                        title = "${selectedShift.label} ke liye koi grahak nahi",
                        subtitle = if (searchQuery.isNotBlank()) {
                            "Search filter saaf karein ya naya grahak jodein."
                        } else {
                            "Is shift mein scheduled grahak yahan dikhenge. Naya grahak add karein."
                        },
                        ctaLabel = if (searchQuery.isBlank()) "+ Naya Grahak" else null,
                        onCtaClick = if (searchQuery.isBlank()) onAddCustomer else null,
                    )
                }
            }
        } else {
            items(scheduledCustomers, key = { it.id }) { customer ->
                val delivery = deliveriesMap[customer.id]
                val rate = delivery?.priceAtTime ?: uiState.profile.rateFor(customer.milkTypeEnum)
                val balance = uiState.balances[customer.id]
                Box(modifier = Modifier.widthIn(max = 700.dp)) {
                    TactileDeliveryCard(
                        customer = customer,
                        delivery = delivery,
                        rate = rate,
                        balance = balance,
                        onTapCard = { onToggleDelivery(customer, selectedDate, selectedShift) },
                        onStepMinus = { onStepQuantity(customer, selectedDate, selectedShift, -0.5) },
                        onStepPlus = { onStepQuantity(customer, selectedDate, selectedShift, 0.5) },
                    )
                }
            }
        }
    }
}

@Composable
private fun TactileDeliveryCard(
    customer: Customer,
    delivery: Delivery?,
    rate: Double,
    balance: CustomerBalance?,
    onTapCard: () -> Unit,
    onStepMinus: () -> Unit,
    onStepPlus: () -> Unit,
) {
    val isDelivered = delivery != null && delivery.delivered
    val displayQty = delivery?.quantity ?: customer.dailyQuantity
    val amount = LedgerEngine.round2(displayQty * rate)

    val cardBg by animateColorAsState(
        targetValue = if (isDelivered) SoftEmeraldSurface else MaterialTheme.colorScheme.surface,
        label = "deliveryCardBg",
    )
    val borderColor by animateColorAsState(
        targetValue = if (isDelivered) BrightEmerald else MaterialTheme.colorScheme.outline.copy(alpha = 0.55f),
        label = "deliveryCardBorder",
    )
    val scale by animateFloatAsState(
        targetValue = if (isDelivered) 0.99f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "deliveryCardScale",
    )

    Surface(
        color = cardBg,
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(if (isDelivered) 2.dp else 1.dp, borderColor),
        shadowElevation = if (isDelivered) 4.dp else 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .scale(scale)
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onTapCard)
            .testTag("delivery_card_${customer.id}"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(contentAlignment = Alignment.BottomEnd) {
                CustomerAvatar(name = customer.name, isDelivered = isDelivered, size = 50.dp)
                androidx.compose.animation.AnimatedVisibility(
                    visible = isDelivered,
                    enter = scaleIn(spring(dampingRatio = Spring.DampingRatioMediumBouncy)),
                    exit = scaleOut(),
                ) {
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(DeepEmerald),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "Delivered",
                            tint = Color.White,
                            modifier = Modifier.size(13.dp),
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Text(
                    text = customer.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (isDelivered) DeepEmerald else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    MilkTypeChip(milkType = customer.milkTypeEnum)
                    Text(
                        text = LedgerEngine.formatInr(amount),
                        style = MaterialTheme.typography.titleSmall.merge(TabularStyle),
                        fontWeight = FontWeight.Bold,
                        color = if (isDelivered) DeepEmerald else MaterialTheme.colorScheme.onSurface,
                    )
                }

                // Prepaid low/exhausted wallet warning
                if (customer.billingEnum == BillingModel.PREPAID && balance != null) {
                    if (balance.isWalletExhausted) {
                        Surface(
                            color = RedSoft,
                            shape = RoundedCornerShape(8.dp),
                        ) {
                            Text(
                                text = "Wallet Khatm (${LedgerEngine.formatInr(balance.walletBalance)})",
                                style = MaterialTheme.typography.labelSmall.merge(TabularStyle),
                                color = RedText,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                            )
                        }
                    } else if (balance.isLowWallet) {
                        Surface(
                            color = AmberSoft,
                            shape = RoundedCornerShape(8.dp),
                        ) {
                            Text(
                                text = "Low Wallet ${LedgerEngine.formatInr(balance.walletBalance)}",
                                style = MaterialTheme.typography.labelSmall.merge(TabularStyle),
                                color = AmberText,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                            )
                        }
                    }
                }
            }

            // Compact +/- 0.5L Stepper with 48dp touch targets
            Surface(
                color = if (isDelivered) MintEmerald else MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(16.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = onStepMinus,
                        modifier = Modifier.testTag("stepper_minus_${customer.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Remove,
                            contentDescription = "0.5L kam karein",
                            tint = DeepEmerald,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Text(
                        text = LedgerEngine.formatLiters(displayQty),
                        style = MaterialTheme.typography.titleMedium.merge(TabularStyle),
                        fontWeight = FontWeight.Bold,
                        color = DeepEmerald,
                    )
                    IconButton(
                        onClick = onStepPlus,
                        modifier = Modifier.testTag("stepper_plus_${customer.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "0.5L badhayein",
                            tint = DeepEmerald,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
    }
}
