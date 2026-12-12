package com.example.pantrypall.data

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteConstraintException
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import com.example.pantrypall.util.DateUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Result of a sign-in / register / profile call: either a user or a readable error message. */
// Success = user is filled in. Failure = error has a message to show on screen.
class AuthResult(val user: User? = null, val error: String? = null)

/**
 * Single access point for all data, UI code never touches SQL.
 * Every item list is scoped to the signed in user.
 */
class PantryRepository(context: Context) { // Every ViewModel goes through this class to read or save anything
    private val db = PantryDatabase(context.applicationContext)
    private val session = SessionManager(context.applicationContext)

    // Pattern used 3 times below: a private MutableLiveData (only this class can change it)
    // and a public LiveData (screens can only watch it, not change it)
    // When the private one changes, every screen watching the public one updates
    private val _currentUser = MutableLiveData<User?>(null)
    val currentUser: LiveData<User?> = _currentUser
    private val _items = MutableLiveData<List<PantryItem>>(emptyList())
    val items: LiveData<List<PantryItem>> = _items
    private val _manual = MutableLiveData<List<ManualEntry>>(emptyList())
    val manualEntries: LiveData<List<ManualEntry>> = _manual
    private val userId: Long get() = _currentUser.value?.id ?: -1L

    // ---------------------- accounts

    //  re opens the previous session if the account still exists
    suspend fun restoreSession(): Boolean = withContext(Dispatchers.IO) {
        if (_currentUser.value != null) return@withContext true
        val id = session.userId
        if (id < 0) return@withContext false
        val user = findUserById(id)
        if (user == null) {
            session.clear()
            false
        } else {
            _currentUser.postValue(user)
            loadAll(user.id)
            true
        }
    }

    suspend fun register(username: String, email: String, password: String): AuthResult =
        withContext(Dispatchers.IO) {
            val name = username.trim()
            val mail = email.trim() // // Check the input first. Each check returns an error message, or null if it's OK.
            validateUsername(name)?.let { return@withContext AuthResult(error = it) }
            validateEmail(mail)?.let { return@withContext AuthResult(error = it) }
            if (password.length < 6) return@withContext AuthResult(error = "Password must be at least 6 characters.")
            try {
                val salt = PasswordHasher.newSalt() //// Make a random salt, then save only the salt / hash, never the real password
                val cv = ContentValues().apply {
                    put("username", name)
                    put("email", mail)
                    put("salt", salt)
                    put("password_hash", PasswordHasher.hash(password, salt))
                    put("created_at", System.currentTimeMillis())
                }
                val id = db.writableDatabase.insertOrThrow("users", null, cv)
                val user = findUserById(id)!!
                startSession(user)
                AuthResult(user = user)
            } catch (e: SQLiteConstraintException) {
                AuthResult(error = "That username is already taken.")
            } catch (e: Exception) {
                AuthResult(error = "Could not create the account. Please try again.")
            }
        }

    suspend fun login(username: String, password: String): AuthResult = withContext(Dispatchers.IO) {
        try {
            db.readableDatabase.rawQuery(
                "SELECT id, salt, password_hash FROM users WHERE username = ? COLLATE NOCASE",
                arrayOf(username.trim())
            ).use { c ->
                if (c.moveToFirst()) {
                    val ok = PasswordHasher.verify(password, c.getString(1), c.getString(2))
                    if (ok) {
                        val user = findUserById(c.getLong(0))!!
                        startSession(user)
                        return@withContext AuthResult(user = user)
                    }
                }
            }
            AuthResult(error = "Invalid username or password.")
        } catch (e: Exception) {
            AuthResult(error = "Could not read the account data. Please try again.")
        }
    }

    fun logout() {
        session.clear()
        _currentUser.postValue(null)
        _items.postValue(emptyList())
        _manual.postValue(emptyList())
    }

    // Saves a new username/email for the logged-in user, after checking them
    suspend fun updateProfile(username: String, email: String): AuthResult = withContext(Dispatchers.IO) {
        val name = username.trim()
        val mail = email.trim()
        validateUsername(name)?.let { return@withContext AuthResult(error = it) }
        validateEmail(mail)?.let { return@withContext AuthResult(error = it) }
        try {
            val cv = ContentValues().apply { put("username", name); put("email", mail) }
            db.writableDatabase.update("users", cv, "id = ?", arrayOf(userId.toString()))
            val user = findUserById(userId)!!
            _currentUser.postValue(user)
            AuthResult(user = user)
        } catch (e: SQLiteConstraintException) {
            AuthResult(error = "That username is already taken.")
        } catch (e: Exception) {
            AuthResult(error = "Could not save your profile. Please try again.")
        }
    }

    private fun startSession(user: User) // remember id so app can skip login, load what they had
    {
        session.userId = user.id
        _currentUser.postValue(user)
        loadAll(user.id)
    }

    private fun findUserById(id: Long): User? =
        db.readableDatabase.rawQuery(
            "SELECT id, username, email, created_at FROM users WHERE id = ?", arrayOf(id.toString())
        ).use { c -> if (c.moveToFirst()) User(c.getLong(0), c.getString(1), c.getString(2), c.getLong(3)) else null }

    private fun validateUsername(name: String): String? = when  // username rule!!
    {
        name.isEmpty() -> "Enter a username."
        name.length < 3 || name.length > 30 -> "Username must be 3 to 30 characters."
        !name.all { it.isLetterOrDigit() || it == '_' || it == '.' || it == '-' } ->
            "Username can only use letters, numbers, . _ and -"
        else -> null
    }

    private fun validateEmail(mail: String): String? = when // Uses Android's built-in email pattern to check the format
    {
        mail.isEmpty() -> "Enter an email address."
        !android.util.Patterns.EMAIL_ADDRESS.matcher(mail).matches() -> "Enter a valid email address."
        else -> null
    }

    // -------------------------------- items

    // Returns null on success or a readable error message
    suspend fun saveItem(item: PantryItem): String? = withContext(Dispatchers.IO) {
        if (userId < 0) return@withContext "You are signed out. Please sign in again."
        if (item.name.isBlank()) return@withContext "Item name is required."
        if (item.quantity < 0 || item.minQuantity < 0) return@withContext "Quantities cannot be negative."
        try {
            val w = db.writableDatabase
            w.beginTransaction()
            try {
                val now = System.currentTimeMillis()
                val cv = ContentValues().apply {
                    put("user_id", userId)
                    put("name", item.name.trim())
                    put("quantity", item.quantity)
                    put("unit", item.unit)
                    put("category", item.category)
                    put("location", item.location)
                    if (item.expiresOn != null) put("expiration", DateUtils.toIso(item.expiresOn))
                    else putNull("expiration")
                    put("min_quantity", item.minQuantity)
                    put("notes", item.notes.trim())
                    put("updated_at", now)
                }
                if (item.id == 0L) //  id 0 = brandnew item, INSERT a new row
                {
                    cv.put("created_at", now)
                    w.insertOrThrow("items", null, cv)
                } else {
                    w.update("items", cv, "id = ? AND user_id = ?", arrayOf(item.id.toString(), userId.toString()))
                }
                w.setTransactionSuccessful()
            } finally {
                w.endTransaction()
            }
            loadItems(userId)
            null
        } catch (e: Exception) {
            "Could not save the item. Your previous data is unchanged."
        }
    }

    suspend fun deleteItem(id: Long): String? = withContext(Dispatchers.IO) {
        try {
            db.writableDatabase.delete("items", "id = ? AND user_id = ?", arrayOf(id.toString(), userId.toString()))
            loadItems(userId)
            null
        } catch (e: Exception) {
            "Could not delete the item."
        }
    }

    // Quick +/- on the list so Quantity never goes below zero.
    suspend fun adjustQuantity(item: PantryItem, delta: Double): String? = // makes a copy of the item with only the quantity changed, then saves it
        saveItem(item.copy(quantity = (item.quantity + delta).coerceAtLeast(0.0)))

    // Adds a few example items so a new account does not start with an empty screen, alllowed the user
    // to have an idea of what to do
    suspend fun addSampleItems(): String? {
        val today = DateUtils.todayEpochDay()
        val samples = listOf(
            PantryItem(name = "Whole milk", quantity = 1.0, unit = "L", category = "Dairy & Eggs",
                location = "Refrigerator", expiresOn = today + 3, minQuantity = 1.0),
            PantryItem(name = "Eggs", quantity = 4.0, unit = "pcs", category = "Dairy & Eggs",
                location = "Refrigerator", expiresOn = today + 12, minQuantity = 6.0),
            PantryItem(name = "Spinach", quantity = 1.0, unit = "packs", category = "Produce",
                location = "Refrigerator", expiresOn = today - 2, minQuantity = 1.0),
            PantryItem(name = "Spaghetti", quantity = 3.0, unit = "boxes", category = "Grains & Bread",
                location = "Pantry", expiresOn = today + 300, minQuantity = 1.0),
            PantryItem(name = "Rice", quantity = 0.0, unit = "kg", category = "Grains & Bread",
                location = "Pantry", expiresOn = null, minQuantity = 1.0),
            PantryItem(name = "Frozen peas", quantity = 2.0, unit = "packs", category = "Frozen",
                location = "Freezer", expiresOn = today + 120, minQuantity = 1.0),
            PantryItem(name = "Canned tomatoes", quantity = 1.0, unit = "cans", category = "Canned & Jarred",
                location = "Pantry", expiresOn = today + 5, minQuantity = 3.0)
        )
        for (s in samples) saveItem(s)?.let { return it }
        return null
    }

    // ------------------------------------- manual shopping entries

    // Adds an item the user typed into the shopping list themselves
    suspend fun addManualEntry(name: String): String? = withContext(Dispatchers.IO) {
        val clean = name.trim()
        if (clean.isEmpty()) return@withContext "Enter an item name."
        try {
            val cv = ContentValues().apply {
                put("user_id", userId); put("name", clean); put("created_at", System.currentTimeMillis())
            }
            db.writableDatabase.insertOrThrow("shopping_manual", null, cv)
            loadManual(userId)
            null
        } catch (e: Exception) {
            "Could not add the item."
        }
    }
// remmoves a type in item from shopping entry, for when user checks it off as bought
    suspend fun removeManualEntry(id: Long): String? = withContext(Dispatchers.IO) {
        try {
            db.writableDatabase.delete("shopping_manual", "id = ? AND user_id = ?", arrayOf(id.toString(), userId.toString()))
            loadManual(userId)
            null
        } catch (e: Exception) {
            "Could not remove the item."
        }
    }

    // ---------------------------------------------------------------- loading
    // These functions read from the database and push the results into the LiveData,
    // which makes every screen watching it update automatically

    private fun loadAll(uid: Long) { loadItems(uid); loadManual(uid) }

    private fun loadItems(uid: Long) {
        val list = ArrayList<PantryItem>()
        db.readableDatabase.rawQuery(
            "SELECT id, user_id, name, quantity, unit, category, location, expiration, " +
                "min_quantity, notes, created_at, updated_at FROM items WHERE user_id = ? ORDER BY name COLLATE NOCASE",
            arrayOf(uid.toString())
        ).use { c -> while (c.moveToNext()) list.add(c.toItem()) }
        _items.postValue(list)
    }

    private fun loadManual(uid: Long) {
        val list = ArrayList<ManualEntry>()
        db.readableDatabase.rawQuery(
            "SELECT id, name, created_at FROM shopping_manual WHERE user_id = ? ORDER BY created_at",
            arrayOf(uid.toString())
        ).use { c -> while (c.moveToNext()) list.add(ManualEntry(c.getLong(0), c.getString(1), c.getLong(2))) }
        _manual.postValue(list)
    }
    // Turns one database row into a PantryItem object
    private fun Cursor.toItem() = PantryItem(
        id = getLong(0), userId = getLong(1), name = getString(2), quantity = getDouble(3),
        unit = getString(4), category = getString(5), location = getString(6),
        expiresOn = DateUtils.parseIso(getString(7)), minQuantity = getDouble(8),
        notes = getString(9), createdAt = getLong(10), updatedAt = getLong(11)
    )
}
