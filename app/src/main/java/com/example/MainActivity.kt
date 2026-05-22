package com.example

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.CalculationResult
import com.example.model.MetalRate
import com.example.model.PriceHistoryPoint
import com.example.ui.theme.MyApplicationTheme
import com.example.viewmodel.ChatMessage
import com.example.viewmodel.GoldRateViewModel
import java.text.SimpleDateFormat
import java.util.*

class MainActivity : ComponentActivity() {
    private val viewModel: GoldRateViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                MainScreen(viewModel)
            }
        }
    }
}

@Composable
fun MainScreen(viewModel: GoldRateViewModel) {
    val uiState by viewModel.uiState.collectAsState()
    var selectedTab by remember { mutableStateOf(0) }
    
    val context = LocalContext.current

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .testTag("main_scaffold"),
        bottomBar = {
            NavigationBar(
                modifier = Modifier
                    .navigationBarsPadding()
                    .testTag("bottom_nav_bar"),
                containerColor = MaterialTheme.colorScheme.surface,
                tonalElevation = 8.dp
            ) {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Icon(Icons.Filled.TrendingUp, contentDescription = "Rates") },
                    label = { Text("Live Rates", fontWeight = FontWeight.SemiBold) },
                    modifier = Modifier.testTag("nav_rates"),
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = MaterialTheme.colorScheme.primary,
                        selectedTextColor = MaterialTheme.colorScheme.primary,
                        indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                    )
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = { Icon(Icons.Filled.Calculate, contentDescription = "Calculator") },
                    label = { Text("Calculator", fontWeight = FontWeight.SemiBold) },
                    modifier = Modifier.testTag("nav_calculator"),
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = MaterialTheme.colorScheme.primary,
                        selectedTextColor = MaterialTheme.colorScheme.primary,
                        indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                    )
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = { Icon(Icons.Filled.SupportAgent, contentDescription = "AI Guide") },
                    label = { Text("AI Assistant", fontWeight = FontWeight.SemiBold) },
                    modifier = Modifier.testTag("nav_ai"),
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = MaterialTheme.colorScheme.primary,
                        selectedTextColor = MaterialTheme.colorScheme.primary,
                        indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                    )
                )
                NavigationBarItem(
                    selected = selectedTab == 3,
                    onClick = { selectedTab = 3 },
                    icon = { Icon(Icons.Filled.Store, contentDescription = "Pankaj Jewellers") },
                    label = { Text("Store Info", fontWeight = FontWeight.SemiBold) },
                    modifier = Modifier.testTag("nav_store"),
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = MaterialTheme.colorScheme.primary,
                        selectedTextColor = MaterialTheme.colorScheme.primary,
                        indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                    )
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(innerPadding)
        ) {
            // Elegant brand header
            BrandHeader(
                isSimulating = uiState.isSimulating,
                lastUpdated = uiState.lastUpdated,
                onToggleSimulation = { viewModel.toggleSimulation() },
                onManualRefresh = { 
                    viewModel.triggerManualRefresh()
                    Toast.makeText(context, "Rates updated live!", Toast.LENGTH_SHORT).show()
                }
            )

            // Dynamic Tab Switcher
            Box(modifier = Modifier.weight(1f)) {
                when (selectedTab) {
                    0 -> LiveRatesTab(uiState, viewModel)
                    1 -> CalculatorTab(uiState, viewModel, context)
                    2 -> AiAssistantTab(uiState, viewModel)
                    3 -> StoreInfoTab()
                }
            }
        }
    }
}

@Composable
fun BrandHeader(
    isSimulating: Boolean,
    lastUpdated: Long,
    onToggleSimulation: () -> Unit,
    onManualRefresh: () -> Unit
) {
    val sdf = remember { SimpleDateFormat("hh:mm:ss a", Locale.getDefault()) }
    val formattedTime = remember(lastUpdated) { sdf.format(Date(lastUpdated)) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "PANKAJ JEWELLERS",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.primary,
                    letterSpacing = 1.5.sp,
                    fontFamily = FontFamily.Serif
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "Dibiyapur, Auraiya",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(if (isSimulating) Color(0xFF4CAF50) else Color(0xFFFF9800))
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (isSimulating) "Live market synced" else "Sync paused",
                        fontSize = 10.sp,
                        color = if (isSimulating) Color(0xFF4CAF50) else Color(0xFFFF9800),
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = "Updated: $formattedTime",
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                // Cloud sync toggle button (Sync/Pause Sync)
                IconButton(
                    onClick = onToggleSimulation,
                    colors = IconButtonDefaults.iconButtonColors(
                        containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
                    ),
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(
                        imageVector = if (isSimulating) Icons.Filled.Sync else Icons.Filled.SyncDisabled,
                        contentDescription = "Toggle Live Sync",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                // Refresh Button
                Button(
                    onClick = onManualRefresh,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    shape = RoundedCornerShape(20.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.height(36.dp).testTag("header_refresh_button")
                ) {
                    Icon(Icons.Filled.Refresh, contentDescription = "Refresh", modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Refresh", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun LiveRatesTab(uiState: com.example.viewmodel.GoldRateUiState, viewModel: GoldRateViewModel) {
    var activeChartType by remember { mutableStateOf("Gold") } // "Gold" or "Silver"

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("live_rates_tab"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Splendid Promotional Banner
        item {
            PromoBanner()
        }

        // Section Title: Live Prices Feed
        item {
            Text(
                text = "Today's Live Rates (10g Gold / 1kg Silver)",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(top = 4.dp, bottom = 2.dp)
            )
        }

        // Metal rate cards list
        items(uiState.metalRates) { rate ->
            RateRowCard(rate = rate)
        }

        // Section Title: Market History & Trends
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp, bottom = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Interactive Price Trends",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                
                // Toggle between Gold and Silver Trends
                Row(
                    modifier = Modifier
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.08f), RoundedCornerShape(16.dp))
                        .padding(2.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (activeChartType == "Gold") MaterialTheme.colorScheme.primary else Color.Transparent)
                            .clickable { activeChartType = "Gold" }
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        Text(
                            "Gold",
                            color = if (activeChartType == "Gold") MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (activeChartType == "Silver") MaterialTheme.colorScheme.primary else Color.Transparent)
                            .clickable { activeChartType = "Silver" }
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        Text(
                            "Silver",
                            color = if (activeChartType == "Silver") MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Rendering the magnificent interactive trend chart
        item {
            TrendChartCard(
                history = uiState.historyPoints,
                chartType = activeChartType
            )
        }

        // Standard Resale Advisory Notice
        item {
            ResaleAdvisoryCard()
        }
    }
}

@Composable
fun PromoBanner() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.Stars,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "A Promise of Purity",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "We deal exclusively in 100% BIS Hallmarked HUID Gold and Premium Ornaments. Visit Station Road, Dibiyapur to view collections.",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f),
                lineHeight = 16.sp,
                fontWeight = FontWeight.Normal
            )
        }
    }
}

@Composable
fun RateRowCard(rate: MetalRate) {
    val isGold = rate.type.contains("Gold")
    val multiplier = if (isGold) 10.0 else 1000.0
    val bulkUnit = if (isGold) "10g" else "1kg"
    
    val bulkPrice = rate.pricePerGram * multiplier
    val bulkChange = rate.priceChange24h * multiplier
    val isIncreased = rate.priceChange24h >= 0

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(
                1.dp,
                MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
                RoundedCornerShape(16.dp)
            ),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Header Row: Icon, type, purity
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Circle symbol representation
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(
                            if (isGold) Color(0x1ADFB15B) else Color(0x1AD1D5DB)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (isGold) "Au" else "Ag",
                        fontWeight = FontWeight.Bold,
                        color = if (isGold) Color(0xFFC79A3B) else Color(0xFF6B7280),
                        fontSize = 14.sp
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = rate.type,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 17.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        // Real-time badge
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color(0x134CAF50))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(5.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF4CAF50))
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "LIVE",
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF4CAF50)
                                )
                            }
                        }
                    }
                    Text(
                        text = rate.purity,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                }
                
                // Bulk size badge
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.08f))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = bulkUnit,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.08f))
            Spacer(modifier = Modifier.height(14.dp))

            // Main Pricing Layout (Single clean presentation of Live India Rate)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "LIVE INDIA BENCHMARK RATE",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
                        letterSpacing = 0.5.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "₹${String.format("%,.2f", bulkPrice)}",
                        fontWeight = FontWeight.Black,
                        fontSize = 26.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        letterSpacing = (-0.5).sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Rate per 1g: ₹${String.format("%,.2f", rate.pricePerGram)}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                }

                // 24h change pill
                Column(horizontalAlignment = Alignment.End) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                if (isIncreased) Color(0x14388E3C) else Color(0x14D32F2F)
                            )
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = if (isIncreased) Icons.Filled.ArrowUpward else Icons.Filled.ArrowDownward,
                            contentDescription = null,
                            tint = if (isIncreased) Color(0xFF388E3C) else Color(0xFFD32F2F),
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "${if (isIncreased) "+" else ""}₹${String.format("%,.2f", bulkChange)}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isIncreased) Color(0xFF388E3C) else Color(0xFFD32F2F)
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "24h Fluctuations",
                        fontSize = 9.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
fun TrendChartCard(history: List<PriceHistoryPoint>, chartType: String) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.10f), RoundedCornerShape(16.dp)),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Weekly Purity Performance",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                )
                Text(
                    text = "Last 7 Days (₹ / gram)",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Canvas Drawing
            val primaryColor = MaterialTheme.colorScheme.primary
            val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
            ) {
                val width = size.width
                val height = size.height
                val padding = 20f

                val prices = history.map { 
                    if (chartType == "Gold") it.goldPrice else it.silverPrice 
                }

                if (prices.isNotEmpty()) {
                    val maxVal = prices.maxOrNull() ?: 1.0
                    val minVal = prices.minOrNull() ?: 0.0
                    val valDiff = (maxVal - minVal).coerceAtLeast(1.0)
                    
                    val stepX = (width) / (prices.size - 1)

                    // Draw Grid lines
                    val gridLines = 4
                    for (i in 0 until gridLines) {
                        val y = padding + (height - 2 * padding) * i / (gridLines - 1)
                        drawLine(
                            color = gridColor,
                            start = Offset(0f, y),
                            end = Offset(width, y),
                            strokeWidth = 1f,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)
                        )
                    }

                    // Create Line Path
                    val path = Path()
                    val fillsPath = Path()

                    for (i in prices.indices) {
                        val price = prices[i]
                        // Map coordinates
                        val x = i * stepX
                        val ratio = (price - minVal) / valDiff
                        val y = height - padding - (ratio.toFloat() * (height - 2 * padding))

                        if (i == 0) {
                            path.moveTo(x, y)
                            fillsPath.moveTo(x, height)
                            fillsPath.lineTo(x, y)
                        } else {
                            path.lineTo(x, y)
                            fillsPath.lineTo(x, y)
                        }

                        if (i == prices.size - 1) {
                            fillsPath.lineTo(x, height)
                            fillsPath.close()
                        }
                    }

                    // Draw subtle area fill below path
                    drawPath(
                        path = fillsPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                primaryColor.copy(alpha = 0.2f),
                                Color.Transparent
                            )
                        )
                    )

                    // Draw main trend line
                    drawPath(
                        path = path,
                        color = primaryColor,
                        style = Stroke(width = 4f, join = StrokeJoin.Round)
                    )

                    // Draw dots and Day labels
                    for (i in prices.indices) {
                        val x = i * stepX
                        val ratio = (prices[i] - minVal) / valDiff
                        val y = height - padding - (ratio.toFloat() * (height - 2 * padding))

                        // Draw anchor dot for latest day
                        if (i == prices.size - 1) {
                            drawCircle(
                                color = primaryColor,
                                radius = 7f,
                                center = Offset(x, y)
                            )
                            drawCircle(
                                color = Color.White,
                                radius = 3f,
                                center = Offset(x, y)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // History Day scale labels
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                history.forEach { point ->
                    Text(
                        text = point.dayLabel,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
                        modifier = Modifier.width(24.dp),
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
fun ResaleAdvisoryCard() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Filled.Info,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "resale valuation is transparently based on 100% net weight multiplied by the daily metal index rate without processing charges.",
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                lineHeight = 15.sp
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalculatorTab(
    uiState: com.example.viewmodel.GoldRateUiState,
    viewModel: GoldRateViewModel,
    context: Context
) {
    var expandedDropdown by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("calculator_tab"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Explanatory Billing Title
        item {
            Text(
                text = "Jewelry Billing Estimator",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = "Custom calculation applying real wastage and GST rules matching current rates.",
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
            )
        }

        // Calculation Input Form
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(16.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Purity dropdown
                    Text("Select Metal Purity", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    
                    ExposedDropdownMenuBox(
                        expanded = expandedDropdown,
                        onExpandedChange = { expandedDropdown = !expandedDropdown },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("calculator_purity_dropdown")
                    ) {
                        OutlinedTextField(
                            value = uiState.calcSelectedPurity,
                            onValueChange = {},
                            readOnly = true,
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedDropdown) },
                            modifier = Modifier
                                .menuAnchor()
                                .fillMaxWidth(),
                            shape = RoundedCornerShape(8.dp)
                        )
                        
                        ExposedDropdownMenu(
                            expanded = expandedDropdown,
                            onDismissRequest = { expandedDropdown = false }
                        ) {
                            uiState.metalRates.forEach { rate ->
                                val priceG = rate.pricePerGram
                                val isGold = rate.type.contains("Gold")
                                val labelUnit = if (isGold) "10g" else "1kg"
                                val bulkPriceVal = if (isGold) priceG * 10 else priceG * 1000
                                DropdownMenuItem(
                                    text = { 
                                        Column {
                                            Text(
                                                text = rate.type, 
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 14.sp,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = "Rate: ₹${String.format("%,.0f", bulkPriceVal)}/$labelUnit | ₹${String.format("%,.2f", priceG)}/gm",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                                            )
                                        }
                                    },
                                    onClick = {
                                        viewModel.selectPurity(rate.type)
                                        expandedDropdown = false
                                    }
                                )
                            }
                        }
                    }

                    // Weight Input
                    OutlinedTextField(
                        value = uiState.calcWeight,
                        onValueChange = { viewModel.updateWeight(it) },
                        label = { Text("Weight of Ornament (Grams)") },
                        leadingIcon = { Icon(Icons.Filled.Scale, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_weight"),
                        shape = RoundedCornerShape(8.dp)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Wastage Input
                        OutlinedTextField(
                            value = uiState.calcWastagePercent,
                            onValueChange = { viewModel.updateWastage(it) },
                            label = { Text("Wastage %") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("input_wastage"),
                            shape = RoundedCornerShape(8.dp)
                        )

                        // Making charges Input
                        OutlinedTextField(
                            value = uiState.calcMakingChargePerGram,
                            onValueChange = { viewModel.updateMakingCharge(it) },
                            label = { Text("Charges / gm (₹)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier
                                .weight(1.2f)
                                .testTag("input_making_charges"),
                            shape = RoundedCornerShape(8.dp)
                        )
                    }
                }
            }
        }

        // invoice Receipt card
        item {
            uiState.calcResult?.let { result ->
                InvoiceReceiptCard(result = result, purity = uiState.calcSelectedPurity, context = context)
            }
        }
    }
}

@Composable
fun InvoiceReceiptCard(result: CalculationResult, purity: String, context: Context) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(
                1.dp,
                MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
                RoundedCornerShape(16.dp)
            ),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.22f)),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "ESTIMATE INVOICE",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.primary,
                            letterSpacing = 1.sp
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color(0x134CAF50))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "LIVE INDIA RATE",
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF4CAF50)
                            )
                        }
                    }
                    Text(
                        "Pankaj Jewellers, Dibiyapur",
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                    )
                }
                
                // Share action
                IconButton(
                    onClick = {
                        shareReceipt(context, result, purity)
                    },
                    modifier = Modifier.testTag("share_invoice_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Share,
                        contentDescription = "Share Invoice",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
            Spacer(modifier = Modifier.height(10.dp))

            // Details rows
            InvoiceRow(name = "Ornament Base Weight", value = "${result.weightGrams} g")
            InvoiceRow(name = "Rate per Gram (${purity})", value = "₹${String.format("%,.2f", result.goldRatePerGram)}")
            InvoiceRow(name = "Base Metal Value", value = "₹${String.format("%,.2f", result.totalMetalValue)}")
            
            Spacer(modifier = Modifier.height(6.dp))
            InvoiceRow(
                name = "Wastage (${String.format("%.1f", (result.wastageGrams / result.weightGrams * 100))}% Allowance)", 
                value = "+ ${result.wastageGrams} g (₹${String.format("%,.2f", result.wastageValue)})"
            )
            InvoiceRow(name = "Total Making Charges", value = "₹${String.format("%,.2f", result.makingCharges)}")
            
            Spacer(modifier = Modifier.height(8.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))
            Spacer(modifier = Modifier.height(8.dp))

            InvoiceRow(name = "Total Sub-Total", value = "₹${String.format("%,.2f", result.subTotal)}", isBold = true)
            InvoiceRow(name = "GST (CGST 1.5% + SGST 1.5% = 3%)", value = "₹${String.format("%,.2f", result.gstValue)}")

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.primary.copy(alpha = 0.3f), thickness = 1.5.dp)
            Spacer(modifier = Modifier.height(10.dp))

            // Grand Total (Big Highlight)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "ESTIMATED TOTAL",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "₹${String.format("%,.2f", result.finalAmount)}",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
fun InvoiceRow(name: String, value: String, isBold: Boolean = false) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = name,
            fontSize = if (isBold) 12.sp else 11.sp,
            fontWeight = if (isBold) FontWeight.Bold else FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = if (isBold) 0.85f else 0.6f)
        )
        Text(
            text = value,
            fontSize = if (isBold) 12.sp else 11.sp,
            fontWeight = if (isBold) FontWeight.Bold else FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

fun shareReceipt(context: Context, res: CalculationResult, purity: String) {
    val inviteMessage = """
        ✨ *PANKAJ JEWELLERS (DIBIYAPUR)* ✨
        ------------------------------------
        *ESTIMATE BILL SUMMARY*
        • Ornament Purity: $purity
        • Pricing Source: Live Indian Rate
        • Net Weight: ${res.weightGrams}g
        • Metal Index Rate: ₹${res.goldRatePerGram}/gm
        • Base Metal Value: ₹${res.totalMetalValue}
        ------------------------------------
        • Wastage Allowance: ${res.wastageGrams}g (₹${res.wastageValue})
        • Total Making Charges: ₹${res.makingCharges}
        ------------------------------------
        • Net Sub-total: ₹${res.subTotal}
        • Government GST (3%): ₹${res.gstValue}
        ------------------------------------
        *GRAND ESTIMATED TOTAL: ₹${res.finalAmount}*
        ------------------------------------
        📍 Address: Station Road, Dibiyapur, Auraiya, UP
        📞 WhatsApp: Open app for live chat
        _Prices fluctuate live with market indexes. Thank you!_
    """.trimIndent()

    try {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, inviteMessage)
        }
        context.startActivity(Intent.createChooser(intent, "Share Invoice Details"))
    } catch (e: Exception) {
        Toast.makeText(context, "Sharing is not supported on this device", Toast.LENGTH_SHORT).show()
    }
}

@Composable
fun AiAssistantTab(uiState: com.example.viewmodel.GoldRateUiState, viewModel: GoldRateViewModel) {
    val listState = rememberLazyListState()

    // Auto-scroll chat to latest item on new message
    LaunchedEffect(uiState.chatHistory.size) {
        if (uiState.chatHistory.isNotEmpty()) {
            listState.animateScrollToItem(uiState.chatHistory.size - 1)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .testTag("ai_assistant_tab")
    ) {
        // Explanatory advisory header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Smart Gold Advisory AI",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Powered by Google Gemini for accurate investment guidance.",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                )
            }
            
            IconButton(onClick = { viewModel.clearChat() }) {
                Icon(Icons.Filled.DeleteSweep, contentDescription = "Clear Chat", tint = MaterialTheme.colorScheme.primary)
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Chat Bubble Scroll Area
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.15f), RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.12f))
                .padding(8.dp)
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(uiState.chatHistory) { message ->
                    ChatBubble(message = message)
                }

                if (uiState.isChatLoading) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(24.dp),
                                color = MaterialTheme.colorScheme.primary,
                                strokeWidth = 2.5.dp
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Input Bar Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = uiState.currentChatInput,
                onValueChange = { viewModel.updateChatInput(it) },
                placeholder = { Text("Ask about gold investments, silver items care, HUID...", fontSize = 13.sp) },
                modifier = Modifier.weight(1f).testTag("chat_input_text"),
                shape = RoundedCornerShape(24.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                ),
                maxLines = 3,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text)
            )

            FloatingActionButton(
                onClick = { viewModel.sendChatMessage() },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shape = CircleShape,
                modifier = Modifier.size(48.dp).testTag("chat_send_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Send,
                    contentDescription = "Send",
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
fun ChatBubble(message: ChatMessage) {
    val isAssistant = message.sender == "assistant"
    val align = if (isAssistant) Alignment.Start else Alignment.End
    val cardColors = if (isAssistant) {
        CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    } else {
        CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary)
    }
    
    val textColors = if (isAssistant) {
        MaterialTheme.colorScheme.onSurface
    } else {
        MaterialTheme.colorScheme.onPrimary
    }

    val bubbleCorners = if (isAssistant) {
        RoundedCornerShape(topStart = 4.dp, topEnd = 16.dp, bottomEnd = 16.dp, bottomStart = 16.dp)
    } else {
        RoundedCornerShape(topStart = 16.dp, topEnd = 4.dp, bottomEnd = 16.dp, bottomStart = 16.dp)
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = align
    ) {
        Card(
            modifier = Modifier
                .widthIn(max = 280.dp)
                .border(
                    width = if (isAssistant) 1.dp else 0.dp,
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.12f),
                    shape = bubbleCorners
                ),
            colors = cardColors,
            shape = bubbleCorners,
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = message.content,
                    color = textColors,
                    fontSize = 13.sp,
                    lineHeight = 18.sp
                )
            }
        }
        Text(
            text = if (isAssistant) "AI Advisor" else "You",
            fontSize = 9.sp,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f),
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}

@Composable
fun StoreInfoTab() {
    val context = LocalContext.current

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("store_info_tab"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Visual Store Banner Card
        item {
            StoreHeroBanner()
        }

        // Location & Working Hours
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(16.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Store Location & Hours",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    
                    Row(verticalAlignment = Alignment.Top) {
                        Icon(Icons.Filled.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text("PANKAJ JEWELLERS", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            Text("Station Road, Dibiyapur,", fontSize = 12.sp)
                            Text("Auraiya, Uttar Pradesh - 206244", fontSize = 12.sp)
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Schedule, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text("Working Hours: 10:30 AM - 8:30 PM", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            Text("Weekly Holiday: Tuesday Closed", fontSize = 11.sp, color = Color(0xFFD32F2F))
                        }
                    }
                }
            }
        }

        // Smart Contact Actions Row
        item {
            ContactActionCards(context)
        }

        // Trust Certifications
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.15f)),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        "Certifications of Integrity",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    CertificationRow(title = "100% BIS Hallmarked HUID", desc = "Each ornament carries a Unique Identifier verified by government laboratories.")
                    CertificationRow(title = "Ethical Sourcing Policy", desc = "All metals are legally sourced under strict transparency regulations.")
                    CertificationRow(title = "Certified Carat Scales", desc = "Our weighing instruments undergo certified precision standardizing.")
                }
            }
        }
    }
}

@Composable
fun StoreHeroBanner() {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(110.dp),
        shape = RoundedCornerShape(16.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFFDFB15B),
                            Color(0xFF6F5113)
                        )
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(16.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Stars,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(32.dp)
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Crafting Heritage Since Generations",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Text(
                    text = "Visit Station Road, Dibiyapur to preview exquisite ornaments.",
                    fontSize = 10.sp,
                    color = Color.White.copy(alpha = 0.8f)
                )
            }
        }
    }
}

@Composable
fun ContactActionCards(context: Context) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Call shop
        Card(
            modifier = Modifier
                .weight(1f)
                .clickable {
                    try {
                        val phoneIntent = Intent(Intent.ACTION_DIAL).apply {
                            data = Uri.parse("tel:+919235777169") // Pankaj Jewellers Phone placeholder
                        }
                        context.startActivity(phoneIntent)
                    } catch (e: Exception) {
                        Toast.makeText(context, "Call feature is not supported on this device", Toast.LENGTH_SHORT).show()
                    }
                },
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(12.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(Icons.Filled.Phone, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
                Spacer(modifier = Modifier.height(6.dp))
                Text("Call Store", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Text("Instant calling", fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
            }
        }

        // WhatsApp Chat
        Card(
            modifier = Modifier
                .weight(1f)
                .clickable {
                    try {
                        val whatsappIntent = Intent(Intent.ACTION_VIEW).apply {
                            data = Uri.parse("https://api.whatsapp.com/send?phone=+919235777169&text=Namaste Pankaj Jewellers, I have a jewelry pricing inquiry!")
                        }
                        context.startActivity(whatsappIntent)
                    } catch (e: Exception) {
                        Toast.makeText(context, "WhatsApp is not installed", Toast.LENGTH_SHORT).show()
                    }
                },
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(12.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null, tint = Color(0xFF25D366), modifier = Modifier.size(24.dp))
                Spacer(modifier = Modifier.height(6.dp))
                Text("WhatsApp", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Text("Chat instantly", fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
            }
        }

        // Google Maps Navigation
        Card(
            modifier = Modifier
                .weight(1f)
                .clickable {
                    try {
                        // Navigate to Station Road Dibiyapur Auraiya UP
                        val mapIntent = Intent(Intent.ACTION_VIEW).apply {
                            data = Uri.parse("geo:0,0?q=Pankaj+Jewellers+Station+Road+Dibiyapur+Uttar+Pradesh")
                        }
                        context.startActivity(mapIntent)
                    } catch (e: Exception) {
                        Toast.makeText(context, "Maps application is not available", Toast.LENGTH_SHORT).show()
                    }
                },
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(12.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(Icons.Filled.Map, contentDescription = null, tint = Color(0xFF2196F3), modifier = Modifier.size(24.dp))
                Spacer(modifier = Modifier.height(6.dp))
                Text("Directions", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Text("Open Map", fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
            }
        }
    }
}

@Composable
fun CertificationRow(title: String, desc: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    ) {
        Icon(Icons.Filled.Verified, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp).padding(top = 2.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Column {
            Text(text = title, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Text(text = desc, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
        }
    }
}
