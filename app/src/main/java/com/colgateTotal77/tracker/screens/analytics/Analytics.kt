package com.colgateTotal77.tracker.screens.analytics

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import com.colgateTotal77.tracker.screens.overview.OverviewViewModel
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.colgateTotal77.tracker.core.enums.TimeRange
import com.colgateTotal77.tracker.core.ui.DateRangeSelector
import com.colgateTotal77.tracker.core.ui.outerShadow
import com.colgateTotal77.tracker.core.ui.theme.LocalDimensions
import com.colgateTotal77.tracker.core.ui.theme.addPadding
import com.colgateTotal77.tracker.screens.operations.OperationsViewModel
import com.colgateTotal77.tracker.screens.products.products.ProductsViewModel
import java.time.LocalDate

@Composable
fun Analytics(
    changeTab: (index: Int) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: AnalyticsViewModel = viewModel(factory = AnalyticsViewModel.Factory),
) {
    val dimensions = LocalDimensions.current

    val operationsViewModel: OperationsViewModel = viewModel(factory = OperationsViewModel.Factory)
    val overviewViewModel: OverviewViewModel = viewModel(factory = OverviewViewModel.Factory)
    val productsViewModel: ProductsViewModel = viewModel(factory = ProductsViewModel.Factory)

    val progressState by overviewViewModel.progressBarState.collectAsStateWithLifecycle()
    val categoriesForDonut by viewModel.categoriesForDonut.collectAsStateWithLifecycle()
    val barChartDailyData by viewModel.barChartDailyData.collectAsStateWithLifecycle()
    val timeRange by viewModel.timeRange.collectAsStateWithLifecycle()

    Box(modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = dimensions.screenHorizontalPadding)
                .padding(
                    top = dimensions.searchBarHeightAndPadding,
                    bottom = dimensions.navigationBarHeightAndPadding
                ),
            verticalArrangement = Arrangement.spacedBy(dimensions.spacingMedium),
        ) {
            SpendingBarChart(
                data = barChartDailyData,
                monthlyTarget = progressState.settings.target / 100.0,
                onBarLongPress = { timeRange ->
                    operationsViewModel.onTimeRangeChanged(timeRange)
                    operationsViewModel.onExpendedIdChanged(null)
                    changeTab(1)
                }
            )

            CategoryDonutChart(
                categories = categoriesForDonut,
                onCategory = { category ->
                    productsViewModel.onFiltersChanged(
                        productsViewModel.filters.value.copy(
                            categories = setOf(category)
                        )
                    )

                    productsViewModel.onTimeRangeChanged(timeRange)

                    productsViewModel.onExpendedIdChanged(null)
                    changeTab(2)
                }
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = dimensions.screenHorizontalPadding,
                    vertical = dimensions.spacingSmall
                )
                .outerShadow(RoundedCornerShape(dimensions.cornerRadius))
                .background(
                    MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.95f),
                    RoundedCornerShape(dimensions.cornerRadius)
                )
                .height(OutlinedTextFieldDefaults.MinHeight),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            DateRangeSelector(
                timeRange = timeRange,
                onTimeRangeChange = { viewModel.onTimeRangeChanged(it) },
            )
        }
    }
}

