package com.example.projek_marcel.Data.model
import com.google.gson.annotations.SerializedName
data class Mood(
    val id: Long = 0L,
    val created_at: String? = null,
    val title: String? = null,
    val description: String? = null,
    val img: Int? = null,
    val date: String? = null,      // <--- UBAH DARI Long/Int MENJADI String?
    val id_user: Int? = null
)