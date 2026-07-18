package com.example.viewmodel

import android.app.Application
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.database.FinanceDatabase
import com.example.data.entities.*
import com.example.data.repository.FinanceRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.text.SimpleDateFormat
import java.util.*

// Unified UI Transaction item
sealed interface TransactionItem {
    val id: Long
    val amount: Double
    val title: String
    val category: String
    val date: String
    val time: String
    val notes: String
    val isFavorite: Boolean
    val tags: String
    val colorLabel: String?

    data class Expense(val entity: ExpenseEntity) : TransactionItem {
        override val id = entity.id
        override val amount = entity.amount
        override val title = entity.title
        override val category = entity.category
        override val date = entity.date
        override val time = entity.time
        override val notes = entity.notes
        override val isFavorite = entity.isFavorite
        override val tags = entity.tags
        override val colorLabel = entity.colorLabel
    }

    data class Income(val entity: IncomeEntity) : TransactionItem {
        override val id = entity.id
        override val amount = entity.amount
        override val title = entity.incomeSource
        override val category = "Income"
        override val date = entity.date
        override val time = entity.time
        override val notes = entity.notes
        override val isFavorite = entity.isFavorite
        override val tags = entity.tags
        override val colorLabel = entity.colorLabel
    }
}

class FinanceViewModel(
    application: Application,
    private val repository: FinanceRepository
) : AndroidViewModel(application) {

    // --- Search & Filters State ---
    val searchQuery = MutableStateFlow("")
    val sortBy = MutableStateFlow("newest") // newest, oldest, highest, lowest
    val typeFilter = MutableStateFlow("all") // all, income, expense
    val categoryFilter = MutableStateFlow("all")
    val dateFilter = MutableStateFlow("all") // all, today, yesterday, week, month, last_month, year, custom
    val customStartDate = MutableStateFlow("")
    val customEndDate = MutableStateFlow("")

    // Active Category selected for calendar or detail views
    val selectedCalendarDate = MutableStateFlow(getCurrentDateStr())

    // Last deleted transaction for undo support
    private var lastDeletedTransaction: TransactionItem? = null
    private val _undoAvailable = MutableStateFlow(false)
    val undoAvailable: StateFlow<Boolean> = _undoAvailable.asStateFlow()

    // Database flow exposures
    val expenses: StateFlow<List<ExpenseEntity>> = repository.allExpenses
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val incomes: StateFlow<List<IncomeEntity>> = repository.allIncomes
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val categories: StateFlow<List<CategoryEntity>> = repository.allCategories
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val budgets: StateFlow<List<BudgetEntity>> = repository.allBudgets
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val paymentMethods: StateFlow<List<PaymentMethodEntity>> = repository.allPaymentMethods
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val settingsMap: StateFlow<Map<String, String>> = repository.allSettings
        .map { list -> list.associate { it.key to it.value } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    // --- Derived Calculations ---
    val currency: StateFlow<String> = settingsMap.map { it["currency"] ?: "৳" }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "৳")

    val isPrivateMode: StateFlow<Boolean> = settingsMap.map { it["private_mode"] == "true" || it["hide_amounts"] == "true" }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val currentTheme: StateFlow<String> = settingsMap.map { it["theme"] ?: "System Theme" }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "System Theme")

    val appPin: StateFlow<String> = settingsMap.map { it["app_lock_pin"] ?: "" }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "")

    val isAppLockedSetting: StateFlow<Boolean> = settingsMap.map { it["app_lock"] == "true" && (it["app_lock_pin"] ?: "").isNotEmpty() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    // Dynamic reactive statistics/totals
    val totalIncome: StateFlow<Double> = incomes.map { list -> list.sumOf { it.amount } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    val totalExpenses: StateFlow<Double> = expenses.map { list -> list.sumOf { it.amount } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    val remainingBalance: StateFlow<Double> = combine(totalIncome, totalExpenses) { inc, exp -> inc - exp }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    val savings: StateFlow<Double> = remainingBalance

    val todayExpenses: StateFlow<Double> = expenses.map { list ->
        val today = getCurrentDateStr()
        list.filter { it.date == today }.sumOf { it.amount }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    val thisWeekExpenses: StateFlow<Double> = expenses.map { list ->
        list.filter { isWithinDays(it.date, 7) }.sumOf { it.amount }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    val thisMonthExpenses: StateFlow<Double> = expenses.map { list ->
        val currentMonthPrefix = getCurrentDateStr().substring(0, 7) // YYYY-MM
        list.filter { it.date.startsWith(currentMonthPrefix) }.sumOf { it.amount }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    // --- Filtered and Searched Transactions Flow ---
    val filteredTransactions: StateFlow<List<TransactionItem>> = combine(
        listOf(
            expenses,
            incomes,
            searchQuery,
            sortBy,
            typeFilter,
            categoryFilter,
            dateFilter,
            customStartDate,
            customEndDate
        )
    ) { array ->
        @Suppress("UNCHECKED_CAST")
        val expList = array[0] as List<ExpenseEntity>
        @Suppress("UNCHECKED_CAST")
        val incList = array[1] as List<IncomeEntity>
        val query = array[2] as String
        val sort = array[3] as String
        val type = array[4] as String
        val catF = array[5] as String
        val dateF = array[6] as String
        val startD = array[7] as String
        val endD = array[8] as String

        val allItems = mutableListOf<TransactionItem>()
        if (type == "all" || type == "expense") {
            allItems.addAll(expList.map { TransactionItem.Expense(it) })
        }
        if (type == "all" || type == "income") {
            allItems.addAll(incList.map { TransactionItem.Income(it) })
        }

        var result = allItems.filter { item ->
            val matchesQuery = if (query.isEmpty()) true else {
                item.title.contains(query, ignoreCase = true) ||
                item.category.contains(query, ignoreCase = true) ||
                item.notes.contains(query, ignoreCase = true) ||
                item.amount.toString().contains(query) ||
                (item is TransactionItem.Expense && item.entity.paymentMethod.contains(query, ignoreCase = true)) ||
                item.tags.contains(query, ignoreCase = true)
            }
            val matchesCategory = if (catF == "all") true else {
                item.category.equals(catF, ignoreCase = true)
            }
            matchesQuery && matchesCategory
        }

        // Apply Date Filtering
        val todayStr = getCurrentDateStr()
        result = result.filter { item ->
            when (dateF) {
                "all" -> true
                "today" -> item.date == todayStr
                "yesterday" -> item.date == getRelativeDateStr(-1)
                "week" -> isWithinDays(item.date, 7)
                "month" -> isWithinDays(item.date, 30)
                "this_month" -> item.date.startsWith(todayStr.substring(0, 7))
                "last_month" -> item.date.startsWith(getLastMonthStr())
                "this_year" -> item.date.startsWith(todayStr.substring(0, 4))
                "custom" -> {
                    if (startD.isNotEmpty() && endD.isNotEmpty()) {
                        item.date >= startD && item.date <= endD
                    } else true
                }
                else -> true
            }
        }

        // Apply Sorting
        result = when (sort) {
            "newest" -> result.sortedWith(compareByDescending<TransactionItem> { it.date }.thenByDescending { it.time })
            "oldest" -> result.sortedWith(compareBy<TransactionItem> { it.date }.thenBy { it.time })
            "highest" -> result.sortedByDescending { it.amount }
            "lowest" -> result.sortedBy { it.amount }
            else -> result.sortedWith(compareByDescending<TransactionItem> { it.date }.thenByDescending { it.time })
        }

        result
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Transactions of a specifically selected calendar date
    val calendarTransactions: StateFlow<List<TransactionItem>> = combine(
        expenses,
        incomes,
        selectedCalendarDate
    ) { expList, incList, selectedDate ->
        val list = mutableListOf<TransactionItem>()
        list.addAll(expList.filter { it.date == selectedDate }.map { TransactionItem.Expense(it) })
        list.addAll(incList.filter { it.date == selectedDate }.map { TransactionItem.Income(it) })
        list.sortedWith(compareByDescending { it.time })
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // --- CRUD OPERATIONS ---

    fun saveExpense(
        id: Long = 0,
        amount: Double,
        title: String,
        category: String,
        date: String,
        time: String,
        paymentMethod: String,
        notes: String,
        receiptImagePath: String? = null,
        location: String? = null,
        repeatExpense: Boolean = false,
        isFavorite: Boolean = false,
        tags: String = "",
        colorLabel: String? = null
    ) {
        viewModelScope.launch {
            val expense = ExpenseEntity(
                id = id,
                amount = amount,
                title = title,
                category = category,
                date = date,
                time = time,
                paymentMethod = paymentMethod,
                notes = notes,
                receiptImagePath = receiptImagePath,
                location = location,
                repeatExpense = repeatExpense,
                isFavorite = isFavorite,
                tags = tags,
                colorLabel = colorLabel
            )
            if (id == 0L) {
                repository.insertExpense(expense)
            } else {
                repository.updateExpense(expense)
            }
        }
    }

    fun saveIncome(
        id: Long = 0,
        amount: Double,
        incomeSource: String,
        date: String,
        time: String,
        notes: String,
        isFavorite: Boolean = false,
        tags: String = "",
        colorLabel: String? = null
    ) {
        viewModelScope.launch {
            val income = IncomeEntity(
                id = id,
                amount = amount,
                incomeSource = incomeSource,
                date = date,
                time = time,
                notes = notes,
                isFavorite = isFavorite,
                tags = tags,
                colorLabel = colorLabel
            )
            if (id == 0L) {
                repository.insertIncome(income)
            } else {
                repository.updateIncome(income)
            }
        }
    }

    fun deleteTransaction(item: TransactionItem) {
        viewModelScope.launch {
            lastDeletedTransaction = item
            _undoAvailable.value = true
            when (item) {
                is TransactionItem.Expense -> repository.deleteExpense(item.entity)
                is TransactionItem.Income -> repository.deleteIncome(item.entity)
            }
        }
    }

    fun undoDelete() {
        val item = lastDeletedTransaction ?: return
        viewModelScope.launch {
            when (item) {
                is TransactionItem.Expense -> repository.insertExpense(item.entity)
                is TransactionItem.Income -> repository.insertIncome(item.entity)
            }
            lastDeletedTransaction = null
            _undoAvailable.value = false
        }
    }

    fun clearUndo() {
        lastDeletedTransaction = null
        _undoAvailable.value = false
    }

    fun duplicateTransaction(item: TransactionItem) {
        viewModelScope.launch {
            when (item) {
                is TransactionItem.Expense -> {
                    val entity = item.entity.copy(id = 0, date = getCurrentDateStr(), time = getCurrentTimeStr())
                    repository.insertExpense(entity)
                }
                is TransactionItem.Income -> {
                    val entity = item.entity.copy(id = 0, date = getCurrentDateStr(), time = getCurrentTimeStr())
                    repository.insertIncome(entity)
                }
            }
        }
    }

    fun toggleFavorite(item: TransactionItem) {
        viewModelScope.launch {
            when (item) {
                is TransactionItem.Expense -> {
                    val updated = item.entity.copy(isFavorite = !item.entity.isFavorite)
                    repository.updateExpense(updated)
                }
                is TransactionItem.Income -> {
                    val updated = item.entity.copy(isFavorite = !item.entity.isFavorite)
                    repository.updateIncome(updated)
                }
            }
        }
    }

    // --- Category Management ---
    fun addCategory(name: String, type: String, iconName: String, colorHex: String) {
        viewModelScope.launch {
            repository.insertCategory(
                CategoryEntity(name = name, type = type, iconName = iconName, colorHex = colorHex)
            )
        }
    }

    fun deleteCategory(category: CategoryEntity) {
        viewModelScope.launch {
            repository.deleteCategory(category)
        }
    }

    // --- Payment Method Management ---
    fun addPaymentMethod(name: String) {
        viewModelScope.launch {
            repository.insertPaymentMethod(PaymentMethodEntity(name = name))
        }
    }

    fun deletePaymentMethod(method: PaymentMethodEntity) {
        viewModelScope.launch {
            repository.deletePaymentMethod(method)
        }
    }

    // --- Budget Management ---
    fun saveBudget(id: Long = 0, category: String, amount: Double, month: String) {
        viewModelScope.launch {
            val budget = BudgetEntity(id = id, category = category, amount = amount, month = month)
            if (id == 0L) {
                repository.insertBudget(budget)
            } else {
                repository.updateBudget(budget)
            }
        }
    }

    fun deleteBudget(budget: BudgetEntity) {
        viewModelScope.launch {
            repository.deleteBudget(budget)
        }
    }

    // --- Setting Management ---
    fun saveSetting(key: String, value: String) {
        viewModelScope.launch {
            repository.insertSetting(SettingEntity(key, value))
        }
    }

    // --- BACKUP & RESTORE (JSON Format) ---

    fun exportBackup(context: Context): String? {
        return try {
            val backupObj = JSONObject()

            // 1. Export Settings
            val settingsArr = JSONArray()
            settingsMap.value.forEach { (key, valStr) ->
                val s = JSONObject()
                s.put("key", key)
                s.put("value", valStr)
                settingsArr.put(s)
            }
            backupObj.put("settings", settingsArr)

            // 2. Export Categories
            val categoriesArr = JSONArray()
            categories.value.forEach { c ->
                val jo = JSONObject()
                jo.put("name", c.name)
                jo.put("type", c.type)
                jo.put("iconName", c.iconName)
                jo.put("colorHex", c.colorHex)
                categoriesArr.put(jo)
            }
            backupObj.put("categories", categoriesArr)

            // 3. Export Payment Methods
            val pmArr = JSONArray()
            paymentMethods.value.forEach { p ->
                val jo = JSONObject()
                jo.put("name", p.name)
                pmArr.put(jo)
            }
            backupObj.put("payment_methods", pmArr)

            // 4. Export Budgets
            val budgetsArr = JSONArray()
            budgets.value.forEach { b ->
                val jo = JSONObject()
                jo.put("category", b.category)
                jo.put("amount", b.amount)
                jo.put("month", b.month)
                budgetsArr.put(jo)
            }
            backupObj.put("budgets", budgetsArr)

            // 5. Export Expenses
            val expensesArr = JSONArray()
            expenses.value.forEach { e ->
                val jo = JSONObject()
                jo.put("amount", e.amount)
                jo.put("title", e.title)
                jo.put("category", e.category)
                jo.put("date", e.date)
                jo.put("time", e.time)
                jo.put("paymentMethod", e.paymentMethod)
                jo.put("notes", e.notes)
                jo.put("receiptImagePath", e.receiptImagePath ?: "")
                jo.put("location", e.location ?: "")
                jo.put("repeatExpense", e.repeatExpense)
                jo.put("isFavorite", e.isFavorite)
                jo.put("tags", e.tags)
                jo.put("colorLabel", e.colorLabel ?: "")
                expensesArr.put(jo)
            }
            backupObj.put("expenses", expensesArr)

            // 6. Export Incomes
            val incomesArr = JSONArray()
            incomes.value.forEach { i ->
                val jo = JSONObject()
                jo.put("amount", i.amount)
                jo.put("incomeSource", i.incomeSource)
                jo.put("date", i.date)
                jo.put("time", i.time)
                jo.put("notes", i.notes)
                jo.put("isFavorite", i.isFavorite)
                jo.put("tags", i.tags)
                jo.put("colorLabel", i.colorLabel ?: "")
                incomesArr.put(jo)
            }
            backupObj.put("incomes", incomesArr)

            backupObj.toString(4)
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    suspend fun importBackup(backupJsonStr: String): Boolean {
        return withContext(Dispatchers.IO) {
            try {
                val backupObj = JSONObject(backupJsonStr)

                // 1. Settings
                if (backupObj.has("settings")) {
                    val arr = backupObj.getJSONArray("settings")
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        repository.insertSetting(SettingEntity(o.getString("key"), o.getString("value")))
                    }
                }

                // 2. Categories
                if (backupObj.has("categories")) {
                    val arr = backupObj.getJSONArray("categories")
                    val list = mutableListOf<CategoryEntity>()
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        list.add(
                            CategoryEntity(
                                name = o.getString("name"),
                                type = o.getString("type"),
                                iconName = o.getString("iconName"),
                                colorHex = o.getString("colorHex")
                            )
                        )
                    }
                    if (list.isNotEmpty()) {
                        // Insert/Merge
                        list.forEach { repository.insertCategory(it) }
                    }
                }

                // 3. Payment Methods
                if (backupObj.has("payment_methods")) {
                    val arr = backupObj.getJSONArray("payment_methods")
                    val list = mutableListOf<PaymentMethodEntity>()
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        list.add(PaymentMethodEntity(name = o.getString("name")))
                    }
                    if (list.isNotEmpty()) {
                        list.forEach { repository.insertPaymentMethod(it) }
                    }
                }

                // 4. Budgets
                if (backupObj.has("budgets")) {
                    val arr = backupObj.getJSONArray("budgets")
                    val list = mutableListOf<BudgetEntity>()
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        list.add(
                            BudgetEntity(
                                category = o.getString("category"),
                                amount = o.getDouble("amount"),
                                month = o.getString("month")
                            )
                        )
                    }
                    if (list.isNotEmpty()) {
                        list.forEach { repository.insertBudget(it) }
                    }
                }

                // 5. Expenses
                if (backupObj.has("expenses")) {
                    val arr = backupObj.getJSONArray("expenses")
                    val list = mutableListOf<ExpenseEntity>()
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        list.add(
                            ExpenseEntity(
                                amount = o.getDouble("amount"),
                                title = o.getString("title"),
                                category = o.getString("category"),
                                date = o.getString("date"),
                                time = o.getString("time"),
                                paymentMethod = o.getString("paymentMethod"),
                                notes = o.getString("notes"),
                                receiptImagePath = o.optString("receiptImagePath").takeIf { it.isNotEmpty() },
                                location = o.optString("location").takeIf { it.isNotEmpty() },
                                repeatExpense = o.optBoolean("repeatExpense", false),
                                isFavorite = o.optBoolean("isFavorite", false),
                                tags = o.optString("tags", ""),
                                colorLabel = o.optString("colorLabel").takeIf { it.isNotEmpty() }
                            )
                        )
                    }
                    if (list.isNotEmpty()) {
                        list.forEach { repository.insertExpense(it) }
                    }
                }

                // 6. Incomes
                if (backupObj.has("incomes")) {
                    val arr = backupObj.getJSONArray("incomes")
                    val list = mutableListOf<IncomeEntity>()
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        list.add(
                            IncomeEntity(
                                amount = o.getDouble("amount"),
                                incomeSource = o.getString("incomeSource"),
                                date = o.getString("date"),
                                time = o.getString("time"),
                                notes = o.getString("notes"),
                                isFavorite = o.optBoolean("isFavorite", false),
                                tags = o.optString("tags", ""),
                                colorLabel = o.optString("colorLabel").takeIf { it.isNotEmpty() }
                            )
                        )
                    }
                    if (list.isNotEmpty()) {
                        list.forEach { repository.insertIncome(it) }
                    }
                }

                true
            } catch (e: Exception) {
                e.printStackTrace()
                false
            }
        }
    }

    // --- CSV EXPORT ACTION ---
    fun exportToCSV(): String {
        val csv = StringBuilder()
        csv.append("Type,Amount,Title/Source,Category,Date,Time,Payment Method,Notes,Tags,Favorite\n")

        // Add Incomes
        incomes.value.forEach { i ->
            val notesEscaped = i.notes.replace("\"", "\"\"")
            val sourceEscaped = i.incomeSource.replace("\"", "\"\"")
            csv.append("Income,${i.amount},\"$sourceEscaped\",\"Income\",${i.date},${i.time},N/A,\"$notesEscaped\",\"${i.tags}\",${i.isFavorite}\n")
        }

        // Add Expenses
        expenses.value.forEach { e ->
            val notesEscaped = e.notes.replace("\"", "\"\"")
            val titleEscaped = e.title.replace("\"", "\"\"")
            csv.append("Expense,${e.amount},\"$titleEscaped\",\"${e.category}\",${e.date},${e.time},\"${e.paymentMethod}\",\"$notesEscaped\",\"${e.tags}\",${e.isFavorite}\n")
        }

        return csv.toString()
    }

    // --- Date Formatting Helpers ---
    companion object {
        fun getCurrentDateStr(): String {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            return sdf.format(Date())
        }

        fun getCurrentTimeStr(): String {
            val sdf = SimpleDateFormat("HH:mm", Locale.getDefault())
            return sdf.format(Date())
        }

        fun getRelativeDateStr(daysOffset: Int): String {
            val cal = Calendar.getInstance()
            cal.add(Calendar.DAY_OF_YEAR, daysOffset)
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            return sdf.format(cal.time)
        }

        fun getLastMonthStr(): String {
            val cal = Calendar.getInstance()
            cal.add(Calendar.MONTH, -1)
            val sdf = SimpleDateFormat("yyyy-MM", Locale.getDefault())
            return sdf.format(cal.time)
        }

        fun isWithinDays(dateStr: String, days: Int): Boolean {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            return try {
                val date = sdf.parse(dateStr) ?: return false
                val cal = Calendar.getInstance()
                cal.add(Calendar.DAY_OF_YEAR, -days)
                val cutoffDate = cal.time
                // True if date is after or equal to the cutoffDate
                !date.before(cutoffDate)
            } catch (e: Exception) {
                false
            }
        }
    }
}

class FinanceViewModelFactory(
    private val application: Application,
    private val repository: FinanceRepository
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(FinanceViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return FinanceViewModel(application, repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
