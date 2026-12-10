package com.example.canteen.utilities

import com.example.canteen.BuildConfig
import com.example.canteen.network.ApiClient
import com.example.canteen.network.BackendAiApiService
import com.example.canteen.network.BackendAiRequest
import com.example.canteen.network.Content
import com.example.canteen.network.GeminiApiService
import com.example.canteen.network.GeminiRequest
import com.example.canteen.network.Part
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

object GeminiChatHelper {
    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .build()

    private val retrofit = Retrofit.Builder()
        .baseUrl("https://generativelanguage.googleapis.com/")
        .client(okHttpClient)
        .addConverterFactory(GsonConverterFactory.create())
        .build()

    private val apiService = retrofit.create(GeminiApiService::class.java)

    suspend fun sendMessage(prompt: String, userId: String? = null, menuContext: String? = null): String {
        var backendError: String? = null

        // 1. Primary: call our Spring Boot backend /ai/chat (uses live menu + Mess Queue DB context)
        try {
            val backendService = ApiClient.getRetrofit()?.create(BackendAiApiService::class.java)
            if (backendService != null) {
                val resp = backendService.chat(BackendAiRequest(prompt = prompt, userId = userId))
                if (resp.isSuccessful) {
                    val body = resp.body()
                    if (body != null && body.code == 0 && !body.data.isNullOrBlank()) {
                        return body.data!!
                    }
                    backendError = body?.msg
                } else {
                    backendError = "Backend HTTP ${resp.code()}"
                }
            }
        } catch (e: Exception) {
            backendError = e.message
        }

        // 2. Fallback: direct Gemini REST API (supports both AI Studio AIza... and Vertex Express AQ.... keys)
        val apiKey = BuildConfig.GEMINI_API_KEY.trim()
        if (apiKey.isEmpty()) {
            return "Unable to reach AI assistant (${backendError ?: "no GEMINI_API_KEY configured"})."
        }

        val fullPrompt = if (!menuContext.isNullOrBlank()) {
            "You are the Canteen & Mess Queue AI Assistant. Use ₹ for prices. Menu context:\n$menuContext\n\nUser: $prompt"
        } else {
            "You are the Canteen & Mess Queue AI Assistant. Help with dishes, prices (in ₹), and mess queue ordering.\n\nUser: $prompt"
        }

        val request = GeminiRequest(
            contents = listOf(
                Content(parts = listOf(Part(text = fullPrompt)))
            )
        )

        val models = listOf(
            "gemini-2.5-flash",
            "gemini-2.5-flash-lite",
            "gemini-2.5-pro",
            "gemini-2.0-flash",
            "gemini-2.0-flash-lite",
            "gemini-1.5-flash"
        )

        var lastError = backendError ?: ""

        for (model in models) {
            // Try Google AI Studio v1beta & v1
            try {
                val respBeta = apiService.generateContentV1Beta(model, apiKey, request)
                if (respBeta.isSuccessful) {
                    val text = respBeta.body()?.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
                    if (!text.isNullOrEmpty()) return text
                } else {
                    lastError = "v1beta/$model HTTP ${respBeta.code()}"
                }
            } catch (e: Exception) {
                lastError = e.message ?: lastError
            }

            try {
                val respV1 = apiService.generateContentV1(model, apiKey, request)
                if (respV1.isSuccessful) {
                    val text = respV1.body()?.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
                    if (!text.isNullOrEmpty()) return text
                } else {
                    lastError = "v1/$model HTTP ${respV1.code()}"
                }
            } catch (e: Exception) {
                lastError = e.message ?: lastError
            }

            // Try Vertex AI Express Mode endpoints (for AQ.* keys)
            val vertexUrls = listOf(
                "https://aiplatform.googleapis.com/v1/publishers/google/models/$model:generateContent",
                "https://aiplatform.googleapis.com/v1beta1/publishers/google/models/$model:generateContent"
            )
            for (url in vertexUrls) {
                try {
                    val respVertex = apiService.generateContentUrl(url, apiKey, request)
                    if (respVertex.isSuccessful) {
                        val text = respVertex.body()?.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
                        if (!text.isNullOrEmpty()) return text
                    } else {
                        lastError = "vertex/$model HTTP ${respVertex.code()}"
                    }
                } catch (e: Exception) {
                    lastError = e.message ?: lastError
                }
            }
        }

        return "Error: Unable to connect with Gemini ($lastError). Please check your API key and internet connection."
    }
}
