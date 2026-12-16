package com.example.domain.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class MilkType(val label: String, val shortCode: String) {
    COW("Cow", "C"),
    BUFFALO("Buffalo", "B"),
    MIXED("Mixed", "M");

    companion object {
        fun fromRaw(raw: String?): MilkType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: COW
    }
}

enum class DeliverySchedule(val label: String) {
    MORNING("Subah"),
    EVENING("Shaam"),
    BOTH("Dono (Subah+Shaam)");

    fun includesShift(shift: DeliveryShift): Boolean = when (this) {
        MORNING -> shift == DeliveryShift.MORNING
        EVENING -> shift == DeliveryShift.EVENING
        BOTH -> true
    }

    companion object {
        fun fromRaw(raw: String?): DeliverySchedule =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: MORNING
    }
}

enum class BillingModel(val label: String, val hinglishHint: String) {
    POSTPAID("Postpaid (Udhar)", "Mahine ke baad hisab"),
    PREPAID("Prepaid (Wallet)", "Pehle jama, roz katoti");

    companion object {
        fun fromRaw(raw: String?): BillingModel =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: POSTPAID
    }
}

enum class DeliveryShift(val label: String) {
    MORNING("Subah"),
    EVENING("Shaam");

    companion object {
        fun fromRaw(raw: String?): DeliveryShift =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: MORNING
    }
}

enum class DeliveryType(val label: String) {
    REGULAR("Regular"),
    INITIAL_DUES("Initial Dues"),
    EXTRA("Extra"),
    ADJUSTMENT("Adjustment");

    companion object {
        fun fromRaw(raw: String?): DeliveryType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: REGULAR
    }
}

enum class PaymentMode(val label: String) {
    CASH("Cash"),
    UPI("UPI"),
    BANK_TRANSFER("Bank Transfer"),
    INITIAL_DEPOSIT("Initial Deposit"),
    ADJUSTMENT("Adjustment");

    companion object {
        fun fromRaw(raw: String?): PaymentMode =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: CASH
    }
}

enum class ExpenseCategory(val label: String) {
    FODDER("Chara / Fodder"),
    FUEL("Fuel / Petrol"),
    ELECTRICITY("Bijli / Electricity"),
    STAFF_SALARY("Staff Salary"),
    RENT("Kiraya / Rent"),
    OTHER("Other");

    companion object {
        fun fromRaw(raw: String?): ExpenseCategory =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: OTHER
    }
}

@Keep
@IgnoreExtraProperties
data class DairyProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dairyName: String = "Meri Dairy",
    val ownerName: String = "",
    val phone: String = "",
    val address: String = "",
    val cowRate: Double = 60.0,
    val buffaloRate: Double = 80.0,
    val mixedRate: Double = 70.0,
    val setupCompleted: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun rateFor(milkType: MilkType): Double = when (milkType) {
        MilkType.COW -> cowRate
        MilkType.BUFFALO -> buffaloRate
        MilkType.MIXED -> mixedRate
    }
}

@Keep
@IgnoreExtraProperties
data class MilkRateEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val milkType: String = MilkType.COW.name,
    val pricePerLiter: Double = 60.0,
    val effectiveDate: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Customer(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val phone: String = "",
    val address: String = "",
    val dailyQuantity: Double = 1.0,
    val milkType: String = MilkType.COW.name,
    val deliverySchedule: String = DeliverySchedule.MORNING.name,
    val billingModel: String = BillingModel.POSTPAID.name,
    val active: Boolean = true,
    val startDate: String = "",
    val deletedAt: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val milkTypeEnum: MilkType get() = MilkType.fromRaw(milkType)
    val scheduleEnum: DeliverySchedule get() = DeliverySchedule.fromRaw(deliverySchedule)
    val billingEnum: BillingModel get() = BillingModel.fromRaw(billingModel)
    val isDeleted: Boolean get() = !deletedAt.isNullOrBlank()
}

@Keep
@IgnoreExtraProperties
data class Delivery(
    @DocumentId val id: String = "",
    val userId: String = "",
    val customerId: String = "",
    val date: String = "",
    val shift: String = DeliveryShift.MORNING.name,
    val quantity: Double = 1.0,
    val priceAtTime: Double = 0.0,
    val type: String = DeliveryType.REGULAR.name,
    val delivered: Boolean = true,
    val milkType: String = MilkType.COW.name,
    val note: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val shiftEnum: DeliveryShift get() = DeliveryShift.fromRaw(shift)
    val typeEnum: DeliveryType get() = DeliveryType.fromRaw(type)
    val milkTypeEnum: MilkType get() = MilkType.fromRaw(milkType)
}

@Keep
@IgnoreExtraProperties
data class Payment(
    @DocumentId val id: String = "",
    val userId: String = "",
    val customerId: String = "",
    val amount: Double = 0.0,
    val date: String = "",
    val mode: String = PaymentMode.CASH.name,
    val note: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val modeEnum: PaymentMode get() = PaymentMode.fromRaw(mode)
}

@Keep
@IgnoreExtraProperties
data class Expense(
    @DocumentId val id: String = "",
    val userId: String = "",
    val amount: Double = 0.0,
    val category: String = ExpenseCategory.OTHER.name,
    val description: String? = null,
    val date: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val categoryEnum: ExpenseCategory get() = ExpenseCategory.fromRaw(category)
}

@Keep
@IgnoreExtraProperties
data class InventoryDay(
    @DocumentId val id: String = "",
    val userId: String = "",
    val date: String = "",
    val morningCollected: Double = 0.0,
    val eveningCollected: Double = 0.0,
    val notes: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

// Computed domain models (never stored directly in Firestore)

data class CustomerBalance(
    val customerId: String,
    val billingModel: BillingModel,
    val totalDeliveryCost: Double,
    val totalPayments: Double,
    val walletBalance: Double,
    val totalOutstanding: Double,
    val advanceCredit: Double,
) {
    val isLowWallet: Boolean
        get() = billingModel == BillingModel.PREPAID && walletBalance in 0.0..200.0

    val isWalletExhausted: Boolean
        get() = billingModel == BillingModel.PREPAID && walletBalance <= 0.0
}

enum class LedgerKind {
    DELIVERY,
    INITIAL_DUES,
    EXTRA,
    PAYMENT,
    INITIAL_DEPOSIT,
    ADJUSTMENT,
}

data class LedgerEntry(
    val id: String,
    val customerId: String,
    val customerName: String,
    val date: String,
    val kind: LedgerKind,
    val title: String,
    val subtitle: String,
    val debitAmount: Double,
    val creditAmount: Double,
    val runningBalance: Double,
    val sortTimestampMillis: Long,
)

data class StockSummary(
    val date: String,
    val morningCollected: Double,
    val eveningCollected: Double,
    val totalCollected: Double,
    val morningDelivered: Double,
    val eveningDelivered: Double,
    val totalDelivered: Double,
    val remaining: Double,
    val hasShortageWarning: Boolean,
    val notes: String,
)

data class MonthlySummary(
    val yearMonth: String,
    val revenue: Double,
    val paymentsCollected: Double,
    val expenses: Double,
    val profit: Double,
    val cowLiters: Double,
    val buffaloLiters: Double,
    val mixedLiters: Double,
    val totalLiters: Double,
)

data class TopUdharItem(
    val customer: Customer,
    val outstanding: Double,
)

data class CalendarDayCell(
    val dayOfMonth: Int,
    val dateIso: String,
    val totalLiters: Double,
    val hasDeliveredMilk: Boolean,
    val paymentAmount: Double,
    val isScheduledNotDelivered: Boolean,
)

data class InvoiceRow(
    val date: String,
    val description: String,
    val quantity: Double,
    val rate: Double,
    val amount: Double,
)

data class InvoiceData(
    val profile: DairyProfile,
    val customer: Customer,
    val yearMonth: String,
    val openingDuesOrCredit: Double,
    val rows: List<InvoiceRow>,
    val totalLitersInMonth: Double,
    val totalMilkCostInMonth: Double,
    val paymentsInMonth: List<Payment>,
    val totalPaidInMonth: Double,
    val closingOutstanding: Double,
    val closingWallet: Double,
)
