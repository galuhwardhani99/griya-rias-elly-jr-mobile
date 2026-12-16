package wardhani.galuh.project_griyarias.client

import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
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

        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        setSupportActionBar(binding.toolbarScanQr)
        binding.toolbarScanQr.setNavigationOnClickListener { finish() }

        binding.btnMulaiScanKamera.setOnClickListener {
            mulaiScanKamera()
        }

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
            val kategori = json.optString("kategori_paket", "-")
            val paket = json.optString("paket_layanan", "-")
            val sesi = json.optString("sesi_waktu", "-")
            val tanggal = json.optString("tanggal_acara", "-")
            val jam = json.optString("jam_mulai", "-")
            val lokasi = json.optString("lokasi", "-")
            val catatan = json.optString("catatan", "-")
            val statusQr = json.optString("status_reservasi", "Pending")

            binding.tvScanKode.text = "Kode Reservasi: $kode"
            binding.tvScanHeaderStatus.text = "QR Code Valid • Status: $statusQr"
            tampilkanDetailText(nama, hp, kategori, paket, sesi, tanggal, jam, lokasi, catatan)

            if (docId.isNotBlank()) {
                db.collection("reservasi").document(docId).get()
                    .addOnSuccessListener { doc ->
                        if (doc.exists()) {
                            val statusLive = doc.getString("status_reservasi") ?: statusQr
                            val kategoriLive = doc.getString("kategori_paket")
                                ?.takeIf { it.isNotBlank() } ?: kategori
                            val namaLive = doc.getString("nama_client")
                                ?.takeIf { it.isNotBlank() } ?: nama
                            val hpLive = doc.getString("nomor_hp")
                                ?.takeIf { it.isNotBlank() } ?: hp
                            val paketLive = doc.getString("paket_layanan")
                                ?.takeIf { it.isNotBlank() } ?: paket
                            val sesiLive = doc.getString("sesi_waktu")
                                ?.takeIf { it.isNotBlank() } ?: sesi
                            val tanggalLive = doc.getString("tanggal_acara")
                                ?.takeIf { it.isNotBlank() } ?: tanggal
                            val jamLive = doc.getString("jam_mulai")
                                ?.takeIf { it.isNotBlank() } ?: jam
                            val lokasiLive = doc.getString("lokasi")
                                ?.takeIf { it.isNotBlank() } ?: lokasi
                            val catatanLive = doc.getString("catatan")
                                ?.takeIf { it.isNotBlank() } ?: catatan

                            binding.tvScanHeaderStatus.text =
                                "Terverifikasi Database • Status: $statusLive"
                            tampilkanDetailText(
                                namaLive,
                                hpLive,
                                kategoriLive,
                                paketLive,
                                sesiLive,
                                tanggalLive,
                                jamLive,
                                lokasiLive,
                                catatanLive
                            )
                        }
                    }
            }
        } catch (e: Exception) {
            binding.tvScanKode.text = "Hasil Scan QR"
            binding.tvScanHeaderStatus.text = "QR Code Terbaca"
            binding.tvScanDetailLengkap.text = rawContent
        }
    }

    private fun tampilkanDetailText(
        nama: String,
        hp: String,
        kategori: String,
        paket: String,
        sesi: String,
        tanggal: String,
        jam: String,
        lokasi: String,
        catatan: String
    ) {
        binding.tvScanDetailLengkap.text = buildString {
            appendLine("Nama Pemesan : $nama")
            appendLine("Nomor HP     : $hp")
            appendLine("Kategori     : $kategori")
            appendLine("Paket        : $paket")
            appendLine("Sesi Waktu   : $sesi")
            appendLine("Tanggal      : $tanggal")
            appendLine("Jam Mulai    : $jam WIB")
            appendLine("Lokasi       : $lokasi")
            appendLine("Catatan      : $catatan")
        }
    }
}