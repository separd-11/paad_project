package com.example.paad

import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.toLong
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.paad.analysis.DataProcessor
import com.example.paad.api.RetrofitClient
import com.example.paad.models.AnalysisResult
import com.example.paad.models.PricePoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class CryptoViewModel : ViewModel() {

    var rawData by mutableStateOf<List<PricePoint>>(emptyList())
    var analysis by mutableStateOf<AnalysisResult?>(null)
    var isLoading by mutableStateOf(false)
    var errorMessage by mutableStateOf<String?>(null)

    fun loadData() {
        viewModelScope.launch {
            isLoading = true
            errorMessage = null
            try {
                val response = withContext(Dispatchers.IO) {
                    RetrofitClient.api.getMarketChart("bitcoin")
                }

                // Parse API response
                val points = response.prices.map {
                    PricePoint(it[0].toLong(), it[1])
                }

                rawData = points

                // Run Analysis in background
                val result = withContext(Dispatchers.Default) {
                    DataProcessor.analyze(points)
                }
                analysis = result

            } catch (e: Exception) {
                errorMessage = "Error: ${e.localizedMessage}"
                Log.e("CryptoApp", "Error fetching data", e)
            } finally {
                isLoading = false
            }
        }
    }
}