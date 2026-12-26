package com.colgateTotal77.tracker.screens.operations.Camera.fiscal

import android.util.Base64
import android.util.Log
import com.colgateTotal77.tracker.core.database.expense.ExpenseDraft
import com.colgateTotal77.tracker.core.database.expense.toDraft
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONException
import org.json.JSONObject
import java.net.URLDecoder
import java.nio.charset.Charset
import java.util.concurrent.TimeUnit

private const val TAG = "TaxApi"
private const val CHECK_ENDPOINT = "https://cabinet.tax.gov.ua/ws/api_public/rro/chkAllWeb"
internal const val CHECK_PAGE = "https://cabinet.tax.gov.ua/cashregs/check"
private const val CHECK_TYPE = "3"

data class FiscalQrParams(
    val date: String,
    val time: String?,
    val id: String,
    val sm: String,
    val fn: String,
) {
    val apiDateTime: String
        get() {
            val d = date.filter(Char::isDigit)
            val t = time.orEmpty().filter(Char::isDigit).padEnd(6, '0')
            return "${d.take(4)}-${d.substring(4, 6)}-${d.substring(6, 8)} " +
                    "${t.take(2)}:${t.substring(2, 4)}:${t.substring(4, 6)}"
        }
}

object TaxApi {
    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .callTimeout(10, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .build()

    fun parseQrLink(qrLink: String): FiscalQrParams? {
        val queryIndex = qrLink.indexOf('?')
        if (queryIndex == -1) return null

        val params = mutableMapOf<String, String>()
        qrLink.substring(queryIndex + 1).split('&').forEach { pair ->
            val eq = pair.indexOf('=')
            if (eq > 0) {
                val key = URLDecoder.decode(pair.substring(0, eq), "UTF-8")
                val value = URLDecoder.decode(pair.substring(eq + 1), "UTF-8")
                params[key] = value
            }
        }

        val date = params["date"] ?: return null
        val time = params["time"]
        val id = params["id"] ?: return null
        val sm = params["sm"] ?: return null
        val fn = params["fn"] ?: return null
        return FiscalQrParams(date = date, time = time, id = id, sm = sm, fn = fn)
    }

    private fun buildRequestUrl(params: FiscalQrParams, captcha: String): HttpUrl =
        CHECK_ENDPOINT.toHttpUrl().newBuilder()
            .addQueryParameter("date", params.apiDateTime)
            .addQueryParameter("type", CHECK_TYPE)
            .addQueryParameter("id", params.id)
            .addQueryParameter("captcha", captcha)
            .addQueryParameter("fn", params.fn)
            .addQueryParameter("sm", params.sm)
            .build()

    fun checkPageUrl(params: FiscalQrParams): String =
        CHECK_PAGE.toHttpUrl().newBuilder()
            .addQueryParameter("date", params.date)
            .apply { params.time?.let { addQueryParameter("time", it) } }
            .addQueryParameter("id", params.id)
            .addQueryParameter("sm", params.sm)
            .addQueryParameter("fn", params.fn)
            .build()
            .toString()

    suspend fun fetchCheckXml(params: FiscalQrParams, captcha: String): Pair<String, ByteArray> {
        val request = Request.Builder()
            .url(buildRequestUrl(params, captcha))
            .header(
                "User-Agent",
                "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 Chrome/120 Mobile Safari/537.36",
            )
            .get()
            .build()

        try {
            val (body, xmlBytes) = fetchOnce(request)
            return body to xmlBytes
        } catch (e: Exception) {
            throw e
        }
    }

    private suspend fun fetchOnce(request: Request): Pair<String, ByteArray> =
        withContext(Dispatchers.IO) {
            client.newBuilder().build().newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                Log.d(TAG, "checkXml HTTP ${response.code}: ${body.take(2000)}")

                val json = try {
                    JSONObject(body)
                } catch (e: JSONException) {
                    if (!response.isSuccessful) throw ReceiptHttpException(response.code)
                    throw ReceiptDataException("Tax API returned invalid JSON", e)
                }

                fun optField(name: String) =
                    json.optString(name).takeIf { it.isNotBlank() && it != "null" }

                val apiError = optField("error_description")
                if (apiError?.contains(
                        "CAPTCHA",
                        ignoreCase = true
                    ) == true
                ) throw CaptchaRequiredException(apiError)
                if ((response.code == 400 || response.isSuccessful) &&
                    apiError?.contains("Не знайдено", ignoreCase = true) == true
                ) throw ReceiptNotFoundException(apiError)
                if (!response.isSuccessful) throw ReceiptHttpException(response.code)

                val resultCode = optField("resultCode")
                val resultText = optField("resultText")

                val captchaUrl = optField("captchaUrl")
                if (captchaUrl != null && resultCode == null) throw CaptchaRequiredException()

                if (apiError != null) throw ReceiptApiException(
                    resultCode ?: optField("error").orEmpty(), apiError
                )
                if (resultCode != null && resultCode != "0") throw ReceiptApiException(
                    resultCode,
                    resultText.orEmpty()
                )

                val checkXml = optField("checkXml") ?: optField("check")
                ?: throw ReceiptDataException("Tax API response is missing receipt XML")
                val xmlBytes = try {
                    Base64.decode(checkXml, Base64.DEFAULT)
                } catch (e: IllegalArgumentException) {
                    throw ReceiptDataException("Tax API returned invalid receipt encoding", e)
                }
                body to xmlBytes
            }
        }

    suspend fun fetchFiscalCheck(params: FiscalQrParams, captcha: String): FetchedCheck =
        withContext(Dispatchers.IO) {
            val (responseBody, xmlBytes) = fetchCheckXml(params, captcha)
            val check = try {
                CheckXmlParser.parse(xmlBytes)
            } catch (e: Exception) {
                when (e) {
                    is CancellationException -> throw e
                    else -> throw ReceiptDataException("Could not parse receipt XML", e)
                }
            }

            val json = JSONObject(responseBody)
            val visual = json.optString("check")
                .takeIf { it.isNotBlank() }
                ?.let { String(Base64.decode(it, Base64.DEFAULT), Charsets.UTF_8) }
            val rawPayload = JSONObject().apply {
                put("xml", String(xmlBytes, CP1251).trim())
                if (visual != null) put("visual", visual)
            }.toString()

            FetchedCheck(check = check, rawPayload = rawPayload)
        }

    private val CP1251 = Charset.forName("windows-1251")
}

data class FetchedCheck(
    val check: FiscalCheck,
    val rawPayload: String,
)

fun FetchedCheck.toDraft(): ExpenseDraft =
    check.toDraft(rawFiscalPayload = rawPayload)