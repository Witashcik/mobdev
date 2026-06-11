package ru.witashcik.mobraz.chatlab.ui.messages

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import ru.witashcik.mobraz.chatlab.databinding.FragmentEmptyDetailBinding

class EmptyDetailFragment : Fragment() {
    private var _binding: FragmentEmptyDetailBinding? = null
    private val binding: FragmentEmptyDetailBinding
        get() = requireNotNull(_binding)

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentEmptyDetailBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }
}
