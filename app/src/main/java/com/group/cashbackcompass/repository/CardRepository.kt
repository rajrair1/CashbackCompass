package com.group.cashbackcompass.repository

import com.group.cashbackcompass.data.CardDao
import com.group.cashbackcompass.data.CardEntity
import kotlinx.coroutines.flow.Flow

class CardRepository(private val cardDao: CardDao) {
    fun observeCards(): Flow<List<CardEntity>> = cardDao.observeAllCards()

    suspend fun getCardById(cardId: Long): CardEntity? = cardDao.getCardById(cardId)

    suspend fun addCard(name: String, gasPercent: Double, groceryPercent: Double) {
        cardDao.insert(
            CardEntity(
                name = name.trim(),
                gasCashbackPercent = gasPercent,
                groceryCashbackPercent = groceryPercent
            )
        )
    }

    suspend fun updateCard(cardId: Long, name: String, gasPercent: Double, groceryPercent: Double) {
        cardDao.update(
            CardEntity(
                id = cardId,
                name = name.trim(),
                gasCashbackPercent = gasPercent,
                groceryCashbackPercent = groceryPercent
            )
        )
    }

    suspend fun deleteCard(card: CardEntity) = cardDao.delete(card)
}
