package ru.witashcik.mobraz.chatlab.data.repository

import okhttp3.ResponseBody
import retrofit2.Response
import ru.witashcik.mobraz.chatlab.data.api.AuthTokenProvider
import ru.witashcik.mobraz.chatlab.data.api.ChatApi
import ru.witashcik.mobraz.chatlab.data.model.LoginRequest
import ru.witashcik.mobraz.chatlab.data.model.MessageDto
import ru.witashcik.mobraz.chatlab.data.storage.AuthStorage

class ChatRepository(
    private val api: ChatApi,
    private val authStorage: AuthStorage,
    private val tokenProvider: AuthTokenProvider
) {
    suspend fun restoreToken() {
        tokenProvider.token = authStorage.readToken()
    }

    suspend fun login(username: String, password: String): String {
        val response = api.login(LoginRequest(username, password))
        if (response.code() == HTTP_UNAUTHORIZED) {
            throw UnauthorizedException()
        }
        if (!response.isSuccessful) {
            throw ServerException(response.code(), response.errorBody()?.safeString().orEmpty())
        }
        val token = response.body()?.string()?.trim().orEmpty()
        if (token.isBlank()) {
            throw EmptyBodyException()
        }
        tokenProvider.token = token
        authStorage.saveCredentials(username, password)
        authStorage.saveToken(token)
        return token
    }

    suspend fun savedCredentials(): Pair<String, String>? {
        val username = authStorage.readUsername()
        val password = authStorage.readPassword()
        return if (username.isNullOrBlank() || password.isNullOrBlank()) null else username to password
    }

    suspend fun channels(): List<String> {
        return expectBody(api.channels())
            .filter { it.isNotBlank() }
            .distinct()
            .sorted()
    }

    suspend fun messages(
        chat: String,
        limit: Int = PAGE_SIZE,
        lastKnownId: String? = null,
        reverse: Boolean? = null
    ): List<MessageDto> {
        return expectBody(api.channelMessages(chat, limit, lastKnownId, reverse))
            .filter { it.hasVisibleContent }
            .distinctBy { it.id ?: "${it.from.orEmpty()}:${it.time.orEmpty()}:${it.data}" }
            .sortedBy { it.numericId }
    }

    suspend fun sendText(username: String, chat: String, text: String): MessageDto {
        val request = MessageDto(
            from = username,
            to = chat,
            data = ru.witashcik.mobraz.chatlab.data.model.MessageDataDto(
                text = ru.witashcik.mobraz.chatlab.data.model.TextContentDto(text)
            ),
            time = (System.currentTimeMillis() / MILLIS_IN_SECOND).toString()
        )
        val response = api.sendMessage(request)
        if (response.code() == HTTP_UNAUTHORIZED) {
            throw UnauthorizedException()
        }
        if (!response.isSuccessful) {
            throw ServerException(response.code(), response.errorBody()?.safeString().orEmpty())
        }
        val id = response.body()?.string()?.trim().orEmpty().ifBlank { null }
        return request.copy(id = id)
    }

    suspend fun logout() {
        runCatching { api.logout() }
        tokenProvider.token = null
        authStorage.clearAll()
    }

    suspend fun clearToken() {
        tokenProvider.token = null
        authStorage.clearToken()
    }

    private fun <T> expectBody(response: Response<T>): T {
        if (response.code() == HTTP_UNAUTHORIZED) {
            throw UnauthorizedException()
        }
        if (!response.isSuccessful) {
            throw ServerException(response.code(), response.errorBody()?.safeString().orEmpty())
        }
        return response.body() ?: throw EmptyBodyException()
    }

    private fun ResponseBody.safeString(): String {
        return runCatching { string() }.getOrDefault("")
    }

    companion object {
        const val BASE_URL = "https://faerytea.name/"
        const val PAGE_SIZE = 20
        private const val HTTP_UNAUTHORIZED = 401
        private const val MILLIS_IN_SECOND = 1000L
    }
}

class UnauthorizedException : Exception()
class EmptyBodyException : Exception()
class ServerException(val statusCode: Int, val serverMessage: String) : Exception()
