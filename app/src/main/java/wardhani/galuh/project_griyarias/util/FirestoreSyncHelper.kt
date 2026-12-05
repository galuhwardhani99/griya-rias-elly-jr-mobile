package wardhani.galuh.project_griyarias.util

import com.google.firebase.firestore.FirebaseFirestore
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.coroutines.suspendCoroutine

object FirestoreSyncHelper {
    val db: FirebaseFirestore by lazy { FirebaseFirestore.getInstance() }

    // Mengubah callback Firebase menjadi fungsi suspend yang rapi (Modul III Bab 12.2)
    suspend fun backupPaketToCloud(
        idPaket: String,
        namaPaket: String,
        kategori: String,
        harga: Long,
        status: String,
        waktuSync: String
    ): Boolean = suspendCoroutine { cont ->
        val payload = mapOf(
            "id_paket" to idPaket,
            "nama_paket" to namaPaket,
            "kategori" to kategori,
            "harga" to harga,
            "status" to status,
            "waktu_sync" to waktuSync
        )

        db.collection("backup_paket_offline")
            .document(idPaket)
            .set(payload)
            .addOnSuccessListener { cont.resume(true) }
            .addOnFailureListener { exception -> cont.resumeWithException(exception) }
    }
}