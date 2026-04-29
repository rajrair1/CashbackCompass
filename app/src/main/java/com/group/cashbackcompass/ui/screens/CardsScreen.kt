package com.group.cashbackcompass.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.Button
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.group.cashbackcompass.data.CardEntity
import com.group.cashbackcompass.ui.components.formatPercent
import com.group.cashbackcompass.ui.viewmodel.CardsViewModel

@Composable
fun CardsScreen(
    viewModel: CardsViewModel,
    onAddCard: () -> Unit,
    onEditCard: (Long) -> Unit
) {
    val cards by viewModel.cards.collectAsStateWithLifecycle()
    val status by viewModel.statusMessage.collectAsStateWithLifecycle()
    var pendingDeleteCard by remember { mutableStateOf<CardEntity?>(null) }

    LaunchedEffect(status) {
        if (status != null) viewModel.clearStatus()
    }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(onClick = onAddCard) {
                Icon(Icons.Default.Add, contentDescription = "Add card")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("My Cards", style = MaterialTheme.typography.headlineSmall)
            if (cards.isEmpty()) {
                Text("No cards added yet. Add one to get started.")
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(cards, key = { it.id }) { card ->
                        CreditCardItem(
                            card = card,
                            onEdit = { onEditCard(card.id) },
                            onDelete = { pendingDeleteCard = card }
                        )
                    }
                }
            }
        }
    }

    if (pendingDeleteCard != null) {
        AlertDialog(
            onDismissRequest = { pendingDeleteCard = null },
            title = { Text("Delete card?") },
            text = { Text("This action cannot be undone.") },
            confirmButton = {
                Button(
                    onClick = {
                        pendingDeleteCard?.let(viewModel::deleteCard)
                        pendingDeleteCard = null
                    }
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteCard = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun CreditCardItem(
    card: CardEntity,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E3A5F))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = card.name,
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Gas: ${formatPercent(card.gasCashbackPercent)}", color = Color(0xFFFFD54F))
                Text("Grocery: ${formatPercent(card.groceryCashbackPercent)}", color = Color(0xFF81C784))
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onEdit) { Text("Edit") }
                TextButton(onClick = onDelete) { Text("Delete") }
            }
        }
    }
}
