package ru.witashcik.mobraz.chatlab.ui

import android.app.AlertDialog
import android.os.Bundle
import android.view.View
import androidx.activity.OnBackPressedCallback
import androidx.activity.viewModels
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentActivity
import androidx.fragment.app.commit
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.launch
import ru.witashcik.mobraz.chatlab.ChatApplication
import ru.witashcik.mobraz.chatlab.R
import ru.witashcik.mobraz.chatlab.databinding.ActivityMainBinding
import ru.witashcik.mobraz.chatlab.ui.chats.ChatsFragment
import ru.witashcik.mobraz.chatlab.ui.image.ImageFragment
import ru.witashcik.mobraz.chatlab.ui.login.LoginFragment
import ru.witashcik.mobraz.chatlab.ui.messages.EmptyDetailFragment
import ru.witashcik.mobraz.chatlab.ui.messages.MessagesFragment

class MainActivity : FragmentActivity() {
    private lateinit var binding: ActivityMainBinding

    private val factory: MainViewModelFactory by lazy {
        val container = (application as ChatApplication).container
        MainViewModelFactory(container.repository)
    }

    private val viewModel: MainViewModel by viewModels { factory }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setupBackPress()
        observeState()
        observeEvents()
    }

    private fun setupBackPress() {
        onBackPressedDispatcher.addCallback(
            this,
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    val state = viewModel.uiState.value
                    when {
                        state.openedImagePath != null -> viewModel.closeImage()
                        state.selectedChat != null -> viewModel.closeChat()
                        else -> finish()
                    }
                }
            }
        )
    }

    private fun observeState() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state ->
                    render(state)
                }
            }
        }
    }

    private fun observeEvents() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.events.collect { event ->
                    if (event is UiEvent.ShowMessage) {
                        AlertDialog.Builder(this@MainActivity)
                            .setTitle(R.string.error_title)
                            .setMessage(event.message.asString(this@MainActivity))
                            .setPositiveButton(R.string.ok, null)
                            .show()
                    }
                }
            }
        }
    }

    private fun render(state: MainUiState) {
        if (isTwoPane()) {
            renderTwoPane(state)
        } else {
            renderSinglePane(state)
        }
    }

    private fun renderSinglePane(state: MainUiState) {
        binding.mainContainer.visibility = View.VISIBLE
        val fragment = when {
            !state.isLoggedIn -> FragmentSpec(TAG_LOGIN) { LoginFragment() }
            state.openedImagePath != null -> FragmentSpec(TAG_IMAGE) { ImageFragment() }
            state.selectedChat != null -> FragmentSpec(TAG_MESSAGES) { MessagesFragment() }
            else -> FragmentSpec(TAG_CHATS) { ChatsFragment() }
        }
        showFragment(R.id.main_container, fragment)
    }

    private fun renderTwoPane(state: MainUiState) {
        if (!state.isLoggedIn) {
            binding.twoPaneContainer.visibility = View.GONE
            binding.mainContainer.visibility = View.VISIBLE
            showFragment(R.id.main_container, FragmentSpec(TAG_LOGIN) { LoginFragment() })
            return
        }
        binding.mainContainer.visibility = View.GONE
        binding.twoPaneContainer.visibility = View.VISIBLE
        showFragment(R.id.chats_container, FragmentSpec(TAG_CHATS) { ChatsFragment() })
        val detailFragment = when {
            state.openedImagePath != null -> FragmentSpec(TAG_IMAGE) { ImageFragment() }
            state.selectedChat != null -> FragmentSpec(TAG_MESSAGES) { MessagesFragment() }
            else -> FragmentSpec(TAG_EMPTY) { EmptyDetailFragment() }
        }
        showFragment(R.id.detail_container, detailFragment)
    }

    private fun showFragment(containerId: Int, spec: FragmentSpec) {
        val current = supportFragmentManager.findFragmentById(containerId)
        if (current?.tag == spec.tag) return
        supportFragmentManager.commit {
            replace(containerId, spec.factory(), spec.tag)
        }
    }

    private fun isTwoPane(): Boolean {
        return resources.getBoolean(R.bool.is_two_pane)
    }

    private data class FragmentSpec(
        val tag: String,
        val factory: () -> Fragment
    )

    private companion object {
        const val TAG_LOGIN = "login"
        const val TAG_CHATS = "chats"
        const val TAG_MESSAGES = "messages"
        const val TAG_IMAGE = "image"
        const val TAG_EMPTY = "empty"
    }
}
