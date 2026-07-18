package com.example.data.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "incomes")
data class IncomeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val amount: Double,
    val incomeSource: String,
    val date: String, // yyyy-MM-dd
    val time: String, // HH:mm
    val notes: String,
    val isFavorite: Boolean = false,
    val tags: String = "", // comma-separated
    val colorLabel: String? = null
)
