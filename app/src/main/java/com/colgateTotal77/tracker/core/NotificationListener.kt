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
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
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
            "com.ftband.mono" -> scope.launch { parseMonobank(sbn.notification) }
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

    private val currencySymbols = Currency.entries.joinToString("") { it.symbol }
    private val amountRegex = Regex("""(\d[\d\s\u00A0\u202F]*(?:\.\d+)?)\s*([$currencySymbols])""")

    private fun parseMoney(s: String): List<Pair<Double, Currency>> =
        amountRegex.findAll(s).map { m ->
            val number = m.groupValues[1].filter { it.isDigit() || it == '.' }.toDouble()
            number to Currency.entries.first { it.symbol == m.groupValues[2] }
        }.toList()

    private suspend fun parseMonobank(n: Notification) {
        val title = n.extras.getCharSequence(Notification.EXTRA_TITLE).toString()
        val text = n.extras.getCharSequence(Notification.EXTRA_TEXT).toString()
        val date = n.`when`
        val now = System.currentTimeMillis()

        val money = parseMoney(title)

        val (amount, currency) = money.firstOrNull() ?: return
        val rate = money.getOrNull(1)?.first
        val fromCurrency: Currency = when {
            text.contains("доларов", ignoreCase = true) -> Currency.USD
            text.contains("євров", ignoreCase = true) -> Currency.EUR
            else -> Currency.UAH
        }

        when (n.channelId) {
            "charge_off" -> {
                app.expenseDao.insert(
                    ExpenseEntity(
                        amountMinor = (amount * 100).roundToLong(),
                        currency = currency,
                        currencyChangeRate = app.overviewPreferencesRepository.exchangeRateFlow.first().exchangeRatesMap[currency]
                            ?: 1.0,
                        status = ExpenseStatus.DRAFT,
                        source = ExpenseSource.NOTIFICATION,
                        date = date,
                        createdAt = now,
                        updatedAt = now
                    )
                )
            }

            "refill" -> {
                app.incomeDao.insert(
                    IncomeEntity(
                        amountMinor = (amount * 100).roundToLong(),
                        currency = currency,
                        date = date,
                        createdAt = now,
                        updatedAt = now
                    )
                )
            }

            "transfer_in" -> {
                if (rate == null) return

                val fromAmount = if (currency == Currency.UAH) amount / rate else amount * rate

                app.exchangeDao.insert(
                    ExchangeEntity(
                        fromAmountMinor = (fromAmount * 100).roundToLong(),
                        fromCurrency = fromCurrency,
                        toAmountMinor = (amount * 100).roundToLong(),
                        toCurrency = currency,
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