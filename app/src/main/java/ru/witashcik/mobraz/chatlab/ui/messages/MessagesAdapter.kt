package ru.witashcik.mobraz.chatlab.ui.messages

import android.view.Gravity
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.LinearLayout
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.RecyclerView
import coil.load
import ru.witashcik.mobraz.chatlab.R
import ru.witashcik.mobraz.chatlab.data.model.MessageDto
import ru.witashcik.mobraz.chatlab.databinding.ItemMessageImageBinding
import ru.witashcik.mobraz.chatlab.databinding.ItemMessageTextBinding
import ru.witashcik.mobraz.chatlab.ui.common.ImageUrl
import ru.witashcik.mobraz.chatlab.ui.common.MessageTimeFormatter

class MessagesAdapter(
    private val onImageClick: (String) -> Unit
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
    private var items: List<MessageDto> = emptyList()
    private var username: String = ""

    override fun getItemViewType(position: Int): Int {
        return if (items[position].data?.image?.link != null) VIEW_TYPE_IMAGE else VIEW_TYPE_TEXT
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        return if (viewType == VIEW_TYPE_IMAGE) {
            val binding = ItemMessageImageBinding.inflate(LayoutInflater.from(parent.context), parent, false)
            ImageViewHolder(binding)
        } else {
            val binding = ItemMessageTextBinding.inflate(LayoutInflater.from(parent.context), parent, false)
            TextViewHolder(binding)
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        val message = items[position]
        when (holder) {
            is TextViewHolder -> holder.bind(message)
            is ImageViewHolder -> holder.bind(message)
        }
    }

    override fun getItemCount(): Int = items.size

    fun submit(newItems: List<MessageDto>, newUsername: String) {
        val oldItems = items
        val diff = DiffUtil.calculateDiff(
            object : DiffUtil.Callback() {
                override fun getOldListSize(): Int = oldItems.size
                override fun getNewListSize(): Int = newItems.size
                override fun areItemsTheSame(oldItemPosition: Int, newItemPosition: Int): Boolean {
                    val oldItem = oldItems[oldItemPosition]
                    val newItem = newItems[newItemPosition]
                    val oldId = oldItem.id
                    val newId = newItem.id
                    return if (oldId != null && newId != null) {
                        oldId == newId
                    } else {
                        oldItem.from == newItem.from &&
                            oldItem.time == newItem.time &&
                            oldItem.data == newItem.data
                    }
                }
                override fun areContentsTheSame(oldItemPosition: Int, newItemPosition: Int): Boolean {
                    return oldItems[oldItemPosition] == newItems[newItemPosition]
                }
            }
        )
        items = newItems
        username = newUsername
        diff.dispatchUpdatesTo(this)
    }

    private fun applySide(root: LinearLayout, message: MessageDto) {
        root.gravity = if (message.from == username) Gravity.END else Gravity.START
    }

    inner class TextViewHolder(
        private val binding: ItemMessageTextBinding
    ) : RecyclerView.ViewHolder(binding.root) {
        fun bind(message: MessageDto) {
            applySide(binding.messageRoot, message)
            binding.messageAuthor.text = message.from.orEmpty()
            binding.messageText.text = message.data?.text?.text.orEmpty()
            binding.messageText.setBackgroundResource(
                if (message.from == username) R.drawable.message_text_background_out else R.drawable.message_text_background
            )
            binding.messageTime.text = MessageTimeFormatter.format(message.time)
        }
    }

    inner class ImageViewHolder(
        private val binding: ItemMessageImageBinding
    ) : RecyclerView.ViewHolder(binding.root) {
        fun bind(message: MessageDto) {
            val path = message.data?.image?.link.orEmpty()
            applySide(binding.messageRoot, message)
            binding.messageAuthor.text = message.from.orEmpty()
            binding.messageTime.text = MessageTimeFormatter.format(message.time)
            binding.messageImage.load(ImageUrl.thumb(path))
            binding.messageImage.setOnClickListener {
                if (path.isNotBlank()) {
                    onImageClick(path)
                }
            }
        }
    }

    private companion object {
        const val VIEW_TYPE_TEXT = 1
        const val VIEW_TYPE_IMAGE = 2
    }
}
