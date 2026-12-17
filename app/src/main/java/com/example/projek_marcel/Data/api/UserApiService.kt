package com.example.projek_marcel.Data.api

import com.example.projek_marcel.Data.model.User
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Headers
import retrofit2.http.Query

interface UserApiService {
    @Headers("Accept-Profile: projekandroid")
    @GET("users")
    suspend fun loginUser(
        @Header("apikey") apiKey: String,
        @Query("username") usernameFilter: String,
        @Query("password") passwordFilter: String,
        @Query("select") columns: String = "*"
    ): List<User>
}