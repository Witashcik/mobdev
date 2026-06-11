package ru.witashcik.mobraz.chatlab.ui.chats

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import kotlinx.coroutines.launch
import ru.witashcik.mobraz.chatlab.databinding.FragmentChatsBinding
import ru.witashcik.mobraz.chatlab.ui.MainViewModel
import ru.witashcik.mobraz.chatlab.ui.common.visibleIf

class ChatsFragment : Fragment() {
    private var _binding: FragmentChatsBinding? = null
    private val binding: FragmentChatsBinding
        get() = requireNotNull(_binding)

    private val viewModel: MainViewModel by activityViewModels()
    private val adapter = ChatsAdapter { channel ->
        viewModel.selectChat(channel)
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentChatsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.chatsList.layoutManager = LinearLayoutManager(requireContext())
        binding.chatsList.adapter = adapter
        binding.logoutButton.setOnClickListener { viewModel.logout() }
        binding.refreshButton.setOnClickListener { viewModel.refreshChannels() }
        observeState()
    }

    override fun onDestroyView() {
        binding.chatsList.adapter = null
        _binding = null
        super.onDestroyView()
    }

    private fun observeState() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state ->
                    binding.chatsProgress.visibleIf(state.channelsLoading)
                    binding.refreshButton.isEnabled = !state.channelsLoading
                    adapter.submit(state.channels, state.selectedChat)
                }
            }
        }
    }
}
