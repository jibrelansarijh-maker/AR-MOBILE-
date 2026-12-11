package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.AdminRepository
import com.example.data.ShopRepository
import com.example.model.UiState
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.signOut
import com.example.ui.screens.AccessoriesScreen
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.CartAndOrdersScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.RepairsScreen
import com.example.ui.theme.ARMobileTheme
import com.example.viewmodel.MainViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.collectLatest

object Routes {
    const val HOME = "home"
    const val ACCESSORIES = "accessories"
    const val REPAIRS = "repairs"
    const val CART = "cart"
    const val PROFILE = "profile"
    const val ADMIN = "admin"
}

private data class BottomNavTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val mainTabs = listOf(
    BottomNavTab(Routes.HOME, "Home", Icons.Filled.Home, Icons.Outlined.Home),
    BottomNavTab(Routes.ACCESSORIES, "Shop", Icons.Filled.ShoppingBag, Icons.Outlined.ShoppingBag),
    BottomNavTab(Routes.REPAIRS, "Repairs", Icons.Filled.Build, Icons.Outlined.Build),
    BottomNavTab(Routes.CART, "Cart", Icons.Filled.ShoppingCart, Icons.Outlined.ShoppingCart),
    BottomNavTab(Routes.PROFILE, "Profile", Icons.Filled.Person, Icons.Outlined.Person)
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ARMobileTheme {
                AppNavigation()
            }
        }
    }
}

@Composable
fun AppNavigation() {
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
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        key(user.uid) {
            MainAppShell(
                currentUserId = user.uid,
                userEmail = user.email ?: ""
            )
        }
    }
}

@Composable
fun MainAppShell(
    currentUserId: String,
    userEmail: String
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: MainViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                val auth = FirebaseAuth.getInstance()
                MainViewModel(
                    shopRepository = ShopRepository(db, auth),
                    adminRepository = AdminRepository(db, auth),
                    currentUserId = currentUserId,
                    auth = auth
                )
            }
        }
    )

    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: Routes.HOME

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(Unit) {
        viewModel.toastMessage.collectLatest { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    val productsState by viewModel.productsState.collectAsStateWithLifecycle()
    val repairsState by viewModel.repairsState.collectAsStateWithLifecycle()
    val offersState by viewModel.offersState.collectAsStateWithLifecycle()
    val cartState by viewModel.cartState.collectAsStateWithLifecycle()
    val myOrdersState by viewModel.myOrdersState.collectAsStateWithLifecycle()
    val myEnquiriesState by viewModel.myEnquiriesState.collectAsStateWithLifecycle()
    val userProfile by viewModel.userProfile.collectAsStateWithLifecycle()
    val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedProductCategory by viewModel.selectedProductCategory.collectAsStateWithLifecycle()
    val selectedRepairCategory by viewModel.selectedRepairCategory.collectAsStateWithLifecycle()

    val productCosts by viewModel.productCostsMap.collectAsStateWithLifecycle()
    val allOrdersState by viewModel.allOrdersState.collectAsStateWithLifecycle()
    val allEnquiriesState by viewModel.allEnquiriesState.collectAsStateWithLifecycle()
    val expensesState by viewModel.expensesState.collectAsStateWithLifecycle()
    val analytics by viewModel.salesAnalytics.collectAsStateWithLifecycle()

    val cartCount = ((cartState as? UiState.Success)?.data?.sumOf { it.quantity } ?: 0L).toInt()
    val showBottomBar = currentRoute != Routes.ADMIN

    fun navigateTopTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 700.dp && showBottomBar

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (showBottomBar && !useRail) {
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                        mainTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTopTab(tab.route) },
                                icon = {
                                    if (tab.route == Routes.CART && cartCount > 0) {
                                        BadgedBox(badge = { Badge { Text("$cartCount") } }) {
                                            Icon(
                                                if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = tab.label
                                            )
                                        }
                                    } else {
                                        Icon(
                                            if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    }
                                },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag("nav_${tab.route}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                        mainTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTopTab(tab.route) },
                                icon = {
                                    if (tab.route == Routes.CART && cartCount > 0) {
                                        BadgedBox(badge = { Badge { Text("$cartCount") } }) {
                                            Icon(
                                                if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = tab.label
                                            )
                                        }
                                    } else {
                                        Icon(
                                            if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    }
                                },
                                label = { Text(tab.label) }
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = Routes.HOME,
                    modifier = Modifier.weight(1f)
                ) {
                    composable(Routes.HOME) {
                        HomeScreen(
                            productsState = productsState,
                            repairsState = repairsState,
                            offersState = offersState,
                            cartCount = cartCount,
                            searchQuery = searchQuery,
                            isAdmin = isAdmin,
                            userProfile = userProfile,
                            onSearchChange = viewModel::setSearchQuery,
                            onNavigateToAccessories = { cat ->
                                if (cat != null) viewModel.setProductCategory(cat)
                                else viewModel.setProductCategory("All")
                                navigateTopTab(Routes.ACCESSORIES)
                            },
                            onNavigateToRepairs = { navigateTopTab(Routes.REPAIRS) },
                            onNavigateToCart = { navigateTopTab(Routes.CART) },
                            onNavigateToAdmin = {
                                if (isAdmin) navController.navigate(Routes.ADMIN)
                            },
                            onAddToCart = viewModel::addToCart,
                            onSubmitEnquiry = { name, phone, type, subject, msg, prodId, prodName, qty ->
                                viewModel.submitEnquiry(name, phone, type, subject, msg, prodId, prodName, qty)
                            }
                        )
                    }

                    composable(Routes.ACCESSORIES) {
                        AccessoriesScreen(
                            productsState = productsState,
                            selectedCategory = selectedProductCategory,
                            searchQuery = searchQuery,
                            userProfile = userProfile,
                            onCategorySelected = viewModel::setProductCategory,
                            onSearchChange = viewModel::setSearchQuery,
                            onAddToCart = viewModel::addToCart,
                            onSubmitEnquiry = { name, phone, type, subject, msg, prodId, prodName, qty ->
                                viewModel.submitEnquiry(name, phone, type, subject, msg, prodId, prodName, qty)
                            }
                        )
                    }

                    composable(Routes.REPAIRS) {
                        RepairsScreen(
                            repairsState = repairsState,
                            selectedCategory = selectedRepairCategory,
                            userProfile = userProfile,
                            onCategorySelected = viewModel::setRepairCategory,
                            onSubmitEnquiry = { name, phone, type, subject, msg, prodId, prodName, qty ->
                                viewModel.submitEnquiry(name, phone, type, subject, msg, prodId, prodName, qty)
                            }
                        )
                    }

                    composable(Routes.CART) {
                        CartAndOrdersScreen(
                            cartState = cartState,
                            ordersState = myOrdersState,
                            enquiriesState = myEnquiriesState,
                            productsState = productsState,
                            userProfile = userProfile,
                            isBusy = isBusy,
                            onUpdateCartQty = viewModel::updateCartQuantity,
                            onRemoveFromCart = viewModel::removeFromCart,
                            onPlaceOrder = viewModel::placeOrder,
                            onCancelPendingOrder = viewModel::cancelMyPendingOrder,
                            onSubmitGeneralEnquiry = { name, phone, subject, msg ->
                                viewModel.submitEnquiry(
                                    customerName = name,
                                    customerPhone = phone,
                                    enquiryType = "General",
                                    subject = subject,
                                    message = msg
                                )
                            }
                        )
                    }

                    composable(Routes.PROFILE) {
                        ProfileScreen(
                            userEmail = userEmail,
                            userUid = currentUserId,
                            userProfile = userProfile,
                            isAdmin = isAdmin,
                            isBusy = isBusy,
                            onSaveProfile = viewModel::updateProfile,
                            onOpenAdminDashboard = {
                                if (isAdmin) navController.navigate(Routes.ADMIN)
                            },
                            onSignOut = {
                                signOut(credentialManager = credentialManager, scope = scope)
                            }
                        )
                    }

                    composable(Routes.ADMIN) {
                        if (isAdmin) {
                            AdminDashboardScreen(
                                productsState = productsState,
                                productCosts = productCosts,
                                repairsState = repairsState,
                                offersState = offersState,
                                allOrdersState = allOrdersState,
                                allEnquiriesState = allEnquiriesState,
                                expensesState = expensesState,
                                analytics = analytics,
                                isBusy = isBusy,
                                onBack = { navController.popBackStack() },
                                onSelectSalesPeriod = viewModel::setSalesPeriod,
                                onSaveProduct = viewModel::saveProductWithCost,
                                onUpdateStock = viewModel::updateStock,
                                onDeleteProduct = viewModel::deleteProduct,
                                onSaveRepair = viewModel::saveRepairService,
                                onDeleteRepair = viewModel::deleteRepairService,
                                onSaveOffer = viewModel::saveOffer,
                                onDeleteOffer = viewModel::deleteOffer,
                                onUpdateOrderStatus = viewModel::updateOrderStatus,
                                onUpdateEnquiryStatus = viewModel::updateEnquiryStatus,
                                onSaveExpense = viewModel::saveExpense,
                                onDeleteExpense = viewModel::deleteExpense,
                                onSeedSampleCatalog = viewModel::seedSampleCatalog
                            )
                        } else {
                            LaunchedEffect(Unit) {
                                navController.popBackStack()
                            }
                        }
                    }
                }
            }
        }
    }
}
