package com.group.cashbackcompass.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.group.cashbackcompass.domain.RecommendationEngine
import com.group.cashbackcompass.location.LocationService
import com.group.cashbackcompass.model.Store
import com.group.cashbackcompass.model.Recommendation
import com.group.cashbackcompass.repository.CardRepository
import com.group.cashbackcompass.repository.StoreRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class StoreDetailUiState(
    val store: Store? = null,
    val recommendation: Recommendation? = null,
    val distanceMiles: Double? = null
)

class StoreDetailViewModel(
    cardRepository: CardRepository,
    private val storeRepository: StoreRepository,
    locationService: LocationService,
    private val storeId: String
) : ViewModel() {

    val uiState: StateFlow<StoreDetailUiState> = combine(
        cardRepository.observeCards(),
        locationService.userLocation
    ) { cards, userLocation ->
        val selectedStore = storeRepository.getStoreById(storeId)
        StoreDetailUiState(
            store = selectedStore,
            recommendation = selectedStore?.let {
                RecommendationEngine.recommend(cards, it.category)
            },
            distanceMiles = selectedStore?.let {
                storeRepository.getDistanceMiles(
                    userLatitude = userLocation?.latitude,
                    userLongitude = userLocation?.longitude,
                    store = it
                )
            }
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        StoreDetailUiState(
            store = storeRepository.getStoreById(storeId),
            recommendation = null,
            distanceMiles = null
        )
    )
}

class StoreDetailViewModelFactory(
    private val cardRepository: CardRepository,
    private val storeRepository: StoreRepository,
    private val locationService: LocationService,
    private val storeId: String
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(StoreDetailViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return StoreDetailViewModel(cardRepository, storeRepository, locationService, storeId) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
