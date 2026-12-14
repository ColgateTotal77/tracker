package com.colgateTotal77.tracker.core.ui

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.colgateTotal77.tracker.R
import com.colgateTotal77.tracker.core.enums.dateNumberFormatter
import com.colgateTotal77.tracker.core.ui.theme.LocalDimensions
import java.time.LocalDate

@Composable
fun DateTimeInputField(
    value: LocalDate,
    onDatePickerModalOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val dimensions = LocalDimensions.current

    OutlinedTextField(
        value = value.format(dateNumberFormatter),
        onValueChange = {},
        readOnly = true,
        label = { Text(stringResource(R.string.date_label)) },
        modifier = modifier.fillMaxWidth(),
        trailingIcon = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                VerticalDivider(modifier = Modifier.height(dimensions.verticalDividerHeight))

                CustomIconButton(onClick = onDatePickerModalOpen) {
                    Icon(
                        imageVector = Icons.Default.DateRange,
                        contentDescription = stringResource(R.string.select_date)
                    )
                }
            }
        }
    )
}