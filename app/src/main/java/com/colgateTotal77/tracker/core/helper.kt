package com.colgateTotal77.tracker.core

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun formatTimestamp(timestamp: Long): String {
    val formatter = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
    return formatter.format(Date(timestamp))
}

fun formatMoney(minorUnits: Number, decimals: Boolean = true): String {
    return BigDecimal(minorUnits.toLong())
        .divide(BigDecimal(100), if (decimals) 2 else 0, RoundingMode.HALF_UP)
        .toPlainString()
}

fun parseInputToMinor(input: String?): Long? {
    return runCatching {
        input?.toBigDecimalOrNull()
            ?.movePointRight(2)
            ?.setScale(0, RoundingMode.HALF_UP)
            ?.longValueExact()
    }.getOrNull()
}

fun String.filterDecimal() = filter { it.isDigit() || it == '.' || it == ',' }.replace(',', '.')
fun String.filterDecimalWithMinus() =
    (if (startsWith("-")) "-" else "") + removePrefix("-").filterDecimal()

private val STOP_TOKENS: Set<String> = setOf(
    "п/ет", "п/е", "м/уп", "м/у", "ж/б", "ф/пак", "д/пак", "д/п", "к/уп", "б/уп", "без/уп",
    "п/бут", "п/стакан", "пет", "тет", "карт/лоток", "уп", "фас",
    "ваг", "вага", "вагов", "ваговий", "вагова",
).map(ProductNameNormalizer::normalize).toSet()

private fun isCutStop(token: String): Boolean {
    val trimmed = token.trim('(', ')', '.', ',', '#')
    return trimmed.isNotEmpty() && STOP_TOKENS.any { it.startsWith(trimmed) && it != trimmed }
}

fun String.getTokensForCompare(): List<String> {
    val tokens = this.removePrefix("#")
        .split(whitespacesRegex)
        .filter {
            it.isNotEmpty() &&
                    it.trim('(', ')', '.', ',', '#') !in STOP_TOKENS &&
                    it.none(Char::isDigit)
        }
        .toMutableList()

    if (tokens.isNotEmpty() && isCutStop(tokens.last())) tokens.removeAt(tokens.lastIndex)

    return tokens
}

private val whitespacesRegex = Regex("""\s+""")
private val otherNumbersRegex = Regex("""\d+(?:[.,]\d+)?""")
fun scoreSimilarity(newDisplayName: String, displayNameToCompare: String): Double {
    val newOtherNumbers =
        otherNumbersRegex.findAll(newDisplayName).map { it.value.replace(',', '.') }.toSet()
    val displayNameToCompareOtherNumbers =
        otherNumbersRegex.findAll(displayNameToCompare).map { it.value.replace(',', '.') }.toSet()
    if (newOtherNumbers != displayNameToCompareOtherNumbers) return 0.0

    val newTokens = newDisplayName.getTokensForCompare()
    val tokensToCompare = displayNameToCompare.getTokensForCompare()

    val used = BooleanArray(tokensToCompare.size)
    var total = 0.0

    for (token in newTokens) {
        var best = 0.0
        var bestIndex = -1

        for (compareTokenIndex in tokensToCompare.indices) {
            if (used[compareTokenIndex]) continue
            val score = compareTokens(token, tokensToCompare[compareTokenIndex])
            if (score > best) {
                best = score
                bestIndex = compareTokenIndex
            }
        }

        if (bestIndex >= 0) {
            used[bestIndex] = true
            total += best
        }
    }

    return total / maxOf(newTokens.size, tokensToCompare.size)
}

private fun compareTokens(tokenA: String, tokenB: String): Double {
    if (tokenA == tokenB) return 1.0
    if (tokenA == "не$tokenB" || tokenB == "не$tokenA") return 0.0
    if (minOf(tokenA.length, tokenB.length) >= 3 && (tokenA.startsWith(tokenB) || tokenB.startsWith(
            tokenA
        ))
    ) return jaro(tokenA, tokenB)

    return jaroWinkler(tokenA, tokenB).takeIf { it >= 0.85 } ?: 0.0
}

private fun jaro(tokenA: String, tokenB: String): Double {
    val window = maxOf(tokenA.length, tokenB.length) / 2 - 1
    val usedA = BooleanArray(tokenA.length)
    val usedB = BooleanArray(tokenB.length)
    var matches = 0

    for (i in tokenA.indices) {
        val from = maxOf(0, i - window)
        val to = minOf(tokenB.length - 1, i + window)
        for (j in from..to) {
            if (!usedB[j] && tokenA[i] == tokenB[j]) {
                usedA[i] = true
                usedB[j] = true
                matches++
                break
            }
        }
    }
    if (matches == 0) return 0.0

    var transpositions = 0
    var k = 0
    for (i in tokenA.indices) {
        if (!usedA[i]) continue
        while (!usedB[k]) k++
        if (tokenA[i] != tokenB[k]) transpositions++
        k++
    }

    val matchesCount = matches.toDouble()
    return (matchesCount / tokenA.length + matchesCount / tokenB.length + (matchesCount - transpositions / 2.0) / matchesCount) / 3.0
}

fun jaroWinkler(tokenA: String, tokenB: String): Double {
    val j = jaro(tokenA, tokenB)
    var prefix = 0

    while (prefix < 4 && prefix < tokenA.length && prefix < tokenB.length && tokenA[prefix] == tokenB[prefix]) prefix++

    return j + prefix * 0.1 * (1 - j)
}