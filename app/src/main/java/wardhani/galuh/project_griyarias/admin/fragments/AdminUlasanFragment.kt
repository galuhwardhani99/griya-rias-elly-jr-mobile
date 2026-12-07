package wardhani.galuh.project_griyarias.admin.fragments

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import wardhani.galuh.project_griyarias.R
import wardhani.galuh.project_griyarias.admin.AdminUlasanAdapter
import wardhani.galuh.project_griyarias.data.Ulasan
import wardhani.galuh.project_griyarias.databinding.FragmentAdminUlasanBinding
import java.util.Locale

class AdminUlasanFragment : Fragment() {

    private var _binding: FragmentAdminUlasanBinding? = null
    private val binding get() = _binding!!

    private val db = FirebaseFirestore.getInstance()
    private var ulasanListener: ListenerRegistration? = null
    private lateinit var adapter: AdminUlasanAdapter
    private var semuaUlasan: List<Ulasan> = emptyList()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAdminUlasanBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        adapter = AdminUlasanAdapter(emptyList()) { ulasan ->
            konfirmasiHapusUlasan(ulasan)
        }
        binding.rvUlasanAdmin.layoutManager = LinearLayoutManager(requireContext())
        binding.rvUlasanAdmin.adapter = adapter

        binding.rgFilterUlasan.setOnCheckedChangeListener { _, _ ->
            terapkanFilter()
        }

        listenDataUlasan()
    }

    private fun listenDataUlasan() {
        binding.pbUlasanAdmin.visibility = View.VISIBLE

        ulasanListener = db.collection("ulasan")
            .addSnapshotListener { snapshots, error ->
                if (_binding == null) return@addSnapshotListener
                binding.pbUlasanAdmin.visibility = View.GONE

                if (error != null) {
                    binding.tvEmptyUlasanAdmin.visibility = View.VISIBLE
                    binding.tvEmptyUlasanAdmin.text = "Gagal memuat ulasan: ${error.message}"
                    return@addSnapshotListener
                }

                semuaUlasan = snapshots?.documents
                    ?.map { Ulasan.fromDocument(it) }
                    ?.sortedByDescending { it.createdAt }
                    ?: emptyList()

                updateRingkasanRating(semuaUlasan)
                terapkanFilter()
            }
    }

    private fun updateRingkasanRating(list: List<Ulasan>) {
        val total = list.size
        val rataRata = if (total > 0) {
            list.map { it.rating }.average().toFloat()
        } else {
            0f
        }
        binding.tvTotalUlasan.text = "Total $total ulasan masuk"
        binding.tvRataRataRating.text = String.format(Locale.US, "★ %.1f", rataRata)
    }

    private fun terapkanFilter() {
        val filtered = when (binding.rgFilterUlasan.checkedRadioButtonId) {
            R.id.rbFilterOpenCv -> semuaUlasan.filter {
                it.metodeKamera.contains("OpenCV", ignoreCase = true)
            }
            R.id.rbFilterBiasa -> semuaUlasan.filter {
                it.metodeKamera.contains("Biasa", ignoreCase = true)
            }
            else -> semuaUlasan
        }

        if (filtered.isEmpty()) {
            binding.tvEmptyUlasanAdmin.visibility = View.VISIBLE
            binding.tvEmptyUlasanAdmin.text = "Belum ada ulasan pada kategori ini"
        } else {
            binding.tvEmptyUlasanAdmin.visibility = View.GONE
        }
        adapter.updateData(filtered)
    }

    private fun konfirmasiHapusUlasan(ulasan: Ulasan) {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Hapus Ulasan")
            .setMessage("Hapus ulasan dari ${ulasan.namaClient} untuk paket ${ulasan.paketLayanan}?")
            .setPositiveButton("Hapus") { _, _ ->
                db.collection("ulasan").document(ulasan.documentId)
                    .delete()
                    .addOnSuccessListener {
                        if (ulasan.reservasiId.isNotBlank()) {
                            db.collection("reservasi").document(ulasan.reservasiId)
                                .update("sudah_diulas", false)
                        }
                        Toast.makeText(requireContext(), "Ulasan dihapus", Toast.LENGTH_SHORT).show()
                    }
                    .addOnFailureListener { e ->
                        Toast.makeText(requireContext(), "Gagal menghapus: ${e.message}", Toast.LENGTH_SHORT).show()
                    }
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        ulasanListener?.remove()
        _binding = null
    }
}