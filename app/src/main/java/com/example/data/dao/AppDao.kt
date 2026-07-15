package com.example.data.dao

import androidx.room.*
import com.example.data.entity.*
import kotlinx.coroutines.flow.Flow

@Dao
interface AppDao {

    // --- Ingredients ---
    @Query("SELECT * FROM ingredients ORDER BY name ASC")
    fun getAllIngredientsFlow(): Flow<List<Ingredient>>

    @Query("SELECT * FROM ingredients")
    suspend fun getAllIngredients(): List<Ingredient>

    @Query("SELECT * FROM ingredients WHERE id = :id")
    suspend fun getIngredientById(id: Long): Ingredient?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertIngredient(ingredient: Ingredient): Long

    @Update
    suspend fun updateIngredient(ingredient: Ingredient)

    @Delete
    suspend fun deleteIngredient(ingredient: Ingredient)

    @Query("UPDATE ingredients SET currentStock = :newStock WHERE id = :id")
    suspend fun updateIngredientStock(id: Long, newStock: Double)


    // --- Suppliers ---
    @Query("SELECT * FROM suppliers ORDER BY name ASC")
    fun getAllSuppliersFlow(): Flow<List<Supplier>>

    @Query("SELECT * FROM suppliers")
    suspend fun getAllSuppliers(): List<Supplier>

    @Query("SELECT * FROM suppliers WHERE id = :id")
    suspend fun getSupplierById(id: Long): Supplier?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSupplier(supplier: Supplier): Long

    @Update
    suspend fun updateSupplier(supplier: Supplier)

    @Delete
    suspend fun deleteSupplier(supplier: Supplier)


    // --- Menu Items ---
    @Query("SELECT * FROM menu_items ORDER BY name ASC")
    fun getAllMenuItemsFlow(): Flow<List<MenuItem>>

    @Query("SELECT * FROM menu_items")
    suspend fun getAllMenuItems(): List<MenuItem>

    @Query("SELECT * FROM menu_items WHERE id = :id")
    suspend fun getMenuItemById(id: Long): MenuItem?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMenuItem(menuItem: MenuItem): Long

    @Update
    suspend fun updateMenuItem(menuItem: MenuItem)

    @Delete
    suspend fun deleteMenuItem(menuItem: MenuItem)


    // --- Recipe Ingredients ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecipeIngredient(recipeIngredient: RecipeIngredient)

    @Query("SELECT * FROM recipe_ingredients WHERE menuItemId = :menuItemId")
    suspend fun getRecipeIngredientsForMenuItem(menuItemId: Long): List<RecipeIngredient>

    @Query("DELETE FROM recipe_ingredients WHERE menuItemId = :menuItemId")
    suspend fun deleteRecipeIngredientsByMenuItem(menuItemId: Long)

    @Query("SELECT * FROM recipe_ingredients")
    suspend fun getAllRecipeIngredients(): List<RecipeIngredient>

    @Query("SELECT * FROM recipe_ingredients")
    fun getAllRecipeIngredientsFlow(): Flow<List<RecipeIngredient>>


    // --- Sales Orders ---
    @Query("SELECT * FROM sales_orders ORDER BY date DESC")
    fun getAllSalesOrdersFlow(): Flow<List<SalesOrder>>

    @Query("SELECT * FROM sales_orders")
    suspend fun getAllSalesOrders(): List<SalesOrder>

    @Query("SELECT * FROM sales_orders WHERE id = :id")
    suspend fun getSalesOrderById(id: Long): SalesOrder?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSalesOrder(salesOrder: SalesOrder): Long

    @Update
    suspend fun updateSalesOrder(salesOrder: SalesOrder)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSalesOrderItem(salesOrderItem: SalesOrderItem): Long

    @Query("SELECT * FROM sales_order_items WHERE salesOrderId = :salesOrderId")
    suspend fun getSalesOrderItems(salesOrderId: Long): List<SalesOrderItem>

    @Query("SELECT * FROM sales_order_items")
    suspend fun getAllSalesOrderItems(): List<SalesOrderItem>


    // --- Expenses ---
    @Query("SELECT * FROM expenses ORDER BY date DESC")
    fun getAllExpensesFlow(): Flow<List<Expense>>

    @Query("SELECT * FROM expenses")
    suspend fun getAllExpenses(): List<Expense>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExpense(expense: Expense): Long

    @Delete
    suspend fun deleteExpense(expense: Expense)


    // --- Employees ---
    @Query("SELECT * FROM employees ORDER BY name ASC")
    fun getAllEmployeesFlow(): Flow<List<Employee>>

    @Query("SELECT * FROM employees")
    suspend fun getAllEmployees(): List<Employee>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEmployee(employee: Employee): Long

    @Delete
    suspend fun deleteEmployee(employee: Employee)


    // --- Purchases ---
    @Query("SELECT * FROM purchases ORDER BY date DESC")
    fun getAllPurchasesFlow(): Flow<List<Purchase>>

    @Query("SELECT * FROM purchases")
    suspend fun getAllPurchases(): List<Purchase>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPurchase(purchase: Purchase): Long

    @Update
    suspend fun updatePurchase(purchase: Purchase)


    // --- Notifications ---
    @Query("SELECT * FROM notifications ORDER BY date DESC")
    fun getAllNotificationsFlow(): Flow<List<AppNotification>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNotification(notification: AppNotification): Long

    @Query("UPDATE notifications SET isRead = 1 WHERE id = :id")
    suspend fun markNotificationAsRead(id: Long)

    @Query("DELETE FROM notifications")
    suspend fun clearAllNotifications()
}
