package com.colgateTotal77.tracker.screens.operations.Expense

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import com.colgateTotal77.tracker.R
import com.colgateTotal77.tracker.core.database.expense_product.ExpenseProductWithProduct
import com.colgateTotal77.tracker.core.database.product.quantityUnit
import com.colgateTotal77.tracker.core.enums.formatProductMeasure
import com.colgateTotal77.tracker.core.formatMoney
import com.colgateTotal77.tracker.core.ui.CustomIconButton
import com.colgateTotal77.tracker.core.ui.MediumText
import com.colgateTotal77.tracker.core.ui.SmallGrayText
import com.colgateTotal77.tracker.core.ui.theme.LocalDimensions

@Composable
fun ExpenseProductCard(
    item: ExpenseProductWithProduct,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onClick: () -> Unit
) {
    val dimensions = LocalDimensions.current
    val baseQuantityText = "${
        formatProductMeasure(
            item.product.quantityUnit(),
            item.expenseProduct.quantity
        )
    } × ${formatMoney(item.expenseProduct.unitPriceMinor)}"

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(dimensions.cornerRadius))
            .clickable { onClick() }
            .padding(dimensions.contentPadding),
        horizontalArrangement = Arrangement.spacedBy(dimensions.spacingSmall),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(dimensions.spacingSmall)
        ) {
            MediumText(item.product.displayName)

            SmallGrayText(baseQuantityText)
        }

        MediumText(formatMoney(item.expenseProduct.totalMinor))

        Row(
            horizontalArrangement = Arrangement.spacedBy(dimensions.spacingSmall),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CustomIconButton(onClick = onEdit) {
                Icon(
                    imageVector = Icons.Rounded.Edit,
                    contentDescription = stringResource(R.string.edit_expense_product),
                    tint = MaterialTheme.colorScheme.primary
                )
            }

            CustomIconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = stringResource(R.string.delete_expense_product),
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}
