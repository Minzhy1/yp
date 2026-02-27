package com.example.shoppinglist

import android.content.Intent
import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.example.shoppinglist.models.Category
import com.example.shoppinglist.models.ShoppingItem
import java.text.NumberFormat
import java.util.*

class MainActivity : AppCompatActivity() {
    // Объявляем переменные
    private lateinit var dbHelper: DatabaseHelper
    private lateinit var llCategories: LinearLayout
    private lateinit var tvTotalPrice: TextView
    private lateinit var cbFilter: CheckBox
    private lateinit var etBudget: EditText
    private lateinit var progressBudget: ProgressBar
    private lateinit var tvBudgetInfo: TextView
    private lateinit var btnAdd: Button

    private var budget: Double = 0.0
    private val format = NumberFormat.getCurrencyInstance(Locale("ru", "RU"))

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        // Инициализация
        dbHelper = DatabaseHelper(this)
        llCategories = findViewById(R.id.llCategories)
        tvTotalPrice = findViewById(R.id.tvTotalPrice)
        cbFilter = findViewById(R.id.cbShowOnlyNotPurchased)
        etBudget = findViewById(R.id.etBudget)
        progressBudget = findViewById(R.id.progressBudget)
        tvBudgetInfo = findViewById(R.id.tvBudgetInfo)
        btnAdd = findViewById(R.id.btnAdd)

        // Кнопка добавления
        btnAdd.setOnClickListener {
            startActivity(Intent(this, AddItemActivity::class.java))
        }

        // Фильтр
        cbFilter.setOnCheckedChangeListener { buttonView, isChecked ->
            refreshList()
        }
        // Бюджет
        etBudget.setOnEditorActionListener { v, actionId, event ->
            updateBudget()
            true
        }

        // Загружаем данные
        refreshList()
    }

    override fun onResume() {
        super.onResume()
        refreshList()
    }

    private fun refreshList() {
        val itemsMap = dbHelper.getAllItems(cbFilter.isChecked)

        llCategories.removeAllViews()

        itemsMap.forEach { (category, items) ->
            // Создаем карточку категории
            val categoryView = layoutInflater.inflate(R.layout.item_category, null)
            categoryView.findViewById<TextView>(R.id.tvCategoryName).text = category.name

            val llItems = categoryView.findViewById<LinearLayout>(R.id.llItems)

            // Добавляем товары
            items.forEach { item ->
                val itemView = layoutInflater.inflate(R.layout.item_shopping, null)

                // Заполняем данные
                itemView.findViewById<TextView>(R.id.tvItemName).text = item.name
                itemView.findViewById<TextView>(R.id.tvItemPrice).text =
                    if (item.price > 0) format.format(item.price) else "Цена не указана"

                val cbPurchased = itemView.findViewById<CheckBox>(R.id.cbPurchased)
                cbPurchased.isChecked = item.isPurchased

                // Отметка о покупке
                cbPurchased.setOnCheckedChangeListener { buttonView, isChecked ->
                    dbHelper.updateItemPurchased(item.id, isChecked)
                    updateTotalPrice()
                    if (cbFilter.isChecked) {
                        refreshList()
                    }
                }
                llItems.addView(itemView)
            }
            llCategories.addView(categoryView)
        }

        updateTotalPrice()
    }

    private fun updateTotalPrice() {
        val total = dbHelper.getTotalPurchased()
        tvTotalPrice.text = "Итого: ${format.format(total)}"
        updateBudgetProgress(total)
    }

    private fun updateBudget() {
        budget = etBudget.text.toString().toDoubleOrNull() ?: 0.0
        updateTotalPrice()
    }

    private fun updateBudgetProgress(spent: Double) {
        if (budget > 0) {
            val percent = ((spent / budget) * 100).toInt()
            progressBudget.progress = percent
            tvBudgetInfo.text = "Потрачено: ${format.format(spent)} / ${format.format(budget)} ($percent%)"
        } else {
            progressBudget.progress = 0
            tvBudgetInfo.text = "Введите бюджет"
        }
    }
}