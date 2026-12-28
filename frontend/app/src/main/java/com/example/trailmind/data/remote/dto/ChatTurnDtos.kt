package com.example.trailmind.data.remote.dto

// one message sent to the server (role is "user" or "assistant")
data class TurnMessage(val role: String, val text: String)

data class TurnRequestBody(val messages: List<TurnMessage>)

// the stops, city and details the server understood, ready for the itinerary service
data class ReadyInputs(
    val stops: List<String>,
    val starting_city: String?,
    val duration_days: Int?,
    val group_size: Int?,
    val travel_month: String?,
    val accommodation_tier: String?,
    val transport_mode: String?,
    val use_guide: Boolean?,
    val use_porter: Boolean?
)

// answer of POST /api/ml/chat/turn. type is "chat", "question", "limit", "ready", "route" or "hotels"
data class ChatTurnDto(
    val type: String,
    val message: String?,
    val understood: String?,
    val assumed: List<String>?,
    val inputs: ReadyInputs?,
    val stops: List<String>?,
    val starting_city: String?
)

// answer of POST /api/ml/chat (general questions)
data class ChatReplyDto(val reply: String?, val model: String?)