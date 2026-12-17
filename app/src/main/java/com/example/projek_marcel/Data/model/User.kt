package com.example.projek_marcel.Data.model

import com.google.gson.annotations.SerializedName

data class User(
    val id: Int? = null,
    val created_at: String? = null,
    val username: String? = null,
    val password: String? = null,
    val full_name: String? = null,
    val gender: String? = null
)