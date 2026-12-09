package com.colgateTotal77.tracker.core.database.product_alias

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Index
import androidx.room.ForeignKey
import androidx.room.ForeignKey.Companion.CASCADE
import com.colgateTotal77.tracker.core.database.product.ProductEntity

@Entity(
    tableName = "product_aliases",
    foreignKeys = [ForeignKey(ProductEntity::class, ["id"], ["productId"], onDelete = CASCADE)],
    indices = [Index("productId")]
)
data class ProductAliasEntity(
    @PrimaryKey val normalizedName: String,
    val productId: Int,
    val alias: String,
)