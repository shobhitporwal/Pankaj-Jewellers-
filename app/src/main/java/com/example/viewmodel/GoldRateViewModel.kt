package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.model.CalculationResult
import com.example.model.MetalRate
import com.example.model.PriceHistoryPoint
import com.example.service.GeminiService
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlin.random.Random
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.MediaType.Companion.toMediaType
import java.io.IOException
import java.util.concurrent.TimeUnit

data class ChatMessage(
    val sender: String, // "user" or "assistant"
    val content: String,
    val timestamp: Long = System.currentTimeMillis()
)

data class GoldRateUiState(
    val metalRates: List<MetalRate> = emptyList(),
    val isSimulating: Boolean = true,
    val lastUpdated: Long = System.currentTimeMillis(),
    val historyPoints: List<PriceHistoryPoint> = emptyList(),
    
    // Calculator States
    val calcWeight: String = "10.0",
    val calcWastagePercent: String = "8.0",
    val calcMakingChargePerGram: String = "450.0",
    val calcSelectedPurity: String = "Gold 22K", // default
    val calcResult: CalculationResult? = null,
    
    // AI States
    val chatHistory: List<ChatMessage> = emptyList(),
    val isChatLoading: Boolean = false,
    val currentChatInput: String = ""
)

class GoldRateViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(GoldRateUiState())
    val uiState: StateFlow<GoldRateUiState> = _uiState.asStateFlow()

    private var socketJob: Job? = null

    init {
        // Build initial prices
        val initialRates = listOf(
            MetalRate("Gold 24K", "99.9% Purity", 8120.0, 0.0),
            MetalRate("Gold 22K", "91.6% Hallmarked", 7438.0, 0.0),
            MetalRate("Gold 20K", "83.3% Purity", 6764.0, 0.0),
            MetalRate("Gold 18K", "75.0% Purity", 6090.0, 0.0),
            MetalRate("Silver Fine", "99.9% Bar", 91.0, 0.0),
            MetalRate("Silver Ornament", "92.5% Purity", 84.2, 0.0)
        )

        val initialHistory = listOf(
            PriceHistoryPoint("M", 8060.0, 89.5),
            PriceHistoryPoint("T", 8080.0, 89.8),
            PriceHistoryPoint("W", 8070.0, 90.2),
            PriceHistoryPoint("T", 8100.0, 90.5),
            PriceHistoryPoint("F", 8120.0, 91.0),
            PriceHistoryPoint("S", 8110.0, 90.8),
            PriceHistoryPoint("S", 8130.0, 91.2)
        )

        _uiState.update { 
            it.copy(
                metalRates = initialRates,
                historyPoints = initialHistory
            )
        }

        // Apply first bill calculation
        recalculateBill()

        // Start Emerald Bullion real-time synchronization
        startRateSimulation()

        // Add greetings to Chat
        _uiState.update { state ->
            state.copy(
                chatHistory = listOf(
                    ChatMessage(
                        "assistant",
                        "Namaste! 🙏 Welcome to Pankaj Jewellers, Dibiyapur Live AI Helpdesk.\n\n" +
                        "How can I help you today? You can ask me about gold investments, live jewelry billing, standard silver purities, or finding our store!"
                    )
                )
            )
        }
    }

    fun startRateSimulation() {
        socketJob?.cancel()
        socketJob = viewModelScope.launch(Dispatchers.IO) {
            var backoffMs = 2000L
            val client = OkHttpClient.Builder()
                .readTimeout(45, TimeUnit.SECONDS)
                .connectTimeout(15, TimeUnit.SECONDS)
                .addInterceptor { chain ->
                    val original = chain.request()
                    val requestWithHeaders = original.newBuilder()
                        .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36")
                        .header("Origin", "https://emeraldbullion.com")
                        .header("Referer", "https://emeraldbullion.com/")
                        .header("Accept", "*/*")
                        .build()
                    chain.proceed(requestWithHeaders)
                }
                .build()

            while (true) {
                try {
                    // Handshake
                    val handshakeUrl = "https://emeraldbullion.com:10002/socket.io/?EIO=4&transport=polling"
                    val reqHandshake = Request.Builder().url(handshakeUrl).build()
                    val respHandshake = client.newCall(reqHandshake).execute()
                    val bodyHandshake = respHandshake.body?.string() ?: ""
                    respHandshake.close()

                    if (!bodyHandshake.startsWith("0{")) {
                        throw IOException("Invalid handshake response")
                    }

                    val sidRegex = "\"sid\"\\s*:\\s*\"([^\"]+)\"".toRegex()
                    val sidMatch = sidRegex.find(bodyHandshake) ?: throw IOException("SID not found in handshake")
                    val sid = sidMatch.groupValues[1]

                    val pollingUrl = "https://emeraldbullion.com:10002/socket.io/?EIO=4&transport=polling&sid=$sid"
                    val mediaType = "text/plain;charset=UTF-8".toMediaType()

                    // Connect namespace packet EIO=4
                    val reqConnect = Request.Builder().url(pollingUrl)
                        .post("40".toRequestBody(mediaType))
                        .build()
                    client.newCall(reqConnect).execute().close()

                    // Subscription packets
                    val reqSubClient = Request.Builder().url(pollingUrl)
                        .post("42[\"Client\",\"emeraldbullion\"]".toRequestBody(mediaType))
                        .build()
                    client.newCall(reqSubClient).execute().close()

                    val reqSubRoom = Request.Builder().url(pollingUrl)
                        .post("42[\"room\",\"emeraldbullion\"]".toRequestBody(mediaType))
                        .build()
                    client.newCall(reqSubRoom).execute().close()

                    // Successfully established connection
                    backoffMs = 2000L
                    _uiState.update { it.copy(isSimulating = true) }

                    // Polling listening loop
                    while (true) {
                        val reqPoll = Request.Builder().url(pollingUrl).build()
                        val respPoll = client.newCall(reqPoll).execute()
                        val pollBody = respPoll.body?.string() ?: ""
                        respPoll.close()

                        if (pollBody.isEmpty()) continue
                        parseSocketPackets(pollBody)
                    }
                } catch (e: Exception) {
                    _uiState.update { it.copy(isSimulating = false) }
                    delay(backoffMs)
                    backoffMs = minOf(60000L, backoffMs * 2)
                }
            }
        }
    }

    private fun parseSocketPackets(payload: String) {
        val packets = payload.split("\u001e")
        for (packet in packets) {
            val trimmed = packet.trim()
            if (trimmed.startsWith("42")) {
                try {
                    val arrayStartIdx = trimmed.indexOf('[')
                    if (arrayStartIdx != -1) {
                        val jsonArray = org.json.JSONArray(trimmed.substring(arrayStartIdx))
                        val eventName = jsonArray.optString(0)
                        if (eventName == "message") {
                            val dataObj = jsonArray.optJSONObject(1) ?: continue
                            val ratesArray = dataObj.optJSONArray("Rate") ?: continue
                            updateRatesFromApi(ratesArray)
                        }
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        }
    }

    private fun updateRatesFromApi(ratesArray: org.json.JSONArray) {
        var gold999Ask = 162400.0
        var gold999High = 162900.0
        var gold999Low = 161800.0

        var gold995Ask = 161800.0
        var gold995High = 162100.0
        var gold995Low = 161100.0

        var silver999Ask = 273180.0
        var silver999High = 275220.0
        var silver999Low = 272020.0

        for (i in 0 until ratesArray.length()) {
            val obj = ratesArray.optJSONObject(i) ?: continue
            val symbol = obj.optString("Symbol", "")
            val askVal = obj.optString("Ask", "").toDoubleOrNull() ?: continue
            val highVal = obj.optString("High", "").toDoubleOrNull() ?: askVal
            val lowVal = obj.optString("Low", "").toDoubleOrNull() ?: askVal

            if (askVal > 0) {
                if (symbol.contains("GOLD 999", ignoreCase = true)) {
                    gold999Ask = askVal
                    gold999High = highVal
                    gold999Low = lowVal
                } else if (symbol.contains("Gold 995", ignoreCase = true)) {
                    gold995Ask = askVal
                    gold995High = highVal
                    gold995Low = lowVal
                } else if (symbol.contains("Silver 999", ignoreCase = true)) {
                    silver999Ask = askVal
                    silver999High = highVal
                    silver999Low = lowVal
                }
            }
        }

        // Calculate gold (asking price is per 20g, so /20.0 to get price per 1g)
        val gold24kPrice = gold999Ask / 20.0
        val gold24kChange = (gold999Ask - ((gold999High + gold999Low) / 2.0)) / 20.0

        val gold22kPrice = gold24kPrice * 0.916
        val gold22kChange = gold24kChange * 0.916

        val gold20kPrice = gold24kPrice * 0.833
        val gold20kChange = gold24kChange * 0.833

        val gold18kPrice = gold24kPrice * 0.750
        val gold18kChange = gold24kChange * 0.750

        // Calculate silver (asking price is per 3kg, so /3000.0 to get price per 1g)
        val silverFinePrice = silver999Ask / 3000.0
        val silverFineChange = (silver999Ask - ((silver999High + silver999Low) / 2.0)) / 3000.0

        val silverOrnPrice = silverFinePrice * 0.925
        val silverOrnChange = silverFineChange * 0.925

        val updatedRates = listOf(
            MetalRate("Gold 24K", "99.9% Purity", Math.round(gold24kPrice * 100.0) / 100.0, Math.round(gold24kChange * 100.0) / 100.0),
            MetalRate("Gold 22K", "91.6% Hallmarked", Math.round(gold22kPrice * 100.0) / 100.0, Math.round(gold22kChange * 100.0) / 100.0),
            MetalRate("Gold 20K", "83.3% Purity", Math.round(gold20kPrice * 100.0) / 100.0, Math.round(gold20kChange * 100.0) / 100.0),
            MetalRate("Gold 18K", "75.0% Purity", Math.round(gold18kPrice * 100.0) / 100.0, Math.round(gold18kChange * 100.0) / 100.0),
            MetalRate("Silver Fine", "99.9% Bar", Math.round(silverFinePrice * 100.0) / 100.0, Math.round(silverFineChange * 100.0) / 100.0),
            MetalRate("Silver Ornament", "92.5% Purity", Math.round(silverOrnPrice * 100.0) / 100.0, Math.round(silverOrnChange * 100.0) / 100.0)
        )

        _uiState.update { state ->
            val todayPoint = state.historyPoints.lastOrNull()
            val updatedHistory = if (todayPoint != null) {
                state.historyPoints.dropLast(1) + todayPoint.copy(
                    goldPrice = gold24kPrice,
                    silverPrice = silverFinePrice
                )
            } else {
                state.historyPoints
            }

            state.copy(
                metalRates = updatedRates,
                historyPoints = updatedHistory,
                lastUpdated = System.currentTimeMillis()
            )
        }

        recalculateBill()
    }

    fun toggleSimulation() {
        val nextMode = !_uiState.value.isSimulating
        _uiState.update { it.copy(isSimulating = nextMode) }
        if (nextMode) {
            startRateSimulation()
        } else {
            socketJob?.cancel()
        }
    }

    fun triggerManualRefresh() {
        startRateSimulation()
    }

    // Calculator updates
    fun updateWeight(weight: String) {
        _uiState.update { it.copy(calcWeight = weight) }
        recalculateBill()
    }

    fun updateWastage(wastage: String) {
        _uiState.update { it.copy(calcWastagePercent = wastage) }
        recalculateBill()
    }

    fun updateMakingCharge(makingCharge: String) {
        _uiState.update { it.copy(calcMakingChargePerGram = makingCharge) }
        recalculateBill()
    }

    fun selectPurity(purity: String) {
        _uiState.update { it.copy(calcSelectedPurity = purity) }
        recalculateBill()
    }

    fun recalculateBill() {
        val state = _uiState.value
        val weight = state.calcWeight.toDoubleOrNull() ?: 0.0
        val wastagePct = state.calcWastagePercent.toDoubleOrNull() ?: 0.0
        val makingPerGram = state.calcMakingChargePerGram.toDoubleOrNull() ?: 0.0
        
        // Find corresponding rate
        val activeRateSourceInfo = state.metalRates.find { it.type == state.calcSelectedPurity }
        val activeRate = activeRateSourceInfo?.pricePerGram ?: 0.0
        
        // Billing Formula
        val rawMetalValue = weight * activeRate
        val wastageGrams = weight * (wastagePct / 100.0)
        val wastageValue = wastageGrams * activeRate
        val totalMaking = weight * makingPerGram
        
        val subTotal = rawMetalValue + wastageValue + totalMaking
        val gst = subTotal * 0.03 // Standard 3% GST on jewellery
        val finalVal = subTotal + gst

        val result = CalculationResult(
            weightGrams = Math.round(weight * 100.0) / 100.0,
            goldRatePerGram = activeRate,
            totalMetalValue = Math.round(rawMetalValue * 100.0) / 100.0,
            wastageGrams = Math.round(wastageGrams * 1000.0) / 1000.0,
            wastageValue = Math.round(wastageValue * 100.0) / 100.0,
            makingCharges = Math.round(totalMaking * 100.0) / 100.0,
            subTotal = Math.round(subTotal * 100.0) / 100.0,
            gstValue = Math.round(gst * 100.0) / 100.0,
            finalAmount = Math.round(finalVal * 100.0) / 100.0
        )

        _uiState.update { it.copy(calcResult = result) }
    }

    // AI Chat actions
    fun updateChatInput(input: String) {
        _uiState.update { it.copy(currentChatInput = input) }
    }

    fun sendChatMessage() {
        val input = _uiState.value.currentChatInput.trim()
        if (input.isEmpty()) return

        val userMessage = ChatMessage("user", input)
        _uiState.update { state ->
            state.copy(
                chatHistory = state.chatHistory + userMessage,
                currentChatInput = "",
                isChatLoading = true
            )
        }

        viewModelScope.launch {
            val response = GeminiService.getJewelryAdvice(input)
            val assistantMessage = ChatMessage("assistant", response)
            _uiState.update { state ->
                state.copy(
                    chatHistory = state.chatHistory + assistantMessage,
                    isChatLoading = false
                )
            }
        }
    }

    fun clearChat() {
        _uiState.update { state ->
            state.copy(
                chatHistory = listOf(
                    ChatMessage(
                        "assistant",
                        "Namaste! 🙏 Chat history has been cleared. Ask me any pricing, silver, or gold investment questions!"
                    )
                )
            )
        }
    }
}
