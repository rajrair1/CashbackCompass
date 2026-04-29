package com.group.cashbackcompass.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.os.Looper
import android.util.Log
import androidx.core.content.ContextCompat
import com.google.android.gms.location.Priority
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.io.IOException
import java.util.Locale

private const val TAG = "LocationService"

data class UserLocation(
    val latitude: Double,
    val longitude: Double,
    val addressLine: String? = null
) {
    fun displayText(): String {
        val readableAddress = addressLine?.takeIf { it.isNotBlank() }
        return readableAddress ?: String.format(Locale.getDefault(), "%.5f, %.5f", latitude, longitude)
    }
}

class LocationService(private val context: Context) {
    private val fusedLocationClient = LocationServices.getFusedLocationProviderClient(context)
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _userLocation = MutableStateFlow<UserLocation?>(null)
    val userLocation: StateFlow<UserLocation?> = _userLocation.asStateFlow()
    private var locationUpdatesActive = false
    private val locationCallback = object : LocationCallback() {
        override fun onLocationResult(locationResult: LocationResult) {
            val location = locationResult.lastLocation ?: return
            updateUserLocation(location)
        }
    }

    fun hasAnyLocationPermission(): Boolean {
        val fineGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarseGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        return fineGranted || coarseGranted
    }

    @SuppressLint("MissingPermission")
    fun refreshCurrentLocation() {
        startLocationUpdates()
    }

    @SuppressLint("MissingPermission")
    fun startLocationUpdates() {
        if (!hasAnyLocationPermission()) return
        if (locationUpdatesActive) return
        locationUpdatesActive = true
        val tokenSource = CancellationTokenSource()
        val locationRequest = LocationRequest.Builder(locationPriority(), 2_000L)
            .setMinUpdateIntervalMillis(1_000L)
            .build()

        fusedLocationClient.getCurrentLocation(locationPriority(), tokenSource.token)
            .addOnSuccessListener { location ->
                if (location != null) updateUserLocation(location)
            }
            .addOnFailureListener {
                fusedLocationClient.lastLocation
                    .addOnSuccessListener { lastLocation ->
                        if (lastLocation != null) updateUserLocation(lastLocation)
                    }
            }

        fusedLocationClient.requestLocationUpdates(locationRequest, locationCallback, Looper.getMainLooper())
            .addOnFailureListener {
                Log.e(TAG, "Failed to request location updates")
                locationUpdatesActive = false
            }
    }

    fun stopLocationUpdates() {
        if (!locationUpdatesActive) return
        fusedLocationClient.removeLocationUpdates(locationCallback)
        locationUpdatesActive = false
    }

    private fun locationPriority(): Int {
        return if (ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
        ) {
            Priority.PRIORITY_HIGH_ACCURACY
        } else {
            Priority.PRIORITY_BALANCED_POWER_ACCURACY
        }
    }

    private fun updateUserLocation(location: Location) {
        serviceScope.launch {
            val addressLine = resolveAddress(location.latitude, location.longitude)
            _userLocation.value = UserLocation(
                latitude = location.latitude,
                longitude = location.longitude,
                addressLine = addressLine
            )
        }
    }

    @Suppress("DEPRECATION")
    private fun resolveAddress(latitude: Double, longitude: Double): String? {
        if (!Geocoder.isPresent()) return null

        return try {
            val geocoder = Geocoder(context, Locale.getDefault())
            val addresses = geocoder.getFromLocation(latitude, longitude, 1)
            val address = addresses?.firstOrNull() ?: return null

            address.getAddressLine(0)?.takeIf { it.isNotBlank() }
                ?: listOfNotNull(address.locality, address.adminArea, address.countryName)
                    .joinToString(", ")
                    .takeIf { it.isNotBlank() }
        } catch (_: IllegalArgumentException) {
            Log.w(TAG, "Geocoding failed: IllegalArgumentException")
            null
        } catch (_: IOException) {
            Log.w(TAG, "Geocoding failed: IOException")
            null
        }
    }
}
