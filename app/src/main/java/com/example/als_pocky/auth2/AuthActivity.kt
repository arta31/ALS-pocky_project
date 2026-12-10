package com.example.als_pocky.auth2

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.als_pocky.base3.BaseActivity
import com.example.als_pocky.data7.api.SupabaseApiClient
import com.example.als_pocky.databinding.ActivityAuthBinding
import com.example.als_pocky.register4.EmailGmailActivity
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.launch

class AuthActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAuthBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAuthBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnLogin.setOnClickListener {
            val username = binding.etUsername.text.toString().trim()
            val password = binding.etPassword.text.toString()

            if (username.isEmpty() || password.isEmpty()) {
                tampilkanError("Username dan password wajib diisi.")
            } else {
                loginKeSupabase(username, password)
            }
        }

        // Register With Gmail -> halaman input email
        binding.btnRegisterGmail.setOnClickListener {
            startActivity(Intent(this, EmailGmailActivity::class.java))
        }
    }

    // Cari user di tabel users (GET /users?username=eq.xxx), lalu cocokkan password
    private fun loginKeSupabase(username: String, password: String) {
        binding.btnLogin.isEnabled = false

        lifecycleScope.launch {
            try {
                // 💡 BARU: filter PostgREST "eq." = equal (sama dengan)
                val hasil = SupabaseApiClient.apiService.getUserByUsername("eq.$username")
                val user = hasil.firstOrNull()

                if (user != null && user.password == password) {
                    // Login berhasil: simpan sesi (bukan data akun) di user_pref
                    getSharedPreferences("user_pref", MODE_PRIVATE).edit()
                        .putBoolean("isLogin", true)
                        .putLong("user_id", user.id ?: 0L)   // dipakai CRUD kebun & panen
                        .putString("username", user.username)
                        .putString("nama", user.nama)
                        .apply()

                    startActivity(Intent(this@AuthActivity, BaseActivity::class.java))
                    finish()
                } else {
                    tampilkanError("Username atau password salah. Silakan coba lagi.")
                }
            } catch (e: Exception) {
                tampilkanError("Tidak dapat terhubung ke server. Periksa koneksi internet.")
            } finally {
                binding.btnLogin.isEnabled = true
            }
        }
    }

    private fun tampilkanError(pesan: String) {
        MaterialAlertDialogBuilder(this)
            .setTitle("Login Gagal")
            .setMessage(pesan)
            .setPositiveButton("OK") { dialog, _ -> dialog.dismiss() }
            .show()
    }
}
