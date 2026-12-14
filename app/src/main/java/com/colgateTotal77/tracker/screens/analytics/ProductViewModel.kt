package com.colgateTotal77.tracker.screens.analytics

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.paging.cachedIn
import com.colgateTotal77.tracker.TrackerApplication
import com.colgateTotal77.tracker.core.database.AppDatabase
import com.colgateTotal77.tracker.core.database.market.MarketEntity
import com.colgateTotal77.tracker.core.database.product.ProductEntity
import com.colgateTotal77.tracker.core.database.product.ProductFromQuery
import com.colgateTotal77.tracker.core.enums.ProductSort
import com.colgateTotal77.tracker.core.enums.startMillis
import com.colgateTotal77.tracker.core.enums.endMillis
import com.colgateTotal77.tracker.R
import com.colgateTotal77.tracker.core.ui.AppToast
import com.colgateTotal77.tracker.core.ui.ToastFailure
import com.colgateTotal77.tracker.core.ui.launchWithToast
import androidx.room.withTransaction
import com.colgateTotal77.tracker.core.ProductClassifier
import com.colgateTotal77.tracker.core.ProductNameNormalizer
import com.colgateTotal77.tracker.core.database.product.ProductDao.PricePoint
import com.colgateTotal77.tracker.core.database.product_alias.ProductAliasEntity
import com.colgateTotal77.tracker.core.enums.OperationId
import com.colgateTotal77.tracker.core.enums.OperationType
import com.colgateTotal77.tracker.core.enums.TimeRange
import com.colgateTotal77.tracker.core.ui.vico.DailySum
import com.colgateTotal77.tracker.screens.products.products.ProductFilters
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlin.collections.ifEmpty


class AnalyticsViewModel(
    private val database: AppDatabase,
): ViewModel() {
    private val _timeRange = MutableStateFlow(TimeRange(null, null))
    val timeRange: StateFlow<TimeRange> = _timeRange.asStateFlow()

    fun onTimeRangeChanged(timeRange: TimeRange) {
        _timeRange.value = timeRange
    }

    val barChartDailyData: StateFlow<List<DailySum>> = database.expenseDao().getDailySumsFlow().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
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