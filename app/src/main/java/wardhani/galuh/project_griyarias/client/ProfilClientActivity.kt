package wardhani.galuh.project_griyarias.client

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import wardhani.galuh.project_griyarias.databinding.ActivityProfilClientBinding
import java.util.Locale

class ProfilClientActivity : AppCompatActivity() {

    private lateinit var b: ActivityProfilClientBinding
    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityProfilClientBinding.inflate(layoutInflater)
        setContentView(b.root)

        ViewCompat.setOnApplyWindowInsetsListener(b.mainProfilClient) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        setSupportActionBar(b.toolbarProfilClient)
        b.toolbarProfilClient.setNavigationOnClickListener { finish() }

        muatDataProfil()

        b.btnSimpanProfil.setOnClickListener { simpanPerubahanProfil() }
        b.btnResetPasswordProfil.setOnClickListener { kirimEmailResetPassword() }
    }

    private fun muatDataProfil() {
        val user = auth.currentUser ?: return
        val email = user.email ?: "client@email.com"
        val defaultNama = user.displayName?.takeIf { it.isNotBlank() }
            ?: email.substringBefore("@").replaceFirstChar {
                if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString()
            }

        b.etProfilEmail.setText(email)
        b.tvHeaderEmail.text = email
        b.etProfilNama.setText(defaultNama)
        b.tvHeaderNama.text = defaultNama
        b.tvAvatarInisial.text = defaultNama.take(1).uppercase(Locale.getDefault())

        db.collection("users").document(user.uid).get()
            .addOnSuccessListener { doc ->
                if (doc.exists()) {
                    val nama = doc.getString("nama")
                        ?: doc.getString("name")
                        ?: defaultNama
                    val noHp = doc.getString("no_hp")
                        ?: doc.getString("nomor_hp")
                        ?: ""
                    val alamat = doc.getString("alamat") ?: ""

                    b.etProfilNama.setText(nama)
                    b.etProfilNoHp.setText(noHp)
                    b.etProfilAlamat.setText(alamat)
                    b.tvHeaderNama.text = nama
                    b.tvAvatarInisial.text = nama.trim().take(1).uppercase(Locale.getDefault())
                }
            }
    }

    private fun simpanPerubahanProfil() {
        val user = auth.currentUser ?: return
        val namaBaru = b.etProfilNama.text.toString().trim()
        val noHpBaru = b.etProfilNoHp.text.toString().trim()
        val alamatBaru = b.etProfilAlamat.text.toString().trim()

        if (namaBaru.isEmpty()) {
            b.etProfilNama.error = "Nama lengkap wajib diisi"
            return
        }

        b.btnSimpanProfil.isEnabled = false
        b.btnSimpanProfil.text = "Menyimpan..."

        val profileUpdates = UserProfileChangeRequest.Builder()
            .setDisplayName(namaBaru)
            .build()
        user.updateProfile(profileUpdates)

        val userData = mapOf(
            "nama" to namaBaru,
            "no_hp" to noHpBaru,
            "alamat" to alamatBaru,
            "email" to (user.email ?: ""),
            "role" to "client"
        )

        db.collection("users").document(user.uid)
            .set(userData, SetOptions.merge())
            .addOnSuccessListener {
                b.btnSimpanProfil.isEnabled = true
                b.btnSimpanProfil.text = "Simpan Perubahan Profil"
                b.tvHeaderNama.text = namaBaru
                b.tvAvatarInisial.text = namaBaru.take(1).uppercase(Locale.getDefault())
                Toast.makeText(this, "Profil berhasil diperbarui!", Toast.LENGTH_SHORT).show()
            }
            .addOnFailureListener { e ->
                b.btnSimpanProfil.isEnabled = true
                b.btnSimpanProfil.text = "Simpan Perubahan Profil"
                Toast.makeText(this, "Gagal menyimpan profil: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }

    private fun kirimEmailResetPassword() {
        val email = auth.currentUser?.email
        if (email.isNullOrBlank()) {
            Toast.makeText(this, "Email akun tidak ditemukan", Toast.LENGTH_SHORT).show()
            return
        }

        auth.sendPasswordResetEmail(email)
            .addOnSuccessListener {
                Toast.makeText(
                    this,
                    "Link reset password telah dikirim ke $email",
                    Toast.LENGTH_LONG
                ).show()
            }
            .addOnFailureListener { e ->
                Toast.makeText(
                    this,
                    "Gagal mengirim email reset: ${e.message}",
                    Toast.LENGTH_SHORT
                ).show()
            }
    }
}