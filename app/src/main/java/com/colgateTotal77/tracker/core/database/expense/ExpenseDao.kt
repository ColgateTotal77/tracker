package com.colgateTotal77.tracker.core.database.expense

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.colgateTotal77.tracker.core.enums.Currency
import com.colgateTotal77.tracker.core.ui.vico.DailySum
import kotlinx.coroutines.flow.Flow

@Dao
interface ExpenseDao {
    @Query(
        """
        SELECT * FROM expenses 
        WHERE fiscalId = :fiscalId
    """
    )
    suspend fun getTransactionByFiscalId(fiscalId: String): ExpenseEntity

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(expense: ExpenseEntity): Long //for notifying user that this expense already exists

    @Update(onConflict = OnConflictStrategy.IGNORE)
    suspend fun update(expense: ExpenseEntity): Int

    @Query(
        """
        SELECT * 
        FROM expenses
        WHERE source = 'NOTIFICATION'
            AND fiscalId IS NULL
            AND currency = :currency
            AND amountMinor = :amountMinor
            AND date BETWEEN :date - 5 * 60 * 1000 AND :date + 5 * 60 * 1000
        LIMIT 1    
    """
    )
    suspend fun getExistingIdFromNotifications(
        date: Long,
        amountMinor: Long,
        currency: Currency
    ): ExpenseEntity?

    @Query("UPDATE expenses SET amountMinor = amountMinor + :additionalAmountMinor, updatedAt = :updatedAt WHERE id = :id")
    suspend fun bumpAmountMinorById(id: Int, additionalAmountMinor: Long, updatedAt: Long)

    @Query("DELETE FROM expenses WHERE id = :id")
    suspend fun deleteById(id: Int)

    data class OverviewBalances(
        val currency: Currency,
        val amountMinor: Long,
        val date: Long
    )

    @Query(
        """
        SELECT currency, SUM(amountMinor * currencyChangeRate) as amountMinor, date                                                                                        
        FROM expenses
        WHERE (:startTime IS NULL OR date >= :startTime)
            AND (:endTime IS NULL OR date <= :endTime)
        GROUP BY currency, date(date / 1000, 'unixepoch', 'localtime')
    """
    )
    fun getSpending(startTime: Long, endTime: Long): Flow<List<OverviewBalances>>

    @Query("UPDATE expenses SET marketId = :toId WHERE marketId = :fromId")
    suspend fun moveMarket(fromId: Int, toId: Int)

    @Query(
        """
        SELECT 
            date(date / 1000, 'unixepoch', 'localtime') AS day,
            SUM(amountMinor * currencyChangeRate) as amount
        FROM expenses
        GROUP BY day
    """
    )
    fun getDailySumsFlow(): Flow<List<DailySum>>
}