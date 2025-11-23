package com.example.paad.models

data class AnalysisResult(
    val mean: Double,
    val stdDev: Double,
    val min: Double,
    val max: Double,
    val predictionNextDay: Double,
    val trend: List<Double>,
    val seasonality: List<Double>,
    val residuals: List<Double>,
    val histogramBins: List<Int>
)