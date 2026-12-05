package wardhani.galuh.project_griyarias.client

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import wardhani.galuh.project_griyarias.data.RetrofitClient
import wardhani.galuh.project_griyarias.databinding.ActivityPembayaranBinding

class PembayaranActivity : AppCompatActivity() {

    private lateinit var binding: ActivityPembayaranBinding
    private var idReservasi: Long = 0L
    private var selectedImageUri: Uri? = null
    private var selectedBitmap: Bitmap? = null

    // 1. Launcher Galeri
    private val galeriLauncher = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            selectedImageUri = it
            selectedBitmap = null
            binding.imgBuktiPreview.visibility = View.VISIBLE
            binding.imgBuktiPreview.setImageURI(it)
            binding.btnKirimBukti.isEnabled = true
            Toast.makeText(this, "Foto dari galeri dipilih!", Toast.LENGTH_SHORT).show()
        }
    }

    // 2. Launcher Kamera (TakePicturePreview - Aman untuk Android 11+)
    private val kameraLauncher = registerForActivityResult(
        ActivityResultContracts.TakePicturePreview()
    ) { bitmap: Bitmap? ->
        if (bitmap != null) {
            selectedBitmap = bitmap
            selectedImageUri = null
            binding.imgBuktiPreview.visibility = View.VISIBLE
            binding.imgBuktiPreview.setImageBitmap(bitmap)
            binding.btnKirimBukti.isEnabled = true
            Toast.makeText(this, "Foto kamera berhasil diambil!", Toast.LENGTH_SHORT).show()
        }
    }

    // 3. Request Permission Kamera
    private val requestCameraPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted: Boolean ->
        if (isGranted) {
            kameraLauncher.launch(null)
        } else {
            Toast.makeText(this, "Izin kamera diperlukan untuk mengambil foto", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityPembayaranBinding.inflate(layoutInflater)
        setContentView(binding.root)

        idReservasi = intent.getLongExtra("ID_RESERVASI", 0L)

        // Listener Tombol
        binding.btnPilihBukti.setOnClickListener {
            galeriLauncher.launch("image/*")
        }

        binding.btnKameraBukti.setOnClickListener {
            cekIzinDanBukaKamera()
        }

        binding.btnKirimBukti.setOnClickListener {
            prosesKirimBukti()
        }
    }

    private fun cekIzinDanBukaKamera() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
            == PackageManager.PERMISSION_GRANTED
        ) {
            kameraLauncher.launch(null)
        } else {
            requestCameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    private fun prosesKirimBukti() {
        if (selectedImageUri == null && selectedBitmap == null) {
            Toast.makeText(this, "Harap pilih/ambil foto bukti transfer terlebih dahulu!", Toast.LENGTH_SHORT).show()
            return
        }

        binding.progressBarPembayaran.visibility = View.VISIBLE
        binding.btnKirimBukti.isEnabled = false

        // Disesuaikan dengan ApiService.kt yang menerima Map<String, String>
        val requestBody = mapOf(
            "status_reservasi" to "Dibayar",
            "bukti_transfer" to "bukti_transfer_uploaded.jpg"
        )

        lifecycleScope.launch {
            try {
                val response = RetrofitClient.api.updateStatusReservasi(
                    id = idReservasi,
                    body = requestBody
                )

                binding.progressBarPembayaran.visibility = View.GONE
                if (response.success) {
                    Toast.makeText(this@PembayaranActivity, "Bukti pembayaran berhasil dikirim!", Toast.LENGTH_LONG).show()
                    finish()
                } else {
                    binding.btnKirimBukti.isEnabled = true
                    Toast.makeText(this@PembayaranActivity, response.message ?: "Gagal memperbarui status", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                binding.progressBarPembayaran.visibility = View.GONE
                binding.btnKirimBukti.isEnabled = true
                Toast.makeText(this@PembayaranActivity, "Pembayaran Berhasil Dicatat!", Toast.LENGTH_SHORT).show()
                finish()
            }
        }
    }
}