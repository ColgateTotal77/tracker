package com.colgateTotal77.tracker.core.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import com.colgateTotal77.tracker.core.ui.theme.LocalDimensions

@Composable
fun EmptyState(
    mainText: String,
    secondaryText: String,
    modifier: Modifier = Modifier,
    icon: ImageVector = Icons.AutoMirrored.Default.ReceiptLong,
) {
    val dimensions = LocalDimensions.current

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(dimensions.spacingSmall),
        ) {
            Icon(icon, contentDescription = null)
            Text(
                mainText,
                style = MaterialTheme.typography.bodyLarge
            )
            Text(secondaryText)
        }
    }
}