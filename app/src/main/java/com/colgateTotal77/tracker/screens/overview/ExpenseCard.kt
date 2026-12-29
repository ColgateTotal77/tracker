package com.colgateTotal77.tracker.screens.overview

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import com.colgateTotal77.tracker.R
import com.colgateTotal77.tracker.core.database.expense.ExpenseWithMarket
import com.colgateTotal77.tracker.core.formatMoney
import com.colgateTotal77.tracker.core.formatTimestamp
import com.colgateTotal77.tracker.core.ui.IconAnchorBox
import com.colgateTotal77.tracker.core.ui.MediumText
import com.colgateTotal77.tracker.core.ui.SmallGrayText
import com.colgateTotal77.tracker.core.ui.theme.LocalDimensions

@Composable
fun ExpenseCard(
    expenseItem: ExpenseWithMarket,
    onClick: () -> Unit
) {
    val dimensions = LocalDimensions.current
    val expense = expenseItem.expense

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(dimensions.cornerRadius))
            .clickable { onClick() }
            .padding(dimensions.contentPadding),
        horizontalArrangement = Arrangement.spacedBy(dimensions.spacingMedium),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconAnchorBox(bgColor = MaterialTheme.colorScheme.errorContainer) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ReceiptLong,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onErrorContainer
            )
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(dimensions.spacingSmall)
        ) {
            MediumText(
                expenseItem.market?.name.orEmpty()
                    .ifBlank { stringResource(R.string.receipt) },
            )

            Row {
                SmallGrayText(formatTimestamp(expense.date))

                SmallGrayText(stringResource(expense.source.labelRes))
            }
        }

        MediumText(
            "-${formatMoney(expense.amountMinor)} ${expense.currency.name}",
            color = MaterialTheme.colorScheme.error,
        )
    }
}
