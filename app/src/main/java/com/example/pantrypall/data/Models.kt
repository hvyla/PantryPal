package com.example.pantrypall.data

data class User(
    val id: Long,
    val username: String,
    val email: String,
    val createdAt: Long
)

data class PantryItem(
    val id: Long = 0,
    val userId: Long = 0,
    val name: String,
    val quantity: Double,
    val unit: String,
    val category: String,
    val location: String,
    /** Expiration as epoch day, or null if the food does not expire / is unknown. */
    val expiresOn: Long?,
    val minQuantity: Double,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = createdAt
)

/** A shopping-list entry the user typed in themselves (suggestions are derived, not stored). */
data class ManualEntry(
    val id: Long,
    val name: String,
    val createdAt: Long
)

object Options {
    val LOCATIONS = listOf("Pantry", "Refrigerator", "Freezer", "Other")
    val CATEGORIES = listOf(
        "Produce", "Dairy & Eggs", "Meat & Seafood", "Grains & Bread", "Canned & Jarred",
        "Snacks", "Beverages", "Frozen", "Condiments & Spices", "Baking", "Other"
    )
    val UNITS = listOf("pcs", "g", "kg", "oz", "lb", "ml", "L", "cups", "cans", "bottles", "boxes", "packs")
}
