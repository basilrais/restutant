package com.example.data.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey

@Entity(tableName = "suppliers")
data class Supplier(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val phone: String,
    val email: String,
    val address: String,
    val productsSupplied: String,
    val outstandingBalance: Double = 0.0
)

@Entity(
    tableName = "ingredients",
    foreignKeys = [
        ForeignKey(
            entity = Supplier::class,
            parentColumns = ["id"],
            childColumns = ["supplierId"],
            onDelete = ForeignKey.SET_NULL
        )
    ]
)
data class Ingredient(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val category: String, // e.g. Meat, Grains, Dairy, Liquids, etc.
    val unit: String, // kg, g, L, ml, pieces
    val supplierId: Long?,
    val purchasePrice: Double, // Price paid in the purchase order
    val purchaseDate: Long, // Date of purchase
    val quantityPurchased: Double, // Bulk quantity purchased
    val expiryDate: Long?, // Expiry timestamp
    val currentStock: Double, // Current level in unit
    val minStock: Double, // Warning threshold
    val maxStock: Double // Max threshold
) {
    val lastPricePerUnit: Double
        get() = if (quantityPurchased > 0.0) purchasePrice / quantityPurchased else purchasePrice
}

@Entity(tableName = "menu_items")
data class MenuItem(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val category: String, // Appetizers, Main, Drinks, Desserts, Sides
    val sellingPrice: Double,
    val isAvailable: Boolean = true
)

@Entity(
    tableName = "recipe_ingredients",
    primaryKeys = ["menuItemId", "ingredientId"],
    foreignKeys = [
        ForeignKey(
            entity = MenuItem::class,
            parentColumns = ["id"],
            childColumns = ["menuItemId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = Ingredient::class,
            parentColumns = ["id"],
            childColumns = ["ingredientId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class RecipeIngredient(
    val menuItemId: Long,
    val ingredientId: Long,
    val amountUsed: Double // Amount in ingredient's base unit (e.g. 0.10 for 100g)
)

@Entity(tableName = "sales_orders")
data class SalesOrder(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val orderNumber: String,
    val date: Long,
    val totalAmount: Double,
    val type: String, // Dine-in, Takeaway, Delivery
    val status: String // COMPLETED, CANCELLED, REFUNDED
)

@Entity(
    tableName = "sales_order_items",
    foreignKeys = [
        ForeignKey(
            entity = SalesOrder::class,
            parentColumns = ["id"],
            childColumns = ["salesOrderId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = MenuItem::class,
            parentColumns = ["id"],
            childColumns = ["menuItemId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class SalesOrderItem(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val salesOrderId: Long,
    val menuItemId: Long,
    val quantity: Int,
    val unitPrice: Double
)

@Entity(tableName = "expenses")
data class Expense(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val category: String, // Salaries, Rent, Utilities, Fuel, Packaging, Maintenance, Equipment, Marketing, Miscellaneous
    val amount: Double,
    val date: Long,
    val description: String
)

@Entity(tableName = "employees")
data class Employee(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val role: String, // Admin, Owner, Manager, Cashier, Kitchen Staff
    val salary: Double,
    val permissions: String, // Comma-separated list of actions permitted
    val attendance: Double = 100.0, // Attendance percentage
    val performance: Double = 5.0 // Rating 1-5
)

@Entity(
    tableName = "purchases",
    foreignKeys = [
        ForeignKey(
            entity = Supplier::class,
            parentColumns = ["id"],
            childColumns = ["supplierId"],
            onDelete = ForeignKey.SET_NULL
        )
    ]
)
data class Purchase(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val supplierId: Long?,
    val date: Long,
    val ingredientName: String,
    val quantity: Double,
    val totalCost: Double,
    val status: String // PAID, PENDING
)

@Entity(tableName = "notifications")
data class AppNotification(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val message: String,
    val type: String, // LOW_STOCK, EXPIRING, HIGH_EXPENSE, SYSTEM
    val date: Long,
    val isRead: Boolean = false
)
