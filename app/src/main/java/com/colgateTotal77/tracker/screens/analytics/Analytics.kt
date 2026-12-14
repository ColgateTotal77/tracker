package com.colgateTotal77.tracker.screens.analytics

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import com.colgateTotal77.tracker.screens.overview.OverviewViewModel
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.colgateTotal77.tracker.core.ui.DateRangeSelector
import com.colgateTotal77.tracker.core.ui.theme.LocalDimensions
import com.colgateTotal77.tracker.screens.operations.OperationsViewModel

@Composable
fun Analytics(
    changeTab: (index: Int) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: AnalyticsViewModel = viewModel(factory = AnalyticsViewModel.Factory),
) {
    val dimensions = LocalDimensions.current

    val operationsViewModel: OperationsViewModel = viewModel(factory = OperationsViewModel.Factory)
    val overviewViewModel: OverviewViewModel = viewModel(factory = OverviewViewModel.Factory)

    val progressState by overviewViewModel.progressBarState.collectAsStateWithLifecycle()
    val barChartDailyData by viewModel.barChartDailyData.collectAsStateWithLifecycle()
    val timeRange by viewModel.timeRange.collectAsStateWithLifecycle()

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(dimensions.screenPadding),
        verticalArrangement = Arrangement.spacedBy(dimensions.spacingMedium),
    ) {
        DateRangeSelector(
            timeRange = timeRange,
            onTimeRangeChange = { viewModel.onTimeRangeChanged(it) },
        )

        SpendingBarChart(
            data = barChartDailyData,
            monthlyTarget = progressState.settings.target / 100.0,
            onBarLongPress = { timeRange ->
                operationsViewModel.onTimeRangeChanged(timeRange)
                operationsViewModel.onExpendedIdChanged(null)
                changeTab(1)
            }
        )
    }

}

