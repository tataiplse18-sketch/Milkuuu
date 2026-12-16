package com.example.data.firebase

import android.content.Context
import com.example.R
import com.example.domain.model.BillingModel
import com.example.domain.model.Customer
import com.example.domain.model.CustomerBalance
import com.example.domain.model.DairyProfile
import com.example.domain.model.Delivery
import com.example.domain.model.DeliverySchedule
import com.example.domain.model.DeliveryShift
import com.example.domain.model.DeliveryType
import com.example.domain.model.Expense
import com.example.domain.model.ExpenseCategory
import com.example.domain.model.InventoryDay
import com.example.domain.model.LedgerEngine
import com.example.domain.model.MilkRateEntry
import com.example.domain.model.MilkType
import com.example.domain.model.Payment
import com.example.domain.model.PaymentMode
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

data class SyncedCollection<T>(
    val items: List<T>,
    val pendingWritesCount: Int,
)

data class SyncedProfile(
    val profile: DairyProfile?,
    val exists: Boolean,
    val pendingWritesCount: Int,
)

class DairyRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val _writeErrors = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val writeErrors: SharedFlow<String> = _writeErrors.asSharedFlow()

    private fun requireUserId(expectedUserId: String? = null): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
        if (expectedUserId != null) {
            check(uid == expectedUserId) { "Signed-in user changed; refusing cross-user access." }
        }
        return uid
    }

    private fun userDoc(uid: String) = db.collection("users").document(uid)
    private fun customersCol(uid: String) = userDoc(uid).collection("customers")
    private fun deliveriesCol(uid: String) = userDoc(uid).collection("deliveries")
    private fun paymentsCol(uid: String) = userDoc(uid).collection("payments")
    private fun expensesCol(uid: String) = userDoc(uid).collection("expenses")
    private fun inventoryCol(uid: String) = userDoc(uid).collection("inventory")
    private fun rateHistoryCol(uid: String) = userDoc(uid).collection("rateHistory")

    fun observeProfile(userId: String): Flow<SyncedProfile> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid"
        emitAll(
            userDoc(uid)
                .snapshots(MetadataChanges.INCLUDE)
                .map { snapshot ->
                    val profile = if (snapshot.exists()) {
                        snapshot.toObject(DairyProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else {
                        null
                    }
                    SyncedProfile(
                        profile = profile,
                        exists = snapshot.exists(),
                        pendingWritesCount = if (snapshot.metadata.hasPendingWrites()) 1 else 0,
                    )
                }
                .catch { error ->
                    rethrowOrLog(error, OperationType.GET, path, uid)
                    throw error
                }
        )
    }

    fun observeCustomers(userId: String): Flow<SyncedCollection<Customer>> =
        observeSubcollection(userId, "customers", Customer::class.java)

    fun observeDeliveries(userId: String): Flow<SyncedCollection<Delivery>> =
        observeSubcollection(userId, "deliveries", Delivery::class.java)

    fun observePayments(userId: String): Flow<SyncedCollection<Payment>> =
        observeSubcollection(userId, "payments", Payment::class.java)

    fun observeExpenses(userId: String): Flow<SyncedCollection<Expense>> =
        observeSubcollection(userId, "expenses", Expense::class.java)

    fun observeInventory(userId: String): Flow<SyncedCollection<InventoryDay>> =
        observeSubcollection(userId, "inventory", InventoryDay::class.java)

    fun observeRateHistory(userId: String): Flow<SyncedCollection<MilkRateEntry>> =
        observeSubcollection(userId, "rateHistory", MilkRateEntry::class.java)

    private fun <T : Any> observeSubcollection(
        userId: String,
        subcollection: String,
        clazz: Class<T>,
    ): Flow<SyncedCollection<T>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/$subcollection"
        emitAll(
            userDoc(uid).collection(subcollection)
                .snapshots(MetadataChanges.INCLUDE)
                .map { snapshot ->
                    val items = snapshot.toObjects(clazz, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    val pending = snapshot.documents.count { it.metadata.hasPendingWrites() }
                    SyncedCollection(items = items, pendingWritesCount = pending)
                }
                .catch { error ->
                    rethrowOrLog(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    private fun rethrowOrLog(
        error: Throwable,
        op: OperationType,
        path: String,
        uid: String,
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, op, path)
        }
    }

    fun saveProfileAndRates(
        userId: String,
        dairyName: String,
        ownerName: String,
        phone: String,
        address: String,
        cowRate: Double,
        buffaloRate: Double,
        mixedRate: Double,
        setupCompleted: Boolean,
        existingProfile: DairyProfile?,
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val cleanDairyName = dairyName.trim().take(80).ifBlank { "Meri Dairy" }
            val cleanOwner = ownerName.trim().take(80)
            val cleanPhone = phone.trim().take(20)
            val cleanAddress = address.trim().take(200)
            val cRate = LedgerEngine.round2(cowRate).coerceIn(1.0, 1000.0)
            val bRate = LedgerEngine.round2(buffaloRate).coerceIn(1.0, 1000.0)
            val mRate = LedgerEngine.round2(mixedRate).coerceIn(1.0, 1000.0)

            val docRef = userDoc(uid)
            if (existingProfile == null) {
                val payload = mapOf(
                    "userId" to uid,
                    "dairyName" to cleanDairyName,
                    "ownerName" to cleanOwner,
                    "phone" to cleanPhone,
                    "address" to cleanAddress,
                    "cowRate" to cRate,
                    "buffaloRate" to bRate,
                    "mixedRate" to mRate,
                    "setupCompleted" to setupCompleted,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                docRef.set(payload).addOnFailureListener { e ->
                    handleFirestoreError(e, OperationType.CREATE, path)
                    _writeErrors.tryEmit(e.localizedMessage ?: "Failed to save dairy profile")
                }
            } else {
                val payload = mapOf(
                    "dairyName" to cleanDairyName,
                    "ownerName" to cleanOwner,
                    "phone" to cleanPhone,
                    "address" to cleanAddress,
                    "cowRate" to cRate,
                    "buffaloRate" to bRate,
                    "mixedRate" to mRate,
                    "setupCompleted" to setupCompleted,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                docRef.update(payload).addOnFailureListener { e ->
                    handleFirestoreError(e, OperationType.UPDATE, path)
                    _writeErrors.tryEmit(e.localizedMessage ?: "Failed to update dairy profile")
                }
            }

            // Record rate history audit rows for changed/initial rates
            val today = LedgerEngine.todayIso()
            listOf(
                Triple(MilkType.COW, cRate, existingProfile?.cowRate),
                Triple(MilkType.BUFFALO, bRate, existingProfile?.buffaloRate),
                Triple(MilkType.MIXED, mRate, existingProfile?.mixedRate),
            ).forEach { (type, newRate, oldRate) ->
                if (oldRate == null || oldRate != newRate) {
                    val rateRef = rateHistoryCol(uid).document()
                    val ratePayload = mapOf(
                        "userId" to uid,
                        "milkType" to type.name,
                        "pricePerLiter" to newRate,
                        "effectiveDate" to today,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                    rateRef.set(ratePayload).addOnFailureListener { e ->
                        handleFirestoreError(e, OperationType.CREATE, rateRef.path)
                    }
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun addCustomerWithOpeningBalance(
        userId: String,
        name: String,
        phone: String,
        address: String,
        dailyQuantity: Double,
        milkType: MilkType,
        schedule: DeliverySchedule,
        billingModel: BillingModel,
        startDate: String,
        openingAmount: Double,
    ): Result<String> {
        val custRef = customersCol(userId).document()
        return try {
            val uid = requireUserId(userId)
            val cleanName = name.trim().take(80)
            require(cleanName.isNotEmpty()) { "Customer name is required" }
            val qty = LedgerEngine.round2(dailyQuantity).coerceIn(0.25, 500.0)
            val opening = LedgerEngine.round2(openingAmount).coerceAtLeast(0.0)

            val batch = db.batch()
            val custPayload = mapOf(
                "userId" to uid,
                "name" to cleanName,
                "phone" to phone.trim().take(20),
                "address" to address.trim().take(200),
                "dailyQuantity" to qty,
                "milkType" to milkType.name,
                "deliverySchedule" to schedule.name,
                "billingModel" to billingModel.name,
                "active" to true,
                "startDate" to startDate,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            batch.set(custRef, custPayload)

            if (opening > 0.0) {
                when (billingModel) {
                    BillingModel.POSTPAID -> {
                        val initDelRef = deliveriesCol(uid).document("init_${custRef.id}")
                        batch.set(
                            initDelRef,
                            mapOf(
                                "userId" to uid,
                                "customerId" to custRef.id,
                                "date" to startDate,
                                "shift" to DeliveryShift.MORNING.name,
                                "quantity" to 1.0,
                                "priceAtTime" to opening,
                                "type" to DeliveryType.INITIAL_DUES.name,
                                "delivered" to true,
                                "milkType" to milkType.name,
                                "note" to "Opening Udhar",
                                "createdAt" to FieldValue.serverTimestamp(),
                                "updatedAt" to FieldValue.serverTimestamp(),
                            )
                        )
                    }
                    BillingModel.PREPAID -> {
                        val initPayRef = paymentsCol(uid).document("init_${custRef.id}")
                        batch.set(
                            initPayRef,
                            mapOf(
                                "userId" to uid,
                                "customerId" to custRef.id,
                                "amount" to opening,
                                "date" to startDate,
                                "mode" to PaymentMode.INITIAL_DEPOSIT.name,
                                "note" to "Opening Wallet Deposit",
                                "createdAt" to FieldValue.serverTimestamp(),
                                "updatedAt" to FieldValue.serverTimestamp(),
                            )
                        )
                    }
                }
            }

            batch.commit().addOnFailureListener { e ->
                handleFirestoreError(e, OperationType.CREATE, custRef.path)
                _writeErrors.tryEmit(e.localizedMessage ?: "Failed to save customer")
            }
            Result.success(custRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, custRef.path)
            Result.failure(e)
        }
    }

    fun updateCustomer(
        userId: String,
        customerId: String,
        name: String,
        phone: String,
        address: String,
        dailyQuantity: Double,
        milkType: MilkType,
        schedule: DeliverySchedule,
        billingModel: BillingModel,
        startDate: String,
    ): Result<Unit> {
        val path = "users/$userId/customers/$customerId"
        return try {
            val uid = requireUserId(userId)
            require(customerId.isNotBlank())
            val cleanName = name.trim().take(80)
            require(cleanName.isNotEmpty()) { "Customer name is required" }
            val qty = LedgerEngine.round2(dailyQuantity).coerceIn(0.25, 500.0)

            customersCol(uid).document(customerId).update(
                mapOf(
                    "name" to cleanName,
                    "phone" to phone.trim().take(20),
                    "address" to address.trim().take(200),
                    "dailyQuantity" to qty,
                    "milkType" to milkType.name,
                    "deliverySchedule" to schedule.name,
                    "billingModel" to billingModel.name,
                    "startDate" to startDate,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).addOnFailureListener { e ->
                handleFirestoreError(e, OperationType.UPDATE, path)
                _writeErrors.tryEmit(e.localizedMessage ?: "Failed to update customer")
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun setCustomerActive(userId: String, customerId: String, active: Boolean): Result<Unit> {
        val path = "users/$userId/customers/$customerId"
        return try {
            val uid = requireUserId(userId)
            customersCol(uid).document(customerId).update(
                mapOf(
                    "active" to active,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).addOnFailureListener { e ->
                handleFirestoreError(e, OperationType.UPDATE, path)
                _writeErrors.tryEmit(e.localizedMessage ?: "Failed to update customer status")
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun softDeleteCustomer(userId: String, customerId: String): Result<Unit> {
        val path = "users/$userId/customers/$customerId"
        return try {
            val uid = requireUserId(userId)
            customersCol(uid).document(customerId).update(
                mapOf(
                    "active" to false,
                    "deletedAt" to LedgerEngine.todayIso(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).addOnFailureListener { e ->
                handleFirestoreError(e, OperationType.UPDATE, path)
                _writeErrors.tryEmit(e.localizedMessage ?: "Failed to delete customer")
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun toggleShiftDelivery(
        userId: String,
        customer: Customer,
        date: String,
        shift: DeliveryShift,
        existingDelivery: Delivery?,
        currentRate: Double,
    ): Result<Boolean> {
        val docId = LedgerEngine.regularDeliveryId(customer.id, date, shift)
        val path = "users/$userId/deliveries/$docId"
        return try {
            val uid = requireUserId(userId)
            require(!LedgerEngine.isFutureDate(date)) { "Future date ki delivery mark nahi ho sakti." }
            val docRef = deliveriesCol(uid).document(docId)

            if (existingDelivery != null && existingDelivery.delivered) {
                // Tap again = undo delivery completely so balance reverts deterministically
                docRef.delete().addOnFailureListener { e ->
                    handleFirestoreError(e, OperationType.DELETE, path)
                    _writeErrors.tryEmit(e.localizedMessage ?: "Failed to undo delivery")
                }
                Result.success(false)
            } else {
                val qty = LedgerEngine.round2(customer.dailyQuantity).coerceIn(0.25, 1000.0)
                val price = LedgerEngine.round2(currentRate).coerceAtLeast(0.0)
                val payload = mapOf(
                    "userId" to uid,
                    "customerId" to customer.id,
                    "date" to date,
                    "shift" to shift.name,
                    "quantity" to qty,
                    "priceAtTime" to price,
                    "type" to DeliveryType.REGULAR.name,
                    "delivered" to true,
                    "milkType" to customer.milkTypeEnum.name,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                docRef.set(payload).addOnFailureListener { e ->
                    handleFirestoreError(e, OperationType.CREATE, path)
                    _writeErrors.tryEmit(e.localizedMessage ?: "Failed to mark delivery")
                }
                Result.success(true)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun stepDeliveryQuantity(
        userId: String,
        customer: Customer,
        date: String,
        shift: DeliveryShift,
        deltaLiters: Double,
        existingDelivery: Delivery?,
        currentRate: Double,
    ): Result<Unit> {
        val docId = LedgerEngine.regularDeliveryId(customer.id, date, shift)
        val path = "users/$userId/deliveries/$docId"
        return try {
            val uid = requireUserId(userId)
            require(!LedgerEngine.isFutureDate(date)) { "Future date ki delivery mark nahi ho sakti." }
            val docRef = deliveriesCol(uid).document(docId)

            val baseQty = if (existingDelivery != null && existingDelivery.delivered) {
                existingDelivery.quantity
            } else {
                customer.dailyQuantity
            }
            val newQty = if (existingDelivery != null && existingDelivery.delivered) {
                LedgerEngine.round2(baseQty + deltaLiters)
            } else {
                if (deltaLiters > 0) LedgerEngine.round2(customer.dailyQuantity + deltaLiters)
                else LedgerEngine.round2((customer.dailyQuantity + deltaLiters).coerceAtLeast(0.25))
            }

            if (newQty <= 0.0) {
                if (existingDelivery != null) {
                    docRef.delete().addOnFailureListener { e ->
                        handleFirestoreError(e, OperationType.DELETE, path)
                    }
                }
                return Result.success(Unit)
            }

            val clampedQty = newQty.coerceIn(0.25, 1000.0)
            if (existingDelivery != null && existingDelivery.delivered) {
                docRef.update(
                    mapOf(
                        "quantity" to clampedQty,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).addOnFailureListener { e ->
                    handleFirestoreError(e, OperationType.UPDATE, path)
                    _writeErrors.tryEmit(e.localizedMessage ?: "Failed to update quantity")
                }
            } else {
                val payload = mapOf(
                    "userId" to uid,
                    "customerId" to customer.id,
                    "date" to date,
                    "shift" to shift.name,
                    "quantity" to clampedQty,
                    "priceAtTime" to LedgerEngine.round2(currentRate).coerceAtLeast(0.0),
                    "type" to DeliveryType.REGULAR.name,
                    "delivered" to true,
                    "milkType" to customer.milkTypeEnum.name,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                docRef.set(payload).addOnFailureListener { e ->
                    handleFirestoreError(e, OperationType.CREATE, path)
                    _writeErrors.tryEmit(e.localizedMessage ?: "Failed to save delivery")
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun addPayment(
        userId: String,
        customerId: String,
        amount: Double,
        date: String,
        mode: PaymentMode,
        note: String = "",
    ): Result<Unit> {
        val docRef = paymentsCol(userId).document()
        return try {
            val uid = requireUserId(userId)
            val cleanAmount = LedgerEngine.round2(amount)
            require(cleanAmount > 0.0) { "Amount 0 se zyada hona chahiye" }
            val payload = mapOf(
                "userId" to uid,
                "customerId" to customerId,
                "amount" to cleanAmount,
                "date" to date,
                "mode" to mode.name,
                "note" to note.trim().take(200).ifBlank { null },
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null } as Map<String, Any>

            docRef.set(payload).addOnFailureListener { e ->
                handleFirestoreError(e, OperationType.CREATE, docRef.path)
                _writeErrors.tryEmit(e.localizedMessage ?: "Failed to record payment")
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    fun deletePayment(userId: String, paymentId: String): Result<Unit> {
        val path = "users/$userId/payments/$paymentId"
        return try {
            val uid = requireUserId(userId)
            require(paymentId.isNotBlank())
            paymentsCol(uid).document(paymentId).delete().addOnFailureListener { e ->
                handleFirestoreError(e, OperationType.DELETE, path)
                _writeErrors.tryEmit(e.localizedMessage ?: "Failed to delete payment")
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun adjustCustomerBalance(
        userId: String,
        customer: Customer,
        currentBalance: CustomerBalance,
        targetNewBalance: Double,
        note: String,
    ): Result<Unit> {
        val today = LedgerEngine.todayIso()
        val cleanNote = note.trim().take(200).ifBlank { "Manual Balance Adjustment" }
        return try {
            val uid = requireUserId(userId)
            val target = LedgerEngine.round2(targetNewBalance)

            when (customer.billingEnum) {
                BillingModel.POSTPAID -> {
                    require(target >= 0.0) { "Udhar negative nahi ho sakta" }
                    val currentNet = LedgerEngine.round2(
                        currentBalance.totalDeliveryCost - currentBalance.totalPayments
                    )
                    val delta = LedgerEngine.round2(target - currentNet)
                    if (delta == 0.0) return Result.success(Unit)

                    if (delta > 0.0) {
                        val ref = deliveriesCol(uid).document("adj_${UUID.randomUUID().toString().take(12)}")
                        ref.set(
                            mapOf(
                                "userId" to uid,
                                "customerId" to customer.id,
                                "date" to today,
                                "shift" to DeliveryShift.MORNING.name,
                                "quantity" to 1.0,
                                "priceAtTime" to delta,
                                "type" to DeliveryType.ADJUSTMENT.name,
                                "delivered" to true,
                                "milkType" to customer.milkTypeEnum.name,
                                "note" to cleanNote,
                                "createdAt" to FieldValue.serverTimestamp(),
                                "updatedAt" to FieldValue.serverTimestamp(),
                            )
                        ).addOnFailureListener { e ->
                            handleFirestoreError(e, OperationType.CREATE, ref.path)
                            _writeErrors.tryEmit(e.localizedMessage ?: "Failed to save adjustment")
                        }
                    } else {
                        val ref = paymentsCol(uid).document("adj_${UUID.randomUUID().toString().take(12)}")
                        ref.set(
                            mapOf(
                                "userId" to uid,
                                "customerId" to customer.id,
                                "amount" to LedgerEngine.round2(-delta),
                                "date" to today,
                                "mode" to PaymentMode.ADJUSTMENT.name,
                                "note" to cleanNote,
                                "createdAt" to FieldValue.serverTimestamp(),
                                "updatedAt" to FieldValue.serverTimestamp(),
                            )
                        ).addOnFailureListener { e ->
                            handleFirestoreError(e, OperationType.CREATE, ref.path)
                            _writeErrors.tryEmit(e.localizedMessage ?: "Failed to save adjustment")
                        }
                    }
                }
                BillingModel.PREPAID -> {
                    val delta = LedgerEngine.round2(target - currentBalance.walletBalance)
                    if (delta == 0.0) return Result.success(Unit)
                    if (delta > 0.0) {
                        val ref = paymentsCol(uid).document("adj_${UUID.randomUUID().toString().take(12)}")
                        ref.set(
                            mapOf(
                                "userId" to uid,
                                "customerId" to customer.id,
                                "amount" to delta,
                                "date" to today,
                                "mode" to PaymentMode.ADJUSTMENT.name,
                                "note" to cleanNote,
                                "createdAt" to FieldValue.serverTimestamp(),
                                "updatedAt" to FieldValue.serverTimestamp(),
                            )
                        ).addOnFailureListener { e ->
                            handleFirestoreError(e, OperationType.CREATE, ref.path)
                            _writeErrors.tryEmit(e.localizedMessage ?: "Failed to save adjustment")
                        }
                    } else {
                        val ref = deliveriesCol(uid).document("adj_${UUID.randomUUID().toString().take(12)}")
                        ref.set(
                            mapOf(
                                "userId" to uid,
                                "customerId" to customer.id,
                                "date" to today,
                                "shift" to DeliveryShift.MORNING.name,
                                "quantity" to 1.0,
                                "priceAtTime" to LedgerEngine.round2(-delta),
                                "type" to DeliveryType.ADJUSTMENT.name,
                                "delivered" to true,
                                "milkType" to customer.milkTypeEnum.name,
                                "note" to cleanNote,
                                "createdAt" to FieldValue.serverTimestamp(),
                                "updatedAt" to FieldValue.serverTimestamp(),
                            )
                        ).addOnFailureListener { e ->
                            handleFirestoreError(e, OperationType.CREATE, ref.path)
                            _writeErrors.tryEmit(e.localizedMessage ?: "Failed to save adjustment")
                        }
                    }
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/$userId")
            Result.failure(e)
        }
    }

    fun addExpense(
        userId: String,
        amount: Double,
        category: ExpenseCategory,
        description: String,
        date: String,
    ): Result<Unit> {
        val docRef = expensesCol(userId).document()
        return try {
            val uid = requireUserId(userId)
            val cleanAmount = LedgerEngine.round2(amount)
            require(cleanAmount > 0.0) { "Kharcha 0 se zyada hona chahiye" }
            val payload = mapOf(
                "userId" to uid,
                "amount" to cleanAmount,
                "category" to category.name,
                "description" to description.trim().take(200).ifBlank { null },
                "date" to date,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null } as Map<String, Any>

            docRef.set(payload).addOnFailureListener { e ->
                handleFirestoreError(e, OperationType.CREATE, docRef.path)
                _writeErrors.tryEmit(e.localizedMessage ?: "Failed to add expense")
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    fun deleteExpense(userId: String, expenseId: String): Result<Unit> {
        val path = "users/$userId/expenses/$expenseId"
        return try {
            val uid = requireUserId(userId)
            require(expenseId.isNotBlank())
            expensesCol(uid).document(expenseId).delete().addOnFailureListener { e ->
                handleFirestoreError(e, OperationType.DELETE, path)
                _writeErrors.tryEmit(e.localizedMessage ?: "Failed to delete expense")
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun saveInventoryDay(
        userId: String,
        date: String,
        morningCollected: Double,
        eveningCollected: Double,
        notes: String,
        existing: InventoryDay?,
    ): Result<Unit> {
        val path = "users/$userId/inventory/$date"
        return try {
            val uid = requireUserId(userId)
            val m = LedgerEngine.round2(morningCollected).coerceIn(0.0, 50000.0)
            val e = LedgerEngine.round2(eveningCollected).coerceIn(0.0, 50000.0)
            val cleanNotes = notes.trim().take(300)
            val docRef = inventoryCol(uid).document(date)

            if (existing == null) {
                val payload = mapOf(
                    "userId" to uid,
                    "date" to date,
                    "morningCollected" to m,
                    "eveningCollected" to e,
                    "notes" to cleanNotes.ifBlank { null },
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null } as Map<String, Any>
                docRef.set(payload).addOnFailureListener { err ->
                    handleFirestoreError(err, OperationType.CREATE, path)
                    _writeErrors.tryEmit(err.localizedMessage ?: "Failed to save stock")
                }
            } else {
                val payload = mapOf(
                    "morningCollected" to m,
                    "eveningCollected" to e,
                    "notes" to cleanNotes,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                docRef.update(payload).addOnFailureListener { err ->
                    handleFirestoreError(err, OperationType.UPDATE, path)
                    _writeErrors.tryEmit(err.localizedMessage ?: "Failed to update stock")
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun loadDemoData(userId: String, existingProfile: DairyProfile?): Result<Unit> {
        return try {
            val uid = requireUserId(userId)
            val today = LedgerEngine.todayIso()
            val startDate = LedgerEngine.shiftDate(today, -6)
            val batch = db.batch()

            if (existingProfile == null) {
                batch.set(
                    userDoc(uid),
                    mapOf(
                        "userId" to uid,
                        "dairyName" to "Gokul Shudh Dairy",
                        "ownerName" to (auth.currentUser?.displayName ?: "Ramesh Patel"),
                        "phone" to "9876543210",
                        "address" to "Ward 4, Station Road, Jaipur",
                        "cowRate" to 60.0,
                        "buffaloRate" to 80.0,
                        "mixedRate" to 70.0,
                        "setupCompleted" to true,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            } else {
                batch.update(
                    userDoc(uid),
                    mapOf(
                        "setupCompleted" to true,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            }

            val demoCustomers = listOf(
                Triple("demo_c1", "Rajesh Sharma", Triple("9811122334", 1.5, MilkType.COW)) to
                    Triple(DeliverySchedule.MORNING, BillingModel.POSTPAID, 450.0),
                Triple("demo_c2", "Sunita Verma", Triple("9822233445", 1.0, MilkType.BUFFALO)) to
                    Triple(DeliverySchedule.BOTH, BillingModel.PREPAID, 2000.0),
                Triple("demo_c3", "Anil Gupta", Triple("9833344556", 2.0, MilkType.BUFFALO)) to
                    Triple(DeliverySchedule.MORNING, BillingModel.POSTPAID, 0.0),
                Triple("demo_c4", "Kavita Joshi", Triple("9844455667", 1.0, MilkType.COW)) to
                    Triple(DeliverySchedule.EVENING, BillingModel.PREPAID, 180.0),
                Triple("demo_c5", "Vikram Rathore", Triple("9855566778", 2.5, MilkType.MIXED)) to
                    Triple(DeliverySchedule.MORNING, BillingModel.POSTPAID, 800.0),
            )

            val cowRate = existingProfile?.cowRate ?: 60.0
            val bufRate = existingProfile?.buffaloRate ?: 80.0
            val mixRate = existingProfile?.mixedRate ?: 70.0

            demoCustomers.forEach { (base, cfg) ->
                val (id, name, details) = base
                val (phone, qty, milk) = details
                val (schedule, billing, opening) = cfg

                val cRef = customersCol(uid).document(id)
                batch.set(
                    cRef,
                    mapOf(
                        "userId" to uid,
                        "name" to name,
                        "phone" to phone,
                        "address" to "Shanti Nagar",
                        "dailyQuantity" to qty,
                        "milkType" to milk.name,
                        "deliverySchedule" to schedule.name,
                        "billingModel" to billing.name,
                        "active" to true,
                        "startDate" to startDate,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )

                if (opening > 0.0) {
                    if (billing == BillingModel.POSTPAID) {
                        batch.set(
                            deliveriesCol(uid).document("init_$id"),
                            mapOf(
                                "userId" to uid,
                                "customerId" to id,
                                "date" to startDate,
                                "shift" to DeliveryShift.MORNING.name,
                                "quantity" to 1.0,
                                "priceAtTime" to opening,
                                "type" to DeliveryType.INITIAL_DUES.name,
                                "delivered" to true,
                                "milkType" to milk.name,
                                "note" to "Opening Udhar",
                                "createdAt" to FieldValue.serverTimestamp(),
                                "updatedAt" to FieldValue.serverTimestamp(),
                            )
                        )
                    } else {
                        batch.set(
                            paymentsCol(uid).document("init_$id"),
                            mapOf(
                                "userId" to uid,
                                "customerId" to id,
                                "amount" to opening,
                                "date" to startDate,
                                "mode" to PaymentMode.INITIAL_DEPOSIT.name,
                                "note" to "Opening Wallet Deposit",
                                "createdAt" to FieldValue.serverTimestamp(),
                                "updatedAt" to FieldValue.serverTimestamp(),
                            )
                        )
                    }
                }

                val rate = when (milk) {
                    MilkType.COW -> cowRate
                    MilkType.BUFFALO -> bufRate
                    MilkType.MIXED -> mixRate
                }
                for (offset in 5 downTo 1) {
                    val dDate = LedgerEngine.shiftDate(today, -offset)
                    if (schedule.includesShift(DeliveryShift.MORNING)) {
                        val dId = LedgerEngine.regularDeliveryId(id, dDate, DeliveryShift.MORNING)
                        batch.set(
                            deliveriesCol(uid).document(dId),
                            mapOf(
                                "userId" to uid,
                                "customerId" to id,
                                "date" to dDate,
                                "shift" to DeliveryShift.MORNING.name,
                                "quantity" to qty,
                                "priceAtTime" to rate,
                                "type" to DeliveryType.REGULAR.name,
                                "delivered" to true,
                                "milkType" to milk.name,
                                "createdAt" to FieldValue.serverTimestamp(),
                                "updatedAt" to FieldValue.serverTimestamp(),
                            )
                        )
                    }
                    if (schedule.includesShift(DeliveryShift.EVENING)) {
                        val dId = LedgerEngine.regularDeliveryId(id, dDate, DeliveryShift.EVENING)
                        batch.set(
                            deliveriesCol(uid).document(dId),
                            mapOf(
                                "userId" to uid,
                                "customerId" to id,
                                "date" to dDate,
                                "shift" to DeliveryShift.EVENING.name,
                                "quantity" to qty,
                                "priceAtTime" to rate,
                                "type" to DeliveryType.REGULAR.name,
                                "delivered" to true,
                                "milkType" to milk.name,
                                "createdAt" to FieldValue.serverTimestamp(),
                                "updatedAt" to FieldValue.serverTimestamp(),
                            )
                        )
                    }
                }
            }

            // Sample payments
            batch.set(
                paymentsCol(uid).document("demo_p1"),
                mapOf(
                    "userId" to uid,
                    "customerId" to "demo_c1",
                    "amount" to 500.0,
                    "date" to LedgerEngine.shiftDate(today, -1),
                    "mode" to PaymentMode.UPI.name,
                    "note" to "GPay",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.set(
                paymentsCol(uid).document("demo_p2"),
                mapOf(
                    "userId" to uid,
                    "customerId" to "demo_c5",
                    "amount" to 1000.0,
                    "date" to today,
                    "mode" to PaymentMode.CASH.name,
                    "note" to "Subah cash mila",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )

            // Sample expenses
            batch.set(
                expensesCol(uid).document("demo_e1"),
                mapOf(
                    "userId" to uid,
                    "amount" to 1400.0,
                    "category" to ExpenseCategory.FODDER.name,
                    "description" to "Hara chara & khal",
                    "date" to LedgerEngine.shiftDate(today, -2),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.set(
                expensesCol(uid).document("demo_e2"),
                mapOf(
                    "userId" to uid,
                    "amount" to 450.0,
                    "category" to ExpenseCategory.FUEL.name,
                    "description" to "Bike petrol delivery round",
                    "date" to today,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )

            // Sample today's stock
            batch.set(
                inventoryCol(uid).document(today),
                mapOf(
                    "userId" to uid,
                    "date" to today,
                    "morningCollected" to 18.0,
                    "eveningCollected" to 10.0,
                    "notes" to "Taaza doodh collection",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )

            batch.commit().addOnFailureListener { e ->
                handleFirestoreError(e, OperationType.WRITE, "users/$uid")
                _writeErrors.tryEmit(e.localizedMessage ?: "Failed to load demo data")
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/$userId")
            Result.failure(e)
        }
    }

    suspend fun resetAllData(userId: String): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val subcollections = listOf("customers", "deliveries", "payments", "expenses", "inventory", "rateHistory")
            for (sub in subcollections) {
                val snap = userDoc(uid).collection(sub).get().await()
                val chunks = snap.documents.chunked(400)
                for (chunk in chunks) {
                    val batch = db.batch()
                    chunk.forEach { batch.delete(it.reference) }
                    batch.commit().await()
                }
            }
            userDoc(uid).update(
                mapOf(
                    "setupCompleted" to false,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
