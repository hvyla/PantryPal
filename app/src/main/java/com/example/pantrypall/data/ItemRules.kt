package com.example.pantrypall.data


enum class ItemStatus { EXPIRED, EXPIRING_SOON, OUT_OF_STOCK, RUNNING_LOW }

enum class StatusFilter(val label: String) //  fixed list of choices
{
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


    // Returns every warning that applies to one item.
    fun statuses(item: PantryItem, today: Long): List<ItemStatus> = buildList {
        if (isExpired(item, today)) add(ItemStatus.EXPIRED)
        if (isExpiringSoon(item, today)) add(ItemStatus.EXPIRING_SOON)
        if (isOutOfStock(item)) add(ItemStatus.OUT_OF_STOCK)
        if (isRunningLow(item)) add(ItemStatus.RUNNING_LOW)
    }

 // "Low" on the Dashboard and the filter = running low OR completely out
    fun isLowOrOut(item: PantryItem) = isOutOfStock(item) || isRunningLow(item)

    fun needsRestock(item: PantryItem, today: Long) = // Decides what goes on the Shopping List automatically
        isExpired(item, today) || isLowOrOut(item)


    // Used by the Pantry page filter
    fun matches(item: PantryItem, filter: StatusFilter, today: Long): Boolean = when (filter)
    {
        StatusFilter.ALL -> true
        StatusFilter.EXPIRING_SOON -> isExpiringSoon(item, today)
        StatusFilter.EXPIRED -> isExpired(item, today)
        StatusFilter.LOW -> isLowOrOut(item)
    }


    // Counts everything for the 4 Dashboard cards
    fun stats(items: List<PantryItem>, today: Long) = DashboardStats(
        total = items.size,
        expired = items.count { isExpired(it, today) },
        expiringSoon = items.count { isExpiringSoon(it, today) },
        low = items.count { isLowOrOut(it) }
    )
}
