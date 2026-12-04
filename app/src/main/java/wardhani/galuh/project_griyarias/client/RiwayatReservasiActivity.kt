package wardhani.galuh.project_griyarias.client

import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import wardhani.galuh.project_griyarias.data.Reservasi
import wardhani.galuh.project_griyarias.databinding.ActivityRiwayatReservasiBinding

class RiwayatReservasiActivity : AppCompatActivity() {

    private lateinit var binding: ActivityRiwayatReservasiBinding
    private lateinit var adapter: RiwayatReservasiAdapter

    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()
    private var firestoreListener: ListenerRegistration? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityRiwayatReservasiBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbarRiwayat)
        binding.toolbarRiwayat.setNavigationOnClickListener { finish() }

        setupRecyclerView()
        listenRiwayatReservasi()
    }

    private fun setupRecyclerView() {
        adapter = RiwayatReservasiAdapter(emptyList())
        binding.rvRiwayatReservasi.layoutManager = LinearLayoutManager(this)
        binding.rvRiwayatReservasi.adapter = adapter
    }

    private fun listenRiwayatReservasi() {
        binding.pbRiwayat.visibility = View.VISIBLE

        val currentUid = auth.currentUser?.uid
        val query = if (!currentUid.isNullOrEmpty()) {
            db.collection("reservasi").whereEqualTo("user_id", currentUid)
        } else {
            db.collection("reservasi")
        }

        firestoreListener = query.addSnapshotListener { snapshots, error ->
            binding.pbRiwayat.visibility = View.GONE

            if (error != null) {
                binding.tvEmptyState.visibility = View.VISIBLE
                Toast.makeText(this, "Gagal memuat riwayat: ${error.message}", Toast.LENGTH_SHORT).show()
                return@addSnapshotListener
            }

            val listData = snapshots?.documents
                ?.map { Reservasi.fromDocument(it) }
                ?.sortedByDescending { it.createdAt ?: 0L }
                ?: emptyList()

            if (listData.isNotEmpty()) {
                binding.tvEmptyState.visibility = View.GONE
                adapter.updateData(listData)
            } else {
                binding.tvEmptyState.visibility = View.VISIBLE
                adapter.updateData(emptyList())
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        firestoreListener?.remove()
    }
}