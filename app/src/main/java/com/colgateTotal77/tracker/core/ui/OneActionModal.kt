package com.colgateTotal77.tracker.core.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.window.Dialog
import com.colgateTotal77.tracker.R
import com.colgateTotal77.tracker.core.ui.theme.LocalDimensions

@Composable
fun OneActionModal(
    title: String,
    mainText: String,
    actionButtonText: String,
    onDismiss: () -> Unit,
    onAction: () -> Unit,
) {
    val dimensions = LocalDimensions.current

    Dialog(onDismissRequest = onDismiss) {
        Card(
            contentPadding = PaddingValues(dimensions.contentPadding),
            verticalArrangement = Arrangement.spacedBy(dimensions.spacingMedium),
        ) {
            LargeText(title)

            AdditionalText(mainText, color = LocalContentColor.current)
            Column(verticalArrangement = Arrangement.spacedBy(dimensions.spacingSmall)) {
                CustomButton(
                    onClick = onDismiss,
                    buttonText = stringResource(R.string.cancel),
                    modifier = Modifier.fillMaxWidth(),
                )
                CustomButton(
                    onClick = onAction,
                    buttonText = actionButtonText,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}