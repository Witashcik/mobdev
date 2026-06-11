package ru.witashcik.mobraz.chatlab.ui.common

import ru.witashcik.mobraz.chatlab.data.repository.ChatRepository

object ImageUrl {
    fun thumb(path: String): String {
        return ChatRepository.BASE_URL + "thumb/" + path
    }

    fun full(path: String): String {
        return ChatRepository.BASE_URL + "img/" + path
    }
}
