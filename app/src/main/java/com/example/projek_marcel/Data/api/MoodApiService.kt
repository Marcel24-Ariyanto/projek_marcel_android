package com.example.projek_marcel.Data.api

import com.example.projek_marcel.Data.model.Mood
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Headers
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Query

interface MoodApiService {
    @Headers("Accept-Profile: projekandroid")
    @GET("mood")
    suspend fun getMood(
        @Header("apikey") apiKey: String,
        @Query("id_user") userFilter: String = "eq.1",
        @Query("select") columns: String = "*",
        @Query("order") order: String = "id.desc"
    ): List<Mood>

    // Query khusus untuk mengambil kolom title saja (lebih ringan untuk hitung mood terbanyak)
    @Headers("Accept-Profile: projekandroid")
    @GET("mood")
    suspend fun getMoodTitles(
        @Header("apikey") apiKey: String,
        @Query("id_user") userFilter: String = "eq.1",
        @Query("select") columns: String = "title"
    ): List<Mood>

    @Headers("Content-Profile: projekandroid")
    @POST("mood")
    suspend fun addMood(
        @Header("apikey") apiKey: String,
        @Body body: Map<String, String>
    ): Response<Unit>

    @Headers("Content-Profile: projekandroid")
    @PATCH("mood")
    suspend fun editMood(
        @Header("apikey") apiKey: String,
        @Query("id") idFilter: String,
        @Body body: Map<String, String>
    ): Response<Unit>

    @Headers("Content-Profile: projekandroid")
    @DELETE("mood")
    suspend fun deleteMood(
        @Header("apikey") apiKey: String,
        @Query("id") idFilter: String
    ): Response<Unit>
}