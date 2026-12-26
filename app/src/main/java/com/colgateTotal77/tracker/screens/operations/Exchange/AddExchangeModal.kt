package com.colgateTotal77.tracker.screens.operations.Exchange

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.colgateTotal77.tracker.R
import com.colgateTotal77.tracker.core.enums.Currency
import com.colgateTotal77.tracker.core.enums.startMillis
import com.colgateTotal77.tracker.core.parseInputToMinor
import com.colgateTotal77.tracker.core.ui.AppModalBottomSheet
import com.colgateTotal77.tracker.core.ui.CustomButton
import com.colgateTotal77.tracker.core.ui.DatePickerModal
import com.colgateTotal77.tracker.core.ui.DateTimeInputField
import com.colgateTotal77.tracker.core.ui.InputWithDropdown
import com.colgateTotal77.tracker.core.ui.theme.LocalDimensions
import com.colgateTotal77.tracker.screens.overview.ExchangeRatesPreferences
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate

fun calculateAmountInput(
    amountMinor: Long,
    fromCurrency: Currency,
    toCurrency: Currency,
    exchangeRates: ExchangeRatesPreferences,
): String {
    fun uahRate(currency: Currency): BigDecimal? {
        val rate =
            if (currency == Currency.UAH) 1.0 else exchangeRates.exchangeRatesMap[currency] ?: 1.0
        return rate.takeIf { it.isFinite() && it > 0 }?.let(BigDecimal::valueOf)
    }

    val fromRate = uahRate(fromCurrency) ?: return ""
    val toRate = uahRate(toCurrency) ?: return ""
    return BigDecimal.valueOf(amountMinor).multiply(fromRate)
        .divide(toRate.multiply(BigDecimal(100)), 2, RoundingMode.HALF_UP)
        .toPlainString()
}

@Composable
fun AddExchangeModal(
    exchangeRates: ExchangeRatesPreferences,
    onDismiss: () -> Unit,
    onAdd: (
        fromAmountMinor: Long,
        fromCurrency: Currency,
        toAmountMinor: Long,
        toCurrency: Currency,
        date: Long
    ) -> Unit,
) {
    val dimensions = LocalDimensions.current

    var isDatePickerOpen by remember { mutableStateOf(false) }

    var fromAmountInput by remember { mutableStateOf<String?>(null) }
    var fromCurrency by remember { mutableStateOf(Currency.USD) }

    var toAmountInput by remember { mutableStateOf<String?>(null) }
    var toCurrency by remember { mutableStateOf(Currency.UAH) }
    var selectedDate by remember { mutableStateOf(LocalDate.now()) }

    val displayedFromAmount = fromAmountInput
        ?: parseInputToMinor(toAmountInput)?.let {
            calculateAmountInput(it, toCurrency, fromCurrency, exchangeRates)
        }

    val displayedToAmount = toAmountInput
        ?: parseInputToMinor(fromAmountInput)?.let {
            calculateAmountInput(it, fromCurrency, toCurrency, exchangeRates)
        }

    val fromAmountMinor = parseInputToMinor(displayedFromAmount)?.takeIf { it > 0 }
    val toAmountMinor = parseInputToMinor(displayedToAmount)?.takeIf { it > 0 }

    val effectiveRate = remember(fromAmountMinor, toAmountMinor) {
        if (fromAmountMinor == null || toAmountMinor == null) null
        else BigDecimal.valueOf(toAmountMinor)
            .divide(BigDecimal.valueOf(fromAmountMinor), 6, RoundingMode.HALF_UP)
            .stripTrailingZeros().toPlainString()
    }

    AppModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier.padding(dimensions.screenHorizontalPadding),
            verticalArrangement = Arrangement.spacedBy(dimensions.spacingMedium)
        ) {
            Text(stringResource(R.string.add_exchange), style = MaterialTheme.typography.titleLarge)

            InputWithDropdown(
                value = displayedFromAmount ?: "",
                onValueChange = {
                    fromAmountInput = it
                    if (toAmountInput == "") toAmountInput = null
                },
                selectedInDropdown = fromCurrency,
                dropdownItems = Currency.entries,
                onDropdownSelect = { newCurrency ->
                    if (newCurrency == toCurrency) toCurrency = fromCurrency
                    fromCurrency = newCurrency
                },
                dropdownItemText = { it.dropdownTextSmall },
                label = stringResource(R.string.exchange_you_pay),
                dropdownContentDescription = stringResource(
                    R.string.select_item,
                    stringResource(R.string.currency)
                ),
            )

            InputWithDropdown(
                value = displayedToAmount ?: "",
                onValueChange = {
                    toAmountInput = it
                    if (fromAmountInput == "") fromAmountInput = null
                },
                selectedInDropdown = toCurrency,
                dropdownItems = Currency.entries,
                onDropdownSelect = { newCurrency ->
                    if (newCurrency == fromCurrency) fromCurrency = toCurrency
                    toCurrency = newCurrency
                },
                dropdownItemText = { it.dropdownTextSmall },
                label = stringResource(R.string.exchange_you_receive),
                dropdownContentDescription = stringResource(
                    R.string.select_item,
                    stringResource(R.string.currency)
                ),
            )

            if (effectiveRate != null) {
                Text(
                    stringResource(
                        R.string.exchange_rate,
                        fromCurrency.code,
                        effectiveRate,
                        toCurrency.code
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            DateTimeInputField(
                value = selectedDate,
                onDatePickerModalOpen = { isDatePickerOpen = true },
            )

            CustomButton(
                onClick = {
                    if (fromAmountMinor == null || toAmountMinor == null) return@CustomButton

                    onAdd(
                        fromAmountMinor,
                        fromCurrency,
                        toAmountMinor,
                        toCurrency,
                        selectedDate.startMillis()
                    )
                },
                buttonText = stringResource(R.string.save_exchange),
                enabled = fromAmountMinor != null && toAmountMinor != null,
                modifier = Modifier.fillMaxWidth(),
            )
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
