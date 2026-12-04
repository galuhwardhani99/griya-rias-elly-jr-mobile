package wardhani.galuh.project_griyarias.admin.fragments

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import wardhani.galuh.project_griyarias.admin.AdminGenerateQrActivity
import wardhani.galuh.project_griyarias.admin.AdminReservasiAdapter
import wardhani.galuh.project_griyarias.data.Reservasi
import wardhani.galuh.project_griyarias.databinding.FragmentAdminOverviewBinding

class AdminOverviewFragment : Fragment() {

    private var _binding: FragmentAdminOverviewBinding? = null
    private val binding get() = _binding!!
    private lateinit var adapter: AdminReservasiAdapter

    private val db = FirebaseFirestore.getInstance()
    private var firestoreListener: ListenerRegistration? = null

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAdminOverviewBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        adapter = AdminReservasiAdapter(
            listReservasi = emptyList(),
            onStatusChanged = { documentId, statusBaru ->
                updateStatusReservasi(documentId, statusBaru)
            },
            onGenerateQrClick = { reservasi ->
                bukaHalamanGenerateQr(reservasi)
            }
        )

        binding.rvReservasiAdmin.layoutManager = LinearLayoutManager(requireContext())
        binding.rvReservasiAdmin.adapter = adapter

        setupFirestoreRealtimeListener()
    }

    private fun bukaHalamanGenerateQr(item: Reservasi) {
        val intent = Intent(requireContext(), AdminGenerateQrActivity::class.java).apply {
            putExtra("DOC_ID", item.documentId)
            putExtra("KODE_RESERVASI", item.kodeReservasi ?: "")
            putExtra("NAMA_CLIENT", item.namaClient ?: "")
            putExtra("NOMOR_HP", item.nomorHp ?: "")
            putExtra("PAKET_LAYANAN", item.paketLayanan ?: "")
            putExtra("SESI_WAKTU", item.sesiWaktu ?: "")
            putExtra("TANGGAL_ACARA", item.tanggalAcara ?: "")
            putExtra("JAM_MULAI", item.jamMulai ?: "")
            putExtra("LOKASI", item.lokasi ?: "")
            putExtra("CATATAN", item.catatan ?: "")
            putExtra("STATUS_RESERVASI", item.statusReservasi ?: "Pending")
            putExtra("QR_PAYLOAD", item.qrPayload ?: "")
        }
        startActivity(intent)
    }

    private fun setupFirestoreRealtimeListener() {
        firestoreListener = db.collection("reservasi")
            .addSnapshotListener { snapshots, error ->
                if (error != null) {
                    Log.w("FIRESTORE_ADMIN", "Listen error: ${error.message}")
                    if (isAdded) {
                        Toast.makeText(
                            requireContext(),
                            "Gagal memuat data reservasi: ${error.message}",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                    return@addSnapshotListener
                }

                val listReservasi = snapshots?.documents
                    ?.map { Reservasi.fromDocument(it) }
                    ?.sortedByDescending { it.createdAt ?: 0L }
                    ?: emptyList()

                adapter.updateData(listReservasi)
            }
    }

    private fun updateStatusReservasi(documentId: String, status: String) {
        db.collection("reservasi")
            .document(documentId)
            .update("status_reservasi", status)
            .addOnSuccessListener {
                if (isAdded) {
                    Toast.makeText(
                        requireContext(),
                        "Berhasil diubah menjadi $status",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
            .addOnFailureListener { e ->
                if (isAdded) {
                    Toast.makeText(
                        requireContext(),
                        "Gagal memperbarui status: ${e.message}",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        firestoreListener?.remove()
        _binding = null
    }
}