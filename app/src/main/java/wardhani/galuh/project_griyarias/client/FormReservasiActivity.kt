package wardhani.galuh.project_griyarias.client

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import wardhani.galuh.project_griyarias.databinding.ActivityFormReservasiBinding
import java.util.Calendar
import java.util.Locale
import java.util.UUID

class FormReservasiActivity : AppCompatActivity() {

    private lateinit var binding: ActivityFormReservasiBinding
    private var paketId: Long = -1L
    private var namaPaket: String = ""
    private var kategoriPaket: String = ""

    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityFormReservasiBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbarReservasi)
        binding.toolbarReservasi.setNavigationOnClickListener { finish() }

        paketId = intent.getLongExtra("EXTRA_PAKET_ID", -1L)
        namaPaket = intent.getStringExtra("EXTRA_NAMA_PAKET") ?: ""
        kategoriPaket = intent.getStringExtra("EXTRA_KATEGORI_PAKET") ?: ""

        binding.tvNamaPaketReservasi.text = "Paket: ${namaPaket.ifBlank { "-" }}"

        terapkanPromoYangDiklaim()
        setupDatePicker()
        setupTimePicker()
        setupSpinnerSesi()

        binding.btnKirimReservasi.setOnClickListener {
            prosesReservasi()
        }
    }

    private fun terapkanPromoYangDiklaim() {
        val promoIntent = intent.getStringExtra("EXTRA_PROMO") ?: ""
        val promoPrefs = getSharedPreferences("PROMO_PREFS", MODE_PRIVATE)
            .getString("CLAIMED_PROMO", "") ?: ""

        val activePromo = promoIntent.ifBlank { promoPrefs }
        if (activePromo.isNotBlank()) {
            binding.etCatatan.setText("Klaim Promo: $activePromo")
            Toast.makeText(
                this,
                "Promo \"$activePromo\" otomatis diterapkan di catatan!",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    private fun setupDatePicker() {
        binding.etTanggalAcara.setOnClickListener {
            val calendar = Calendar.getInstance()
            val year = calendar.get(Calendar.YEAR)
            val month = calendar.get(Calendar.MONTH)
            val day = calendar.get(Calendar.DAY_OF_MONTH)

            val datePicker = DatePickerDialog(this, { _, selectedYear, selectedMonth, selectedDay ->
                val formattedDate = String.format(
                    Locale.US,
                    "%04d-%02d-%02d",
                    selectedYear,
                    selectedMonth + 1,
                    selectedDay
                )
                binding.etTanggalAcara.setText(formattedDate)
            }, year, month, day)

            datePicker.show()
        }
    }

    private fun setupTimePicker() {
        binding.etJamMulai.setOnClickListener {
            val calendar = Calendar.getInstance()
            val hour = calendar.get(Calendar.HOUR_OF_DAY)
            val minute = calendar.get(Calendar.MINUTE)

            val timePicker = TimePickerDialog(
                this,
                { _, selectedHour, selectedMinute ->
                    val formattedTime = String.format(Locale.US, "%02d:%02d", selectedHour, selectedMinute)
                    binding.etJamMulai.setText(formattedTime)
                },
                hour,
                minute,
                true
            )

            timePicker.show()
        }
    }

    private fun setupSpinnerSesi() {
        val listSesiWaktu = arrayOf(
            "Pilih Sesi Waktu",
            "Pagi (08:00 - 12:00 WIB)",
            "Siang (13:00 - 17:00 WIB)",
            "Malam (18:00 - 22:00 WIB)",
            "Full Day (08:00 - 21:00 WIB)"
        )

        val adapterSesi = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            listSesiWaktu
        )
        binding.spinnerSesiWaktu.adapter = adapterSesi
    }

    private fun prosesReservasi() {
        val nama = binding.etNamaClient.text.toString().trim()
        val hp = binding.etNomorHp.text.toString().trim()
        val tgl = binding.etTanggalAcara.text.toString().trim()
        val jamMulai = binding.etJamMulai.text.toString().trim()
        val lokasi = binding.etLokasi.text.toString().trim()
        val catatanInput = binding.etCatatan.text.toString().trim()
        val sesiTerpilih = binding.spinnerSesiWaktu.selectedItem.toString()

        if (nama.isEmpty() || hp.isEmpty() || tgl.isEmpty() || jamMulai.isEmpty() || lokasi.isEmpty()) {
            Toast.makeText(this, "Mohon lengkapi semua field utama!", Toast.LENGTH_SHORT).show()
            return
        }

        if (sesiTerpilih == "Pilih Sesi Waktu") {
            Toast.makeText(this, "Harap pilih sesi waktu acara!", Toast.LENGTH_SHORT).show()
            return
        }

        binding.pbReservasi.visibility = View.VISIBLE
        binding.btnKirimReservasi.isEnabled = false

        val kodeReservasi = "RSV-" + UUID.randomUUID().toString().substring(0, 8).uppercase(Locale.US)
        val currentUser = auth.currentUser
        val createdAt = System.currentTimeMillis()

        val firestoreData = hashMapOf(
            "kode_reservasi" to kodeReservasi,
            "paket_id" to paketId,
            "paket_layanan" to namaPaket,
            "kategori_paket" to kategoriPaket,
            "sesi_waktu" to sesiTerpilih,
            "nama_client" to nama,
            "nomor_hp" to hp,
            "tanggal_acara" to tgl,
            "jam_mulai" to jamMulai,
            "lokasi" to lokasi,
            "catatan" to catatanInput,
            "status_reservasi" to "Pending",
            "bukti_transfer" to "",
            "user_id" to (currentUser?.uid ?: ""),
            "email_client" to (currentUser?.email ?: ""),
            "created_at" to createdAt
        )

        db.collection("reservasi")
            .add(firestoreData)
            .addOnSuccessListener { documentRef ->
                getSharedPreferences("PROMO_PREFS", MODE_PRIVATE).edit()
                    .remove("CLAIMED_PROMO")
                    .apply()

                binding.pbReservasi.visibility = View.GONE
                binding.btnKirimReservasi.isEnabled = true
                Toast.makeText(this, "Reservasi Berhasil!", Toast.LENGTH_SHORT).show()

                val intent = Intent(this, PembayaranActivity::class.java).apply {
                    putExtra("DOCUMENT_ID", documentRef.id)
                    putExtra("KODE_RESERVASI", kodeReservasi)
                    putExtra("ID_RESERVASI", createdAt)
                }
                startActivity(intent)
                finish()
            }
            .addOnFailureListener { e ->
                binding.pbReservasi.visibility = View.GONE
                binding.btnKirimReservasi.isEnabled = true
                Toast.makeText(this, "Gagal menyimpan ke Firestore: ${e.message}", Toast.LENGTH_LONG).show()
            }
    }
}