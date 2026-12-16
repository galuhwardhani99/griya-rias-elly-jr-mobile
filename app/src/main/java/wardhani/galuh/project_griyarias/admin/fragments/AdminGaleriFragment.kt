package wardhani.galuh.project_griyarias.admin.fragments

import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.GridLayoutManager
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Order
import io.github.jan.supabase.storage.storage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import wardhani.galuh.project_griyarias.admin.AdminGaleriAdapter
import wardhani.galuh.project_griyarias.data.GaleriModel
import wardhani.galuh.project_griyarias.data.SupabaseClient
import wardhani.galuh.project_griyarias.databinding.FragmentAdminGaleriBinding

class AdminGaleriFragment : Fragment() {

    private var _binding: FragmentAdminGaleriBinding? = null
    private val binding get() = _binding!!

    private lateinit var adapter: AdminGaleriAdapter
    private var selectedImageUri: Uri? = null
    private var itemSedangDiedit: GaleriModel? = null

    companion object {
        private const val BUCKET_NAME = "galeri"
        private const val TABLE_NAME = "tabel_galeri"
    }

    private val pickNewImageLauncher = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        uri?.let {
            selectedImageUri = it
            binding.ivPreviewGaleri.scaleType = ImageView.ScaleType.CENTER_CROP
            binding.ivPreviewGaleri.setImageURI(it)
        }
    }

    private val pickEditImageLauncher = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        val targetItem = itemSedangDiedit
        if (uri != null && targetItem != null) {
            updateFotoDiSupabase(targetItem, uri)
        }
        itemSedangDiedit = null
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAdminGaleriBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupRecyclerView()
        setupListeners()
        loadGaleriDariSupabase()
    }

    override fun onResume() {
        super.onResume()
        loadGaleriDariSupabase()
    }

    private fun setupRecyclerView() {
        adapter = AdminGaleriAdapter(
            items = emptyList(),
            onEditClick = { item ->
                itemSedangDiedit = item
                pickEditImageLauncher.launch("image/*")
            },
            onHapusClick = { item ->
                konfirmasiHapusFoto(item)
            }
        )
        binding.rvGaleriAdmin.layoutManager = GridLayoutManager(requireContext(), 2)
        binding.rvGaleriAdmin.adapter = adapter
    }

    private fun setupListeners() {
        binding.btnPilihFoto.setOnClickListener {
            pickNewImageLauncher.launch("image/*")
        }

        binding.btnSimpanFoto.setOnClickListener {
            val uri = selectedImageUri
            if (uri == null) {
                Toast.makeText(requireContext(), "Pilih foto dari HP terlebih dahulu!", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            simpanFotoKeSupabase(uri)
        }
    }

    private fun loadGaleriDariSupabase() {
        binding.progressBarGaleri.visibility = View.VISIBLE

        lifecycleScope.launch(Dispatchers.IO) {
            try {
                val listFoto = SupabaseClient.client.postgrest[TABLE_NAME]
                    .select {
                        order(column = "id", order = Order.DESCENDING)
                    }
                    .decodeList<GaleriModel>()
                    .filter { !it.imageUrl.isNullOrBlank() }

                withContext(Dispatchers.Main) {
                    if (_binding == null) return@withContext
                    binding.progressBarGaleri.visibility = View.GONE
                    binding.tvEmptyGaleri.visibility = if (listFoto.isEmpty()) View.VISIBLE else View.GONE
                    adapter.updateData(listFoto)
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    if (_binding == null) return@withContext
                    binding.progressBarGaleri.visibility = View.GONE
                    Toast.makeText(requireContext(), "Gagal memuat galeri: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun simpanFotoKeSupabase(uri: Uri) {
        val bytes = uriToByteArray(uri) ?: return
        val fileName = "foto_${System.currentTimeMillis()}.jpg"
        setLoadingState(true)

        lifecycleScope.launch(Dispatchers.IO) {
            try {
                val bucket = SupabaseClient.client.storage.from(BUCKET_NAME)
                bucket.upload(path = fileName, data = bytes, upsert = true)
                val publicUrl = bucket.publicUrl(fileName)

                SupabaseClient.client.postgrest[TABLE_NAME]
                    .insert(mapOf("image_url" to publicUrl))

                withContext(Dispatchers.Main) {
                    if (_binding == null) return@withContext
                    setLoadingState(false)
                    selectedImageUri = null
                    binding.ivPreviewGaleri.scaleType = ImageView.ScaleType.CENTER_INSIDE
                    binding.ivPreviewGaleri.setImageResource(android.R.drawable.ic_menu_camera)
                    Toast.makeText(requireContext(), "Foto berhasil disimpan!", Toast.LENGTH_SHORT).show()
                    loadGaleriDariSupabase()
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    if (_binding == null) return@withContext
                    setLoadingState(false)
                    Toast.makeText(requireContext(), "Gagal upload: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun updateFotoDiSupabase(item: GaleriModel, newUri: Uri) {
        val id = item.id ?: return
        val bytes = uriToByteArray(newUri) ?: return
        val newFileName = "foto_${System.currentTimeMillis()}.jpg"
        setLoadingState(true)

        lifecycleScope.launch(Dispatchers.IO) {
            try {
                val bucket = SupabaseClient.client.storage.from(BUCKET_NAME)
                bucket.upload(path = newFileName, data = bytes, upsert = true)
                val newPublicUrl = bucket.publicUrl(newFileName)

                SupabaseClient.client.postgrest[TABLE_NAME]
                    .update({
                        set("image_url", newPublicUrl)
                    }) {
                        filter { eq("id", id) }
                    }

                extractFilePathFromUrl(item.imageUrl)?.let { oldPath ->
                    runCatching { bucket.delete(oldPath) }
                }

                withContext(Dispatchers.Main) {
                    if (_binding == null) return@withContext
                    setLoadingState(false)
                    Toast.makeText(requireContext(), "Foto berhasil diperbarui!", Toast.LENGTH_SHORT).show()
                    loadGaleriDariSupabase()
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    if (_binding == null) return@withContext
                    setLoadingState(false)
                    Toast.makeText(requireContext(), "Gagal edit foto: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun konfirmasiHapusFoto(item: GaleriModel) {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Hapus Foto Galeri")
            .setMessage("Yakin ingin menghapus foto ini dari galeri?")
            .setPositiveButton("Hapus") { _, _ -> hapusFotoDiSupabase(item) }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun hapusFotoDiSupabase(item: GaleriModel) {
        val id = item.id ?: return
        setLoadingState(true)

        lifecycleScope.launch(Dispatchers.IO) {
            try {
                SupabaseClient.client.postgrest[TABLE_NAME]
                    .delete {
                        filter { eq("id", id) }
                    }

                extractFilePathFromUrl(item.imageUrl)?.let { filePath ->
                    runCatching {
                        SupabaseClient.client.storage.from(BUCKET_NAME).delete(filePath)
                    }
                }

                withContext(Dispatchers.Main) {
                    if (_binding == null) return@withContext
                    setLoadingState(false)
                    Toast.makeText(requireContext(), "Foto berhasil dihapus!", Toast.LENGTH_SHORT).show()
                    loadGaleriDariSupabase()
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    if (_binding == null) return@withContext
                    setLoadingState(false)
                    Toast.makeText(requireContext(), "Gagal menghapus foto: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun uriToByteArray(uri: Uri): ByteArray? {
        return requireContext().contentResolver.openInputStream(uri)?.use { it.readBytes() }
    }

    private fun extractFilePathFromUrl(url: String?): String? {
        if (url.isNullOrBlank()) return null
        val marker = "/object/public/$BUCKET_NAME/"
        val rawPath = if (url.contains(marker)) {
            url.substringAfter(marker)
        } else {
            url.substringAfterLast("/")
        }
        return Uri.decode(rawPath.substringBefore("?")).takeIf { it.isNotBlank() }
    }

    private fun setLoadingState(loading: Boolean) {
        binding.progressBarGaleri.visibility = if (loading) View.VISIBLE else View.GONE
        binding.btnSimpanFoto.isEnabled = !loading
        binding.btnPilihFoto.isEnabled = !loading
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}