package com.colgateTotal77.tracker.screens.overview

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.colgateTotal77.tracker.R
import com.colgateTotal77.tracker.core.database.market.MarketChoice
import com.colgateTotal77.tracker.core.database.market.MarketEntity
import com.colgateTotal77.tracker.core.enums.Currency
import com.colgateTotal77.tracker.core.enums.OperationId
import com.colgateTotal77.tracker.core.enums.OperationType
import com.colgateTotal77.tracker.core.enums.TimeRange
import com.colgateTotal77.tracker.core.formatMoney
import com.colgateTotal77.tracker.core.ui.EmptyState
import com.colgateTotal77.tracker.core.ui.theme.LocalDimensions
import com.colgateTotal77.tracker.screens.operations.Camera.Camera
import com.colgateTotal77.tracker.screens.operations.Expense.AddMarketNameModal
import com.colgateTotal77.tracker.screens.operations.OperationsViewModel
import com.colgateTotal77.tracker.screens.products.products.ProductsViewModel
import com.colgateTotal77.tracker.screens.settings.Settings
import java.time.LocalDate

fun calculateBudget(
    exchangeRatesMap: Map<Currency, Double>,
    balances: Map<Currency, Long>
): Double {
    return (
            (balances[Currency.UAH] ?: 0L).toDouble() +
                    (balances[Currency.USD] ?: 0L) * (exchangeRatesMap[Currency.USD] ?: 1.0) +
                    (balances[Currency.EUR] ?: 0L) * (exchangeRatesMap[Currency.EUR] ?: 1.0)
            )
}

@Composable
fun Overview(
    changeTab: (index: Int) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: OverviewViewModel = viewModel(factory = OverviewViewModel.Factory),
) {
    var isSettingsOpen by rememberSaveable { mutableStateOf(false) }
    if (isSettingsOpen) {
        Settings(modifier = modifier, onBack = { isSettingsOpen = false })
        return
    }

    val dimensions = LocalDimensions.current

    val operations by viewModel.recentOperations.collectAsStateWithLifecycle()
    val progressState by viewModel.progressBarState.collectAsStateWithLifecycle()
    val exchangeRates by viewModel.exchangeRates.collectAsStateWithLifecycle()
    val topCategoryBySpending by viewModel.topCategoryBySpending.collectAsStateWithLifecycle()

    val balances by viewModel.balances.collectAsStateWithLifecycle()
    var isAdjustBalanceModalOpen by remember { mutableStateOf(false) }
    var isProgressBarModalOpen by remember { mutableStateOf(false) }
    var isCameraOpen by remember { mutableStateOf(false) }
    val scrollState = rememberScrollState()

    val operationsViewModel: OperationsViewModel = viewModel(factory = OperationsViewModel.Factory)
    val productsViewModel: ProductsViewModel = viewModel(factory = ProductsViewModel.Factory)

    var isAddMarketNameModalOpen by remember { mutableStateOf(false) }
    var marketToName by remember { mutableStateOf<MarketEntity?>(null) }
    val markets by operationsViewModel.marketsFlow.collectAsStateWithLifecycle()

    val includedCurrencies = listOf(Currency.USD, Currency.EUR)
        .filter { (balances[it] ?: 0L) != 0L }
        .joinToString("/") { it.code }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(dimensions.screenPadding),
        verticalArrangement = Arrangement.spacedBy(dimensions.spacingMedium),
    ) {
        AvailableMoney(
            formatMoney(calculateBudget(exchangeRates.exchangeRatesMap, balances)),
            includedCurrencies,
            { isSettingsOpen = true },
            { isAdjustBalanceModalOpen = true }
        )

        Progress(
            progressState = progressState,
            onLongPress = { isProgressBarModalOpen = true }
        )

        TopSpendingByCategory(
            topCategoryBySpending = topCategoryBySpending,
            onCategory = { category ->
                productsViewModel.onFiltersChanged(
                    productsViewModel.filters.value.copy(
                        categories = setOf(
                            category
                        )
                    )
                )

                val today = LocalDate.now()
                productsViewModel.onTimeRangeChanged(
                    TimeRange(
                        today.withDayOfMonth(1),
                        today.plusMonths(1).minusDays(1)
                    )
                )

                productsViewModel.onExpendedIdChanged(null)
                changeTab(2)
            }
        )

        if (operations.isEmpty()) {
            EmptyState(
                stringResource(R.string.no_operations_yet),
                stringResource(R.string.add_first_operation),
                Modifier
                    .padding(horizontal = dimensions.screenHorizontalPadding)
                    .padding(top = OutlinedTextFieldDefaults.MinHeight + dimensions.spacingMedium),
            )
        } else {
            RecentOperations(
                operations = operations,
                onOperation = { operationId ->
                    operationsViewModel.onExpendedIdChanged(operationId)
                    changeTab(1)
                },
                onQrCode = { isCameraOpen = true }
            )
        }

        if (isAdjustBalanceModalOpen) {
            AdjustBalanceModal(
                balances = balances,
                onDismiss = { isAdjustBalanceModalOpen = false },
                onAdd = { adjustments ->
                    viewModel.insertBalanceAdjustments(adjustments)
                    isAdjustBalanceModalOpen = false
                },
            )
        }

        if (isProgressBarModalOpen) {
            ProgressBarModal(
                settings = progressState.settings,
                onDismiss = { isProgressBarModalOpen = false },
                onProgressBarPreferences = { settings ->
                    isProgressBarModalOpen = false
                    viewModel.updateProgressBarPreferences(settings)
                },
            )
        }

        if (isAddMarketNameModalOpen) {
            AddMarketNameModal(
                markets = markets,
                onDismiss = {
                    marketToName = null
                    isAddMarketNameModalOpen = false
                },
                onSave = { choice ->
                    when (choice) {
                        is MarketChoice.Existing -> operationsViewModel.mergeMarket(
                            marketToName!!.id,
                            choice.market
                        )

                        is MarketChoice.New -> operationsViewModel.renameMarket(
                            marketToName!!.copy(
                                name = choice.name.trim()
                            )
                        )

                        else -> Unit
                    }
                    marketToName = null
                    isAddMarketNameModalOpen = false
                }
            )
        }
    }

    if (isCameraOpen) {
        Dialog(
            onDismissRequest = { isCameraOpen = false },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black),
            ) {
                Camera(
                    onAdd = { expense ->
                        operationsViewModel.addExpense(expense) { id, market ->
                            operationsViewModel.onExpendedIdChanged(
                                OperationId(
                                    id = id,
                                    type = OperationType.EXPENSE
                                )
                            )

                            isCameraOpen = false

                            if (market != null && market.name.isNullOrBlank()) {
                                marketToName = market
                                isAddMarketNameModalOpen = true
                            }
                        }
                    },
                    onClose = { isCameraOpen = false },
                )
            }
        }
    }
}

