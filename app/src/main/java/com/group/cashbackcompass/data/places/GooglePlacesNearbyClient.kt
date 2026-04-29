package com.group.cashbackcompass.data.places

import android.util.Log
import com.group.cashbackcompass.model.Store
import com.group.cashbackcompass.model.StoreCategory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.supervisorScope
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject

class GooglePlacesNearbyClient(private val apiKey: String) {

    private val http = OkHttpClient()

    suspend fun fetchMergedNearby(latitude: Double, longitude: Double): List<PlaceCandidate> =
        withContext(Dispatchers.IO) {
            if (apiKey.isBlank()) {
                Log.w(TAG, "Places API skipped: empty API key")
                return@withContext emptyList()
            }

            supervisorScope {
                val jobs =
                    NearbyType.PLACE_TYPES.map { type ->
                        async { runNearbySearch(latitude, longitude, type) }
                    } + TEXT_QUERIES.map { query ->
                        async { runTextSearch(latitude, longitude, query) }
                    }

                val segments = jobs.map { deferred ->
                    runCatching { deferred.await() }
                        .onFailure { Log.e(TAG, "Places request failed", it) }
                        .getOrElse { emptyList() }
                }

                val merged = LinkedHashMap<String, PlaceCandidate>()
                segments.forEach { list ->
                    list.forEach { candidate -> merged.putIfAbsent(candidate.placeId, candidate) }
                }

                merged.values.toList()
            }
        }

    private fun runNearbySearch(latitude: Double, longitude: Double, type: String): List<PlaceCandidate> {
        val url = HttpUrl.Builder()
            .scheme("https")
            .host("maps.googleapis.com")
            .addPathSegment("maps")
            .addPathSegment("api")
            .addPathSegment("place")
            .addPathSegment("nearbysearch")
            .addPathSegment("json")
            .addQueryParameter("location", "$latitude,$longitude")
            .addQueryParameter("radius", RADIUS_METERS.toString())
            .addQueryParameter("type", type)
            .addQueryParameter("key", apiKey)
            .build()

        return executePlaceRequest(url.toString())
    }

    private fun runTextSearch(latitude: Double, longitude: Double, query: String): List<PlaceCandidate> {
        val url = HttpUrl.Builder()
            .scheme("https")
            .host("maps.googleapis.com")
            .addPathSegment("maps")
            .addPathSegment("api")
            .addPathSegment("place")
            .addPathSegment("textsearch")
            .addPathSegment("json")
            .addQueryParameter("query", query)
            .addQueryParameter("location", "$latitude,$longitude")
            .addQueryParameter("radius", RADIUS_METERS.toString())
            .addQueryParameter("key", apiKey)
            .build()

        return executePlaceRequest(url.toString())
    }

    private fun executePlaceRequest(urlString: String): List<PlaceCandidate> {
        val request = Request.Builder().url(urlString).get().build()
        http.newCall(request).execute().use { response ->
            val bodyString = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                Log.e(TAG, "HTTP ${response.code} — $bodyString")
                return emptyList()
            }
            val root = JSONObject(bodyString)
            val status = root.optString("status")
            if (status != "OK" && status != "ZERO_RESULTS") {
                Log.e(TAG, "Places response status=$status message=${root.optString("error_message")}")
                return emptyList()
            }

            val results = root.optJSONArray("results") ?: return emptyList()
            val parsed = mutableListOf<PlaceCandidate>()
            repeat(results.length()) { i ->
                val obj = results.getJSONObject(i)
                val geometry = obj.optJSONObject("geometry") ?: return@repeat
                val loc = geometry.optJSONObject("location") ?: return@repeat

                val placeId = obj.optString("place_id")
                val name = obj.optString("name")
                if (placeId.isBlank() || name.isBlank()) return@repeat

                val lat = loc.optDouble("lat")
                val lng = loc.optDouble("lng")

                val types = mutableListOf<String>()
                val typesArr = obj.optJSONArray("types")
                if (typesArr != null) {
                    repeat(typesArr.length()) { j ->
                        typesArr.optString(j).takeIf { it.isNotBlank() }?.let { types += it }
                    }
                }

                parsed.add(
                    PlaceCandidate(
                        placeId = placeId,
                        name = name,
                        latitude = lat,
                        longitude = lng,
                        types = types,
                    ),
                )
            }

            return parsed
        }
    }

    data class PlaceCandidate(
        val placeId: String,
        val name: String,
        val latitude: Double,
        val longitude: Double,
        val types: List<String>,
    ) {
        fun toStore(category: StoreCategory): Store = Store(
            id = placeId,
            name = name,
            category = category,
            latitude = latitude,
            longitude = longitude,
        )
    }

    companion object {
        private const val TAG = "CashbackPlaces"

        internal const val RADIUS_METERS = 8000

        internal const val MAX_MARKERS_UI = 25

        private val TEXT_QUERIES = listOf(
            "gas station near me",
            "grocery store near me",
            "Kroger near me",
            "Walmart near me",
        )

        internal object NearbyType {
            val PLACE_TYPES = listOf(
                "gas_station",
                "supermarket",
                "grocery_or_supermarket",
            )
        }
    }
}
