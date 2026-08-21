package com.kabi.sodium.tracker.data

import android.os.SystemClock
import android.util.Log
import com.kabi.sodium.tracker.BuildConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URLEncoder
import java.net.URL

data class RemoteFood(val id: String, val name: String, val brand: String?, val summary: String) {
    val subtitle: String
        get() = brand?.takeIf { it.isNotBlank() }
            ?: summary.substringBefore(" - ").takeIf { it.isNotBlank() }
            ?: "FatSecret"
}

/**
 * Optional nutrition lookup through an app-owned HTTPS proxy. The proxy holds
 * the FatSecret OAuth client secret; no reusable credential is shipped in the
 * APK. With no FATSECRET_PROXY_URL, Pinch quietly uses its local shelf only.
 *
 * Contract:
 * GET {proxy}/search?q=... -> {"foods":[{"id","name","brand","summary"}]}
 * GET {proxy}/food/{id}   -> {"name","serving","sodiumMg","calories"}
 */
object FatSecretService {
    const val LOG_TAG = "PinchFatSecret"
    const val ID_PREFIX = "fs-"

    init {
        Log.i(LOG_TAG, configurationSummary("service initialized"))
    }

    val isEnabled: Boolean
        get() = BuildConfig.FATSECRET_PROXY_URL.startsWith("https://") &&
            BuildConfig.PINCH_PROXY_API_KEY.isNotBlank()

    suspend fun search(query: String): List<RemoteFood> = withContext(Dispatchers.IO) {
        val startedAt = SystemClock.elapsedRealtime()
        val normalized = query.trim()
        Log.d(LOG_TAG, "search start queryLength=${normalized.length} enabled=$isEnabled")
        if (!isEnabled) {
            Log.w(LOG_TAG, configurationSummary("search skipped"))
            return@withContext emptyList()
        }
        try {
            val root = get("${baseUrl()}/search?q=${URLEncoder.encode(normalized, "UTF-8")}")
            val foods = root.optJSONArray("foods") ?: JSONArray()
            val results = (0 until foods.length()).mapNotNull { index ->
                val item = foods.optJSONObject(index) ?: return@mapNotNull null
                val id = item.optString("id")
                val name = item.optString("name")
                if (id.isBlank() || name.isBlank()) null else RemoteFood(
                    id = id,
                    name = name,
                    brand = item.optString("brand").takeIf { it.isNotBlank() },
                    summary = item.optString("summary"),
                )
            }
            Log.i(LOG_TAG, "search success results=${results.size} durationMs=${SystemClock.elapsedRealtime() - startedAt}")
            results
        } catch (cancelled: CancellationException) {
            Log.d(LOG_TAG, "search cancelled because a newer query replaced it")
            throw cancelled
        } catch (error: Exception) {
            Log.e(LOG_TAG, "search failed durationMs=${SystemClock.elapsedRealtime() - startedAt}", error)
            throw error
        }
    }

    suspend fun details(id: String): FoodItem = withContext(Dispatchers.IO) {
        val startedAt = SystemClock.elapsedRealtime()
        Log.d(LOG_TAG, "details start foodId=$id")
        try {
            val item = get("${baseUrl()}/food/${URLEncoder.encode(id, "UTF-8")}")
            val detail = FoodItem(
                id = ID_PREFIX + id,
                name = item.getString("name"),
                serving = item.optString("serving", "1 serving"),
                mg = item.getInt("sodiumMg"),
                category = FoodCategory.CUSTOM,
                calories = item.optInt("calories").takeIf { item.has("calories") },
            )
            Log.i(LOG_TAG, "details success foodId=$id sodiumMg=${detail.mg} durationMs=${SystemClock.elapsedRealtime() - startedAt}")
            detail
        } catch (cancelled: CancellationException) {
            Log.d(LOG_TAG, "details cancelled foodId=$id")
            throw cancelled
        } catch (error: Exception) {
            Log.e(LOG_TAG, "details failed foodId=$id durationMs=${SystemClock.elapsedRealtime() - startedAt}", error)
            throw error
        }
    }

    private fun baseUrl(): String = BuildConfig.FATSECRET_PROXY_URL.trimEnd('/')

    fun configurationSummary(prefix: String = "configuration"): String {
        val proxyHost = runCatching { URL(BuildConfig.FATSECRET_PROXY_URL).host }
            .getOrDefault("invalid")
        return "$prefix: proxyHost=$proxyHost apiKeyConfigured=${BuildConfig.PINCH_PROXY_API_KEY.isNotBlank()} enabled=$isEnabled"
    }

    private fun get(url: String): JSONObject {
        val startedAt = SystemClock.elapsedRealtime()
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 12_000
            readTimeout = 12_000
            setRequestProperty("Accept", "application/json")
            setRequestProperty("X-Pinch-Platform", "android")
            setRequestProperty("Authorization", "Bearer ${BuildConfig.PINCH_PROXY_API_KEY}")
        }
        Log.d(LOG_TAG, "HTTP GET start host=${connection.url.host} path=${connection.url.path} platform=android")
        val status = connection.responseCode
        val path = connection.url.path
        val stream = if (status in 200..299) connection.inputStream else connection.errorStream
        val body = stream.bufferedReader().use { it.readText() }
        Log.d(LOG_TAG, "HTTP GET path=$path status=$status bytes=${body.length} durationMs=${SystemClock.elapsedRealtime() - startedAt}")
        if (status != 200) {
            Log.e(LOG_TAG, "HTTP GET failed path=$path status=$status body=${body.take(300)}")
            error("Nutrition lookup failed ($status).")
        }
        return JSONObject(body)
    }
}
