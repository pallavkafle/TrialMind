package com.example.trailmind.ui.chat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.trailmind.data.remote.dto.ChatTurnDto
import com.example.trailmind.data.remote.dto.TurnMessage
import com.example.trailmind.data.repository.ChatTurnRepository
import com.example.trailmind.util.Resource
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

// one item in the chat. role is "user", "assistant" or "error"; turn is set only for cards
data class ChatItem(val role: String, val text: String, val turn: ChatTurnDto? = null)

class ChatTurnViewModel : ViewModel() {
    private val repo = ChatTurnRepository()

    private val _items = MutableStateFlow(
        listOf(
            ChatItem(
                "assistant",
                "Namaste! I'm TrailMind. Tell me about the trip you have in mind and I'll plan it for you, " +
                        "or ask me anything about Nepal travel. Not sure what to ask? Try one of these:"
            )
        )
    )
    val items: StateFlow<List<ChatItem>> = _items

    private val _loading = MutableStateFlow(false)
    val loading: StateFlow<Boolean> = _loading

    fun send(text: String) {
        val t = text.trim().take(1000)
        if (t.isEmpty() || _loading.value) return
        _items.value = _items.value + ChatItem("user", t)
        _loading.value = true
        viewModelScope.launch {
            // the greeting and error bubbles are never sent
            val all = _items.value.drop(1).filter { it.role == "user" || it.role == "assistant" }
            // trip details are read only from messages after the last card
            val lastCard = all.indexOfLast { it.turn != null }
            val sinceCard = all.drop(lastCard + 1).map { TurnMessage(it.role, it.text) }

            when (val r = repo.turn(sinceCard)) {
                is Resource.Success -> handle(r.data, all.map { TurnMessage(it.role, it.text) })
                is Resource.Error -> add(ChatItem("error", r.message))
                else -> {}
            }
            _loading.value = false
        }
    }

    private suspend fun handle(turn: ChatTurnDto, fullHistory: List<TurnMessage>) {
        when (turn.type) {
            "question", "limit" -> add(ChatItem("assistant", turn.message ?: ""))
            "ready" -> add(ChatItem("assistant", turn.understood ?: "Here is what I understood.", turn))
            "route" -> add(ChatItem("assistant", "Route to ${turn.stops?.joinToString(", ")} shown.", turn))
            "hotels" -> add(ChatItem("assistant", "Hotels near ${turn.stops?.joinToString(", ")} shown.", turn))
            else -> {
                // a general question: normal chat reply
                when (val r = repo.reply(fullHistory)) {
                    is Resource.Success -> {
                        val text = r.data.reply?.replace("**", "")?.trim().orEmpty()
                        add(
                            if (text.isEmpty()) ChatItem("error", "The assistant sent an empty reply. Please try again.")
                            else ChatItem("assistant", text)
                        )
                    }
                    is Resource.Error -> add(ChatItem("error", r.message))
                    else -> {}
                }
            }
        }
    }

    private fun add(item: ChatItem) {
        _items.value = _items.value + item
    }
}