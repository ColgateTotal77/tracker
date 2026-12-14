package com.colgateTotal77.tracker.screens.products.products

import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.text.input.KeyboardType
import com.colgateTotal77.tracker.R
import com.colgateTotal77.tracker.core.database.market.MarketEntity
import com.colgateTotal77.tracker.core.enums.Category
import com.colgateTotal77.tracker.core.filterDecimal
import com.colgateTotal77.tracker.core.formatMoney
import com.colgateTotal77.tracker.core.parseInputToMinor
import com.colgateTotal77.tracker.core.ui.AppModalBottomSheet
import com.colgateTotal77.tracker.core.ui.CardWrapper
import com.colgateTotal77.tracker.core.ui.CustomButton
import com.colgateTotal77.tracker.core.ui.CustomIconButton
import com.colgateTotal77.tracker.core.ui.IconAnchorBox
import com.colgateTotal77.tracker.core.ui.DropdownMultiSelect
import com.colgateTotal77.tracker.core.ui.theme.LocalDimensions

data class ProductFilters(
    val marketIds: Set<Int> = emptySet(),
    val categories: Set<Category> = emptySet(),
    val maxPrice: Long? = null,
    val minPrice: Long? = null,
)

@Composable
fun FilterModal(
    markets: List<MarketEntity>,
    filters: ProductFilters,
    onDismiss: () -> Unit,
    onApply: (filters: ProductFilters) -> Unit,
) {
    var dropdownTouched by remember { mutableStateOf(false) }
    var selectedMarketIds by remember { mutableStateOf(filters.marketIds) }
    var selectedCategories by remember { mutableStateOf(filters.categories) }
    var minPrice by remember { mutableStateOf(filters.minPrice?.let { formatMoney(it) }.orEmpty()) }
    var maxPrice by remember { mutableStateOf(filters.maxPrice?.let { formatMoney(it) }.orEmpty()) }

    val dimensions = LocalDimensions.current
    val resources = LocalResources.current

    AppModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetGesturesEnabled = !dropdownTouched,
    ) {
        CardWrapper(modifier = Modifier.padding(dimensions.screenHorizontalPadding)) {
            Column(verticalArrangement = Arrangement.spacedBy(dimensions.spacingMedium)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        stringResource(R.string.filter_products),
                        style = MaterialTheme.typography.titleLarge,
                    )
                    CustomIconButton(
                        onClick = {
                            selectedMarketIds = emptySet()
                            selectedCategories = emptySet()
                            minPrice = filters.minPrice?.let { formatMoney(it) }.orEmpty()
                            maxPrice = filters.maxPrice?.let { formatMoney(it) }.orEmpty()
                        }
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = stringResource(R.string.open_camera))
                    }
                }

                DropdownMultiSelect(
                    onTouchChange = { dropdownTouched = it },
                    items = markets,
                    selectedKeys = selectedMarketIds,
                    key = { it.id },
                    itemText = { it.name.orEmpty().ifBlank { resources.getString(R.string.unnamed_market, it.id) } },
                    itemName = stringResource(R.string.markets),
                    onSelectionChange = { selectedMarketIds = it },
                )

                DropdownMultiSelect(
                    onTouchChange = { dropdownTouched = it },
                    items = Category.entries,
                    selectedKeys = selectedCategories,
                    key = { it },
                    itemText = { resources.getString(it.labelRes) },
                    itemName = stringResource(R.string.category),
                    onSelectionChange = { selectedCategories = it },
                )

                Row(horizontalArrangement = Arrangement.spacedBy(dimensions.spacingSmall)) {
                    OutlinedTextField(
                        value = minPrice,
                        onValueChange = { minPrice = it.filterDecimal() },
                        label = { Text(stringResource(R.string.min_price)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f),
                    )

                    OutlinedTextField(
                        value = maxPrice,
                        onValueChange = { maxPrice = it.filterDecimal() },
                        label = { Text(stringResource(R.string.max_price)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f),
                    )
                }

                CustomButton(
                    onClick = {
                        val newFilters = ProductFilters(
                            marketIds = selectedMarketIds,
                            categories = selectedCategories,
                            minPrice = parseInputToMinor(minPrice),
                            maxPrice = parseInputToMinor(maxPrice)
                        )
                        onApply(newFilters)
                        onDismiss()
                    },
                    buttonText = stringResource(R.string.apply),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}
