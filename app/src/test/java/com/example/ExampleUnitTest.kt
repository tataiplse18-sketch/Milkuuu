package com.example

import com.example.domain.model.BillingModel
import com.example.domain.model.Customer
import com.example.domain.model.DairyProfile
import com.example.domain.model.Delivery
import com.example.domain.model.DeliverySchedule
import com.example.domain.model.DeliveryShift
import com.example.domain.model.DeliveryType
import com.example.domain.model.Expense
import com.example.domain.model.ExpenseCategory
import com.example.domain.model.InventoryDay
import com.example.domain.model.LedgerEngine
import com.example.domain.model.MilkType
import com.example.domain.model.Payment
import com.example.domain.model.PaymentMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    private val profile = DairyProfile(
        id = "owner1",
        userId = "owner1",
        dairyName = "Gokul Shudh Dairy",
        cowRate = 60.0,
        buffaloRate = 80.0,
        mixedRate = 70.0,
        setupCompleted = true,
    )

    @Test
    fun `postpaid opening udhar plus delivery minus payment equals exact 40`() {
        val customer = Customer(
            id = "c1",
            userId = "owner1",
            name = "Rajesh Sharma",
            dailyQuantity = 1.5,
            milkType = MilkType.COW.name,
            deliverySchedule = DeliverySchedule.MORNING.name,
            billingModel = BillingModel.POSTPAID.name,
            active = true,
            startDate = "2026-04-01",
        )
        val deliveries = listOf(
            Delivery(
                id = "init_c1",
                customerId = "c1",
                date = "2026-04-01",
                shift = DeliveryShift.MORNING.name,
                quantity = 1.0,
                priceAtTime = 450.0,
                type = DeliveryType.INITIAL_DUES.name,
                delivered = true,
                milkType = MilkType.COW.name,
            ),
            Delivery(
                id = LedgerEngine.regularDeliveryId("c1", "2026-04-02", DeliveryShift.MORNING),
                customerId = "c1",
                date = "2026-04-02",
                shift = DeliveryShift.MORNING.name,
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
                date = "2026-04-02",
                mode = PaymentMode.UPI.name,
            )
        )

        val balance = LedgerEngine.calculateCustomerBalance(customer, deliveries, payments)
        assertEquals(540.0, balance.totalDeliveryCost, 0.001)
        assertEquals(500.0, balance.totalPayments, 0.001)
        assertEquals(40.0, balance.totalOutstanding, 0.001)
        assertEquals(0.0, balance.walletBalance, 0.001)

        val ledger = LedgerEngine.buildCustomerLedger(customer, deliveries, payments)
        assertEquals(3, ledger.size)
        assertEquals(40.0, ledger.last().runningBalance, 0.001)

        val calendar = LedgerEngine.buildMonthlyCalendar("c1", "2026-04", customer, deliveries, payments)
        val apr2 = calendar.first { it.dateIso == "2026-04-02" }
        assertEquals(1.5, apr2.totalLiters, 0.001)
        assertEquals(500.0, apr2.paymentAmount, 0.001)
        assertTrue(apr2.hasDeliveredMilk)

        val invoice = LedgerEngine.buildInvoiceData(profile, customer, "2026-04", deliveries, payments)
        assertEquals(40.0, invoice.closingOutstanding, 0.001)
        assertEquals(1.5, invoice.totalLitersInMonth, 0.001)
        assertEquals(540.0, invoice.totalMilkCostInMonth, 0.001)
        assertEquals(500.0, invoice.totalPaidInMonth, 0.001)
    }

    @Test
    fun `prepaid wallet deducts delivery cost and warns when low or negative`() {
        val customer = Customer(
            id = "c2",
            name = "Sunita Verma",
            dailyQuantity = 1.0,
            milkType = MilkType.BUFFALO.name,
            billingModel = BillingModel.PREPAID.name,
            startDate = "2026-04-01",
        )
        val initPayment = Payment(
            id = "init_c2",
            customerId = "c2",
            amount = 2000.0,
            date = "2026-04-01",
            mode = PaymentMode.INITIAL_DEPOSIT.name,
        )
        val d1 = Delivery(
            id = "d1",
            customerId = "c2",
            date = "2026-04-01",
            shift = DeliveryShift.MORNING.name,
            quantity = 1.0,
            priceAtTime = 80.0,
            type = DeliveryType.REGULAR.name,
            delivered = true,
            milkType = MilkType.BUFFALO.name,
        )

        val bal1 = LedgerEngine.calculateCustomerBalance(customer, listOf(d1), listOf(initPayment))
        assertEquals(1920.0, bal1.walletBalance, 0.001)
        assertEquals(0.0, bal1.totalOutstanding, 0.001)
        assertFalse(bal1.isLowWallet)
        assertFalse(bal1.isWalletExhausted)

        val heavyDelivery = d1.copy(id = "d2", quantity = 23.0, priceAtTime = 80.0) // 1840
        val balLow = LedgerEngine.calculateCustomerBalance(customer, listOf(d1, heavyDelivery), listOf(initPayment))
        assertEquals(80.0, balLow.walletBalance, 0.001)
        assertTrue(balLow.isLowWallet)
        assertFalse(balLow.isWalletExhausted)

        val extraDelivery = d1.copy(id = "d3", quantity = 2.0, priceAtTime = 80.0) // 160 -> -80
        val balNeg = LedgerEngine.calculateCustomerBalance(
            customer,
            listOf(d1, heavyDelivery, extraDelivery),
            listOf(initPayment),
        )
        assertEquals(-80.0, balNeg.walletBalance, 0.001)
        assertEquals(0.0, balNeg.totalOutstanding, 0.001)
        assertTrue(balNeg.isWalletExhausted)
    }

    @Test
    fun `undo delivery reverts balance and rate freeze preserves history`() {
        val customer = Customer(
            id = "c3",
            name = "Anil Gupta",
            dailyQuantity = 2.0,
            milkType = MilkType.COW.name,
            billingModel = BillingModel.POSTPAID.name,
        )
        val dOldRate = Delivery(
            id = LedgerEngine.regularDeliveryId("c3", "2026-04-01", DeliveryShift.MORNING),
            customerId = "c3",
            date = "2026-04-01",
            shift = DeliveryShift.MORNING.name,
            quantity = 2.0,
            priceAtTime = 60.0,
            type = DeliveryType.REGULAR.name,
            delivered = true,
            milkType = MilkType.COW.name,
        )
        val dNewRate = Delivery(
            id = LedgerEngine.regularDeliveryId("c3", "2026-04-02", DeliveryShift.MORNING),
            customerId = "c3",
            date = "2026-04-02",
            shift = DeliveryShift.MORNING.name,
            quantity = 2.0,
            priceAtTime = 65.0,
            type = DeliveryType.REGULAR.name,
            delivered = true,
            milkType = MilkType.COW.name,
        )

        val withBoth = LedgerEngine.calculateCustomerBalance(customer, listOf(dOldRate, dNewRate), emptyList())
        assertEquals(250.0, withBoth.totalOutstanding, 0.001)

        // Undo second delivery
        val afterUndo = LedgerEngine.calculateCustomerBalance(customer, listOf(dOldRate), emptyList())
        assertEquals(120.0, afterUndo.totalOutstanding, 0.001)

        // Overpayment floors outstanding at 0 and records advanceCredit
        val overpay = Payment(id = "p_over", customerId = "c3", amount = 200.0, date = "2026-04-02")
        val afterPay = LedgerEngine.calculateCustomerBalance(customer, listOf(dOldRate), listOf(overpay))
        assertEquals(0.0, afterPay.totalOutstanding, 0.001)
        assertEquals(80.0, afterPay.advanceCredit, 0.001)
    }

    @Test
    fun `stock calculation tracks remaining and flags shortage warning`() {
        val inv = InventoryDay(id = "2026-04-02", date = "2026-04-02", morningCollected = 15.0, eveningCollected = 0.0)
        val deliveries = listOf(
            Delivery(
                id = "d1",
                date = "2026-04-02",
                shift = DeliveryShift.MORNING.name,
                quantity = 1.5,
                priceAtTime = 60.0,
                type = DeliveryType.REGULAR.name,
                delivered = true,
            ),
            Delivery(
                id = "init",
                date = "2026-04-02",
                quantity = 1.0,
                priceAtTime = 450.0,
                type = DeliveryType.INITIAL_DUES.name,
                delivered = true,
            ),
        )

        val stockOk = LedgerEngine.calculateStockSummary("2026-04-02", inv, deliveries)
        assertEquals(15.0, stockOk.totalCollected, 0.001)
        assertEquals(1.5, stockOk.totalDelivered, 0.001)
        assertEquals(13.5, stockOk.remaining, 0.001)
        assertFalse(stockOk.hasShortageWarning)

        val heavyDeliveries = deliveries + Delivery(
            id = "d2",
            date = "2026-04-02",
            shift = DeliveryShift.EVENING.name,
            quantity = 14.0,
            priceAtTime = 60.0,
            type = DeliveryType.REGULAR.name,
            delivered = true,
        )
        val stockShort = LedgerEngine.calculateStockSummary("2026-04-02", inv, heavyDeliveries)
        assertEquals(-0.5, stockShort.remaining, 0.001)
        assertTrue(stockShort.hasShortageWarning)
    }

    @Test
    fun `monthly report matches revenue expenses profit and milk liters`() {
        val deliveries = listOf(
            Delivery(id = "init", date = "2026-04-01", quantity = 1.0, priceAtTime = 500.0, type = DeliveryType.INITIAL_DUES.name, delivered = true),
            Delivery(id = "d1", date = "2026-04-01", quantity = 2.0, priceAtTime = 60.0, type = DeliveryType.REGULAR.name, delivered = true, milkType = MilkType.COW.name),
            Delivery(id = "d2", date = "2026-04-02", quantity = 1.5, priceAtTime = 80.0, type = DeliveryType.REGULAR.name, delivered = true, milkType = MilkType.BUFFALO.name),
            Delivery(id = "d3", date = "2026-04-03", quantity = 1.0, priceAtTime = 70.0, type = DeliveryType.EXTRA.name, delivered = true, milkType = MilkType.MIXED.name),
        )
        val payments = listOf(
            Payment(id = "initp", amount = 2000.0, date = "2026-04-01", mode = PaymentMode.INITIAL_DEPOSIT.name),
            Payment(id = "p1", amount = 250.0, date = "2026-04-03", mode = PaymentMode.CASH.name),
        )
        val expenses = listOf(
            Expense(id = "e1", amount = 120.0, category = ExpenseCategory.FODDER.name, date = "2026-04-02"),
            Expense(id = "e2", amount = 30.0, category = ExpenseCategory.FUEL.name, date = "2026-04-03"),
        )

        val summary = LedgerEngine.calculateMonthlySummary("2026-04", deliveries, payments, expenses)
        assertEquals(310.0, summary.revenue, 0.001) // 120 + 120 + 70
        assertEquals(250.0, summary.paymentsCollected, 0.001) // excludes INITIAL_DEPOSIT
        assertEquals(150.0, summary.expenses, 0.001)
        assertEquals(160.0, summary.profit, 0.001)
        assertEquals(2.0, summary.cowLiters, 0.001)
        assertEquals(1.5, summary.buffaloLiters, 0.001)
        assertEquals(1.0, summary.mixedLiters, 0.001)
        assertEquals(4.5, summary.totalLiters, 0.001)
    }

    @Test
    fun `deterministic regular delivery ID prevents duplicates`() {
        val id1 = LedgerEngine.regularDeliveryId("cust42", "2026-04-10", DeliveryShift.MORNING)
        val id2 = LedgerEngine.regularDeliveryId("cust42", "2026-04-10", DeliveryShift.MORNING)
        val idEvening = LedgerEngine.regularDeliveryId("cust42", "2026-04-10", DeliveryShift.EVENING)
        assertEquals(id1, id2)
        assertFalse(id1 == idEvening)
    }
}
