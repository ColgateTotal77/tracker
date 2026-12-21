package com.colgateTotal77.tracker.screens.operations.Expense

import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import com.colgateTotal77.tracker.R
import com.colgateTotal77.tracker.core.filterDecimal
import com.colgateTotal77.tracker.core.database.expense_product.ExpenseProductWithProduct
import com.colgateTotal77.tracker.core.database.product.quantityUnit
import com.colgateTotal77.tracker.core.enums.PackageUnit
import com.colgateTotal77.tracker.core.formatMoney
import com.colgateTotal77.tracker.core.parseInputToMinor
import com.colgateTotal77.tracker.core.ui.AppModalBottomSheet
import com.colgateTotal77.tracker.core.ui.CardWrapper
import com.colgateTotal77.tracker.core.ui.CustomButton
import com.colgateTotal77.tracker.core.ui.theme.LocalDimensions
import kotlin.math.roundToInt
import com.colgateTotal77.tracker.core.ui.InputWithDropdown

@Composable
fun EditExpenseProductModal(
    expenseProductWithProduct: ExpenseProductWithProduct,
    onDismiss: () -> Unit,
    onUpdate: (alias: String, quantity: Int, unitPriceMinor: Long) -> Unit,
) {
    val expenseProduct = expenseProductWithProduct.expenseProduct
    val product = expenseProductWithProduct.product

    var nameInput by remember { mutableStateOf(product.displayName) }
    var unitPriceInput by remember { mutableStateOf(formatMoney(expenseProduct.unitPriceMinor)) }
    var selectedUnit by remember { mutableStateOf(expenseProductWithProduct.product.quantityUnit()) }
    var quantityInput by remember { mutableStateOf((expenseProduct.quantity / 1000.0).toString()) }

    val dimensions = LocalDimensions.current

    AppModalBottomSheet(onDismissRequest = onDismiss) {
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

                InputWithDropdown(
                    value = quantityInput,
                    onValueChange = { quantityInput = it },
                    selectedInDropdown = selectedUnit,
                    dropdownItems = PackageUnit.entries,
                    onDropdownSelect = { newUnit -> selectedUnit = newUnit },
                    dropdownItemText = { it.label },
                    label = stringResource(R.string.quantity),
                    dropdownContentDescription = stringResource(R.string.select_unit),
                )

                OutlinedTextField(
                    value = unitPriceInput,
                    onValueChange = { unitPriceInput = it.filterDecimal() },
                    label = { Text(stringResource(R.string.unit_price)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                )

                CustomButton(
                    onClick = {
                        val alias = nameInput.trim()
                        val rawQuantity = quantityInput.toDoubleOrNull() ?: return@CustomButton
                        val unitPriceMinor = parseInputToMinor(unitPriceInput) ?: return@CustomButton
                        val quantity = (rawQuantity * 1000).roundToInt()

                        if (alias.isEmpty() || quantity <= 0 || unitPriceMinor <= 0) return@CustomButton

                        onUpdate(alias, quantity, unitPriceMinor)
                    },
                    buttonText = stringResource(R.string.save_product),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}
