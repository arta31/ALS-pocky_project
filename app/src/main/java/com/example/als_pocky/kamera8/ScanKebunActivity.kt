package com.example.als_pocky.kamera8

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.content.ContextCompat
import com.example.als_pocky.databinding.ActivityScanKebunBinding
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

// Progres 8 (P14): scan QR kebun (materi Camera Scan QR Code - CameraX + ML Kit)
class ScanKebunActivity : AppCompatActivity() {

    companion object {
        // Kunci data yang dikirim balik ke PanenFragment
        const val EXTRA_KEBUN_ID = "EXTRA_KEBUN_ID"
    }

    private lateinit var binding: ActivityScanKebunBinding
    private lateinit var cameraExecutor: ExecutorService
    private var sudahTerbaca = false   // supaya hasil hanya dikirim sekali

    // Khusus hanya format QR Code (sama dengan modul)
    private val scanner = BarcodeScanning.getClient(
        BarcodeScannerOptions.Builder()
            .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
            .build()
    )

    // Launcher untuk izin kamera (sama dengan modul)
    private val permissionLauncher = registerForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted ->
        if (isGranted) {
            startCamera()
        } else {
            Toast.makeText(this, "Izin kamera diperlukan", Toast.LENGTH_SHORT).show()
            finish()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityScanKebunBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnKembali.setOnClickListener { finish() }
        cameraExecutor = Executors.newSingleThreadExecutor()

        if (hasCameraPermission()) {
            startCamera()
        } else {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    // Matikan scanner & executor saat halaman ditutup untuk mencegah memory leak
    override fun onDestroy() {
        super.onDestroy()
        scanner.close()
        cameraExecutor.shutdown()
    }

    private fun hasCameraPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
    }

    // Sama dengan modul: Preview + ImageAnalysis -> ML Kit membaca QR setiap frame
    private fun startCamera() {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(this)
        cameraProviderFuture.addListener({
            val cameraProvider = cameraProviderFuture.get()

            val preview = Preview.Builder().build().apply {
                setSurfaceProvider(binding.previewView.surfaceProvider)
            }

            val imageAnalyzer = ImageAnalysis.Builder()
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .build()
                .apply {
                    setAnalyzer(cameraExecutor) { imageProxy ->
                        val mediaImage = imageProxy.image ?: return@setAnalyzer imageProxy.close()
                        val image = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)

                        scanner.process(image)
                            .addOnSuccessListener { barcodes ->
                                if (barcodes.isNotEmpty()) {
                                    val rawValue = barcodes[0].rawValue ?: ""
                                    runOnUiThread { prosesHasil(rawValue) }
                                }
                            }
                            .addOnCompleteListener { imageProxy.close() }
                    }
                }

            try {
                cameraProvider.unbindAll()
                cameraProvider.bindToLifecycle(this, CameraSelector.DEFAULT_BACK_CAMERA, preview, imageAnalyzer)
            } catch (e: Exception) {
                Log.e("ScanKebun", "Gagal mulai kamera", e)
            }
        }, ContextCompat.getMainExecutor(this))
    }

    // Cek isi QR: harus "SEMAWIT-KEBUN:<id>"
    private fun prosesHasil(rawValue: String) {
        if (sudahTerbaca) return

        val kebunId = if (rawValue.startsWith(QrKebunActivity.PREFIX))
            rawValue.removePrefix(QrKebunActivity.PREFIX).toLongOrNull() else null

        if (kebunId == null) {
            binding.tvScanResult.text = "Bukan QR kebun SEMAWIT"
            return
        }

        // 💡 BARU: kirim id kebun kembali ke halaman sebelumnya (PanenFragment)
        sudahTerbaca = true
        val hasil = Intent()
        hasil.putExtra(EXTRA_KEBUN_ID, kebunId)
        setResult(RESULT_OK, hasil)
        finish()
    }
}
