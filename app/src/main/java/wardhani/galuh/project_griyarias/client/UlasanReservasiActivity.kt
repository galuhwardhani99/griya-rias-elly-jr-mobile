package wardhani.galuh.project_griyarias.client

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.FileProvider
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import com.bumptech.glide.Glide
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.permissionx.guolindev.PermissionX
import io.github.jan.supabase.storage.storage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import wardhani.galuh.project_griyarias.data.SupabaseClient
import wardhani.galuh.project_griyarias.databinding.ActivityUlasanReservasiBinding
import java.io.File

class UlasanReservasiActivity : AppCompatActivity() {

    private lateinit var b: ActivityUlasanReservasiBinding
    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()

    private var docId: String = ""
    private var paketLayanan: String = ""
    private var tanggalAcara: String = ""
    private var namaClient: String = ""

    private var selectedPhotoUri: Uri? = null
    private var tempStandardCameraUri: Uri? = null
    private var existingPhotoUrl: String = ""
    private var cameraModeUsed: String = "-"

    // Launcher Kamera Biasa (Native Camera Intent)
    private val kameraBiasaLauncher = registerForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success ->
        if (success && tempStandardCameraUri != null) {
            selectedPhotoUri = tempStandardCameraUri
            cameraModeUsed = "Kamera Biasa"
            b.ivPreviewFotoUlasan.setImageURI(selectedPhotoUri)
            b.tvLabelModeFoto.text = "Sumber Foto: Kamera Biasa"
        }
    }

    // Launcher Kamera CameraX + OpenCV (Modul Pertemuan 13)
    private val kameraOpenCvLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK) {
            val uriString = result.data?.getStringExtra("EXTRA_PHOTO_URI")
            val modeLabel = result.data?.getStringExtra("EXTRA_CAMERA_MODE") ?: "Kamera OpenCV"
            if (!uriString.isNullOrEmpty()) {
                selectedPhotoUri = Uri.parse(uriString)
                cameraModeUsed = modeLabel
                b.ivPreviewFotoUlasan.setImageURI(selectedPhotoUri)
                b.tvLabelModeFoto.text = "Sumber Foto: $modeLabel"
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityUlasanReservasiBinding.inflate(layoutInflater)
        setContentView(b.root)

        ViewCompat.setOnApplyWindowInsetsListener(b.mainUlasan) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }

        setSupportActionBar(b.toolbarUlasan)
        b.toolbarUlasan.setNavigationOnClickListener { finish() }

        docId = intent.getStringExtra("EXTRA_DOC_ID") ?: ""
        paketLayanan = intent.getStringExtra("EXTRA_PAKET_LAYANAN") ?: "Layanan Rias"
        tanggalAcara = intent.getStringExtra("EXTRA_TANGGAL_ACARA") ?: "-"
        namaClient = intent.getStringExtra("EXTRA_NAMA_CLIENT") ?: "Client"
        existingPhotoUrl = intent.getStringExtra("EXTRA_FOTO_URL") ?: ""

        val existingRating = intent.getFloatExtra("EXTRA_RATING", 0f)
        val existingKomentar = intent.getStringExtra("EXTRA_KOMENTAR") ?: ""

        b.tvUlasanPaket.text = paketLayanan
        b.tvUlasanTanggal.text = "Tanggal Acara: $tanggalAcara • Pemesan: $namaClient"

        if (existingRating > 0f) {
            b.ratingBarUlasan.rating = existingRating
            updateLabelRating(existingRating)
        }
        if (existingKomentar.isNotBlank()) {
            b.etKomentarUlasan.setText(existingKomentar)
        }
        if (existingPhotoUrl.isNotBlank()) {
            Glide.with(this).load(existingPhotoUrl).into(b.ivPreviewFotoUlasan)
            b.tvLabelModeFoto.text = "Foto ulasan tersimpan sebelumnya"
        }

        b.ratingBarUlasan.setOnRatingBarChangeListener { _, rating, _ ->
            updateLabelRating(rating)
        }

        b.btnKameraBiasa.setOnClickListener { bukaKameraBiasa() }
        b.btnKameraOpenCv.setOnClickListener {
            kameraOpenCvLauncher.launch(Intent(this, CameraOpenCvActivity::class.java))
        }
        b.btnKirimUlasan.setOnClickListener { kirimUlasan() }
    }

    private fun updateLabelRating(rating: Float) {
        val keterangan = when {
            rating >= 5f -> "Sangat Puas"
            rating >= 4f -> "Puas"
            rating >= 3f -> "Cukup Baik"
            rating >= 2f -> "Kurang"
            else -> "Perlu Perbaikan"
        }
        b.tvRatingLabel.text = "$rating / 5.0 ($keterangan)"
    }

    private fun bukaKameraBiasa() {
        PermissionX.init(this).permissions(Manifest.permission.CAMERA).request { granted, _, _ ->
            if (granted) {
                val fileFoto = File(cacheDir, "ulasan_biasa_${System.currentTimeMillis()}.jpg")
                val uri = FileProvider.getUriForFile(
                    this,
                    "${packageName}.fileprovider",
                    fileFoto
                )
                tempStandardCameraUri = uri
                kameraBiasaLauncher.launch(uri)
            } else {
                Toast.makeText(this, "Izin kamera ditolak", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun kirimUlasan() {
        val rating = b.ratingBarUlasan.rating
        val komentar = b.etKomentarUlasan.text.toString().trim()

        if (rating <= 0f) {
            Toast.makeText(this, "Pilih rating bintang terlebih dahulu!", Toast.LENGTH_SHORT).show()
            return
        }
        if (komentar.isEmpty()) {
            b.etKomentarUlasan.error = "Komentar ulasan wajib diisi"
            return
        }

        b.pbUploadUlasan.visibility = View.VISIBLE
        b.btnKirimUlasan.isEnabled = false
        b.btnKirimUlasan.text = "Menyimpan Ulasan..."

        lifecycleScope.launch(Dispatchers.IO) {
            try {
                var finalFotoUrl = existingPhotoUrl

                // Unggah foto ke Supabase Storage jika klien mengambil foto baru
                selectedPhotoUri?.let { uri ->
                    val byteArray = contentResolver.openInputStream(uri)?.use { it.readBytes() }
                        ?: throw Exception("Gagal membaca file foto")
                    val fileName = "ulasan_${System.currentTimeMillis()}.jpg"
                    val bucket = SupabaseClient.client.storage.from("galeri")
                    bucket.upload(fileName, byteArray)
                    finalFotoUrl = bucket.publicUrl(fileName)
                }

                val ulasanData = hashMapOf(
                    "reservasi_id" to docId,
                    "user_id" to (auth.currentUser?.uid ?: ""),
                    "email_client" to (auth.currentUser?.email ?: ""),
                    "nama_client" to namaClient,
                    "paket_layanan" to paketLayanan,
                    "rating" to rating,
                    "komentar" to komentar,
                    "foto_url" to finalFotoUrl,
                    "metode_kamera" to cameraModeUsed,
                    "created_at" to System.currentTimeMillis()
                )

                // Simpan ke koleksi "ulasan" di Firestore
                db.collection("ulasan").add(ulasanData).await()

                // Tandai dokumen reservasi sudah diulas
                if (docId.isNotBlank()) {
                    db.collection("reservasi").document(docId).update(
                        mapOf(
                            "sudah_diulas" to true,
                            "rating_ulasan" to rating,
                            "komentar_ulasan" to komentar,
                            "foto_ulasan_url" to finalFotoUrl
                        )
                    ).await()
                }

                withContext(Dispatchers.Main) {
                    b.pbUploadUlasan.visibility = View.GONE
                    Toast.makeText(
                        this@UlasanReservasiActivity,
                        "Terima kasih! Ulasan dan foto berhasil dikirim.",
                        Toast.LENGTH_LONG
                    ).show()
                    finish()
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    b.pbUploadUlasan.visibility = View.GONE
                    b.btnKirimUlasan.isEnabled = true
                    b.btnKirimUlasan.text = "Kirim Ulasan"
                    Toast.makeText(
                        this@UlasanReservasiActivity,
                        "Gagal mengirim ulasan: ${e.message}",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    }
}