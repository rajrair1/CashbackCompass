package com.group.cashbackcompass.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "cards")
data class CardEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val gasCashbackPercent: Double,
    val groceryCashbackPercent: Double
)
