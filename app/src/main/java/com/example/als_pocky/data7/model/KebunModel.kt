package com.example.als_pocky.data7.model

// 1 baris tabel semawit.kebun di Supabase.
// user_id = pemilik kebun (id dari tabel users yang sedang login)
data class KebunModel(
    val id: Long? = null,
    val user_id: Long,
    val nama_kebun: String,
    val lokasi: String,
    val luas_ha: Double,
    val jumlah_pohon: Int,
    val created_at: String? = null
)
