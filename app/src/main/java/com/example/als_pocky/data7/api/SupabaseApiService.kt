package com.example.als_pocky.data7.api

import com.example.als_pocky.data7.model.KebunModel
import com.example.als_pocky.data7.model.PanenModel
import com.example.als_pocky.data7.model.UserModel
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Headers
import retrofit2.http.PATCH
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

    // ===== KEBUN (CRUD) =====

    // READ: GET /kebun?user_id=eq.1&order=id.desc -> hanya kebun milik user yang login
    @Headers("Accept-Profile: semawit")
    @GET("kebun")
    suspend fun getKebun(
        @Query("user_id") userId: String,
        @Query("order") order: String = "id.desc"
    ): List<KebunModel>

    // CREATE: POST /kebun -> 201 Created
    @Headers("Content-Profile: semawit")
    @POST("kebun")
    suspend fun tambahKebun(@Body kebun: KebunModel): Response<Void>

    // UPDATE: PATCH /kebun?id=eq.5&user_id=eq.1 -> 204 No Content
    // user_id ikut difilter supaya hanya bisa mengubah data milik sendiri
    @Headers("Content-Profile: semawit")
    @PATCH("kebun")
    suspend fun updateKebun(
        @Query("id") id: String,
        @Query("user_id") userId: String,
        @Body kebun: KebunModel
    ): Response<Void>

    // DELETE: DELETE /kebun?id=eq.5&user_id=eq.1 -> 204 No Content
    @Headers("Content-Profile: semawit")
    @DELETE("kebun")
    suspend fun hapusKebun(@Query("id") id: String, @Query("user_id") userId: String): Response<Void>

    // ===== PANEN (CRUD) =====

    // READ: GET /panen?user_id=eq.1&order=tanggal.desc -> terbaru di atas
    @Headers("Accept-Profile: semawit")
    @GET("panen")
    suspend fun getPanen(
        @Query("user_id") userId: String,
        @Query("order") order: String = "tanggal.desc"
    ): List<PanenModel>

    // CREATE: POST /panen -> 201 Created
    @Headers("Content-Profile: semawit")
    @POST("panen")
    suspend fun tambahPanen(@Body panen: PanenModel): Response<Void>

    // UPDATE: PATCH /panen?id=eq.5&user_id=eq.1 -> 204 No Content
    // user_id ikut difilter supaya hanya bisa mengubah data milik sendiri
    @Headers("Content-Profile: semawit")
    @PATCH("panen")
    suspend fun updatePanen(
        @Query("id") id: String,
        @Query("user_id") userId: String,
        @Body panen: PanenModel
    ): Response<Void>

    // DELETE: DELETE /panen?id=eq.5&user_id=eq.1 -> 204 No Content
    @Headers("Content-Profile: semawit")
    @DELETE("panen")
    suspend fun hapusPanen(@Query("id") id: String, @Query("user_id") userId: String): Response<Void>
}
