package com.example.model

data class MetalRate(
    val type: String,                       // e.g. "Gold 24K", "Gold 22K", "Gold 18K", "Silver Fine"
    val purity: String,                     // e.g. "99.9%", "91.6%", "75.0%", "92.5%"
    val pricePerGram: Double,               // Price in INR (₹)
    val priceChange24h: Double,             // Change in INR (₹)
    val emeraldPricePerGram: Double = Math.round(pricePerGram * 0.982 * 100.0) / 100.0, // Emerald Jewel Wholesale Benchmark
    val emeraldPriceChange24h: Double = Math.round(priceChange24h * 0.982 * 100.0) / 100.0
)

data class PriceHistoryPoint(
    val dayLabel: String,      // e.g., "Mon", "Tue", etc.
    val goldPrice: Double,
    val silverPrice: Double
)

data class CalculationResult(
    val weightGrams: Double,
    val goldRatePerGram: Double,
    val totalMetalValue: Double,
    val wastageGrams: Double,
    val wastageValue: Double,
    val makingCharges: Double,
    val subTotal: Double,
    val gstValue: Double,      // 3% standard on jewelry
    val finalAmount: Double
)
