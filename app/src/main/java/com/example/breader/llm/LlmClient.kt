package com.example.breader.llm

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

class LlmClient(private val context: Context) {
    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    fun summarize(text: String): String {
        val apiKey = prefs.getString("llm_api_key", null) ?: return "Configura API Key en Ajustes"
        val endpoint = prefs.getString("llm_endpoint", null) ?: return "Configura endpoint en Ajustes"
        return try {
            val url = URL(endpoint)
            val conn = url.openConnection() as HttpURLConnection
            conn.requestMethod = "POST"
            conn.setRequestProperty("Content-Type", "application/json")
            conn.setRequestProperty("Authorization", "Bearer $apiKey")
            conn.doOutput = true

            val body = JSONObject().apply {
                put("model", "gpt-4o-mini")
                put("messages", JSONArray().apply {
                    put(JSONObject().apply {
                        put("role", "system"); put("content", "Resume el siguiente texto")
                    })
                    put(JSONObject().apply {
                        put("role", "user"); put("content", text.take(8000))
                    })
                })
            }
            conn.outputStream.use { it.write(body.toString().toByteArray()) }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val resp = stream.bufferedReader().use { it.readText() }
            try {
                val root = JSONObject(resp)
                val content = root.getJSONArray("choices").getJSONObject(0)
                    .getJSONObject("message").getString("content")
                content
            } catch (_: Throwable) {
                resp
            }
        } catch (e: Exception) {
            "Error LLM: ${e.message}"
        }
    }
}
