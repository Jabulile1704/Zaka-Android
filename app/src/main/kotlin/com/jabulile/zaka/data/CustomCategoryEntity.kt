package com.jabulile.zaka.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * A category the person named. Only the name is kept: expenses and budgets
 * already store it in their own rows as `custom:` and the name, so this table
 * is the list to offer, and a name made but not used yet stays offered.
 */
@Entity(tableName = "custom_categories")
data class CustomCategoryEntity(
    @PrimaryKey val name: String,
    val addedAtEpochMillis: Long,
)
