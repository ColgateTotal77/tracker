package com.colgateTotal77.tracker.screens.operations.Camera.fiscal

import org.w3c.dom.Element
import com.colgateTotal77.tracker.core.ProductNameNormalizer
import com.colgateTotal77.tracker.core.enums.getPackData
import com.colgateTotal77.tracker.core.enums.isWeight

object RroCheckParser {

    fun parse(root: Element): FiscalCheck {
        val dat = firstElement(root, "DAT")
        val entry = firstElement(root, "E")

        return FiscalCheck(
            fiscalNumber = dat?.attr("FN"),
            tin = dat?.attr("TN")?.filter { it.isDigit() },
            receiptNumber = entry?.attr("NO"),
            date = entry?.attr("TS")?.toEpochMillis("yyyyMMddHHmmss") ?: System.currentTimeMillis(),
            amountMinor = entry?.attr("SM")?.toLongOrNull() ?: 0,
            items = elements(root, "P").map(::parseItem),
        )
    }

    private fun parseItem(element: Element): FiscalItem {
        val name = element.attr("NM")?.let(ProductNameNormalizer::repairDisplay) ?: ""
        val totalMinor = element.attr("SM")?.toLongOrNull() ?: 0
        val quantity = element.attr("Q")?.toIntOrNull() ?: 1000
        val parsedPackage = name.getPackData()
        val unitPriceMinor = element.attr("PRC")?.toLongOrNull()
            ?: ((totalMinor) * 1000L / quantity)

        return FiscalItem(
            position = element.attr("N")?.toIntOrNull(),
            name = name,
            displayName = name.removeRange(parsedPackage.range),
            barcode = element.attr("CD"),
            quantity = quantity,
            packageUnit = parsedPackage.unit,
            packageAmount = parsedPackage.amount,
            isWeight = name.isWeight(quantity),
            unitPriceMinor = unitPriceMinor,
            totalMinor = totalMinor,
        )
    }
}
