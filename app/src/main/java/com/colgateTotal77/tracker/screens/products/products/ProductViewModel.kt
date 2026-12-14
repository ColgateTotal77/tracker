package com.colgateTotal77.tracker.screens.products.products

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


class ProductsViewModel(
    private val database: AppDatabase,
    private val classifier: ProductClassifier,
): ViewModel() {
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _sortBy = MutableStateFlow(ProductSort.PURCHASE_COUNT_DESC)
    val sortBy: StateFlow<ProductSort> = _sortBy.asStateFlow()

    private val _filters = MutableStateFlow(ProductFilters())
    val filters: StateFlow<ProductFilters> = _filters.asStateFlow()

    private val _timeRange = MutableStateFlow(TimeRange(null, null))
    val timeRange: StateFlow<TimeRange> = _timeRange.asStateFlow()

    private val _expendedId = MutableStateFlow<Int?>(null)
    val expendedId: StateFlow<Int?> = _expendedId.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val productFlow: Flow<PagingData<ProductFromQuery>> = combine(
        _searchQuery, _sortBy, _filters, _timeRange,
    ) { query, sort, filters, range ->
        Pager(
            config = PagingConfig(pageSize = 20),
            pagingSourceFactory = {
                database.productDao().query(
                    query = query,
                    sortBy = sort,
                    startTime = range.start?.startMillis(),
                    endTime = range.end?.endMillis(),
                    minPrice = filters.minPrice,
                    maxPrice = filters.maxPrice,
                    marketIds = filters.marketIds.toList().ifEmpty { null },
                    categories = filters.categories.toList().ifEmpty { null },
                )
            }
        ).flow
    }.flatMapLatest { it }.cachedIn(viewModelScope)

    fun onSearchQueryChanged(query: String) {
        _searchQuery.value = query
    }

    fun onSortChanged(sort: ProductSort) {
        _sortBy.value = sort
    }

    fun onFiltersChanged(filters: ProductFilters) {
        _filters.value = filters
    }

    fun onTimeRangeChanged(timeRange: TimeRange) {
        _timeRange.value = timeRange
    }

    fun onExpendedIdChanged(expendedId: Int?) {
        _expendedId.value = expendedId
    }

    suspend fun getOrCreateProduct(product: ProductEntity): Int {
        val normalized = ProductNameNormalizer.normalize(product.displayName)
        val productAliasDao = database.productAliasDao()
        val productDao = database.productDao()

        productAliasDao.getProductIdByNormalizedName(normalized)?.let { id ->
            productDao.restoreById(id)
            return id
        }

        val id = productDao.insert(product).toInt()
        productAliasDao.insertIgnore(
            ProductAliasEntity(
                normalizedName = normalized,
                productId = id,
                alias = product.displayName
            )
        )
        return id
    }

    fun insertProduct(product: ProductEntity) {
        launchWithToast(R.string.toast_save_product_failed) {
            val restored = database.withTransaction {
                val productDao = database.productDao()
                val existingId = database.productAliasDao().getProductIdByNormalizedName(ProductNameNormalizer.normalize(product.displayName))
                if (existingId != null) {
                    val existingProduct = productDao.getById(existingId)
                    if (!existingProduct.isArchived) throw ToastFailure(R.string.toast_duplicate_product)
                }

                product.category = classifier.classify(product.displayName)
                getOrCreateProduct(product)
                true
            }
            if (restored) withContext(Dispatchers.Main) { AppToast.show(R.string.toast_product_restored) }
        }
    }

    fun updateProduct(product: ProductEntity) {
        launchWithToast(R.string.toast_save_product_failed) {
            database.productDao().update(product)
        }
    }

    fun deleteProductById(id: Int) {
        launchWithToast(R.string.toast_delete_product_failed, R.string.toast_product_deleted) {
            val productDao = database.productDao()
            if (productDao.existsExpenseProductsForProductId(id)) productDao.archiveById(id)
            else productDao.deleteById(id)
        }
    }

    fun getProductHistoryFlow(id: Int): Flow<List<PricePoint>> {
        return database.productDao().getHistoryById(id)
    }

    val marketsFlow: StateFlow<List<MarketEntity>> = database.marketDao().getAll()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    suspend fun getProductPosition(
        id: Int,
    ): Int? {
        val filters = filters.value
        val timeRange = timeRange.value

        return database.productDao().getPosition(
            id,
            searchQuery.value,
            sortBy.value,
            startTime = timeRange.start?.startMillis(),
            endTime = timeRange.end?.endMillis(),
            minPrice = filters.minPrice,
            maxPrice = filters.maxPrice,
            marketIds = filters.marketIds.toList().ifEmpty { null },
        )
    }


    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val application = (this[APPLICATION_KEY] as TrackerApplication)
                ProductsViewModel(
                    application.database,
                    classifier = application.productClassifier,
                )
            }
        }
    }
}