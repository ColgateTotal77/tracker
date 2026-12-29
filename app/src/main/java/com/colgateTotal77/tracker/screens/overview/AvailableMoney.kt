package com.colgateTotal77.tracker.screens.overview

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.colgateTotal77.tracker.R
import com.colgateTotal77.tracker.core.ui.AdditionalText
import com.colgateTotal77.tracker.core.ui.Card
import com.colgateTotal77.tracker.core.ui.CustomIconButton
import com.colgateTotal77.tracker.core.ui.LargeText
import com.colgateTotal77.tracker.core.ui.SmallGrayText
import com.colgateTotal77.tracker.core.ui.theme.LocalDimensions

@Composable
fun AvailableMoney(
    availableMoney: String,
    includedCurrencies: String,
    onSettings: () -> Unit,
    onEdit: () -> Unit
) {
    val dimensions = LocalDimensions.current

    Card(contentPadding = PaddingValues(dimensions.contentPadding)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(
                modifier = Modifier.weight(1f),
            ) {
                AdditionalText(
                    stringResource(R.string.available_balance),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                LargeText(availableMoney)
                if (includedCurrencies.isNotEmpty()) {
                    SmallGrayText(stringResource(R.string.balance_includes, includedCurrencies))
                }
            }

            CustomIconButton(onClick = onEdit) {
                Icon(
                    Icons.Rounded.Edit,
                    contentDescription = stringResource(R.string.edit),
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
            CustomIconButton(onClick = onSettings) {
                Icon(
                    Icons.Default.Settings,
                    contentDescription = stringResource(R.string.tab_settings),
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}
