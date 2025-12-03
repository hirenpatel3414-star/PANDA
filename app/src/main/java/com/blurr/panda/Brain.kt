package com.blurr.panda

import android.os.Handler
import android.os.Looper
import android.util.Log
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import com.google.gson.Gson
import com.google.gson.JsonObject
import com.google.gson.JsonArray

class Brain(private val service: PandaAccessibilityService) {

    private val client = OkHttpClient()
    private val gson = Gson()

    // NOTE: In a real app, these should be securely stored or configured via UI.
    // The README mentions using a proxy or setting keys in local.properties.
    // Using 10.0.2.2 to access host machine from emulator.
    private val PROXY_URL = "http://10.0.2.2:8080/gemini"
    private val PROXY_KEY = "" // Placeholder

    fun process(screenHierarchy: String, userGoal: String) {
        // Construct the prompt
        val prompt = """
            You are an AI agent controlling an Android phone.
            User Goal: $userGoal
            Current Screen State:
            $screenHierarchy

            Determine the next action. Return ONLY a valid JSON object.
            Examples:
            { "action": "tap", "x": 100, "y": 200 }
            { "action": "swipe", "startX": 100, "startY": 500, "endX": 100, "endY": 100 }
            { "action": "back" }
            { "action": "home" }
            { "action": "wait" }
        """.trimIndent()

        // Create the payload for the API (mimicking the structure in README)
        val payload = JsonObject()
        payload.addProperty("modelName", "gemini-pro")

        val contentPart = JsonObject()
        contentPart.addProperty("text", prompt)

        val partsArray = JsonArray()
        partsArray.add(contentPart)

        val message = JsonObject()
        message.addProperty("role", "user")
        message.add("parts", partsArray)

        val messagesArray = JsonArray()
        messagesArray.add(message)

        payload.add("messages", messagesArray)

        val jsonBody = gson.toJson(payload)

        // Execute network request
        try {
            val request = Request.Builder()
                .url(PROXY_URL)
                .addHeader("Authorization", "Bearer $PROXY_KEY")
                .post(jsonBody.toRequestBody("application/json".toMediaType()))
                .build()

            val response = client.newCall(request).execute()
            if (response.isSuccessful) {
                val responseBody = response.body?.string()
                Log.d("Brain", "Response: $responseBody")
                if (responseBody != null) {
                   handleResponse(responseBody)
                }
            } else {
                Log.e("Brain", "Error: ${response.code}")
            }
        } catch (e: Exception) {
            Log.e("Brain", "Exception: ${e.message}")
        }
    }

    private fun handleResponse(responseBody: String) {
        try {
            // The response might be wrapped in the LLM's response structure.
            // For simplicity, we assume the proxy returns the text content directly or we parse the "text" field.
            // If the proxy mimics Gemini API exactly, we need to parse "candidates".

            // Let's assume the responseBody is the JSON string returned by our prompt directly or extract it.
            // Simplified parsing: find the JSON block if wrapped.

            val jsonStart = responseBody.indexOf("{")
            val jsonEnd = responseBody.lastIndexOf("}")

            if (jsonStart != -1 && jsonEnd != -1) {
                val jsonString = responseBody.substring(jsonStart, jsonEnd + 1)
                val actionObject = gson.fromJson(jsonString, JsonObject::class.java)

                if (actionObject.has("action")) {
                    val action = actionObject.get("action").asString

                    val handler = Handler(Looper.getMainLooper())
                    handler.post {
                        when (action) {
                            "tap" -> {
                                val x = actionObject.get("x").asFloat
                                val y = actionObject.get("y").asFloat
                                service.performTap(x, y)
                            }
                            "swipe" -> {
                                val startX = actionObject.get("startX").asFloat
                                val startY = actionObject.get("startY").asFloat
                                val endX = actionObject.get("endX").asFloat
                                val endY = actionObject.get("endY").asFloat
                                service.performSwipe(startX, startY, endX, endY)
                            }
                            "back" -> service.performGlobalBack()
                            "home" -> service.performHome()
                        }
                    }
                }
            }
        } catch (e: Exception) {
            Log.e("Brain", "Error parsing response: ${e.message}")
        }
    }
}
