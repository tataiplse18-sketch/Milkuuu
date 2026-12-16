package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.ConnectivityObserver
import com.example.data.firebase.DairyRepository
import com.example.domain.model.BillingModel
import com.example.domain.model.Customer
import com.example.domain.model.CustomerBalance
import com.example.domain.model.DairyProfile
import com.example.domain.model.Delivery
import com.example.domain.model.DeliverySchedule
import com.example.domain.model.DeliveryShift
import com.example.domain.model.Expense
import com.example.domain.model.ExpenseCategory
import com.example.domain.model.InventoryDay
import com.example.domain.model.LedgerEngine
import com.example.domain.model.MilkRateEntry
import com.example.domain.model.MilkType
import com.example.domain.model.Payment
import com.example.domain.model.PaymentMode
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class DairyUiState(
    val isLoading: Boolean = true,
    val error: String? = null,
    val profileExists: Boolean = false,
    val profile: DairyProfile = DairyProfile(),
    val customers: List<Customer> = emptyList(),
    val deliveries: List<Delivery> = emptyList(),
    val payments: List<Payment> = emptyList(),
    val expenses: List<Expense> = emptyList(),
    val inventoryDays: List<InventoryDay> = emptyList(),
    val rateHistory: List<MilkRateEntry> = emptyList(),
    val balances: Map<String, CustomerBalance> = emptyMap(),
    val isOnline: Boolean = true,
    val pendingSyncCount: Int = 0,
) {
    val activeCustomers: List<Customer>
        get() = customers.filter { !it.isDeleted && it.active }

    val nonDeletedCustomers: List<Customer>
        get() = customers.filter { !it.isDeleted }
}

private data class CoreStreamsTuple(
    val profile: DairyProfile,
    val profileExists: Boolean,
    val customers: List<Customer>,
    val deliveries: List<Delivery>,
    val payments: List<Payment>,
    val pendingCount: Int,
)

class DairyViewModel(
    private val repository: DairyRepository,
    private val connectivityObserver: ConnectivityObserver,
    private val currentUserId: String,
    private val defaultOwnerName: String = "",
) : ViewModel() {

    private val retryTrigger = MutableStateFlow(0)

    private val _toastMessages = MutableSharedFlow<String>(extraBufferCapacity = 12)
    val toastMessages: SharedFlow<String> = _toastMessages.asSharedFlow()

    private val _darkThemeOverride = MutableStateFlow<Boolean?>(null)
    val darkThemeOverride: StateFlow<Boolean?> = _darkThemeOverride.asStateFlow()

    private val _wizardDismissedThisSession = MutableStateFlow(false)
    val wizardDismissedThisSession: StateFlow<Boolean> = _wizardDismissedThisSession.asStateFlow()

    init {
        viewModelScope.launch {
            repository.writeErrors.collect { err ->
                _toastMessages.tryEmit("Sync error: $err")
            }
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<DairyUiState> = retryTrigger
        .flatMapLatest {
            val coreFlow = combine(
                repository.observeProfile(currentUserId),
                repository.observeCustomers(currentUserId),
                repository.observeDeliveries(currentUserId),
                repository.observePayments(currentUserId),
            ) { prof, custs, dels, pays ->
                CoreStreamsTuple(
                    profile = prof.profile ?: DairyProfile(
                        userId = currentUserId,
                        dairyName = "Meri Dairy",
                        ownerName = defaultOwnerName,
                        setupCompleted = false,
                    ),
                    profileExists = prof.exists,
                    customers = custs.items.sortedBy { it.name.lowercase() },
                    deliveries = dels.items,
                    payments = pays.items,
                    pendingCount = prof.pendingWritesCount + custs.pendingWritesCount +
                        dels.pendingWritesCount + pays.pendingWritesCount,
                )
            }

            combine(
                coreFlow,
                repository.observeExpenses(currentUserId),
                repository.observeInventory(currentUserId),
                repository.observeRateHistory(currentUserId),
                connectivityObserver.observeOnlineState(),
            ) { core, exps, inv, rates, online ->
                val balances = LedgerEngine.calculateAllBalances(
                    customers = core.customers,
                    deliveries = core.deliveries,
                    payments = core.payments,
                )
                val totalPending = core.pendingCount +
                    exps.pendingWritesCount +
                    inv.pendingWritesCount +
                    rates.pendingWritesCount

                DairyUiState(
                    isLoading = false,
                    error = null,
                    profileExists = core.profileExists,
                    profile = core.profile,
                    customers = core.customers,
                    deliveries = core.deliveries,
                    payments = core.payments,
                    expenses = exps.items.sortedByDescending { it.date },
                    inventoryDays = inv.items.sortedByDescending { it.date },
                    rateHistory = rates.items.sortedByDescending { it.effectiveDate },
                    balances = balances,
                    isOnline = online,
                    pendingSyncCount = totalPending,
                )
            }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val rootError = firestoreError ?: error
                    Log.w(TAG, "Error observing dairy data", rootError)
                    emit(
                        DairyUiState(
                            isLoading = false,
                            error = rootError.localizedMessage ?: "Data load karne mein samasya aayi",
                        )
                    )
                }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = DairyUiState(isLoading = true),
        )

    fun retryObservation() {
        retryTrigger.value += 1
    }

    fun setDarkTheme(dark: Boolean?) {
        _darkThemeOverride.value = dark
    }

    fun dismissWizardForSession() {
        _wizardDismissedThisSession.value = true
    }

    fun showToast(message: String) {
        _toastMessages.tryEmit(message)
    }

    fun saveProfileAndRates(
        dairyName: String,
        ownerName: String,
        phone: String,
        address: String,
        cowRate: Double,
        buffaloRate: Double,
        mixedRate: Double,
        setupCompleted: Boolean = true,
    ): Boolean {
        val state = uiState.value
        val result = repository.saveProfileAndRates(
            userId = currentUserId,
            dairyName = dairyName,
            ownerName = ownerName,
            phone = phone,
            address = address,
            cowRate = cowRate,
            buffaloRate = buffaloRate,
            mixedRate = mixedRate,
            setupCompleted = setupCompleted,
            existingProfile = if (state.profileExists) state.profile else null,
        )
        if (result.isSuccess) {
            _wizardDismissedThisSession.value = true
            _toastMessages.tryEmit("Dairy settings save ho gayi")
            return true
        }
        _toastMessages.tryEmit(result.exceptionOrNull()?.localizedMessage ?: "Save nahi ho paya")
        return false
    }

    fun skipSetupWizard() {
        val state = uiState.value
        _wizardDismissedThisSession.value = true
        if (!state.profileExists) {
            repository.saveProfileAndRates(
                userId = currentUserId,
                dairyName = state.profile.dairyName,
                ownerName = state.profile.ownerName,
                phone = state.profile.phone,
                address = state.profile.address,
                cowRate = state.profile.cowRate,
                buffaloRate = state.profile.buffaloRate,
                mixedRate = state.profile.mixedRate,
                setupCompleted = true,
                existingProfile = null,
            )
        } else if (!state.profile.setupCompleted) {
            repository.saveProfileAndRates(
                userId = currentUserId,
                dairyName = state.profile.dairyName,
                ownerName = state.profile.ownerName,
                phone = state.profile.phone,
                address = state.profile.address,
                cowRate = state.profile.cowRate,
                buffaloRate = state.profile.buffaloRate,
                mixedRate = state.profile.mixedRate,
                setupCompleted = true,
                existingProfile = state.profile,
            )
        }
    }

    fun addCustomer(
        name: String,
        phone: String,
        address: String,
        dailyQuantity: Double,
        milkType: MilkType,
        schedule: DeliverySchedule,
        billingModel: BillingModel,
        startDate: String,
        openingAmount: Double,
    ): Boolean {
        val res = repository.addCustomerWithOpeningBalance(
            userId = currentUserId,
            name = name,
            phone = phone,
            address = address,
            dailyQuantity = dailyQuantity,
            milkType = milkType,
            schedule = schedule,
            billingModel = billingModel,
            startDate = startDate,
            openingAmount = openingAmount,
        )
        if (res.isSuccess) {
            _toastMessages.tryEmit("$name add ho gaye")
            return true
        }
        _toastMessages.tryEmit(res.exceptionOrNull()?.localizedMessage ?: "Customer save nahi ho paya")
        return false
    }

    fun updateCustomer(
        customerId: String,
        name: String,
        phone: String,
        address: String,
        dailyQuantity: Double,
        milkType: MilkType,
        schedule: DeliverySchedule,
        billingModel: BillingModel,
        startDate: String,
    ): Boolean {
        val res = repository.updateCustomer(
            userId = currentUserId,
            customerId = customerId,
            name = name,
            phone = phone,
            address = address,
            dailyQuantity = dailyQuantity,
            milkType = milkType,
            schedule = schedule,
            billingModel = billingModel,
            startDate = startDate,
        )
        if (res.isSuccess) {
            _toastMessages.tryEmit("$name update ho gaye")
            return true
        }
        _toastMessages.tryEmit(res.exceptionOrNull()?.localizedMessage ?: "Update fail hua")
        return false
    }

    fun setCustomerActive(customerId: String, active: Boolean) {
        val res = repository.setCustomerActive(currentUserId, customerId, active)
        if (res.isSuccess) {
            _toastMessages.tryEmit(if (active) "Customer chalu kiya gaya" else "Customer band kiya gaya")
        }
    }

    fun softDeleteCustomer(customerId: String) {
        val res = repository.softDeleteCustomer(currentUserId, customerId)
        if (res.isSuccess) {
            _toastMessages.tryEmit("Customer remove ho gaye (history safe hai)")
        }
    }

    fun toggleDelivery(customer: Customer, date: String, shift: DeliveryShift) {
        if (LedgerEngine.isFutureDate(date)) {
            _toastMessages.tryEmit("Aane wali date ki delivery mark nahi ho sakti")
            return
        }
        val state = uiState.value
        val docId = LedgerEngine.regularDeliveryId(customer.id, date, shift)
        val existing = state.deliveries.firstOrNull { it.id == docId }
        val rate = state.profile.rateFor(customer.milkTypeEnum)
        val res = repository.toggleShiftDelivery(
            userId = currentUserId,
            customer = customer,
            date = date,
            shift = shift,
            existingDelivery = existing,
            currentRate = rate,
        )
        res.onFailure { e ->
            _toastMessages.tryEmit(e.localizedMessage ?: "Delivery mark nahi ho payi")
        }
    }

    fun stepDeliveryQuantity(customer: Customer, date: String, shift: DeliveryShift, deltaLiters: Double) {
        if (LedgerEngine.isFutureDate(date)) {
            _toastMessages.tryEmit("Aane wali date ki delivery edit nahi ho sakti")
            return
        }
        val state = uiState.value
        val docId = LedgerEngine.regularDeliveryId(customer.id, date, shift)
        val existing = state.deliveries.firstOrNull { it.id == docId }
        val rate = state.profile.rateFor(customer.milkTypeEnum)
        val res = repository.stepDeliveryQuantity(
            userId = currentUserId,
            customer = customer,
            date = date,
            shift = shift,
            deltaLiters = deltaLiters,
            existingDelivery = existing,
            currentRate = rate,
        )
        res.onFailure { e ->
            _toastMessages.tryEmit(e.localizedMessage ?: "Quantity update nahi ho payi")
        }
    }

    fun addPayment(
        customerId: String,
        amount: Double,
        date: String,
        mode: PaymentMode,
        note: String,
    ): Boolean {
        val res = repository.addPayment(
            userId = currentUserId,
            customerId = customerId,
            amount = amount,
            date = date,
            mode = mode,
            note = note,
        )
        if (res.isSuccess) {
            _toastMessages.tryEmit("${LedgerEngine.formatInr(amount)} jama ho gaya")
            return true
        }
        _toastMessages.tryEmit(res.exceptionOrNull()?.localizedMessage ?: "Payment save nahi hua")
        return false
    }

    fun deletePayment(paymentId: String) {
        val res = repository.deletePayment(currentUserId, paymentId)
        if (res.isSuccess) {
            _toastMessages.tryEmit("Payment delete aur balance recalculate ho gaya")
        }
    }

    fun adjustCustomerBalance(customer: Customer, targetNewBalance: Double, note: String): Boolean {
        val currentBalance = uiState.value.balances[customer.id]
            ?: LedgerEngine.calculateCustomerBalance(customer, uiState.value.deliveries, uiState.value.payments)
        val res = repository.adjustCustomerBalance(
            userId = currentUserId,
            customer = customer,
            currentBalance = currentBalance,
            targetNewBalance = targetNewBalance,
            note = note,
        )
        if (res.isSuccess) {
            _toastMessages.tryEmit("Balance adjustment ledger mein add ho gaya")
            return true
        }
        _toastMessages.tryEmit(res.exceptionOrNull()?.localizedMessage ?: "Adjustment fail hua")
        return false
    }

    fun addExpense(amount: Double, category: ExpenseCategory, description: String, date: String): Boolean {
        val res = repository.addExpense(currentUserId, amount, category, description, date)
        if (res.isSuccess) {
            _toastMessages.tryEmit("Kharcha save ho gaya")
            return true
        }
        _toastMessages.tryEmit(res.exceptionOrNull()?.localizedMessage ?: "Kharcha save nahi hua")
        return false
    }

    fun deleteExpense(expenseId: String) {
        val res = repository.deleteExpense(currentUserId, expenseId)
        if (res.isSuccess) {
            _toastMessages.tryEmit("Kharcha delete ho gaya")
        }
    }

    fun saveInventoryDay(
        date: String,
        morningCollected: Double,
        eveningCollected: Double,
        notes: String,
    ): Boolean {
        val state = uiState.value
        val existing = state.inventoryDays.firstOrNull { it.date == date }
        val res = repository.saveInventoryDay(
            userId = currentUserId,
            date = date,
            morningCollected = morningCollected,
            eveningCollected = eveningCollected,
            notes = notes,
            existing = existing,
        )
        if (res.isSuccess) {
            _toastMessages.tryEmit("Stock record save ho gaya")
            return true
        }
        _toastMessages.tryEmit(res.exceptionOrNull()?.localizedMessage ?: "Stock save nahi hua")
        return false
    }

    fun loadDemoData() {
        val state = uiState.value
        val res = repository.loadDemoData(
            userId = currentUserId,
            existingProfile = if (state.profileExists) state.profile else null,
        )
        if (res.isSuccess) {
            _wizardDismissedThisSession.value = true
            _toastMessages.tryEmit("Demo data load ho gaya!")
        } else {
            _toastMessages.tryEmit(res.exceptionOrNull()?.localizedMessage ?: "Demo data load fail hua")
        }
    }

    fun resetAllData() {
        viewModelScope.launch {
            val res = repository.resetAllData(currentUserId)
            if (res.isSuccess) {
                _wizardDismissedThisSession.value = false
                _toastMessages.tryEmit("Saara data reset ho gaya")
            } else {
                _toastMessages.tryEmit(res.exceptionOrNull()?.localizedMessage ?: "Reset fail hua")
            }
        }
    }

    private companion object {
        const val TAG = "DairyVM"
    }
}
