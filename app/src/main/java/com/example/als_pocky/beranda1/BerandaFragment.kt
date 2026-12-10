package com.example.als_pocky.beranda1

import android.content.Context.MODE_PRIVATE
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import android.widget.PopupMenu
import android.widget.Toast
import java.util.Calendar
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.MenuProvider
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.GridLayoutManager
import com.example.als_pocky.R
import com.example.als_pocky.base3.BaseActivity
import com.example.als_pocky.databinding.FragmentBerandaBinding
import com.example.als_pocky.onboarding6.OnboardingActivity
import com.example.als_pocky.profile2.ProfileActivity
import com.example.als_pocky.riwayat3.RiwayatFragment
import com.example.als_pocky.web1.HargaSawitWebActivity
import com.example.als_pocky.kebun7.KebunActivity
import com.example.als_pocky.data7.api.SupabaseApiClient
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

class BerandaFragment : Fragment() {

    private var _binding: FragmentBerandaBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        _binding = FragmentBerandaBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Toolbar: di Fragment harus lewat (requireActivity() as AppCompatActivity)
        (requireActivity() as AppCompatActivity).setSupportActionBar(binding.toolbar)
        (requireActivity() as AppCompatActivity).supportActionBar?.setDisplayShowTitleEnabled(false)

        // Menu titik tiga di toolbar (pengganti onCreateOptionsMenu di Activity)
        requireActivity().addMenuProvider(object : MenuProvider {
            override fun onCreateMenu(menu: Menu, menuInflater: MenuInflater) {
                menuInflater.inflate(R.menu.main_menu, menu)
            }

            override fun onMenuItemSelected(menuItem: MenuItem): Boolean {
                return when (menuItem.itemId) {
                    // Progres 6 (P11): buka On Board Screen
                    R.id.action_panduan -> {
                        startActivity(Intent(requireContext(), OnboardingActivity::class.java))
                        true
                    }
                    R.id.action_developer -> {
                        startActivity(Intent(requireContext(), ProfileActivity::class.java))
                        true
                    }
                    R.id.action_settings -> {
                        Toast.makeText(requireContext(), "Pengaturan", Toast.LENGTH_SHORT).show()
                        true
                    }
                    R.id.action_tentang -> {
                        Toast.makeText(requireContext(), "SEMAWIT v1.0", Toast.LENGTH_SHORT).show()
                        true
                    }
                    R.id.action_logout -> {
                        (requireActivity() as BaseActivity).konfirmasiLogout()
                        true
                    }
                    else -> false
                }
            }
        }, viewLifecycleOwner, Lifecycle.State.RESUMED)

        // Nama user dari SharedPreferences (disimpan saat login)
        val sharedPref = requireContext().getSharedPreferences("user_pref", MODE_PRIVATE)
        val username = sharedPref.getString("username", "Petani") ?: "Petani"
        binding.tvNamaUser.text = username
        binding.tvInisial.text = username.take(2).uppercase()

        // Sapaan sesuai jam
        val jam = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        binding.tvSapaan.text = when (jam) {
            in 4..10 -> "Selamat pagi,"
            in 11..14 -> "Selamat siang,"
            in 15..17 -> "Selamat sore,"
            else -> "Selamat malam,"
        }

        // Popup notifikasi
        binding.ivNotif.setOnClickListener { v ->
            val popup = PopupMenu(requireContext(), v)
            popup.menuInflater.inflate(R.menu.menu_notif, popup.menu)
            popup.setOnMenuItemClickListener { item ->
                when (item.itemId) {
                    R.id.notif_tandai_dibaca -> {
                        Toast.makeText(requireContext(), "Semua notifikasi ditandai dibaca", Toast.LENGTH_SHORT).show()
                        true
                    }
                    R.id.notif_lihat_semua -> {
                        Toast.makeText(requireContext(), "Belum ada notifikasi", Toast.LENGTH_SHORT).show()
                        true
                    }
                    else -> false
                }
            }
            popup.show()
        }

// ga pakai lagi

//        // "Input Panen" -> pindah ke menu Panen di bottom nav
//        binding.btnInputTransaksi.setOnClickListener {
//            (requireActivity() as BaseActivity).bukaMenu(R.id.nav_panen)
//        }
//
//        // "Harga Sawit" -> tetap membuka Activity WebView
//        binding.btnInfoHarga.setOnClickListener {
//            startActivity(Intent(requireContext(), HargaSawitWebActivity::class.java))
//        }

        // Progres 6 (P11): Grid Menu Cepat pakai RecyclerView + GridLayoutManager
        binding.rvMenu.layoutManager = GridLayoutManager(requireContext(), 2)   // 2 kolom
        pasangMenu(null)

        // "Lihat semua" -> pindah ke menu Riwayat
        binding.tvLihatSemua.setOnClickListener {
            (requireActivity() as BaseActivity).bukaMenu(R.id.nav_riwayat)
        }
    }

    // Progres 7: "Kebun Saya" jadi menu pertama karena panen wajib tercatat di kebun.
    // Dana dikeluarkan dari grid karena sudah ada di bottom nav.
    // jumlahKebun = null -> belum dimuat dari Supabase
    private fun pasangMenu(jumlahKebun: Int?) {
        val ketKebun = when (jumlahKebun) {
            null -> "Kelola kebun sawit"
            0 -> "Belum ada, tambah dulu"
            else -> "$jumlahKebun kebun terdaftar"
        }
        val menuList = listOf(
            MenuBeranda(R.drawable.ic_nav_panen, "Kebun Saya", ketKebun,
                R.drawable.bg_icon_tile_gold, R.color.accent_gold_dark),
            MenuBeranda(R.drawable.ic_add, "Input Panen", "Catat hasil panen",
                R.drawable.bg_icon_tile, R.color.primary_500),
            MenuBeranda(R.drawable.ic_trending_up, "Harga Sawit", "Cek harga TBS",
                R.drawable.bg_icon_tile_gold, R.color.accent_gold_dark),
            MenuBeranda(R.drawable.ic_nav_riwayat, "Riwayat", "Kalender & transaksi",
                R.drawable.bg_icon_tile, R.color.primary_500)
        )

        binding.rvMenu.adapter = MenuBerandaAdapter(menuList) { menu ->
            when (menu.judul) {
                "Kebun Saya" -> startActivity(Intent(requireContext(), KebunActivity::class.java))
                "Input Panen" -> (requireActivity() as BaseActivity).bukaMenu(R.id.nav_panen)
                "Harga Sawit" -> startActivity(Intent(requireContext(), HargaSawitWebActivity::class.java))
                "Riwayat" -> (requireActivity() as BaseActivity).bukaMenu(R.id.nav_riwayat)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // Progres 7: transaksi terakhir diambil dari tabel panen (Supabase)
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val daftar = RiwayatFragment.muatTransaksi(requireContext())
                val userId = requireContext().getSharedPreferences("user_pref", MODE_PRIVATE).getLong("user_id", 0L)
                val jumlahKebun = SupabaseApiClient.apiService.getKebun("eq.$userId").size
                pasangMenu(jumlahKebun)

                // Kartu saldo: total semua panen akun ini, dibagi sesuai aturan bagi hasil
                // (akun baru = belum ada panen = Rp 0)
                val total = daftar.sumOf { it.nilai }
                val rupiah = java.text.NumberFormat.getInstance(java.util.Locale("id", "ID"))
                binding.tvTotalDana.text = "Rp ${rupiah.format(total)}"
                binding.tvDanaRumahTangga.text = "Rp ${rupiah.format((total * 0.75).toLong())}"
                binding.tvDanaKebun.text = "Rp ${rupiah.format((total * 0.25).toLong())}"   // pupuk 15% + racun 10%

                if (daftar.isNotEmpty()) {
                    val terakhir = daftar.first()   // urut tanggal terbaru di atas
                    binding.tvJumlahTransaksi.text = "${daftar.size} transaksi panen tercatat"
                    binding.tvJudulTerakhir.text = terakhir.judul
                    binding.tvNominalTerakhir.text = terakhir.nominal
                    binding.tvTanggalTerakhir.text = terakhir.tanggalTeks.ifEmpty { "Hari ini" }
                    binding.tvIsiRiwayat.visibility = View.GONE
                    binding.layoutTerakhir.visibility = View.VISIBLE
                } else {
                    binding.tvJumlahTransaksi.text = "Belum ada transaksi panen"
                    // Petunjuk langkah berikutnya sesuai kondisi akun
                    binding.tvIsiRiwayat.text = if (jumlahKebun == 0)
                        "Belum ada kebun.\nTambahkan kebun dulu lewat menu Kebun Saya,\nlalu catat panen dengan tombol +."
                    else
                        "Belum ada transaksi.\nTekan tombol + untuk mencatat panen."
                    binding.tvIsiRiwayat.visibility = View.VISIBLE
                    binding.layoutTerakhir.visibility = View.GONE
                }
            } catch (e: CancellationException) {
                throw e   // pindah menu -> request dibatalkan, jangan sentuh tampilan
            } catch (e: Exception) {
                Toast.makeText(requireContext(), "Gagal memuat transaksi terakhir", Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
