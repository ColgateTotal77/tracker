package com.colgateTotal77.tracker.screens.operations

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
import androidx.paging.map
import androidx.room.withTransaction
import com.colgateTotal77.tracker.R
import com.colgateTotal77.tracker.TrackerApplication
import com.colgateTotal77.tracker.core.ProductClassifier
import com.colgateTotal77.tracker.core.ProductNameNormalizer
import com.colgateTotal77.tracker.core.database.AppDatabase
import com.colgateTotal77.tracker.core.database.exchange.ExchangeEntity
import com.colgateTotal77.tracker.core.database.expense.ExpenseDraft
import com.colgateTotal77.tracker.core.database.expense.ExpenseEntity
import com.colgateTotal77.tracker.core.database.expense_product.ExpenseProductDraft
import com.colgateTotal77.tracker.core.database.expense_product.ExpenseProductEntity
import com.colgateTotal77.tracker.core.database.income.IncomeEntity
import com.colgateTotal77.tracker.core.database.market.MarketChoice
import com.colgateTotal77.tracker.core.database.market.MarketEntity
import com.colgateTotal77.tracker.core.database.market_tins.MarketTinEntity
import com.colgateTotal77.tracker.core.database.operation.OperationWithDetails
import com.colgateTotal77.tracker.core.database.product.ProductChoice
import com.colgateTotal77.tracker.core.database.product.ProductEntity
import com.colgateTotal77.tracker.core.database.product_alias.ProductAliasEntity
import com.colgateTotal77.tracker.core.enums.Currency
import com.colgateTotal77.tracker.core.enums.ExpenseSource
import com.colgateTotal77.tracker.core.enums.ExpenseStatus
import com.colgateTotal77.tracker.core.enums.IncomeType
import com.colgateTotal77.tracker.core.enums.OperationId
import com.colgateTotal77.tracker.core.enums.OperationType
import com.colgateTotal77.tracker.core.enums.TimeRange
import com.colgateTotal77.tracker.core.enums.endMillis
import com.colgateTotal77.tracker.core.enums.getPackData
import com.colgateTotal77.tracker.core.enums.isWeight
import com.colgateTotal77.tracker.core.enums.startMillis
import com.colgateTotal77.tracker.core.ui.ToastFailure
import com.colgateTotal77.tracker.core.ui.launchWithToast
import com.colgateTotal77.tracker.screens.overview.OverviewPreferences
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

class OperationsViewModel(
    private val database: AppDatabase,
    private val classifier: ProductClassifier,
    overviewPreferencesRepository: OverviewPreferences,
) : ViewModel() {
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _filters = MutableStateFlow(OperationFilters())
    val filters: StateFlow<OperationFilters> = _filters.asStateFlow()

    private val _timeRange = MutableStateFlow(TimeRange(null, null))
    val timeRange: StateFlow<TimeRange> = _timeRange.asStateFlow()

    private val _expendedId = MutableStateFlow<OperationId?>(null)
    val expendedId: StateFlow<OperationId?> = _expendedId.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val operationsFlow: Flow<PagingData<OperationWithDetails>> = combine(
        _searchQuery,
        _filters,
        _timeRange
    ) { query, filters, timeRange ->
        Triple(query, filters, timeRange)
    }.flatMapLatest { (query, filters, timeRange) ->
        Pager(
            config = PagingConfig(
                pageSize = 20,
                enablePlaceholders = true
            ),
            pagingSourceFactory = {
                database.operationDao().query(
                    query,
                    startTime = timeRange.start?.startMillis(),
                    endTime = timeRange.end?.endMillis(),
                    minPrice = filters.minPrice,
                    maxPrice = filters.maxPrice,
                    marketIds = filters.marketIds.toList().ifEmpty { null },
                    operationTypes = filters.operations.toList().ifEmpty { null }
                )
            },
        ).flow
    }
        .map { pagingData ->
            pagingData.map { operationItem ->
                operationItem.copy(
                    expense = operationItem.expense?.let { expense ->
                        expense.copy(
                            items = expense.items.sortedByDescending { it.expenseProduct.totalMinor }
                        )
                    }
                )
            }
        }.cachedIn(viewModelScope)

    fun onSearchQueryChanged(query: String) {
        _searchQuery.value = query
    }

    fun onFiltersChanged(filters: OperationFilters) {
        _filters.value = filters
    }

    fun onTimeRangeChanged(timeRange: TimeRange) {
        _timeRange.value = timeRange
    }

    fun onExpendedIdChanged(expendedId: OperationId?) {
        _expendedId.value = expendedId
    }

    private suspend fun getMarketIdFromMarketChoice(market: MarketChoice): Int? {
        val marketDao = database.marketDao()
        val marketTinDao = database.marketTinDao()
        val now = System.currentTimeMillis()

        return when (market) {
            is MarketChoice.Existing -> {
                val current = marketDao.getById(market.market.id)
                if (current?.name != market.market.name) marketDao.update(market.market)
                market.market.id
            }

            is MarketChoice.ByTin -> {
                marketTinDao.getMarketByTin(market.tin)?.id ?: run {
                    val id =
                        marketDao.insert(MarketEntity(name = "", createdAt = now, updatedAt = now))
                            .toInt()
                    marketTinDao.insert(MarketTinEntity(tin = market.tin, marketId = id))
                    id
                }
            }

            is MarketChoice.New -> {
                val normalizedName = market.name.lowercase().trim()
                val existing = marketDao.getByNormalizedName(normalizedName)
                existing?.id ?: run {
                    val insertId = marketDao.insert(
                        MarketEntity(
                            name = market.name.trim(),
                            createdAt = now,
                            updatedAt = now
                        )
                    )
                    if (insertId != -1L) insertId.toInt()
                    else marketDao.getByNormalizedName(normalizedName)?.id
                }
            }

            is MarketChoice.None -> null
        }
    }

    fun mergeMarket(fromId: Int, toMarket: MarketEntity) {
        launchWithToast(R.string.toast_save_market_failed) {
            val marketDao = database.marketDao()

            database.withTransaction {
                database.marketTinDao().moveTins(fromId, toMarket.id)
                database.expenseDao().moveMarket(fromId, toMarket.id)
                marketDao.deleteById(fromId)

                val current = marketDao.getById(toMarket.id)
                if (current?.name != toMarket.name) marketDao.update(toMarket)
            }
        }
    }

    suspend fun getOrCreateProduct(name: String, product: ProductEntity): Int {
        val normalized = ProductNameNormalizer.normalize(name)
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
                alias = name
            )
        )
        return id
    }

    fun addExpense(expense: ExpenseDraft, onCallback: (id: Int, market: MarketEntity?) -> Unit) {
        launchWithToast(
            error = R.string.toast_save_expense_failed,
            success = R.string.toast_receipt_added.takeIf { expense.source == ExpenseSource.QR_CODE },
        ) {
            val (expenseId, marketId) = database.withTransaction {
                val now = System.currentTimeMillis()

                val marketId: Int? = getMarketIdFromMarketChoice(expense.market)

                val expenseToAdd = ExpenseEntity(
                    amountMinor = expense.amountMinor,
                    currency = expense.currency,
                    currencyChangeRate = exchangeRates.first().exchangeRatesMap[expense.currency]
                        ?: 1.0,
                    status = ExpenseStatus.DONE,
                    source = expense.source,
                    marketId = marketId,
                    fiscalId = expense.fiscalId,
                    note = expense.note,
                    date = expense.date,
                    rawFiscalPayload = expense.rawFiscalPayload,
                    createdAt = now,
                    updatedAt = now,
                )

                val expenseDao = database.expenseDao()

                var expenseId: Long?

                if (expense.source == ExpenseSource.QR_CODE) {
                    val existing = expenseDao
                        .getExistingIdFromNotifications(
                            expenseToAdd.date,
                            expenseToAdd.amountMinor,
                            expenseToAdd.currency
                        )
                    if (existing != null) {
                        val updatedRows = expenseDao.update(
                            expenseToAdd.copy(
                                id = existing.id,
                                createdAt = existing.createdAt,
                            )
                        )
                        expenseId = if (updatedRows == 0) -1L
                        else existing.id.toLong()
                    } else expenseId = database.expenseDao().insert(expenseToAdd)
                } else expenseId = database.expenseDao().insert(expenseToAdd)

                if (expenseId == -1L) {
                    if (expense.fiscalId != null) {
                        val expense =
                            database.expenseDao().getTransactionByFiscalId(expense.fiscalId);
                        onCallback(expense.id, null);
                    }
                    throw ToastFailure(R.string.toast_duplicate_receipt)
                }

                if (expense.items.isEmpty()) return@withTransaction expenseId.toInt() to marketId

                val productAliasDao = database.productAliasDao()

                expense.items.forEach { item ->
                    val normalizedName = ProductNameNormalizer.normalize(item.name)
                    val category = classifier.classify(item.name)
                    var productId =
                        item.barcode?.takeIf { it.isNotBlank() && marketId != null }
                            ?.let {
                                database.expenseProductDao().getProductIdByBarcode(it, marketId!!)
                            }
                            ?: productAliasDao.getProductIdByNormalizedName(normalizedName)
                            ?: productAliasDao.findMatch(
                                item.packageUnit,
                                item.packageAmount,
                                category,
                                item.name
                            )
                            ?: 0

                    if (productId == 0) {
                        productId = getOrCreateProduct(
                            item.name,
                            ProductEntity(
                                displayName = item.displayName,
                                packageUnit = item.packageUnit,
                                packageAmount = item.packageAmount,
                                isWeighted = item.isWeight,
                                category = category,
                                lastPrice = item.unitPriceMinor,
                                createdAt = now,
                                updatedAt = now
                            )
                        )
                    } else {
                        database.productDao().restoreById(productId)
                        productAliasDao.insertIgnore(
                            ProductAliasEntity(
                                normalizedName = normalizedName,
                                productId = productId,
                                alias = item.name
                            )
                        )
                    }

                    database.expenseProductDao().insert(
                        ExpenseProductEntity(
                            expenseId = expenseId.toInt(),
                            productId = productId,
                            quantity = item.quantity,
                            unitPriceMinor = item.unitPriceMinor,
                            totalMinor = item.totalMinor,
                            position = item.position,
                            isManuallyCreated = false,
                            barcode = item.barcode
                        )
                    )
                }

                expenseId.toInt() to marketId
            }

            val market = marketId?.let { database.marketDao().getById(it) }

            onCallback(expenseId, market)
        }
    }

    fun renameMarket(market: MarketEntity) {
        launchWithToast(R.string.toast_save_market_failed) {
            database.marketDao().update(market)
        }
    }

    fun updateExpense(expense: ExpenseEntity, market: MarketChoice) {
        launchWithToast(R.string.toast_save_expense_failed) {
            database.withTransaction {
                val marketId = getMarketIdFromMarketChoice(market)
                database.expenseDao().update(expense.copy(marketId = marketId))
            }
        }
    }

    fun deleteExpenseById(id: Int) {
        launchWithToast(R.string.toast_delete_expense_failed, R.string.toast_expense_deleted) {
            database.expenseDao().deleteById(id)
        }
    }

    val marketsFlow: StateFlow<List<MarketEntity>> = database.marketDao().getAll()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    fun addExpenseProduct(expenseProduct: ExpenseProductDraft, productChoice: ProductChoice) {
        launchWithToast(R.string.toast_save_expense_product_failed) {
            val now = System.currentTimeMillis()

            database.withTransaction {
                val productId = when (productChoice) {
                    is ProductChoice.Existing -> productChoice.product.id
                    is ProductChoice.New -> {
                        val normalizedName = ProductNameNormalizer.normalize(productChoice.alias)

                        val productAliasDao = database.productAliasDao()
                        val parsedPackage = productChoice.alias.getPackData()
                        productAliasDao.getProductIdByNormalizedName(normalizedName)
                            ?: getOrCreateProduct(
                                productChoice.alias,
                                ProductEntity(
                                    displayName = productChoice.alias.removeRange(parsedPackage.range),
                                    packageUnit = parsedPackage.unit,
                                    packageAmount = parsedPackage.amount,
                                    isWeighted = productChoice.alias.isWeight(expenseProduct.quantity),
                                    category = classifier.classify(productChoice.alias),
                                    lastPrice = expenseProduct.unitPriceMinor,
                                    createdAt = now,
                                    updatedAt = now,
                                )
                            )

                        productAliasDao.getProductIdByNormalizedName(normalizedName)
                            ?: throw ToastFailure(R.string.toast_save_expense_product_failed)
                    }
                }

                val totalMinor = expenseProduct.unitPriceMinor * (expenseProduct.quantity / 1000)

                database.expenseProductDao().insert(
                    ExpenseProductEntity(
                        expenseId = expenseProduct.expenseId,
                        productId = productId,
                        quantity = expenseProduct.quantity,
                        unitPriceMinor = expenseProduct.unitPriceMinor,
                        totalMinor = totalMinor,
                        position = expenseProduct.position,
                        isManuallyCreated = expenseProduct.isManuallyCreated
                    )
                )

                database.expenseDao().bumpAmountMinorById(expenseProduct.expenseId, totalMinor, now)
            }
        }
    }

    fun updateExpenseProduct(expenseProduct: ExpenseProductEntity, alias: String) {
        launchWithToast(R.string.toast_save_expense_product_failed) {
            database.withTransaction {
                database.expenseProductDao().update(expenseProduct)
                database.productDao().updateDisplayNameById(expenseProduct.productId, alias)
            }
        }
    }

    fun deleteExpenseProductById(id: Int) {
        launchWithToast(
            R.string.toast_delete_expense_product_failed,
            R.string.toast_expense_product_deleted
        ) {
            database.expenseProductDao().deleteById(id)
        }
    }

    val productFlow: StateFlow<List<ProductEntity>> = database.productDao().getAllActive()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    fun addIncome(amountMinor: Long, currency: Currency, date: Long, onSaved: (Int) -> Unit) {
        launchWithToast(R.string.toast_save_income_failed) {
            val now = System.currentTimeMillis()
            val id = database.incomeDao().insert(
                IncomeEntity(
                    amountMinor = amountMinor,
                    currency = currency,
                    type = IncomeType.INCOME,
                    date = date,
                    createdAt = now,
                    updatedAt = now,
                )
            )
            if (id == -1L) throw ToastFailure(R.string.toast_save_income_failed)
            onSaved(id.toInt())
        }
    }

    fun updateIncome(income: IncomeEntity) {
        launchWithToast(R.string.toast_save_income_failed) {
            database.incomeDao().update(income)
        }
    }

    fun deleteIncomeById(id: Int) {
        launchWithToast(R.string.toast_delete_income_failed, R.string.toast_income_deleted) {
            database.incomeDao().deleteById(id)
        }
    }

    fun addExchange(
        fromAmountMinor: Long,
        fromCurrency: Currency,
        toAmountMinor: Long,
        toCurrency: Currency,
        date: Long,
        onSaved: (Int) -> Unit
    ) {
        launchWithToast(R.string.toast_save_exchange_failed) {
            val now = System.currentTimeMillis()
            val id = database.exchangeDao().insert(
                ExchangeEntity(
                    fromAmountMinor = fromAmountMinor,
                    fromCurrency = fromCurrency,
                    toAmountMinor = toAmountMinor,
                    toCurrency = toCurrency,
                    date = date,
                    createdAt = now,
                    updatedAt = now,
                )
            )
            if (id == -1L) throw ToastFailure(R.string.toast_save_exchange_failed)
            onSaved(id.toInt())
        }
    }

    fun updateExchange(exchange: ExchangeEntity) {
        launchWithToast(R.string.toast_save_exchange_failed) {
            database.exchangeDao().update(exchange)
        }
    }

    fun deleteExchangeById(id: Int) {
        launchWithToast(R.string.toast_delete_exchange_failed, R.string.toast_exchange_deleted) {
            database.exchangeDao().deleteById(id)
        }
    }

    val exchangeRates = overviewPreferencesRepository.exchangeRateFlow

    suspend fun getOperationPosition(
        id: Int,
        type: OperationType,
    ): Int? {
        val filters = filters.value
        val timeRange = timeRange.value

        return database.operationDao().getPosition(
            id,
            type,
            searchQuery.value,
            startTime = timeRange.start?.startMillis(),
            endTime = timeRange.end?.endMillis(),
            minPrice = filters.minPrice,
            maxPrice = filters.maxPrice,
            marketIds = filters.marketIds.toList().ifEmpty { null },
            operationTypes = filters.operations.toList().ifEmpty { null }
        )
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val application = (this[APPLICATION_KEY] as TrackerApplication)
                OperationsViewModel(
                    application.database,
                    classifier = application.productClassifier,
                    overviewPreferencesRepository = application.overviewPreferencesRepository,
                )
            }
        }
    }
}