package com.group.cashbackcompass.model

import com.group.cashbackcompass.data.CardEntity

data class Recommendation(
    val bestCard: CardEntity,
    val bestPercent: Double,
    val nextBestCard: CardEntity?,
    val nextBestPercent: Double?
)
