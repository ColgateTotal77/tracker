package com.colgateTotal77.tracker.screens.analytics

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.colgateTotal77.tracker.TrackerApplication
import com.colgateTotal77.tracker.core.database.AppDatabase
import com.colgateTotal77.tracker.core.database.product.ProductDao.CategoriesForDonut
import com.colgateTotal77.tracker.core.enums.DateSwitchers
import com.colgateTotal77.tracker.core.enums.TimeRange
import com.colgateTotal77.tracker.core.enums.endMillis
import com.colgateTotal77.tracker.core.enums.getEndDate
import com.colgateTotal77.tracker.core.enums.getStartDate
import com.colgateTotal77.tracker.core.enums.move
import com.colgateTotal77.tracker.core.enums.startMillis
import com.colgateTotal77.tracker.core.ui.vico.DailySum
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn


class AnalyticsViewModel(
    private val database: AppDatabase,
) : ViewModel() {
    private val _timeRange = MutableStateFlow(
        TimeRange(
            DateSwitchers.Month.getStartDate(),
            DateSwitchers.Month.getEndDate()
        )
    )
    val timeRange: StateFlow<TimeRange> = _timeRange.asStateFlow()

    fun onTimeRangeChanged(timeRange: TimeRange) {
        _timeRange.value = timeRange
    }

    val barChartDailyData: StateFlow<List<DailySum>> =
        database.expenseDao().getDailySumsFlow().stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    @OptIn(ExperimentalCoroutinesApi::class)
    val categoriesForDonut: StateFlow<List<CategoriesForDonut>> =
        _timeRange.flatMapLatest { range ->
            val previousRange = range.move(-1)

            database.productDao().getCategoriesForDonut(
                range.start?.startMillis(),
                range.end?.endMillis(),
                previousRange.start?.startMillis(),
                previousRange.end?.endMillis(),
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList(),
        )

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val application = (this[APPLICATION_KEY] as TrackerApplication)
                AnalyticsViewModel(
                    application.database,
                )
            }
        }
    }
}