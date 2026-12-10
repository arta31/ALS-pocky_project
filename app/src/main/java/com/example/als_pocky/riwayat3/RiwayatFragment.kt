package com.example.als_pocky.riwayat3

import android.content.Context
import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.PopupMenu
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.example.als_pocky.R
import com.example.als_pocky.data7.api.SupabaseApiClient
import com.example.als_pocky.data7.model.PanenModel
import com.example.als_pocky.databinding.DialogEditPanenBinding
import com.example.als_pocky.databinding.FragmentRiwayatBinding
import com.example.als_pocky.databinding.ItemCalendarDayBinding
import com.example.als_pocky.databinding.ItemRiwayatBinding
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.kizitonwose.calendar.core.CalendarDay
import com.kizitonwose.calendar.core.DayPosition
import com.kizitonwose.calendar.core.daysOfWeek
import com.kizitonwose.calendar.core.nextMonth
import com.kizitonwose.calendar.core.previousMonth
import com.kizitonwose.calendar.view.MonthDayBinder
import com.kizitonwose.calendar.view.ViewContainer
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.time.LocalDate
import java.time.Duration
import java.time.LocalDateTime
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

class RiwayatFragment : Fragment() {

    companion object {
        private val localeId = Locale("id", "ID")

        // Progres 7: data panen diambil dari tabel semawit.panen (Supabase),
        // tidak lagi dari SharedPreferences "riwayat_pref".
        // Dipakai bersama oleh Riwayat, Beranda, dan Dana.
        suspend fun muatTransaksi(context: Context): List<Transaksi> {
            val userId = context.getSharedPreferences("user_pref", Context.MODE_PRIVATE)
                .getLong("user_id", 0L)
            val api = SupabaseApiClient.apiService

            // READ panen milik user (GET /panen?user_id=eq.x&order=tanggal.desc)
            val daftarPanen = api.getPanen("eq.$userId")
            // Nama kebun diambil dari tabel kebun untuk ditampilkan di riwayat (relasi kebun_id)
            val namaKebun = api.getKebun("eq.$userId").associate { it.id to it.nama_kebun }

            return daftarPanen.map { keTransaksi(it, namaKebun[it.kebun_id]) }
        }

        // Ubah 1 baris tabel panen menjadi data siap tampil
        private fun keTransaksi(p: PanenModel, namaKebun: String?): Transaksi {
            val angka = NumberFormat.getInstance(localeId)
            // "2026-12-10T22:30:15" -> ambil 19 karakter pertama lalu parse
            val waktu = p.tanggal?.let {
                try { LocalDateTime.parse(it.take(19)) } catch (e: Exception) { null }
            }
            val tanggalTeks = waktu?.format(DateTimeFormatter.ofPattern("dd MMM yyyy, HH.mm", localeId)) ?: ""
            return Transaksi(
                judul = "Panen ${angka.format(p.berat_kg)} Kg",
                nominal = "Rp ${angka.format(p.total.toLong())}",
                tanggalTeks = tanggalTeks,
                tanggal = waktu?.toLocalDate(),
                nilai = p.total.toLong(),
                namaKebun = namaKebun,
                panen = p
            )
        }
    }

    // 1 transaksi siap tampil (dipakai Riwayat, Beranda, Dana)
    data class Transaksi(
        val judul: String,
        val nominal: String,
        val tanggalTeks: String,
        val tanggal: LocalDate?,
        val nilai: Long,
        val namaKebun: String?,
        val panen: PanenModel      // data asli dari tabel, dipakai untuk edit/hapus
    )


    private var _binding: FragmentRiwayatBinding? = null
    private val binding get() = _binding!!

    private var daftarTransaksi = listOf<Transaksi>()
    private var tanggalPanen = setOf<LocalDate>()   // tanggal yang diberi titik kuning
    private var tanggalDipilih: LocalDate? = null    // null = tampilkan semua

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        _binding = FragmentRiwayatBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        (requireActivity() as AppCompatActivity).setSupportActionBar(binding.toolbar)
        (requireActivity() as AppCompatActivity).supportActionBar?.apply {
            title = "Riwayat transaksi"
            setDisplayShowTitleEnabled(true)
        }

        siapkanKalender()
        binding.tvTampilkanSemua.setOnClickListener { pilihTanggal(null) }

        muatData()
    }

    // READ dari Supabase, lalu isi kalender & daftar
    private fun muatData() {
        binding.tvFilter.text = "Memuat data..."
        // 💡 BARU: viewLifecycleOwner.lifecycleScope -> request otomatis dibatalkan
        // kalau user pindah menu sebelum data selesai dimuat (binding sudah null)
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                daftarTransaksi = muatTransaksi(requireContext())
                tanggalPanen = daftarTransaksi.mapNotNull { it.tanggal }.toSet()
                binding.calendarView.notifyCalendarChanged()   // gambar ulang titik kuning
                tampilkanDaftar()
            } catch (e: CancellationException) {
                throw e   // pindah menu -> request dibatalkan, jangan sentuh tampilan
            } catch (e: Exception) {
                binding.tvFilter.text = "Gagal memuat data"
                Toast.makeText(requireContext(), "Tidak dapat terhubung ke server", Toast.LENGTH_SHORT).show()
            }
        }
    }

    // ================= KALENDER PANEN =================

    // 💡 BARU: ViewContainer = "pemegang view" untuk 1 sel tanggal.
    // View sel sudah di-inflate oleh library, jadi kita cukup bind(view), bukan inflate().
    inner class DayViewContainer(view: View) : ViewContainer(view) {
        val sel = ItemCalendarDayBinding.bind(view)
        lateinit var hari: CalendarDay

        init {
            view.setOnClickListener {
                // Hanya tanggal milik bulan yang sedang tampil yang bisa dipilih
                if (hari.position == DayPosition.MonthDate) {
                    pilihTanggal(if (tanggalDipilih == hari.date) null else hari.date)
                }
            }
        }
    }

    private fun siapkanKalender() {
        // Nama hari (Sen, Sel, Rab, ...) mengikuti urutan hari pertama dari Locale
        val urutanHari = daysOfWeek()
        binding.layoutNamaHari.removeAllViews()
        for (hari in urutanHari) {
            val tv = TextView(requireContext())
            tv.layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            tv.gravity = Gravity.CENTER
            tv.text = hari.getDisplayName(TextStyle.SHORT, localeId)
            tv.textSize = 12f
            tv.setTextColor(ContextCompat.getColor(requireContext(), R.color.neutral_500))
            binding.layoutNamaHari.addView(tv)
        }

        // 💡 BARU: object : MonthDayBinder<...> { } = anonymous object yang mengisi
        // 2 fungsi wajib: create() (buat container) & bind() (isi data ke sel)
        binding.calendarView.dayBinder = object : MonthDayBinder<DayViewContainer> {
            override fun create(view: View) = DayViewContainer(view)

            override fun bind(container: DayViewContainer, data: CalendarDay) {
                container.hari = data
                val tv = container.sel.tvTanggal
                tv.text = data.date.dayOfMonth.toString()

                if (data.position == DayPosition.MonthDate) {
                    tv.alpha = 1f
                    container.sel.dotPanen.visibility =
                        if (data.date in tanggalPanen) View.VISIBLE else View.INVISIBLE
                    when (data.date) {
                        tanggalDipilih -> {
                            tv.setBackgroundResource(R.drawable.bg_day_selected)
                            tv.setTextColor(ContextCompat.getColor(requireContext(), R.color.neutral_0))
                        }
                        LocalDate.now() -> {
                            tv.setBackgroundResource(R.drawable.bg_day_today)
                            tv.setTextColor(ContextCompat.getColor(requireContext(), R.color.primary_500))
                        }
                        else -> {
                            tv.background = null
                            tv.setTextColor(ContextCompat.getColor(requireContext(), R.color.neutral_900))
                        }
                    }
                } else {
                    // Tanggal milik bulan sebelum/sesudah: dibuat pudar
                    tv.alpha = 0.3f
                    tv.background = null
                    tv.setTextColor(ContextCompat.getColor(requireContext(), R.color.neutral_500))
                    container.sel.dotPanen.visibility = View.INVISIBLE
                }
            }
        }

        // 💡 BARU: java.time (YearMonth) untuk menentukan rentang bulan kalender
        val bulanIni = YearMonth.now()
        binding.calendarView.setup(bulanIni.minusMonths(12), bulanIni.plusMonths(12), urutanHari.first())
        binding.calendarView.scrollToMonth(bulanIni)

        // Judul bulan ikut berubah saat kalender digeser
        val formatBulan = DateTimeFormatter.ofPattern("MMMM yyyy", localeId)
        binding.tvBulan.text = bulanIni.format(formatBulan)
        binding.calendarView.monthScrollListener = { bulan ->
            binding.tvBulan.text = bulan.yearMonth.format(formatBulan)
        }

        binding.btnBulanSebelum.setOnClickListener {
            binding.calendarView.findFirstVisibleMonth()?.let {
                binding.calendarView.smoothScrollToMonth(it.yearMonth.previousMonth)
            }
        }
        binding.btnBulanBerikut.setOnClickListener {
            binding.calendarView.findFirstVisibleMonth()?.let {
                binding.calendarView.smoothScrollToMonth(it.yearMonth.nextMonth)
            }
        }
    }

    // Pilih / batal pilih tanggal, lalu gambar ulang sel yang berubah saja
    private fun pilihTanggal(tanggal: LocalDate?) {
        val lama = tanggalDipilih
        tanggalDipilih = tanggal
        lama?.let { binding.calendarView.notifyDateChanged(it) }
        tanggal?.let { binding.calendarView.notifyDateChanged(it) }
        tampilkanDaftar()
    }

    // ================= DAFTAR TRANSAKSI =================

    private fun tampilkanDaftar() {
        val tampil = if (tanggalDipilih == null) daftarTransaksi
                     else daftarTransaksi.filter { it.tanggal == tanggalDipilih }

        binding.tvFilter.text = tanggalDipilih?.let {
            "Panen " + it.format(DateTimeFormatter.ofPattern("d MMMM yyyy", localeId))
        } ?: "Semua transaksi"
        binding.tvTampilkanSemua.visibility = if (tanggalDipilih == null) View.GONE else View.VISIBLE

        binding.containerRiwayat.removeAllViews()
        if (tampil.isEmpty()) {
            binding.cardKosong.visibility = View.VISIBLE
            binding.cardDaftar.visibility = View.GONE
            if (tanggalDipilih == null) {
                binding.tvKosongJudul.text = "Belum ada transaksi"
                binding.tvKosongIsi.text = "Tekan tombol + di bawah untuk\nmencatat panen pertama."
            } else {
                binding.tvKosongJudul.text = "Tidak ada panen"
                binding.tvKosongIsi.text = "Tidak ada transaksi di tanggal ini."
            }
            return
        }

        binding.cardKosong.visibility = View.GONE
        binding.cardDaftar.visibility = View.VISIBLE
        tampil.forEachIndexed { index, t ->
            val item = ItemRiwayatBinding.inflate(layoutInflater, binding.containerRiwayat, false)
            item.tvJudul.text = t.judul
            item.tvNominal.text = "+" + t.nominal
            // Tanggal + nama kebun (kalau panen dipilih dari kebun tertentu)
            item.tvTanggal.text = listOfNotNull(
                t.tanggalTeks.ifEmpty { null },
                t.namaKebun,
                if (t.panen.updated_at != null) "diedit" else null   // jejak perubahan
            ).joinToString(" · ").ifEmpty { "-" }
            item.divider.visibility = if (index == tampil.lastIndex) View.GONE else View.VISIBLE
            // Titik tiga -> menu Edit/Hapus. Kalau sudah > 24 jam, ikon jadi gembok
            if (masihBisaDiubah(t.panen)) {
                item.btnAksi.setImageResource(R.drawable.ic_more_vert)
                item.btnAksi.setOnClickListener { v -> tampilkanMenuAksi(v, t) }
            } else {
                item.btnAksi.setImageResource(R.drawable.ic_lock)
                item.btnAksi.setOnClickListener { infoTerkunci(t) }
            }
            binding.containerRiwayat.addView(item.root)
        }
    }

    // ================= UPDATE & DELETE PANEN =================

    // Batas koreksi: panen hanya boleh diedit/dihapus maksimal 24 jam setelah dicatat.
    // Lewat dari itu terkunci, supaya angka bagi hasil (dan PDF yang sudah dibagikan) tidak berubah diam-diam.
    private fun masihBisaDiubah(p: PanenModel): Boolean {
        val waktuCatat = p.tanggal?.let {
            try { LocalDateTime.parse(it.take(19)) } catch (e: Exception) { null }
        } ?: return false
        return Duration.between(waktuCatat, LocalDateTime.now()).toHours() < 24
    }

    // id user yang sedang login (dari sesi user_pref), bukan dari data panen
    private fun userLogin(): Long =
        requireContext().getSharedPreferences("user_pref", Context.MODE_PRIVATE).getLong("user_id", 0L)

    // PopupMenu (seperti menu notifikasi di Beranda) berisi Edit & Hapus
    private fun tampilkanMenuAksi(anchor: View, t: Transaksi) {
        val popup = PopupMenu(requireContext(), anchor)
        popup.menu.add(0, 1, 0, "Edit panen")
        popup.menu.add(0, 2, 1, "Hapus panen")
        popup.setOnMenuItemClickListener { menu ->
            when (menu.itemId) {
                1 -> editPanen(t.panen)
                2 -> konfirmasiHapus(t)
            }
            true
        }
        popup.show()
    }

    private fun infoTerkunci(t: Transaksi) {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Transaksi Terkunci")
            .setMessage("${t.judul} (${t.nominal}) dicatat lebih dari 24 jam lalu, sehingga tidak bisa diedit atau dihapus.")
            .setPositiveButton("OK", null)
            .show()
    }

    // UPDATE: dialog berisi form berat & harga, lalu PATCH /panen?id=eq.x
    private fun editPanen(p: PanenModel) {
        val form = DialogEditPanenBinding.inflate(layoutInflater)
        form.etBerat.setText(p.berat_kg.toString())
        form.etHarga.setText(p.harga_per_kg.toString())

        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Edit Panen")
            .setView(form.root)
            .setNegativeButton("Batal", null)
            .setPositiveButton("Simpan") { _, _ ->
                val berat = form.etBerat.text.toString().toDoubleOrNull()
                val harga = form.etHarga.text.toString().toDoubleOrNull()
                if (berat == null || harga == null || berat <= 0 || harga <= 0) {
                    Toast.makeText(requireContext(), "Isi berat dan harga dengan benar!", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                // copy() = salin data lama, ganti berat, harga, total & waktu edit saja
                val waktuEdit = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss"))
                val baru = p.copy(berat_kg = berat, harga_per_kg = harga, total = berat * harga, updated_at = waktuEdit)
                viewLifecycleOwner.lifecycleScope.launch {
                    try {
                        val response = SupabaseApiClient.apiService.updatePanen("eq.${p.id}", "eq.${userLogin()}", baru)
                        val pesan = if (response.isSuccessful) "Panen diperbarui" else "Gagal update (kode ${response.code()})"
                        Toast.makeText(requireContext(), pesan, Toast.LENGTH_SHORT).show()
                        muatData()
                    } catch (e: CancellationException) {
                        throw e   // pindah menu -> request dibatalkan, jangan sentuh tampilan
                    } catch (e: Exception) {
                        Toast.makeText(requireContext(), "Tidak dapat terhubung ke server", Toast.LENGTH_SHORT).show()
                    }
                }
            }
            .show()
    }

    // DELETE: konfirmasi lalu DELETE /panen?id=eq.x
    private fun konfirmasiHapus(t: Transaksi) {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Hapus Panen")
            .setMessage("Hapus \"${t.judul}\" (${t.nominal})?")
            .setNegativeButton("Batal", null)
            .setPositiveButton("Hapus") { _, _ ->
                viewLifecycleOwner.lifecycleScope.launch {
                    try {
                        val response = SupabaseApiClient.apiService.hapusPanen("eq.${t.panen.id}", "eq.${userLogin()}")
                        val pesan = if (response.isSuccessful) "Panen dihapus" else "Gagal hapus (kode ${response.code()})"
                        Toast.makeText(requireContext(), pesan, Toast.LENGTH_SHORT).show()
                        muatData()
                    } catch (e: CancellationException) {
                        throw e   // pindah menu -> request dibatalkan, jangan sentuh tampilan
                    } catch (e: Exception) {
                        Toast.makeText(requireContext(), "Tidak dapat terhubung ke server", Toast.LENGTH_SHORT).show()
                    }
                }
            }
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
