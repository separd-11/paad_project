package com.example.paad.api

import com.example.paad.models.MarketChartResponse
import retrofit2.http.GET
import retrofit2.http.Query

interface CoinGeckoApi {

    @GET("coins/{id}/market_chart")
    suspend fun getMarketChart(
        @retrofit2.http.Path("id") id: String,
        @Query("vs_currency") currency: String = "usd",
        @Query("days") days: Int = 365,
        @Query("interval") interval: String = "daily"
    ): MarketChartResponse
}