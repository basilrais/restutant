package com.example.data.repository

import android.content.Context
import androidx.room.withTransaction
import com.example.data.database.AppDatabase
import com.example.data.entity.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import java.util.*

class RestaurantRepository(private val database: AppDatabase) {
    private val appDao = database.appDao()

    val allIngredients: Flow<List<Ingredient>> = appDao.getAllIngredientsFlow()
    val allSuppliers: Flow<List<Supplier>> = appDao.getAllSuppliersFlow()
    val allMenuItems: Flow<List<MenuItem>> = appDao.getAllMenuItemsFlow()
    val allSalesOrders: Flow<List<SalesOrder>> = appDao.getAllSalesOrdersFlow()
    val allExpenses: Flow<List<Expense>> = appDao.getAllExpensesFlow()
    val allEmployees: Flow<List<Employee>> = appDao.getAllEmployeesFlow()
    val allPurchases: Flow<List<Purchase>> = appDao.getAllPurchasesFlow()
    val allNotifications: Flow<List<AppNotification>> = appDao.getAllNotificationsFlow()
    val allRecipeIngredients: Flow<List<RecipeIngredient>> = appDao.getAllRecipeIngredientsFlow()

    // --- Core Stock Control Transaction ---
    suspend fun insertSalesOrderWithStockAdjustment(salesOrder: SalesOrder, items: List<SalesOrderItem>) {
        database.withTransaction {
            // 1. Insert Sales Order
            val orderId = appDao.insertSalesOrder(salesOrder)
            
            // 2. Insert order items & adjust ingredient inventory
            for (item in items) {
                appDao.insertSalesOrderItem(item.copy(salesOrderId = orderId))
                
                // Get recipe components
                val recipeComponents = appDao.getRecipeIngredientsForMenuItem(item.menuItemId)
                for (component in recipeComponents) {
                    val amountUsed = component.amountUsed * item.quantity
                    val ingredient = appDao.getIngredientById(component.ingredientId)
                    if (ingredient != null) {
                        val newStock = (ingredient.currentStock - amountUsed).coerceAtLeast(0.0)
                        appDao.updateIngredientStock(ingredient.id, newStock)
                        
                        // Check for low-stock triggers
                        if (newStock <= ingredient.minStock) {
                            appDao.insertNotification(
                                AppNotification(
                                    title = "Low Stock Alert: ${ingredient.name}",
                                    message = "Inventory of ${ingredient.name} has fallen to ${String.format(Locale.US, "%.3f", newStock)} ${ingredient.unit} (Min limit: ${ingredient.minStock} ${ingredient.unit}). Please reorder from supplier.",
                                    type = "LOW_STOCK",
                                    date = System.currentTimeMillis()
                                )
                            )
                        }
                    }
                }
            }
        }
    }

    // --- Ingredients Helper Methods ---
    suspend fun insertIngredient(ingredient: Ingredient): Long = appDao.insertIngredient(ingredient)
    suspend fun updateIngredient(ingredient: Ingredient) = appDao.updateIngredient(ingredient)
    suspend fun deleteIngredient(ingredient: Ingredient) = appDao.deleteIngredient(ingredient)
    suspend fun getIngredientById(id: Long): Ingredient? = appDao.getIngredientById(id)

    // --- Suppliers Helper Methods ---
    suspend fun insertSupplier(supplier: Supplier): Long = appDao.insertSupplier(supplier)
    suspend fun updateSupplier(supplier: Supplier) = appDao.updateSupplier(supplier)
    suspend fun deleteSupplier(supplier: Supplier) = appDao.deleteSupplier(supplier)

    // --- Menu Items Helper Methods ---
    suspend fun insertMenuItemWithRecipe(menuItem: MenuItem, recipeIngredients: List<RecipeIngredient>) {
        database.withTransaction {
            val menuItemId = appDao.insertMenuItem(menuItem)
            appDao.deleteRecipeIngredientsByMenuItem(menuItemId)
            for (ri in recipeIngredients) {
                appDao.insertRecipeIngredient(ri.copy(menuItemId = menuItemId))
            }
        }
    }
    suspend fun deleteMenuItem(menuItem: MenuItem) {
        database.withTransaction {
            appDao.deleteRecipeIngredientsByMenuItem(menuItem.id)
            appDao.deleteMenuItem(menuItem)
        }
    }
    suspend fun getRecipeIngredients(menuItemId: Long): List<RecipeIngredient> = 
        appDao.getRecipeIngredientsForMenuItem(menuItemId)

    // --- Sales Helper Methods ---
    suspend fun cancelSalesOrder(orderId: Long) {
        database.withTransaction {
            val order = appDao.getSalesOrderById(orderId)
            if (order != null && order.status != "CANCELLED") {
                // Update status to Cancelled
                appDao.updateSalesOrder(order.copy(status = "CANCELLED"))
                
                // Return stock of consumed ingredients
                val items = appDao.getSalesOrderItems(orderId)
                for (item in items) {
                    val recipeComponents = appDao.getRecipeIngredientsForMenuItem(item.menuItemId)
                    for (component in recipeComponents) {
                        val amountToRefund = component.amountUsed * item.quantity
                        val ingredient = appDao.getIngredientById(component.ingredientId)
                        if (ingredient != null) {
                            val restoredStock = ingredient.currentStock + amountToRefund
                            appDao.updateIngredientStock(ingredient.id, restoredStock)
                        }
                    }
                }
                
                // Raise notification
                appDao.insertNotification(
                    AppNotification(
                        title = "Order Cancelled: #${order.orderNumber}",
                        message = "Order #${order.orderNumber} was cancelled. Recalculated stock amounts have been returned to inventory.",
                        type = "SYSTEM",
                        date = System.currentTimeMillis()
                    )
                )
            }
        }
    }

    suspend fun refundSalesOrder(orderId: Long) {
        database.withTransaction {
            val order = appDao.getSalesOrderById(orderId)
            if (order != null && order.status != "REFUNDED") {
                appDao.updateSalesOrder(order.copy(status = "REFUNDED"))
                
                // Stock can be returned or logged as waste; usually returned in full refund
                val items = appDao.getSalesOrderItems(orderId)
                for (item in items) {
                    val recipeComponents = appDao.getRecipeIngredientsForMenuItem(item.menuItemId)
                    for (component in recipeComponents) {
                        val amountToRefund = component.amountUsed * item.quantity
                        val ingredient = appDao.getIngredientById(component.ingredientId)
                        if (ingredient != null) {
                            val restoredStock = ingredient.currentStock + amountToRefund
                            appDao.updateIngredientStock(ingredient.id, restoredStock)
                        }
                    }
                }
                
                appDao.insertNotification(
                    AppNotification(
                        title = "Order Refunded: #${order.orderNumber}",
                        message = "Order #${order.orderNumber} was marked as refunded. Consumed items are returned to inventory.",
                        type = "SYSTEM",
                        date = System.currentTimeMillis()
                    )
                )
            }
        }
    }

    suspend fun getSalesOrderItems(orderId: Long): List<SalesOrderItem> = appDao.getSalesOrderItems(orderId)

    // --- Expenses Helper Methods ---
    suspend fun insertExpense(expense: Expense): Long = appDao.insertExpense(expense)
    suspend fun deleteExpense(expense: Expense) = appDao.deleteExpense(expense)

    // --- Employees Helper Methods ---
    suspend fun insertEmployee(employee: Employee): Long = appDao.insertEmployee(employee)
    suspend fun deleteEmployee(employee: Employee) = appDao.deleteEmployee(employee)

    // --- Purchases Helper Methods ---
    suspend fun insertPurchase(purchase: Purchase): Long {
        return database.withTransaction {
            val id = appDao.insertPurchase(purchase)
            // If the purchase is PAID and relates to an ingredient, we can automatically add to stock
            if (purchase.status == "PAID") {
                val ingredients = appDao.getAllIngredients()
                val matchedIngredient = ingredients.find { it.name.equals(purchase.ingredientName, ignoreCase = true) }
                if (matchedIngredient != null) {
                    val newStock = matchedIngredient.currentStock + purchase.quantity
                    appDao.updateIngredientStock(matchedIngredient.id, newStock)
                }
            }
            id
        }
    }
    suspend fun updatePurchase(purchase: Purchase) = appDao.updatePurchase(purchase)

    // --- Notifications Helper Methods ---
    suspend fun markNotificationAsRead(id: Long) = appDao.markNotificationAsRead(id)
    suspend fun clearAllNotifications() = appDao.clearAllNotifications()

    // --- Initial Prepopulation Logic ---
    suspend fun prepopulateIfEmpty() {
        val existingIngredients = appDao.getAllIngredients()
        if (existingIngredients.isNotEmpty()) return

        // 1. Create Default Suppliers
        val supAlmarai = Supplier(name = "Almarai Co.", phone = "+966 11 470 0000", email = "info@almarai.com", address = "Riyadh, Saudi Arabia", productsSupplied = "Cheese, Dairy, Sauces")
        val supGrainSilos = Supplier(name = "SAGO Grain Silos", phone = "+966 11 464 3500", email = "orders@sago.gov.sa", address = "Jeddah Port, Saudi Arabia", productsSupplied = "Flour, Rice, Grains")
        val supTanmiah = Supplier(name = "Tanmiah Food", phone = "+966 11 477 5942", email = "sales@tanmiah.com", address = "Riyadh, Saudi Arabia", productsSupplied = "Chicken, Fresh Meats")
        val supNationalFood = Supplier(name = "National Foods Limited", phone = "+966 12 600 1122", email = "orders@natfoods.com.sa", address = "Dammam, Saudi Arabia", productsSupplied = "Sauces, Spices, Oil")

        val idAlmarai = appDao.insertSupplier(supAlmarai)
        val idGrainSilos = appDao.insertSupplier(supGrainSilos)
        val idTanmiah = appDao.insertSupplier(supTanmiah)
        val idNationalFood = appDao.insertSupplier(supNationalFood)

        // 2. Create Bulk Ingredients
        val ingFlour = Ingredient(name = "Flour", category = "Grains", unit = "kg", supplierId = idGrainSilos, purchasePrice = 4500.0, purchaseDate = System.currentTimeMillis() - 10 * 86400000L, quantityPurchased = 1500.0, expiryDate = System.currentTimeMillis() + 180 * 86400000L, currentStock = 1320.0, minStock = 100.0, maxStock = 2000.0)
        val ingChicken = Ingredient(name = "Chicken", category = "Meat", unit = "kg", supplierId = idTanmiah, purchasePrice = 7500.0, purchaseDate = System.currentTimeMillis() - 5 * 86400000L, quantityPurchased = 500.0, expiryDate = System.currentTimeMillis() + 15 * 86400000L, currentStock = 380.0, minStock = 50.0, maxStock = 1000.0)
        val ingRice = Ingredient(name = "Rice", category = "Grains", unit = "kg", supplierId = idGrainSilos, purchasePrice = 3500.0, purchaseDate = System.currentTimeMillis() - 12 * 86400000L, quantityPurchased = 700.0, expiryDate = System.currentTimeMillis() + 365 * 86400000L, currentStock = 650.0, minStock = 80.0, maxStock = 1000.0)
        val ingOil = Ingredient(name = "Oil", category = "Liquids", unit = "L", supplierId = idNationalFood, purchasePrice = 1250.0, purchaseDate = System.currentTimeMillis() - 8 * 86400000L, quantityPurchased = 250.0, expiryDate = System.currentTimeMillis() + 270 * 86400000L, currentStock = 190.0, minStock = 30.0, maxStock = 500.0)
        val ingSalt = Ingredient(name = "Salt", category = "Spices", unit = "kg", supplierId = idNationalFood, purchasePrice = 100.0, purchaseDate = System.currentTimeMillis() - 20 * 86400000L, quantityPurchased = 50.0, expiryDate = null, currentStock = 45.0, minStock = 5.0, maxStock = 100.0)
        val ingWater = Ingredient(name = "Water", category = "Liquids", unit = "L", supplierId = null, purchasePrice = 200.0, purchaseDate = System.currentTimeMillis() - 30 * 86400000L, quantityPurchased = 5000.0, expiryDate = null, currentStock = 4200.0, minStock = 200.0, maxStock = 10000.0)
        val ingBread = Ingredient(name = "Bread", category = "Bakery", unit = "pieces", supplierId = idAlmarai, purchasePrice = 500.0, purchaseDate = System.currentTimeMillis() - 2 * 86400000L, quantityPurchased = 1000.0, expiryDate = System.currentTimeMillis() + 4 * 86400000L, currentStock = 850.0, minStock = 100.0, maxStock = 1500.0)
        val ingSauce = Ingredient(name = "Sauce", category = "Liquids", unit = "L", supplierId = idNationalFood, purchasePrice = 800.0, purchaseDate = System.currentTimeMillis() - 15 * 86400000L, quantityPurchased = 100.0, expiryDate = System.currentTimeMillis() + 90 * 86400000L, currentStock = 72.0, minStock = 15.0, maxStock = 200.0)
        val ingCheese = Ingredient(name = "Cheese", category = "Dairy", unit = "slice", supplierId = idAlmarai, purchasePrice = 1500.0, purchaseDate = System.currentTimeMillis() - 6 * 86400000L, quantityPurchased = 5000.0, expiryDate = System.currentTimeMillis() + 60 * 86400000L, currentStock = 3900.0, minStock = 500.0, maxStock = 10000.0)

        val idFlour = appDao.insertIngredient(ingFlour)
        val idChicken = appDao.insertIngredient(ingChicken)
        val idRice = appDao.insertIngredient(ingRice)
        val idOil = appDao.insertIngredient(ingOil)
        val idSalt = appDao.insertIngredient(ingSalt)
        val idWater = appDao.insertIngredient(ingWater)
        val idBread = appDao.insertIngredient(ingBread)
        val idSauce = appDao.insertIngredient(ingSauce)
        val idCheese = appDao.insertIngredient(ingCheese)

        // 3. Create Menu Items
        val menuRoti = MenuItem(name = "Roti", category = "Bakery", sellingPrice = 2.00)
        val menuBurger = MenuItem(name = "Chicken Burger", category = "Main", sellingPrice = 18.00)
        val menuPizza = MenuItem(name = "Pizza", category = "Main", sellingPrice = 32.00)
        val menuKabsa = MenuItem(name = "Chicken Kabsa", category = "Main", sellingPrice = 24.00)

        val idRoti = appDao.insertMenuItem(menuRoti)
        val idBurger = appDao.insertMenuItem(menuBurger)
        val idPizza = appDao.insertMenuItem(menuPizza)
        val idKabsa = appDao.insertMenuItem(menuKabsa)

        // 4. Create Recipes for Menu Items
        // Roti: Flour = 0.10 kg, Salt = 0.002 kg, Water = 0.06 L
        appDao.insertRecipeIngredient(RecipeIngredient(menuItemId = idRoti, ingredientId = idFlour, amountUsed = 0.10))
        appDao.insertRecipeIngredient(RecipeIngredient(menuItemId = idRoti, ingredientId = idSalt, amountUsed = 0.002))
        appDao.insertRecipeIngredient(RecipeIngredient(menuItemId = idRoti, ingredientId = idWater, amountUsed = 0.06))

        // Chicken Burger: Chicken = 0.18 kg, Bread = 1 piece, Sauce = 0.02 L, Cheese = 1 slice
        appDao.insertRecipeIngredient(RecipeIngredient(menuItemId = idBurger, ingredientId = idChicken, amountUsed = 0.18))
        appDao.insertRecipeIngredient(RecipeIngredient(menuItemId = idBurger, ingredientId = idBread, amountUsed = 1.0))
        appDao.insertRecipeIngredient(RecipeIngredient(menuItemId = idBurger, ingredientId = idSauce, amountUsed = 0.02))
        appDao.insertRecipeIngredient(RecipeIngredient(menuItemId = idBurger, ingredientId = idCheese, amountUsed = 1.0))

        // Pizza: Flour = 0.28 kg, Cheese = 15 slices (or 0.15 kg, let's treat cheese as slice), Sauce = 0.08 L, Chicken = 0.12 kg
        appDao.insertRecipeIngredient(RecipeIngredient(menuItemId = idPizza, ingredientId = idFlour, amountUsed = 0.28))
        appDao.insertRecipeIngredient(RecipeIngredient(menuItemId = idPizza, ingredientId = idCheese, amountUsed = 15.0))
        appDao.insertRecipeIngredient(RecipeIngredient(menuItemId = idPizza, ingredientId = idSauce, amountUsed = 0.08))
        appDao.insertRecipeIngredient(RecipeIngredient(menuItemId = idPizza, ingredientId = idChicken, amountUsed = 0.12))

        // Chicken Kabsa: Chicken = 0.25 kg, Rice = 0.20 kg, Oil = 0.03 L, Water = 0.40 L
        appDao.insertRecipeIngredient(RecipeIngredient(menuItemId = idKabsa, ingredientId = idChicken, amountUsed = 0.25))
        appDao.insertRecipeIngredient(RecipeIngredient(menuItemId = idKabsa, ingredientId = idRice, amountUsed = 0.20))
        appDao.insertRecipeIngredient(RecipeIngredient(menuItemId = idKabsa, ingredientId = idOil, amountUsed = 0.03))
        appDao.insertRecipeIngredient(RecipeIngredient(menuItemId = idKabsa, ingredientId = idWater, amountUsed = 0.40))

        // 5. Create Staff/Employees
        appDao.insertEmployee(Employee(name = "Tareq Al-Saeed", role = "Admin", salary = 12000.0, permissions = "ALL", attendance = 98.5, performance = 4.8))
        appDao.insertEmployee(Employee(name = "Faisal Ghamdi", role = "Manager", salary = 8500.0, permissions = "INVENTORY_WRITE,SALES_READ", attendance = 96.0, performance = 4.5))
        appDao.insertEmployee(Employee(name = "Sarah Jameel", role = "Cashier", salary = 4500.0, permissions = "SALES_WRITE", attendance = 99.1, performance = 4.9))
        appDao.insertEmployee(Employee(name = "Ramesh Kumar", role = "Kitchen Staff", salary = 4000.0, permissions = "INVENTORY_READ", attendance = 95.0, performance = 4.2))

        // 6. Create Historic Expenses (to populate charts elegantly)
        val today = System.currentTimeMillis()
        appDao.insertExpense(Expense(category = "Rent", amount = 8000.0, date = today - 15 * 86400000L, description = "Monthly store rent"))
        appDao.insertExpense(Expense(category = "Salaries", amount = 29000.0, date = today - 14 * 86400000L, description = "Staff June payroll"))
        appDao.insertExpense(Expense(category = "Utilities", amount = 2450.0, date = today - 5 * 86400000L, description = "Electric & Water bill"))
        appDao.insertExpense(Expense(category = "Marketing", amount = 1500.0, date = today - 3 * 86400000L, description = "Instagram ads campaign"))
        appDao.insertExpense(Expense(category = "Packaging", amount = 1200.0, date = today - 1 * 86400000L, description = "Custom boxes & cups"))

        // 7. Create Historic Purchases
        appDao.insertPurchase(Purchase(supplierId = idAlmarai, date = today - 10 * 86400000L, ingredientName = "Cheese", quantity = 5000.0, totalCost = 1500.0, status = "PAID"))
        appDao.insertPurchase(Purchase(supplierId = idTanmiah, date = today - 5 * 86400000L, ingredientName = "Chicken", quantity = 500.0, totalCost = 7500.0, status = "PAID"))
        appDao.insertPurchase(Purchase(supplierId = idGrainSilos, date = today - 12 * 86400000L, ingredientName = "Flour", quantity = 1500.0, totalCost = 4500.0, status = "PAID"))
        appDao.insertPurchase(Purchase(supplierId = idNationalFood, date = today - 2 * 86400000L, ingredientName = "Sauce", quantity = 50.0, totalCost = 400.0, status = "PENDING"))

        // 8. Create Historic Sales Orders & Items
        // Order 1 (10 days ago)
        val o1 = SalesOrder(orderNumber = "TX-1001", date = today - 10 * 86400000L, totalAmount = 180.0, type = "Dine-in", status = "COMPLETED")
        val o1Id = appDao.insertSalesOrder(o1)
        appDao.insertSalesOrderItem(SalesOrderItem(salesOrderId = o1Id, menuItemId = idBurger, quantity = 10, unitPrice = 18.00))

        // Order 2 (7 days ago)
        val o2 = SalesOrder(orderNumber = "TX-1002", date = today - 7 * 86400000L, totalAmount = 640.0, type = "Takeaway", status = "COMPLETED")
        val o2Id = appDao.insertSalesOrder(o2)
        appDao.insertSalesOrderItem(SalesOrderItem(salesOrderId = o2Id, menuItemId = idPizza, quantity = 20, unitPrice = 32.00))

        // Order 3 (Yesterday)
        val o3 = SalesOrder(orderNumber = "TX-1003", date = today - 86400000L, totalAmount = 480.0, type = "Delivery", status = "COMPLETED")
        val o3Id = appDao.insertSalesOrder(o3)
        appDao.insertSalesOrderItem(SalesOrderItem(salesOrderId = o3Id, menuItemId = idKabsa, quantity = 20, unitPrice = 24.00))

        // Order 4 (Today - Rotis and Burgers)
        val o4 = SalesOrder(orderNumber = "TX-1004", date = today, totalAmount = 2400.0 + 360.0, type = "Takeaway", status = "COMPLETED")
        val o4Id = appDao.insertSalesOrder(o4)
        // 1200 Rotis sold (exactly matches user example: 1200 Rotis sold = Flour 120kg, Salt 2.4kg, Water 72L consumed)
        appDao.insertSalesOrderItem(SalesOrderItem(salesOrderId = o4Id, menuItemId = idRoti, quantity = 1200, unitPrice = 2.00))
        appDao.insertSalesOrderItem(SalesOrderItem(salesOrderId = o4Id, menuItemId = idBurger, quantity = 20, unitPrice = 18.00))

        // 9. Notifications (Simulated)
        appDao.insertNotification(
            AppNotification(
                title = "Welcome to ChefSuite ERP",
                message = "System initiated successfully. Initial database configured with demo menus, ingredients, and recipes.",
                type = "SYSTEM",
                date = today
            )
        )
    }
}
