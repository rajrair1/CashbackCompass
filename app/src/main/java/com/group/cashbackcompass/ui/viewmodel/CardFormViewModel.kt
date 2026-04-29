package com.group.cashbackcompass.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.group.cashbackcompass.repository.CardRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class CardFormUiState(
    val cardName: String = "",
    val gasPercentInput: String = "",
    val groceryPercentInput: String = "",
    val errorMessage: String? = null,
    val nameError: String? = null,
    val gasPercentError: String? = null,
    val groceryPercentError: String? = null,
    val isEditing: Boolean = false,
    val isSaved: Boolean = false
)

class CardFormViewModel(
    private val repository: CardRepository,
    private val cardId: Long
) : ViewModel() {
    private val _uiState = MutableStateFlow(CardFormUiState())
    val uiState: StateFlow<CardFormUiState> = _uiState.asStateFlow()

    init {
        if (cardId >= 0) {
            loadCard()
        }
    }

    private fun loadCard() {
        viewModelScope.launch {
            val card = repository.getCardById(cardId) ?: return@launch
            _uiState.value = _uiState.value.copy(
                cardName = card.name,
                gasPercentInput = card.gasCashbackPercent.toString(),
                groceryPercentInput = card.groceryCashbackPercent.toString(),
                isEditing = true
            )
        }
    }

    fun onNameChange(value: String) {
        _uiState.value = _uiState.value.copy(
            cardName = value,
            errorMessage = null,
            nameError = null
        )
    }

    fun onGasPercentChange(value: String) {
        _uiState.value = _uiState.value.copy(
            gasPercentInput = value,
            errorMessage = null,
            gasPercentError = null
        )
    }

    fun onGroceryPercentChange(value: String) {
        _uiState.value = _uiState.value.copy(
            groceryPercentInput = value,
            errorMessage = null,
            groceryPercentError = null
        )
    }

    fun saveCard() {
        val state = _uiState.value
        val name = state.cardName.trim()
        val gas = state.gasPercentInput.toDoubleOrNull()
        val grocery = state.groceryPercentInput.toDoubleOrNull()

        val nameError = if (name.isEmpty()) "Card name is required." else null
        val gasError = when {
            gas == null -> "Enter a valid gas cashback percentage."
            gas !in 0.0..100.0 -> "Gas cashback must be between 0 and 100."
            else -> null
        }
        val groceryError = when {
            grocery == null -> "Enter a valid grocery cashback percentage."
            grocery !in 0.0..100.0 -> "Grocery cashback must be between 0 and 100."
            else -> null
        }

        if (nameError != null || gasError != null || groceryError != null) {
            _uiState.value = state.copy(
                errorMessage = "Please correct the highlighted fields.",
                nameError = nameError,
                gasPercentError = gasError,
                groceryPercentError = groceryError
            )
            return
        }

        viewModelScope.launch {
            if (cardId >= 0) {
                repository.updateCard(cardId, name, gas!!, grocery!!)
            } else {
                repository.addCard(name, gas!!, grocery!!)
            }
            _uiState.value = _uiState.value.copy(
                isSaved = true,
                errorMessage = null,
                nameError = null,
                gasPercentError = null,
                groceryPercentError = null
            )
        }
    }
}

class CardFormViewModelFactory(
    private val repository: CardRepository,
    private val cardId: Long
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(CardFormViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return CardFormViewModel(repository, cardId) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
