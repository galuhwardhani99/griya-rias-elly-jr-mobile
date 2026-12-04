package wardhani.galuh.project_griyarias.admin.fragments

import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.storage.storage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import wardhani.galuh.project_griyarias.data.GaleriInsertRequest
import wardhani.galuh.project_griyarias.data.SupabaseClient
import wardhani.galuh.project_griyarias.databinding.FragmentAdminGaleriBinding

class AdminGaleriFragment : Fragment() {

    private var _binding: FragmentAdminGaleriBinding? = null
    private val binding get() = _binding!!

    private var imageUri: Uri? = null

    private val pickImageLauncher = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            imageUri = uri
            binding.ivPreview.setImageURI(uri)
            binding.ivPreview.imageTintList = null
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAdminGaleriBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.btnPilihFoto.setOnClickListener {
            pickImageLauncher.launch("image/*")
        }

        binding.btnSimpanFoto.setOnClickListener {
            val selectedUri = imageUri
            if (selectedUri != null) {
                uploadImageToSupabase(selectedUri)
            } else {
                Toast.makeText(requireContext(), "Pilih foto terlebih dahulu!", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun uploadImageToSupabase(uri: Uri) {
        binding.btnSimpanFoto.text = "Mengunggah..."
        binding.btnSimpanFoto.isEnabled = false

        lifecycleScope.launch(Dispatchers.IO) {
            try {
                // 1. Baca byte gambar dan tutup stream secara otomatis
                val byteArray = requireContext().contentResolver.openInputStream(uri)?.use {
                    it.readBytes()
                } ?: throw Exception("File gambar tidak dapat dibaca")

                val fileName = "foto_${System.currentTimeMillis()}.jpg"

                // 2. Upload gambar ke Supabase Storage (Bucket "galeri")
                val bucket = SupabaseClient.client.storage.from("galeri")
                bucket.upload(path = fileName, data = byteArray, upsert = true)

                // 3. Ambil URL Public gambar
                val publicUrl = bucket.publicUrl(fileName)

                // 4. Simpan URL ke tabel database Supabase ("tabel_galeri")
                val dataBaru = GaleriInsertRequest(imageUrl = publicUrl)
                SupabaseClient.client.postgrest["tabel_galeri"].insert(dataBaru)

                withContext(Dispatchers.Main) {
                    Toast.makeText(
                        requireContext(),
                        "Foto berhasil diunggah & tersimpan ke Supabase!",
                        Toast.LENGTH_SHORT
                    ).show()
                    binding.btnSimpanFoto.text = "Simpan Foto"
                    binding.btnSimpanFoto.isEnabled = true

                    imageUri = null
                    binding.ivPreview.setImageResource(android.R.drawable.ic_menu_camera)
                }
            } catch (e: Exception) {
                Log.e("ADMIN_GALERI", "Gagal upload/simpan ke Supabase: ${e.message}", e)
                withContext(Dispatchers.Main) {
                    Toast.makeText(
                        requireContext(),
                        "Gagal mengunggah: ${e.message}",
                        Toast.LENGTH_LONG
                    ).show()
                    binding.btnSimpanFoto.text = "Simpan Foto"
                    binding.btnSimpanFoto.isEnabled = true
                }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}