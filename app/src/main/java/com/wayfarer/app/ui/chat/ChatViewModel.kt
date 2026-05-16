package com.wayfarer.app.ui.chat

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wayfarer.app.data.models.ChatMessage
import com.wayfarer.app.data.models.UiChatMessage
import com.wayfarer.app.data.repository.ChatRepository
import com.wayfarer.app.utils.Resource
import kotlinx.coroutines.launch

class ChatViewModel : ViewModel() {

    private val repository = ChatRepository()

    private val _messages = MutableLiveData<List<UiChatMessage>>(listOf(
        UiChatMessage("Hello! I'm your WayFarer Assistant. How can I help you today?", false)
    ))
    val messages: LiveData<List<UiChatMessage>> = _messages

    private val _isLoading = MutableLiveData<Boolean>(false)
    val isLoading: LiveData<Boolean> = _isLoading

    private val chatHistory = mutableListOf<ChatMessage>()

    fun sendMessage(text: String) {
        if (text.isBlank()) return

        val userMsg = UiChatMessage(text, true)
        val currentList = _messages.value.orEmpty().toMutableList()
        currentList.add(userMsg)
        _messages.value = currentList
        
        _isLoading.value = true
        
        viewModelScope.launch {
            val historyForApi = chatHistory.takeLast(10) // Keep history manageable
            val result = repository.getChatResponse(text, historyForApi)
            
            _isLoading.value = false
            
            when (result) {
                is Resource.Success -> {
                    val botResponse = result.data
                    
                    chatHistory.add(ChatMessage("user", text))
                    chatHistory.add(ChatMessage("assistant", botResponse))
                    
                    val newList = _messages.value.orEmpty().toMutableList()
                    newList.add(UiChatMessage(botResponse, false))
                    _messages.value = newList
                }
                is Resource.Error -> {
                    val errorMsg = result.message
                    val newList = _messages.value.orEmpty().toMutableList()
                    newList.add(UiChatMessage("Error: $errorMsg", false))
                    _messages.value = newList
                }
                else -> {}
            }
        }
    }
}
