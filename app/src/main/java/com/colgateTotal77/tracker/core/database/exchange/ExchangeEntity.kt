package com.colgateTotal77.tracker.core.database.exchange

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.colgateTotal77.tracker.core.enums.Currency

@Entity(
    tableName = "exchanges",
    indices = [Index("date")]
)
data class ExchangeEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val fromAmountMinor: Long,
    val fromCurrency: Currency,
    val toAmountMinor: Long,
    val toCurrency: Currency,
    val note: String? = null,
    val date: Long,
    val createdAt: Long,
    val updatedAt: Long
)