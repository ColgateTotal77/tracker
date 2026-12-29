package com.colgateTotal77.tracker.core.ui

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.colgateTotal77.tracker.core.ui.theme.LocalDimensions

@Composable
fun CustomTextButton(
    onClick: () -> Unit,
    buttonText: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val dimensions = LocalDimensions.current

    TextButton(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        shape = RoundedCornerShape(dimensions.cornerRadius),
    ) {
        AutoSizeText(buttonText)
    }
}
