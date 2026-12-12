package com.example.pantrypall.data
// class to hold all data values
data class User
    (
    val id: Long,
    val username: String,
    val email: String,
    val createdAt: Long
    )

data class PantryItem // food item in the pantry matches row in the items database table
    (
    val id: Long = 0,
    val userId: Long = 0,
    val name: String,
    val quantity: Double,
    val unit: String,
    val category: String,
    val location: String,
    val expiresOn: Long?,
    val minQuantity: Double,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = createdAt
    )


data class ManualEntry
    (
    val id: Long,
    val name: String,
    val createdAt: Long
    )

object Options // fixed choice
{
    val LOCATIONS = listOf("Pantry", "Refrigerator", "Freezer", "Other")
    val CATEGORIES = listOf(
        "Produce", "Dairy & Eggs", "Meat & Seafood", "Grains & Bread", "Canned & Jarred",
        "Snacks", "Beverages", "Frozen", "Condiments & Spices", "Baking", "Other"
    )
    val UNITS = listOf("pcs", "g", "kg", "oz", "lb", "ml", "L", "cups", "cans", "bottles", "boxes", "packs")
}
