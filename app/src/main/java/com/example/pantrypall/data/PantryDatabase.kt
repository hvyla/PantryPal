package com.example.pantrypall.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

// Local SQLite file
class PantryDatabase(context: Context) : SQLiteOpenHelper(context, "pantrypal.db", null, 1) {

    override fun onConfigure(db: SQLiteDatabase) {
        super.onConfigure(db)
        db.setForeignKeyConstraintsEnabled(true)
    }

    override fun onCreate(db: SQLiteDatabase) { // table 1 for user account
        db.execSQL(
            """CREATE TABLE users (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                username TEXT NOT NULL UNIQUE COLLATE NOCASE,
                email TEXT NOT NULL DEFAULT '',
                salt TEXT NOT NULL,
                password_hash TEXT NOT NULL,
                created_at INTEGER NOT NULL
            )"""
        )
        db.execSQL( // table 2 for pantry items
            """CREATE TABLE items (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                user_id INTEGER NOT NULL REFERENCES users(id) ON DELETE CASCADE,
                name TEXT NOT NULL CHECK (length(trim(name)) > 0),
                quantity REAL NOT NULL CHECK (quantity >= 0),
                unit TEXT NOT NULL,
                category TEXT NOT NULL,
                location TEXT NOT NULL,
                expiration TEXT,
                min_quantity REAL NOT NULL DEFAULT 0 CHECK (min_quantity >= 0),
                notes TEXT NOT NULL DEFAULT '',
                created_at INTEGER NOT NULL,
                updated_at INTEGER NOT NULL
            )"""
        )
        db.execSQL("CREATE INDEX idx_items_user ON items(user_id)") // An index makes "find all items for this user"
        db.execSQL( // shopping list items that user can typed in by hand
            """CREATE TABLE shopping_manual (  
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                user_id INTEGER NOT NULL REFERENCES users(id) ON DELETE CASCADE,
                name TEXT NOT NULL,
                created_at INTEGER NOT NULL
            )"""
        )
        db.execSQL("CREATE INDEX idx_shopping_user ON shopping_manual(user_id)")
    }
// for future update on our project version, we can change the tables here without deleting user's saved data
    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {

    }
}
