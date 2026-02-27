package com.example.shoppinglist

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.example.shoppinglist.models.Category
import com.example.shoppinglist.models.ShoppingItem

class DatabaseHelper(context: Context) : SQLiteOpenHelper(context, "shopping.db", null, 1) {

    private val TABLE_CATEGORIES = "categories"
    private val TABLE_ITEMS = "shopping_items"
    private val COLUMN_ID = "id"
    private val COLUMN_NAME = "name"
    private val COLUMN_CATEGORY_ID = "category_id"
    private val COLUMN_PRICE = "price"
    private val COLUMN_IS_PURCHASED = "is_purchased"

    override fun onCreate(db: SQLiteDatabase) {
        // Таблица категорий
        db.execSQL("""
            CREATE TABLE $TABLE_CATEGORIES (
                $COLUMN_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COLUMN_NAME TEXT NOT NULL
            )
        """.trimIndent())

        // Таблица товаров
        db.execSQL("""
            CREATE TABLE $TABLE_ITEMS (
                $COLUMN_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COLUMN_CATEGORY_ID INTEGER NOT NULL,
                $COLUMN_NAME TEXT NOT NULL,
                $COLUMN_PRICE REAL DEFAULT 0.0,
                $COLUMN_IS_PURCHASED INTEGER DEFAULT 0
            )
        """.trimIndent())

        // Добавляем стандартные категории
        addDefaultCategories(db)
    }

    private fun addDefaultCategories(db: SQLiteDatabase) {
        val categories = listOf("Молочные", "Хлеб", "Овощи", "Фрукты", "Мясо", "Напитки")
        categories.forEach { category ->
            val values = ContentValues().apply {
                put(COLUMN_NAME, category)
            }
            db.insert(TABLE_CATEGORIES, null, values)
        }
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS $TABLE_ITEMS")
        db.execSQL("DROP TABLE IF EXISTS $TABLE_CATEGORIES")
        onCreate(db)
    }

    // Получить все категории
    fun getAllCategories(): List<Category> {
        val categories = mutableListOf<Category>()
        val db = readableDatabase
        val cursor = db.query(TABLE_CATEGORIES, null, null, null, null, null, COLUMN_NAME)

        while (cursor.moveToNext()) {
            categories.add(
                Category(
                    id = cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_ID)),
                    name = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_NAME))
                )
            )
        }
        cursor.close()
        return categories
    }

    // Добавить категорию
    fun addCategory(name: String): Long {
        val db = writableDatabase
        val values = ContentValues().apply {
            put(COLUMN_NAME, name)
        }
        return db.insert(TABLE_CATEGORIES, null, values)
    }

    // Добавить товар
    fun addItem(item: ShoppingItem): Long {
        val db = writableDatabase
        val values = ContentValues().apply {
            put(COLUMN_CATEGORY_ID, item.categoryId)
            put(COLUMN_NAME, item.name)
            put(COLUMN_PRICE, item.price)
            put(COLUMN_IS_PURCHASED, if (item.isPurchased) 1 else 0)
        }
        return db.insert(TABLE_ITEMS, null, values)
    }

    // Получить все товары
    fun getAllItems(onlyNotPurchased: Boolean = false): Map<Category, List<ShoppingItem>> {
        val itemsMap = mutableMapOf<Category, MutableList<ShoppingItem>>()
        val db = readableDatabase

        val query = if (onlyNotPurchased) {
            "SELECT i.*, c.$COLUMN_NAME as category_name FROM $TABLE_ITEMS i " +
                    "INNER JOIN $TABLE_CATEGORIES c ON i.$COLUMN_CATEGORY_ID = c.$COLUMN_ID " +
                    "WHERE i.$COLUMN_IS_PURCHASED = 0 " +
                    "ORDER BY c.$COLUMN_NAME, i.$COLUMN_NAME"
        } else {
            "SELECT i.*, c.$COLUMN_NAME as category_name FROM $TABLE_ITEMS i " +
                    "INNER JOIN $TABLE_CATEGORIES c ON i.$COLUMN_CATEGORY_ID = c.$COLUMN_ID " +
                    "ORDER BY c.$COLUMN_NAME, i.$COLUMN_NAME"
        }

        val cursor = db.rawQuery(query, null)

        while (cursor.moveToNext()) {
            val category = Category(
                id = cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_CATEGORY_ID)),
                name = cursor.getString(cursor.getColumnIndexOrThrow("category_name"))
            )

            val item = ShoppingItem(
                id = cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_ID)),
                categoryId = category.id,
                name = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_NAME)),
                price = cursor.getDouble(cursor.getColumnIndexOrThrow(COLUMN_PRICE)),
                isPurchased = cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_IS_PURCHASED)) == 1
            )

            if (!itemsMap.containsKey(category)) {
                itemsMap[category] = mutableListOf()
            }
            itemsMap[category]?.add(item)
        }
        cursor.close()
        return itemsMap
    }

    // Обновить статус покупки
    fun updateItemPurchased(itemId: Int, isPurchased: Boolean) {
        val db = writableDatabase
        val values = ContentValues().apply {
            put(COLUMN_IS_PURCHASED, if (isPurchased) 1 else 0)
        }
        db.update(TABLE_ITEMS, values, "$COLUMN_ID = ?", arrayOf(itemId.toString()))
    }

    // Получить сумму купленных товаров
    fun getTotalPurchased(): Double {
        val db = readableDatabase
        val cursor = db.rawQuery(
            "SELECT SUM($COLUMN_PRICE) as total FROM $TABLE_ITEMS WHERE $COLUMN_IS_PURCHASED = 1",
            null
        )

        var total = 0.0
        if (cursor.moveToFirst()) {
            total = cursor.getDouble(0)
        }
        cursor.close()
        return total
    }

}