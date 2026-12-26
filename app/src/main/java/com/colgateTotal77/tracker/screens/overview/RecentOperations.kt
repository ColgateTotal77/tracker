package com.colgateTotal77.tracker.screens.overview

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.colgateTotal77.tracker.R
import com.colgateTotal77.tracker.core.database.operation.OperationForOverview
import com.colgateTotal77.tracker.core.enums.OperationId
import com.colgateTotal77.tracker.core.ui.Card
import com.colgateTotal77.tracker.core.ui.CustomIconButton
import com.colgateTotal77.tracker.core.ui.theme.LocalDimensions

@Composable
fun RecentOperations(
    operations: List<OperationForOverview>,
    onOperation: (OperationId) -> Unit,
    onQrCode: () -> Unit
) {
    val dimensions = LocalDimensions.current

    Card {
        Row(
            modifier = Modifier
                .padding(horizontal = dimensions.contentPadding)
                .padding(top = dimensions.spacingSmall),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.recent_operations),
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleMedium,
            )

            CustomIconButton(onClick = onQrCode) {
                Icon(
                    Icons.Default.QrCode2,
                    contentDescription = stringResource(R.string.open_camera)
                )
            }
        }

        operations.forEach { operation ->
            operation.expense?.let {
                key("${operation.operation.type}:${it.expense.id}") {
                    ExpenseCard(
                        it,
                        onClick = {
                            onOperation(
                                OperationId(
                                    id = it.expense.id,
                                    type = operation.operation.type
                                )
                            )
                        }
                    )
                }
            }
            operation.income?.let {
                key("${operation.operation.type}:${it.id}") {
                    IncomeCard(
                        it,
                        onClick = {
                            onOperation(
                                OperationId(
                                    id = it.id,
                                    type = operation.operation.type
                                )
                            )
                        }
                    )
                }
            }
            operation.exchange?.let {
                key("${operation.operation.type}:${it.id}") {
                    ExchangeCard(
                        it,
                        onClick = {
                            onOperation(
                                OperationId(
                                    id = it.id,
                                    type = operation.operation.type
                                )
                            )
                        }
                    )
                }
            }
        }
    }
}