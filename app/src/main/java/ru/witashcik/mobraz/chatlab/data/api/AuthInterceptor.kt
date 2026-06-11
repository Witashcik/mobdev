package ru.witashcik.mobraz.chatlab.data.api

import okhttp3.Interceptor
import okhttp3.Response

class AuthInterceptor(
    private val tokenProvider: AuthTokenProvider
) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val token = tokenProvider.token
        val needsToken = request.url.encodedPath != "/login"
        val authorizedRequest = if (token.isNullOrBlank() || !needsToken) {
            request
        } else {
            request.newBuilder()
                .header("X-Auth-Token", token)
                .build()
        }
        return chain.proceed(authorizedRequest)
    }
}
