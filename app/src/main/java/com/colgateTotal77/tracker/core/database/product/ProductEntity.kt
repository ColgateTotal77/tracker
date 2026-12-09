package com.colgateTotal77.tracker.core.database.product

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Index
import com.colgateTotal77.tracker.core.enums.Category
import com.colgateTotal77.tracker.core.enums.PackageUnit

@Entity(tableName = "products")
data class ProductEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val displayName: String,
    val packageUnit: PackageUnit? = null,
    val packageAmount: Int? = null,
    val isWeighted: Boolean = false,
    val lastPrice: Long,
    val lastBought: Long = -1,
    val isArchived: Boolean = false,
    var category: Category = Category.OTHER,
    val createdAt: Long,
    val updatedAt: Long
)

fun ProductEntity.quantityUnit(): PackageUnit =
    if (isWeighted) packageUnit?.takeIf { it != PackageUnit.PCS } ?: PackageUnit.KG
    else PackageUnit.PCS

sealed interface ProductChoice {
    data class Existing(val product: ProductEntity) : ProductChoice
    data class New(val alias: String) : ProductChoice
}

data class ProductFromQuery(
    @Embedded val product: ProductEntity,
    val purchaseCount: Int,
    val spentMinor: Long
)