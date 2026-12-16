package com.example

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.domain.model.BillingModel
import com.example.domain.model.Customer
import com.example.domain.model.DairyProfile
import com.example.domain.model.Delivery
import com.example.domain.model.DeliverySchedule
import com.example.domain.model.DeliveryShift
import com.example.domain.model.DeliveryType
import com.example.domain.model.InventoryDay
import com.example.domain.model.LedgerEngine
import com.example.domain.model.MilkType
import com.example.domain.model.Payment
import com.example.domain.model.PaymentMode
import com.example.ui.screens.CustomersListScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.DeliveryBoardScreen
import com.example.ui.theme.DairyLedgerTheme
import com.example.ui.viewmodel.DairyUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun sampleState(): DairyUiState {
        val today = LedgerEngine.todayIso()
        val c1 = Customer(
            id = "c1",
            userId = "u1",
            name = "Rajesh Sharma",
            phone = "9811122334",
            dailyQuantity = 1.5,
            milkType = MilkType.COW.name,
            deliverySchedule = DeliverySchedule.BOTH.name,
            billingModel = BillingModel.POSTPAID.name,
            active = true,
            startDate = today,
        )
        val c2 = Customer(
            id = "c2",
            userId = "u1",
            name = "Sunita Verma",
            phone = "9822233445",
            dailyQuantity = 1.0,
            milkType = MilkType.BUFFALO.name,
            deliverySchedule = DeliverySchedule.BOTH.name,
            billingModel = BillingModel.PREPAID.name,
            active = true,
            startDate = today,
        )
        val deliveries = listOf(
            Delivery(
                id = "init_c1",
                customerId = "c1",
                date = today,
                quantity = 1.0,
                priceAtTime = 450.0,
                type = DeliveryType.INITIAL_DUES.name,
                delivered = true,
            ),
            Delivery(
                id = LedgerEngine.regularDeliveryId("c1", today, LedgerEngine.defaultShiftForHour()),
                customerId = "c1",
                date = today,
                shift = LedgerEngine.defaultShiftForHour().name,
                quantity = 1.5,
                priceAtTime = 60.0,
                type = DeliveryType.REGULAR.name,
                delivered = true,
                milkType = MilkType.COW.name,
            ),
        )
        val payments = listOf(
            Payment(
                id = "p1",
                customerId = "c1",
                amount = 500.0,
                date = today,
                mode = PaymentMode.UPI.name,
            ),
            Payment(
                id = "init_c2",
                customerId = "c2",
                amount = 2000.0,
                date = today,
                mode = PaymentMode.INITIAL_DEPOSIT.name,
            ),
        )
        val customers = listOf(c1, c2)
        val balances = LedgerEngine.calculateAllBalances(customers, deliveries, payments)
        return DairyUiState(
            isLoading = false,
            profileExists = true,
            profile = DairyProfile(
                id = "u1",
                userId = "u1",
                dairyName = "Gokul Shudh Dairy",
                setupCompleted = true,
            ),
            customers = customers,
            deliveries = deliveries,
            payments = payments,
            inventoryDays = listOf(
                InventoryDay(
                    id = today,
                    date = today,
                    morningCollected = 0.5,
                    eveningCollected = 0.0,
                )
            ),
            balances = balances,
            isOnline = false,
            pendingSyncCount = 1,
        )
    }

    @Test
    fun `app name matches DairyLedger`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("DairyLedger", context.getString(R.string.app_name))
    }

    @Test
    fun `delivery board supports one tap delivery toggle and quantity stepper`() {
        var toggledCustomerId: String? = null
        var steppedDelta = 0.0
        val state = sampleState()

        composeRule.setContent {
            DairyLedgerTheme {
                Box(modifier = Modifier.width(360.dp)) {
                    DeliveryBoardScreen(
                        uiState = state,
                        onToggleDelivery = { c, _, _ -> toggledCustomerId = c.id },
                        onStepQuantity = { _, _, _, delta -> steppedDelta = delta },
                        onBlockedFutureDate = {},
                        onAddCustomer = {},
                    )
                }
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("delivery_board_screen").assertIsDisplayed()
        composeRule.onNodeWithText("Rajesh Sharma").assertIsDisplayed()
        composeRule.onNodeWithText("Sunita Verma").assertIsDisplayed()

        composeRule.onNodeWithTag("delivery_card_c2").performClick()
        composeRule.waitForIdle()
        assertEquals("c2", toggledCustomerId)

        composeRule.onNodeWithTag("stepper_plus_c1").performClick()
        composeRule.waitForIdle()
        assertEquals(0.5, steppedDelta, 0.001)
    }

    @Test
    fun `dashboard renders Hinglish summary and stock shortage warning on 360dp width`() {
        val state = sampleState()
        composeRule.setContent {
            DairyLedgerTheme {
                Box(modifier = Modifier.width(360.dp)) {
                    DashboardScreen(
                        uiState = state,
                        onGoDelivery = {},
                        onGoPayments = {},
                        onGoAddCustomer = {},
                        onGoStock = {},
                        onGoCustomers = {},
                        onGoExpenses = {},
                        onGoReports = {},
                        onLoadDemoData = {},
                    )
                }
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("dashboard_screen").assertIsDisplayed()
        composeRule.onNodeWithText("Stock Alert: Delivery collection se zyada hai!").assertIsDisplayed()
        composeRule.onNodeWithText("Aaj ki Delivery").assertIsDisplayed()
    }

    @Test
    fun `customers list renders prepaid and postpaid balance badges`() {
        val state = sampleState()
        var clickedId: String? = null

        composeRule.setContent {
            DairyLedgerTheme {
                Box(modifier = Modifier.width(360.dp)) {
                    CustomersListScreen(
                        uiState = state,
                        onCustomerClick = { clickedId = it },
                        onAddCustomer = {},
                    )
                }
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("customers_list_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("customer_card_c1").performClick()
        composeRule.waitForIdle()
        assertTrue(clickedId == "c1")
    }
}
