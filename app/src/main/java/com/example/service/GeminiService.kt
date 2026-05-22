package com.example.service

import android.util.Log
import com.example.BuildConfig
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class Part(val text: String? = null)

@JsonClass(generateAdapter = true)
data class Content(val parts: List<Part> = emptyList())

@JsonClass(generateAdapter = true)
data class GenerateContentRequest(val contents: List<Content> = emptyList())

@JsonClass(generateAdapter = true)
data class Candidate(val content: Content = Content())

@JsonClass(generateAdapter = true)
data class GenerateContentResponse(val candidates: List<Candidate>? = null)

interface GeminiApiService {
    @POST("v1beta/models/gemini-3.5-flash:generateContent")
    suspend fun generateContent(
        @Query("key") apiKey: String,
        @Body request: GenerateContentRequest
    ): GenerateContentResponse
}

object GeminiService {
    private const val TAG = "GeminiService"
    private const val BASE_URL = "https://generativelanguage.googleapis.com/"

    private val moshi = Moshi.Builder()
        .add(KotlinJsonAdapterFactory())
        .build()

    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    private val retrofit = Retrofit.Builder()
        .baseUrl(BASE_URL)
        .client(okHttpClient)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()

    private val api: GeminiApiService by lazy {
        retrofit.create(GeminiApiService::class.java)
    }

    suspend fun getJewelryAdvice(prompt: String): String {
        val key = BuildConfig.GEMINI_API_KEY
        Log.d(TAG, "Using API key: ${if (key == "MY_GEMINI_API_KEY") "Placeholder" else "Configured Key"}")
        
        if (key.isEmpty() || key == "MY_GEMINI_API_KEY") {
            // Return rich offline advisor response for testing and placeholder configurations
            return getOfflineResponse(prompt)
        }

        val request = GenerateContentRequest(
            contents = listOf(
                Content(
                    parts = listOf(
                        Part(
                            text = "You are the AI gold and silver pricing expert assistant for Pankaj Jewellers, Station Road, Dibiyapur, Uttar Pradesh.\n" +
                                   "Answer jewelry queries politely, with reference to security, investments, wastage, and making charges.\n" +
                                   "User query: $prompt"
                        )
                    )
                )
            )
        )

        return try {
            val response = api.generateContent(key, request)
            response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text 
                ?: "I couldn't generate a response at this time. Please try again."
        } catch (e: Exception) {
            Log.e(TAG, "Error calling Gemini API", e)
            val offlineAnswer = getOfflineResponse(prompt)
            "Note: Online service is currently unavailable. Showing advisory answer:\n\n$offlineAnswer"
        }
    }

    private fun getOfflineResponse(prompt: String): String {
        val query = prompt.lowercase()
        return when {
            query.contains("gold") && query.contains("invest") -> {
                "🌟 **Gold Investment Advisory - Pankaj Jewellers**:\n\n" +
                "Gold is a highly secure hedge against inflation. For long-term investments from Pankaj Jewellers, Dibiyapur, we highly recommend:\n" +
                "1. **24K Gold Coins** (99.9% Purity): Minimum making charges (around 2-3%), best resale value.\n" +
                "2. **22K Hallmarked Ornaments** (91.6%): Ideal for heritage value and wearing purpose.\n" +
                "💡 *Advisor Tip*: Keep tabs on gold rate fluctuations using our live rates panel!"
            }
            query.contains("silver") -> {
                "🥈 **Silver Rates & Info - Pankaj Jewellers**:\n\n" +
                "Silver has seen steady growth. Perfect for industrial components, festive gifting, and religious articles.\n" +
                "We offer 99.9% Fine Silver bars and exquisitely crafted 92.5% Sterling Silver ornaments. Silver is highly liquid and is an affordable way to enter precious metal investing."
            }
            query.contains("wastage") || query.contains("making") || query.contains("calculate") -> {
                "📐 **Jewelry Billing Guide**:\n\n" +
                "At Pankaj Jewellers, Dibiyapur, our transparency guarantees peace of mind:\n" +
                "- **Jewelry Formula**: Total Value = (Gold Weight in Grams + Wastage Grams) × Today's Gold Rate + Making Charges + 3% GST.\n" +
                "- **Wastage (Purity Loss)**: Ranges from 5% to 12% depending on design intricacy.\n" +
                "- **Making Charges**: From ₹350/gram for machine-made chains to ₹650+/gram for bridal temple designs."
            }
            query.contains("gst") || query.contains("tax") -> {
                "📊 **GST & Taxation on Jewelry in India**:\n\n" +
                "As per Indian taxation laws, a standard **GST of 3%** is applicable on the purchase of all precious metals and jewelry ornaments (Gold, Silver, Platinum).\n" +
                "This GST is calculated on the subtotal of (Metal Price + Wastage + Making Charges) to ensure legally sound invoices."
            }
            query.contains("address") || query.contains("where") || query.contains("contact") || query.contains("location") || query.contains("phone") -> {
                "📍 **Pankaj Jewellers Location & Contact Details**:\n\n" +
                "We are located in Varanasi/Kanpur neighborhood - at **Station Road, Dibiyapur, Auraiya, Uttar Pradesh - 206244**.\n" +
                "- **Business Hours**: 10:30 AM to 8:30 PM (Tuesday Weekly Holiday)\n" +
                "- **Key Contacts**: +91-XXXXXXXXXX (WhatsApp Active)\n" +
                "- Come visit us for certified HUID 22kt ornaments!"
            }
            else -> {
                "👋 **Welcome to Pankaj Jewellers AI Assistant, Dibiyapur!**\n\n" +
                "We are here to assist you with live rates, premium jewelry estimations, and market trends. Ask us anything, like:\n" +
                "- *Is gold a good investment today?*\n" +
                "- *How is wedding jewelry pricing calculated?*\n" +
                "- *What is the difference between 22K Hallmarked HUID and 18K?*"
            }
        }
    }
}
