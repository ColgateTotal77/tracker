package com.colgateTotal77.tracker.core.enums

import com.colgateTotal77.tracker.core.ProductNameNormalizer
import java.text.DecimalFormat

enum class PackageUnit(val label: String) {
    PCS("pcs"),
    KG("kg"),
    L("l"),
}

private val WEIGHT_TOKENS = setOf("ваг", "вага")
fun String.isWeight(quantity: Int?): Boolean {
    return split(Regex("""\s+""")).any { raw ->
        val token = ProductNameNormalizer.normalize(raw.trim('(', ')', '.', ','))
        token in WEIGHT_TOKENS || token.startsWith("вагов") || (quantity != null && quantity % 1000 != 0)
    }
}

data class Package(
    val amount: Int? = null,
    val unit: PackageUnit? = null,
    val range: IntRange = IntRange.EMPTY
)

fun String.getPackData(): Package {
    val match = Regex(
        """(?:(\d+)\s*[хx×*]\s*)?(\d+(?:[.,]\d+)?)\s*(кг|гр|г|мл|л|шт)(?!\p{L})""",
        RegexOption.IGNORE_CASE
    ).find(this) ?: return Package()

    val (multiplierStr, numberStr, unitStr) = match.destructured
    val number = numberStr.replace(',', '.').toDouble()
    val multiplier = multiplierStr.toIntOrNull() ?: 1

    val (factor, unit) = when (unitStr.lowercase()) {
        "кг" -> 1000.0 to PackageUnit.KG
        "г", "гр" -> 1.0 to PackageUnit.KG
        "л" -> 1000.0 to PackageUnit.L
        "мл" -> 1.0 to PackageUnit.L
        "шт" -> 1000.0 to PackageUnit.PCS
        else -> return Package()
    }

    return Package(
        amount = (number * factor * multiplier).toInt(),
        unit = unit,
        range = match.range,
    )
}

fun formatProductMeasure(packageUnit: PackageUnit, quantity: Int): String {
    val df = DecimalFormat("#.###")
    return when (packageUnit) {
        PackageUnit.PCS -> "${quantity / 1000}x"
        PackageUnit.KG -> if (quantity < 1000) "$quantity g" else "${df.format(quantity / 1000.0)} kg"
        PackageUnit.L -> if (quantity < 1000) "$quantity ml" else "${df.format(quantity / 1000.0)} l"
    }
}