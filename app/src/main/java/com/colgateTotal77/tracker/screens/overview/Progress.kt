package com.colgateTotal77.tracker.screens.overview

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.colgateTotal77.tracker.R
import com.colgateTotal77.tracker.core.formatMoney
import com.colgateTotal77.tracker.core.ui.CardWrapper
import com.colgateTotal77.tracker.core.ui.theme.LocalDimensions
import java.time.LocalDate
import kotlin.math.roundToInt
import java.time.format.TextStyle
import androidx.compose.ui.platform.LocalLocale
import com.colgateTotal77.tracker.core.database.expense.ExpenseDao.CurrencyBalance

data class ProgressState(
    val settings: ProgressBarPreferences = ProgressBarPreferences(),
    val currentSpending: List<CurrencyBalance> = emptyList(),
    val previousMonthSpending: List<CurrencyBalance> = emptyList()
)

@Composable
fun Progress(
    progressState: ProgressState,
    onEdit: () -> Unit,
) {
    val dimensions = LocalDimensions.current
    val locale = LocalLocale.current.platformLocale
    val today = LocalDate.now()

    val target = progressState.settings.target
    val spent = progressState.currentSpending.sumOf { it.amountMinor }
    val previousSpent = progressState.previousMonthSpending.sumOf { it.amountMinor }

    val remaining = target - spent
    val daysLeft = today.lengthOfMonth() - today.dayOfMonth + 1
    val differance =
        if (previousSpent > 0) ((spent - previousSpent) * 100.0 / previousSpent).roundToInt()
        else null
    val progress = if (target > 0) (spent.toFloat() / target).coerceIn(0f, 1f) else 0f

    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = tween(delayMillis = 600),
    )

    CardWrapper(onClick = onEdit) {
        Column(verticalArrangement = Arrangement.spacedBy(dimensions.spacingSmall)) {
            Text(
                text = today.month.getDisplayName(TextStyle.FULL_STANDALONE, locale)
                    .replaceFirstChar { it.titlecase(locale) },
                style = MaterialTheme.typography.titleMedium,
            )

            Text(
                text = stringResource(R.string.budget, formatMoney(spent), formatMoney(target)),
                style = MaterialTheme.typography.bodyMedium,
            )

            LinearProgressIndicator(
                progress = { animatedProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(12.dp)
                    .clip(RoundedCornerShape(dimensions.cornerRadius)),
                color = if (remaining < 0) MaterialTheme.colorScheme.error
                    else MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
            )

            Text(
                text =
                    if (remaining >= 0) stringResource(
                        R.string.budget_left,
                        formatMoney(remaining),
                        formatMoney(remaining / daysLeft),
                    )
                    else stringResource(R.string.budget_exceeded, formatMoney(-remaining)),
                style = MaterialTheme.typography.bodyMedium,
            )

            if (differance != null) {
                Text(
                    text = when {
                        differance > 0 -> stringResource(R.string.spending_more, differance)
                        differance < 0 -> stringResource(R.string.spending_less, -differance)
                        else -> stringResource(R.string.spending_same)
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
