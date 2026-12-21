package com.colgateTotal77.tracker.screens.operations.Expense

import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import com.colgateTotal77.tracker.R
import com.colgateTotal77.tracker.core.database.market.MarketChoice
import com.colgateTotal77.tracker.core.database.market.MarketEntity
import com.colgateTotal77.tracker.core.database.expense.ExpenseEntity
import com.colgateTotal77.tracker.core.enums.Currency
import com.colgateTotal77.tracker.core.enums.ExpenseSource
import com.colgateTotal77.tracker.core.filterDecimal
import com.colgateTotal77.tracker.core.parseInputToMinor
import com.colgateTotal77.tracker.core.ui.AppModalBottomSheet
import com.colgateTotal77.tracker.core.ui.CardWrapper
import com.colgateTotal77.tracker.core.ui.CustomButton
import com.colgateTotal77.tracker.core.ui.Dropdown
import com.colgateTotal77.tracker.core.ui.theme.LocalDimensions
import com.colgateTotal77.tracker.core.formatMoney
import com.colgateTotal77.tracker.core.ui.DateTimeInputField
import com.colgateTotal77.tracker.core.ui.DropdownInput
import com.colgateTotal77.tracker.core.enums.startMillis
import com.colgateTotal77.tracker.core.ui.DatePickerModal
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@Composable
fun EditExpenseModal(
    expense: ExpenseEntity,
    markets: List<MarketEntity>,
    onDismiss: () -> Unit,
    onUpdate: (amountMinor: Long, currency: Currency, selectedMarket: MarketChoice, date: Long) -> Unit,
) {
    val dimensions = LocalDimensions.current
    val context = LocalContext.current

    var isDatePickerOpen by remember { mutableStateOf(false) }

    var dropdownTouched by remember { mutableStateOf(false) }
    var amountInput by remember { mutableStateOf(formatMoney(expense.amountMinor)) }
    var currency by remember { mutableStateOf(expense.currency) }
    var selectedMarket by remember { mutableStateOf(markets.find { it.id == expense.marketId}) }
    var isMarketInputOpen by remember { mutableStateOf(false) }
    var selectedDate by remember { mutableStateOf(Instant.ofEpochMilli(expense.date).atZone(ZoneOffset.UTC).toLocalDate()) }

    val displayMarkets = remember(markets, selectedMarket) {
        val updatedMarkets = markets.map { if (it.id == selectedMarket?.id) selectedMarket!! else it }
        val validMarkets = updatedMarkets.filter { it.id == selectedMarket?.id || !it.name.isNullOrBlank() }

        if (selectedMarket?.id == 0 && updatedMarkets.none { it.id == 0 }) validMarkets + selectedMarket!!
        else validMarkets
    }

    AppModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetGesturesEnabled = !dropdownTouched,
    ) {
        CardWrapper(modifier = Modifier.padding(dimensions.screenHorizontalPadding)) {
            Column(verticalArrangement = Arrangement.spacedBy(dimensions.spacingMedium)) {
                Text(
                    stringResource(R.string.expense),
                    style = MaterialTheme.typography.titleLarge,
                )

                OutlinedTextField(
                    value = amountInput,
                    onValueChange = { amountInput = it.filterDecimal() },
                    label = { Text(stringResource(R.string.amount)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    enabled = expense.source == ExpenseSource.MANUAL,
                    modifier = Modifier.fillMaxWidth(),
                )

                Dropdown(
                    onTouchChange = { dropdownTouched = it },
                    items = Currency.entries,
                    selected = currency,
                    onSelect = { selectedCurrency ->
                        selectedCurrency?.let { currency = it }
                    },
                    itemText = { it.dropdownText(context) },
                    itemName = stringResource(R.string.currency),
                    modifier = Modifier.fillMaxWidth(),
                )

                DropdownInput(
                    onTouchChange = { dropdownTouched = it },
                    items = displayMarkets,
                    itemName = stringResource(R.string.market),
                    inputLabel = stringResource(R.string.market_name),
                    itemText = { it?.name ?: "" },
                    selected = selectedMarket,
                    onSelect = { selectedMarket = it },
                    modifier = Modifier.fillMaxWidth(),
                    onInputDone = { newName ->
                        val now = System.currentTimeMillis()

                        selectedMarket = markets.find {
                            it.name.orEmpty().trim().equals(newName, ignoreCase = true)
                        } ?: MarketEntity(
                            name = newName,
                            createdAt = now,
                            updatedAt = now,
                        )
                        true
                    },
                    isInputOpen = isMarketInputOpen,
                    onIsInputOpenChange = { isMarketInputOpen = it },
                    additionalBottomContent = {
                        CustomButton(
                            onClick = { isMarketInputOpen = true },
                            buttonText = stringResource(R.string.add_market),
                            icon = Icons.Rounded.Add,
                            modifier = Modifier.fillMaxWidth()
                        )
                    },
                )

                DateTimeInputField(
                    value = selectedDate,
                    onDatePickerModalOpen = { isDatePickerOpen = true }
                )

                CustomButton(
                    onClick = {
                        val amountMinor = parseInputToMinor(amountInput) ?: 0L

                        val market = selectedMarket?.let { m ->
                            when {
                                m.id == 0 && m.name != null -> MarketChoice.New(m.name!!)
                                m.id > 0 -> MarketChoice.Existing(m)
                                else -> MarketChoice.None
                            }
                        } ?: MarketChoice.None

                        onUpdate(amountMinor, currency, market, selectedDate.startMillis())
                    },
                    buttonText = stringResource(R.string.save_expense),
                    enabled = isMarketInputOpen,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }

    if (isDatePickerOpen) {
        DatePickerModal(
            selectedDate = selectedDate,
            onConfirm = { newDate -> selectedDate = newDate },
            onDismiss = { isDatePickerOpen = false }
        )
    }
}
