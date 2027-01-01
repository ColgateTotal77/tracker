package com.colgateTotal77.tracker.screens.products

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.colgateTotal77.tracker.R
import com.colgateTotal77.tracker.core.enums.ProductSort
import com.colgateTotal77.tracker.core.ui.Card
import com.colgateTotal77.tracker.core.ui.DropdownOnIconButton
import com.colgateTotal77.tracker.core.ui.Toolbar
import com.colgateTotal77.tracker.core.ui.outerShadow
import com.colgateTotal77.tracker.core.ui.theme.LocalDimensions
import com.colgateTotal77.tracker.screens.operations.OperationsViewModel
import com.colgateTotal77.tracker.screens.products.markets.Markets
import com.colgateTotal77.tracker.screens.products.markets.MarketsViewModel
import com.colgateTotal77.tracker.screens.products.products.Products
import com.colgateTotal77.tracker.screens.products.products.ProductsViewModel

@Composable
fun ProductsScreen(
    selectedTab: Int,
    setSelectedTab: (index: Int) -> Unit,
    changeTab: (index: Int) -> Unit,
    modifier: Modifier = Modifier,
    productsViewModel: ProductsViewModel = viewModel(factory = ProductsViewModel.Factory),
    marketsViewModel: MarketsViewModel = viewModel(factory = MarketsViewModel.Factory)
) {
    val options = listOf(R.string.tab_products, R.string.markets)

    val dimensions = LocalDimensions.current

    val searchQuery by (if (selectedTab == 0) productsViewModel.searchQuery else marketsViewModel.searchQuery).collectAsStateWithLifecycle()
    val currentSort by productsViewModel.sortBy.collectAsState()
    var isFilterModalOpen by remember { mutableStateOf(false) }

    val timeRange by productsViewModel.timeRange.collectAsStateWithLifecycle()

    val operationsViewModel: OperationsViewModel = viewModel(factory = OperationsViewModel.Factory)

    Box(modifier.fillMaxSize()) {
        if (selectedTab == 0) Products(
            isFilterModalOpen,
            { it: Boolean -> isFilterModalOpen = it },
            viewModel = productsViewModel
        )
        else Markets(
            onBarLongPress = { timeRange, marketId ->
                operationsViewModel.onTimeRangeChanged(timeRange)
                operationsViewModel.onFiltersChanged(
                    operationsViewModel.filters.value.copy(
                        marketIds = setOf(marketId)
                    )
                )
                operationsViewModel.onExpendedIdChanged(null)
                changeTab(1)
            },
            viewModel = marketsViewModel
        )

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(
                    horizontal = dimensions.screenHorizontalPadding,
                    vertical = dimensions.spacingSmall
                )
                .outerShadow(RoundedCornerShape(dimensions.cornerRadius))
        ) {
            CompositionLocalProvider(
                LocalMinimumInteractiveComponentSize provides 0.dp,
                LocalRippleConfiguration provides null
            ) {
                SingleChoiceSegmentedButtonRow(
                    space = 0.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(dimensions.segmentedButtonHeight)
                        .drawBehind {
                            val strokeWidth = 1.dp.toPx()
                            val y = size.height - strokeWidth / 2f
                            drawLine(
                                color = Color.Gray.copy(alpha = 0.5f),
                                start = Offset(8f, y),
                                end = Offset(size.width - 8, y),
                                strokeWidth = strokeWidth,
                            )
                        }
                ) {
                    options.forEachIndexed { index, label ->
                        SegmentedButton(
                            selected = selectedTab == index,
                            onClick = { setSelectedTab(index) },
                            icon = {},
                            shape = RoundedCornerShape(dimensions.cornerRadius),
                            colors = SegmentedButtonDefaults.colors(
                                activeContainerColor = Color.Transparent,
                                inactiveContainerColor = Color.Transparent,
                            ),
                            border = BorderStroke(0.dp, Color.Transparent),
                            contentPadding = PaddingValues(0.dp),
                        ) {
                            var underlineWidth by remember(index) { mutableStateOf(0.dp) }
                            val density = LocalDensity.current

                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = stringResource(label),
                                    onTextLayout = { result ->
                                        underlineWidth = with(density) { result.size.width.toDp() }
                                    }
                                )
                                if (index == selectedTab) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomCenter)
                                            .offset(y = 8.dp)
                                            .width(underlineWidth)
                                            .height(3.dp)
                                            .background(MaterialTheme.colorScheme.primary)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.height(OutlinedTextFieldDefaults.MinHeight),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (selectedTab == 0) Toolbar(
                    searchQuery = searchQuery,
                    onSearchChange = { productsViewModel.onSearchQueryChanged(it) },
                    placeholder = stringResource(R.string.search_products),
                    timeRange = timeRange,
                    onTimeRangeChange = { productsViewModel.onTimeRangeChanged(it) },
                    onFilterClick = { isFilterModalOpen = true },
                    sortMenu = {
                        DropdownOnIconButton(
                            items = ProductSort.entries,
                            selected = currentSort,
                            onSelect = {
                                productsViewModel.onSortChanged(
                                    it ?: ProductSort.PURCHASE_COUNT_DESC
                                )
                            },
                            itemText = { stringResource(it.labelRes) },
                            icon = {
                                Icon(
                                    Icons.AutoMirrored.Filled.Sort,
                                    stringResource(R.string.sort),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            },
                        )
                    },
                ) else Toolbar(
                    searchQuery = searchQuery,
                    onSearchChange = { marketsViewModel.onSearchQueryChanged(it) },
                    placeholder = stringResource(R.string.search_markets),
                )
            }
        }
    }
}