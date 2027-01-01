package com.colgateTotal77.tracker.screens.products.products

import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.paging.LoadState
import androidx.paging.compose.collectAsLazyPagingItems
import com.colgateTotal77.tracker.R
import com.colgateTotal77.tracker.core.database.product.ProductEntity
import com.colgateTotal77.tracker.core.ui.EmptyState
import com.colgateTotal77.tracker.core.ui.OneActionModal
import com.colgateTotal77.tracker.core.ui.theme.LocalDimensions
import com.colgateTotal77.tracker.core.ui.theme.addPadding
import kotlinx.coroutines.flow.first

@Composable
fun Products(
    isFilterModalOpen: Boolean,
    setIsFilterModalOpen: (isFilterModalOpen: Boolean) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ProductsViewModel = viewModel(factory = ProductsViewModel.Factory),
) {
    var isAddProductModalOpen by remember { mutableStateOf(false) }
    var isEditProductModalOpen by remember { mutableStateOf(false) }
    var isDeleteProductModalOpen by remember { mutableStateOf(false) }
    var selectedProduct by remember { mutableStateOf<ProductEntity?>(null) }

    val dimensions = LocalDimensions.current

    val markets by viewModel.marketsFlow.collectAsStateWithLifecycle()
    val filters by viewModel.filters.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val sortBy by viewModel.sortBy.collectAsStateWithLifecycle()
    val timeRange by viewModel.timeRange.collectAsStateWithLifecycle()
    val expendedId by viewModel.expendedId.collectAsStateWithLifecycle()

    val products = viewModel.productFlow.collectAsLazyPagingItems()

    val listState = rememberLazyListState()

    LaunchedEffect(filters, searchQuery, sortBy, timeRange) {
        listState.scrollToItem(0)
    }

    LaunchedEffect(expendedId) {
        if (expendedId == null) return@LaunchedEffect
        val index = viewModel.getProductPosition(expendedId!!) ?: return@LaunchedEffect

        snapshotFlow { products.itemCount }
            .first { it > index }

        if (!listState.layoutInfo.visibleItemsInfo.any { it.index == index }) {
            listState.scrollToItem(index)
        }

        val isNearEnd = index >= products.itemCount - 3
        if (isNearEnd) {
            snapshotFlow { listState.layoutInfo }
                .collect { listState.scrollBy(10_000f) }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            modifier = modifier,
            floatingActionButton = {
                Box(
                    modifier = Modifier
                        .padding(bottom = dimensions.navigationBarHeightAndPadding)
                        .size(56.dp)
                ) {
                    FloatingActionButton(onClick = { isAddProductModalOpen = true }) {
                        Icon(
                            Icons.Default.Add,
                            contentDescription = stringResource(R.string.add_product)
                        )
                    }
                }
            },
        ) { paddingValues ->
            if (products.loadState.refresh is LoadState.NotLoading && products.itemCount == 0) {
                val isQueryActive = searchQuery.isNotBlank() ||
                        filters != ProductFilters() ||
                        timeRange.start != null || timeRange.end != null

                return@Scaffold EmptyState(
                    mainText = stringResource(if (isQueryActive) R.string.nothing_found else R.string.no_products_yet),
                    secondaryText = stringResource(if (isQueryActive) R.string.try_changing_search_or_filters else R.string.add_first_product),
                    modifier = Modifier
                        .padding(horizontal = dimensions.screenHorizontalPadding)
                        .padding(top = OutlinedTextFieldDefaults.MinHeight + dimensions.segmentedButtonHeight + dimensions.spacingMedium + dimensions.spacingSmall / 2),
                    icon = if (isQueryActive) Icons.Default.SearchOff else Icons.AutoMirrored.Default.ReceiptLong,
                )
            }

            LazyColumn(
                state = listState,
                modifier = Modifier.padding(horizontal = dimensions.screenHorizontalPadding),
                contentPadding = paddingValues.addPadding(
                    top = OutlinedTextFieldDefaults.MinHeight + dimensions.segmentedButtonHeight + dimensions.spacingMedium + dimensions.spacingSmall / 2,
                    bottom = dimensions.screenBottomPadding + dimensions.navigationBarHeightAndPadding
                ),
                verticalArrangement = Arrangement.spacedBy(dimensions.spacingMedium)
            ) {
                items(count = products.itemCount) { index ->
                    val productFromQuery = products[index] ?: return@items
                    val isExpanded = expendedId == productFromQuery.product.id

                    ProductCard(
                        productFromQuery = productFromQuery,
                        isExpanded = isExpanded,
                        onExpandedChange = {
                            if (isExpanded) viewModel.onExpendedIdChanged(null)
                            else viewModel.onExpendedIdChanged(productFromQuery.product.id)
                        },
                        onGetProductHistory = { id ->
                            viewModel.getProductHistoryFlow(id)
                        },
                        onEdit = {
                            selectedProduct = productFromQuery.product
                            isEditProductModalOpen = true
                        },
                        onDelete = {
                            selectedProduct = productFromQuery.product
                            isDeleteProductModalOpen = true
                        }
                    )
                }
            }
        }

        if (isAddProductModalOpen) {
            AddProductModal(
                onDismiss = { isAddProductModalOpen = false },
                onAdd = { name, category ->
                    val now = System.currentTimeMillis()

                    viewModel.insertProduct(
                        ProductEntity(
                            displayName = name,
                            category = category,
                            lastPrice = 0,
                            createdAt = now,
                            updatedAt = now,
                        )
                    )
                    isAddProductModalOpen = false
                },
            )
        }

        if (isEditProductModalOpen) {
            EditProductModal(
                product = selectedProduct!!,
                onDismiss = { isEditProductModalOpen = false },
                onUpdate = { displayName ->
                    viewModel.updateProduct(
                        selectedProduct!!.copy(
                            displayName = displayName
                        )
                    )
                    isEditProductModalOpen = false
                },
            )
        }

        if (isDeleteProductModalOpen) {
            OneActionModal(
                title = stringResource(R.string.delete_product),
                mainText = stringResource(
                    R.string.confirm_delete_product,
                    selectedProduct!!.displayName
                ),
                actionButtonText = stringResource(R.string.delete_product),
                onDismiss = { isDeleteProductModalOpen = false },
                onAction = {
                    viewModel.deleteProductById(selectedProduct!!.id)
                    isDeleteProductModalOpen = false
                }
            )
        }

        if (isFilterModalOpen) {
            FilterModal(
                markets = markets,
                filters = filters,
                onDismiss = { setIsFilterModalOpen(false) },
                onApply = { newFilters ->
                    viewModel.onFiltersChanged(newFilters)
                    setIsFilterModalOpen(false)
                },
            )
        }
    }
}
