package com.example.projek_marcel.Data.api
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
object RetrofitClient {
    const val BASE_URL = "https://dmlpprpktepxzxscoxss.supabase.co/rest/v1/"
    const val API_KEY = "sb_publishable_KpP5dqETBU0nga3nbww2nw_o-n7uqbI"

    private val retrofit: Retrofit by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }

    val service: MoodApiService by lazy {
        retrofit.create(MoodApiService::class.java)
    }

    val userService: UserApiService by lazy {
        retrofit.create(UserApiService::class.java)
    }
}