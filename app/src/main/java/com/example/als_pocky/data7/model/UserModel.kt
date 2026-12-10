package com.example.als_pocky.data7.model

// 1 baris tabel mobile.users di Supabase.
// id & created_at dibuat otomatis oleh database, jadi null saat insert
// (Gson tidak mengirim field yang null).
data class UserModel(
    val id: Long? = null,
    val nama: String,
    val email: String,
    val username: String,
    val password: String,
    val created_at: String? = null
)
