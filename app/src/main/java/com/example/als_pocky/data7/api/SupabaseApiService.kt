package com.example.als_pocky.data7.api

import com.example.als_pocky.data7.model.UserModel
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Headers
import retrofit2.http.POST
import retrofit2.http.Query

// Endpoint REST API Supabase: https://<project>.supabase.co/rest/v1/<nama-tabel>
// Accept-Profile  = schema untuk GET (baca)
// Content-Profile = schema untuk POST/PATCH/DELETE (tulis)
interface SupabaseApiService {

    // ===== USERS =====

    // Register: POST /users
    // 💡 BARU: "Prefer: return=representation" -> Supabase mengembalikan baris yang baru dibuat (lengkap dengan id)
    @Headers("Content-Profile: semawit", "Prefer: return=representation")
    @POST("users")
    suspend fun register(@Body user: UserModel): Response<List<UserModel>>

    // Login: GET /users?username=eq.arta
    @Headers("Accept-Profile: semawit")
    @GET("users")
    suspend fun getUserByUsername(@Query("username") username: String): List<UserModel>
}
