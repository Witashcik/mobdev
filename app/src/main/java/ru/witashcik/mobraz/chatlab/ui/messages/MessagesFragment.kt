package ru.witashcik.mobraz.chatlab.ui.messages

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import kotlinx.coroutines.launch
import ru.witashcik.mobraz.chatlab.databinding.FragmentMessagesBinding
import ru.witashcik.mobraz.chatlab.ui.MainViewModel
import ru.witashcik.mobraz.chatlab.ui.common.visibleIf

class MessagesFragment : Fragment() {
    private var _binding: FragmentMessagesBinding? = null
    private val binding: FragmentMessagesBinding
        get() = requireNotNull(_binding)

    private val viewModel: MainViewModel by activityViewModels()
    private val adapter = MessagesAdapter { path ->
        viewModel.openImage(path)
    }

    private var currentChat: String? = null
    private var keepPositionAfterPagination = false
    private var paginationAnchorPosition = 0
    private var paginationAnchorOffset = 0
    private var pendingInitialScrollChat: String? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentMessagesBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.messagesList.layoutManager = LinearLayoutManager(requireContext()).apply {
            stackFromEnd = true
        }
        binding.messagesList.adapter = adapter
        binding.backButton.setOnClickListener { viewModel.closeChat() }
        binding.loadMoreButton.setOnClickListener {
            rememberScrollPositionForPagination()
            viewModel.loadMoreMessages()
        }
        binding.sendButton.setOnClickListener {
            val text = binding.messageInput.text.toString()
            if (text.isNotBlank()) {
                viewModel.sendMessage(text)
                binding.messageInput.text.clear()
            }
        }
        binding.messageInput.doAfterTextChanged { text ->
            binding.sendButton.isEnabled = !text.isNullOrBlank() && !viewModel.uiState.value.sendingMessage
        }
        observeState()
    }

    override fun onDestroyView() {
        binding.messagesList.adapter = null
        _binding = null
        super.onDestroyView()
    }

    private fun observeState() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state ->
                    val messages = state.selectedMessages
                    val oldCount = adapter.itemCount
                    val chatChanged = currentChat != state.selectedChat
                    val wasAtBottom = isAtBottom()
                    if (chatChanged) {
                        keepPositionAfterPagination = false
                        pendingInitialScrollChat = state.selectedChat
                    }

                    binding.chatTitle.text = state.selectedChat.orEmpty()
                    binding.messagesProgress.visibleIf(state.messagesLoading)
                    binding.sendButton.isEnabled = binding.messageInput.text.isNotBlank() && !state.sendingMessage
                    binding.loadMoreButton.isEnabled = !state.messagesLoading && state.selectedChat !in state.fullyLoadedChats
                    binding.emptyText.visibleIf(messages.isEmpty() && !state.messagesLoading)

                    adapter.submit(messages, state.username)
                    currentChat = state.selectedChat
                    restoreScrollAfterSubmit(
                        oldCount = oldCount,
                        newCount = messages.size,
                        wasAtBottom = wasAtBottom,
                        messagesLoading = state.messagesLoading
                    )
                }
            }
        }
    }

    private fun rememberScrollPositionForPagination() {
        val layoutManager = binding.messagesList.layoutManager as? LinearLayoutManager ?: return
        val firstPosition = layoutManager.findFirstVisibleItemPosition()
        if (firstPosition == NO_POSITION) return
        val firstView = layoutManager.findViewByPosition(firstPosition)
        paginationAnchorPosition = firstPosition
        paginationAnchorOffset = firstView?.top ?: 0
        keepPositionAfterPagination = true
    }

    private fun restoreScrollAfterSubmit(
        oldCount: Int,
        newCount: Int,
        wasAtBottom: Boolean,
        messagesLoading: Boolean
    ) {
        val recyclerView = _binding?.messagesList ?: return
        recyclerView.post {
            val currentBinding = _binding ?: return@post
            val layoutManager = currentBinding.messagesList.layoutManager as? LinearLayoutManager ?: return@post
            when {
                newCount == 0 -> Unit
                pendingInitialScrollChat == currentChat && newCount > 0 -> {
                    currentBinding.messagesList.scrollToPosition(newCount - 1)
                    pendingInitialScrollChat = null
                }
                oldCount == 0 -> currentBinding.messagesList.scrollToPosition(newCount - 1)
                keepPositionAfterPagination && newCount > oldCount -> {
                    val addedCount = newCount - oldCount
                    val targetPosition = (paginationAnchorPosition + addedCount).coerceIn(0, newCount - 1)
                    layoutManager.scrollToPositionWithOffset(
                        targetPosition,
                        paginationAnchorOffset
                    )
                    keepPositionAfterPagination = false
                }
                keepPositionAfterPagination && !messagesLoading -> keepPositionAfterPagination = false
                wasAtBottom && newCount > oldCount -> currentBinding.messagesList.scrollToPosition(newCount - 1)
            }
        }
    }

    private fun isAtBottom(): Boolean {
        val layoutManager = binding.messagesList.layoutManager as? LinearLayoutManager ?: return true
        val lastVisiblePosition = layoutManager.findLastCompletelyVisibleItemPosition()
        return lastVisiblePosition == NO_POSITION || lastVisiblePosition >= adapter.itemCount - 2
    }

    private companion object {
        const val NO_POSITION = -1
    }
}
