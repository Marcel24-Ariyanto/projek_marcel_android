package com.example.projek_marcel.Data.api
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
object RetrofitClient {
    const val BASE_URL = "https://dmlpprpktepxzxscoxss.supabase.co/rest/v1/"
    const val API_KEY = "sb_publishable_KpP5dqETBU0nga3nbww2nw_o-n7uqbI"
    val service: MoodApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(MoodApiService::class.java)
    }
}