package com.colgateTotal77.tracker.screens.overview

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.sharp.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.colgateTotal77.tracker.R
import com.colgateTotal77.tracker.core.database.expense.ExpenseDao.OverviewBalances
import com.colgateTotal77.tracker.core.enums.monthFormatter
import com.colgateTotal77.tracker.core.formatMoney
import com.colgateTotal77.tracker.core.ui.Card
import com.colgateTotal77.tracker.core.ui.theme.LocalChartColors
import com.colgateTotal77.tracker.core.ui.theme.LocalDimensions
import java.time.LocalDate
import java.time.format.TextStyle

data class ProgressState(
    val settings: ProgressBarPreferences = ProgressBarPreferences(),
    val currentSpending: List<OverviewBalances> = emptyList(),
    val previousMonthSpending: List<OverviewBalances> = emptyList()
)

@Composable
fun Progress(
    progressState: ProgressState,
    onLongPress: () -> Unit,
) {
    val dimensions = LocalDimensions.current
    val locale = LocalLocale.current.platformLocale

    var isExpanded by remember { mutableStateOf(false) }

    val today = LocalDate.now()
    val lengthOfMonth = today.lengthOfMonth()
    val daysPassed = today.dayOfMonth

    val target = progressState.settings.target
    val spent = progressState.currentSpending.sumOf { it.amountMinor }

    val remaining = target - spent
    val daysLeft = lengthOfMonth - daysPassed + 1
    val progress = if (target > 0) (spent.toFloat() / target).coerceIn(0f, 1f) else 0f

    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = tween(delayMillis = 600),
    )

    Card {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(LocalDimensions.current.cornerRadius))
                .combinedClickable(
                    onClick = { isExpanded = !isExpanded },
                    onLongClick = onLongPress,
                )
                .padding(dimensions.contentPadding),
            verticalArrangement = Arrangement.spacedBy(dimensions.spacingSmall)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = stringResource(
                            R.string.budget_month_remaining,
                            today.month.getDisplayName(TextStyle.FULL_STANDALONE, locale)
                                .replaceFirstChar { it.titlecase(locale) },
                        ),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Text(
                        text = formatMoney(remaining),
                        style = MaterialTheme.typography.titleLarge,
                    )
                }

                Icon(
                    Icons.Sharp.KeyboardArrowDown,
                    null,
                    Modifier.rotate(if (isExpanded) 180f else 0f)
                )
            }

            LinearProgressIndicator(
                progress = { animatedProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(12.dp)
                    .clip(RoundedCornerShape(dimensions.cornerRadius)),
                color = if (remaining < 0) MaterialTheme.colorScheme.error
                else LocalChartColors.current.fill,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
            )

            Text(
                text =
                    if (remaining >= 0) stringResource(
                        R.string.budget_left,
                        formatMoney(remaining / daysLeft),
                        daysLeft,
                    )
                    else stringResource(R.string.budget_exceeded, formatMoney(-remaining)),
                style = MaterialTheme.typography.bodyMedium,
                color = if (remaining < 0) MaterialTheme.colorScheme.error
                else MaterialTheme.colorScheme.primary,
            )
        }

        AnimatedVisibility(visible = isExpanded) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = dimensions.contentPadding,
                        end = dimensions.contentPadding,
                        bottom = dimensions.contentPadding,
                    ),
                verticalArrangement = Arrangement.spacedBy(dimensions.spacingSmall)
            ) {
                StepLineChart(
                    progressState.currentSpending,
                    progressState.previousMonthSpending,
                    progressState.settings.target
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .size(10.dp)
                            .background(LocalChartColors.current.fill, CircleShape)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        today.format(monthFormatter)
                            .replaceFirstChar { it.titlecase(locale) }, maxLines = 1
                    )

                    Spacer(Modifier.width(dimensions.spacingMedium))

                    Box(
                        Modifier
                            .size(10.dp)
                            .background(LocalChartColors.current.gray, CircleShape)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        today.minusMonths(1).format(monthFormatter)
                            .replaceFirstChar { it.titlecase(locale) }, maxLines = 1
                    )
                }

                Text(
                    stringResource(
                        R.string.budget_forecast,
                        spent * lengthOfMonth / daysPassed / 100
                    )
                )
            }
        }
    }
}