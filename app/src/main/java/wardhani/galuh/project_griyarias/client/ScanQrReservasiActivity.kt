package wardhani.galuh.project_griyarias.client

import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.firestore.FirebaseFirestore
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions
import org.json.JSONObject
import wardhani.galuh.project_griyarias.databinding.ActivityScanQrReservasiBinding

class ScanQrReservasiActivity : AppCompatActivity() {

    private lateinit var binding: ActivityScanQrReservasiBinding
    private val db = FirebaseFirestore.getInstance()

    private val barcodeLauncher = registerForActivityResult(ScanContract()) { result ->
        if (result.contents == null) {
            Toast.makeText(this, "Scan dibatalkan", Toast.LENGTH_SHORT).show()
        } else {
            prosesHasilScan(result.contents)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityScanQrReservasiBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbarScanQr)
        binding.toolbarScanQr.setNavigationOnClickListener { finish() }

        binding.btnMulaiScanKamera.setOnClickListener {
            mulaiScanKamera()
        }

        // Langsung buka kamera saat halaman dibuka
        mulaiScanKamera()
    }

    private fun mulaiScanKamera() {
        val options = ScanOptions().apply {
            setDesiredBarcodeFormats(ScanOptions.QR_CODE)
            setPrompt("Arahkan kamera ke QR Code Reservasi")
            setCameraId(0)
            setBeepEnabled(true)
            setBarcodeImageEnabled(false)
            setOrientationLocked(true)
        }
        barcodeLauncher.launch(options)
    }

    private fun prosesHasilScan(rawContent: String) {
        binding.cardHasilScan.visibility = View.VISIBLE

        try {
            val json = JSONObject(rawContent)
            val docId = json.optString("doc_id", "")
            val kode = json.optString("kode_reservasi", "-")
            val nama = json.optString("nama_client", "-")
            val hp = json.optString("nomor_hp", "-")
            val paket = json.optString("paket_layanan", "-")
            val sesi = json.optString("sesi_waktu", "-")
            val tanggal = json.optString("tanggal_acara", "-")
            val jam = json.optString("jam_mulai", "-")
            val lokasi = json.optString("lokasi", "-")
            val catatan = json.optString("catatan", "-")
            val statusQr = json.optString("status_reservasi", "Pending")

            binding.tvScanKode.text = "Kode Reservasi: $kode"
            binding.tvScanHeaderStatus.text = "QR Code Valid • Status: $statusQr"
            binding.tvScanDetailLengkap.text = buildString {
                appendLine("Nama Pemesan : $nama")
                appendLine("Nomor HP     : $hp")
                appendLine("Paket        : $paket")
                appendLine("Sesi Waktu   : $sesi")
                appendLine("Tanggal      : $tanggal")
                appendLine("Jam Mulai    : $jam WIB")
                appendLine("Lokasi       : $lokasi")
                appendLine("Catatan      : $catatan")
            }

            // Sinkronisasi status terbaru dari Firestore jika doc_id tersedia
            if (docId.isNotBlank()) {
                db.collection("reservasi").document(docId).get()
                    .addOnSuccessListener { doc ->
                        if (doc.exists()) {
                            val statusLive = doc.getString("status_reservasi") ?: statusQr
                            binding.tvScanHeaderStatus.text =
                                "Terverifikasi Database • Status: $statusLive"
                        }
                    }
            }
        } catch (e: Exception) {
            // Jika QR Code berisi teks biasa (bukan format JSON reservasi)
            binding.tvScanKode.text = "Hasil Scan QR"
            binding.tvScanHeaderStatus.text = "QR Code Terbaca"
            binding.tvScanDetailLengkap.text = rawContent
        }
    }
}