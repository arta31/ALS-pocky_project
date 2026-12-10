package com.example.als_pocky.kebun7

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.als_pocky.R
import com.example.als_pocky.data7.api.SupabaseApiClient
import com.example.als_pocky.data7.model.KebunModel
import com.example.als_pocky.databinding.ActivityFormKebunBinding
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.launch

// Satu form untuk CREATE (tanpa EXTRA_ID) dan UPDATE (dengan EXTRA_ID)
class FormKebunActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_ID = "EXTRA_ID"
        const val EXTRA_NAMA = "EXTRA_NAMA"
        const val EXTRA_LOKASI = "EXTRA_LOKASI"
        const val EXTRA_LUAS = "EXTRA_LUAS"
        const val EXTRA_POHON = "EXTRA_POHON"
    }

    private lateinit var binding: ActivityFormKebunBinding
    private var kebunId = -1L   // -1 = mode tambah

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityFormKebunBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbar)
        supportActionBar?.apply {
            title = ""
            setDisplayHomeAsUpEnabled(true)
            setHomeAsUpIndicator(R.drawable.ic_back_box)
        }
        binding.toolbar.setNavigationOnClickListener { finish() }

        // Mode edit: isi form dengan data lama
        kebunId = intent.getLongExtra(EXTRA_ID, -1L)
        if (kebunId != -1L) {
            binding.tvJudulForm.text = "Edit Kebun"
            binding.etNamaKebun.setText(intent.getStringExtra(EXTRA_NAMA))
            binding.etLokasi.setText(intent.getStringExtra(EXTRA_LOKASI))
            binding.etLuas.setText(intent.getDoubleExtra(EXTRA_LUAS, 0.0).toString())
            binding.etJumlahPohon.setText(intent.getIntExtra(EXTRA_POHON, 0).toString())
            binding.btnSimpan.text = "Simpan Perubahan"
        }

        binding.btnSimpan.setOnClickListener { simpan() }
    }

    private fun simpan() {
        val nama = binding.etNamaKebun.text.toString().trim()
        val lokasi = binding.etLokasi.text.toString().trim()
        val luas = binding.etLuas.text.toString().toDoubleOrNull()
        val pohon = binding.etJumlahPohon.text.toString().toIntOrNull()

        if (nama.isEmpty() || lokasi.isEmpty() || luas == null || pohon == null || luas <= 0 || pohon <= 0) {
            tampilkanError("Semua field wajib diisi dengan benar.")
            return
        }

        val userId = getSharedPreferences("user_pref", MODE_PRIVATE).getLong("user_id", 0L)
        val kebun = KebunModel(
            user_id = userId,
            nama_kebun = nama,
            lokasi = lokasi,
            luas_ha = luas,
            jumlah_pohon = pohon
        )

        binding.btnSimpan.isEnabled = false
        lifecycleScope.launch {
            try {
                val response = if (kebunId == -1L) {
                    SupabaseApiClient.apiService.tambahKebun(kebun)              // CREATE (POST)
                } else {
                    SupabaseApiClient.apiService.updateKebun("eq.$kebunId", "eq.$userId", kebun) // UPDATE (PATCH)
                }

                if (response.isSuccessful) {
                    val pesan = if (kebunId == -1L) "Kebun ditambahkan" else "Kebun diperbarui"
                    Toast.makeText(this@FormKebunActivity, pesan, Toast.LENGTH_SHORT).show()
                    finish()   // kembali ke daftar, onResume() memuat ulang data
                } else {
                    tampilkanError("Gagal menyimpan (kode ${response.code()}).")
                }
            } catch (e: Exception) {
                tampilkanError("Tidak dapat terhubung ke server. Periksa koneksi internet.")
            } finally {
                binding.btnSimpan.isEnabled = true
            }
        }
    }

    private fun tampilkanError(pesan: String) {
        MaterialAlertDialogBuilder(this)
            .setTitle("Data Kebun")
            .setMessage(pesan)
            .setPositiveButton("OK") { dialog, _ -> dialog.dismiss() }
            .show()
    }
}
