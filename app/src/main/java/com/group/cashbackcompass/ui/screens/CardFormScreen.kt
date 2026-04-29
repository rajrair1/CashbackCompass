package com.group.cashbackcompass.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.group.cashbackcompass.ui.viewmodel.CardFormViewModel

@Composable
fun CardFormScreen(
    viewModel: CardFormViewModel,
    onBack: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(state.isSaved) {
        if (state.isSaved) onBack()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = if (state.isEditing) "Edit Card" else "Add Card",
            style = MaterialTheme.typography.headlineSmall
        )

        OutlinedTextField(
            value = state.cardName,
            onValueChange = viewModel::onNameChange,
            label = { Text("Card Name") },
            modifier = Modifier.fillMaxWidth(),
            isError = state.nameError != null,
            supportingText = {
                if (state.nameError != null) {
                    Text(state.nameError.orEmpty(), color = MaterialTheme.colorScheme.error)
                }
            }
        )

        OutlinedTextField(
            value = state.gasPercentInput,
            onValueChange = viewModel::onGasPercentChange,
            label = { Text("Gas Cashback %") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.fillMaxWidth(),
            isError = state.gasPercentError != null,
            supportingText = {
                if (state.gasPercentError != null) {
                    Text(state.gasPercentError.orEmpty(), color = MaterialTheme.colorScheme.error)
                }
            }
        )

        OutlinedTextField(
            value = state.groceryPercentInput,
            onValueChange = viewModel::onGroceryPercentChange,
            label = { Text("Grocery Cashback %") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.fillMaxWidth(),
            isError = state.groceryPercentError != null,
            supportingText = {
                if (state.groceryPercentError != null) {
                    Text(state.groceryPercentError.orEmpty(), color = MaterialTheme.colorScheme.error)
                }
            }
        )

        if (state.errorMessage != null) {
            Text(state.errorMessage.orEmpty(), color = MaterialTheme.colorScheme.error)
        }

        Button(onClick = viewModel::saveCard, modifier = Modifier.fillMaxWidth()) {
            Text(if (state.isEditing) "Save Changes" else "Add Card")
        }
    }
}
