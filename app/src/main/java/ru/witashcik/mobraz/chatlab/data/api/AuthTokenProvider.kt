package ru.witashcik.mobraz.chatlab.data.api

class AuthTokenProvider {
    @Volatile
    var token: String? = null
}
