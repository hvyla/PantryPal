package com.example.pantrypall.data

/** Business rules from the SRS (R.9, R.10, R.11). Pure functions so they are easy to unit test. */
enum class ItemStatus { EXPIRED, EXPIRING_SOON, OUT_OF_STOCK, RUNNING_LOW }

enum class StatusFilter(val label: String) {
    ALL("All items"),
    EXPIRING_SOON("Expiring soon"),
    EXPIRED("Expired"),
    LOW("Running low / out")
}

data class DashboardStats(val total: Int, val expired: Int, val expiringSoon: Int, val low: Int)

object ItemRules {
    const val SOON_DAYS = 7L

    /** Expired: expiration date is before today. */
    fun isExpired(item: PantryItem, today: Long): Boolean =
        item.expiresOn != null && item.expiresOn < today

    /** Expiring soon: today through seven calendar days ahead. */
    fun isExpiringSoon(item: PantryItem, today: Long): Boolean =
        item.expiresOn != null && item.expiresOn >= today && item.expiresOn <= today + SOON_DAYS

    fun isOutOfStock(item: PantryItem): Boolean = item.quantity <= 0.0

    /** Running low: quantity is below the minimum (and not already completely out). */
    fun isRunningLow(item: PantryItem): Boolean = item.quantity > 0.0 && item.quantity < item.minQuantity

    fun statuses(item: PantryItem, today: Long): List<ItemStatus> = buildList {
        if (isExpired(item, today)) add(ItemStatus.EXPIRED)
        if (isExpiringSoon(item, today)) add(ItemStatus.EXPIRING_SOON)
        if (isOutOfStock(item)) add(ItemStatus.OUT_OF_STOCK)
        if (isRunningLow(item)) add(ItemStatus.RUNNING_LOW)
    }

    fun isLowOrOut(item: PantryItem) = isOutOfStock(item) || isRunningLow(item)

    fun needsRestock(item: PantryItem, today: Long) =
        isExpired(item, today) || isLowOrOut(item)

    fun matches(item: PantryItem, filter: StatusFilter, today: Long): Boolean = when (filter) {
        StatusFilter.ALL -> true
        StatusFilter.EXPIRING_SOON -> isExpiringSoon(item, today)
        StatusFilter.EXPIRED -> isExpired(item, today)
        StatusFilter.LOW -> isLowOrOut(item)
    }

    fun stats(items: List<PantryItem>, today: Long) = DashboardStats(
        total = items.size,
        expired = items.count { isExpired(it, today) },
        expiringSoon = items.count { isExpiringSoon(it, today) },
        low = items.count { isLowOrOut(it) }
    )
}
