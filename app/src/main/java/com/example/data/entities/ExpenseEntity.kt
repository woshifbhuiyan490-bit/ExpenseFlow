package com.example.data.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "expenses")
data class ExpenseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val amount: Double,
    val title: String,
    val category: String,
    val date: String, // yyyy-MM-dd
    val time: String, // HH:mm
    val paymentMethod: String,
    val notes: String,
    val receiptImagePath: String? = null,
    val location: String? = null,
    val repeatExpense: Boolean = false,
    val isFavorite: Boolean = false,
    val tags: String = "", // comma-separated
    val colorLabel: String? = null
)
