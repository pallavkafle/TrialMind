package com.example.trailmind.data.repository

import com.example.trailmind.data.remote.ApiClient
import com.example.trailmind.data.remote.dto.ChatReplyDto
import com.example.trailmind.data.remote.dto.ChatTurnDto
import com.example.trailmind.data.remote.dto.TurnMessage
import com.example.trailmind.data.remote.dto.TurnRequestBody
import com.example.trailmind.util.Resource

// the chat screen's two server calls (never cached: every answer depends on the conversation)
class ChatTurnRepository {

    suspend fun turn(messages: List<TurnMessage>): Resource<ChatTurnDto> =
        safeApiCall("Could not reach the assistant") {
            ApiClient.gatewayApi.chatTurn(TurnRequestBody(messages))
        }

    suspend fun reply(messages: List<TurnMessage>): Resource<ChatReplyDto> =
        safeApiCall("Could not reach the assistant") {
            ApiClient.gatewayApi.chatReply(TurnRequestBody(messages))
        }
}