package com.example.paad

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlin.math.abs

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Surface(color = MaterialTheme.colorScheme.background) {
                    CryptoDashboard()
                }
            }
        }
    }
}

@Composable
fun CryptoDashboard(viewModel: CryptoViewModel = viewModel()) {
    LaunchedEffect(Unit) {
        if (viewModel.rawData.isEmpty()) viewModel.loadData()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Text(
            "Bitcoin Analyst",
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Bold
        )
        Text(
            "Data Source: CoinGecko (365 Days)",
            style = MaterialTheme.typography.bodySmall,
            color = Color.Gray
        )

        Spacer(modifier = Modifier.height(16.dp))

        if (viewModel.isLoading) {
            CircularProgressIndicator(modifier = Modifier.align(Alignment.CenterHorizontally))
        } else if (viewModel.errorMessage != null) {
            Text(viewModel.errorMessage!!, color = Color.Red)
            Button(onClick = { viewModel.loadData() }) { Text("Retry") }
        } else {
            viewModel.analysis?.let { result ->

                // 1. Prediction Card
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Prediction (Next Day)", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "$${"%.2f".format(result.predictionNextDay)}",
                            style = MaterialTheme.typography.displayMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text("Based on Linear Regression of last 30 days", fontSize = 10.sp)
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // 2. Descriptive Stats
                Text("Descriptive Analysis", style = MaterialTheme.typography.titleLarge)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    StatBox("Mean", result.mean)
                    StatBox("Std Dev", result.stdDev)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    StatBox("Min", result.min)
                    StatBox("Max", result.max)
                }

                Spacer(modifier = Modifier.height(24.dp))

                // 3. Time Series Decomposition Visualization
                Text(
                    "Trend Decomposition (Red=Trend)",
                    style = MaterialTheme.typography.titleMedium
                )
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White)
                ) {
                    LineChart(
                        data = viewModel.rawData.map { it.price },
                        trend = result.trend,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(8.dp)
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text("Residuals (Noise)", style = MaterialTheme.typography.titleMedium)
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(100.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White)
                ) {
                    ResidualChart(
                        data = result.residuals,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(8.dp)
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))

                // 4. Histogram Visualization
                Text("Price Distribution (Histogram)", style = MaterialTheme.typography.titleMedium)
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White)
                ) {
                    HistogramChart(
                        bins = result.histogramBins,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp)
                    )
                }

                Spacer(modifier = Modifier.height(32.dp))
            }
        }
    }
}

@Composable
fun StatBox(label: String, value: Double) {
    Column(modifier = Modifier.padding(8.dp)) {
        Text(label, color = Color.Gray, fontSize = 12.sp)
        Text("$${"%.0f".format(value)}", fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun LineChart(data: List<Double>, trend: List<Double>, modifier: Modifier = Modifier) {
    if (data.isEmpty()) return

    val max = data.maxOrNull() ?: 1.0
    val min = data.minOrNull() ?: 0.0
    val range = max - min

    Canvas(modifier = modifier) {
        val width = size.width
        val height = size.height
        val stepX = width / (data.size - 1)

        // Draw Original Data (Blue)
        val path = Path()
        data.forEachIndexed { i, value ->
            val x = i * stepX
            val y = height - ((value - min) / range * height).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(path, Color.Blue.copy(alpha = 0.5f), style = Stroke(width = 2f))

        // Draw Trend (Red)
        val trendPath = Path()
        trend.forEachIndexed { i, value ->
            val x = i * stepX
            val y = height - ((value - min) / range * height).toFloat()
            if (i == 0) trendPath.moveTo(x, y) else trendPath.lineTo(x, y)
        }
        drawPath(trendPath, Color.Red, style = Stroke(width = 4f))
    }
}

@Composable
fun ResidualChart(data: List<Double>, modifier: Modifier = Modifier) {
    if (data.isEmpty()) return
    // Residuals can be negative, so we center 0 at height/2
    val maxAbs = data.maxOf { abs(it) }

    Canvas(modifier = modifier) {
        val width = size.width
        val height = size.height
        val midY = height / 2
        val stepX = width / (data.size - 1)

        data.forEachIndexed { i, value ->
            val x = i * stepX
            // Normalize so maxAbs hits the edge
            val normalizedH = (value / maxAbs * (height / 2)).toFloat()
            drawLine(
                color = if (value > 0) Color.Green else Color.Red,
                start = Offset(x, midY),
                end = Offset(x, midY - normalizedH),
                strokeWidth = 2f
            )
        }
        // Zero line
        drawLine(Color.Black, Offset(0f, midY), Offset(width, midY))
    }
}

@Composable
fun HistogramChart(bins: List<Int>, modifier: Modifier = Modifier) {
    val maxCount = bins.maxOrNull() ?: 1

    Canvas(modifier = modifier) {
        val barWidth = size.width / bins.size
        val height = size.height

        bins.forEachIndexed { i, count ->
            val barHeight = (count.toFloat() / maxCount) * height
            val x = i * barWidth

            drawRect(
                color = Color(0xFF6200EE),
                topLeft = Offset(x + 5f, height - barHeight),
                size = Size(barWidth - 10f, barHeight)
            )
        }
    }
}