package com.colgateTotal77.tracker.screens.overview

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.room.withTransaction
import com.colgateTotal77.tracker.TrackerApplication
import com.colgateTotal77.tracker.R
import com.colgateTotal77.tracker.core.ui.launchWithToast
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import com.colgateTotal77.tracker.core.database.AppDatabase
import com.colgateTotal77.tracker.core.database.expense.ExpenseDao.CurrencyBalance
import com.colgateTotal77.tracker.core.database.income.IncomeEntity
import com.colgateTotal77.tracker.core.enums.DateSwitchers
import com.colgateTotal77.tracker.core.enums.IncomeType
import com.colgateTotal77.tracker.core.enums.endMillis
import com.colgateTotal77.tracker.core.enums.getEndDate
import com.colgateTotal77.tracker.core.enums.startMillis
import com.colgateTotal77.tracker.core.enums.getStartDate
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.combine
import java.time.LocalDate

class OverviewViewModel(
    private val database: AppDatabase,
    private val preferencesRepository: OverviewPreferences,
) : ViewModel() {

    val recentOperations = database.operationDao().getRecent()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList(),
        )

    val progressBarState: StateFlow<ProgressState> = run {
        val today = LocalDate.now()
        val monthStart = today.withDayOfMonth(1)

        val currentSpending = database.expenseDao().getSpending(
            monthStart.startMillis(),
            today.endMillis(),
        )
        val previousMonthSpending = database.expenseDao().getSpending(
            monthStart.minusMonths(1).startMillis(),
            today.minusMonths(1).endMillis(),
        )

        combine(
            preferencesRepository.progressBarSettingsFlow,
            currentSpending,
            previousMonthSpending,
        ) { settings, currentSpending, previousMonthSpending ->
            ProgressState(
                settings = settings,
                currentSpending = currentSpending,
                previousMonthSpending = previousMonthSpending,
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = ProgressState(),
        )
    }

    val topCategoryBySpending = database.productDao()
        .getTopCategoryBySpending(
            DateSwitchers.Month.getStartDate().startMillis(),
            DateSwitchers.Month.getEndDate().endMillis(),
        )
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList(),
        )

    fun updateProgressBarPreferences(settings: ProgressBarPreferences) {
        launchWithToast(R.string.toast_save_settings_failed) {
            preferencesRepository.updateProgressBarPreferences(settings)
        }
    }

    val exchangeRates = preferencesRepository.exchangeRateFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ExchangeRatesPreferences(),
    )

    val balances = database.operationDao().getBalance().map { balances ->
        balances.associate { it.currency to it.amountMinor }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyMap(),
    )

    fun insertBalanceAdjustments(adjustments: List<CurrencyBalance>) {
        launchWithToast(R.string.toast_save_balance_failed) {
            val now = System.currentTimeMillis()
            database.withTransaction {
                adjustments.forEach { item ->
                    database.incomeDao().insert(
                        IncomeEntity(
                            amountMinor = item.amountMinor,
                            currency = item.currency,
                            note = "",
                            type = IncomeType.BALANCE_ADJUSTMENT,
                            date = now,
                            createdAt = now,
                            updatedAt = now,
                        )
                    )
                }
            }
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val application = (this[APPLICATION_KEY] as TrackerApplication)
                OverviewViewModel(
                    application.database,
                    application.overviewPreferencesRepository,
                )
            }
        }
    }
}