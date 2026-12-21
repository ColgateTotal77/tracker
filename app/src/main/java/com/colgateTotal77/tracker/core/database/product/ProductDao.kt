package com.colgateTotal77.tracker.core.database.product

import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import androidx.paging.PagingSource
import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Transaction
import com.colgateTotal77.tracker.core.ProductNameNormalizer
import com.colgateTotal77.tracker.core.database.product_alias.ProductAliasEntity
import com.colgateTotal77.tracker.core.enums.Category
import com.colgateTotal77.tracker.core.enums.ProductSort
import kotlinx.coroutines.flow.Flow

@Dao
interface ProductDao {
    @Query("""
        SELECT * FROM (
            SELECT 
                p.id, 
                p.displayName,
                p.packageUnit,
                p.packageAmount,
                p.isWeighted,
                p.category,
                p.lastPrice,
                p.lastBought,
                p.isArchived, 
                p.createdAt, 
                p.updatedAt,
                COALESCE(SUM(ep.quantity), 0) AS purchaseCount,
                COALESCE(SUM((ep.quantity * ep.unitPriceMinor) / 1000), 0) AS spentMinor
            FROM products p
            JOIN expense_products ep ON ep.productId = p.id 
            JOIN expenses e ON e.id = ep.expenseId 
            WHERE p.isArchived = 0 
                AND (:query = '' OR p.displayName LIKE '%' || :query || '%')
                AND (:startTime IS NULL OR e.date >= :startTime)
                AND (:endTime IS NULL OR e.date <= :endTime)
                AND (:marketIds IS NULL OR e.marketId IN (:marketIds))
                AND (:categories IS NULL OR p.category IN (:categories))
            GROUP BY p.id
        )
        WHERE (:minPrice IS NULL OR lastPrice >= :minPrice)
            AND (:maxPrice IS NULL OR lastPrice <= :maxPrice)
        ORDER BY
            CASE :sortBy
                WHEN 'LAST_PRICE_ASC'      THEN  lastPrice
                WHEN 'LAST_PRICE_DESC'     THEN -lastPrice
                WHEN 'PURCHASE_COUNT_ASC'  THEN  purchaseCount
                WHEN 'PURCHASE_COUNT_DESC' THEN -purchaseCount
                WHEN 'SPENT_COUNT_ASC'     THEN  spentMinor
                WHEN 'SPENT_COUNT_DESC'    THEN -spentMinor
                ELSE 0
            END ASC,
            lastBought DESC,
            id ASC
    """)
    fun query(
        query: String,
        sortBy: ProductSort,
        startTime: Long?,
        endTime: Long?,
        minPrice: Long? = null,
        maxPrice: Long? = null,
        marketIds: List<Int>? = null,
        categories: List<Category>? = null,
    ): PagingSource<Int, ProductFromQuery>

    @Query("SELECT * FROM products WHERE isArchived = 0 ORDER BY updatedAt DESC")
    fun getAllActive(): Flow<List<ProductEntity>>

    @Query("SELECT * FROM products WHERE id = :id")
    suspend fun getById(id: Int): ProductEntity

    @Insert
    suspend fun insert(product: ProductEntity): Long

    @Update(onConflict = OnConflictStrategy.IGNORE)
    suspend fun update(product: ProductEntity)


    @Query("SELECT EXISTS(SELECT 1 FROM expense_products WHERE productId = :id)")
    suspend fun existsExpenseProductsForProductId(id: Int): Boolean

    @Query("UPDATE products SET isArchived = 1 WHERE id = :id")
    suspend fun archiveById(id: Int)

    @Query("UPDATE products SET isArchived = 0 WHERE id = :id")
    suspend fun restoreById(id: Int)

    @Query("DELETE FROM `expenses` WHERE id = :id")
    suspend fun deleteById(id: Int)

    @Query("UPDATE products SET displayName = :displayName WHERE id = :id")
    suspend fun updateDisplayNameById(id: Int, displayName: String)

    @Query("""
        WITH filteredExpenses AS (
            SELECT 
                p.id,
                p.lastPrice,
                p.lastBought,
                COALESCE(SUM(ep.quantity), 0) AS purchaseCount,
                COALESCE(SUM((ep.quantity * ep.unitPriceMinor) / 1000), 0) AS spentMinor
            FROM products p
            JOIN expense_products ep ON ep.productId = p.id 
            JOIN expenses e ON e.id = ep.expenseId 
            WHERE p.isArchived = 0 
                AND (:query = '' OR p.displayName LIKE '%' || :query || '%')
                AND (:startTime IS NULL OR e.date >= :startTime)
                AND (:endTime IS NULL OR e.date <= :endTime)
                AND (:marketIds IS NULL OR e.marketId IN (:marketIds))
            GROUP BY p.id
        ),
        sortedExpenses AS (
            SELECT *,
                CASE :sortBy
                    WHEN 'LAST_PRICE_ASC'      THEN  lastPrice
                    WHEN 'LAST_PRICE_DESC'     THEN -lastPrice
                    WHEN 'PURCHASE_COUNT_ASC'  THEN  purchaseCount
                    WHEN 'PURCHASE_COUNT_DESC' THEN -purchaseCount
                    WHEN 'SPENT_COUNT_ASC'     THEN  spentMinor
                    WHEN 'SPENT_COUNT_DESC'    THEN -spentMinor
                    ELSE 0
                END AS sortKey
                FROM filteredExpenses
                WHERE (:minPrice IS NULL OR lastPrice >= :minPrice)
                    AND (:maxPrice IS NULL OR lastPrice <= :maxPrice)
        )
        SELECT (
            SELECT COUNT(*) FROM sortedExpenses se1
            WHERE se1.sortKey < se2.sortKey
                OR (se1.sortKey = se2.sortKey AND se1.lastBought > se2.lastBought)
                OR (se1.sortKey = se2.sortKey AND se1.lastBought = se2.lastBought AND se1.purchaseCount < se2.purchaseCount)
                OR (se1.sortKey = se2.sortKey AND se1.lastBought = se2.lastBought AND se1.purchaseCount = se2.purchaseCount AND se1.id < se2.id)
        )    
        FROM sortedExpenses se2
        WHERE se2.id = :id
    """)
    suspend fun getPosition(
        id: Int,
        query: String,
        sortBy: ProductSort,
        startTime: Long?,
        endTime: Long?,
        minPrice: Long? = null,
        maxPrice: Long? = null,
        marketIds: List<Int>? = null,
    ): Int?

    data class PricePoint(
        val unitPriceMinor: Long,
        val quantity: Int,
        val date: Long
    )

    @Query("""
        SELECT ep.unitPriceMinor, e.date, ep.quantity
        FROM expense_products ep
        JOIN expenses e ON e.id = ep.expenseId  
        WHERE productId = :id 
        ORDER BY e.date ASC
    """)
    fun getHistoryById(id: Int): Flow<List<PricePoint>>

    data class CategoryFromQuery(
        val category: Category,
        val spentMinor: Long
    )

    @Query("""
        SELECT 
            p.category,
            CAST(SUM(ep.quantity * ep.unitPriceMinor * e.currencyChangeRate) / 1000 AS INTEGER) AS spentMinor
        FROM expense_products ep
        JOIN products p ON p.id = ep.productId
        JOIN expenses e ON e.id = ep.expenseId
        WHERE e.date BETWEEN :startTime AND :endTime
        GROUP BY p.category
        ORDER BY spentMinor DESC
        LIMIT 3
    """)
    fun getTopCategoryBySpending(startTime: Long, endTime: Long): Flow<List<CategoryFromQuery>>

    data class CategoriesForDonut(
        val category: Category,
        val spentMinor: Long,
        val previous: Long?
    )

    @Query("""
        SELECT 
            p.category,
            CAST(
                SUM(CASE WHEN :startTime IS NOT NULL AND :endTime IS NOT NULL AND e.date BETWEEN :startTime AND :endTime 
                    THEN (ep.quantity * ep.unitPriceMinor * e.currencyChangeRate)
                    ELSE 0 END) / 1000
                AS INTEGER
            ) AS spentMinor,
            CAST(
                SUM(CASE WHEN :previousStartDate IS NOT NULL AND :previousEndDate IS NOT NULL AND e.date BETWEEN :previousStartDate AND :previousEndDate 
                    THEN ep.quantity * ep.unitPriceMinor * e.currencyChangeRate 
                    ELSE 0 END) / 1000 
                AS INTEGER
            ) AS previous
        FROM expense_products ep
        JOIN products p ON p.id = ep.productId
        JOIN expenses e ON e.id = ep.expenseId
        WHERE (:startTime IS NULL OR :endTime IS NULL) OR e.date BETWEEN :previousStartDate AND :endTime 
        GROUP BY p.category
        HAVING spentMinor > 0
        ORDER BY spentMinor DESC
    """)
    fun getCategoriesForDonut(
        startTime: Long?,
        endTime: Long?,
        previousStartDate: Long?,
        previousEndDate: Long?
    ): Flow<List<CategoriesForDonut>>
}