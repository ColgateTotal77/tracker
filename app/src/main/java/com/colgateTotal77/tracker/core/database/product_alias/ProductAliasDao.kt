package com.colgateTotal77.tracker.core.database.product_alias

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.colgateTotal77.tracker.core.database.product.ProductEntity
import com.colgateTotal77.tracker.core.enums.Category
import com.colgateTotal77.tracker.core.enums.PackageUnit
import com.colgateTotal77.tracker.core.scoreSimilarity
import com.colgateTotal77.tracker.screens.operations.Camera.fiscal.FiscalItem

@Dao
interface ProductAliasDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnore(alias: ProductAliasEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAllRaw(products: List<ProductAliasEntity>): List<Long>

    data class AliasCandidate(
        val productId: Int,
        val alias: String,
    )

    @Query("""
        SELECT pa.productId, pa.alias
        FROM product_aliases pa
        JOIN products p ON p.id = pa.productId
        WHERE p.packageUnit IS :packageUnit AND p.packageAmount IS :packageAmount AND p.category IS :category
    """)
    suspend fun getCandidates(packageUnit: PackageUnit?, packageAmount: Int?, category: Category?): List<AliasCandidate>

    suspend fun findMatch(packageUnit: PackageUnit?, packageAmount: Int?, category: Category, name: String): Int? {
        val candidates = getCandidates(packageUnit, packageAmount, category)

        return candidates
            .map { c ->
                val score = scoreSimilarity(name, c.alias)
                c.productId to score
            }
            .maxByOrNull { it.second }
            ?.takeIf { it.second >= 0.95 }
            ?.first
    }

    @Query("SELECT productId FROM `product_aliases` WHERE normalizedName = :normalizedName LIMIT 1")
    suspend fun getProductIdByNormalizedName(normalizedName: String): Int?

}