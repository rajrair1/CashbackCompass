package com.group.cashbackcompass.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.group.cashbackcompass.domain.RecommendationEngine
import com.group.cashbackcompass.location.LocationService
import com.group.cashbackcompass.location.UserLocation
import com.group.cashbackcompass.model.Recommendation
import com.group.cashbackcompass.model.StoreCategory
import com.group.cashbackcompass.repository.CardRepository
import com.group.cashbackcompass.repository.StoreDistance
import com.group.cashbackcompass.repository.StoreRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.ExperimentalCoroutinesApi

enum class HomeViewType {
    LIST,
    MAP
}

enum class StoreFilter {
    ALL,
    GAS,
    GROCERY
}

data class NearbyStoreUi(
    val storeDistance: StoreDistance,
    val recommendation: Recommendation?
)

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModel(
    private val cardRepository: CardRepository,
    private val storeRepository: StoreRepository,
    private val locationService: LocationService
) : ViewModel() {
    private val _viewType = MutableStateFlow(HomeViewType.LIST)
    val viewType: StateFlow<HomeViewType> = _viewType.asStateFlow()
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()
    private val _storeFilter = MutableStateFlow(StoreFilter.ALL)
    val storeFilter: StateFlow<StoreFilter> = _storeFilter.asStateFlow()
    val userLocation: StateFlow<UserLocation?> = locationService.userLocation

    private val fetchedDistances = locationService.userLocation.flatMapLatest { userLocation ->
        flow {
            if (userLocation == null) {
                emit(emptyList<StoreDistance>())
            } else {
                val rows = storeRepository.fetchNearbyStores(
                    userLatitude = userLocation.latitude,
                    userLongitude = userLocation.longitude
                )
                emit(rows)
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val allNearbyStores = combine(
        cardRepository.observeCards(),
        fetchedDistances
    ) { cards, storeDistances ->
        storeDistances.map { storeDistance ->
            NearbyStoreUi(
                storeDistance = storeDistance,
                recommendation = RecommendationEngine.recommend(
                    cards = cards,
                    category = storeDistance.store.category
                )
            )
        }
    }

    val nearbyStores: StateFlow<List<NearbyStoreUi>> = combine(
        allNearbyStores,
        searchQuery.map { it.trim().lowercase() },
        _storeFilter
    ) { stores, query, filter ->
        val base = if (query.isBlank()) {
            filterByCategory(stores, filter)
        } else {
            filterByCategory(stores, filter).filter { item ->
                item.storeDistance.store.name.lowercase().contains(query) ||
                    item.storeDistance.store.category.name.lowercase().contains(query)
            }
        }
        base
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun switchView(viewType: HomeViewType) {
        _viewType.value = viewType
    }

    fun onSearchQueryChange(value: String) {
        _searchQuery.value = value
    }

    fun setStoreFilter(filter: StoreFilter) {
        _storeFilter.value = filter
    }

    fun refreshLocationForMap() {
        locationService.refreshCurrentLocation()
    }

    private fun filterByCategory(stores: List<NearbyStoreUi>, filter: StoreFilter): List<NearbyStoreUi> {
        return when (filter) {
            StoreFilter.ALL -> stores
            StoreFilter.GAS -> stores.filter { it.storeDistance.store.category == StoreCategory.GAS }
            StoreFilter.GROCERY -> stores.filter { it.storeDistance.store.category == StoreCategory.GROCERY }
        }
    }
}

class HomeViewModelFactory(
    private val cardRepository: CardRepository,
    private val storeRepository: StoreRepository,
    private val locationService: LocationService
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(HomeViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return HomeViewModel(cardRepository, storeRepository, locationService) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
