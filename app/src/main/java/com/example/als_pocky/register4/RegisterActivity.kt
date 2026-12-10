package com.example.als_pocky.register4

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.als_pocky.R
import com.example.als_pocky.data7.api.SupabaseApiClient
import com.example.als_pocky.data7.model.UserModel
import com.example.als_pocky.databinding.ActivityRegisterBinding
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.launch

class RegisterActivity : AppCompatActivity() {

    // Kunci (key) untuk mengirim email dari EmailGmailActivity
    companion object {
        const val EXTRA_EMAIL = "EXTRA_EMAIL"
    }

    private lateinit var binding: ActivityRegisterBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityRegisterBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbar)
        supportActionBar?.apply {
            title = ""
            setDisplayHomeAsUpEnabled(true)
            setHomeAsUpIndicator(R.drawable.ic_back_box)
        }
        binding.toolbar.setNavigationOnClickListener { finish() }

        // Ambil email dari halaman sebelumnya lalu tampilkan (field-nya terkunci)
        val email = intent.getStringExtra(EXTRA_EMAIL) ?: ""
        binding.etEmail.setText(email)

        binding.btnRegistrasi.setOnClickListener {
            val nama = binding.etNama.text.toString().trim()
            val username = binding.etUsername.text.toString().trim()
            val password = binding.etPassword.text.toString()

            // Validasi berurutan sesuai soal
            when {
                nama.isEmpty() || email.isEmpty() || username.isEmpty() || password.isEmpty() ->
                    tampilkanError("Semua field wajib diisi.")

                username.any { it.isWhitespace() } ->
                    tampilkanError("Username tidak boleh mengandung spasi.")

                password.length < 6 ->
                    tampilkanError("Password minimal 6 karakter.")

                else -> simpanKeSupabase(UserModel(
                    nama = nama, email = email, username = username, password = password
                ))
            }
        }
    }

    // INSERT ke tabel users di Supabase (POST /users)
    private fun simpanKeSupabase(user: UserModel) {
        binding.btnRegistrasi.isEnabled = false
        binding.btnRegistrasi.text = "Menyimpan..."

        // 💡 BARU: lifecycleScope.launch -> request jaringan jalan di coroutine, UI tidak macet
        lifecycleScope.launch {
            try {
                val response = SupabaseApiClient.apiService.register(user)
                when {
                    // 201 Created -> data masuk ke tabel users
                    response.isSuccessful -> {
                        val intent = Intent(this@RegisterActivity, RegisterSuccessActivity::class.java)
                        intent.putExtra("NAMA", user.nama)
                        intent.putExtra("EMAIL", user.email)
                        intent.putExtra("USERNAME", user.username)
                        startActivity(intent)
                        finish()
                    }
                    // 409 Conflict -> username/email sudah ada (kolom UNIQUE)
                    response.code() == 409 ->
                        tampilkanError("Username atau email sudah terdaftar.")

                    else ->
                        tampilkanError("Registrasi gagal (kode ${response.code()}).")
                }
            } catch (e: Exception) {
                tampilkanError("Tidak dapat terhubung ke server. Periksa koneksi internet.")
            } finally {
                binding.btnRegistrasi.isEnabled = true
                binding.btnRegistrasi.text = "Registrasi"
            }
        }
    }

    private fun tampilkanError(pesan: String) {
        MaterialAlertDialogBuilder(this)
            .setTitle("Registrasi Gagal")
            .setMessage(pesan)
            .setPositiveButton("OK") { dialog, _ -> dialog.dismiss() }
            .show()
    }
}