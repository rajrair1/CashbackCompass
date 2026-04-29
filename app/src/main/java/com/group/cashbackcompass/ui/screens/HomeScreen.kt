package com.group.cashbackcompass.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.group.cashbackcompass.location.UserLocation
import com.group.cashbackcompass.model.StoreCategory
import com.group.cashbackcompass.ui.components.formatMiles
import com.group.cashbackcompass.ui.components.formatPercent
import com.group.cashbackcompass.ui.viewmodel.HomeViewModel
import com.group.cashbackcompass.ui.viewmodel.HomeViewType
import com.group.cashbackcompass.ui.viewmodel.NearbyStoreUi
import com.group.cashbackcompass.ui.viewmodel.StoreFilter
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.GoogleApiAvailability
import com.google.android.gms.maps.GoogleMapOptions
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.rememberCameraPositionState
import androidx.compose.ui.platform.LocalContext

private fun distanceText(miles: Double?): String {
    val formatted = formatMiles(miles)
    return if (miles == null) formatted else "$formatted away"
}

@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onStoreClick: (String) -> Unit,
) {
    val stores by viewModel.nearbyStores.collectAsStateWithLifecycle()
    val viewType by viewModel.viewType.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val userLocation by viewModel.userLocation.collectAsStateWithLifecycle()
    val storeFilter by viewModel.storeFilter.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val hasGooglePlayServices = remember(context) {
        GoogleApiAvailability.getInstance().isGooglePlayServicesAvailable(context) == ConnectionResult.SUCCESS
    }

    when (viewType) {
        HomeViewType.LIST -> {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "Nearby Stores",
                    style = MaterialTheme.typography.headlineSmall,
                )

                SearchAndExploreCard(
                    searchQuery = searchQuery,
                    onSearchQueryChange = viewModel::onSearchQueryChange,
                    viewType = viewType,
                    storeFilter = storeFilter,
                    onSwitchList = { viewModel.switchView(HomeViewType.LIST) },
                    onSwitchMap = { viewModel.switchView(HomeViewType.MAP) },
                    onFilterAll = { viewModel.setStoreFilter(StoreFilter.ALL) },
                    onFilterGas = { viewModel.setStoreFilter(StoreFilter.GAS) },
                    onFilterGrocery = { viewModel.setStoreFilter(StoreFilter.GROCERY) },
                    elevatedOverMapContent = false,
                    modifier = Modifier.fillMaxWidth(),
                )

                if (stores.isEmpty()) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
                    ) {
                        Text(
                            text = "No stores found nearby. Try enabling location.",
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.padding(16.dp),
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(stores, key = { it.storeDistance.store.id }) { storeUi ->
                            StoreCard(storeUi = storeUi, onClick = onStoreClick)
                        }
                    }
                }
            }
        }

        HomeViewType.MAP -> {
            Column(modifier = Modifier.fillMaxSize()) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 6.dp,
                    shadowElevation = 10.dp,
                ) {
                    SearchAndExploreCard(
                        searchQuery = searchQuery,
                        onSearchQueryChange = viewModel::onSearchQueryChange,
                        viewType = viewType,
                        storeFilter = storeFilter,
                        onSwitchList = { viewModel.switchView(HomeViewType.LIST) },
                        onSwitchMap = { viewModel.switchView(HomeViewType.MAP) },
                        onFilterAll = { viewModel.setStoreFilter(StoreFilter.ALL) },
                        onFilterGas = { viewModel.setStoreFilter(StoreFilter.GAS) },
                        onFilterGrocery = { viewModel.setStoreFilter(StoreFilter.GROCERY) },
                        elevatedOverMapContent = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    if (hasGooglePlayServices) {
                        MapFullscreen(
                            stores = stores,
                            userLocation = userLocation,
                            onStoreClick = onStoreClick,
                            onRecenter = viewModel::refreshLocationForMap,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        MapUnavailableFallback(stores = stores, onStoreClick = onStoreClick, modifier = Modifier.fillMaxSize())
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchAndExploreCard(
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    viewType: HomeViewType,
    storeFilter: StoreFilter,
    onSwitchList: () -> Unit,
    onSwitchMap: () -> Unit,
    onFilterAll: () -> Unit,
    onFilterGas: () -> Unit,
    onFilterGrocery: () -> Unit,
    elevatedOverMapContent: Boolean = false,
    modifier: Modifier = Modifier,
) {
    @Composable
    fun SearchChrome(columnModifier: Modifier) {
        Column(
            modifier = columnModifier,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "Search & explore",
                style = MaterialTheme.typography.labelLarge,
                color = if (elevatedOverMapContent) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.onSecondaryContainer
                },
            )

            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchQueryChange,
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Search store or category") },
                singleLine = true,
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = onSwitchList) {
                    Text(if (viewType == HomeViewType.LIST) "List View ✓" else "List View")
                }
                TextButton(onClick = onSwitchMap) {
                    Text(if (viewType == HomeViewType.MAP) "Map View ✓" else "Map View")
                }
            }

            if (viewType == HomeViewType.MAP) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = onFilterAll) {
                        Text(if (storeFilter == StoreFilter.ALL) "All ✓" else "All")
                    }
                    TextButton(onClick = onFilterGas) {
                        Text(if (storeFilter == StoreFilter.GAS) "Gas ✓" else "Gas")
                    }
                    TextButton(onClick = onFilterGrocery) {
                        Text(if (storeFilter == StoreFilter.GROCERY) "Grocery ✓" else "Grocery")
                    }
                }
            }
        }
    }

    if (elevatedOverMapContent) {
        Column(modifier = modifier.fillMaxWidth()) {
            SearchChrome(columnModifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp))
        }
    } else {
        Card(
            modifier = modifier,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
        ) {
            SearchChrome(columnModifier = Modifier.padding(14.dp))
        }
    }
}

@Composable
private fun MapUnavailableFallback(
    stores: List<NearbyStoreUi>,
    onStoreClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Google Play services are unavailable on this device/emulator.",
                    style = MaterialTheme.typography.bodyMedium
                        .copy(color = MaterialTheme.colorScheme.onSurfaceVariant),
                )
                Text(
                    text = "Use a Play Store-enabled emulator image or a physical Android device.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (stores.isEmpty()) {
            Text("No nearby stores to display.")
        } else {
            stores.forEach { storeUi ->
                Text(
                    text = "• ${storeUi.storeDistance.store.name} (${distanceText(storeUi.storeDistance.miles)})",
                    modifier = Modifier.clickable { onStoreClick(storeUi.storeDistance.store.id) },
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

@Composable
private fun StoreCard(storeUi: NearbyStoreUi, onClick: (String) -> Unit) {
    val store = storeUi.storeDistance.store
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick(store.id) },
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = if (store.category == StoreCategory.GAS) {
                        Icons.Default.LocalGasStation
                    } else {
                        Icons.Default.ShoppingCart
                    },
                    contentDescription = store.category.name,
                    tint = MaterialTheme.colorScheme.primary,
                )
                Text(store.name, fontWeight = FontWeight.SemiBold)
            }
            Text(
                text = "${store.category.name.lowercase().replaceFirstChar { it.uppercase() }} • " +
                    distanceText(storeUi.storeDistance.miles),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            val recommendation = storeUi.recommendation
            if (recommendation != null) {
                Text(
                    text = "Best: ${recommendation.bestCard.name} (${formatPercent(recommendation.bestPercent)})",
                    color = MaterialTheme.colorScheme.primary,
                )
            } else {
                Text("Add cards to see best cashback recommendation.")
            }
        }
    }
}

@Composable
private fun MapFullscreen(
    stores: List<NearbyStoreUi>,
    userLocation: UserLocation?,
    onStoreClick: (String) -> Unit,
    onRecenter: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val defaultCenter = remember(userLocation, stores) {
        userLocation?.let { LatLng(it.latitude, it.longitude) }
            ?: stores.firstOrNull()?.let { LatLng(it.storeDistance.store.latitude, it.storeDistance.store.longitude) }
            ?: LatLng(39.1031, -84.5120)
    }
    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(defaultCenter, 11f)
    }
    val visibleStores = remember(stores) {
        stores.sortedBy { it.storeDistance.miles ?: Double.MAX_VALUE }.take(20)
    }

    var didCenterFromGps by remember { mutableStateOf(false) }
    LaunchedEffect(userLocation?.latitude, userLocation?.longitude) {
        val ul = userLocation ?: return@LaunchedEffect
        if (!didCenterFromGps) {
            cameraPositionState.move(
                CameraUpdateFactory.newLatLngZoom(LatLng(ul.latitude, ul.longitude), 14f),
            )
            didCenterFromGps = true
        }
    }

    val uiSettings = remember {
        MapUiSettings(
            zoomControlsEnabled = true,
            compassEnabled = true,
            myLocationButtonEnabled = false,
        )
    }
    val mapProperties = remember(userLocation) {
        MapProperties(isMyLocationEnabled = userLocation != null)
    }

    Box(modifier = modifier) {
        GoogleMap(
            modifier = Modifier.fillMaxSize(),
            cameraPositionState = cameraPositionState,
            googleMapOptionsFactory = {
                GoogleMapOptions().apply { zOrderOnTop(false) }
            },
            uiSettings = uiSettings,
            properties = mapProperties,
            onMapLoaded = {
                if (!didCenterFromGps && userLocation == null) {
                    cameraPositionState.move(CameraUpdateFactory.newLatLngZoom(defaultCenter, 12f))
                }
            },
        ) {
            userLocation?.let {
                Marker(
                    state = MarkerState(position = LatLng(it.latitude, it.longitude)),
                    title = "Your location",
                    snippet = it.displayText(),
                    icon = BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_AZURE),
                )
            }
            visibleStores.forEach { storeUi ->
                val store = storeUi.storeDistance.store
                val markerPosition = LatLng(store.latitude, store.longitude)
                val markerHue = when (store.category) {
                    StoreCategory.GAS -> BitmapDescriptorFactory.HUE_ORANGE
                    StoreCategory.GROCERY -> BitmapDescriptorFactory.HUE_GREEN
                }
                Marker(
                    state = MarkerState(position = markerPosition),
                    title = store.name,
                    snippet = "${store.category.name} • ${distanceText(storeUi.storeDistance.miles)}",
                    icon = BitmapDescriptorFactory.defaultMarker(markerHue),
                    onClick = {
                        onStoreClick(store.id)
                        true
                    },
                )
            }
        }

        FloatingActionButton(
            onClick = {
                onRecenter()
                userLocation?.let { loc ->
                    cameraPositionState.move(
                        CameraUpdateFactory.newLatLngZoom(LatLng(loc.latitude, loc.longitude), 14f),
                    )
                }
            },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp),
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        ) {
            Icon(
                imageVector = Icons.Default.MyLocation,
                contentDescription = "Recenter on current location",
            )
        }
    }
}
