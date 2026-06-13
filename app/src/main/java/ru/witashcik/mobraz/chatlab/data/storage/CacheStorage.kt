package ru.witashcik.mobraz.chatlab.data.storage

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.net.URLEncoder
import kotlinx.coroutines.flow.first
import ru.witashcik.mobraz.chatlab.data.model.MessageDto
import ru.witashcik.mobraz.chatlab.data.model.PendingTextMessageDto

private val Context.cacheDataStore by preferencesDataStore(name = "chat_cache")

class CacheStorage(private val context: Context) {
    private val gson = Gson()
    private val channelsType = object : TypeToken<List<String>>() {}.type
    private val messagesType = object : TypeToken<List<MessageDto>>() {}.type
    private val pendingType = object : TypeToken<List<PendingTextMessageDto>>() {}.type

    suspend fun readChannels(): List<String> {
        val raw = readRaw(CHANNELS) ?: return emptyList()
        return runCatching { gson.fromJson<List<String>>(raw, channelsType) }.getOrNull().orEmpty()
    }

    suspend fun saveChannels(channels: List<String>) {
        write(CHANNELS, channels.distinct().sorted())
    }

    suspend fun readMessages(chat: String): List<MessageDto> {
        val raw = readRaw(messagesKey(chat)) ?: return emptyList()
        return runCatching { gson.fromJson<List<MessageDto>>(raw, messagesType) }.getOrNull().orEmpty()
    }

    suspend fun saveMessages(chat: String, messages: List<MessageDto>) {
        write(messagesKey(chat), messages)
    }

    suspend fun readPendingTextMessages(): List<PendingTextMessageDto> {
        val raw = readRaw(PENDING_TEXT_MESSAGES) ?: return emptyList()
        return runCatching { gson.fromJson<List<PendingTextMessageDto>>(raw, pendingType) }.getOrNull().orEmpty()
    }

    suspend fun savePendingTextMessages(messages: List<PendingTextMessageDto>) {
        write(PENDING_TEXT_MESSAGES, messages)
    }

    suspend fun enqueuePendingTextMessage(message: PendingTextMessageDto) {
        val messages = readPendingTextMessages()
        savePendingTextMessages((messages + message).distinctBy { it.localId })
    }

    suspend fun removePendingTextMessage(localId: String) {
        val messages = readPendingTextMessages().filterNot { it.localId == localId }
        savePendingTextMessages(messages)
    }

    suspend fun clear() {
        context.cacheDataStore.edit { preferences ->
            preferences.clear()
        }
    }

    private suspend fun readRaw(key: Preferences.Key<String>): String? {
        return context.cacheDataStore.data.first()[key]
    }

    private suspend fun write(key: Preferences.Key<String>, value: Any) {
        context.cacheDataStore.edit { preferences ->
            preferences[key] = gson.toJson(value)
        }
    }

    private fun messagesKey(chat: String): Preferences.Key<String> {
        return stringPreferencesKey("messages_${chat.cacheName()}")
    }

    private fun String.cacheName(): String {
        return URLEncoder.encode(this, Charsets.UTF_8.name())
    }

    private companion object {
        val CHANNELS = stringPreferencesKey("channels")
        val PENDING_TEXT_MESSAGES = stringPreferencesKey("pending_text_messages")
    }
}
