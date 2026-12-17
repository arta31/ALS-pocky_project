package com.example.als_pocky.kamera8

import android.content.ContentValues
import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.als_pocky.R
import com.example.als_pocky.databinding.ActivityQrKebunBinding
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter

// Progres 8 (P14): membuat QR Code untuk 1 kebun (materi Generate QR Code - ZXing)
class QrKebunActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_ID = "EXTRA_ID"
        const val EXTRA_NAMA = "EXTRA_NAMA"
        const val EXTRA_LOKASI = "EXTRA_LOKASI"
        // Awalan isi QR, dipakai juga oleh ScanKebunActivity untuk mengenali QR milik SEMAWIT
        const val PREFIX = "SEMAWIT-KEBUN:"
    }

    private lateinit var binding: ActivityQrKebunBinding
    private var qrBitmap: Bitmap? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityQrKebunBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbar)
        supportActionBar?.apply {
            title = ""
            setDisplayHomeAsUpEnabled(true)
            setHomeAsUpIndicator(R.drawable.ic_back_box)
        }
        binding.toolbar.setNavigationOnClickListener { finish() }

        val kebunId = intent.getLongExtra(EXTRA_ID, 0L)
        val isiQr = PREFIX + kebunId          // contoh: SEMAWIT-KEBUN:4

        binding.tvNamaKebun.text = intent.getStringExtra(EXTRA_NAMA)
        binding.tvLokasi.text = intent.getStringExtra(EXTRA_LOKASI)
        binding.tvKode.text = isiQr

        // Buat QR lalu tampilkan di ImageView
        qrBitmap = createQR(isiQr)
        binding.ivQrKebun.setImageBitmap(qrBitmap)

        binding.btnSimpanQr.setOnClickListener { simpanKeGaleri(kebunId) }
    }

    // Sama dengan modul: teks -> matriks QR (ZXing) -> Bitmap hitam putih 500 x 500
    private fun createQR(text: String): Bitmap {
        val writer = QRCodeWriter()
        val matrix = writer.encode(
            text,
            BarcodeFormat.QR_CODE,
            500,
            500,
            mapOf(EncodeHintType.CHARACTER_SET to "UTF-8")
        )
        return Bitmap.createBitmap(500, 500, Bitmap.Config.RGB_565).apply {
            for (x in 0 until 500) {
                for (y in 0 until 500) {
                    setPixel(x, y, if (matrix.get(x, y)) Color.BLACK else Color.WHITE)
                }
            }
        }
    }

    // Simpan QR ke Galeri (Pictures/SEMAWIT) supaya bisa dicetak
    private fun simpanKeGaleri(kebunId: Long) {
        val bitmap = qrBitmap ?: return
        try {
            val uri = createGalleryPhotoUri("QR_KEBUN-$kebunId")
            // 💡 BARU: openOutputStream -> tulis isi gambar ke alamat MediaStore
            contentResolver.openOutputStream(uri)?.use { stream ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
            }
            Toast.makeText(this, "QR tersimpan di Galeri › SEMAWIT", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            Toast.makeText(this, "Gagal menyimpan QR", Toast.LENGTH_SHORT).show()
        }
    }

    // Pola sama dengan createGalleryPhotoUri() di modul, hanya folder & nama file disesuaikan
    private fun createGalleryPhotoUri(namaFile: String): Uri {
        val folderName = "SEMAWIT"
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, "${namaFile}_${System.currentTimeMillis()}.png")
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/${folderName}")
        }
        return contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
            ?: throw RuntimeException("Gagal membuat URI MediaStore")
    }
}
