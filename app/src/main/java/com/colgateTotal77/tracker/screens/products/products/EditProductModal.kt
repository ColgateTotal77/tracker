package com.colgateTotal77.tracker.screens.products.products

import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import com.colgateTotal77.tracker.R
import com.colgateTotal77.tracker.core.database.product.ProductEntity
import com.colgateTotal77.tracker.core.enums.Category
import com.colgateTotal77.tracker.core.ui.AppModalBottomSheet
import com.colgateTotal77.tracker.core.ui.CardWrapper
import com.colgateTotal77.tracker.core.ui.CustomButton
import com.colgateTotal77.tracker.core.ui.Dropdown
import com.colgateTotal77.tracker.core.ui.theme.LocalDimensions

@Composable
fun EditProductModal(
    product: ProductEntity,
    onDismiss: () -> Unit,
    onUpdate: (displayName: String) -> Unit,
) {
    val dimensions = LocalDimensions.current
    val resources = LocalResources.current

    var dropdownTouched by remember { mutableStateOf(false) }

    var nameInput by remember { mutableStateOf(product.displayName) }
    var category by remember { mutableStateOf(product.category) }

    AppModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetGesturesEnabled = !dropdownTouched,
    ) {
        CardWrapper(modifier = Modifier.padding(dimensions.screenHorizontalPadding)) {
            Column(verticalArrangement = Arrangement.spacedBy(dimensions.spacingMedium)) {
                Text(
                    text = product.displayName,
                    style = MaterialTheme.typography.titleLarge,
                )

                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { nameInput = it },
                    label = { Text(stringResource(R.string.product_name)) },
                    modifier = Modifier.fillMaxWidth(),
                )

                Dropdown(
                    onTouchChange = { dropdownTouched = it },
                    items = Category.entries,
                    selected = category,
                    onSelect = { selectedCurrency ->
                        selectedCurrency?.let { category = it }
                    },
                    itemText = { resources.getString(it.labelRes) },
                    itemName = stringResource(R.string.category),
                    modifier = Modifier.fillMaxWidth(),
                )

                CustomButton(
                    onClick = {
                        val displayName = nameInput.trim()
                        if (displayName.isNotEmpty()) onUpdate(displayName)
                    },
                    buttonText = stringResource(R.string.save_product),
                    enabled = nameInput.isNotBlank(),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}
