package com.example.data.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val type: String, // "expense" or "income"
    val iconName: String, // e.g. "restaurant", "commute", etc.
    val colorHex: String
)
