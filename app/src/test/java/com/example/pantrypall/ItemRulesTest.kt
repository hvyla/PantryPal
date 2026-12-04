package com.example.pantrypall

import com.example.pantrypall.data.DashboardStats
import com.example.pantrypall.data.ItemRules
import com.example.pantrypall.data.PantryItem
import com.example.pantrypall.data.PasswordHasher
import com.example.pantrypall.data.StatusFilter
import com.example.pantrypall.util.DateUtils
import com.example.pantrypall.util.Format
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ItemRulesTest {
    private val today = DateUtils.epochDay(2026, 11, 25)

    private fun item(qty: Double = 2.0, min: Double = 1.0, exp: Long? = null) = PantryItem(
        name = "Test", quantity = qty, unit = "pcs", category = "Other",
        location = "Pantry", expiresOn = exp, minQuantity = min
    )

    @Test fun expired_whenBeforeToday() {
        assertTrue(ItemRules.isExpired(item(exp = today - 1), today))
        assertFalse(ItemRules.isExpired(item(exp = today), today))
        assertFalse(ItemRules.isExpired(item(exp = null), today))
    }

    @Test fun expiringSoon_todayThroughSevenDays() {
        assertTrue(ItemRules.isExpiringSoon(item(exp = today), today))
        assertTrue(ItemRules.isExpiringSoon(item(exp = today + 7), today))
        assertFalse(ItemRules.isExpiringSoon(item(exp = today + 8), today))
        assertFalse(ItemRules.isExpiringSoon(item(exp = today - 1), today))
    }

    @Test fun runningLow_whenBelowMinimum() {
        assertTrue(ItemRules.isRunningLow(item(qty = 1.0, min = 2.0)))
        assertFalse(ItemRules.isRunningLow(item(qty = 2.0, min = 1.0)))
        assertFalse(ItemRules.isRunningLow(item(qty = 1.0, min = 1.0)))
    }

    @Test fun outOfStock_whenZero() {
        assertTrue(ItemRules.isOutOfStock(item(qty = 0.0, min = 0.0)))
        assertFalse(ItemRules.isRunningLow(item(qty = 0.0, min = 3.0))) // reported as out of stock instead
        assertTrue(ItemRules.isLowOrOut(item(qty = 0.0, min = 3.0)))
    }

    @Test fun shoppingList_includesExpiredOutAndLow() {
        assertTrue(ItemRules.needsRestock(item(exp = today - 3), today))
        assertTrue(ItemRules.needsRestock(item(qty = 0.0), today))
        assertTrue(ItemRules.needsRestock(item(qty = 1.0, min = 2.0), today))
        assertFalse(ItemRules.needsRestock(item(qty = 5.0, min = 1.0, exp = today + 30), today))
    }

    @Test fun stats_countEachCategory() {
        val items = listOf(
            item(exp = today - 1),                 // expired
            item(exp = today + 2),                 // soon
            item(qty = 0.0),                       // out
            item(qty = 1.0, min = 2.0),            // low
            item(qty = 9.0, exp = today + 100)     // fine
        )
        assertEquals(DashboardStats(5, 1, 1, 2), ItemRules.stats(items, today))
        assertEquals(1, items.count { ItemRules.matches(it, StatusFilter.EXPIRED, today) })
        assertEquals(5, items.count { ItemRules.matches(it, StatusFilter.ALL, today) })
    }

    @Test fun dates_roundTripAndRejectInvalid() {
        val d = DateUtils.parseIso("2026-02-28")!!
        assertEquals("2026-02-28", DateUtils.toIso(d))
        assertEquals(d + 1, DateUtils.parseIso("2026-03-01"))
        assertNull(DateUtils.parseIso("2026-02-30"))
        assertNull(DateUtils.parseIso("not a date"))
        assertNull(DateUtils.parseIso(""))
    }

    @Test fun numbers_parseCommaAndReject() {
        assertEquals(2.5, Format.parseNumber("2,5")!!, 0.0001)
        assertNull(Format.parseNumber("abc"))
        assertEquals("2", Format.qty(2.0))
        assertEquals("1.5", Format.qty(1.5))
    }

    @Test fun passwords_areHashedAndVerified() {
        val salt = PasswordHasher.newSalt()
        val hash = PasswordHasher.hash("secret1", salt)
        assertNotEquals("secret1", hash)
        assertTrue(PasswordHasher.verify("secret1", salt, hash))
        assertFalse(PasswordHasher.verify("wrong", salt, hash))
    }
}
