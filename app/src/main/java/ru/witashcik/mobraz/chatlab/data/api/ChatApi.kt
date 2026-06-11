package ru.witashcik.mobraz.chatlab.data.api

import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query
import ru.witashcik.mobraz.chatlab.data.model.LoginRequest
import ru.witashcik.mobraz.chatlab.data.model.MessageDto

interface ChatApi {
    @POST("login")
    suspend fun login(@Body request: LoginRequest): Response<ResponseBody>

    @GET("channels")
    suspend fun channels(): Response<List<String>>

    @GET("channel/{channel}")
    suspend fun channelMessages(
        @Path("channel", encoded = true) channel: String,
        @Query("limit") limit: Int,
        @Query("lastKnownId") lastKnownId: String?,
        @Query("reverse") reverse: Boolean?
    ): Response<List<MessageDto>>

    @GET("inbox/{username}")
    suspend fun inboxMessages(
        @Path("username", encoded = true) username: String,
        @Query("limit") limit: Int,
        @Query("lastKnownId") lastKnownId: String?,
        @Query("reverse") reverse: Boolean?
    ): Response<List<MessageDto>>

    @POST("messages")
    suspend fun sendMessage(@Body message: MessageDto): Response<ResponseBody>

    @POST("logout")
    suspend fun logout(): Response<Unit>
}
