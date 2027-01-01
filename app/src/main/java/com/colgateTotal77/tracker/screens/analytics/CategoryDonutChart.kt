package com.colgateTotal77.tracker.screens.analytics

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.colgateTotal77.tracker.R
import com.colgateTotal77.tracker.core.database.product.ProductDao.CategoriesForDonut
import com.colgateTotal77.tracker.core.enums.Category
import com.colgateTotal77.tracker.core.enums.Currency
import com.colgateTotal77.tracker.core.enums.getColor
import com.colgateTotal77.tracker.core.formatMoney
import com.colgateTotal77.tracker.core.ui.Card
import com.colgateTotal77.tracker.core.ui.CustomTextButton
import com.colgateTotal77.tracker.core.ui.LargeText
import com.colgateTotal77.tracker.core.ui.MediumText
import com.colgateTotal77.tracker.core.ui.SmallGrayText
import com.colgateTotal77.tracker.core.ui.theme.LocalChartColors
import com.colgateTotal77.tracker.core.ui.theme.LocalDimensions
import kotlin.math.roundToInt

private const val MAX_SLICES = 12
private const val MIN_PERCENT = 2

@Composable
private fun Donut(
    mainSlice: List<CategoriesForDonut>,
    total: Long,
) {
    val progress by animateFloatAsState(1f, tween(600), label = "donut")
    val othersColor = LocalChartColors.current.gray

    val totalOfOthers = total - mainSlice.sumOf { it.spentMinor }

    Box(
        Modifier.size(192.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = 32.dp.toPx()
            val inset = stroke / 2
            val arcSize = Size(size.width - stroke, size.height - stroke)
            val gap = 2f
            var start = -90f
            mainSlice.forEach {
                val sweep = 360f * it.spentMinor / total * progress
                drawArc(
                    color = it.category.getColor(),
                    startAngle = start + gap / 2,
                    sweepAngle = (sweep - gap).coerceAtLeast(0f),
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Butt)
                )
                start += sweep
            }

            if (totalOfOthers > 0) {
                val sweep = 360f * totalOfOthers / total * progress
                drawArc(
                    color = othersColor,
                    startAngle = start + gap / 2,
                    sweepAngle = (sweep - gap).coerceAtLeast(0f),
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Butt)
                )
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            SmallGrayText(stringResource(R.string.spent))
            LargeText(formatMoney(total, false) + Currency.UAH.symbol)
        }
    }
}

@Composable
fun CategoryDonutChart(
    categories: List<CategoriesForDonut>,
    onCategory: (Category) -> Unit,
) {
    if (categories.isEmpty()) return

    val dimensions = LocalDimensions.current

    var expanded by remember { mutableStateOf(false) }
    val visible = if (expanded) categories else categories.take(5)

    val total = categories.sumOf { it.spentMinor }
    val mainSlice =
        categories.take(MAX_SLICES).takeWhile { (it.spentMinor * 100) / total >= MIN_PERCENT }

    Card(contentPadding = PaddingValues(vertical = dimensions.contentPadding)) {
        MediumText(
            stringResource(R.string.categories),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = dimensions.contentPadding)
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = dimensions.contentPadding),
            contentAlignment = Alignment.Center
        ) {
            Donut(mainSlice, total)
        }

        visible.forEach {
            val percent = if (total > 0) it.spentMinor * 100 / total else 0

            val deltaPercent: Int =
                if (it.previous == null || it.previous == 0L) 0
                else ((it.spentMinor - it.previous) * 100.0 / it.previous).roundToInt()

            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(dimensions.cornerRadius))
                    .clickable { onCategory(it.category) }
                    .padding(
                        horizontal = dimensions.contentPadding,
                        vertical = dimensions.spacingSmall
                    ),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier
                        .size(10.dp)
                        .background(
                            if (percent >= MIN_PERCENT) it.category.getColor() else LocalChartColors.current.gray,
                            CircleShape
                        )
                )
                Spacer(Modifier.width(4.dp))
                MediumText(
                    stringResource(it.category.labelRes),
                    Modifier.weight(1f),
                )
                Column(horizontalAlignment = Alignment.End) {
                    MediumText(formatMoney(it.spentMinor))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        SmallGrayText("${percent}%")
                        if (deltaPercent != 0) {
                            SmallGrayText(" · ")
                            SmallGrayText(
                                when {
                                    deltaPercent > 0 -> "▲${deltaPercent}%"
                                    else -> "▼${-deltaPercent}%"
                                },
                                color = if (deltaPercent > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }
            }
        }

        if (categories.size > 5) {
            CustomTextButton(
                onClick = { expanded = !expanded },
                buttonText = if (expanded) "Згорнути" else "Показати всі (${categories.size - 5})"
            )
        }
    }
}