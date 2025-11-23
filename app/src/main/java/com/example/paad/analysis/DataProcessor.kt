package com.example.paad.analysis

import com.example.paad.models.AnalysisResult
import com.example.paad.models.PricePoint
import java.util.Calendar
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.sqrt

object DataProcessor {

    fun analyze(data: List<PricePoint>): AnalysisResult {
        val prices = data.map { it.price }

        // 1. Descriptive Statistics
        val mean = prices.average()
        val variance = prices.map { (it - mean).pow(2) }.average()
        val stdDev = sqrt(variance)
        val min = prices.minOrNull() ?: 0.0
        val max = prices.maxOrNull() ?: 0.0

        // 2. Time Series Decomposition (Additive Model)
        // Trend: Simple Moving Average (Window = 7 days)
        val window = 7
        val trend = prices.windowed(window, 1, partialWindows = true) { it.average() }

        // Detrended (Price - Trend)
        val detrended = prices.zip(trend) { p, t -> p - t }

        // Seasonality: Average of detrended values for each day of week (0..6)
        // We map each data point to a day index (0-6)
        val seasonalityMap = DoubleArray(7) { 0.0 }
        val dayCounts = IntArray(7) { 0 }

        val calendar = Calendar.getInstance()
        data.forEachIndexed { index, point ->
            calendar.time = point.date
            val dayOfWeek = calendar.get(Calendar.DAY_OF_WEEK) - 1 // 0-6
            seasonalityMap[dayOfWeek] += detrended[index]
            dayCounts[dayOfWeek]++
        }
        val seasonalComponent = seasonalityMap.mapIndexed { i, sum -> sum / max(1, dayCounts[i]) }

        // Construct full seasonality list matching original data length
        val fullSeasonality = data.map { point ->
            calendar.time = point.date
            seasonalComponent[calendar.get(Calendar.DAY_OF_WEEK) - 1]
        }

        // Residual = Price - Trend - Seasonality
        val residuals = prices.mapIndexed { i, p -> p - trend[i] - fullSeasonality[i] }

        // 3. Transformation: Binning for Histogram (10 bins)
        val bins = IntArray(10) { 0 }
        val range = max - min
        val binSize = range / 10
        prices.forEach { p ->
            val binIndex = ((p - min) / binSize).toInt().coerceAtMost(9)
            bins[binIndex]++
        }

        // 4. Prediction: Simple Linear Regression on last 30 days
        val recentData = prices.takeLast(30)
        val predictedVal = simpleLinearRegressionPrediction(recentData)

        return AnalysisResult(
            mean, stdDev, min, max, predictedVal,
            trend, fullSeasonality, residuals, bins.toList()
        )
    }

    private fun simpleLinearRegressionPrediction(yValues: List<Double>): Double {
        val n = yValues.size
        val xValues = (0 until n).map { it.toDouble() }

        val sumX = xValues.sum()
        val sumY = yValues.sum()
        val sumXY = xValues.zip(yValues) { x, y -> x * y }.sum()
        val sumX2 = xValues.sumOf { it.pow(2) }

        val slope = (n * sumXY - sumX * sumY) / (n * sumX2 - sumX.pow(2))
        val intercept = (sumY - slope * sumX) / n

        // Predict next value (x = n)
        return slope * n + intercept
    }
}