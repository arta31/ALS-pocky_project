package com.example.als_pocky.data7.model

// 1 baris tabel semawit.panen di Supabase.
// kebun_id boleh null (panen tanpa memilih kebun).
// tanggal dikirim dari HP dengan format "yyyy-MM-dd'T'HH:mm:ss" (waktu lokal).
data class PanenModel(
    val id: Long? = null,
    val user_id: Long,
    val kebun_id: Long? = null,
    val berat_kg: Double,
    val harga_per_kg: Double,
    val total: Double,
    val tanggal: String? = null,
    val updated_at: String? = null,   // terisi kalau panen pernah diedit
    val created_at: String? = null
)
