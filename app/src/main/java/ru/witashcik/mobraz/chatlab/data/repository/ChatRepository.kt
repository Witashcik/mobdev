package ru.witashcik.mobraz.chatlab.data.repository

import java.io.IOException
import kotlinx.coroutines.flow.StateFlow
import okhttp3.ResponseBody
import retrofit2.Response
import ru.witashcik.mobraz.chatlab.data.api.AuthTokenProvider
import ru.witashcik.mobraz.chatlab.data.api.ChatApi
import ru.witashcik.mobraz.chatlab.data.model.MessageDataDto
import ru.witashcik.mobraz.chatlab.data.model.MessageDto
import ru.witashcik.mobraz.chatlab.data.model.PendingTextMessageDto
import ru.witashcik.mobraz.chatlab.data.model.TextContentDto
import ru.witashcik.mobraz.chatlab.data.model.LoginRequest
import ru.witashcik.mobraz.chatlab.data.network.NetworkMonitor
import ru.witashcik.mobraz.chatlab.data.storage.AuthStorage
import ru.witashcik.mobraz.chatlab.data.storage.CacheStorage

class ChatRepository(
    private val api: ChatApi,
    private val authStorage: AuthStorage,
    private val cacheStorage: CacheStorage,
    private val tokenProvider: AuthTokenProvider,
    networkMonitor: NetworkMonitor
) {
    val isOnline: StateFlow<Boolean> = networkMonitor.isOnline

    suspend fun restoreToken() {
        tokenProvider.token = authStorage.readToken()
    }

    suspend fun login(username: String, password: String): String {
        val response = networkRequest { api.login(LoginRequest(username, password)) }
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

    suspend fun cachedChannels(): List<String> {
        return cacheStorage.readChannels()
    }

    suspend fun channels(): List<String> {
        val loaded = expectBody(networkRequest { api.channels() })
            .filter { it.isNotBlank() }
            .distinct()
            .sorted()
        cacheStorage.saveChannels(loaded)
        return loaded
    }

    suspend fun cachedMessages(chat: String): List<MessageDto> {
        return cacheStorage.readMessages(chat)
    }

    suspend fun messages(
        chat: String,
        limit: Int = PAGE_SIZE,
        lastKnownId: String? = null,
        reverse: Boolean? = null
    ): List<MessageDto> {
        val loaded = expectBody(networkRequest { api.channelMessages(chat, limit, lastKnownId, reverse) })
        val cleaned = mergeMessages(loaded)
        val cached = cacheStorage.readMessages(chat)
        cacheStorage.saveMessages(chat, mergeMessages(cached + cleaned))
        return cleaned
    }

    suspend fun sendText(username: String, chat: String, text: String): MessageDto {
        val request = MessageDto(
            from = username,
            to = chat,
            data = MessageDataDto(text = TextContentDto(text)),
            time = currentUnixTime()
        )
        val sent = sendPreparedMessage(request)
        val cached = cacheStorage.readMessages(chat).filterNot { it.contentKey == sent.contentKey && it.isLocal }
        cacheStorage.saveMessages(chat, mergeMessages(cached + sent))
        return sent
    }

    suspend fun queueText(username: String, chat: String, text: String): MessageDto {
        val pending = PendingTextMessageDto(
            localId = "${MessageDto.LOCAL_ID_PREFIX}${System.currentTimeMillis()}",
            from = username,
            to = chat,
            text = text,
            time = currentUnixTime()
        )
        cacheStorage.enqueuePendingTextMessage(pending)
        val local = pending.toLocalMessage()
        val cached = cacheStorage.readMessages(chat)
        cacheStorage.saveMessages(chat, mergeMessages(cached + local))
        return local
    }

    suspend fun pendingCount(username: String): Int {
        return cacheStorage.readPendingTextMessages().count { it.from == username }
    }

    suspend fun syncPendingTextMessages(username: String): Map<String, List<MessageDto>> {
        val pendingMessages = cacheStorage.readPendingTextMessages().filter { it.from == username }
        val updatedChats = linkedMapOf<String, List<MessageDto>>()
        for (pending in pendingMessages) {
            val sent = sendPreparedMessage(pending.toNetworkMessage())
            cacheStorage.removePendingTextMessage(pending.localId)
            val cached = cacheStorage.readMessages(pending.to).filterNot { it.id == pending.localId }
            val merged = mergeMessages(cached + sent)
            cacheStorage.saveMessages(pending.to, merged)
            updatedChats[pending.to] = merged
        }
        return updatedChats
    }

    suspend fun logout() {
        runCatching { networkRequest { api.logout() } }
        tokenProvider.token = null
        authStorage.clearAll()
    }

    suspend fun clearToken() {
        tokenProvider.token = null
        authStorage.clearToken()
    }

    fun mergeMessages(messages: List<MessageDto>): List<MessageDto> {
        val networkContentKeys = messages
            .filterNot { it.isLocal }
            .map { it.contentKey }
            .toSet()
        return messages
            .filter { it.hasVisibleContent }
            .filterNot { it.isLocal && it.contentKey in networkContentKeys }
            .distinctBy { it.stableKey }
            .sortedWith(compareBy<MessageDto> { it.time?.toLongOrNull() ?: it.numericId }.thenBy { it.numericId })
    }

    private suspend fun sendPreparedMessage(message: MessageDto): MessageDto {
        val response = networkRequest { api.sendMessage(message) }
        if (response.code() == HTTP_UNAUTHORIZED) {
            throw UnauthorizedException()
        }
        if (!response.isSuccessful) {
            throw ServerException(response.code(), response.errorBody()?.safeString().orEmpty())
        }
        val id = response.body()?.string()?.trim().orEmpty().ifBlank { null }
        return message.copy(id = id)
    }

    private suspend fun <T> networkRequest(request: suspend () -> Response<T>): Response<T> {
        return try {
            request()
        } catch (exception: IOException) {
            throw NetworkUnavailableException(exception)
        }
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

    private fun currentUnixTime(): String {
        return (System.currentTimeMillis() / MILLIS_IN_SECOND).toString()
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
class NetworkUnavailableException(cause: Throwable? = null) : Exception(cause)
class ServerException(val statusCode: Int, val serverMessage: String) : Exception()
