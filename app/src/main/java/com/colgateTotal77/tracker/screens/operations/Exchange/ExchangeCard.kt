package com.colgateTotal77.tracker.screens.operations.Exchange

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CurrencyExchange
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.colgateTotal77.tracker.R
import com.colgateTotal77.tracker.core.database.exchange.ExchangeEntity
import com.colgateTotal77.tracker.core.formatMoney
import com.colgateTotal77.tracker.core.formatTimestamp
import com.colgateTotal77.tracker.core.ui.ActionDropdownMenu
import com.colgateTotal77.tracker.core.ui.Card
import com.colgateTotal77.tracker.core.ui.IconAnchorBox
import com.colgateTotal77.tracker.core.ui.MediumText
import com.colgateTotal77.tracker.core.ui.SmallGrayText
import com.colgateTotal77.tracker.core.ui.theme.LocalDimensions

@Composable
fun ExchangeCard(
    exchange: ExchangeEntity,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val dimensions = LocalDimensions.current

    Card(contentPadding = PaddingValues(dimensions.contentPadding)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(dimensions.spacingMedium),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconAnchorBox(bgColor = MaterialTheme.colorScheme.tertiaryContainer) {
                Icon(
                    Icons.Rounded.CurrencyExchange,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onTertiaryContainer,
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(dimensions.spacingSmall)
            ) {
                MediumText(
                    "${formatMoney(exchange.fromAmountMinor)} ${exchange.fromCurrency.name} -> ${
                        formatMoney(
                            exchange.toAmountMinor
                        )
                    } ${exchange.toCurrency.name}",
                    color = MaterialTheme.colorScheme.tertiary,
                )

                SmallGrayText(formatTimestamp(exchange.date))
            }

            ActionDropdownMenu { closeMenu ->
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.edit)) },
                    onClick = { closeMenu(); onEdit() },
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.delete)) },
                    onClick = { closeMenu(); onDelete() },
                )
            }
        }
    }
}
