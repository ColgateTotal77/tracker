package com.colgateTotal77.tracker.core.database.product

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Index

@Entity(
    tableName = "products",
    indices = [Index(value = ["normalizedName"], unique = true)]
)
data class ProductEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val normalizedName: String,
    val alias: String,
    val lastPrice: Long,
    @ColumnInfo(defaultValue = "-1")
    val lastBought: Long = -1,
    val isArchived: Boolean = false,
    val createdAt: Long,
    val updatedAt: Long
)

sealed interface ProductChoice {
    data class Existing(val product: ProductEntity) : ProductChoice
    data class New(val alias: String) : ProductChoice
}

data class ProductFromQuery(
    @Embedded val product: ProductEntity,
    val purchaseCount: Int,
    val spentMinor: Long
)