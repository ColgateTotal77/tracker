package com.colgateTotal77.tracker.screens.analytics

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.colgateTotal77.tracker.R
import com.colgateTotal77.tracker.core.enums.DateSwitchers
import com.colgateTotal77.tracker.core.enums.TimeRange
import com.colgateTotal77.tracker.core.ui.Card
import com.colgateTotal77.tracker.core.ui.theme.LocalDimensions
import com.colgateTotal77.tracker.core.ui.vico.BarChart
import com.colgateTotal77.tracker.core.ui.vico.CeilingKey
import com.colgateTotal77.tracker.core.ui.vico.DailySum
import com.colgateTotal77.tracker.core.ui.vico.LabelsKey
import com.colgateTotal77.tracker.core.ui.vico.ValuesKey
import com.colgateTotal77.tracker.core.ui.vico.buildChartData
import com.patrykandpatrick.vico.compose.cartesian.data.CartesianChartModelProducer
import com.patrykandpatrick.vico.compose.cartesian.data.columnModel

@Composable
fun SpendingBarChart(
    data: List<DailySum>,
    monthlyTarget: Double,
    onBarLongPress: ((TimeRange) -> Unit),
    modifier: Modifier = Modifier
) {
    if (data.isEmpty()) return

    val dimensions = LocalDimensions.current

    var selectedDateSwitcher by remember { mutableStateOf(DateSwitchers.Week) }
    var target by remember(selectedDateSwitcher) {
        mutableDoubleStateOf(
            when (selectedDateSwitcher) {
                DateSwitchers.Day -> monthlyTarget * 12 / 364
                DateSwitchers.Week -> monthlyTarget * 12 / 52
                DateSwitchers.Month -> monthlyTarget
            }
        )
    }

    val chartData = buildChartData(data, selectedDateSwitcher)

    val modelProducer = remember { CartesianChartModelProducer() }
    val maxValue = chartData.values
        .takeLast(if (selectedDateSwitcher == DateSwitchers.Day) 30 else 6)
        .max()
        .takeIf { it > 0 }
        ?: chartData.values.lastOrNull { it > 0 }
        ?: 1L
    val ceiling = maxOf(maxValue.toDouble(), target)

    LaunchedEffect(data, selectedDateSwitcher, target) {
        modelProducer.runTransaction {
            columnModel { series(chartData.values.map { minOf(it.toDouble(), ceiling) }) }
            extras {
                it[ValuesKey] = chartData.values
                it[LabelsKey] = chartData.labels
                it[CeilingKey] = ceiling
            }
        }
    }

    Card(
        contentPadding = PaddingValues(dimensions.contentPadding),
        verticalArrangement = Arrangement.spacedBy(dimensions.spacingMedium),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = stringResource(R.string.expenses),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
            CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides 0.dp) {
                SingleChoiceSegmentedButtonRow(
                    space = 0.dp,
                    modifier = Modifier
                        .clip(RoundedCornerShape(dimensions.cornerRadius))
                        .background(MaterialTheme.colorScheme.background)
                        .padding(2.dp)
                ) {
                    DateSwitchers.entries.forEach { value ->
                        SegmentedButton(
                            selected = selectedDateSwitcher == value,
                            onClick = { selectedDateSwitcher = value },
                            icon = {},
                            shape = RoundedCornerShape(dimensions.cornerRadius),
                            colors = SegmentedButtonDefaults.colors(
                                activeContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                                activeContentColor = MaterialTheme.colorScheme.primary,
                                inactiveContainerColor = Color.Transparent,
                                inactiveContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            ),
                            border = BorderStroke(0.dp, Color.Transparent),
                            contentPadding = PaddingValues(0.dp),
                            modifier = Modifier
                                .width(52.dp)
                                .height(36.dp)
                                .clip(RoundedCornerShape(dimensions.cornerRadius))
                        ) {
                            Text(
                                stringResource(value.shortLabelRes),
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }

        BarChart(
            modelProducer,
            modifier,
            { index -> onBarLongPress(chartData.intervals[index]) },
            target
        )
    }
}