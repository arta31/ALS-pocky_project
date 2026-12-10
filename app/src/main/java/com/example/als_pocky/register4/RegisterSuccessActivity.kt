package com.example.als_pocky.register4

import android.content.Intent
import android.os.Bundle
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import com.example.als_pocky.auth2.AuthActivity
import com.example.als_pocky.databinding.ActivityRegisterSuccessBinding

class RegisterSuccessActivity : AppCompatActivity() {

    private lateinit var binding: ActivityRegisterSuccessBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityRegisterSuccessBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Data akun yang baru masuk ke tabel users (dikirim dari RegisterActivity)
        binding.tvNama.text = intent.getStringExtra("NAMA") ?: "-"
        binding.tvEmail.text = intent.getStringExtra("EMAIL") ?: "-"
        binding.tvUsername.text = "@" + (intent.getStringExtra("USERNAME") ?: "-")

        binding.btnKeLogin.setOnClickListener { kembaliKeLogin() }

        // Tombol Back HP juga diarahkan ke Login (bukan kembali ke form Registrasi)
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                kembaliKeLogin()
            }
        })
    }

    // Kembali ke AuthActivity yang sudah ada di tumpukan,
    // sekaligus menutup halaman Email & Registrasi di atasnya
    private fun kembaliKeLogin() {
        val intent = Intent(this, AuthActivity::class.java)
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        startActivity(intent)
        finish()
    }
}