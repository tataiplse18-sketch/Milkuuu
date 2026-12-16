package com.example.domain.model

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max

object LedgerEngine {

    fun round2(value: Double): Double {
        if (value.isNaN() || value.isInfinite()) return 0.0
        return BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP).toDouble()
    }

    fun calculateCustomerBalance(
        customer: Customer,
        deliveries: List<Delivery>,
        payments: List<Payment>,
    ): CustomerBalance {
        val totalDeliveryCost = round2(
            deliveries
                .asSequence()
                .filter { it.customerId == customer.id && it.delivered }
                .sumOf { round2(it.quantity * it.priceAtTime) }
        )
        val totalPayments = round2(
            payments
                .asSequence()
                .filter { it.customerId == customer.id }
                .sumOf { it.amount }
        )

        return when (customer.billingEnum) {
            BillingModel.PREPAID -> {
                val wallet = round2(totalPayments - totalDeliveryCost)
                CustomerBalance(
                    customerId = customer.id,
                    billingModel = BillingModel.PREPAID,
                    totalDeliveryCost = totalDeliveryCost,
                    totalPayments = totalPayments,
                    walletBalance = wallet,
                    totalOutstanding = 0.0,
                    advanceCredit = if (wallet > 0.0) wallet else 0.0,
                )
            }
            BillingModel.POSTPAID -> {
                val net = round2(totalDeliveryCost - totalPayments)
                CustomerBalance(
                    customerId = customer.id,
                    billingModel = BillingModel.POSTPAID,
                    totalDeliveryCost = totalDeliveryCost,
                    totalPayments = totalPayments,
                    walletBalance = 0.0,
                    totalOutstanding = max(0.0, net),
                    advanceCredit = if (net < 0.0) round2(-net) else 0.0,
                )
            }
        }
    }

    fun calculateAllBalances(
        customers: List<Customer>,
        deliveries: List<Delivery>,
        payments: List<Payment>,
    ): Map<String, CustomerBalance> {
        val deliveriesByCustomer = deliveries.groupBy { it.customerId }
        val paymentsByCustomer = payments.groupBy { it.customerId }
        return customers.associate { customer ->
            customer.id to calculateCustomerBalance(
                customer = customer,
                deliveries = deliveriesByCustomer[customer.id].orEmpty(),
                payments = paymentsByCustomer[customer.id].orEmpty(),
            )
        }
    }

    fun buildCustomerLedger(
        customer: Customer,
        deliveries: List<Delivery>,
        payments: List<Payment>,
    ): List<LedgerEntry> {
        data class RawEvent(
            val id: String,
            val date: String,
            val sortOrder: Int,
            val tsMillis: Long,
            val kind: LedgerKind,
            val title: String,
            val subtitle: String,
            val debit: Double,
            val credit: Double,
        )

        val events = mutableListOf<RawEvent>()

        deliveries
            .filter { it.customerId == customer.id && it.delivered }
            .forEach { d ->
                val amount = round2(d.quantity * d.priceAtTime)
                val kind = when (d.typeEnum) {
                    DeliveryType.REGULAR -> LedgerKind.DELIVERY
                    DeliveryType.INITIAL_DUES -> LedgerKind.INITIAL_DUES
                    DeliveryType.EXTRA -> LedgerKind.EXTRA
                    DeliveryType.ADJUSTMENT -> LedgerKind.ADJUSTMENT
                }
                val title = when (d.typeEnum) {
                    DeliveryType.REGULAR -> "${d.shiftEnum.label} • ${d.milkTypeEnum.label} (${formatLiters(d.quantity)})"
                    DeliveryType.INITIAL_DUES -> "Opening Udhar (Initial Dues)"
                    DeliveryType.EXTRA -> "Extra Milk (${formatLiters(d.quantity)} ${d.milkTypeEnum.label})"
                    DeliveryType.ADJUSTMENT -> "Balance Adjustment (Debit)"
                }
                val subtitle = when (d.typeEnum) {
                    DeliveryType.REGULAR, DeliveryType.EXTRA ->
                        "@ ${formatInr(d.priceAtTime)}/L" + if (!d.note.isNullOrBlank()) " • ${d.note}" else ""
                    else -> d.note ?: d.typeEnum.label
                }
                val order = when (d.typeEnum) {
                    DeliveryType.INITIAL_DUES -> 0
                    DeliveryType.REGULAR -> if (d.shiftEnum == DeliveryShift.MORNING) 1 else 2
                    DeliveryType.EXTRA -> 3
                    DeliveryType.ADJUSTMENT -> 4
                }
                events += RawEvent(
                    id = "del_${d.id}",
                    date = d.date,
                    sortOrder = order,
                    tsMillis = d.createdAt?.toDate()?.time ?: 0L,
                    kind = kind,
                    title = title,
                    subtitle = subtitle,
                    debit = amount,
                    credit = 0.0,
                )
            }

        payments
            .filter { it.customerId == customer.id }
            .forEach { p ->
                val kind = when (p.modeEnum) {
                    PaymentMode.INITIAL_DEPOSIT -> LedgerKind.INITIAL_DEPOSIT
                    PaymentMode.ADJUSTMENT -> LedgerKind.ADJUSTMENT
                    else -> LedgerKind.PAYMENT
                }
                val title = when (p.modeEnum) {
                    PaymentMode.INITIAL_DEPOSIT -> "Opening Wallet (Initial Deposit)"
                    PaymentMode.ADJUSTMENT -> "Balance Adjustment (Credit)"
                    else -> "Payment Jama (${p.modeEnum.label})"
                }
                val subtitle = p.note?.takeIf { it.isNotBlank() } ?: p.modeEnum.label
                val order = if (p.modeEnum == PaymentMode.INITIAL_DEPOSIT) 0 else 5
                events += RawEvent(
                    id = "pay_${p.id}",
                    date = p.date,
                    sortOrder = order,
                    tsMillis = p.createdAt?.toDate()?.time ?: 0L,
                    kind = kind,
                    title = title,
                    subtitle = subtitle,
                    debit = 0.0,
                    credit = round2(p.amount),
                )
            }

        val sorted = events.sortedWith(
            compareBy<RawEvent> { it.date }
                .thenBy { it.sortOrder }
                .thenBy { it.tsMillis }
                .thenBy { it.id }
        )

        var running = 0.0
        return sorted.map { ev ->
            running = when (customer.billingEnum) {
                BillingModel.POSTPAID -> round2(running + ev.debit - ev.credit)
                BillingModel.PREPAID -> round2(running + ev.credit - ev.debit)
            }
            LedgerEntry(
                id = ev.id,
                customerId = customer.id,
                customerName = customer.name,
                date = ev.date,
                kind = ev.kind,
                title = ev.title,
                subtitle = ev.subtitle,
                debitAmount = ev.debit,
                creditAmount = ev.credit,
                runningBalance = running,
                sortTimestampMillis = ev.tsMillis,
            )
        }
    }

    fun buildUnifiedLedger(
        customers: List<Customer>,
        deliveries: List<Delivery>,
        payments: List<Payment>,
        customerIdFilter: String? = null,
        yearMonthFilter: String? = null,
    ): List<LedgerEntry> {
        val targetCustomers = if (customerIdFilter.isNullOrBlank()) {
            customers
        } else {
            customers.filter { it.id == customerIdFilter }
        }
        val allEntries = targetCustomers.flatMap { customer ->
            buildCustomerLedger(customer, deliveries, payments)
        }
        val filtered = if (yearMonthFilter.isNullOrBlank()) {
            allEntries
        } else {
            allEntries.filter { it.date.startsWith(yearMonthFilter) }
        }
        return filtered.sortedWith(
            compareByDescending<LedgerEntry> { it.date }
                .thenByDescending { it.sortTimestampMillis }
                .thenBy { it.customerName }
        )
    }

    fun calculateStockSummary(
        date: String,
        inventoryDay: InventoryDay?,
        deliveries: List<Delivery>,
    ): StockSummary {
        val dayDeliveries = deliveries.filter {
            it.date == date &&
                it.delivered &&
                (it.typeEnum == DeliveryType.REGULAR || it.typeEnum == DeliveryType.EXTRA)
        }
        val morningDelivered = round2(
            dayDeliveries.filter { it.shiftEnum == DeliveryShift.MORNING }.sumOf { it.quantity }
        )
        val eveningDelivered = round2(
            dayDeliveries.filter { it.shiftEnum == DeliveryShift.EVENING }.sumOf { it.quantity }
        )
        val totalDelivered = round2(morningDelivered + eveningDelivered)

        val morningCollected = round2(inventoryDay?.morningCollected ?: 0.0)
        val eveningCollected = round2(inventoryDay?.eveningCollected ?: 0.0)
        val totalCollected = round2(morningCollected + eveningCollected)
        val remaining = round2(totalCollected - totalDelivered)

        return StockSummary(
            date = date,
            morningCollected = morningCollected,
            eveningCollected = eveningCollected,
            totalCollected = totalCollected,
            morningDelivered = morningDelivered,
            eveningDelivered = eveningDelivered,
            totalDelivered = totalDelivered,
            remaining = remaining,
            hasShortageWarning = totalDelivered > totalCollected,
            notes = inventoryDay?.notes.orEmpty(),
        )
    }

    fun calculateMonthlySummary(
        yearMonth: String,
        deliveries: List<Delivery>,
        payments: List<Payment>,
        expenses: List<Expense>,
    ): MonthlySummary {
        val monthDeliveries = deliveries.filter {
            it.date.startsWith(yearMonth) &&
                it.delivered &&
                it.typeEnum != DeliveryType.INITIAL_DUES
        }
        val revenue = round2(monthDeliveries.sumOf { round2(it.quantity * it.priceAtTime) })

        val milkDeliveries = monthDeliveries.filter {
            it.typeEnum == DeliveryType.REGULAR || it.typeEnum == DeliveryType.EXTRA
        }
        val cowLiters = round2(milkDeliveries.filter { it.milkTypeEnum == MilkType.COW }.sumOf { it.quantity })
        val buffaloLiters = round2(milkDeliveries.filter { it.milkTypeEnum == MilkType.BUFFALO }.sumOf { it.quantity })
        val mixedLiters = round2(milkDeliveries.filter { it.milkTypeEnum == MilkType.MIXED }.sumOf { it.quantity })
        val totalLiters = round2(cowLiters + buffaloLiters + mixedLiters)

        val monthPayments = payments.filter {
            it.date.startsWith(yearMonth) && it.modeEnum != PaymentMode.INITIAL_DEPOSIT
        }
        val paymentsCollected = round2(monthPayments.sumOf { it.amount })

        val monthExpenses = expenses.filter { it.date.startsWith(yearMonth) }
        val totalExpenses = round2(monthExpenses.sumOf { it.amount })

        val profit = round2(revenue - totalExpenses)

        return MonthlySummary(
            yearMonth = yearMonth,
            revenue = revenue,
            paymentsCollected = paymentsCollected,
            expenses = totalExpenses,
            profit = profit,
            cowLiters = cowLiters,
            buffaloLiters = buffaloLiters,
            mixedLiters = mixedLiters,
            totalLiters = totalLiters,
        )
    }

    fun buildMonthlyCalendar(
        customerId: String,
        yearMonth: String,
        customer: Customer?,
        deliveries: List<Delivery>,
        payments: List<Payment>,
    ): List<CalendarDayCell> {
        val parts = yearMonth.split("-")
        if (parts.size != 2) return emptyList()
        val year = parts[0].toIntOrNull() ?: return emptyList()
        val month = parts[1].toIntOrNull() ?: return emptyList()

        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month - 1)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        val today = todayIso()

        val custDeliveries = deliveries.filter {
            it.customerId == customerId &&
                it.date.startsWith(yearMonth) &&
                it.delivered &&
                (it.typeEnum == DeliveryType.REGULAR || it.typeEnum == DeliveryType.EXTRA)
        }.groupBy { it.date }

        val custPayments = payments.filter {
            it.customerId == customerId && it.date.startsWith(yearMonth)
        }.groupBy { it.date }

        return (1..daysInMonth).map { day ->
            val dateIso = String.format(Locale.US, "%04d-%02d-%02d", year, month, day)
            val dayLiters = round2(custDeliveries[dateIso].orEmpty().sumOf { it.quantity })
            val dayPaid = round2(custPayments[dateIso].orEmpty().sumOf { it.amount })
            val scheduledNotDelivered = dayLiters == 0.0 &&
                dateIso <= today &&
                customer != null &&
                customer.active &&
                customer.startDate.isNotBlank() &&
                dateIso >= customer.startDate
            CalendarDayCell(
                dayOfMonth = day,
                dateIso = dateIso,
                totalLiters = dayLiters,
                hasDeliveredMilk = dayLiters > 0.0,
                paymentAmount = dayPaid,
                isScheduledNotDelivered = scheduledNotDelivered,
            )
        }
    }

    fun buildInvoiceData(
        profile: DairyProfile,
        customer: Customer,
        yearMonth: String,
        deliveries: List<Delivery>,
        payments: List<Payment>,
    ): InvoiceData {
        val monthStart = "$yearMonth-01"
        val priorDeliveries = deliveries.filter {
            it.customerId == customer.id && it.delivered && it.date < monthStart
        }
        val priorPayments = payments.filter {
            it.customerId == customer.id && it.date < monthStart
        }
        val priorDebit = round2(priorDeliveries.sumOf { round2(it.quantity * it.priceAtTime) })
        val priorCredit = round2(priorPayments.sumOf { it.amount })

        // Positive means dues owed (for postpaid) or wallet credit (for prepaid)
        val openingDuesOrCredit = when (customer.billingEnum) {
            BillingModel.POSTPAID -> round2(priorDebit - priorCredit)
            BillingModel.PREPAID -> round2(priorCredit - priorDebit)
        }

        val monthDeliveries = deliveries
            .filter { it.customerId == customer.id && it.delivered && it.date.startsWith(yearMonth) }
            .sortedWith(compareBy<Delivery> { it.date }.thenBy { it.shift })

        val rows = monthDeliveries.map { d ->
            val desc = when (d.typeEnum) {
                DeliveryType.REGULAR -> "${d.shiftEnum.label} • ${d.milkTypeEnum.label}"
                DeliveryType.EXTRA -> "Extra • ${d.milkTypeEnum.label}"
                DeliveryType.INITIAL_DUES -> "Opening Udhar"
                DeliveryType.ADJUSTMENT -> "Balance Adjustment"
            }
            InvoiceRow(
                date = d.date,
                description = desc,
                quantity = d.quantity,
                rate = d.priceAtTime,
                amount = round2(d.quantity * d.priceAtTime),
            )
        }

        val totalLiters = round2(
            monthDeliveries
                .filter { it.typeEnum == DeliveryType.REGULAR || it.typeEnum == DeliveryType.EXTRA }
                .sumOf { it.quantity }
        )
        val totalMilkCostInMonth = round2(rows.sumOf { it.amount })

        val monthPayments = payments
            .filter { it.customerId == customer.id && it.date.startsWith(yearMonth) }
            .sortedBy { it.date }
        val totalPaidInMonth = round2(monthPayments.sumOf { it.amount })

        val closingOutstanding: Double
        val closingWallet: Double
        when (customer.billingEnum) {
            BillingModel.POSTPAID -> {
                val net = round2(openingDuesOrCredit + totalMilkCostInMonth - totalPaidInMonth)
                closingOutstanding = max(0.0, net)
                closingWallet = if (net < 0.0) round2(-net) else 0.0
            }
            BillingModel.PREPAID -> {
                val netWallet = round2(openingDuesOrCredit + totalPaidInMonth - totalMilkCostInMonth)
                closingWallet = netWallet
                closingOutstanding = 0.0
            }
        }

        return InvoiceData(
            profile = profile,
            customer = customer,
            yearMonth = yearMonth,
            openingDuesOrCredit = openingDuesOrCredit,
            rows = rows,
            totalLitersInMonth = totalLiters,
            totalMilkCostInMonth = totalMilkCostInMonth,
            paymentsInMonth = monthPayments,
            totalPaidInMonth = totalPaidInMonth,
            closingOutstanding = closingOutstanding,
            closingWallet = closingWallet,
        )
    }

    fun regularDeliveryId(customerId: String, date: String, shift: DeliveryShift): String =
        "reg_${customerId}_${date}_${shift.name}"

    fun todayIso(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    fun currentYearMonth(): String =
        SimpleDateFormat("yyyy-MM", Locale.US).format(Date())

    fun isFutureDate(dateIso: String): Boolean =
        dateIso > todayIso()

    fun shiftDate(dateIso: String, deltaDays: Int): String {
        return try {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val parsed = sdf.parse(dateIso) ?: return todayIso()
            val cal = Calendar.getInstance().apply {
                time = parsed
                add(Calendar.DAY_OF_MONTH, deltaDays)
            }
            sdf.format(cal.time)
        } catch (_: Exception) {
            todayIso()
        }
    }

    fun shiftYearMonth(yearMonth: String, deltaMonths: Int): String {
        return try {
            val sdf = SimpleDateFormat("yyyy-MM", Locale.US)
            val parsed = sdf.parse(yearMonth) ?: return currentYearMonth()
            val cal = Calendar.getInstance().apply {
                time = parsed
                add(Calendar.MONTH, deltaMonths)
            }
            sdf.format(cal.time)
        } catch (_: Exception) {
            currentYearMonth()
        }
    }

    fun lastNMonths(count: Int, anchorYearMonth: String = currentYearMonth()): List<String> =
        ((count - 1) downTo 0).map { offset -> shiftYearMonth(anchorYearMonth, -offset) }

    fun formatMonthLabel(yearMonth: String): String {
        return try {
            val inFmt = SimpleDateFormat("yyyy-MM", Locale.US)
            val outFmt = SimpleDateFormat("MMM yyyy", Locale.US)
            outFmt.format(inFmt.parse(yearMonth) ?: Date())
        } catch (_: Exception) {
            yearMonth
        }
    }

    fun formatDateDisplay(dateIso: String): String {
        return try {
            val inFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val outFmt = SimpleDateFormat("dd MMM yyyy", Locale.US)
            outFmt.format(inFmt.parse(dateIso) ?: Date())
        } catch (_: Exception) {
            dateIso
        }
    }

    fun formatShortDate(dateIso: String): String {
        return try {
            val inFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val outFmt = SimpleDateFormat("dd MMM", Locale.US)
            outFmt.format(inFmt.parse(dateIso) ?: Date())
        } catch (_: Exception) {
            dateIso
        }
    }

    fun formatInr(amount: Double): String {
        val rounded = round2(amount)
        val sign = if (rounded < 0) "-" else ""
        val absVal = abs(rounded)
        val format = NumberFormat.getNumberInstance(Locale("en", "IN"))
        val hasFraction = abs(absVal - absVal.toLong()) > 0.005
        format.minimumFractionDigits = if (hasFraction) 2 else 0
        format.maximumFractionDigits = 2
        return "${sign}₹${format.format(absVal)}"
    }

    fun formatLiters(qty: Double): String {
        val r = round2(qty)
        return if (abs(r - r.toLong()) < 0.005) {
            "${r.toLong()}L"
        } else {
            val formatted = BigDecimal.valueOf(r).stripTrailingZeros().toPlainString()
            "${formatted}L"
        }
    }

    fun greetingHinglish(hourOfDay: Int = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)): String =
        when (hourOfDay) {
            in 4..11 -> "Suprabhat"
            in 12..16 -> "Namaste"
            else -> "Shubh Sandhya"
        }

    fun defaultShiftForHour(hourOfDay: Int = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)): DeliveryShift =
        if (hourOfDay < 15) DeliveryShift.MORNING else DeliveryShift.EVENING
}
