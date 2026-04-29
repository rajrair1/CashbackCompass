package com.group.cashbackcompass.repository

import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.util.Log
import com.group.cashbackcompass.data.places.GooglePlacesNearbyClient
import com.group.cashbackcompass.model.Store
import com.group.cashbackcompass.model.StoreCategory
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

class StoreRepository(context: Context) {

    companion object {
        private const val TAG = "CashbackStores"

        private fun readMapsApiKey(context: Context): String {
            return try {
                val appInfo =
                    context.packageManager.getApplicationInfo(context.packageName, PackageManager.GET_META_DATA)
                appInfo.metaData?.getString("com.google.android.geo.API_KEY").orEmpty()
            } catch (_: PackageManager.NameNotFoundException) {
                Log.e(TAG, "Unable to read Maps API key from manifest meta-data")
                ""
            }
        }

        val sampleStores = listOf(
            Store("kroger-newport", "Kroger - Newport", StoreCategory.GROCERY, 39.0906, -84.4958),
            Store("kroger-covington", "Kroger - Covington", StoreCategory.GROCERY, 39.0838, -84.5088),
            Store("kroger-cold-spring", "Kroger - Cold Spring", StoreCategory.GROCERY, 39.0099, -84.4392),
            Store("meijer-florence", "Meijer - Florence", StoreCategory.GROCERY, 38.9962, -84.6532),
            Store("walmart-florence", "Walmart - Florence", StoreCategory.GROCERY, 38.9916, -84.6499),
            Store("wholefoods-cincy", "Whole Foods - Cincinnati", StoreCategory.GROCERY, 39.1566, -84.4445),
            Store("aldi-norwood", "ALDI - Norwood", StoreCategory.GROCERY, 39.1615, -84.4565),
            Store("speedway-newport", "Speedway - Newport", StoreCategory.GAS, 39.0877, -84.4898),
            Store("shell-covington", "Shell - Covington", StoreCategory.GAS, 39.0795, -84.5143),
            Store("bp-florence", "BP - Florence", StoreCategory.GAS, 38.9986, -84.6492),
            Store("thorntons-cincy", "Thorntons - Cincinnati", StoreCategory.GAS, 39.1188, -84.5109),
            Store("marathon-oakley", "Marathon - Oakley", StoreCategory.GAS, 39.1534, -84.4318),
            Store("speedway-westwood", "Speedway - Westwood", StoreCategory.GAS, 39.1461, -84.5990)
        )
    }

    private val placesClient: GooglePlacesNearbyClient? =
        readMapsApiKey(context.applicationContext).takeIf { it.isNotBlank() }?.let {
            GooglePlacesNearbyClient(it)
        }

    private val knownStoresById = ConcurrentHashMap<String, Store>().apply {
        sampleStores.forEach { put(it.id, it) }
    }

    suspend fun fetchNearbyStores(
        userLatitude: Double?,
        userLongitude: Double?,
        radiusMiles: Double = 50.0
    ): List<StoreDistance> {
        if (userLatitude == null || userLongitude == null) {
            return emptyList()
        }

        if (placesClient == null) {
            Log.w(TAG, "Places client unavailable — using bundled sample stores only")
            return sampleDistances(userLatitude, userLongitude, radiusMiles)
        }

        val candidates = placesClient.fetchMergedNearby(userLatitude, userLongitude)
        if (candidates.isEmpty()) {
            Log.w(TAG, "Places returned 0 results — falling back to sample data")
            return sampleDistances(userLatitude, userLongitude, radiusMiles)
        }

        val storesWithDistance = candidates.mapNotNull { candidate ->
            val category = categorizeTypes(candidate.types)
            val store = candidate.toStore(category)
            rememberStore(store)
            val meters = FloatArray(1)
            Location.distanceBetween(
                userLatitude,
                userLongitude,
                store.latitude,
                store.longitude,
                meters
            )
            val miles = meters[0] / 1609.34
            if (miles <= radiusMiles) {
                StoreDistance(store = store, miles = miles)
            } else {
                null
            }
        }

        return storesWithDistance
            .sortedBy { it.miles ?: Double.MAX_VALUE }
            .take(GooglePlacesNearbyClient.MAX_MARKERS_UI)
    }

    fun getStoreById(storeId: String): Store? =
        knownStoresById[storeId] ?: sampleStores.firstOrNull { it.id == storeId }

    fun getDistanceMiles(
        userLatitude: Double?,
        userLongitude: Double?,
        store: Store
    ): Double? {
        if (userLatitude == null || userLongitude == null) return null
        val meters = FloatArray(1)
        Location.distanceBetween(
            userLatitude,
            userLongitude,
            store.latitude,
            store.longitude,
            meters
        )
        return meters[0] / 1609.34
    }

    private fun rememberStore(store: Store) {
        knownStoresById[store.id] = store
    }

    private fun sampleDistances(userLatitude: Double, userLongitude: Double, radiusMiles: Double): List<StoreDistance> {
        return sampleStores.mapNotNull { store ->
            val meters = FloatArray(1)
            Location.distanceBetween(
                userLatitude,
                userLongitude,
                store.latitude,
                store.longitude,
                meters
            )
            val miles = meters[0] / 1609.34
            if (miles <= radiusMiles) StoreDistance(store = store, miles = miles) else null
        }.sortedBy { it.miles ?: Double.MAX_VALUE }
    }

    private fun categorizeTypes(types: List<String>): StoreCategory {
        val hints = types.map { it.lowercase(Locale.US) }.toSet()

        val supermarketLike = setOf(
            "supermarket",
            "grocery_or_supermarket",
            "bakery",
            "food",
            "liquor_store",
        )

        return when {
            hints.contains("gas_station") -> StoreCategory.GAS
            hints.any { it in supermarketLike } -> StoreCategory.GROCERY
            hints.contains("convenience_store") -> StoreCategory.GROCERY
            hints.contains("store") -> StoreCategory.GROCERY
            else -> StoreCategory.GROCERY
        }
    }
}

data class StoreDistance(
    val store: Store,
    val miles: Double?
)
