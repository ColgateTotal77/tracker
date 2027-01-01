package com.colgateTotal77.tracker.screens.overview

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.colgateTotal77.tracker.core.database.expense.ExpenseDao.OverviewBalances
import com.colgateTotal77.tracker.core.enums.Currency
import com.colgateTotal77.tracker.core.enums.toLocalDate
import com.colgateTotal77.tracker.core.formatMoney
import com.colgateTotal77.tracker.core.ui.theme.LocalChartColors
import com.colgateTotal77.tracker.core.ui.vico.bottomAxis
import com.colgateTotal77.tracker.core.ui.vico.rememberMarker
import com.patrykandpatrick.vico.compose.cartesian.CartesianChartHost
import com.patrykandpatrick.vico.compose.cartesian.CartesianDrawingContext
import com.patrykandpatrick.vico.compose.cartesian.Zoom
import com.patrykandpatrick.vico.compose.cartesian.data.CartesianChartModelProducer
import com.patrykandpatrick.vico.compose.cartesian.data.CartesianLayerRangeProvider
import com.patrykandpatrick.vico.compose.cartesian.data.CartesianValueFormatter
import com.patrykandpatrick.vico.compose.cartesian.data.lineModel
import com.patrykandpatrick.vico.compose.cartesian.decoration.HorizontalLine
import com.patrykandpatrick.vico.compose.cartesian.layer.LineCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.layer.rememberLine
import com.patrykandpatrick.vico.compose.cartesian.layer.rememberLineCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.marker.CartesianMarkerController
import com.patrykandpatrick.vico.compose.cartesian.marker.DefaultCartesianMarker
import com.patrykandpatrick.vico.compose.cartesian.rememberCartesianChart
import com.patrykandpatrick.vico.compose.cartesian.rememberVicoScrollState
import com.patrykandpatrick.vico.compose.cartesian.rememberVicoZoomState
import com.patrykandpatrick.vico.compose.common.Fill
import com.patrykandpatrick.vico.compose.common.ProvideVicoTheme
import com.patrykandpatrick.vico.compose.common.component.LineComponent
import com.patrykandpatrick.vico.compose.m3.common.rememberM3VicoTheme
import java.time.LocalDate

enum class SeriesType {
    OLD,
    NEW,
    FORECAST
}

data class BudgetPoint(
    val day: Int,
    val amount: Long,
    val type: SeriesType,
)

private fun buildBudgetPoints(
    currentSpending: List<OverviewBalances> = emptyList(),
    previousMonthSpending: List<OverviewBalances> = emptyList(),
): List<BudgetPoint> {
    return buildList {
        previousMonthSpending.forEach {
            add(
                BudgetPoint(
                    day = it.date.toLocalDate().dayOfMonth,
                    amount = it.amountMinor,
                    type = SeriesType.OLD,
                )
            )
        }

        currentSpending.forEach {
            add(
                BudgetPoint(
                    day = it.date.toLocalDate().dayOfMonth,
                    amount = it.amountMinor,
                    type = SeriesType.NEW,
                )
            )
        }

        val today = LocalDate.now()

        val spent = currentSpending.sumOf { it.amountMinor }

        val lengthOfMonth = today.lengthOfMonth()
        val daysPassed = today.dayOfMonth

        add(
            BudgetPoint(
                day = daysPassed,
                amount = spent,
                type = SeriesType.FORECAST,
            )
        )

        add(
            BudgetPoint(
                day = lengthOfMonth,
                amount = spent * lengthOfMonth / daysPassed,
                type = SeriesType.FORECAST,
            )
        )
    }
}

private fun List<BudgetPoint>.toCumulativeByDay(maxDay: Int): Map<Int, Long> {
    val dailyTotals = mutableMapOf<Int, Long>()
    for ((day, amount) in this) {
        dailyTotals[day] = (dailyTotals[day] ?: 0L) + amount
    }

    var total = 0L
    return buildMap {
        for (day in 1..maxDay) {
            total += dailyTotals[day] ?: 0L
            put(day, total)
        }
    }
}

private data class ChartSeriesData(
    val newCumulative: Map<Int, Long>,
    val oldCumulative: Map<Int, Long>,
    val forecastPoints: Map<Int, Long>,
)

private object StaircaseInterpolator : LineCartesianLayer.Interpolator {
    override fun interpolate(
        context: CartesianDrawingContext,
        path: Path,
        points: List<Offset>,
        visibleIndexRange: IntRange,
    ) {
        if (visibleIndexRange.isEmpty()) return
        val first = points[visibleIndexRange.first]
        path.moveTo(first.x, first.y)
        for (i in visibleIndexRange.first + 1..visibleIndexRange.last) {
            path.lineTo(points[i].x, points[i - 1].y)
            path.lineTo(points[i].x, points[i].y)
        }
    }
}

@Composable
fun StepLineChart(
    currentSpending: List<OverviewBalances> = emptyList(),
    previousMonthSpending: List<OverviewBalances> = emptyList(),
    target: Long
) {
    val modelProducer = remember { CartesianChartModelProducer() }

    val points: List<BudgetPoint> = buildBudgetPoints(currentSpending, previousMonthSpending)
    val targetLineValue = target / 100.0

    val today = LocalDate.now()
    val daysInMonth = today.lengthOfMonth()
    val daysPassed = today.dayOfMonth

    val seriesData = remember(points, daysPassed) {
        ChartSeriesData(
            newCumulative = points
                .filter { it.type == SeriesType.NEW }
                .toCumulativeByDay(maxDay = daysPassed),
            oldCumulative = points
                .filter { it.type == SeriesType.OLD }
                .toCumulativeByDay(maxDay = daysInMonth),
            forecastPoints = points.filter { it.type == SeriesType.FORECAST }.associateBy(
                keySelector = { it.day },
                valueTransform = { it.amount }
            )
        )
    }

    LaunchedEffect(points, daysPassed) {
        modelProducer.runTransaction {
            lineModel {
                series(
                    x = seriesData.newCumulative.keys.toList(),
                    y = seriesData.newCumulative.values.map { it },
                )
                if (seriesData.forecastPoints.size >= 2) {
                    series(
                        x = seriesData.forecastPoints.keys.toList(),
                        y = seriesData.forecastPoints.values.map { it / 100.0 },
                    )
                }
                series(
                    x = seriesData.oldCumulative.keys.toList(),
                    y = seriesData.oldCumulative.values.map { it / 100.0 },
                )
            }
        }
    }

    val bottomAxisFormatter = remember {
        CartesianValueFormatter { _, value, _ -> value.toInt().toString() }
    }
    val dayLabels = listOf(1.0, daysPassed.toDouble(), daysInMonth.toDouble()).distinct()

    val currentColor = LocalChartColors.current.fill
    val previousColor = LocalChartColors.current.gray
    val markerValueFormatter = remember(seriesData, daysPassed, currentColor, previousColor) {
        DefaultCartesianMarker.ValueFormatter { _, targets ->
            val day = targets.firstOrNull()?.x?.toInt() ?: return@ValueFormatter ""

            buildAnnotatedString {
                fun add(amount: Long, color: Color, prefix: String = "") {
                    if (length > 0) append("   ")
                    withStyle(SpanStyle(color = color)) { append("● ") }
                    append("$prefix${formatMoney(amount)}" + Currency.UAH.symbol)
                }

                seriesData.newCumulative[day]?.let { add(it, currentColor) }
                if (day > daysPassed) seriesData.forecastPoints[day]?.let {
                    add(
                        it,
                        currentColor,
                        prefix = "~"
                    )
                }
                seriesData.oldCumulative[day]?.let { add(it, previousColor) }
            }
        }
    }

    val maxY = remember(seriesData, target) {
        maxOf(
            target,
            seriesData.newCumulative.values.maxOrNull() ?: 0L,
            seriesData.oldCumulative.values.maxOrNull() ?: 0L,
            seriesData.forecastPoints.values.maxOrNull() ?: 0L,
        ) / 100.0
    }

    ProvideVicoTheme(rememberM3VicoTheme()) {
        CartesianChartHost(
            chart = rememberCartesianChart(
                rememberLineCartesianLayer(
                    rangeProvider = CartesianLayerRangeProvider.fixed(minY = 0.0, maxY = maxY),
                    lineProvider = LineCartesianLayer.LineProvider.series(
                        LineCartesianLayer.rememberLine(
                            fill = LineCartesianLayer.LineFill.single(Fill(LocalChartColors.current.fill)),
                            stroke = LineCartesianLayer.LineStroke.Continuous(thickness = 4.dp),
                            areaFill = LineCartesianLayer.AreaFill.single(
                                Fill(LocalChartColors.current.fill.copy(alpha = 0.18f))
                            ),
                            interpolator = StaircaseInterpolator,
                        ),
                        LineCartesianLayer.rememberLine(
                            fill = LineCartesianLayer.LineFill.single(Fill(LocalChartColors.current.fill)),
                            stroke = LineCartesianLayer.LineStroke.Dashed(),
                        ),
                        LineCartesianLayer.rememberLine(
                            fill = LineCartesianLayer.LineFill.single(Fill(LocalChartColors.current.gray)),
                            interpolator = StaircaseInterpolator,
                        ),
                    )
                ),
                bottomAxis = bottomAxis(bottomAxisFormatter, true, labelValues = dayLabels),
                marker = rememberMarker(valueFormatter = markerValueFormatter),
                markerController = CartesianMarkerController.rememberShowOnPress(consumeMoveEvents = true),
                decorations = listOf(
                    HorizontalLine(
                        y = { targetLineValue },
                        line = LineComponent(
                            fill = Fill(MaterialTheme.colorScheme.error.copy(alpha = 0.45f)),
                            thickness = 2.dp,
                        ),
                    )
                ),
            ),
            scrollState = rememberVicoScrollState(scrollEnabled = false),
            zoomState = rememberVicoZoomState(zoomEnabled = false, initialZoom = Zoom.Content),
            modelProducer = modelProducer,
            modifier = Modifier
                .fillMaxWidth()
                .height(200.dp)
        )
    }
}
