package io.github.mobdev.data

import kotlinx.serialization.Serializable

@Serializable
data class LoginRequest(
    val name: String,
    val pwd: String
)

@Serializable
data class LoginResponse(
    val token: String
)

@Serializable
data class TextData(
    val text: String
)

@Serializable
data class MessageData(
    val text: TextData
)

@Serializable
data class Message(
    val from: String,
    val to: String,
    val data: MessageData
)

@Serializable
data class ChatMessage(
    val id: Long,
    val from: String? = null,
    val to: String? = null,
    val data: MessageData? = null
) {
    val text: String
        get() = data?.text?.text.orEmpty()
}