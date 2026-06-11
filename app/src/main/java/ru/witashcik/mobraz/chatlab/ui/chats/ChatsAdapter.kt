package ru.witashcik.mobraz.chatlab.ui.chats

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.RecyclerView
import ru.witashcik.mobraz.chatlab.databinding.ItemChatBinding

class ChatsAdapter(
    private val onClick: (String) -> Unit
) : RecyclerView.Adapter<ChatsAdapter.ChatViewHolder>() {
    private var items: List<String> = emptyList()
    private var selectedChat: String? = null

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ChatViewHolder {
        val binding = ItemChatBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ChatViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ChatViewHolder, position: Int) {
        holder.bind(items[position], selectedChat)
    }

    override fun getItemCount(): Int = items.size

    fun submit(newItems: List<String>, newSelectedChat: String?) {
        val oldItems = items
        val oldSelectedChat = selectedChat
        val diff = DiffUtil.calculateDiff(
            object : DiffUtil.Callback() {
                override fun getOldListSize(): Int = oldItems.size
                override fun getNewListSize(): Int = newItems.size
                override fun areItemsTheSame(oldItemPosition: Int, newItemPosition: Int): Boolean {
                    return oldItems[oldItemPosition] == newItems[newItemPosition]
                }
                override fun areContentsTheSame(oldItemPosition: Int, newItemPosition: Int): Boolean {
                    val oldItem = oldItems[oldItemPosition]
                    val newItem = newItems[newItemPosition]
                    return oldItem == newItem &&
                        (oldItem == oldSelectedChat) == (newItem == newSelectedChat)
                }
            }
        )
        items = newItems
        selectedChat = newSelectedChat
        diff.dispatchUpdatesTo(this)
    }

    inner class ChatViewHolder(
        private val binding: ItemChatBinding
    ) : RecyclerView.ViewHolder(binding.root) {
        fun bind(channel: String, selected: String?) {
            binding.chatName.text = channel
            binding.chatName.isSelected = channel == selected
            binding.root.setOnClickListener { onClick(channel) }
        }
    }
}
