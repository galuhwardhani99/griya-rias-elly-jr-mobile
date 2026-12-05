package wardhani.galuh.project_griyarias.auth

import android.Manifest
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.concurrent.futures.await
import androidx.lifecycle.lifecycleScope
import com.google.firebase.auth.FirebaseAuth
import com.permissionx.guolindev.PermissionX
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.asExecutor
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import wardhani.galuh.project_griyarias.admin.AdminDashboardActivity
import wardhani.galuh.project_griyarias.client.ClientDashboardActivity
import wardhani.galuh.project_griyarias.databinding.ActivityFaceLoginBinding
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

@androidx.annotation.OptIn(androidx.camera.core.ExperimentalGetImage::class)
class FaceLoginActivity : AppCompatActivity() {

    private lateinit var b: ActivityFaceLoginBinding
    private var cameraProvider: ProcessCameraProvider? = null
    private var cameraSelector: CameraSelector = CameraSelector.DEFAULT_FRONT_CAMERA

    private lateinit var tfClassifier: TFLiteClassifier
    private val isAnalyzingFrame = AtomicBoolean(false)

    // Daftar whitelist anggota kelompok yang diizinkan masuk
    private val daftarAnggota = setOf("nicolla", "raissa", "mawar", "eko")

    private var isLoginSuccess = false
    private var isDialogShowing = false
    private var tidakDikenalCount = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityFaceLoginBinding.inflate(layoutInflater)
        setContentView(b.root)

        ViewCompat.setOnApplyWindowInsetsListener(b.root) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        // Sesuai Modul Pak Benni: Inisialisasi TFLiteClassifier di onCreate()
        tfClassifier = TFLiteClassifier(this)

        b.btnSwitchCamera.setOnClickListener { switchCamera() }
        b.btnKembaliLogin.setOnClickListener { finish() }

        requestCameraPermission()
    }

    private fun requestCameraPermission() {
        PermissionX.init(this)
            .permissions(Manifest.permission.CAMERA)
            .request { allGranted, _, _ ->
                if (allGranted) {
                    startCamera()
                } else {
                    Toast.makeText(this, "Izin akses kamera ditolak", Toast.LENGTH_LONG).show()
                    finish()
                }
            }
    }

    private fun switchCamera() {
        cameraSelector = if (cameraSelector == CameraSelector.DEFAULT_FRONT_CAMERA) {
            CameraSelector.DEFAULT_BACK_CAMERA
        } else {
            CameraSelector.DEFAULT_FRONT_CAMERA
        }
        tidakDikenalCount = 0
        startCamera()
    }

    private fun startCamera() {
        lifecycleScope.launch {
            try {
                val provider = cameraProvider ?: ProcessCameraProvider.getInstance(this@FaceLoginActivity).await().also {
                    cameraProvider = it
                }

                val preview = Preview.Builder().build().also {
                    it.surfaceProvider = b.previewView.surfaceProvider
                }

                val analysis = ImageAnalysis.Builder()
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .build()

                analysis.setAnalyzer(Dispatchers.Default.asExecutor()) { imageProxy ->
                    if (isLoginSuccess || isDialogShowing || !isAnalyzingFrame.compareAndSet(false, true)) {
                        imageProxy.close()
                        return@setAnalyzer
                    }
                    lifecycleScope.launch(Dispatchers.Default) {
                        processImageProxy(imageProxy)
                    }
                }

                provider.unbindAll()
                provider.bindToLifecycle(
                    this@FaceLoginActivity,
                    cameraSelector,
                    preview,
                    analysis
                )
            } catch (exc: Exception) {
                Toast.makeText(this@FaceLoginActivity, "Gagal memulai kamera: ${exc.message ?: ""}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private suspend fun processImageProxy(imageProxy: ImageProxy) {
        try {
            // Alur pra-pemrosesan sesuai Modul Pak Benni
            val rawBitmap = imageProxy.toBitmap()
            val rotationDegrees = imageProxy.imageInfo.rotationDegrees.toFloat()
            val isFrontCamera = cameraSelector == CameraSelector.DEFAULT_FRONT_CAMERA

            val rotatedBitmap = ImageUtils.rotateBitmap(rawBitmap, rotationDegrees, isMirrored = isFrontCamera)
            val squareBitmap = ImageUtils.cropToSquare(rotatedBitmap)

            val (label, confidence) = tfClassifier.classify(squareBitmap)
            val annotatedBitmap = ImageUtils.drawRecognitionOnBitmap(squareBitmap, label, confidence)

            withContext(Dispatchers.Main) {
                if (isLoginSuccess || isDialogShowing) return@withContext

                b.ivAnalysisResult.setImageBitmap(annotatedBitmap)
                val persen = String.format(Locale.US, "%.1f", confidence * 100)

                val isAnggotaTerdaftar = daftarAnggota.contains(label.trim().lowercase(Locale.US))

                // Ambang batas 70% (0.70f) agar akurat meski pencahayaan malam hari
                if (isAnggotaTerdaftar && confidence >= 0.70f) {
                    isLoginSuccess = true
                    tidakDikenalCount = 0

                    b.tvStatusDeteksi.setTextColor(Color.parseColor("#2E7D32"))
                    b.tvStatusDeteksi.text = "✓ Wajah Cocok: $label ($persen%)\nMengalihkan ke Dashboard..."

                    Toast.makeText(
                        this@FaceLoginActivity,
                        "Login Wajah Berhasil: $label ($persen%)",
                        Toast.LENGTH_LONG
                    ).show()

                    val prefs = getSharedPreferences("FACE_AUTH_PREFS", MODE_PRIVATE)
                    val savedEmail = prefs.getString("SAVED_EMAIL", null)
                    val savedPass = prefs.getString("SAVED_PASS", null)
                    val savedRole = prefs.getString("SAVED_ROLE", null)

                    lifecycleScope.launch {
                        delay(1500)

                        if (!savedEmail.isNullOrEmpty() && !savedPass.isNullOrEmpty()) {
                            FirebaseAuth.getInstance()
                                .signInWithEmailAndPassword(savedEmail, savedPass)
                                .addOnCompleteListener {
                                    val target = if (savedRole.equals("admin", ignoreCase = true)) {
                                        AdminDashboardActivity::class.java
                                    } else {
                                        ClientDashboardActivity::class.java
                                    }
                                    bukaDashboard(target, label)
                                }
                        } else {
                            val target = if (label.equals("Nicolla", ignoreCase = true)) {
                                AdminDashboardActivity::class.java
                            } else {
                                ClientDashboardActivity::class.java
                            }
                            bukaDashboard(target, label)
                        }
                    }
                } else {
                    b.tvStatusDeteksi.setTextColor(Color.parseColor("#C62828"))
                    b.tvStatusDeteksi.text = "✕ Wajah tidak dikenali ($label - $persen%)"

                    if (!isAnggotaTerdaftar && confidence >= 0.85f) {
                        tidakDikenalCount++
                    } else {
                        tidakDikenalCount = 0
                    }

                    // Beri waktu ~6 detik (60 frame) sebelum popup gagal muncul
                    if (tidakDikenalCount >= 60) {
                        tidakDikenalCount = 0
                        tampilkanPopupGagalLogin()
                    }
                }
            }
        } catch (_: Exception) {
        } finally {
            imageProxy.close()
            isAnalyzingFrame.set(false)
        }
    }

    private fun tampilkanPopupGagalLogin() {
        isDialogShowing = true
        AlertDialog.Builder(this)
            .setTitle("Autentikasi Wajah Gagal")
            .setMessage("Wajah tidak dikenali atau bukan anggota terdaftar Griya Rias Elly Jr. Silakan arahkan wajah ke kamera atau masuk menggunakan email.")
            .setCancelable(false)
            .setPositiveButton("Scan Ulang") { dialog, _ ->
                dialog.dismiss()
                tidakDikenalCount = 0
                isDialogShowing = false
            }
            .setNegativeButton("Login Email") { dialog, _ ->
                dialog.dismiss()
                finish()
            }
            .show()
    }

    private fun bukaDashboard(targetActivity: Class<*>, namaTerdeteksi: String) {
        val intent = Intent(this, targetActivity).apply {
            putExtra("NAMA_USER", namaTerdeteksi)
            putExtra("LOGIN_METHOD", "FACE_RECOGNITION")
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        startActivity(intent)
        finish()
    }

    override fun onDestroy() {
        super.onDestroy()
        tfClassifier.close()
    }
}