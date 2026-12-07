package wardhani.galuh.project_griyarias.data

import com.google.firebase.firestore.DocumentSnapshot

data class Ulasan(
    val documentId: String = "",
    val reservasiId: String = "",
    val userId: String = "",
    val emailClient: String = "",
    val namaClient: String = "",
    val paketLayanan: String = "",
    val rating: Float = 0f,
    val komentar: String = "",
    val fotoUrl: String = "",
    val metodeKamera: String = "-",
    val createdAt: Long = 0L
) {
    companion object {
        fun fromDocument(doc: DocumentSnapshot): Ulasan {
            val createdMillis = (doc.get("created_at") as? Number)?.toLong()
                ?: doc.getTimestamp("created_at")?.toDate()?.time
                ?: 0L

            return Ulasan(
                documentId = doc.id,
                reservasiId = doc.getString("reservasi_id") ?: "",
                userId = doc.getString("user_id") ?: "",
                emailClient = doc.getString("email_client") ?: "",
                namaClient = doc.getString("nama_client") ?: "Client",
                paketLayanan = doc.getString("paket_layanan") ?: "Layanan Rias",
                rating = (doc.get("rating") as? Number)?.toFloat() ?: 0f,
                komentar = doc.getString("komentar") ?: "",
                fotoUrl = doc.getString("foto_url") ?: "",
                metodeKamera = doc.getString("metode_kamera") ?: "-",
                createdAt = createdMillis
            )
        }
    }
}