package wardhani.galuh.project_griyarias.admin

import android.graphics.Color
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import wardhani.galuh.project_griyarias.data.Paket
import wardhani.galuh.project_griyarias.data.RetrofitClient
import wardhani.galuh.project_griyarias.databinding.ActivitySyncDataBinding
import wardhani.galuh.project_griyarias.util.FirestoreSyncHelper
import wardhani.galuh.project_griyarias.util.SqliteBackupHelper
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class SyncDataActivity : AppCompatActivity() {

    private lateinit var b: ActivitySyncDataBinding
    private lateinit var dbHelper: SqliteBackupHelper
    private var cancelProcess = false

    // Thread-safe Counter menggunakan Mutex (Modul III Bab 12.2 & Halaman 23)
    class DataCounter {
        private var value = 0
        private val mutex = Mutex()

        suspend fun increment() {
            mutex.withLock { value++ }
        }

        suspend fun get(): Int {
            mutex.withLock { return value }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivitySyncDataBinding.inflate(layoutInflater)
        setContentView(b.root)

        ViewCompat.setOnApplyWindowInsetsListener(b.mainSyncLayout) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(
                systemBars.left + 40,
                systemBars.top + 40,
                systemBars.right + 40,
                systemBars.bottom + 40
            )
            insets
        }

        dbHelper = SqliteBackupHelper(this)
        val tersimpanAwal = dbHelper.getJumlahDataTersimpan()
        b.tvSyncStatus.text = "Data tersimpan di SQLite saat ini: $tersimpanAwal paket"

        b.btnMulaiSync.setOnClickListener {
            cancelProcess = false
            b.btnMulaiSync.isEnabled = false
            mulaiSinkronisasiCoroutine()
        }

        b.btnBatalSync.setOnClickListener {
            cancelProcess = true
            b.tvSyncStatus.setTextColor(Color.parseColor("#C62828"))
            b.tvSyncStatus.text = "Proses sinkronisasi dibatalkan oleh pengguna."
        }

        b.btnKembaliAdmin.setOnClickListener { finish() }
    }

    private fun mulaiSinkronisasiCoroutine() {
        lifecycleScope.launch {
            b.tvSyncStatus.setTextColor(Color.parseColor("#1565C0"))
            b.tvSyncStatus.text = "Mengambil data paket dari server..."

            // 1. Ambil data paket di Dispatchers.IO agar Main Thread tetap responsif
            val daftarPaket: List<Paket> = withContext(Dispatchers.IO) {
                try {
                    val response = RetrofitClient.api.getPakets()
                    if (response.success && response.listPaket.isNotEmpty()) {
                        response.listPaket
                    } else {
                        buatDataFallback()
                    }
                } catch (_: Exception) {
                    buatDataFallback()
                }
            }

            val totalData = daftarPaket.size
            b.progressSqlite.max = totalData
            b.progressCloud.max = totalData
            b.progressSqlite.progress = 0
            b.progressCloud.progress = 0
            b.tvSqliteCount.text = "0 / $totalData"
            b.tvCloudCount.text = "0 / $totalData"

            val sqliteCounter = DataCounter()
            val cloudCounter = DataCounter()
            val waktuSync = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date())

            b.tvSyncStatus.text = "Menyinkronkan $totalData data ke SQLite & Cloud..."

            // 2. Proses setiap item di background thread (Dispatchers.IO)
            for (paket in daftarPaket) {
                if (cancelProcess) break
                delay(300L) // Jeda visual agar pergerakan ProgressBar terlihat jelas saat demo

                launch(Dispatchers.IO) {
                    val idStr = (paket.id ?: System.currentTimeMillis()).toString()
                    val nama = paket.namaPaket
                    val kategori = paket.kategori
                    val harga = paket.harga.toLong()
                    val status = paket.status

                    // Eksekusi paralel ke SQLite dan Firestore menggunakan async/await
                    val sqliteDeferred = async {
                        try {
                            dbHelper.insertOrUpdatePaket(idStr, nama, kategori, harga, status, waktuSync)
                        } catch (_: Exception) {
                            false
                        }
                    }

                    val cloudDeferred = async {
                        try {
                            FirestoreSyncHelper.backupPaketToCloud(idStr, nama, kategori, harga, status, waktuSync)
                        } catch (_: Exception) {
                            false
                        }
                    }

                    val sqlOk = sqliteDeferred.await()
                    if (sqlOk) {
                        sqliteCounter.increment()
                        val currentSql = sqliteCounter.get()
                        withContext(Dispatchers.Main) {
                            b.progressSqlite.progress = currentSql
                            b.tvSqliteCount.text = "$currentSql / $totalData"
                        }
                    }

                    val cloudOk = cloudDeferred.await()
                    if (cloudOk) {
                        cloudCounter.increment()
                        val currentCloud = cloudCounter.get()
                        withContext(Dispatchers.Main) {
                            b.progressCloud.progress = currentCloud
                            b.tvCloudCount.text = "$currentCloud / $totalData"
                        }
                    }
                }
            }

            delay(400L)
            b.btnMulaiSync.isEnabled = true
            if (!cancelProcess) {
                b.tvSyncStatus.setTextColor(Color.parseColor("#2E7D32"))
                b.tvSyncStatus.text = "✓ Sinkronisasi selesai! Total ${dbHelper.getJumlahDataTersimpan()} paket tersimpan di SQLite."
                Toast.makeText(this@SyncDataActivity, "Backup & Sinkronisasi Berhasil!", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun buatDataFallback(): List<Paket> {
        return List(10) { idx ->
            Paket(
                id = (idx + 1).toLong(),
                namaPaket = "Paket Rias Pengantin #${idx + 1}",
                kategori = "Wedding",
                harga = 3500000L + (idx * 500000),
                deskripsi = "Paket rias lengkap Griya Rias Elly Jr.",
                foto = null,
                status = "Aktif"
            )
        }
    }
}