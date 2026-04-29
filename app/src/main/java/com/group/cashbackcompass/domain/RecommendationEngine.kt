package com.group.cashbackcompass.domain

import com.group.cashbackcompass.data.CardEntity
import com.group.cashbackcompass.model.Card
import com.group.cashbackcompass.model.Recommendation
import com.group.cashbackcompass.model.StoreCategory

object RecommendationEngine {
    fun recommend(cards: List<CardEntity>, category: StoreCategory): Recommendation? {
        if (cards.isEmpty()) return null

        val sorted = cards
            .map { card ->
                val percent = when (category) {
                    StoreCategory.GAS -> card.gasCashbackPercent
                    StoreCategory.GROCERY -> card.groceryCashbackPercent
                }
                card to percent
            }
            .sortedByDescending { it.second }

        val best = sorted.first()
        val runnerUp = sorted.getOrNull(1)

        return Recommendation(
            bestCard = best.first,
            bestPercent = best.second,
            nextBestCard = runnerUp?.first,
            nextBestPercent = runnerUp?.second
        )
    }

    fun getBestCards(cards: List<Card>, category: StoreCategory): Pair<Card?, Card?> {
        if (cards.isEmpty()) return null to null
        val sorted = cards.sortedByDescending { card ->
            when (category) {
                StoreCategory.GAS -> card.gasCashbackPercent
                StoreCategory.GROCERY -> card.groceryCashbackPercent
            }
        }
        return sorted.firstOrNull() to sorted.getOrNull(1)
    }
}
