package com.example.jarvis

import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject

/**
 * Клиент для совместимого с OpenAI Chat Completions API сервера.
 *
 * Не храните секретный API-ключ в исходном коде или APK.
 * Для реального приложения перенесите запросы через собственный backend.
 */
class AiClient(
    private val endpoint: String,
    private val apiKey: String,
    private val model: String
) {
    private val http = OkHttpClient()

    fun ask(userText: String): Result<String> = runCatching {
        val body = JSONObject()
            .put("model", model)
            .put("messages", JSONArray()
                .put(JSONObject().put("role", "system").put("content", "Ты JARVIS, вежливый русскоязычный голосовой помощник. Отвечай кратко и ясно."))
                .put(JSONObject().put("role", "user").put("content", userText)))
        val request = Request.Builder()
            .url(endpoint)
            .header("Authorization", "Bearer $apiKey")
            .post(body.toString().toRequestBody("application/json".toMediaType()))
            .build()
        http.newCall(request).execute().use { response ->
            check(response.isSuccessful) { "AI server error: ${response.code}" }
            val json = JSONObject(response.body?.string().orEmpty())
            json.getJSONArray("choices").getJSONObject(0)
                .getJSONObject("message").getString("content")
        }
    }
}
