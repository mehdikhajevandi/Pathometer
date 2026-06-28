package com.example.api

import android.util.Log
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

object GeminiApiClient {
    private const val TAG = "GeminiApiClient"
    private const val MODEL_NAME = "gemini-3.5-flash"
    private const val BASE_URL = "https://generativelanguage.googleapis.com/v1beta/models/$MODEL_NAME:generateContent"

    private val client = OkHttpClient.Builder()
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    /**
     * Executes content generation using Gemini API with the given prompt.
     */
    suspend fun generateContent(prompt: String): String = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.GEMINI_API_KEY

        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
            Log.e(TAG, "Gemini API key is not configured.")
            return@withContext "ERROR_KEY_MISSING"
        }

        val url = "$BASE_URL?key=$apiKey"

        // Construct JSON manually using standard org.json to be 100% robust
        val requestJson = JSONObject().apply {
            val contentsArray = JSONArray().apply {
                val contentObj = JSONObject().apply {
                    val partsArray = JSONArray().apply {
                        val partObj = JSONObject().apply {
                            put("text", prompt)
                        }
                        put(partObj)
                    }
                    put("parts", partsArray)
                }
                put(contentObj)
            }
            put("contents", contentsArray)

            val generationConfig = JSONObject().apply {
                put("temperature", 0.2) // Low temperature for factual consistency
            }
            put("generationConfig", generationConfig)
        }

        val mediaType = "application/json; charset=utf-8".toMediaType()
        val body = requestJson.toString().toRequestBody(mediaType)

        val request = Request.Builder()
            .url(url)
            .post(body)
            .build()

        try {
            client.newCall(request).execute().use { response ->
                val responseBody = response.body?.string()
                if (!response.isSuccessful) {
                    val errMsg = "HTTP Error ${response.code}: $responseBody"
                    Log.e(TAG, errMsg)
                    return@withContext "خطا در برقراری ارتباط با سرور: ${response.code}"
                }

                if (responseBody == null) {
                    return@withContext "پاسخ خالی از سرور دریافت شد."
                }

                return@withContext parseResponse(responseBody)
            }
        } catch (e: Exception) {
            Log.e(TAG, "API call failed", e)
            return@withContext "خطایی رخ داد: ${e.localizedMessage ?: "عدم اتصال به اینترنت"}"
        }
    }

    private fun parseResponse(rawJson: String): String {
        return try {
            val jsonObject = JSONObject(rawJson)
            val candidates = jsonObject.getJSONArray("candidates")
            val firstCandidate = candidates.getJSONObject(0)
            val content = firstCandidate.getJSONObject("content")
            val parts = content.getJSONArray("parts")
            val firstPart = parts.getJSONObject(0)
            firstPart.getString("text")
        } catch (e: Exception) {
            Log.e(TAG, "JSON parsing failed: $rawJson", e)
            "خطا در پردازش پاسخ هوش مصنوعی."
        }
    }
}
