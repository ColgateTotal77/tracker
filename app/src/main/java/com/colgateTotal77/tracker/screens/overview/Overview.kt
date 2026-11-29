package com.colgateTotal77.tracker.screens.overview

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.colgateTotal77.tracker.R
import com.colgateTotal77.tracker.core.enums.Currency
import com.colgateTotal77.tracker.core.enums.OperationId
import com.colgateTotal77.tracker.core.formatMoney
import com.colgateTotal77.tracker.core.ui.CardWrapper
import com.colgateTotal77.tracker.core.ui.CustomIconButton
import com.colgateTotal77.tracker.core.ui.ProgressBar
import com.colgateTotal77.tracker.core.ui.theme.LocalDimensions
import com.colgateTotal77.tracker.screens.operations.OperationsViewModel
import com.colgateTotal77.tracker.screens.settings.Settings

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

    val operationsViewModel: OperationsViewModel = viewModel(factory = OperationsViewModel.Factory)

    val dimensions = LocalDimensions.current

    val operations by viewModel.recentOperations.collectAsStateWithLifecycle()

    val progressState by viewModel.progressBarState.collectAsStateWithLifecycle()
    val barChartDailyData by viewModel.barChartDailyData.collectAsStateWithLifecycle()
    val settings = progressState.settings
    val spending = progressState.currentSpending

    val exchangeRates by viewModel.exchangeRates.collectAsStateWithLifecycle(
        initialValue = ExchangeRatesPreferences(),
    )

    val balances by viewModel.balances.collectAsStateWithLifecycle()
    var isAdjustBalanceModalOpen by remember { mutableStateOf(false) }

    val includedCurrencies = listOf(Currency.USD, Currency.EUR)
        .filter { (balances[it] ?: 0L) != 0L }
        .joinToString("/") { it.code }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(dimensions.screenPadding),
        verticalArrangement = Arrangement.spacedBy(dimensions.spacingMedium),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(modifier = Modifier.weight(1f)) {
                ProgressBar(
                    progressState = progressState,
                    label = stringResource(R.string.budget, formatMoney(spending), formatMoney(progressState.settings.target)),
                    color =
                        if (spending > progressState.settings.target) MaterialTheme.colorScheme.error
                        else MaterialTheme.colorScheme.primary,
                    updateProgressBarPreferences = { settings ->
                        viewModel.updateProgressBarPreferences(settings)
                    },
                )
            }
            CustomIconButton(onClick = { isSettingsOpen = true }) {
                Icon(
                    Icons.Default.Settings,
                    contentDescription = stringResource(R.string.tab_settings),
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
        }

        CardWrapper(
            modifier = Modifier
                .fillMaxWidth(1f / 3f)
                .aspectRatio(1f),
            contentPadding = PaddingValues(0.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(dimensions.cornerRadius))
                    .background(MaterialTheme.colorScheme.secondaryContainer)
                    .clickable { isAdjustBalanceModalOpen = true }
                    .padding(dimensions.contentPadding),
                verticalArrangement = Arrangement.spacedBy(dimensions.spacingSmall, Alignment.CenterVertically),
            ) {
                Text(
                    text = stringResource(R.string.available_balance),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                )
                Text(
                    text = formatMoney(calculateBudget(exchangeRates.exchangeRatesMap, balances)),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                )
                if (includedCurrencies.isNotEmpty()) {
                    Text(
                        text = stringResource(R.string.balance_includes, includedCurrencies),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                }
            }
        }

        SpendingBarChart(
            data = barChartDailyData,
            monthlyTarget = settings.target / 100,
            onBarLongPress = { timeRange ->
                operationsViewModel.onTimeRangeChanged(timeRange)
                operationsViewModel.onExpendedIdChanged(null)
                changeTab(1)
            }
        )

        if (operations.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(dimensions.spacingSmall),
                ) {
                    Icon(Icons.AutoMirrored.Default.ReceiptLong, contentDescription = null)
                    Text(stringResource(R.string.no_operations_yet), style = MaterialTheme.typography.bodyLarge)
                    Text(stringResource(R.string.add_first_operation))
                }
            }
        } else {
            Column(modifier = Modifier
                .border(1.dp, MaterialTheme.colorScheme.outline, shape = RoundedCornerShape(dimensions.cornerRadius))
            ) {
                operations.forEach { operation ->
                    operation.expense?.let {
                        key("${operation.operation.type}:${it.expense.id}") {
                            ExpenseCard(
                                it,
                                onClick = {
                                    operationsViewModel.onExpendedIdChanged(
                                        OperationId(
                                            id = it.expense.id,
                                            type = operation.operation.type
                                        )
                                    )
                                    changeTab(1)
                                }
                            )
                        }
                    }
                    operation.income?.let {
                        key("${operation.operation.type}:${it.id}") {
                            IncomeCard(
                                it,
                                onClick = {
                                    operationsViewModel.onExpendedIdChanged(
                                        OperationId(
                                            id = it.id,
                                            type = operation.operation.type
                                        )
                                    )
                                    changeTab(1)
                                }
                            )
                        }
                    }
                    operation.exchange?.let {
                        key("${operation.operation.type}:${it.id}") {
                            ExchangeCard(
                                it,
                                onClick = {
                                    operationsViewModel.onExpendedIdChanged(
                                        OperationId(
                                            id = it.id,
                                            type = operation.operation.type
                                        )
                                    )
                                    changeTab(1)
                                }
                            )
                        }
                    }
                }
            }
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
    }
}

