package com.example.als_pocky.transaksi1

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.example.als_pocky.R
import com.example.als_pocky.base3.BaseActivity
import com.example.als_pocky.data7.api.SupabaseApiClient
import com.example.als_pocky.data7.model.KebunModel
import com.example.als_pocky.data7.model.PanenModel
import com.example.als_pocky.databinding.FragmentPanenBinding
import com.example.als_pocky.kebun7.KebunActivity
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

// Pindahan dari InputTransaksiActivity -> sekarang jadi menu "Panen" di bottom nav
class PanenFragment : Fragment() {

    private var _binding: FragmentPanenBinding? = null
    private val binding get() = _binding!!

    private var daftarKebun = listOf<KebunModel>()
    private var userId = 0L

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        _binding = FragmentPanenBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        (requireActivity() as AppCompatActivity).setSupportActionBar(binding.toolbar)
        (requireActivity() as AppCompatActivity).supportActionBar?.apply {
            title = "Input Panen"
            setDisplayShowTitleEnabled(true)
        }

        // Estimasi pendapatan berubah otomatis setiap kali user mengetik
        binding.etBeratPanen.doAfterTextChanged { hitungEstimasi() }
        binding.etHargaBuah.doAfterTextChanged { hitungEstimasi() }

        userId = requireContext().getSharedPreferences("user_pref", android.content.Context.MODE_PRIVATE)
            .getLong("user_id", 0L)

        binding.tvInfoKebun.setOnClickListener {
            startActivity(Intent(requireContext(), KebunActivity::class.java))
        }

        binding.btnHitungBagi.setOnClickListener {
            val berat = binding.etBeratPanen.text.toString().toDoubleOrNull()
            val harga = binding.etHargaBuah.text.toString().toDoubleOrNull()

            when {
                // Panen wajib tercatat di salah satu kebun
                daftarKebun.isEmpty() -> mintaTambahKebun()
                binding.spKebun.selectedItemPosition == 0 ->
                    Toast.makeText(requireContext(), "Pilih kebun terlebih dahulu!", Toast.LENGTH_SHORT).show()
                berat == null || harga == null || berat <= 0 || harga <= 0 ->
                    Toast.makeText(requireContext(), "Isi berat dan harga dengan benar!", Toast.LENGTH_SHORT).show()
                else -> simpanPanen(berat, harga)
            }
        }
    }

    // Dimuat di onResume supaya kebun yang baru ditambahkan langsung muncul di pilihan
    override fun onResume() {
        super.onResume()
        muatKebun()
    }

    // Belum punya kebun -> arahkan ke halaman Kebun Saya
    private fun mintaTambahKebun() {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Belum Ada Kebun")
            .setMessage("Setiap panen harus tercatat di kebun. Tambahkan kebun terlebih dahulu.")
            .setNegativeButton("Nanti", null)
            .setPositiveButton("Tambah Kebun") { _, _ ->
                startActivity(Intent(requireContext(), KebunActivity::class.java))
            }
            .show()
    }

    // Isi pilihan kebun dari tabel kebun (GET /kebun?user_id=eq.x)
    private fun muatKebun() {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                daftarKebun = SupabaseApiClient.apiService.getKebun("eq.$userId")
            } catch (e: CancellationException) {
                throw e   // pindah menu -> request dibatalkan, jangan sentuh tampilan
            } catch (e: Exception) {
                daftarKebun = emptyList()
            }
            // Item pertama = petunjuk (bukan pilihan), sisanya nama kebun
            val petunjuk = if (daftarKebun.isEmpty()) "Belum ada kebun" else "Pilih kebun"
            val pilihan = listOf(petunjuk) + daftarKebun.map { it.nama_kebun }
            binding.spKebun.adapter = ArrayAdapter(
                requireContext(), android.R.layout.simple_spinner_dropdown_item, pilihan
            )
            // Info langsung di form kalau belum ada kebun
            binding.tvInfoKebun.visibility = if (daftarKebun.isEmpty()) View.VISIBLE else View.GONE
        }
    }

    // CREATE: POST /panen, lalu buka halaman Hasil Bagi
    private fun simpanPanen(berat: Double, harga: Double) {
        val totalPendapatan = berat * harga
        val sekarang = LocalDateTime.now()
        val posisi = binding.spKebun.selectedItemPosition
        val kebunId = daftarKebun[posisi - 1].id   // posisi 0 = petunjuk, sudah dicegah di validasi

        val panen = PanenModel(
            user_id = userId,
            kebun_id = kebunId,
            berat_kg = berat,
            harga_per_kg = harga,
            total = totalPendapatan,
            // Waktu lokal HP dikirim ke kolom tanggal
            tanggal = sekarang.format(DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss"))
        )

        binding.btnHitungBagi.isEnabled = false
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val response = SupabaseApiClient.apiService.tambahPanen(panen)
                if (!response.isSuccessful) {
                    Toast.makeText(requireContext(), "Gagal menyimpan (kode ${response.code()})", Toast.LENGTH_SHORT).show()
                    binding.btnHitungBagi.isEnabled = true
                    return@launch
                }

                // Data untuk halaman Hasil Bagi & Laporan PDF
                val tanggalTeks = sekarang.format(DateTimeFormatter.ofPattern("dd MMM yyyy, HH.mm", Locale("id", "ID")))
                val intent = Intent(requireContext(), HasilBagiActivity::class.java)
                intent.putExtra("TOTAL_PENDAPATAN", totalPendapatan)
                intent.putExtra("BERAT", berat)
                intent.putExtra("HARGA", harga)
                intent.putExtra("TANGGAL", tanggalTeks)

                // Kosongkan form, pindah menu ke Beranda, lalu buka Hasil Bagi
                binding.etBeratPanen.text?.clear()
                binding.etHargaBuah.text?.clear()
                val activity = requireActivity() as BaseActivity
                activity.bukaMenu(R.id.nav_beranda)
                activity.startActivity(intent)
            } catch (e: CancellationException) {
                throw e   // pindah menu -> request dibatalkan, jangan sentuh tampilan
            } catch (e: Exception) {
                Toast.makeText(requireContext(), "Tidak dapat terhubung ke server", Toast.LENGTH_SHORT).show()
                binding.btnHitungBagi.isEnabled = true
            }
        }
    }

    // Menghitung berat x harga lalu menampilkannya di tvEstimasi
    private fun hitungEstimasi() {
        val berat = binding.etBeratPanen.text.toString().toDoubleOrNull() ?: 0.0
        val harga = binding.etHargaBuah.text.toString().toDoubleOrNull() ?: 0.0
        val formatAngka = NumberFormat.getInstance(Locale("id", "ID"))
        binding.tvEstimasi.text = "Rp ${formatAngka.format((berat * harga).toLong())}"
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
