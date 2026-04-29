package com.group.cashbackcompass.model

data class Store(
    val id: String,
    val name: String,
    val category: StoreCategory,
    val latitude: Double,
    val longitude: Double
)
