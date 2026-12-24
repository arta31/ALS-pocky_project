package com.example.als_pocky.kebun7

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.als_pocky.R
import com.example.als_pocky.data7.api.SupabaseApiClient
import com.example.als_pocky.data7.model.KebunModel
import com.example.als_pocky.databinding.ActivityKebunBinding
import com.example.als_pocky.kamera8.QrKebunActivity
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch

// Kebun Saya: READ (daftar) + DELETE (hapus), tombol ke form CREATE / UPDATE
class KebunActivity : AppCompatActivity() {

    private lateinit var binding: ActivityKebunBinding
    private var userId = 0L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityKebunBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbar)
        supportActionBar?.apply {
            title = ""
            setDisplayHomeAsUpEnabled(true)
            setHomeAsUpIndicator(R.drawable.ic_back_box)
        }
        binding.toolbar.setNavigationOnClickListener { finish() }

        // id user yang sedang login (disimpan AuthActivity)
        userId = getSharedPreferences("user_pref", MODE_PRIVATE).getLong("user_id", 0L)

        binding.rvKebun.layoutManager = LinearLayoutManager(this)

        // CREATE -> buka form kosong
        binding.btnTambah.setOnClickListener {
            startActivity(Intent(this, FormKebunActivity::class.java))
        }
    }

    // Dipanggil setiap kembali dari form, jadi daftar selalu terbaru
    override fun onResume() {
        super.onResume()
        loadKebun()
    }

    // READ: GET /kebun?user_id=eq.<id>
    private fun loadKebun() {
        lifecycleScope.launch {
            try {
                val daftar = SupabaseApiClient.apiService.getKebun("eq.$userId")
                binding.rvKebun.adapter = KebunAdapter(
                    daftar,
                    onEdit = { kebun -> bukaFormEdit(kebun) },
                    onHapus = { kebun -> konfirmasiHapus(kebun) },
                    onQr = { kebun -> bukaQr(kebun) }
                )
                binding.tvJumlah.text = "${daftar.size} kebun terdaftar"
                binding.tvKosong.visibility = if (daftar.isEmpty()) View.VISIBLE else View.GONE
            } catch (e: Exception) {
                binding.tvJumlah.text = "Gagal memuat data kebun"
                Toast.makeText(this@KebunActivity, "Tidak dapat terhubung ke server", Toast.LENGTH_SHORT).show()
            }
        }
    }

    // UPDATE -> buka form berisi data kebun yang dipilih
    private fun bukaFormEdit(kebun: KebunModel) {
        val intent = Intent(this, FormKebunActivity::class.java)
        intent.putExtra(FormKebunActivity.EXTRA_ID, kebun.id)
        intent.putExtra(FormKebunActivity.EXTRA_NAMA, kebun.nama_kebun)
        intent.putExtra(FormKebunActivity.EXTRA_LOKASI, kebun.lokasi)
        intent.putExtra(FormKebunActivity.EXTRA_LUAS, kebun.luas_ha)
        intent.putExtra(FormKebunActivity.EXTRA_POHON, kebun.jumlah_pohon)
        startActivity(intent)
    }

    // Progres 8 (P14): tampilkan QR kebun yang dipilih
    private fun bukaQr(kebun: KebunModel) {
        val intent = Intent(this, QrKebunActivity::class.java)
        intent.putExtra(QrKebunActivity.EXTRA_ID, kebun.id)
        intent.putExtra(QrKebunActivity.EXTRA_NAMA, kebun.nama_kebun)
        intent.putExtra(QrKebunActivity.EXTRA_LOKASI, kebun.lokasi)
        startActivity(intent)
    }

    private fun konfirmasiHapus(kebun: KebunModel) {
        MaterialAlertDialogBuilder(this)
            .setTitle("Hapus Kebun")
            .setMessage("Hapus \"${kebun.nama_kebun}\"? Data panen kebun ini tetap ada, tapi tidak lagi terhubung ke kebun.")
            .setNegativeButton("Batal") { dialog, _ -> dialog.dismiss() }
            .setPositiveButton("Hapus") { _, _ -> hapusKebun(kebun) }
            .show()
    }

    // DELETE: DELETE /kebun?id=eq.<id>
    private fun hapusKebun(kebun: KebunModel) {
        lifecycleScope.launch {
            try {
                val response = SupabaseApiClient.apiService.hapusKebun("eq.${kebun.id}", "eq.$userId")
                if (response.isSuccessful) {
                    // Progres 9 (p15): Snackbar (materi P4) sebagai informasi ringkas setelah hapus
                    Snackbar.make(binding.root, "Kebun ${kebun.nama_kebun} dihapus", Snackbar.LENGTH_SHORT)
                        .setAction("Tutup") {
                            Log.e("Info Snackbar", "Snackbar ditutup")
                        }
                        .show()
                    loadKebun()
                } else {
                    Toast.makeText(this@KebunActivity, "Gagal menghapus (kode ${response.code()})", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Toast.makeText(this@KebunActivity, "Tidak dapat terhubung ke server", Toast.LENGTH_SHORT).show()
            }
        }
    }
}
