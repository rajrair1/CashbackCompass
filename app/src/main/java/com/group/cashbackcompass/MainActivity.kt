package com.group.cashbackcompass

import android.Manifest
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import com.group.cashbackcompass.data.CashbackCompassDatabase
import com.group.cashbackcompass.location.LocationService
import com.group.cashbackcompass.ui.CashbackCompassApp
import com.group.cashbackcompass.ui.theme.CashbackCompassTheme

class MainActivity : ComponentActivity() {
    private val locationService by lazy { LocationService(applicationContext) }

    override fun onStart() {
        super.onStart()
        locationService.startLocationUpdates()
    }

    override fun onStop() {
        locationService.stopLocationUpdates()
        super.onStop()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val database = CashbackCompassDatabase.getDatabase(applicationContext)
        setContent {
            CashbackCompassTheme {
                val permissionsLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestMultiplePermissions(),
                    onResult = { result ->
                        val fineGranted = result[Manifest.permission.ACCESS_FINE_LOCATION] == true
                        val coarseGranted = result[Manifest.permission.ACCESS_COARSE_LOCATION] == true
                        if (fineGranted || coarseGranted) {
                            locationService.startLocationUpdates()
                        } else {
                            locationService.stopLocationUpdates()
                        }
                    }
                )

                val requestedPermissions = remember { mutableSetOf<String>() }
                LaunchedEffect(Unit) {
                    if (!locationService.hasAnyLocationPermission()) {
                        if (requestedPermissions.add("location")) {
                            permissionsLauncher.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                )
                            )
                        }
                    } else {
                        locationService.startLocationUpdates()
                    }
                }

                CashbackCompassApp(
                    database = database,
                    locationService = locationService
                )
            }
        }
    }
}