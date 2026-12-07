package wardhani.galuh.project_griyarias.data

import com.google.firebase.firestore.DocumentSnapshot

data class Reservasi(
    val documentId: String = "",
    val kodeReservasi: String? = null,
    val paketId: Long? = null,
    val paketLayanan: String? = null,
    val kategoriPaket: String? = null,
    val sesiWaktu: String? = null,
    val namaClient: String? = null,
    val nomorHp: String? = null,
    val tanggalAcara: String? = null,
    val jamMulai: String? = null,
    val lokasi: String? = null,
    val catatan: String? = null,
    val statusReservasi: String? = null,
    val statusPembayaran: String? = null,
    val buktiTransfer: String? = null,
    val userId: String? = null,
    val emailClient: String? = null,
    val createdAt: Long? = null,
    val qrGenerated: Boolean = false,
    val qrPayload: String? = null,
    val sudahDiulas: Boolean = false,
    val ratingUlasan: Float = 0f,
    val komentarUlasan: String? = null,
    val fotoUlasanUrl: String? = null
) {
    fun isSudahBayar(): Boolean {
        val statusRes = (statusReservasi ?: "").trim().lowercase()
        val statusPay = (statusPembayaran ?: "").trim().lowercase()
        return statusRes in setOf("diterima", "disetujui", "lunas", "selesai", "dibayar", "success") ||
                statusPay in setOf("lunas", "paid", "settlement", "success", "dibayar") ||
                !buktiTransfer.isNullOrBlank() ||
                qrGenerated
    }

    companion object {
        fun fromDocument(doc: DocumentSnapshot): Reservasi {
            val createdMillis = (doc.get("created_at") as? Number)?.toLong()
                ?: doc.getTimestamp("created_at")?.toDate()?.time
                ?: 0L

            return Reservasi(
                documentId = doc.id,
                kodeReservasi = doc.getString("kode_reservasi"),
                paketId = (doc.get("paket_id") as? Number)?.toLong(),
                paketLayanan = doc.getString("paket_layanan"),
                kategoriPaket = doc.getString("kategori_paket"),
                sesiWaktu = doc.getString("sesi_waktu"),
                namaClient = doc.getString("nama_client"),
                nomorHp = doc.getString("nomor_hp"),
                tanggalAcara = doc.getString("tanggal_acara"),
                jamMulai = doc.getString("jam_mulai"),
                lokasi = doc.getString("lokasi"),
                catatan = doc.getString("catatan"),
                statusReservasi = doc.getString("status_reservasi") ?: "Pending",
                statusPembayaran = doc.getString("status_pembayaran"),
                buktiTransfer = doc.getString("bukti_transfer"),
                userId = doc.getString("user_id"),
                emailClient = doc.getString("email_client"),
                createdAt = createdMillis,
                qrGenerated = doc.getBoolean("qr_generated") ?: false,
                qrPayload = doc.getString("qr_payload"),
                sudahDiulas = doc.getBoolean("sudah_diulas") ?: false,
                ratingUlasan = (doc.get("rating_ulasan") as? Number)?.toFloat() ?: 0f,
                komentarUlasan = doc.getString("komentar_ulasan"),
                fotoUlasanUrl = doc.getString("foto_ulasan_url")
            )
        }
    }
}