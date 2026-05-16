package com.wayfarer.app.data.repository

import com.wayfarer.app.data.api.GroqApi
import com.wayfarer.app.data.local.TourDataSource
import com.wayfarer.app.data.models.ChatMessage
import com.wayfarer.app.data.models.ChatRequest
import com.wayfarer.app.data.models.Tour
import com.wayfarer.app.utils.Resource
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class ChatRepository {

    private val groqApi: GroqApi by lazy {
        Retrofit.Builder()
            .baseUrl("https://api.groq.com/openai/")
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(GroqApi::class.java)
    }

    // Replace with your actual Groq API key (starts with gsk-)
    private val apiKey = "Bearer gsk_YOUR_API_KEY_HERE"

    suspend fun getChatResponse(userMessage: String, chatHistory: List<ChatMessage>): Resource<String> {
        return try {
            val tours = TourDataSource.getAllTours()
            
            val systemPrompt = buildSystemPrompt(tours)
            
            val messages = mutableListOf<ChatMessage>()
            messages.add(ChatMessage("system", systemPrompt))
            messages.addAll(chatHistory)
            messages.add(ChatMessage("user", userMessage))

            val response = groqApi.getChatCompletion(apiKey, ChatRequest(messages = messages))
            
            if (response.isSuccessful && response.body() != null) {
                val content = response.body()?.choices?.firstOrNull()?.message?.content ?: "No response"
                Resource.Success(content)
            } else {
                Resource.Error("Chat failed: ${response.message()}")
            }
        } catch (e: Exception) {
            Resource.Error("Error: ${e.localizedMessage}")
        }
    }

    private fun buildSystemPrompt(tours: List<Tour>): String {
        val toursInfo = tours.joinToString("\n") { 
            "- ${it.name}: ${it.duration} days, Base Price: $${it.price}. ${it.summary} Route: ${it.route?.joinToString(" -> ") ?: "N/A"}"
        }
        
        return """
            You are WayFarer Assistant, an intelligent travel bot integrated into the WayFarer app.
            Your goal is to help users find the best tour packages, explain app features, and guide them through the booking process.
            
            App Features & Booking Process:
            - Users can browse tours on the Home screen.
            - To book, they click a tour, then tap "Book Now" at the bottom of the details page.
            - A "Customize Your Trip" bottom sheet appears where they can select:
              1. Accommodation Level: 3-Star Standard (Included), 4-Star Premium (+$200), or 5-Star Luxury (+$500).
              2. Optional Add-ons: Airport Transfer (+$50), Travel Insurance (+$100), Dedicated Tour Guide (+$150).
            - After customizing, clicking "Continue to Book" opens a secure Billing Details page.
            - Bookings are saved locally and viewable in the Bookings tab.

            Available Tours:
            $toursInfo
            
            Be concise, friendly, and suggest specific packages when relevant. Remind users they can customize their trips during checkout!
        """.trimIndent()
    }
}
