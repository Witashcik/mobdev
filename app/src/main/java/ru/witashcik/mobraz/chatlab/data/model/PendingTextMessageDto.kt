package ru.witashcik.mobraz.chatlab.data.model

data class PendingTextMessageDto(
    val localId: String,
    val from: String,
    val to: String,
    val text: String,
    val time: String
) {
    fun toLocalMessage(): MessageDto {
        return MessageDto(
            id = localId,
            from = from,
            to = to,
            data = MessageDataDto(text = TextContentDto(text)),
            time = time
        )
    }

    fun toNetworkMessage(): MessageDto {
        return MessageDto(
            from = from,
            to = to,
            data = MessageDataDto(text = TextContentDto(text)),
            time = time
        )
    }
}
