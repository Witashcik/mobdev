package ru.witashcik.mobraz.chatlab.ui.login

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.launch
import ru.witashcik.mobraz.chatlab.databinding.FragmentLoginBinding
import ru.witashcik.mobraz.chatlab.ui.MainViewModel
import ru.witashcik.mobraz.chatlab.ui.common.visibleIf

class LoginFragment : Fragment() {
    private var _binding: FragmentLoginBinding? = null
    private val binding: FragmentLoginBinding
        get() = requireNotNull(_binding)

    private val viewModel: MainViewModel by activityViewModels()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentLoginBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.loginButton.setOnClickListener {
            viewModel.login(
                binding.loginInput.text.toString(),
                binding.passwordInput.text.toString()
            )
        }
        observeState()
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }

    private fun observeState() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state ->
                    binding.loginProgress.visibleIf(state.loginLoading)
                    binding.loginButton.isEnabled = !state.loginLoading
                    binding.loginInput.isEnabled = !state.loginLoading
                    binding.passwordInput.isEnabled = !state.loginLoading
                }
            }
        }
    }
}
