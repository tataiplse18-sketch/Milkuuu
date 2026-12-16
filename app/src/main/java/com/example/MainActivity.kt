package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.firebase.ConnectivityObserver
import com.example.data.firebase.DairyRepository
import com.example.domain.model.Customer
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.signOutUser
import com.example.ui.components.AuroraBackground
import com.example.ui.components.BalanceBadge
import com.example.ui.components.DairyTopBar
import com.example.ui.components.DesktopSideRail
import com.example.ui.components.ErrorRetryCard
import com.example.ui.components.FloatingGlassDock
import com.example.ui.components.LoadingSkeletonView
import com.example.ui.components.MainNavTab
import com.example.ui.screens.CustomerFormScreen
import com.example.ui.screens.CustomerProfileScreen
import com.example.ui.screens.CustomersListScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.DeliveryBoardScreen
import com.example.ui.screens.ExpensesScreen
import com.example.ui.screens.InvoiceScreen
import com.example.ui.screens.LedgerAuditScreen
import com.example.ui.screens.MoreMenuScreen
import com.example.ui.screens.PaymentsBoardScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SetupWizardScreen
import com.example.ui.screens.StockInventoryScreen
import com.example.ui.theme.DairyLedgerTheme
import com.example.ui.viewmodel.DairyViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

object DairyRoutes {
    const val DASHBOARD = "dashboard"
    const val DELIVERY = "delivery"
    const val CUSTOMERS = "customers"
    const val PAYMENTS = "payments"
    const val MORE = "more"

    const val CUSTOMER_NEW = "customer_new"
    const val CUSTOMER_EDIT = "customer_edit/{customerId}"
    const val CUSTOMER_PROFILE = "customer_profile/{customerId}"
    const val INVOICE = "invoice/{customerId}/{yearMonth}"
    const val STOCK = "stock"
    const val EXPENSES = "expenses"
    const val REPORTS = "reports"
    const val LEDGER = "ledger"
    const val SETTINGS = "settings"

    fun customerProfile(id: String) = "customer_profile/$id"
    fun customerEdit(id: String) = "customer_edit/$id"
    fun invoice(id: String, yearMonth: String) = "invoice/$id/$yearMonth"
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DairyLedgerRoot()
        }
    }
}

@Composable
fun DairyLedgerRoot() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        DairyLedgerTheme {
            AuthScreen(
                onAuthSuccess = { currentUser = Firebase.auth.currentUser }
            )
        }
    } else {
        val uid = user.uid
        val displayName = user.displayName.orEmpty()
        key(uid) {
            AuthenticatedDairyApp(
                currentUserId = uid,
                defaultOwnerName = displayName,
            )
        }
    }
}

@Composable
fun AuthenticatedDairyApp(
    currentUserId: String,
    defaultOwnerName: String,
) {
    val viewModel: DairyViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                DairyViewModel(
                    repository = DairyRepository(db),
                    connectivityObserver = ConnectivityObserver(app),
                    currentUserId = currentUserId,
                    defaultOwnerName = defaultOwnerName,
                )
            }
        }
    )

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val darkOverride by viewModel.darkThemeOverride.collectAsStateWithLifecycle()
    val wizardDismissed by viewModel.wizardDismissedThisSession.collectAsStateWithLifecycle()

    val isDark = darkOverride ?: isSystemInDarkTheme()
    val snackbarHostState = remember { SnackbarHostState() }
    val navController = rememberNavController()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var showGlobalSearch by remember { mutableStateOf(false) }
    var openPaymentQuickAdd by remember { mutableStateOf(false) }
    var openExpenseQuickAdd by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.toastMessages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    DairyLedgerTheme(darkTheme = isDark) {
        when {
            uiState.isLoading -> {
                AuroraBackground {
                    Box(modifier = Modifier.statusBarsPadding()) {
                        LoadingSkeletonView()
                    }
                }
            }

            uiState.error != null -> {
                AuroraBackground {
                    ErrorRetryCard(
                        message = uiState.error ?: "Unknown error",
                        onRetry = { viewModel.retryObservation() },
                    )
                }
            }

            !uiState.profile.setupCompleted && !wizardDismissed -> {
                SetupWizardScreen(
                    initialProfile = uiState.profile,
                    onCompleteSetup = { dName, oName, phone, addr, cow, buf, mix ->
                        viewModel.saveProfileAndRates(dName, oName, phone, addr, cow, buf, mix, true)
                    },
                    onSkip = { viewModel.skipSetupWizard() },
                )
            }

            else -> {
                val backStackEntry by navController.currentBackStackEntryAsState()
                val currentRoute = backStackEntry?.destination?.route ?: DairyRoutes.DASHBOARD
                val isTopLevelTab = MainNavTab.entries.any { it.route == currentRoute }

                if (showGlobalSearch) {
                    GlobalCustomerSearchDialog(
                        customers = uiState.nonDeletedCustomers,
                        uiState = uiState,
                        onDismiss = { showGlobalSearch = false },
                        onSelectCustomer = { customerId ->
                            showGlobalSearch = false
                            navController.navigate(DairyRoutes.customerProfile(customerId))
                        },
                    )
                }

                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val isWideScreen = maxWidth >= 720.dp

                    AuroraBackground {
                        Row(modifier = Modifier.fillMaxSize()) {
                            if (isWideScreen && isTopLevelTab) {
                                DesktopSideRail(
                                    dairyName = uiState.profile.dairyName,
                                    currentRoute = currentRoute,
                                    onSelectTab = { tab ->
                                        navController.navigate(tab.route) {
                                            popUpTo(navController.graph.findStartDestination().id) {
                                                saveState = true
                                            }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    },
                                )
                            }

                            Scaffold(
                                containerColor = androidx.compose.ui.graphics.Color.Transparent,
                                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                                topBar = {
                                    if (isTopLevelTab) {
                                        DairyTopBar(
                                            dairyName = uiState.profile.dairyName,
                                            isOnline = uiState.isOnline,
                                            pendingSyncCount = uiState.pendingSyncCount,
                                            onOpenSearch = { showGlobalSearch = true },
                                            onQuickAddCustomer = { navController.navigate(DairyRoutes.CUSTOMER_NEW) },
                                            onQuickAddPayment = {
                                                openPaymentQuickAdd = true
                                                navController.navigate(DairyRoutes.PAYMENTS) {
                                                    popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                                    launchSingleTop = true
                                                }
                                            },
                                            onQuickAddExpense = {
                                                openExpenseQuickAdd = true
                                                navController.navigate(DairyRoutes.EXPENSES)
                                            },
                                            modifier = Modifier.statusBarsPadding(),
                                        )
                                    }
                                },
                                bottomBar = {
                                    if (!isWideScreen && isTopLevelTab) {
                                        FloatingGlassDock(
                                            currentRoute = currentRoute,
                                            onSelectTab = { tab ->
                                                openPaymentQuickAdd = false
                                                navController.navigate(tab.route) {
                                                    popUpTo(navController.graph.findStartDestination().id) {
                                                        saveState = true
                                                    }
                                                    launchSingleTop = true
                                                    restoreState = true
                                                }
                                            },
                                        )
                                    }
                                },
                            ) { innerPadding ->
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(top = innerPadding.calculateTopPadding()),
                                ) {
                                    NavHost(
                                        navController = navController,
                                        startDestination = DairyRoutes.DASHBOARD,
                                    ) {
                                        composable(DairyRoutes.DASHBOARD) {
                                            DashboardScreen(
                                                uiState = uiState,
                                                onGoDelivery = {
                                                    navController.navigate(DairyRoutes.DELIVERY) {
                                                        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                                        launchSingleTop = true
                                                    }
                                                },
                                                onGoPayments = {
                                                    openPaymentQuickAdd = true
                                                    navController.navigate(DairyRoutes.PAYMENTS) {
                                                        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                                        launchSingleTop = true
                                                    }
                                                },
                                                onGoAddCustomer = { navController.navigate(DairyRoutes.CUSTOMER_NEW) },
                                                onGoStock = { navController.navigate(DairyRoutes.STOCK) },
                                                onGoCustomers = {
                                                    navController.navigate(DairyRoutes.CUSTOMERS) {
                                                        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                                        launchSingleTop = true
                                                    }
                                                },
                                                onGoExpenses = { navController.navigate(DairyRoutes.EXPENSES) },
                                                onGoReports = { navController.navigate(DairyRoutes.REPORTS) },
                                                onLoadDemoData = { viewModel.loadDemoData() },
                                            )
                                        }

                                        composable(DairyRoutes.DELIVERY) {
                                            DeliveryBoardScreen(
                                                uiState = uiState,
                                                onToggleDelivery = { cust, date, shift ->
                                                    viewModel.toggleDelivery(cust, date, shift)
                                                },
                                                onStepQuantity = { cust, date, shift, delta ->
                                                    viewModel.stepDeliveryQuantity(cust, date, shift, delta)
                                                },
                                                onBlockedFutureDate = {
                                                    viewModel.showToast("Aane wali date ki delivery mark nahi ho sakti")
                                                },
                                                onAddCustomer = { navController.navigate(DairyRoutes.CUSTOMER_NEW) },
                                            )
                                        }

                                        composable(DairyRoutes.CUSTOMERS) {
                                            CustomersListScreen(
                                                uiState = uiState,
                                                onCustomerClick = { id ->
                                                    navController.navigate(DairyRoutes.customerProfile(id))
                                                },
                                                onAddCustomer = { navController.navigate(DairyRoutes.CUSTOMER_NEW) },
                                            )
                                        }

                                        composable(DairyRoutes.PAYMENTS) {
                                            val autoOpen = openPaymentQuickAdd
                                            LaunchedEffect(autoOpen) {
                                                if (autoOpen) openPaymentQuickAdd = false
                                            }
                                            PaymentsBoardScreen(
                                                uiState = uiState,
                                                openAddImmediately = autoOpen,
                                                onAddPayment = viewModel::addPayment,
                                                onDeletePayment = viewModel::deletePayment,
                                                onOpenCustomer = { id ->
                                                    navController.navigate(DairyRoutes.customerProfile(id))
                                                },
                                            )
                                        }

                                        composable(DairyRoutes.MORE) {
                                            MoreMenuScreen(
                                                onOpenStock = { navController.navigate(DairyRoutes.STOCK) },
                                                onOpenExpenses = { navController.navigate(DairyRoutes.EXPENSES) },
                                                onOpenReports = { navController.navigate(DairyRoutes.REPORTS) },
                                                onOpenLedger = { navController.navigate(DairyRoutes.LEDGER) },
                                                onOpenSettings = { navController.navigate(DairyRoutes.SETTINGS) },
                                            )
                                        }

                                        composable(DairyRoutes.CUSTOMER_NEW) {
                                            CustomerFormScreen(
                                                existingCustomer = null,
                                                onSaveNew = viewModel::addCustomer,
                                                onSaveEdit = { _, _, _, _, _, _, _, _, _ -> false },
                                                onToggleActive = { _, _ -> },
                                                onSoftDelete = {},
                                                onBack = { navController.popBackStack() },
                                            )
                                        }

                                        composable(
                                            route = DairyRoutes.CUSTOMER_EDIT,
                                            arguments = listOf(navArgument("customerId") { type = NavType.StringType }),
                                        ) { entry ->
                                            val custId = entry.arguments?.getString("customerId").orEmpty()
                                            val customer = uiState.customers.firstOrNull { it.id == custId }
                                            if (customer == null) {
                                                LaunchedEffect(Unit) { navController.popBackStack() }
                                            } else {
                                                CustomerFormScreen(
                                                    existingCustomer = customer,
                                                    onSaveNew = { _, _, _, _, _, _, _, _, _ -> false },
                                                    onSaveEdit = viewModel::updateCustomer,
                                                    onToggleActive = viewModel::setCustomerActive,
                                                    onSoftDelete = { id ->
                                                        viewModel.softDeleteCustomer(id)
                                                        navController.popBackStack(DairyRoutes.CUSTOMERS, false)
                                                    },
                                                    onBack = { navController.popBackStack() },
                                                )
                                            }
                                        }

                                        composable(
                                            route = DairyRoutes.CUSTOMER_PROFILE,
                                            arguments = listOf(navArgument("customerId") { type = NavType.StringType }),
                                        ) { entry ->
                                            val custId = entry.arguments?.getString("customerId").orEmpty()
                                            val customer = uiState.customers.firstOrNull { it.id == custId }
                                            if (customer == null) {
                                                LaunchedEffect(Unit) { navController.popBackStack() }
                                            } else {
                                                CustomerProfileScreen(
                                                    customer = customer,
                                                    uiState = uiState,
                                                    onBack = { navController.popBackStack() },
                                                    onEditCustomer = {
                                                        navController.navigate(DairyRoutes.customerEdit(customer.id))
                                                    },
                                                    onOpenInvoice = { ym ->
                                                        navController.navigate(DairyRoutes.invoice(customer.id, ym))
                                                    },
                                                    onAddPayment = viewModel::addPayment,
                                                    onAdjustBalance = viewModel::adjustCustomerBalance,
                                                    onToast = viewModel::showToast,
                                                )
                                            }
                                        }

                                        composable(
                                            route = DairyRoutes.INVOICE,
                                            arguments = listOf(
                                                navArgument("customerId") { type = NavType.StringType },
                                                navArgument("yearMonth") { type = NavType.StringType },
                                            ),
                                        ) { entry ->
                                            val custId = entry.arguments?.getString("customerId").orEmpty()
                                            val ym = entry.arguments?.getString("yearMonth").orEmpty()
                                            val customer = uiState.customers.firstOrNull { it.id == custId }
                                            if (customer == null) {
                                                LaunchedEffect(Unit) { navController.popBackStack() }
                                            } else {
                                                InvoiceScreen(
                                                    customer = customer,
                                                    initialMonth = ym,
                                                    uiState = uiState,
                                                    onBack = { navController.popBackStack() },
                                                    onToast = viewModel::showToast,
                                                )
                                            }
                                        }

                                        composable(DairyRoutes.STOCK) {
                                            StockInventoryScreen(
                                                uiState = uiState,
                                                onSaveInventory = viewModel::saveInventoryDay,
                                                onBack = { navController.popBackStack() },
                                            )
                                        }

                                        composable(DairyRoutes.EXPENSES) {
                                            val autoOpen = openExpenseQuickAdd
                                            LaunchedEffect(autoOpen) {
                                                if (autoOpen) openExpenseQuickAdd = false
                                            }
                                            ExpensesScreen(
                                                uiState = uiState,
                                                openAddImmediately = autoOpen,
                                                onAddExpense = viewModel::addExpense,
                                                onDeleteExpense = viewModel::deleteExpense,
                                                onBack = { navController.popBackStack() },
                                            )
                                        }

                                        composable(DairyRoutes.REPORTS) {
                                            ReportsScreen(
                                                uiState = uiState,
                                                onOpenCustomer = { id ->
                                                    navController.navigate(DairyRoutes.customerProfile(id))
                                                },
                                                onBack = { navController.popBackStack() },
                                            )
                                        }

                                        composable(DairyRoutes.LEDGER) {
                                            LedgerAuditScreen(
                                                uiState = uiState,
                                                onOpenCustomer = { id ->
                                                    navController.navigate(DairyRoutes.customerProfile(id))
                                                },
                                                onBack = { navController.popBackStack() },
                                            )
                                        }

                                        composable(DairyRoutes.SETTINGS) {
                                            SettingsScreen(
                                                uiState = uiState,
                                                darkThemeOverride = darkOverride,
                                                onSetDarkTheme = viewModel::setDarkTheme,
                                                onSaveProfileAndRates = { d, o, p, a, c, b, m ->
                                                    viewModel.saveProfileAndRates(d, o, p, a, c, b, m, true)
                                                },
                                                onLoadDemoData = viewModel::loadDemoData,
                                                onResetAllData = viewModel::resetAllData,
                                                onSignOut = {
                                                    signOutUser(credentialManager, scope)
                                                },
                                                onBack = { navController.popBackStack() },
                                                onToast = viewModel::showToast,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GlobalCustomerSearchDialog(
    customers: List<Customer>,
    uiState: com.example.ui.viewmodel.DairyUiState,
    onDismiss: () -> Unit,
    onSelectCustomer: (String) -> Unit,
) {
    var query by remember { mutableStateOf("") }
    val results = remember(customers, query) {
        val q = query.trim()
        if (q.isEmpty()) customers.take(10) else customers.filter {
            it.name.contains(q, ignoreCase = true) || it.phone.contains(q)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Grahak Khojein") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Naam ya phone likhein...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 260.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    items(results, key = { it.id }) { cust ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectCustomer(cust.id) },
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(cust.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    if (cust.phone.isNotBlank()) {
                                        Text(cust.phone, style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                                BalanceBadge(
                                    balance = uiState.balances[cust.id],
                                    billingModel = cust.billingEnum,
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Band Karein") }
        },
    )
}
