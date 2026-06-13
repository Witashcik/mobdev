package ru.witashcik.mobraz.chatlab.data

import android.content.Context
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import ru.witashcik.mobraz.chatlab.data.api.AuthInterceptor
import ru.witashcik.mobraz.chatlab.data.api.AuthTokenProvider
import ru.witashcik.mobraz.chatlab.data.api.ChatApi
import ru.witashcik.mobraz.chatlab.data.repository.ChatRepository
import ru.witashcik.mobraz.chatlab.data.storage.CacheStorage
import ru.witashcik.mobraz.chatlab.data.network.NetworkMonitor
import ru.witashcik.mobraz.chatlab.data.storage.AuthStorage

class AppContainer(context: Context) {
    private val tokenProvider = AuthTokenProvider()
    val authStorage = AuthStorage(context.applicationContext)

    private val okHttpClient = OkHttpClient.Builder()
        .addInterceptor(AuthInterceptor(tokenProvider))
        .addInterceptor(HttpLoggingInterceptor().apply { level = HttpLoggingInterceptor.Level.BODY })
        .build()

    private val retrofit = Retrofit.Builder()
        .baseUrl(ChatRepository.BASE_URL)
        .client(okHttpClient)
        .addConverterFactory(GsonConverterFactory.create())
        .build()

    private val api = retrofit.create(ChatApi::class.java)

    val cacheStorage = CacheStorage(context.applicationContext)
    private val networkMonitor = NetworkMonitor(context.applicationContext)

    val repository = ChatRepository(api, authStorage, cacheStorage, tokenProvider, networkMonitor)
}
