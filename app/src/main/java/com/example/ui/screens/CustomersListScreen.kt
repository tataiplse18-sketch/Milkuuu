package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.BillingModel
import com.example.domain.model.Customer
import com.example.domain.model.LedgerEngine
import com.example.ui.components.BalanceBadge
import com.example.ui.components.CustomerAvatar
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GlassCard
import com.example.ui.components.MilkTypeChip
import com.example.ui.theme.DeepEmerald
import com.example.ui.theme.MintEmerald
import com.example.ui.theme.TabularStyle
import com.example.ui.viewmodel.DairyUiState

private enum class CustomerFilter(val label: String) {
    ALL("Sab"),
    PREPAID("Prepaid"),
    POSTPAID("Postpaid"),
    INACTIVE("Band"),
}

@Composable
fun CustomersListScreen(
    uiState: DairyUiState,
    onCustomerClick: (String) -> Unit,
    onAddCustomer: () -> Unit,
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf(CustomerFilter.ALL) }

    val filteredCustomers = remember(uiState.nonDeletedCustomers, searchQuery, selectedFilter) {
        uiState.nonDeletedCustomers.filter { customer ->
            val matchesFilter = when (selectedFilter) {
                CustomerFilter.ALL -> customer.active
                CustomerFilter.PREPAID -> customer.active && customer.billingEnum == BillingModel.PREPAID
                CustomerFilter.POSTPAID -> customer.active && customer.billingEnum == BillingModel.POSTPAID
                CustomerFilter.INACTIVE -> !customer.active
            }
            val q = searchQuery.trim()
            val matchesSearch = q.isEmpty() ||
                customer.name.contains(q, ignoreCase = true) ||
                customer.phone.contains(q)
            matchesFilter && matchesSearch
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("customers_list_screen"),
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            item {
                Column(
                    modifier = Modifier.widthIn(max = 700.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "Grahak Khata (${uiState.nonDeletedCustomers.count { it.active }})",
                        style = MaterialTheme.typography.headlineSmall,
                    )

                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Naam ya mobile number se khojein...") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("customers_search_input"),
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        CustomerFilter.entries.forEach { filter ->
                            val selected = selectedFilter == filter
                            FilterChip(
                                selected = selected,
                                onClick = { selectedFilter = filter },
                                label = { Text(filter.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = DeepEmerald,
                                    selectedLabelColor = Color.White,
                                ),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("customer_filter_${filter.name}"),
                            )
                        }
                    }
                }
            }

            if (filteredCustomers.isEmpty()) {
                item {
                    Box(modifier = Modifier.widthIn(max = 700.dp)) {
                        EmptyStateCard(
                            icon = Icons.Rounded.People,
                            title = "Koi grahak nahi mila",
                            subtitle = if (searchQuery.isNotBlank() || selectedFilter != CustomerFilter.ALL) {
                                "Filter badal kar dekhein ya naya grahak add karein."
                            } else {
                                "Apne rozana doodh lene wale grahak yahan jodein."
                            },
                            ctaLabel = "+ Naya Grahak",
                            onCtaClick = onAddCustomer,
                        )
                    }
                }
            } else {
                items(filteredCustomers, key = { it.id }) { customer ->
                    val balance = uiState.balances[customer.id]
                    Box(modifier = Modifier.widthIn(max = 700.dp)) {
                        CustomerListCard(
                            customer = customer,
                            balance = balance,
                            onClick = { onCustomerClick(customer.id) },
                        )
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = onAddCustomer,
            containerColor = DeepEmerald,
            contentColor = Color.White,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 20.dp, bottom = 92.dp)
                .testTag("add_customer_fab"),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(Icons.Rounded.PersonAdd, contentDescription = "Naya Grahak")
                Text("Naya Grahak", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun CustomerListCard(
    customer: Customer,
    balance: com.example.domain.model.CustomerBalance?,
    onClick: () -> Unit,
) {
    GlassCard(
        onClick = onClick,
        modifier = Modifier.testTag("customer_card_${customer.id}"),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            CustomerAvatar(name = customer.name, size = 48.dp)
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = customer.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (!customer.active) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(6.dp),
                        ) {
                            Text(
                                text = "Band",
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }
                }

                if (customer.phone.isNotBlank()) {
                    Text(
                        text = customer.phone,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    MilkTypeChip(milkType = customer.milkTypeEnum)
                    Surface(
                        color = MintEmerald.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(0.5.dp, DeepEmerald.copy(alpha = 0.2f)),
                    ) {
                        Text(
                            text = "${LedgerEngine.formatLiters(customer.dailyQuantity)} • ${customer.scheduleEnum.label}",
                            style = MaterialTheme.typography.labelSmall.merge(TabularStyle),
                            color = DeepEmerald,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                        )
                    }
                }
            }

            BalanceBadge(
                balance = balance,
                billingModel = customer.billingEnum,
            )
        }
    }
}
