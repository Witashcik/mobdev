package ru.witashcik.mobraz.chatlab.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.witashcik.mobraz.chatlab.R
import ru.witashcik.mobraz.chatlab.data.model.MessageDto
import ru.witashcik.mobraz.chatlab.data.repository.ChatRepository
import ru.witashcik.mobraz.chatlab.data.repository.EmptyBodyException
import ru.witashcik.mobraz.chatlab.data.repository.ServerException
import ru.witashcik.mobraz.chatlab.data.repository.UnauthorizedException

class MainViewModel(
    private val repository: ChatRepository
) : ViewModel() {
    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<UiEvent>()
    val events: SharedFlow<UiEvent> = _events.asSharedFlow()

    init {
        viewModelScope.launch {
            restoreSession()
        }
    }

    fun login(username: String, password: String) {
        val cleanUsername = username.trim()
        val cleanPassword = password.trim()
        if (cleanUsername.isBlank() || cleanPassword.isBlank()) {
            emitMessage(UiText.Resource(R.string.login_error_empty))
            return
        }
        viewModelScope.launch {
            loginInternal(cleanUsername, cleanPassword, showWrongCredentials = true)
        }
    }

    fun refreshChannels() {
        viewModelScope.launch {
            loadChannels(force = true)
        }
    }

    fun selectChat(chat: String) {
        _uiState.update { state ->
            state.copy(selectedChat = chat, openedImagePath = null)
        }
        viewModelScope.launch {
            loadMessagesIfNeeded(chat)
        }
    }

    fun closeChat() {
        _uiState.update { state ->
            state.copy(selectedChat = null, openedImagePath = null)
        }
    }

    fun openImage(path: String) {
        _uiState.update { state ->
            state.copy(openedImagePath = path)
        }
    }

    fun closeImage() {
        _uiState.update { state ->
            state.copy(openedImagePath = null)
        }
    }

    fun loadMoreMessages() {
        val chat = _uiState.value.selectedChat ?: return
        if (_uiState.value.messagesLoading) return
        if (_uiState.value.fullyLoadedChats.contains(chat)) return
        viewModelScope.launch {
            val current = _uiState.value.messagesByChat[chat].orEmpty()
            val oldestId = current.mapNotNull { it.id?.toLongOrNull() }.minOrNull()?.toString()
            if (oldestId == null && current.isNotEmpty()) return@launch
            runNetworkRequest(
                before = { _uiState.update { it.copy(messagesLoading = true) } },
                after = { _uiState.update { it.copy(messagesLoading = false) } }
            ) {
                val loaded = repository.messages(
                    chat = chat,
                    limit = ChatRepository.PAGE_SIZE,
                    lastKnownId = oldestId,
                    reverse = true
                )
                val merged = mergeMessages(loaded + current)
                _uiState.update { state ->
                    state.copy(
                        messagesByChat = state.messagesByChat + (chat to merged),
                        fullyLoadedChats = if (loaded.isEmpty()) state.fullyLoadedChats + chat else state.fullyLoadedChats
                    )
                }
            }
        }
    }

    fun sendMessage(text: String) {
        val cleanText = text.trim()
        val state = _uiState.value
        val chat = state.selectedChat ?: return
        if (cleanText.isBlank() || state.sendingMessage) return
        viewModelScope.launch {
            runNetworkRequest(
                before = { _uiState.update { it.copy(sendingMessage = true) } },
                after = { _uiState.update { it.copy(sendingMessage = false) } }
            ) {
                val sent = repository.sendText(state.username, chat, cleanText)
                appendMessage(chat, sent)
            }
        }
    }

    fun logout() {
        viewModelScope.launch {
            repository.logout()
            _uiState.value = MainUiState()
        }
    }

    private suspend fun restoreSession() {
        repository.restoreToken()
        val credentials = repository.savedCredentials()
        if (credentials == null) {
            _uiState.update { it.copy(isLoggedIn = false) }
            return
        }
        loginInternal(credentials.first, credentials.second, showWrongCredentials = false)
    }

    private suspend fun loginInternal(username: String, password: String, showWrongCredentials: Boolean) {
        runNetworkRequest(
            before = { _uiState.update { it.copy(loginLoading = true) } },
            after = { _uiState.update { it.copy(loginLoading = false) } },
            onUnauthorized = {
                repository.clearToken()
                _uiState.value = MainUiState()
                if (showWrongCredentials) {
                    _events.emit(UiEvent.ShowMessage(UiText.Resource(R.string.login_error_wrong)))
                }
            }
        ) {
            repository.login(username, password)
            _uiState.value = MainUiState(isLoggedIn = true, username = username)
            loadChannels(force = false)
        }
    }

    private suspend fun loadChannels(force: Boolean) {
        if (!force && _uiState.value.channels.isNotEmpty()) return
        runNetworkRequest(
            before = { _uiState.update { it.copy(channelsLoading = true) } },
            after = { _uiState.update { it.copy(channelsLoading = false) } }
        ) {
            val loaded = repository.channels()
            _uiState.update { state ->
                state.copy(channels = loaded)
            }
        }
    }

    private suspend fun loadMessagesIfNeeded(chat: String) {
        if (_uiState.value.messagesByChat.containsKey(chat)) return
        runNetworkRequest(
            before = { _uiState.update { it.copy(messagesLoading = true) } },
            after = { _uiState.update { it.copy(messagesLoading = false) } }
        ) {
            val loaded = repository.messages(chat = chat, limit = ChatRepository.PAGE_SIZE, reverse = true)
            _uiState.update { state ->
                state.copy(
                    messagesByChat = state.messagesByChat + (chat to loaded),
                    fullyLoadedChats = if (loaded.size < ChatRepository.PAGE_SIZE) state.fullyLoadedChats + chat else state.fullyLoadedChats
                )
            }
        }
    }

    private fun appendMessage(chat: String, message: MessageDto) {
        _uiState.update { state ->
            val current = state.messagesByChat[chat].orEmpty()
            state.copy(messagesByChat = state.messagesByChat + (chat to mergeMessages(current + message)))
        }
    }

    private fun mergeMessages(messages: List<MessageDto>): List<MessageDto> {
        return messages
            .filter { it.hasVisibleContent }
            .distinctBy { it.id ?: "${it.from.orEmpty()}:${it.time.orEmpty()}:${it.data}" }
            .sortedWith(compareBy<MessageDto> { it.numericId }.thenBy { it.time.orEmpty() })
    }

    private suspend fun runNetworkRequest(
        before: () -> Unit = {},
        after: () -> Unit = {},
        onUnauthorized: suspend () -> Unit = { restartLogin() },
        action: suspend () -> Unit
    ) {
        before()
        try {
            action()
        } catch (_: UnauthorizedException) {
            onUnauthorized()
        } catch (_: EmptyBodyException) {
            _events.emit(UiEvent.ShowMessage(UiText.Resource(R.string.empty_response)))
        } catch (exception: ServerException) {
            val message = if (exception.serverMessage.isBlank()) {
                UiText.Resource(R.string.server_error_code, listOf(exception.statusCode.toString()))
            } else {
                UiText.Raw(exception.serverMessage)
            }
            _events.emit(UiEvent.ShowMessage(message))
        } catch (_: Exception) {
            _events.emit(UiEvent.ShowMessage(UiText.Resource(R.string.network_error)))
        } finally {
            after()
        }
    }

    private suspend fun restartLogin() {
        repository.clearToken()
        _uiState.value = MainUiState()
        _events.emit(UiEvent.ShowMessage(UiText.Resource(R.string.session_expired)))
    }

    private fun emitMessage(message: UiText) {
        viewModelScope.launch {
            _events.emit(UiEvent.ShowMessage(message))
        }
    }
}

class MainViewModelFactory(
    private val repository: ChatRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(MainViewModel::class.java)) {
            return MainViewModel(repository) as T
        }
        throw IllegalArgumentException(modelClass.name)
    }
}
