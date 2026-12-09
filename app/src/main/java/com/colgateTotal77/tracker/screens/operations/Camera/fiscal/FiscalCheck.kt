package com.colgateTotal77.tracker.screens.operations.Camera.fiscal

import com.colgateTotal77.tracker.core.enums.PackageUnit

data class FiscalCheck(
    val fiscalNumber: String? = null,
    val tin: String? = null,
    val receiptNumber: String? = null,
    val date: Long,
    val amountMinor: Long,
    val items: List<FiscalItem> = emptyList(),
)

data class FiscalItem(
    val position: Int? = null,
    val name: String,
    val displayName: String,
    val barcode: String? = null,
    val quantity: Int,
    val packageUnit: PackageUnit?,
    val packageAmount: Int?,
    val isWeight: Boolean,
    val unitPriceMinor: Long,
    val totalMinor: Long,
)
