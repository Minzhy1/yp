package com.example.shoppinglist

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.example.shoppinglist.models.ShoppingItem

class AddItemActivity : AppCompatActivity() {

    private lateinit var dbHelper: DatabaseHelper
    private lateinit var spinnerCategory: Spinner
    private lateinit var etItemName: EditText
    private lateinit var etItemPrice: EditText
    private lateinit var btnSave: Button
    private lateinit var btnCancel: Button
    private lateinit var btnAddCategory: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_add_item)

        dbHelper = DatabaseHelper(this)

        spinnerCategory = findViewById(R.id.spinnerCategory)
        etItemName = findViewById(R.id.etItemName)
        etItemPrice = findViewById(R.id.etItemPrice)
        btnSave = findViewById(R.id.btnSave)
        btnCancel = findViewById(R.id.btnCancel)
        btnAddCategory = findViewById(R.id.btnNewCategory)

        // Загружаем категории
        loadCategories()

        // Кнопка добавления новой категории
        btnAddCategory.setOnClickListener {
            showAddCategoryDialog()
        }

        // Сохранение товара
        btnSave.setOnClickListener {
            saveItem()
        }

        // Отмена
        btnCancel.setOnClickListener {
            finish()
        }
    }

    private fun showAddCategoryDialog() {
        // Создаем диалоговое окно для ввода категории
        val builder = AlertDialog.Builder(this)
        builder.setTitle("Новая категория")

        // Создаем поле ввода
        val input = EditText(this)
        input.hint = "Введите название категории"
        builder.setView(input)

        // Кнопки
        builder.setPositiveButton("Добавить") { dialogInterface, which ->
            val categoryName = input.text.toString().trim()
            if (categoryName.isNotEmpty()) {
                // Добавляем категорию в базу данных
                dbHelper.addCategory(categoryName)
                Toast.makeText(this, "Категория добавлена", Toast.LENGTH_SHORT).show()
                // Обновляем список категорий
                loadCategories()
            } else {
                Toast.makeText(this, "Введите название", Toast.LENGTH_SHORT).show()
            }
        }

        builder.setNegativeButton("Отмена") { dialogInterface, which ->

        }

        builder.show()
    }
    private fun loadCategories() {
        val categories = dbHelper.getAllCategories()
        val names = categories.map { it.name }.toTypedArray()

        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, names)
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinnerCategory.adapter = adapter
    }

    private fun saveItem() {
        val name = etItemName.text.toString().trim()
        if (name.isEmpty()) {
            Toast.makeText(this, "Введите название товара", Toast.LENGTH_SHORT).show()
            return
        }

        // Получаем цену
        val price = if (etItemPrice.text.toString().isEmpty()) 0.0
        else etItemPrice.text.toString().toDouble()

        // Получаем выбранную категорию
        val categories = dbHelper.getAllCategories()
        if (categories.isNotEmpty()) {
            val selectedPosition = spinnerCategory.selectedItemPosition
            // Проверяем, что позиция корректна
            if (selectedPosition >= 0 && selectedPosition < categories.size) {
                val categoryId = categories[selectedPosition].id

                val item = ShoppingItem(
                    id = 0,
                    categoryId = categoryId,
                    name = name,
                    price = price,
                    isPurchased = false
                )

                dbHelper.addItem(item)
                Toast.makeText(this, "Товар добавлен", Toast.LENGTH_SHORT).show()
                finish()
            } else {
                Toast.makeText(this, "Выберите категорию", Toast.LENGTH_SHORT).show()
            }
        }
    }
}