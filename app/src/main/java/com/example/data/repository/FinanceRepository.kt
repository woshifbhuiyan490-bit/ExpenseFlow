package com.example.data.repository

import com.example.data.dao.FinanceDao
import com.example.data.entities.*
import kotlinx.coroutines.flow.Flow

class FinanceRepository(private val financeDao: FinanceDao) {

    // Expenses
    val allExpenses: Flow<List<ExpenseEntity>> = financeDao.getAllExpensesFlow()
    
    suspend fun getExpenseById(id: Long) = financeDao.getExpenseById(id)
    suspend fun insertExpense(expense: ExpenseEntity) = financeDao.insertExpense(expense)
    suspend fun updateExpense(expense: ExpenseEntity) = financeDao.updateExpense(expense)
    suspend fun deleteExpense(expense: ExpenseEntity) = financeDao.deleteExpense(expense)

    // Incomes
    val allIncomes: Flow<List<IncomeEntity>> = financeDao.getAllIncomesFlow()

    suspend fun getIncomeById(id: Long) = financeDao.getIncomeById(id)
    suspend fun insertIncome(income: IncomeEntity) = financeDao.insertIncome(income)
    suspend fun updateIncome(income: IncomeEntity) = financeDao.updateIncome(income)
    suspend fun deleteIncome(income: IncomeEntity) = financeDao.deleteIncome(income)

    // Categories
    val allCategories: Flow<List<CategoryEntity>> = financeDao.getAllCategoriesFlow()
    suspend fun insertCategory(category: CategoryEntity) = financeDao.insertCategory(category)
    suspend fun deleteCategory(category: CategoryEntity) = financeDao.deleteCategory(category)

    // Budgets
    val allBudgets: Flow<List<BudgetEntity>> = financeDao.getAllBudgetsFlow()
    suspend fun insertBudget(budget: BudgetEntity) = financeDao.insertBudget(budget)
    suspend fun updateBudget(budget: BudgetEntity) = financeDao.updateBudget(budget)
    suspend fun deleteBudget(budget: BudgetEntity) = financeDao.deleteBudget(budget)

    // Payment Methods
    val allPaymentMethods: Flow<List<PaymentMethodEntity>> = financeDao.getAllPaymentMethodsFlow()
    suspend fun insertPaymentMethod(paymentMethod: PaymentMethodEntity) = financeDao.insertPaymentMethod(paymentMethod)
    suspend fun deletePaymentMethod(paymentMethod: PaymentMethodEntity) = financeDao.deletePaymentMethod(paymentMethod)

    // Settings
    val allSettings: Flow<List<SettingEntity>> = financeDao.getAllSettingsFlow()
    suspend fun getSettingByKey(key: String) = financeDao.getSettingByKey(key)
    suspend fun insertSetting(setting: SettingEntity) = financeDao.insertSetting(setting)
}
