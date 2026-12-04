package wardhani.galuh.project_griyarias.client

import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.ProgressBar
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import io.github.jan.supabase.storage.storage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import wardhani.galuh.project_griyarias.R
import wardhani.galuh.project_griyarias.data.SupabaseClient
import java.io.ByteArrayOutputStream
import java.util.UUID

class PembayaranActivity : AppCompatActivity() {

    private lateinit var imgBuktiPreview: ImageView
    private lateinit var btnPilihBukti: Button
    private lateinit var btnKameraBukti: Button
    private lateinit var btnKirimBukti: Button
    private lateinit var progressBar: ProgressBar

    private var imageBytes: ByteArray? = null
    private var documentId: String = ""
    private var kodeReservasi: String = ""
    private var idReservasi: Long = 0L

    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()

    private val selectImageLauncher = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            val inputStream = contentResolver.openInputStream(uri)
            imageBytes = inputStream?.readBytes()
            inputStream?.close()

            imgBuktiPreview.setImageURI(uri)
            imgBuktiPreview.visibility = View.VISIBLE
            btnKirimBukti.isEnabled = true
        }
    }

    private val cameraLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK) {
            val extras = result.data?.extras
            val bitmap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                extras?.getParcelable("data", Bitmap::class.java)
            } else {
                @Suppress("DEPRECATION")
                extras?.get("data") as? Bitmap
            }

            if (bitmap != null) {
                val stream = ByteArrayOutputStream()
                bitmap.compress(Bitmap.CompressFormat.JPEG, 90, stream)
                imageBytes = stream.toByteArray()

                imgBuktiPreview.setImageBitmap(bitmap)
                imgBuktiPreview.visibility = View.VISIBLE
                btnKirimBukti.isEnabled = true
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_pembayaran)

        documentId = intent.getStringExtra("DOCUMENT_ID") ?: ""
        kodeReservasi = intent.getStringExtra("KODE_RESERVASI") ?: ""
        idReservasi = intent.getLongExtra("ID_RESERVASI", 0L)

        imgBuktiPreview = findViewById(R.id.imgBuktiPreview)
        btnPilihBukti = findViewById(R.id.btnPilihBukti)
        btnKameraBukti = findViewById(R.id.btnKameraBukti)
        btnKirimBukti = findViewById(R.id.btnKirimBukti)
        progressBar = findViewById(R.id.progressBarPembayaran)

        btnPilihBukti.setOnClickListener {
            selectImageLauncher.launch("image/*")
        }

        btnKameraBukti.setOnClickListener {
            try {
                val cameraIntent = Intent(MediaStore.ACTION_IMAGE_CAPTURE)
                cameraLauncher.launch(cameraIntent)
            } catch (e: Exception) {
                Toast.makeText(this, "Aplikasi kamera tidak ditemukan di perangkat ini", Toast.LENGTH_SHORT).show()
            }
        }

        btnKirimBukti.setOnClickListener {
            uploadBuktiDanUpdateStatus()
        }
    }

    private fun uploadBuktiDanUpdateStatus() {
        val bytes = imageBytes
        if (bytes == null) {
            Toast.makeText(this, "Pilih atau ambil foto bukti transfer terlebih dahulu!", Toast.LENGTH_SHORT).show()
            return
        }

        progressBar.visibility = View.VISIBLE
        btnKirimBukti.isEnabled = false

        lifecycleScope.launch(Dispatchers.IO) {
            try {
                // 1. Upload foto bukti transfer ke Supabase Storage
                val fileName = "bukti_${System.currentTimeMillis()}_${UUID.randomUUID()}.jpg"
                val bucket = SupabaseClient.client.storage.from("bukti_pembayaran")

                bucket.upload(fileName, bytes)
                val imageUrl = bucket.publicUrl(fileName)

                withContext(Dispatchers.Main) {
                    resolveDanUpdateFirestore(imageUrl)
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    progressBar.visibility = View.GONE
                    btnKirimBukti.isEnabled = true
                    Toast.makeText(this@PembayaranActivity, "Gagal upload foto: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun resolveDanUpdateFirestore(imageUrl: String) {
        if (documentId.isNotEmpty()) {
            simpanKeFirestore(documentId, imageUrl)
            return
        }

        if (idReservasi != 0L) {
            db.collection("reservasi")
                .whereEqualTo("created_at", idReservasi)
                .limit(1)
                .get()
                .addOnSuccessListener { snapshot ->
                    val doc = snapshot.documents.firstOrNull()
                    if (doc != null) {
                        simpanKeFirestore(doc.id, imageUrl)
                    } else {
                        cariReservasiTerbaruUser(imageUrl)
                    }
                }
                .addOnFailureListener {
                    cariReservasiTerbaruUser(imageUrl)
                }
        } else {
            cariReservasiTerbaruUser(imageUrl)
        }
    }

    private fun cariReservasiTerbaruUser(imageUrl: String) {
        val currentUid = auth.currentUser?.uid
        val query = if (!currentUid.isNullOrEmpty()) {
            db.collection("reservasi").whereEqualTo("user_id", currentUid)
        } else {
            db.collection("reservasi")
        }

        query.get()
            .addOnSuccessListener { snapshot ->
                val latestDoc = snapshot.documents.maxByOrNull { doc ->
                    (doc.get("created_at") as? Number)?.toLong() ?: 0L
                }

                if (latestDoc != null) {
                    simpanKeFirestore(latestDoc.id, imageUrl)
                } else {
                    progressBar.visibility = View.GONE
                    btnKirimBukti.isEnabled = true
                    Toast.makeText(
                        this,
                        "Error: Data reservasi tidak ditemukan di Firestore!",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
            .addOnFailureListener { e ->
                progressBar.visibility = View.GONE
                btnKirimBukti.isEnabled = true
                Toast.makeText(this, "Error Firestore: ${e.message}", Toast.LENGTH_LONG).show()
            }
    }

    private fun simpanKeFirestore(targetDocId: String, imageUrl: String) {
        val updateReservasi = mapOf(
            "status_reservasi" to "Menunggu Konfirmasi Admin",
            "bukti_transfer" to imageUrl
        )

        db.collection("reservasi")
            .document(targetDocId)
            .update(updateReservasi)
            .addOnSuccessListener {
                val paymentLog = hashMapOf(
                    "document_id" to targetDocId,
                    "kode_reservasi" to kodeReservasi,
                    "bukti_transfer" to imageUrl,
                    "status_reservasi" to "Menunggu Konfirmasi Admin",
                    "updated_at" to System.currentTimeMillis()
                )
                db.collection("pembayaran").add(paymentLog)

                progressBar.visibility = View.GONE
                Toast.makeText(
                    this,
                    "Bukti berhasil dikirim! Status: Menunggu Konfirmasi Admin",
                    Toast.LENGTH_LONG
                ).show()
                finish()
            }
            .addOnFailureListener { e ->
                progressBar.visibility = View.GONE
                btnKirimBukti.isEnabled = true
                Toast.makeText(
                    this,
                    "Gagal memperbarui status reservasi: ${e.message}",
                    Toast.LENGTH_LONG
                ).show()
            }
    }
}