package com.example.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.dao.FinanceDao
import com.example.data.entities.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        ExpenseEntity::class,
        IncomeEntity::class,
        CategoryEntity::class,
        BudgetEntity::class,
        PaymentMethodEntity::class,
        SettingEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class FinanceDatabase : RoomDatabase() {

    abstract fun financeDao(): FinanceDao

    companion object {
        @Volatile
        private var INSTANCE: FinanceDatabase? = null

        fun getDatabase(context: Context, scope: CoroutineScope): FinanceDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    FinanceDatabase::class.java,
                    "finance_database"
                )
                    .addCallback(FinanceDatabaseCallback(scope))
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }

    private class FinanceDatabaseCallback(
        private val scope: CoroutineScope
    ) : RoomDatabase.Callback() {
        override fun onCreate(db: SupportSQLiteDatabase) {
            super.onCreate(db)
            INSTANCE?.let { database ->
                scope.launch(Dispatchers.IO) {
                    populateDatabase(database.financeDao())
                }
            }
        }

        suspend fun populateDatabase(financeDao: FinanceDao) {
            // Seed Categories
            val defaultCategories = listOf(
                CategoryEntity(name = "Food", type = "expense", iconName = "restaurant", colorHex = "#F59E0B"),
                CategoryEntity(name = "Transport", type = "expense", iconName = "commute", colorHex = "#2563EB"),
                CategoryEntity(name = "Shopping", type = "expense", iconName = "shopping_bag", colorHex = "#EF4444"),
                CategoryEntity(name = "Education", type = "expense", iconName = "school", colorHex = "#8B5CF6"),
                CategoryEntity(name = "Medical", type = "expense", iconName = "medical_services", colorHex = "#10B981"),
                CategoryEntity(name = "Bills", type = "expense", iconName = "receipt", colorHex = "#6B7280"),
                CategoryEntity(name = "Rent", type = "expense", iconName = "home", colorHex = "#EC4899"),
                CategoryEntity(name = "Travel", type = "expense", iconName = "flight", colorHex = "#06B6D4"),
                CategoryEntity(name = "Entertainment", type = "expense", iconName = "sports_esports", colorHex = "#84CC16"),
                CategoryEntity(name = "Family", type = "expense", iconName = "group", colorHex = "#D946EF"),
                CategoryEntity(name = "Gift", type = "expense", iconName = "redeem", colorHex = "#F43F5E"),
                CategoryEntity(name = "Investment", type = "expense", iconName = "trending_up", colorHex = "#14B8A6"),
                CategoryEntity(name = "Business", type = "expense", iconName = "business_center", colorHex = "#3B82F6"),
                CategoryEntity(name = "Salary", type = "income", iconName = "payments", colorHex = "#10B981"),
                CategoryEntity(name = "Mobile Recharge", type = "expense", iconName = "smartphone", colorHex = "#F59E0B"),
                CategoryEntity(name = "Internet", type = "expense", iconName = "wifi", colorHex = "#3B82F6"),
                CategoryEntity(name = "Electricity", type = "expense", iconName = "bolt", colorHex = "#EAB308"),
                CategoryEntity(name = "Water", type = "expense", iconName = "water_drop", colorHex = "#0EA5E9"),
                CategoryEntity(name = "Gas", type = "expense", iconName = "local_fire_department", colorHex = "#F97316"),
                CategoryEntity(name = "Fuel", type = "expense", iconName = "local_gas_station", colorHex = "#EF4444"),
                CategoryEntity(name = "Others", type = "expense", iconName = "more_horiz", colorHex = "#9CA3AF"),
                CategoryEntity(name = "Investment Income", type = "income", iconName = "trending_up", colorHex = "#14B8A6"),
                CategoryEntity(name = "Business Income", type = "income", iconName = "business_center", colorHex = "#3B82F6"),
                CategoryEntity(name = "Other Income", type = "income", iconName = "more_horiz", colorHex = "#9CA3AF")
            )
            financeDao.insertCategories(defaultCategories)

            // Seed Payment Methods
            val defaultPaymentMethods = listOf(
                PaymentMethodEntity(name = "Cash"),
                PaymentMethodEntity(name = "bKash"),
                PaymentMethodEntity(name = "Nagad"),
                PaymentMethodEntity(name = "Rocket"),
                PaymentMethodEntity(name = "Bank"),
                PaymentMethodEntity(name = "Card"),
                PaymentMethodEntity(name = "UPI"),
                PaymentMethodEntity(name = "Other")
            )
            financeDao.insertPaymentMethods(defaultPaymentMethods)

            // Seed Default Settings
            val defaultSettings = listOf(
                SettingEntity("currency", "৳"),
                SettingEntity("language", "English"),
                SettingEntity("theme", "System Theme"),
                SettingEntity("first_day_of_week", "Sunday"),
                SettingEntity("date_format", "yyyy-MM-dd"),
                SettingEntity("time_format", "HH:mm"),
                SettingEntity("app_lock", "false"),
                SettingEntity("app_lock_pin", ""),
                SettingEntity("fingerprint_lock", "false"),
                SettingEntity("auto_lock", "false"),
                SettingEntity("hide_amounts", "false"),
                SettingEntity("private_mode", "false")
            )
            for (setting in defaultSettings) {
                financeDao.insertSetting(setting)
            }
        }
    }
}
