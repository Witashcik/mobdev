package ru.witashcik.mobraz.chatlab.ui

import android.content.Context
import androidx.annotation.StringRes
import ru.witashcik.mobraz.chatlab.data.model.MessageDto

data class MainUiState(
    val isLoggedIn: Boolean = false,
    val username: String = "",
    val loginLoading: Boolean = false,
    val channelsLoading: Boolean = false,
    val messagesLoading: Boolean = false,
    val sendingMessage: Boolean = false,
    val channels: List<String> = emptyList(),
    val selectedChat: String? = null,
    val openedImagePath: String? = null,
    val messagesByChat: Map<String, List<MessageDto>> = emptyMap(),
    val fullyLoadedChats: Set<String> = emptySet()
) {
    val selectedMessages: List<MessageDto>
        get() = selectedChat?.let { messagesByChat[it] }.orEmpty()
}

sealed interface UiText {
    data class Resource(@StringRes val id: Int, val args: List<String> = emptyList()) : UiText
    data class Raw(val value: String) : UiText

    fun asString(context: Context): String {
        return when (this) {
            is Resource -> context.getString(id, *args.toTypedArray())
            is Raw -> value
        }
    }
}

sealed interface UiEvent {
    data class ShowMessage(val message: UiText) : UiEvent
}
