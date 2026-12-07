package wardhani.galuh.project_griyarias.admin

import android.graphics.Bitmap
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.firestore.FirebaseFirestore
import wardhani.galuh.project_griyarias.databinding.ActivityAdminGenerateQrBinding
import wardhani.galuh.project_griyarias.util.QrCodeHelper

class AdminGenerateQrActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAdminGenerateQrBinding
    private val db = FirebaseFirestore.getInstance()
    private var docId: String = ""
    private var currentQrBitmap: Bitmap? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAdminGenerateQrBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbarGenerateQr)
        binding.toolbarGenerateQr.setNavigationOnClickListener { finish() }

        docId = intent.getStringExtra("DOC_ID") ?: ""
        binding.etQrKodeReservasi.setText(intent.getStringExtra("KODE_RESERVASI") ?: "")
        binding.etQrNamaClient.setText(intent.getStringExtra("NAMA_CLIENT") ?: "")
        binding.etQrNomorHp.setText(intent.getStringExtra("NOMOR_HP") ?: "")
        binding.etQrPaketLayanan.setText(intent.getStringExtra("PAKET_LAYANAN") ?: "")
        binding.etQrSesiWaktu.setText(intent.getStringExtra("SESI_WAKTU") ?: "")
        binding.etQrTanggalAcara.setText(intent.getStringExtra("TANGGAL_ACARA") ?: "")
        binding.etQrJamMulai.setText(intent.getStringExtra("JAM_MULAI") ?: "")
        binding.etQrLokasi.setText(intent.getStringExtra("LOKASI") ?: "")
        binding.etQrCatatan.setText(intent.getStringExtra("CATATAN") ?: "")
        binding.etQrStatusReservasi.setText(intent.getStringExtra("STATUS_RESERVASI") ?: "Diterima")

        val existingPayload = intent.getStringExtra("QR_PAYLOAD") ?: ""
        if (existingPayload.isNotBlank()) {
            tampilkanPreviewQr(existingPayload)
        }

        binding.btnGenerateSimpanQr.setOnClickListener {
            generateDanSimpanKeFirestore()
        }

        binding.btnSimpanQrGaleriAdmin.setOnClickListener {
            val bmp = currentQrBitmap ?: return@setOnClickListener
            val kode = binding.etQrKodeReservasi.text.toString().trim().ifBlank { "RESERVASI" }
            val saved = QrCodeHelper.saveBitmapToGallery(this, bmp, "QR_$kode")
            Toast.makeText(
                this,
                if (saved) "QR Code terenkripsi tersimpan di Galeri (Pictures/GriyaRias)" else "Gagal menyimpan QR Code",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    private fun generateDanSimpanKeFirestore() {
        if (docId.isBlank()) {
            Toast.makeText(this, "ID Dokumen reservasi tidak valid", Toast.LENGTH_SHORT).show()
            return
        }

        val kode = binding.etQrKodeReservasi.text.toString().trim()
        val nama = binding.etQrNamaClient.text.toString().trim()
        val hp = binding.etQrNomorHp.text.toString().trim()
        val paket = binding.etQrPaketLayanan.text.toString().trim()
        val sesi = binding.etQrSesiWaktu.text.toString().trim()
        val tanggal = binding.etQrTanggalAcara.text.toString().trim()
        val jam = binding.etQrJamMulai.text.toString().trim()
        val lokasi = binding.etQrLokasi.text.toString().trim()
        val catatan = binding.etQrCatatan.text.toString().trim()
        val status = binding.etQrStatusReservasi.text.toString().trim().ifBlank { "Diterima" }

        if (kode.isBlank() || nama.isBlank() || tanggal.isBlank()) {
            Toast.makeText(this, "Kode, Nama Client, dan Tanggal wajib diisi!", Toast.LENGTH_SHORT).show()
            return
        }

        // Menghasilkan payload QR yang sudah dienkripsi dengan AES-CBC
        val qrPayload = QrCodeHelper.buildPayloadJson(
            documentId = docId,
            kodeReservasi = kode,
            namaClient = nama,
            nomorHp = hp,
            paketLayanan = paket,
            sesiWaktu = sesi,
            tanggalAcara = tanggal,
            jamMulai = jam,
            lokasi = lokasi,
            catatan = catatan,
            statusReservasi = status
        )

        binding.btnGenerateSimpanQr.isEnabled = false

        val updateData = mapOf(
            "kode_reservasi" to kode,
            "nama_client" to nama,
            "nomor_hp" to hp,
            "paket_layanan" to paket,
            "sesi_waktu" to sesi,
            "tanggal_acara" to tanggal,
            "jam_mulai" to jam,
            "lokasi" to lokasi,
            "catatan" to catatan,
            "status_reservasi" to status,
            "qr_generated" to true,
            "qr_payload" to qrPayload
        )

        db.collection("reservasi")
            .document(docId)
            .update(updateData)
            .addOnSuccessListener {
                binding.btnGenerateSimpanQr.isEnabled = true
                tampilkanPreviewQr(qrPayload)
                Toast.makeText(
                    this,
                    "QR Code terenkripsi AES-CBC berhasil dibuat & dikirim ke Riwayat Client!",
                    Toast.LENGTH_LONG
                ).show()
            }
            .addOnFailureListener { e ->
                binding.btnGenerateSimpanQr.isEnabled = true
                Toast.makeText(this, "Gagal menyimpan QR: ${e.message}", Toast.LENGTH_LONG).show()
            }
    }

    private fun tampilkanPreviewQr(payload: String) {
        val bitmap = QrCodeHelper.generateQrBitmap(payload)
        if (bitmap != null) {
            currentQrBitmap = bitmap
            binding.ivPreviewQrAdmin.setImageBitmap(bitmap)
            binding.layoutHasilQrAdmin.visibility = View.VISIBLE
        }
    }
}