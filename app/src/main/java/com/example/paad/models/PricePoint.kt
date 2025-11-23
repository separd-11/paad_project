package com.example.paad.models

import java.util.Date

data class PricePoint(
    val timestamp: Long,
    val price: Double,
    val date: Date = Date(timestamp)
)