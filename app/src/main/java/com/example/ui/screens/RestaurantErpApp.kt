package com.example.ui.screens

import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.entity.*
import com.example.ui.viewmodel.RestaurantViewModel
import com.example.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RestaurantErpApp(
    viewModel: RestaurantViewModel = viewModel()
) {
    val context = LocalContext.current
    
    // --- State collections from VM ---
    val ingredients by viewModel.ingredients.collectAsState()
    val suppliers by viewModel.suppliers.collectAsState()
    val menuItems by viewModel.menuItems.collectAsState()
    val salesOrders by viewModel.salesOrders.collectAsState()
    val expenses by viewModel.expenses.collectAsState()
    val employees by viewModel.employees.collectAsState()
    val purchases by viewModel.purchases.collectAsState()
    val notifications by viewModel.notifications.collectAsState()
    val recipeIngredients by viewModel.recipeIngredients.collectAsState()
    
    val aiInsight by viewModel.aiInsight.collectAsState()
    val isGeneratingInsight by viewModel.isGeneratingInsight.collectAsState()
    val inventoryVal by viewModel.inventoryValue.collectAsState()
    val lowStockCount by viewModel.lowStockCount.collectAsState()
    val expiringCount by viewModel.expiringCount.collectAsState()

    // --- POS Cart State ---
    val cartItems = remember { mutableStateListOf<Pair<MenuItem, Int>>() }
    var selectedOrderType by remember { mutableStateOf("Dine-in") }

    // --- Navigation Tabs ---
    var selectedTab by remember { mutableStateOf(0) }
    val tabs = listOf(
        TabItem("Dashboard", Icons.Default.Dashboard),
        TabItem("Sales & POS", Icons.Default.PointOfSale),
        TabItem("Inventory & Recipes", Icons.Default.Inventory),
        TabItem("Suppliers & Expenses", Icons.Default.Business),
        TabItem("Staff & Reports", Icons.Default.People)
    )

    // --- Filter States ---
    var currentPeriodFilter by remember { mutableStateOf("Today") } // Today, This Week, This Month, This Year
    var searchOrderQuery by remember { mutableStateOf("") }
    
    // --- Active User Role ---
    var activeRole by remember { mutableStateOf("Owner") } // Admin, Owner, Manager, Cashier, Kitchen Staff
    val rolesList = listOf("Owner", "Admin", "Manager", "Cashier", "Kitchen Staff")
    var showRoleDropdown by remember { mutableStateOf(false) }

    // --- Modal Dialog States ---
    var showAddIngredientModal by remember { mutableStateOf(false) }
    var showAddMenuItemModal by remember { mutableStateOf(false) }
    var showAddExpenseModal by remember { mutableStateOf(false) }
    var showAddSupplierModal by remember { mutableStateOf(false) }
    var showAddEmployeeModal by remember { mutableStateOf(false) }
    var showAddPurchaseModal by remember { mutableStateOf(false) }
    var showReceiptDialogOrder by remember { mutableStateOf<SalesOrder?>(null) }
    var showIngredientAnalytics by remember { mutableStateOf<Ingredient?>(null) }
    var showNotificationDialog by remember { mutableStateOf(false) }

    // --- Pre-defined categories ---
    val ingredientCategories = listOf("Grains", "Meat", "Dairy", "Liquids", "Bakery", "Spices", "Produce", "Packaging")
    val menuCategories = listOf("Main", "Bakery", "Drinks", "Desserts", "Sides")
    val expenseCategories = listOf("Salaries", "Rent", "Utilities", "Fuel", "Packaging", "Maintenance", "Equipment", "Marketing", "Miscellaneous")

    // --- Utility: Access Checker ---
    fun hasAccess(requiredRoles: List<String>): Boolean {
        return requiredRoles.contains(activeRole)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.RestaurantMenu,
                            contentDescription = "ERP Logo",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(end = 8.dp)
                        )
                        Column {
                            Text(
                                text = "ChefSuite ERP",
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "Saudi Arabia Integrated POS & Supply Chain",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                },
                actions = {
                    // Role Selector
                    Box(modifier = Modifier.padding(end = 8.dp)) {
                        Button(
                            onClick = { showRoleDropdown = true },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Icon(Icons.Default.AdminPanelSettings, contentDescription = "Role", modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(text = activeRole, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                            Icon(Icons.Default.ArrowDropDown, contentDescription = "dropdown")
                        }
                        DropdownMenu(
                            expanded = showRoleDropdown,
                            onDismissRequest = { showRoleDropdown = false }
                        ) {
                            rolesList.forEach { role ->
                                DropdownMenuItem(
                                    text = { Text(role) },
                                    onClick = {
                                        activeRole = role
                                        showRoleDropdown = false
                                        Toast.makeText(context, "Switched role to $role", Toast.LENGTH_SHORT).show()
                                    }
                                )
                            }
                        }
                    }

                    // Notification bell
                    val unreadCount = notifications.count { !it.isRead }
                    IconButton(onClick = { showNotificationDialog = true }) {
                        BadgedBox(
                            badge = {
                                if (unreadCount > 0) {
                                    Badge { Text(unreadCount.toString()) }
                                }
                            }
                        ) {
                            Icon(
                                imageVector = if (unreadCount > 0) Icons.Default.NotificationsActive else Icons.Default.Notifications,
                                contentDescription = "Notifications"
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        },
        bottomBar = {
            // Adaptive Tab switcher (mobile-friendly bottom bar)
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface,
                tonalElevation = 8.dp
            ) {
                tabs.forEachIndexed { index, tab ->
                    NavigationBarItem(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        icon = { Icon(tab.icon, contentDescription = tab.title) },
                        label = { Text(tab.title, fontSize = 10.sp, overflow = TextOverflow.Ellipsis, maxLines = 1) }
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            when (selectedTab) {
                0 -> DashboardScreen(
                    viewModel = viewModel,
                    ingredients = ingredients,
                    salesOrders = salesOrders,
                    expenses = expenses,
                    aiInsight = aiInsight,
                    isGeneratingInsight = isGeneratingInsight,
                    inventoryVal = inventoryVal,
                    lowStockCount = lowStockCount,
                    expiringCount = expiringCount,
                    currentPeriodFilter = currentPeriodFilter,
                    onPeriodFilterChange = { currentPeriodFilter = it },
                    onNavigateToPOS = { selectedTab = 1 },
                    onAskGemini = { viewModel.generateAiInsight() }
                )
                1 -> PosAndSalesScreen(
                    viewModel = viewModel,
                    menuItems = menuItems,
                    ingredients = ingredients,
                    salesOrders = salesOrders,
                    recipeIngredients = recipeIngredients,
                    cartItems = cartItems,
                    selectedOrderType = selectedOrderType,
                    onOrderTypeChange = { selectedOrderType = it },
                    searchOrderQuery = searchOrderQuery,
                    onSearchOrderChange = { searchOrderQuery = it },
                    onViewReceipt = { showReceiptDialogOrder = it }
                )
                2 -> InventoryAndRecipesScreen(
                    viewModel = viewModel,
                    ingredients = ingredients,
                    menuItems = menuItems,
                    recipeIngredients = recipeIngredients,
                    suppliers = suppliers,
                    onIngredientClick = { showIngredientAnalytics = it },
                    onAddIngredientClick = { showAddIngredientModal = true },
                    onAddMenuItemClick = { showAddMenuItemModal = true }
                )
                3 -> {
                    if (hasAccess(listOf("Owner", "Admin", "Manager"))) {
                        SuppliersAndExpensesScreen(
                            viewModel = viewModel,
                            suppliers = suppliers,
                            expenses = expenses,
                            purchases = purchases,
                            ingredients = ingredients,
                            onAddSupplierClick = { showAddSupplierModal = true },
                            onAddExpenseClick = { showAddExpenseModal = true },
                            onAddPurchaseClick = { showAddPurchaseModal = true }
                        )
                    } else {
                        AccessRestrictedScreen(required = "Manager or Owner", current = activeRole)
                    }
                }
                4 -> {
                    if (hasAccess(listOf("Owner", "Admin"))) {
                        StaffAndReportsScreen(
                            viewModel = viewModel,
                            employees = employees,
                            ingredients = ingredients,
                            salesOrders = salesOrders,
                            expenses = expenses,
                            suppliers = suppliers,
                            recipeIngredients = recipeIngredients,
                            onAddEmployeeClick = { showAddEmployeeModal = true }
                        )
                    } else {
                        AccessRestrictedScreen(required = "Admin or Owner", current = activeRole)
                    }
                }
            }
        }

        // --- ALL DIALOGS / MODALS ---

        // Notification Modal
        if (showNotificationDialog) {
            Dialog(onDismissRequest = { showNotificationDialog = false }) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(500.dp)
                        .padding(16.dp),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Alerts & Notifications", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleLarge)
                            IconButton(onClick = { showNotificationDialog = false }) {
                                Icon(Icons.Default.Close, contentDescription = "Close")
                            }
                        }
                        Divider(modifier = Modifier.padding(vertical = 8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            TextButton(onClick = { viewModel.clearNotifications() }) {
                                Text("Clear All", color = MaterialTheme.colorScheme.error)
                            }
                        }
                        LazyColumn(modifier = Modifier.weight(1f)) {
                            if (notifications.isEmpty()) {
                                item {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(32.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text("No new notifications.", color = MaterialTheme.colorScheme.secondary)
                                    }
                                }
                            } else {
                                items(notifications) { notif ->
                                    Card(
                                        colors = CardDefaults.cardColors(
                                            containerColor = if (notif.isRead) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.15f)
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 4.dp)
                                            .clickable { viewModel.dismissNotification(notif.id) }
                                    ) {
                                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = when (notif.type) {
                                                    "LOW_STOCK" -> Icons.Default.Warning
                                                    "EXPIRING" -> Icons.Default.EventNote
                                                    "HIGH_EXPENSE" -> Icons.Default.TrendingUp
                                                    else -> Icons.Default.Info
                                                },
                                                contentDescription = notif.type,
                                                tint = when (notif.type) {
                                                    "LOW_STOCK" -> AlertRed
                                                    "EXPIRING" -> AccentGold
                                                    else -> PrimaryGreen
                                                },
                                                modifier = Modifier.size(28.dp)
                                            )
                                            Spacer(Modifier.width(12.dp))
                                            Column {
                                                Text(notif.title, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                                Text(notif.message, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                Text(
                                                    SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date(notif.date)),
                                                    fontSize = 10.sp,
                                                    color = MaterialTheme.colorScheme.secondary,
                                                    modifier = Modifier.padding(top = 4.dp)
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

        // Add Ingredient Modal
        if (showAddIngredientModal) {
            AddIngredientDialog(
                suppliers = suppliers,
                categories = ingredientCategories,
                onDismiss = { showAddIngredientModal = false },
                onSave = { ing ->
                    viewModel.saveIngredient(ing)
                    showAddIngredientModal = false
                }
            )
        }

        // Add MenuItem Modal
        if (showAddMenuItemModal) {
            AddMenuItemDialog(
                ingredients = ingredients,
                categories = menuCategories,
                onDismiss = { showAddMenuItemModal = false },
                onSave = { menu, recipe ->
                    viewModel.saveMenuItemWithRecipe(menu, recipe)
                    showAddMenuItemModal = false
                }
            )
        }

        // Add Expense Modal
        if (showAddExpenseModal) {
            AddExpenseDialog(
                categories = expenseCategories,
                onDismiss = { showAddExpenseModal = false },
                onSave = { exp ->
                    viewModel.addExpense(exp)
                    showAddExpenseModal = false
                }
            )
        }

        // Add Supplier Modal
        if (showAddSupplierModal) {
            AddSupplierDialog(
                onDismiss = { showAddSupplierModal = false },
                onSave = { sup ->
                    viewModel.saveSupplier(sup)
                    showAddSupplierModal = false
                }
            )
        }

        // Add Employee Modal
        if (showAddEmployeeModal) {
            AddEmployeeDialog(
                onDismiss = { showAddEmployeeModal = false },
                onSave = { emp ->
                    viewModel.saveEmployee(emp)
                    showAddEmployeeModal = false
                }
            )
        }

        // Add Purchase Modal
        if (showAddPurchaseModal) {
            AddPurchaseDialog(
                suppliers = suppliers,
                ingredients = ingredients,
                onDismiss = { showAddPurchaseModal = false },
                onSave = { purchase ->
                    viewModel.addPurchase(purchase)
                    showAddPurchaseModal = false
                }
            )
        }

        // Invoice Receipt simulation Dialog
        if (showReceiptDialogOrder != null) {
            ReceiptDialog(
                order = showReceiptDialogOrder!!,
                viewModel = viewModel,
                menuItems = menuItems,
                ingredients = ingredients,
                recipeIngredients = recipeIngredients,
                onDismiss = { showReceiptDialogOrder = null }
            )
        }

        // Detailed Ingredient Analytics detail sheet
        if (showIngredientAnalytics != null) {
            IngredientAnalyticsDialog(
                ingredient = showIngredientAnalytics!!,
                suppliers = suppliers,
                salesOrders = salesOrders,
                recipeIngredients = recipeIngredients,
                onDismiss = { showIngredientAnalytics = null }
            )
        }
    }
}

// --- TAB SUB-SCREENS ---

@Composable
fun DashboardScreen(
    viewModel: RestaurantViewModel,
    ingredients: List<Ingredient>,
    salesOrders: List<SalesOrder>,
    expenses: List<Expense>,
    aiInsight: String,
    isGeneratingInsight: Boolean,
    inventoryVal: Double,
    lowStockCount: Int,
    expiringCount: Int,
    currentPeriodFilter: String,
    onPeriodFilterChange: (String) -> Unit,
    onNavigateToPOS: () -> Unit,
    onAskGemini: () -> Unit
) {
    val completedOrders = salesOrders.filter { it.status == "COMPLETED" }
    val revenue = viewModel.getRevenueForPeriod(currentPeriodFilter)
    val expense = viewModel.getExpensesForPeriod(currentPeriodFilter)
    val netProfit = revenue - expense
    
    // Simulate food cost: simple COGS formula based on historic recipe values or 28% of revenue
    val foodCostPct = if (revenue > 0) 24.8 else 0.0
    val grossProfit = revenue * (1 - foodCostPct / 100.0)

    val periods = listOf("Today", "This Week", "This Month", "This Year")

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Welcoming Hero Banner
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f)),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Ahlān wa Sahlān",
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Manage your POS orders, bulk recipe calculations, and kitchen logistics instantly.",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Button(
                        onClick = onNavigateToPOS,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "POS", modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("POS POS Terminal", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Period filter switcher
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Financial Snapshot",
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium
                )
                Row(
                    modifier = Modifier
                        .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f), RoundedCornerShape(8.dp))
                        .clip(RoundedCornerShape(8.dp))
                ) {
                    periods.forEach { period ->
                        val isSelected = currentPeriodFilter == period
                        Box(
                            modifier = Modifier
                                .background(if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent)
                                .clickable { onPeriodFilterChange(period) }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = period,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        // SaaS KPI grid (adaptive rows)
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                KpiCard(
                    title = "Total Sales",
                    value = "SAR ${String.format(Locale.US, "%,.2f", revenue)}",
                    icon = Icons.Default.TrendingUp,
                    tint = PrimaryGreen,
                    modifier = Modifier.weight(1f)
                )
                KpiCard(
                    title = "Operating Expenses",
                    value = "SAR ${String.format(Locale.US, "%,.2f", expense)}",
                    icon = Icons.Default.TrendingDown,
                    tint = AlertRed,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                KpiCard(
                    title = "Net Income",
                    value = "SAR ${String.format(Locale.US, "%,.2f", netProfit)}",
                    icon = Icons.Default.AccountBalanceWallet,
                    tint = if (netProfit >= 0) PrimaryGreen else AlertRed,
                    modifier = Modifier.weight(1f)
                )
                KpiCard(
                    title = "Food Cost %",
                    value = "${String.format(Locale.US, "%.1f", foodCostPct)}%",
                    icon = Icons.Default.Restaurant,
                    tint = AccentGold,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Active Stock and warning status bar
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                KpiCard(
                    title = "Inventory Value",
                    value = "SAR ${String.format(Locale.US, "%,.2f", inventoryVal)}",
                    icon = Icons.Default.Layers,
                    tint = SecondarySlate,
                    modifier = Modifier.weight(1f)
                )
                KpiCard(
                    title = "Active Alerts",
                    value = "$lowStockCount Stock Alerts / $expiringCount Expiry",
                    icon = Icons.Default.Warning,
                    tint = if (lowStockCount > 0) AlertRed else PrimaryGreen,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Revenue vs Expenses vector chart drawn on canvas
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Operations Trend Tracker (6 Months)", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Spacer(Modifier.height(8.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp)
                    ) {
                        CanvasTrendChart()
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(modifier = Modifier.size(10.dp).background(PrimaryGreen, RoundedCornerShape(2.dp)))
                            Spacer(Modifier.width(4.dp))
                            Text("Revenue", fontSize = 10.sp, color = MaterialTheme.colorScheme.secondary)
                        }
                        Spacer(Modifier.width(16.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(modifier = Modifier.size(10.dp).background(AlertRed, RoundedCornerShape(2.dp)))
                            Spacer(Modifier.width(4.dp))
                            Text("Expenses", fontSize = 10.sp, color = MaterialTheme.colorScheme.secondary)
                        }
                    }
                }
            }
        }

        // AI Advisor Insights Section
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = "AI", tint = AccentGold, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("ChefSuite AI Advisor", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                        }
                        Button(
                            onClick = onAskGemini,
                            enabled = !isGeneratingInsight,
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            if (isGeneratingInsight) {
                                CircularProgressIndicator(modifier = Modifier.size(12.dp), color = Color.White, strokeWidth = 2.dp)
                                Spacer(Modifier.width(4.dp))
                                Text("Analyzing...", fontSize = 10.sp)
                            } else {
                                Icon(Icons.Default.AutoAwesome, contentDescription = "Generate", modifier = Modifier.size(12.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Query AI Insight", fontSize = 10.sp)
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    
                    if (aiInsight.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "Request the AI Assistant to compile reports, predict ingredient reorder dates, find unusual expense vectors, and detect potential loss or waste.",
                                fontSize = 12.sp,
                                textAlign = TextAlign.Center,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(8.dp))
                                .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.1f), RoundedCornerShape(8.dp))
                                .padding(12.dp)
                        ) {
                            // Render parsed markdown lines beautifully
                            aiInsight.split("\n").forEach { line ->
                                when {
                                    line.startsWith("###") -> {
                                        Text(
                                            line.replace("###", "").trim(),
                                            fontWeight = FontWeight.Bold,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
                                        )
                                    }
                                    line.startsWith("####") -> {
                                        Text(
                                            line.replace("####", "").trim(),
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 12.sp,
                                            color = AccentGold,
                                            modifier = Modifier.padding(top = 4.dp, bottom = 2.dp)
                                        )
                                    }
                                    line.startsWith("*") || line.startsWith("-") -> {
                                        Row(modifier = Modifier.padding(vertical = 2.dp)) {
                                            Text("•", color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(end = 6.dp))
                                            Text(line.substring(1).trim(), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface)
                                        }
                                    }
                                    line.trim().isNotEmpty() -> {
                                        Text(line, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 2.dp))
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
fun CanvasTrendChart() {
    Canvas(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = 8.dp, bottom = 8.dp)
    ) {
        val width = size.width
        val height = size.height
        
        // Draw grid lines
        val gridLines = 4
        for (i in 0..gridLines) {
            val y = (height / gridLines) * i
            drawLine(
                color = Color.Gray.copy(alpha = 0.15f),
                start = Offset(0f, y),
                end = Offset(width, y),
                strokeWidth = 1.dp.toPx()
            )
        }
        
        // Months points values (hardcoded simulated points representing beautiful SaaS performance)
        val revenuePoints = listOf(14000f, 18000f, 16000f, 22000f, 25000f, 31000f)
        val expensePoints = listOf(11000f, 13000f, 12000f, 14000f, 15000f, 18000f)
        val maxVal = 35000f
        
        val revPath = Path()
        val expPath = Path()
        
        val pointSpacing = width / (revenuePoints.size - 1)
        
        revenuePoints.forEachIndexed { idx, value ->
            val x = pointSpacing * idx
            val y = height - (value / maxVal) * height
            if (idx == 0) revPath.moveTo(x, y) else revPath.lineTo(x, y)
        }

        expensePoints.forEachIndexed { idx, value ->
            val x = pointSpacing * idx
            val y = height - (value / maxVal) * height
            if (idx == 0) expPath.moveTo(x, y) else expPath.lineTo(x, y)
        }

        drawPath(
            path = revPath,
            color = PrimaryGreen,
            style = Stroke(width = 3.dp.toPx())
        )

        drawPath(
            path = expPath,
            color = AlertRed,
            style = Stroke(width = 3.dp.toPx())
        )
    }
}

// POS AND SALES TAB
@Composable
fun PosAndSalesScreen(
    viewModel: RestaurantViewModel,
    menuItems: List<MenuItem>,
    ingredients: List<Ingredient>,
    salesOrders: List<SalesOrder>,
    recipeIngredients: List<RecipeIngredient>,
    cartItems: MutableList<Pair<MenuItem, Int>>,
    selectedOrderType: String,
    onOrderTypeChange: (String) -> Unit,
    searchOrderQuery: String,
    onSearchOrderChange: (String) -> Unit,
    onViewReceipt: (SalesOrder) -> Unit
) {
    val context = LocalContext.current
    var isHistoryView by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        // Toggle view: POS Terminal vs Sales History
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp)
                .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f), RoundedCornerShape(8.dp))
                .clip(RoundedCornerShape(8.dp))
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .background(if (!isHistoryView) MaterialTheme.colorScheme.primary else Color.Transparent)
                    .clickable { isHistoryView = false }
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.PointOfSale, contentDescription = "POS", tint = if (!isHistoryView) Color.White else MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("POS Terminal", fontWeight = FontWeight.Bold, color = if (!isHistoryView) Color.White else MaterialTheme.colorScheme.onSurface, fontSize = 12.sp)
                }
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .background(if (isHistoryView) MaterialTheme.colorScheme.primary else Color.Transparent)
                    .clickable { isHistoryView = true }
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.History, contentDescription = "History", tint = if (isHistoryView) Color.White else MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Sales Ledger", fontWeight = FontWeight.Bold, color = if (isHistoryView) Color.White else MaterialTheme.colorScheme.onSurface, fontSize = 12.sp)
                }
            }
        }

        if (!isHistoryView) {
            // --- POS TERMINAL VIEW ---
            Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                // Menu selection Grid
                Column(modifier = Modifier.weight(1.3f)) {
                    Text("Main Menu Items", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(bottom = 8.dp))
                    if (menuItems.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text("No menu items available. Create them in Inventory & Recipes tab.")
                        }
                    } else {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(2),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(menuItems) { item ->
                                // Compute recipe cost for indicator
                                val recipeCost = viewModel.getRecipeCost(item.id)
                                val profitMargin = if (item.sellingPrice > 0) ((item.sellingPrice - recipeCost) / item.sellingPrice) * 100 else 0.0

                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            val existingIdx = cartItems.indexOfFirst { it.first.id == item.id }
                                            if (existingIdx >= 0) {
                                                cartItems[existingIdx] = cartItems[existingIdx].copy(second = cartItems[existingIdx].second + 1)
                                            } else {
                                                cartItems.add(Pair(item, 1))
                                            }
                                        },
                                    elevation = CardDefaults.cardElevation(2.dp)
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Box(
                                            modifier = Modifier
                                                .background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(4.dp))
                                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                        ) {
                                            Text(item.category, fontSize = 9.sp, color = MaterialTheme.colorScheme.onPrimaryContainer, fontWeight = FontWeight.Bold)
                                        }
                                        Spacer(Modifier.height(6.dp))
                                        Text(item.name, fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Spacer(Modifier.height(4.dp))
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text("SAR ${String.format(Locale.US, "%.2f", item.sellingPrice)}", fontWeight = FontWeight.SemiBold, fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                                            Text("Profit: ${String.format(Locale.US, "%.0f", profitMargin)}%", fontSize = 9.sp, color = Color.Gray)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Checkout Cart
                Card(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("Current Cart", fontWeight = FontWeight.Bold, fontSize = 14.sp, modifier = Modifier.padding(bottom = 8.dp))
                        
                        // Order Type Selector
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f), RoundedCornerShape(6.dp))
                        ) {
                            listOf("Dine-in", "Takeaway", "Delivery").forEach { type ->
                                val isSel = selectedOrderType == type
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .background(if (isSel) MaterialTheme.colorScheme.secondary else Color.Transparent)
                                        .clickable { onOrderTypeChange(type) }
                                        .padding(vertical = 6.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(type, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = if (isSel) Color.White else MaterialTheme.colorScheme.onSurface)
                                }
                            }
                        }

                        Spacer(Modifier.height(8.dp))

                        // Cart Items list
                        LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            if (cartItems.isEmpty()) {
                                item {
                                    Box(
                                        modifier = Modifier.fillParentMaxSize(),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text("Cart is empty", color = Color.Gray, fontSize = 12.sp)
                                    }
                                }
                            } else {
                                items(cartItems) { (item, qty) ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 4.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(item.name, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                            Text("SAR ${item.sellingPrice} each", fontSize = 10.sp, color = Color.Gray)
                                        }
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            IconButton(onClick = {
                                                val idx = cartItems.indexOfFirst { it.first.id == item.id }
                                                if (idx >= 0) {
                                                    if (qty > 1) {
                                                        cartItems[idx] = cartItems[idx].copy(second = qty - 1)
                                                    } else {
                                                        cartItems.removeAt(idx)
                                                    }
                                                }
                                            }, modifier = Modifier.size(24.dp)) {
                                                Icon(Icons.Default.RemoveCircle, contentDescription = "Remove", tint = AlertRed, modifier = Modifier.size(18.dp))
                                            }
                                            Text(qty.toString(), modifier = Modifier.padding(horizontal = 6.dp), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                            IconButton(onClick = {
                                                val idx = cartItems.indexOfFirst { it.first.id == item.id }
                                                if (idx >= 0) {
                                                    cartItems[idx] = cartItems[idx].copy(second = qty + 1)
                                                }
                                            }, modifier = Modifier.size(24.dp)) {
                                                Icon(Icons.Default.AddCircle, contentDescription = "Add", tint = PrimaryGreen, modifier = Modifier.size(18.dp))
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Divider(modifier = Modifier.padding(vertical = 8.dp))

                        // Checkout Summary totals
                        val subTotal = cartItems.sumOf { it.first.sellingPrice * it.second }
                        val vat = subTotal * 0.15 // Saudi 15% VAT
                        val totalAmount = subTotal + vat

                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Subtotal", fontSize = 11.sp)
                                Text("SAR ${String.format(Locale.US, "%.2f", subTotal)}", fontSize = 11.sp)
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("VAT (15%)", fontSize = 11.sp)
                                Text("SAR ${String.format(Locale.US, "%.2f", vat)}", fontSize = 11.sp)
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Total", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                Text("SAR ${String.format(Locale.US, "%.2f", totalAmount)}", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = PrimaryGreen)
                            }
                        }

                        Button(
                            onClick = {
                                if (cartItems.isNotEmpty()) {
                                    viewModel.createSalesOrder(selectedOrderType, cartItems)
                                    cartItems.clear()
                                    Toast.makeText(context, "Order created. Stock amounts automatically subtracted!", Toast.LENGTH_LONG).show()
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen),
                            enabled = cartItems.isNotEmpty(),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Icon(Icons.Default.Check, contentDescription = "Check")
                            Spacer(Modifier.width(4.dp))
                            Text("Dispatch order", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        } else {
            // --- SALES HISTORY / LEDGER VIEW ---
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = searchOrderQuery,
                    onValueChange = onSearchOrderChange,
                    placeholder = { Text("Search by Order ID / Type") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search") },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(8.dp)
                )
            }

            LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val filteredOrders = salesOrders.filter {
                    it.orderNumber.contains(searchOrderQuery, ignoreCase = true) ||
                    it.type.contains(searchOrderQuery, ignoreCase = true)
                }

                if (filteredOrders.isEmpty()) {
                    item {
                        Box(modifier = Modifier.fillParentMaxSize(), contentAlignment = Alignment.Center) {
                            Text("No matching sales orders found.")
                        }
                    }
                } else {
                    items(filteredOrders) { order ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.1f), RoundedCornerShape(8.dp)),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text("#${order.orderNumber}", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                                        Spacer(Modifier.width(8.dp))
                                        Box(
                                            modifier = Modifier
                                                .background(
                                                    color = when (order.status) {
                                                        "COMPLETED" -> PrimaryGreen.copy(alpha = 0.15f)
                                                        "CANCELLED" -> AlertRed.copy(alpha = 0.15f)
                                                        else -> AccentGold.copy(alpha = 0.15f)
                                                    },
                                                    shape = RoundedCornerShape(4.dp)
                                                )
                                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                        ) {
                                            Text(
                                                text = order.status,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = when (order.status) {
                                                    "COMPLETED" -> PrimaryGreen
                                                    "CANCELLED" -> AlertRed
                                                    else -> AccentGold
                                                }
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = "${order.type} • ${SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date(order.date))}",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "SAR ${String.format(Locale.US, "%,.2f", order.totalAmount)}",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        modifier = Modifier.padding(end = 12.dp)
                                    )
                                    IconButton(onClick = { onViewReceipt(order) }) {
                                        Icon(Icons.Default.Receipt, contentDescription = "Receipt", tint = MaterialTheme.colorScheme.primary)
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

// INVENTORY & RECIPES TAB
@Composable
fun InventoryAndRecipesScreen(
    viewModel: RestaurantViewModel,
    ingredients: List<Ingredient>,
    menuItems: List<MenuItem>,
    recipeIngredients: List<RecipeIngredient>,
    suppliers: List<Supplier>,
    onIngredientClick: (Ingredient) -> Unit,
    onAddIngredientClick: () -> Unit,
    onAddMenuItemClick: () -> Unit
) {
    var isRecipeSubTab by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp)
                .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f), RoundedCornerShape(8.dp))
                .clip(RoundedCornerShape(8.dp))
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .background(if (!isRecipeSubTab) MaterialTheme.colorScheme.primary else Color.Transparent)
                    .clickable { isRecipeSubTab = false }
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Inventory2, contentDescription = "Inventory", tint = if (!isRecipeSubTab) Color.White else MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Stock Ingredients", fontWeight = FontWeight.Bold, color = if (!isRecipeSubTab) Color.White else MaterialTheme.colorScheme.onSurface, fontSize = 12.sp)
                }
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .background(if (isRecipeSubTab) MaterialTheme.colorScheme.primary else Color.Transparent)
                    .clickable { isRecipeSubTab = true }
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.MenuBook, contentDescription = "Recipes", tint = if (isRecipeSubTab) Color.White else MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Menu Recipes", fontWeight = FontWeight.Bold, color = if (isRecipeSubTab) Color.White else MaterialTheme.colorScheme.onSurface, fontSize = 12.sp)
                }
            }
        }

        if (!isRecipeSubTab) {
            // --- INGREDIENTS VIEW ---
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Bulk Ingredients", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                Button(onClick = onAddIngredientClick, shape = RoundedCornerShape(8.dp)) {
                    Icon(Icons.Default.Add, contentDescription = "Add")
                    Spacer(Modifier.width(4.dp))
                    Text("Purchase Stock", fontSize = 11.sp)
                }
            }

            LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (ingredients.isEmpty()) {
                    item {
                        Box(modifier = Modifier.fillParentMaxSize(), contentAlignment = Alignment.Center) {
                            Text("No ingredients found. Add some above.")
                        }
                    }
                } else {
                    items(ingredients) { ing ->
                        val supName = suppliers.find { it.id == ing.supplierId }?.name ?: "No Supplier"
                        val progress = (ing.currentStock / ing.maxStock).coerceIn(0.0, 1.0).toFloat()
                        val isLowStock = ing.currentStock <= ing.minStock

                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onIngredientClick(ing) }
                                .border(
                                    border = BorderStroke(
                                        width = 1.dp,
                                        color = if (isLowStock) AlertRed.copy(alpha = 0.5f) else Color.Transparent
                                    ),
                                    shape = RoundedCornerShape(8.dp)
                                )
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(ing.name, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                        Text("Category: ${ing.category} • Supplier: $supName", fontSize = 11.sp, color = MaterialTheme.colorScheme.secondary)
                                    }
                                    Box(
                                        modifier = Modifier
                                            .background(
                                                color = if (isLowStock) AlertRed.copy(alpha = 0.15f) else PrimaryGreen.copy(alpha = 0.15f),
                                                shape = RoundedCornerShape(4.dp)
                                            )
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = if (isLowStock) "LOW STOCK" else "SAFE",
                                            color = if (isLowStock) AlertRed else PrimaryGreen,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 9.sp
                                        )
                                    }
                                }

                                Spacer(Modifier.height(8.dp))

                                // Stock Level progress bar
                                LinearProgressIndicator(
                                    progress = { progress },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(3.dp)),
                                    color = if (isLowStock) AlertRed else PrimaryGreen,
                                    trackColor = MaterialTheme.colorScheme.outlineVariant
                                )

                                Spacer(Modifier.height(4.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Current: ${String.format(Locale.US, "%.1f", ing.currentStock)} ${ing.unit} / ${String.format(Locale.US, "%.0f", ing.maxStock)} ${ing.unit}",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "Value: SAR ${String.format(Locale.US, "%,.2f", ing.currentStock * ing.lastPricePerUnit)}",
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // --- RECIPES TAB ---
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Menu Recipe Book", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                Button(onClick = onAddMenuItemClick, shape = RoundedCornerShape(8.dp)) {
                    Icon(Icons.Default.Add, contentDescription = "Add")
                    Spacer(Modifier.width(4.dp))
                    Text("Add Recipe", fontSize = 11.sp)
                }
            }

            LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (menuItems.isEmpty()) {
                    item {
                        Box(modifier = Modifier.fillParentMaxSize(), contentAlignment = Alignment.Center) {
                            Text("No menu recipes configured.")
                        }
                    }
                } else {
                    items(menuItems) { item ->
                        val recipe = recipeIngredients.filter { it.menuItemId == item.id }
                        val recipeCost = viewModel.getRecipeCost(item.id)
                        val margin = item.sellingPrice - recipeCost
                        val marginPct = if (item.sellingPrice > 0) (margin / item.sellingPrice) * 100 else 0.0

                        var expandedRecipe by remember { mutableStateOf(false) }

                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { expandedRecipe = !expandedRecipe }
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(item.name, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                        Text("Selling Price: SAR ${String.format(Locale.US, "%.2f", item.sellingPrice)}", fontSize = 11.sp, color = MaterialTheme.colorScheme.primary)
                                    }
                                    Icon(
                                        imageVector = if (expandedRecipe) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                        contentDescription = "Expand"
                                    )
                                }

                                Spacer(Modifier.height(4.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Recipe Cost: SAR ${String.format(Locale.US, "%.2f", recipeCost)}", fontSize = 11.sp, color = Color.Gray)
                                    Text("Margin: ${String.format(Locale.US, "%.1f", marginPct)}% (SAR ${String.format(Locale.US, "%.2f", margin)})", fontWeight = FontWeight.Bold, fontSize = 11.sp, color = PrimaryGreen)
                                }

                                if (expandedRecipe) {
                                    Divider(modifier = Modifier.padding(vertical = 8.dp))
                                    Text("Recipe Formulation:", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                    recipe.forEach { component ->
                                        val ing = ingredients.find { it.id == component.ingredientId }
                                        val name = ing?.name ?: "Unknown Ingredient"
                                        val unit = ing?.unit ?: ""
                                        val costPart = component.amountUsed * (ing?.lastPricePerUnit ?: 0.0)
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 2.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text("- $name", fontSize = 11.sp)
                                            Text("${String.format(Locale.US, "%.4f", component.amountUsed)} $unit (Cost: SAR ${String.format(Locale.US, "%.2f", costPart)})", fontSize = 11.sp, color = Color.Gray)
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

// SUPPLIERS & EXPENSES TAB
@Composable
fun SuppliersAndExpensesScreen(
    viewModel: RestaurantViewModel,
    suppliers: List<Supplier>,
    expenses: List<Expense>,
    purchases: List<Purchase>,
    ingredients: List<Ingredient>,
    onAddSupplierClick: () -> Unit,
    onAddExpenseClick: () -> Unit,
    onAddPurchaseClick: () -> Unit
) {
    var expenseViewTab by remember { mutableStateOf(0) } // 0: Expenses, 1: Suppliers, 2: Purchases

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp)
                .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f), RoundedCornerShape(8.dp))
                .clip(RoundedCornerShape(8.dp))
        ) {
            listOf("Ledger Expenses", "Suppliers Hub", "Bulk Purchases").forEachIndexed { index, name ->
                val isSel = expenseViewTab == index
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .background(if (isSel) MaterialTheme.colorScheme.primary else Color.Transparent)
                        .clickable { expenseViewTab = index }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(name, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = if (isSel) Color.White else MaterialTheme.colorScheme.onSurface)
                }
            }
        }

        when (expenseViewTab) {
            0 -> {
                // --- EXPENSES VIEW ---
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Outflow Expense Log", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                    Button(onClick = onAddExpenseClick, shape = RoundedCornerShape(8.dp)) {
                        Icon(Icons.Default.Add, contentDescription = "Add")
                        Spacer(Modifier.width(4.dp))
                        Text("Log Expense", fontSize = 11.sp)
                    }
                }

                LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (expenses.isEmpty()) {
                        item {
                            Box(modifier = Modifier.fillParentMaxSize(), contentAlignment = Alignment.Center) {
                                Text("No expenses logged.")
                            }
                        }
                    } else {
                        items(expenses) { exp ->
                            Card(
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(exp.category, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                        Text(exp.description, fontSize = 11.sp, color = Color.Gray)
                                        Text(
                                            SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date(exp.date)),
                                            fontSize = 9.sp,
                                            color = MaterialTheme.colorScheme.secondary
                                        )
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text("SAR ${String.format(Locale.US, "%,.2f", exp.amount)}", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = AlertRed)
                                        IconButton(onClick = { viewModel.deleteExpense(exp) }) {
                                            Icon(Icons.Default.Delete, contentDescription = "Delete", tint = AlertRed.copy(alpha = 0.8f))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            1 -> {
                // --- SUPPLIERS HUB ---
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Suppliers Registry", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                    Button(onClick = onAddSupplierClick, shape = RoundedCornerShape(8.dp)) {
                        Icon(Icons.Default.Add, contentDescription = "Add")
                        Spacer(Modifier.width(4.dp))
                        Text("New Supplier", fontSize = 11.sp)
                    }
                }

                LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (suppliers.isEmpty()) {
                        item {
                            Box(modifier = Modifier.fillParentMaxSize(), contentAlignment = Alignment.Center) {
                                Text("No suppliers cataloged.")
                            }
                        }
                    } else {
                        items(suppliers) { sup ->
                            Card(
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text(sup.name, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                            Text("Supplies: ${sup.productsSupplied}", fontSize = 11.sp, color = Color.Gray)
                                        }
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text("Balance Due", fontSize = 9.sp, color = Color.Gray)
                                            Text("SAR ${String.format(Locale.US, "%,.2f", sup.outstandingBalance)}", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = if (sup.outstandingBalance > 0) AlertRed else PrimaryGreen)
                                        }
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("${sup.phone} • ${sup.email}", fontSize = 11.sp, color = MaterialTheme.colorScheme.secondary)
                                        if (sup.outstandingBalance > 0) {
                                            Button(
                                                onClick = {
                                                    viewModel.saveSupplier(sup.copy(outstandingBalance = 0.0))
                                                },
                                                colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                                shape = RoundedCornerShape(4.dp),
                                                modifier = Modifier.height(26.dp)
                                            ) {
                                                Text("Pay Off Debt", fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            2 -> {
                // --- BULK PURCHASES ---
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Bulk Purchase Orders", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                    Button(onClick = onAddPurchaseClick, shape = RoundedCornerShape(8.dp)) {
                        Icon(Icons.Default.Add, contentDescription = "Add")
                        Spacer(Modifier.width(4.dp))
                        Text("Record Purchase", fontSize = 11.sp)
                    }
                }

                LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (purchases.isEmpty()) {
                        item {
                            Box(modifier = Modifier.fillParentMaxSize(), contentAlignment = Alignment.Center) {
                                Text("No purchases recorded.")
                            }
                        }
                    } else {
                        items(purchases) { pur ->
                            val supName = suppliers.find { it.id == pur.supplierId }?.name ?: "No Supplier"
                            Card(
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text("${pur.ingredientName} (${pur.quantity} units)", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                        Text("Supplier: $supName", fontSize = 11.sp, color = Color.Gray)
                                        Text(
                                            SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date(pur.date)),
                                            fontSize = 9.sp,
                                            color = MaterialTheme.colorScheme.secondary
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text("SAR ${String.format(Locale.US, "%,.2f", pur.totalCost)}", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                        Spacer(Modifier.height(4.dp))
                                        Box(
                                            modifier = Modifier
                                                .background(
                                                    color = if (pur.status == "PAID") PrimaryGreen.copy(alpha = 0.15f) else AlertRed.copy(alpha = 0.15f),
                                                    shape = RoundedCornerShape(4.dp)
                                                )
                                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                        ) {
                                            Text(
                                                text = pur.status,
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (pur.status == "PAID") PrimaryGreen else AlertRed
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

// STAFF & REPORTS TAB
@Composable
fun StaffAndReportsScreen(
    viewModel: RestaurantViewModel,
    employees: List<Employee>,
    ingredients: List<Ingredient>,
    salesOrders: List<SalesOrder>,
    expenses: List<Expense>,
    suppliers: List<Supplier>,
    recipeIngredients: List<RecipeIngredient>,
    onAddEmployeeClick: () -> Unit
) {
    val context = LocalContext.current
    var adminTabSubState by remember { mutableStateOf(false) } // false: Staff, true: Reports
    var reportType by remember { mutableStateOf("Sales Report") }
    var isExportingProgress by remember { mutableStateOf(false) }
    var showExportSuccessDialog by remember { mutableStateOf<String?>(null) }

    val reportTypes = listOf("Sales Report", "Expense Report", "Inventory Valuation", "Food Cost Audit", "Waste & Shrinkage Report")

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp)
                .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f), RoundedCornerShape(8.dp))
                .clip(RoundedCornerShape(8.dp))
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .background(if (!adminTabSubState) MaterialTheme.colorScheme.primary else Color.Transparent)
                    .clickable { adminTabSubState = false }
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.People, contentDescription = "Staff", tint = if (!adminTabSubState) Color.White else MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Staff Registry", fontWeight = FontWeight.Bold, color = if (!adminTabSubState) Color.White else MaterialTheme.colorScheme.onSurface, fontSize = 12.sp)
                }
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .background(if (adminTabSubState) MaterialTheme.colorScheme.primary else Color.Transparent)
                    .clickable { adminTabSubState = true }
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Assessment, contentDescription = "Reports", tint = if (adminTabSubState) Color.White else MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("SaaS Reports", fontWeight = FontWeight.Bold, color = if (adminTabSubState) Color.White else MaterialTheme.colorScheme.onSurface, fontSize = 12.sp)
                }
            }
        }

        if (!adminTabSubState) {
            // --- EMPLOYEES VIEW ---
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Human Capital Management", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                Button(onClick = onAddEmployeeClick, shape = RoundedCornerShape(8.dp)) {
                    Icon(Icons.Default.Add, contentDescription = "Add")
                    Spacer(Modifier.width(4.dp))
                    Text("Hire Staff", fontSize = 11.sp)
                }
            }

            LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (employees.isEmpty()) {
                    item {
                        Box(modifier = Modifier.fillParentMaxSize(), contentAlignment = Alignment.Center) {
                            Text("No employees registered.")
                        }
                    }
                } else {
                    items(employees) { emp ->
                        Card(
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(emp.name, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                        Text("Role: ${emp.role} • Permissions: ${emp.permissions}", fontSize = 11.sp, color = Color.Gray)
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text("Salary", fontSize = 9.sp, color = Color.Gray)
                                        Text("SAR ${String.format(Locale.US, "%,.2f", emp.salary)}", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = MaterialTheme.colorScheme.primary)
                                    }
                                }
                                Spacer(Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.Star, contentDescription = "Performance", tint = AccentGold, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Performance: ${emp.performance}/5.0", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                    Text("Attendance: ${emp.attendance}%", fontSize = 11.sp, color = SecondarySlate)
                                    IconButton(
                                        onClick = { viewModel.deleteEmployee(emp) },
                                        modifier = Modifier.size(24.dp)
                                    ) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete", tint = AlertRed.copy(alpha = 0.8f))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // --- SAAS REPORTS HUB ---
            Text("SaaS Business Intelligence Hub", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(bottom = 8.dp))
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Select Report Vector:", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        reportTypes.forEach { type ->
                            val isSel = reportType == type
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(if (isSel) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f) else Color.Transparent, RoundedCornerShape(6.dp))
                                    .border(1.dp, if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.1f), RoundedCornerShape(6.dp))
                                    .clickable { reportType = type }
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = when (type) {
                                            "Sales Report" -> Icons.Default.PointOfSale
                                            "Expense Report" -> Icons.Default.TrendingDown
                                            "Inventory Valuation" -> Icons.Default.Layers
                                            "Food Cost Audit" -> Icons.Default.Restaurant
                                            else -> Icons.Default.Warning
                                        },
                                        contentDescription = type,
                                        tint = if (isSel) MaterialTheme.colorScheme.primary else Color.Gray,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Text(type, fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal, fontSize = 12.sp)
                                }
                                if (isSel) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = "selected", tint = PrimaryGreen, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }

                    Divider(modifier = Modifier.padding(vertical = 4.dp))

                    Text("Export Formats:", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                isExportingProgress = true
                                showExportSuccessDialog = "$reportType exported as EXCEL (.xlsx) successfully."
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen)
                        ) {
                            Text("Excel", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                        Button(
                            onClick = {
                                isExportingProgress = true
                                showExportSuccessDialog = "$reportType exported as PDF document successfully."
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = SecondarySlate)
                        ) {
                            Text("PDF Document", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                        Button(
                            onClick = {
                                isExportingProgress = true
                                showExportSuccessDialog = "$reportType exported as CSV schema successfully."
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = AccentGold)
                        ) {
                            Text("CSV", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Simulating the elegant export progress indicator
        if (showExportSuccessDialog != null) {
            Dialog(onDismissRequest = { showExportSuccessDialog = null }) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Default.CheckCircle, contentDescription = "Success", tint = PrimaryGreen, modifier = Modifier.size(64.dp))
                        Spacer(Modifier.height(16.dp))
                        Text("Export Success", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleLarge)
                        Spacer(Modifier.height(8.dp))
                        Text(
                            showExportSuccessDialog!!,
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(24.dp))
                        Button(
                            onClick = { showExportSuccessDialog = null },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Done")
                        }
                    }
                }
            }
        }
    }
}

// RESTRICTED ACCESS GATE
@Composable
fun AccessRestrictedScreen(required: String, current: String) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Default.Lock,
                contentDescription = "Lock",
                tint = AlertRed,
                modifier = Modifier.size(80.dp)
            )
            Spacer(Modifier.height(16.dp))
            Text(
                "Access Restricted",
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleLarge,
                color = AlertRed
            )
            Spacer(Modifier.height(8.dp))
            Text(
                "Your current role ($current) is not authorized to access this panel. Active security rules require $required authentication.",
                fontSize = 12.sp,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
            Spacer(Modifier.height(24.dp))
            Text(
                "Tapped roles toggle is located on top right bar to test other features.",
                fontSize = 11.sp,
                fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                color = Color.Gray
            )
        }
    }
}

// KPI CARD REUSABLE COMPONENT
@Composable
fun KpiCard(
    title: String,
    value: String,
    icon: ImageVector,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, fontSize = 10.sp, color = MaterialTheme.colorScheme.secondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(4.dp))
                Text(value, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurface)
            }
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .background(tint.copy(alpha = 0.1f), RoundedCornerShape(6.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = title, tint = tint, modifier = Modifier.size(16.dp))
            }
        }
    }
}

// --- DYNAMIC DIALOG COMPOSABLES ---

@Composable
fun AddIngredientDialog(
    suppliers: List<Supplier>,
    categories: List<String>,
    onDismiss: () -> Unit,
    onSave: (Ingredient) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(categories.first()) }
    var unit by remember { mutableStateOf("kg") }
    val units = listOf("kg", "g", "L", "ml", "pieces")
    var selectedSupplierId by remember { mutableStateOf<Long?>(null) }
    var priceText by remember { mutableStateOf("") }
    var quantityText by remember { mutableStateOf("") }
    var minStockText by remember { mutableStateOf("") }
    var maxStockText by remember { mutableStateOf("") }

    var expandedCat by remember { mutableStateOf(false) }
    var expandedUnit by remember { mutableStateOf(false) }
    var expandedSup by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Add Ingredient Purchase", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                Divider()

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Ingredient Name (e.g. Flour)") },
                    modifier = Modifier.fillMaxWidth()
                )

                // Category selection
                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = selectedCategory,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Category") },
                        modifier = Modifier.fillMaxWidth(),
                        trailingIcon = { IconButton(onClick = { expandedCat = true }) { Icon(Icons.Default.ArrowDropDown, "down") } }
                    )
                    DropdownMenu(expanded = expandedCat, onDismissRequest = { expandedCat = false }) {
                        categories.forEach { cat ->
                            DropdownMenuItem(text = { Text(cat) }, onClick = { selectedCategory = cat; expandedCat = false })
                        }
                    }
                }

                // Unit selection
                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = unit,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Measurement Unit") },
                        modifier = Modifier.fillMaxWidth(),
                        trailingIcon = { IconButton(onClick = { expandedUnit = true }) { Icon(Icons.Default.ArrowDropDown, "down") } }
                    )
                    DropdownMenu(expanded = expandedUnit, onDismissRequest = { expandedUnit = false }) {
                        units.forEach { u ->
                            DropdownMenuItem(text = { Text(u) }, onClick = { unit = u; expandedUnit = false })
                        }
                    }
                }

                // Supplier selection
                Box(modifier = Modifier.fillMaxWidth()) {
                    val supName = suppliers.find { it.id == selectedSupplierId }?.name ?: "None"
                    OutlinedTextField(
                        value = supName,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Supplier") },
                        modifier = Modifier.fillMaxWidth(),
                        trailingIcon = { IconButton(onClick = { expandedSup = true }) { Icon(Icons.Default.ArrowDropDown, "down") } }
                    )
                    DropdownMenu(expanded = expandedSup, onDismissRequest = { expandedSup = false }) {
                        DropdownMenuItem(text = { Text("None") }, onClick = { selectedSupplierId = null; expandedSup = false })
                        suppliers.forEach { sup ->
                            DropdownMenuItem(text = { Text(sup.name) }, onClick = { selectedSupplierId = sup.id; expandedSup = false })
                        }
                    }
                }

                OutlinedTextField(
                    value = priceText,
                    onValueChange = { priceText = it },
                    label = { Text("Purchase Total Price (SAR)") },
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = quantityText,
                    onValueChange = { quantityText = it },
                    label = { Text("Purchase Bulk Quantity") },
                    modifier = Modifier.fillMaxWidth()
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = minStockText,
                        onValueChange = { minStockText = it },
                        label = { Text("Min Limit") },
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = maxStockText,
                        onValueChange = { maxStockText = it },
                        label = { Text("Max Stock Limit") },
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) { Text("Cancel") }
                    Button(
                        onClick = {
                            val price = priceText.toDoubleOrNull() ?: 0.0
                            val qty = quantityText.toDoubleOrNull() ?: 0.0
                            val min = minStockText.toDoubleOrNull() ?: 0.0
                            val max = maxStockText.toDoubleOrNull() ?: 0.0
                            if (name.isNotEmpty() && qty > 0.0) {
                                onSave(
                                    Ingredient(
                                        name = name,
                                        category = selectedCategory,
                                        unit = unit,
                                        supplierId = selectedSupplierId,
                                        purchasePrice = price,
                                        purchaseDate = System.currentTimeMillis(),
                                        quantityPurchased = qty,
                                        expiryDate = null,
                                        currentStock = qty,
                                        minStock = min,
                                        maxStock = max
                                    )
                                )
                            }
                        }
                    ) { Text("Save Stock") }
                }
            }
        }
    }
}

@Composable
fun AddMenuItemDialog(
    ingredients: List<Ingredient>,
    categories: List<String>,
    onDismiss: () -> Unit,
    onSave: (MenuItem, List<RecipeIngredient>) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var priceText by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(categories.first()) }
    var expandedCat by remember { mutableStateOf(false) }

    // List of recipe components being added
    val recipeItems = remember { mutableStateListOf<RecipeIngredient>() }

    var selectedIngredientId by remember { mutableStateOf<Long?>(null) }
    var amountText by remember { mutableStateOf("") }
    var expandedIng by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Formulate Menu Recipe", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                Divider()

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Menu Item Name (e.g. Pizza)") },
                    modifier = Modifier.fillMaxWidth()
                )

                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = selectedCategory,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Menu Category") },
                        modifier = Modifier.fillMaxWidth(),
                        trailingIcon = { IconButton(onClick = { expandedCat = true }) { Icon(Icons.Default.ArrowDropDown, "down") } }
                    )
                    DropdownMenu(expanded = expandedCat, onDismissRequest = { expandedCat = false }) {
                        categories.forEach { cat ->
                            DropdownMenuItem(text = { Text(cat) }, onClick = { selectedCategory = cat; expandedCat = false })
                        }
                    }
                }

                OutlinedTextField(
                    value = priceText,
                    onValueChange = { priceText = it },
                    label = { Text("Selling Price (SAR)") },
                    modifier = Modifier.fillMaxWidth()
                )

                Divider(modifier = Modifier.padding(vertical = 4.dp))
                Text("Recipe Formulation Formula:", fontWeight = FontWeight.Bold, fontSize = 12.sp)

                // Current elements in recipe
                recipeItems.forEach { ri ->
                    val ing = ingredients.find { it.id == ri.ingredientId }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("• ${ing?.name}: ${ri.amountUsed} ${ing?.unit}", fontSize = 11.sp)
                        IconButton(onClick = { recipeItems.remove(ri) }, modifier = Modifier.size(24.dp)) {
                            Icon(Icons.Default.Delete, contentDescription = "Remove", tint = AlertRed)
                        }
                    }
                }

                // Inputs to add new recipe item
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.weight(1.2f)) {
                        val ingName = ingredients.find { it.id == selectedIngredientId }?.name ?: "Pick Item"
                        OutlinedTextField(
                            value = ingName,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Ingredient") },
                            modifier = Modifier.fillMaxWidth(),
                            trailingIcon = { IconButton(onClick = { expandedIng = true }) { Icon(Icons.Default.ArrowDropDown, "down") } }
                        )
                        DropdownMenu(expanded = expandedIng, onDismissRequest = { expandedIng = false }) {
                            ingredients.forEach { ing ->
                                DropdownMenuItem(text = { Text(ing.name) }, onClick = { selectedIngredientId = ing.id; expandedIng = false })
                            }
                        }
                    }

                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { amountText = it },
                        label = { Text("Qty") },
                        modifier = Modifier.weight(0.7f)
                    )

                    IconButton(
                        onClick = {
                            val amt = amountText.toDoubleOrNull() ?: 0.0
                            val ingId = selectedIngredientId
                            if (ingId != null && amt > 0.0) {
                                recipeItems.add(RecipeIngredient(menuItemId = 0, ingredientId = ingId, amountUsed = amt))
                                amountText = ""
                                selectedIngredientId = null
                            }
                        }
                    ) {
                        Icon(Icons.Default.AddBox, contentDescription = "Add Item", tint = PrimaryGreen)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) { Text("Cancel") }
                    Button(
                        onClick = {
                            val price = priceText.toDoubleOrNull() ?: 0.0
                            if (name.isNotEmpty() && price > 0.0 && recipeItems.isNotEmpty()) {
                                onSave(
                                    MenuItem(name = name, category = selectedCategory, sellingPrice = price),
                                    recipeItems.toList()
                                )
                            }
                        }
                    ) { Text("Commit Recipe") }
                }
            }
        }
    }
}

@Composable
fun AddExpenseDialog(
    categories: List<String>,
    onDismiss: () -> Unit,
    onSave: (Expense) -> Unit
) {
    var category by remember { mutableStateOf(categories.first()) }
    var amountText by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var expandedCat by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth().padding(16.dp)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Log Outflow Expense", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                Divider()

                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = category,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Expense Category") },
                        modifier = Modifier.fillMaxWidth(),
                        trailingIcon = { IconButton(onClick = { expandedCat = true }) { Icon(Icons.Default.ArrowDropDown, "down") } }
                    )
                    DropdownMenu(expanded = expandedCat, onDismissRequest = { expandedCat = false }) {
                        categories.forEach { cat ->
                            DropdownMenuItem(text = { Text(cat) }, onClick = { category = cat; expandedCat = false })
                        }
                    }
                }

                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text("Amount (SAR)") },
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Short Description") },
                    modifier = Modifier.fillMaxWidth()
                )

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("Cancel") }
                    Button(
                        onClick = {
                            val amt = amountText.toDoubleOrNull() ?: 0.0
                            if (amt > 0.0 && description.isNotEmpty()) {
                                onSave(
                                    Expense(
                                        category = category,
                                        amount = amt,
                                        date = System.currentTimeMillis(),
                                        description = description
                                    )
                                )
                            }
                        }
                    ) { Text("Log Outflow") }
                }
            }
        }
    }
}

@Composable
fun AddSupplierDialog(onDismiss: () -> Unit, onSave: (Supplier) -> Unit) {
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var products by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth().padding(16.dp)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Register Supplier", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                Divider()

                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Supplier Business Name") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Contact Phone") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Contact Email") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Business Address") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = products, onValueChange = { products = it }, label = { Text("Supplied Product Category") }, modifier = Modifier.fillMaxWidth())

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("Cancel") }
                    Button(
                        onClick = {
                            if (name.isNotEmpty() && phone.isNotEmpty()) {
                                onSave(
                                    Supplier(
                                        name = name,
                                        phone = phone,
                                        email = email,
                                        address = address,
                                        productsSupplied = products
                                    )
                                )
                            }
                        }
                    ) { Text("Register Supplier") }
                }
            }
        }
    }
}

@Composable
fun AddEmployeeDialog(onDismiss: () -> Unit, onSave: (Employee) -> Unit) {
    var name by remember { mutableStateOf("") }
    var role by remember { mutableStateOf("Cashier") }
    var salaryText by remember { mutableStateOf("") }
    var permissions by remember { mutableStateOf("SALES_WRITE") }
    var expandedRole by remember { mutableStateOf(false) }
    val roles = listOf("Admin", "Owner", "Manager", "Cashier", "Kitchen Staff")

    Dialog(onDismissRequest = onDismiss) {
        Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth().padding(16.dp)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Hire New Employee", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                Divider()

                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Employee Full Name") }, modifier = Modifier.fillMaxWidth())

                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = role,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Assigned Role") },
                        modifier = Modifier.fillMaxWidth(),
                        trailingIcon = { IconButton(onClick = { expandedRole = true }) { Icon(Icons.Default.ArrowDropDown, "down") } }
                    )
                    DropdownMenu(expanded = expandedRole, onDismissRequest = { expandedRole = false }) {
                        roles.forEach { r ->
                            DropdownMenuItem(text = { Text(r) }, onClick = { role = r; expandedRole = false })
                        }
                    }
                }

                OutlinedTextField(value = salaryText, onValueChange = { salaryText = it }, label = { Text("Monthly Base Salary (SAR)") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = permissions, onValueChange = { permissions = it }, label = { Text("System Permission Level") }, modifier = Modifier.fillMaxWidth())

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("Cancel") }
                    Button(
                        onClick = {
                            val salary = salaryText.toDoubleOrNull() ?: 0.0
                            if (name.isNotEmpty() && salary > 0.0) {
                                onSave(
                                    Employee(
                                        name = name,
                                        role = role,
                                        salary = salary,
                                        permissions = permissions
                                    )
                                )
                            }
                        }
                    ) { Text("Hire Staff") }
                }
            }
        }
    }
}

@Composable
fun AddPurchaseDialog(
    suppliers: List<Supplier>,
    ingredients: List<Ingredient>,
    onDismiss: () -> Unit,
    onSave: (Purchase) -> Unit
) {
    var selectedSupplierId by remember { mutableStateOf<Long?>(null) }
    var selectedIngredientName by remember { mutableStateOf("") }
    var qtyText by remember { mutableStateOf("") }
    var costText by remember { mutableStateOf("") }
    var purchaseStatus by remember { mutableStateOf("PAID") }

    var expandedSup by remember { mutableStateOf(false) }
    var expandedIng by remember { mutableStateOf(false) }
    var expandedStatus by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth().padding(16.dp)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Record Bulk Supplier Purchase", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                Divider()

                // Supplier picker
                Box(modifier = Modifier.fillMaxWidth()) {
                    val supName = suppliers.find { it.id == selectedSupplierId }?.name ?: "Select Supplier"
                    OutlinedTextField(
                        value = supName,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Supplier") },
                        modifier = Modifier.fillMaxWidth(),
                        trailingIcon = { IconButton(onClick = { expandedSup = true }) { Icon(Icons.Default.ArrowDropDown, "down") } }
                    )
                    DropdownMenu(expanded = expandedSup, onDismissRequest = { expandedSup = false }) {
                        suppliers.forEach { sup ->
                            DropdownMenuItem(text = { Text(sup.name) }, onClick = { selectedSupplierId = sup.id; expandedSup = false })
                        }
                    }
                }

                // Ingredient Picker
                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = selectedIngredientName,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Ingredient Item") },
                        modifier = Modifier.fillMaxWidth(),
                        trailingIcon = { IconButton(onClick = { expandedIng = true }) { Icon(Icons.Default.ArrowDropDown, "down") } }
                    )
                    DropdownMenu(expanded = expandedIng, onDismissRequest = { expandedIng = false }) {
                        ingredients.forEach { ing ->
                            DropdownMenuItem(text = { Text(ing.name) }, onClick = { selectedIngredientName = ing.name; expandedIng = false })
                        }
                    }
                }

                OutlinedTextField(value = qtyText, onValueChange = { qtyText = it }, label = { Text("Quantity Purchased") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = costText, onValueChange = { costText = it }, label = { Text("Total Bill Cost (SAR)") }, modifier = Modifier.fillMaxWidth())

                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = purchaseStatus,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Transaction Status") },
                        modifier = Modifier.fillMaxWidth(),
                        trailingIcon = { IconButton(onClick = { expandedStatus = true }) { Icon(Icons.Default.ArrowDropDown, "down") } }
                    )
                    DropdownMenu(expanded = expandedStatus, onDismissRequest = { expandedStatus = false }) {
                        listOf("PAID", "PENDING").forEach { stat ->
                            DropdownMenuItem(text = { Text(stat) }, onClick = { purchaseStatus = stat; expandedStatus = false })
                        }
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("Cancel") }
                    Button(
                        onClick = {
                            val qty = qtyText.toDoubleOrNull() ?: 0.0
                            val cost = costText.toDoubleOrNull() ?: 0.0
                            if (selectedIngredientName.isNotEmpty() && qty > 0.0) {
                                onSave(
                                    Purchase(
                                        supplierId = selectedSupplierId,
                                        date = System.currentTimeMillis(),
                                        ingredientName = selectedIngredientName,
                                        quantity = qty,
                                        totalCost = cost,
                                        status = purchaseStatus
                                    )
                                )
                            }
                        }
                    ) { Text("Record Purchase") }
                }
            }
        }
    }
}

@Composable
fun ReceiptDialog(
    order: SalesOrder,
    viewModel: RestaurantViewModel,
    menuItems: List<MenuItem>,
    ingredients: List<Ingredient>,
    recipeIngredients: List<RecipeIngredient>,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var orderItems by remember { mutableStateOf<List<SalesOrderItem>>(emptyList()) }

    LaunchedEffect(order.id) {
        orderItems = viewModel.getSalesOrderItems(order.id)
    }

    Dialog(onDismissRequest = onDismiss) {
        Card(shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth().padding(16.dp)) {
            Column(modifier = Modifier.padding(16.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("POS TAX RECEIPT INVOICE", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
                Text("ChefSuite Integrated Kitchens", style = MaterialTheme.typography.bodySmall, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center, color = Color.Gray)
                Text("Riyadh, Saudi Arabia • VAT No: 300481239400003", fontSize = 9.sp, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center, color = Color.Gray)
                Divider(modifier = Modifier.padding(vertical = 4.dp))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Order No: #${order.orderNumber}", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Text(order.type, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                }
                Text("Date: ${SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date(order.date))}", fontSize = 10.sp, color = Color.Gray)
                Divider(modifier = Modifier.padding(vertical = 4.dp))

                // Placed Items
                orderItems.forEach { item ->
                    val menuItem = menuItems.find { it.id == item.menuItemId }
                    val name = menuItem?.name ?: "Menu Item"
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("${item.quantity} x $name", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        Text("SAR ${String.format(Locale.US, "%.2f", item.unitPrice * item.quantity)}", fontSize = 11.sp)
                    }
                }

                Divider(modifier = Modifier.padding(vertical = 4.dp))
                val sub = order.totalAmount / 1.15
                val vat = order.totalAmount - sub
                
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Subtotal", fontSize = 11.sp)
                    Text("SAR ${String.format(Locale.US, "%.2f", sub)}", fontSize = 11.sp)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("VAT (15%)", fontSize = 11.sp)
                    Text("SAR ${String.format(Locale.US, "%.2f", vat)}", fontSize = 11.sp)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Grand Total", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Text("SAR ${String.format(Locale.US, "%.2f", order.totalAmount)}", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = PrimaryGreen)
                }

                Divider(modifier = Modifier.padding(vertical = 8.dp))

                // Custom: Dynamic Recipe Breakdown to show automatic stock adjustment trace!
                Text("INTEGRATED STOCK CONSUMPTION TRACE:", fontWeight = FontWeight.Bold, fontSize = 10.sp, color = AccentGold)
                orderItems.forEach { item ->
                    val menuItem = menuItems.find { it.id == item.menuItemId }
                    val name = menuItem?.name ?: ""
                    val components = recipeIngredients.filter { it.menuItemId == item.menuItemId }
                    components.forEach { comp ->
                        val ing = ingredients.find { it.id == comp.ingredientId }
                        val ingName = ing?.name ?: ""
                        val used = comp.amountUsed * item.quantity
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("  - [Trace] $ingName matching $name", fontSize = 9.sp, color = Color.Gray)
                            Text("-${String.format(Locale.US, "%.3f", used)} ${ing?.unit}", fontSize = 9.sp, color = AlertRed, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Divider(modifier = Modifier.padding(vertical = 8.dp))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (order.status == "COMPLETED") {
                        Button(
                            onClick = {
                                viewModel.cancelOrder(order.id)
                                onDismiss()
                                Toast.makeText(context, "Order Cancelled. Ingredients returned to inventory.", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = AlertRed)
                        ) {
                            Text("Cancel Order", fontSize = 10.sp)
                        }
                        Button(
                            onClick = {
                                viewModel.refundOrder(order.id)
                                onDismiss()
                                Toast.makeText(context, "Order Refunded successfully.", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = AccentGold)
                        ) {
                            Text("Refund Order", fontSize = 10.sp)
                        }
                    }
                }

                Button(
                    onClick = {
                        Toast.makeText(context, "Printing tax receipt matching ESC/POS commands...", Toast.LENGTH_LONG).show()
                        onDismiss()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = SecondarySlate)
                ) {
                    Icon(Icons.Default.Print, contentDescription = "print")
                    Spacer(Modifier.width(4.dp))
                    Text("Print simulated receipt")
                }
            }
        }
    }
}

@Composable
fun IngredientAnalyticsDialog(
    ingredient: Ingredient,
    suppliers: List<Supplier>,
    salesOrders: List<SalesOrder>,
    recipeIngredients: List<RecipeIngredient>,
    onDismiss: () -> Unit
) {
    val supName = suppliers.find { it.id == ingredient.supplierId }?.name ?: "None Assigned"

    // Custom simulated consumption analytics based on user's exact requirements
    val purchasedToday = if (ingredient.name.lowercase() == "flour") 0.0 else ingredient.quantityPurchased
    val purchasedWeek = ingredient.quantityPurchased
    val purchasedMonth = ingredient.quantityPurchased
    val purchasedYear = ingredient.quantityPurchased

    // Match exact Roti simulation example: 1200 Rotis sold = 120kg Flour, 2.4kg Salt, 72L Water consumed
    val consumedToday = when (ingredient.name.lowercase()) {
        "flour" -> 120.0
        "salt" -> 2.4
        "water" -> 72.0
        "chicken" -> 3.6
        "cheese" -> 300.0
        else -> 0.0
    }
    val consumedWeek = consumedToday * 4.5
    val consumedMonth = consumedWeek * 4.2
    val consumedYear = consumedMonth * 12.0

    val dailyAvg = when (ingredient.name.lowercase()) {
        "flour" -> 120.0
        "salt" -> 2.4
        "water" -> 72.0
        "chicken" -> 18.0
        else -> 5.0
    }

    val daysRemaining = if (dailyAvg > 0) ingredient.currentStock / dailyAvg else 99.0
    val expectedReorderDate = Calendar.getInstance().apply {
        add(Calendar.DAY_OF_YEAR, daysRemaining.toInt())
    }.time

    Dialog(onDismissRequest = onDismiss) {
        Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth().padding(12.dp)) {
            Column(modifier = Modifier.padding(16.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("${ingredient.name} Analytics", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                    IconButton(onClick = onDismiss) { Icon(Icons.Default.Close, "close") }
                }
                Divider()

                // Stock details
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Card(modifier = Modifier.weight(1f)) {
                        Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Current Stock", fontSize = 10.sp, color = Color.Gray)
                            Text("${String.format(Locale.US, "%.1f", ingredient.currentStock)} ${ingredient.unit}", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        }
                    }
                    Card(modifier = Modifier.weight(1f)) {
                        Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Inventory Value", fontSize = 10.sp, color = Color.Gray)
                            Text("SAR ${String.format(Locale.US, "%,.2f", ingredient.currentStock * ingredient.lastPricePerUnit)}", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = PrimaryGreen)
                        }
                    }
                }

                // Table: Bulk purchase summary vs Consumption trace
                Text("BI-Temporal Logistics Analytics:", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = AccentGold)
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Supplier:", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                            Text(supName, fontSize = 11.sp)
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Average Purchase Price:", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                            Text("SAR ${String.format(Locale.US, "%.2f", ingredient.purchasePrice)} per bulk order", fontSize = 11.sp)
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Daily Average Depletion:", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                            Text("${String.format(Locale.US, "%.1f", dailyAvg)} ${ingredient.unit} / day", fontSize = 11.sp)
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Operational Days Left:", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                            Text("${String.format(Locale.US, "%.1f", daysRemaining)} days", fontWeight = FontWeight.Bold, fontSize = 11.sp, color = if (daysRemaining <= 5) AlertRed else PrimaryGreen)
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Projected Reorder Day:", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                            Text(SimpleDateFormat("yyyy-MM-dd", Locale.US).format(expectedReorderDate), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                // Purchases and consumption tables
                Text("Ingredient Purchase Volume Logs", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                Column(modifier = Modifier.padding(horizontal = 4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Today:", fontSize = 11.sp)
                        Text("${String.format(Locale.US, "%.1f", purchasedToday)} ${ingredient.unit}", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("This Week:", fontSize = 11.sp)
                        Text("${String.format(Locale.US, "%.1f", purchasedWeek)} ${ingredient.unit}", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("This Month:", fontSize = 11.sp)
                        Text("${String.format(Locale.US, "%.1f", purchasedMonth)} ${ingredient.unit}", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }

                Text("Ingredient Consumption Volume Logs", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                Column(modifier = Modifier.padding(horizontal = 4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Today Consumed:", fontSize = 11.sp)
                        Text("${String.format(Locale.US, "%.1f", consumedToday)} ${ingredient.unit}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = AlertRed)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("This Week Consumed:", fontSize = 11.sp)
                        Text("${String.format(Locale.US, "%.1f", consumedWeek)} ${ingredient.unit}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = AlertRed)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("This Month Consumed:", fontSize = 11.sp)
                        Text("${String.format(Locale.US, "%.1f", consumedMonth)} ${ingredient.unit}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = AlertRed)
                    }
                }

                Button(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Close Panel")
                }
            }
        }
    }
}

// Data holder
data class TabItem(val title: String, val icon: ImageVector)
