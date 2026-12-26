package com.colgateTotal77.tracker.screens.operations.Camera.fiscal

import com.colgateTotal77.tracker.core.ProductNameNormalizer
import com.colgateTotal77.tracker.core.enums.getPackData
import com.colgateTotal77.tracker.core.enums.isWeight
import org.w3c.dom.Element
import kotlin.math.roundToInt

object PrroCheckParser {

    fun parse(root: Element): FiscalCheck {
        val head = firstElement(root, "CHECKHEAD")
        val total = firstElement(root, "CHECKTOTAL")
        val body = firstElement(root, "CHECKBODY")

        val orderDate = head?.textOf("ORDERDATE")
        val orderTime = head?.textOf("ORDERTIME")
        val dateTime =
            listOfNotNull(orderDate, orderTime).joinToString("").takeIf { it.isNotBlank() }

        return FiscalCheck(
            fiscalNumber = head?.textOf("CASHREGISTERNUM"),
            tin = head?.textOf("TIN"),
            receiptNumber = head?.textOf("ORDERNUM"),
            date = dateTime?.toEpochMillis("ddMMyyyyHHmmss") ?: System.currentTimeMillis(),
            amountMinor = total?.textOf("SUM")?.toMinorMinor() ?: 0,
            items = elements(body ?: root, "ROW").map(::parseItem),
        )
    }

    private fun parseItem(element: Element): FiscalItem {
        val name = element.textOf("NAME")?.let(ProductNameNormalizer::repairDisplay) ?: ""
        val quantity = element.textOf("AMOUNT")?.toDoubleOrNull()
            ?.let { (it * 1000).roundToInt() } ?: 1000
        val parsedPackage = name.getPackData()
        val price = element.textOf("PRICE")?.toMinorMinor()
        val cost = element.textOf("COST")?.toMinorMinor() ?: 0

        return FiscalItem(
            position = element.attr("ROWNUM")?.toIntOrNull(),
            name = element.textOf("NAME")?.let(ProductNameNormalizer::repairDisplay) ?: "",
            displayName = name.removeRange(parsedPackage.range),
            barcode = null,
            packageUnit = parsedPackage.unit,
            packageAmount = parsedPackage.amount,
            quantity = quantity,
            isWeight = name.isWeight(quantity),
            unitPriceMinor = price ?: (cost * 1000 / quantity),
            totalMinor = cost,
        )
    }
}
