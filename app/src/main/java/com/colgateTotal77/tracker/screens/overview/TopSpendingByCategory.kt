package com.colgateTotal77.tracker.screens.overview

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.colgateTotal77.tracker.R
import com.colgateTotal77.tracker.core.database.product.ProductDao.CategoryFromQuery
import com.colgateTotal77.tracker.core.enums.Category
import com.colgateTotal77.tracker.core.formatMoney
import com.colgateTotal77.tracker.core.ui.CardWrapper
import com.colgateTotal77.tracker.core.ui.theme.LocalDimensions

@Composable
fun TopSpendingByCategory(
    topCategoryBySpending: List<CategoryFromQuery>,
    onCategory: (Category) -> Unit,
) {
    if (topCategoryBySpending.isEmpty()) return

    val dimensions = LocalDimensions.current

    Column {
        Text(
            text = stringResource(R.string.top_categories),
            modifier = Modifier.padding(horizontal = dimensions.contentPadding),
            style = MaterialTheme.typography.titleMedium,
        )

        topCategoryBySpending.forEach {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(dimensions.cornerRadius))
                    .clickable { onCategory(it.category) }
                    .padding(dimensions.contentPadding),
                horizontalArrangement = Arrangement.spacedBy(dimensions.spacingMedium)
            ) {
                Text(
                    text = stringResource(it.category.labelRes),
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    text = formatMoney(it.spentMinor),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
    }
}