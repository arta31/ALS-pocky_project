package com.example.als_pocky.data7.api

import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

object SupabaseApiClient {
    // Ganti dengan Project URL & Publishable Key dari dashboard Supabase
    private const val BASE_URL = "https://xoztmieuoawcawqvuvzw.supabase.co/rest/v1/"
    private const val API_KEY = "sb_publishable_-DkW8k_F3G6oRmUvJrx2TA_p5317eJr"

    // 💡 BARU: Interceptor menempelkan header "apikey" ke SEMUA request,
    // jadi tidak perlu ditulis ulang di setiap endpoint
    private val client = OkHttpClient.Builder()
        .addInterceptor { chain ->
            val request = chain.request().newBuilder()
                .addHeader("apikey", API_KEY)
                .build()
            chain.proceed(request)
        }
        .build()

    val apiService: SupabaseApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(SupabaseApiService::class.java)
    }
}
