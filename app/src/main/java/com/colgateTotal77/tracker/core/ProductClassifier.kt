package com.colgateTotal77.tracker.core

import android.content.Context
import com.colgateTotal77.tracker.core.enums.Category
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.tensorflow.lite.Interpreter
import java.io.FileInputStream
import java.nio.channels.FileChannel

private const val MIN_CONFIDENCE = 0.6f
private const val BUCKETS = 1 shl 17
private const val MAX_LEN = 160
private val NGRAMS = intArrayOf(2, 3, 4)
private val APOS = setOf('\'', '`', '´', '‘', '’', 'ʼ', '＇')
private val HOMO = mapOf(
    'a' to 'а', 'c' to 'с', 'e' to 'е', 'i' to 'і',
    'o' to 'о', 'p' to 'р', 'x' to 'х', 'y' to 'у'
)

class ProductClassifier(context: Context) {
    private val appContext = context.applicationContext
    private val lock = Any()
    private var interpreter: Interpreter? = null
    private var classes: List<String> = emptyList()

    private fun loadModel(context: Context): Interpreter {
        interpreter?.let { return it }
        val assets = context.applicationContext.assets
        classes = Json.parseToJsonElement(
            assets.open("labels.json").bufferedReader().use { it.readText() })
            .jsonObject["classes"]!!.jsonArray.map { it.jsonPrimitive.content }
        val fd = assets.openFd("categorizer.tflite")
        val buffer = FileInputStream(fd.fileDescriptor).channel
            .map(FileChannel.MapMode.READ_ONLY, fd.startOffset, fd.declaredLength)

        interpreter = Interpreter(buffer)

        return interpreter!!
    }

    fun classify(name: String): Category {
        synchronized(lock) {
            val model = loadModel(appContext)
            val output = arrayOf(FloatArray(classes.size))
            model.run(arrayOf(featureIds(name)), output)

            val best = output[0].withIndex().maxBy { it.value }

            return if (best.value >= MIN_CONFIDENCE) Category.fromId(classes[best.index]) else Category.OTHER
        }
    }

    private fun normalizeForModel(text: String): String {
        val mapped = buildString(text.length) {
            for (ch in text.lowercase()) {
                append(
                    when {
                        ch == 'ё' -> 'e'
                        ch in APOS -> '\''
                        ch.isDigit() -> '0'
                        ch.isLetter() || ch == '%' || ch == '\'' -> HOMO[ch] ?: ch
                        else -> ' '
                    }
                )
            }
        }

        return mapped
    }

    private fun fnv1a32(bytes: ByteArray): Long {
        var h = 0x811C9DC5L
        for (b in bytes) {
            h = h xor (b.toLong() and 0xFF); h = (h * 0x01000193L) and 0xFFFFFFFFL
        }
        return h
    }

    internal fun featureIds(text: String): IntArray {
        val ids = IntArray(MAX_LEN)
        var n = 0
        for (w in normalizeForModel(text).split(' ')) {
            if (w.isEmpty()) continue
            val feats = sequence {
                yield("w:$w")
                val cps = "<$w>".codePoints().toArray()
                for (g in NGRAMS) for (i in 0..cps.size - g) yield(String(cps, i, g))
            }
            for (f in feats) {
                if (n == MAX_LEN) return ids
                ids[n++] = 1 + (fnv1a32(f.toByteArray(Charsets.UTF_8)) % (BUCKETS - 1)).toInt()
            }
        }
        return ids
    }
}