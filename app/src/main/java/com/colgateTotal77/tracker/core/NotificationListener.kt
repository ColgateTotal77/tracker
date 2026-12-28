package com.colgateTotal77.tracker.core

import android.app.Notification
import android.os.Build
import android.os.Bundle
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.colgateTotal77.tracker.TrackerApplication
import com.colgateTotal77.tracker.core.database.exchange.ExchangeEntity
import com.colgateTotal77.tracker.core.database.expense.ExpenseEntity
import com.colgateTotal77.tracker.core.database.income.IncomeEntity
import com.colgateTotal77.tracker.core.enums.Currency
import com.colgateTotal77.tracker.core.enums.ExpenseSource
import com.colgateTotal77.tracker.core.enums.ExpenseStatus
import com.colgateTotal77.tracker.core.enums.OperationType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import kotlin.math.roundToLong

class NotificationListener : NotificationListenerService() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val app by lazy { applicationContext as TrackerApplication }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        if (sbn.notification.flags and Notification.FLAG_GROUP_SUMMARY != 0) return
        saveToFile(sbn)
        when (sbn.packageName) {
            "com.ftband.mono" -> scope.launch {
                parseMonobank(
                    sbn.notification.extras,
                    sbn.notification.`when`
                )
            }
        }
    }

    private fun saveToFile(sbn: StatusBarNotification) {
        val notification = sbn.notification
        val json = JSONObject()
            .put("packageName", sbn.packageName)
            .put("key", sbn.key)
            .put("postTime", sbn.postTime)
            .put("when", notification.`when`)
            .put(
                "channelId",
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) notification.channelId
                else JSONObject.NULL
            )
            .put("flags", notification.flags)
            .put("category", toJsonValue(notification.category))
            .put("tickerText", toJsonValue(notification.tickerText))
            .put("extras", toJsonValue(notification.extras))

        val file = File(getExternalFilesDir(null), "bank_notifications.json")
        val saved = if (file.exists()) JSONArray(file.readText()) else JSONArray()
        file.writeText(saved.put(json).toString(2))
    }

    @Suppress("DEPRECATION")
    private fun toJsonValue(value: Any?): Any = when (value) {
        null -> JSONObject.NULL
        is Bundle -> JSONObject().apply {
            value.keySet().forEach { put(it, toJsonValue(value.get(it))) }
        }

        is Array<*> -> JSONArray(value.map(::toJsonValue))
        is Boolean, is Int, is Long -> value
        else -> value.toString()
    }

    private fun extractBetween(str: String, start: String, end: String): String? {
        val startIdx = str.indexOf(start)
        if (startIdx == -1) return null
        val valueStart = startIdx + start.length
        val endIdx = str.indexOf(end, startIndex = valueStart)
        if (endIdx == -1) return null
        return str.substring(valueStart, endIdx).trim()
    }

    private data class ParsedValues(
        val type: OperationType,
        val amount: Double,
        val rate: Double,
        val fromCurrency: Currency,
        val toCurrency: Currency? = null,
    )

    private fun extractExchange(
        title: String,
        text: String,
        to: Currency
    ): ParsedValues? {
        val amount = extractBetween(title, "👉💳", to.symbol) ?: return null
        val rate = extractBetween(title, "Курс", to.symbol) ?: return null

        val fromCurrency: Currency = when {
            text.contains("доларов", ignoreCase = true) -> Currency.USD
            text.contains("євров", ignoreCase = true) -> Currency.EUR
            else -> Currency.UAH
        }

        return ParsedValues(
            type = OperationType.EXCHANGE,
            amount = amount.toDouble(),
            rate = rate.toDouble(),
            fromCurrency = fromCurrency,
            toCurrency = to
        )
    }

    private suspend fun parseMonobank(extras: Bundle, date: Long) {
        var parsedValues: ParsedValues? = null
        val title = extras.getCharSequence(Notification.EXTRA_TITLE).toString()
        val text = extras.getCharSequence(Notification.EXTRA_TEXT).toString()

        for (currency in Currency.entries) {
            parsedValues = extractExchange(title, text, currency)
            if (parsedValues != null) break
        }
        if (parsedValues == null) {
            for (currency in Currency.entries) {
                val expenseAmount = extractBetween(title, "👈💳", currency.symbol)
                if (expenseAmount != null) parsedValues = ParsedValues(
                    type = OperationType.EXPENSE,
                    amount = expenseAmount.toDouble(),
                    rate = 1.0,
                    fromCurrency = currency,
                )
            }
        }
        if (parsedValues == null) {
            for (currency in Currency.entries) {
                val incomeAmount = extractBetween(title, "👉💳", currency.symbol)
                if (incomeAmount != null) parsedValues = ParsedValues(
                    type = OperationType.INCOME,
                    amount = incomeAmount.toDouble(),
                    rate = 1.0,
                    fromCurrency = currency,
                )
            }
        }

        if (parsedValues == null) return

        val now = System.currentTimeMillis()

        when (parsedValues.type) {
            OperationType.EXPENSE -> {
                app.expenseDao.insert(
                    ExpenseEntity(
                        amountMinor = (parsedValues.amount * 100).roundToLong(),
                        currency = parsedValues.fromCurrency,
                        currencyChangeRate = parsedValues.rate,
                        status = ExpenseStatus.DRAFT,
                        source = ExpenseSource.NOTIFICATION,
                        date = date,
                        createdAt = now,
                        updatedAt = now
                    )
                )
            }

            OperationType.INCOME -> {
                app.incomeDao.insert(
                    IncomeEntity(
                        amountMinor = (parsedValues.amount * 100).roundToLong(),
                        currency = parsedValues.fromCurrency,
                        date = date,
                        createdAt = now,
                        updatedAt = now
                    )
                )
            }

            OperationType.EXCHANGE -> {
                app.exchangeDao.insert(
                    ExchangeEntity(
                        fromAmountMinor = (parsedValues.amount / parsedValues.rate * 100).roundToLong(),
                        fromCurrency = parsedValues.fromCurrency,
                        toAmountMinor = (parsedValues.amount * 100).roundToLong(),
                        toCurrency = parsedValues.toCurrency!!,
                        date = date,
                        createdAt = now,
                        updatedAt = now,
                    )
                )
            }
        }
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }
}