package ru.witashcik.mobraz.chatlab.data.model

import com.google.gson.annotations.SerializedName

data class MessageDto(
    val id: String? = null,
    val from: String? = null,
    val to: String? = "1@channel",
    val data: MessageDataDto? = null,
    val time: String? = null
) {
    val numericId: Long
        get() = id?.toLongOrNull() ?: Long.MAX_VALUE

    val isLocal: Boolean
        get() = id?.startsWith(LOCAL_ID_PREFIX) == true

    val stableKey: String
        get() = id ?: contentKey

    val contentKey: String
        get() = listOf(
            from.orEmpty(),
            to.orEmpty(),
            time.orEmpty(),
            data?.text?.text.orEmpty(),
            data?.image?.link.orEmpty()
        ).joinToString(separator = "|")

    val hasVisibleContent: Boolean
        get() = !data?.text?.text.isNullOrBlank() || !data?.image?.link.isNullOrBlank()

    companion object {
        const val LOCAL_ID_PREFIX = "local:"
    }
}

data class MessageDataDto(
    @SerializedName("Text")
    val text: TextContentDto? = null,
    @SerializedName("Image")
    val image: ImageContentDto? = null
)

data class TextContentDto(
    val text: String? = null
)

data class ImageContentDto(
    val link: String? = null
)
