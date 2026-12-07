package wardhani.galuh.project_griyarias.client

import android.Manifest
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Matrix
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.core.CameraControl
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.core.UseCaseGroup
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.content.ContextCompat
import androidx.core.content.contentValuesOf
import androidx.core.graphics.createBitmap
import androidx.core.graphics.scale
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import com.permissionx.guolindev.PermissionX
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.opencv.android.OpenCVLoader
import org.opencv.android.Utils
import org.opencv.core.Core
import org.opencv.core.CvType
import org.opencv.core.Mat
import org.opencv.imgproc.Imgproc
import wardhani.galuh.project_griyarias.R
import wardhani.galuh.project_griyarias.databinding.ActivityCameraOpencvBinding
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.Executors

class CameraOpenCvActivity : AppCompatActivity(), View.OnClickListener {

    private lateinit var b: ActivityCameraOpencvBinding
    private var imageCapture: ImageCapture? = null
    private var imageAnalysis: ImageAnalysis? = null
    private var cameraControl: CameraControl? = null
    private var lensFacing = CameraSelector.LENS_FACING_BACK
    private var isTorchOn = false
    private var isEdgeDetectionActive = true
    private val cameraExecutor = Executors.newSingleThreadExecutor()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityCameraOpencvBinding.inflate(layoutInflater).also { setContentView(it.root) }

        ViewCompat.setOnApplyWindowInsetsListener(b.root) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }

        setSupportActionBar(b.toolbarCamX)
        b.toolbarCamX.setNavigationOnClickListener { finish() }

        if (!OpenCVLoader.initLocal()) {
            Toast.makeText(this, "Gagal menginisialisasi OpenCV", Toast.LENGTH_SHORT).show()
        }

        isEdgeDetectionActive = b.swEdge.isChecked
        b.ivGrayOverlay.visibility = if (isEdgeDetectionActive) View.VISIBLE else View.GONE

        listOf(b.btnPhoto, b.swEdge, b.fabFlashLight, b.fabSwitchCamera).forEach {
            it.setOnClickListener(this)
        }
    }

    override fun onStart() {
        super.onStart()
        PermissionX.init(this).permissions(Manifest.permission.CAMERA).request { granted, _, _ ->
            if (granted) b.viewFinder.post { startCamera() }
            else Toast.makeText(this, "Aplikasi membutuhkan izin kamera", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        cameraExecutor.shutdown()
    }

    override fun onClick(v: View?) {
        when (v?.id) {
            R.id.fabFlashLight -> cameraControl?.let {
                isTorchOn = !isTorchOn
                it.enableTorch(isTorchOn)
                Toast.makeText(this, if (isTorchOn) "Lampu ON" else "Lampu OFF", Toast.LENGTH_SHORT).show()
            }

            R.id.fabSwitchCamera -> {
                lensFacing = if (lensFacing == CameraSelector.LENS_FACING_BACK)
                    CameraSelector.LENS_FACING_FRONT
                else
                    CameraSelector.LENS_FACING_BACK
                startCamera()
            }

            R.id.swEdge -> {
                isEdgeDetectionActive = b.swEdge.isChecked
                b.ivGrayOverlay.visibility = if (isEdgeDetectionActive) View.VISIBLE else View.GONE
            }

            R.id.btnPhoto -> takePhoto()
        }
    }

    private fun startCamera() {
        ProcessCameraProvider.getInstance(this).addListener({
            val cameraProvider = ProcessCameraProvider.getInstance(this).get()
            val preview = Preview.Builder().build().also { it.surfaceProvider = b.viewFinder.surfaceProvider }

            imageCapture = ImageCapture.Builder()
                .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                .build()

            imageAnalysis = ImageAnalysis.Builder()
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .setOutputImageRotationEnabled(true)
                .build().also { analysis ->
                    analysis.setAnalyzer(cameraExecutor) { imageProxy ->
                        if (isEdgeDetectionActive) {
                            val bitmap = imageProxy.toBitmap()
                            val rotated = rotateBitmap(bitmap, imageProxy.imageInfo.rotationDegrees, true)
                            val edgeBitmap = applySobelEdgeDetection(rotated, 480)
                            lifecycleScope.launch(Dispatchers.Main) {
                                if (isEdgeDetectionActive) {
                                    b.ivGrayOverlay.setImageBitmap(edgeBitmap)
                                }
                            }
                        }
                        imageProxy.close()
                    }
                }

            val selector = CameraSelector.Builder().requireLensFacing(lensFacing).build()
            try {
                cameraProvider.unbindAll()
                val camera = b.viewFinder.viewPort?.let {
                    cameraProvider.bindToLifecycle(
                        this,
                        selector,
                        UseCaseGroup.Builder()
                            .addUseCase(preview)
                            .addUseCase(imageCapture!!)
                            .addUseCase(imageAnalysis!!)
                            .setViewPort(it)
                            .build()
                    )
                } ?: cameraProvider.bindToLifecycle(this, selector, preview, imageCapture, imageAnalysis)

                cameraControl = camera.cameraControl
                isTorchOn = false
            } catch (e: Exception) {
                Toast.makeText(this, "Gagal memulai kamera: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }, ContextCompat.getMainExecutor(this))
    }

    private fun rotateBitmap(bitmap: Bitmap, degrees: Int, isLivePreview: Boolean): Bitmap {
        val matrix = Matrix().apply {
            if (degrees != 0) postRotate(degrees.toFloat())
            if (isLivePreview && lensFacing == CameraSelector.LENS_FACING_FRONT) {
                postScale(-1f, 1f, bitmap.width / 2f, bitmap.height / 2f)
            }
        }
        return if (matrix.isIdentity) bitmap else Bitmap.createBitmap(
            bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true
        )
    }

    private fun cropTo43(bitmap: Bitmap): Bitmap {
        val targetRatio = 4.0 / 3.0
        val currentRatio = bitmap.width.toDouble() / bitmap.height.toDouble()
        val newWidth: Int
        val newHeight: Int

        if (currentRatio > targetRatio) {
            newHeight = bitmap.height
            newWidth = (newHeight * targetRatio).toInt()
        } else {
            newWidth = bitmap.width
            newHeight = (newWidth / targetRatio).toInt()
        }

        val x = (bitmap.width - newWidth) / 2
        val y = (bitmap.height - newHeight) / 2
        return if (x == 0 && y == 0 && newWidth == bitmap.width && newHeight == bitmap.height) {
            bitmap
        } else {
            Bitmap.createBitmap(bitmap, x, y, newWidth, newHeight)
        }
    }

    private fun applySobelEdgeDetection(bitmap: Bitmap, targetWidth: Int): Bitmap {
        val targetHeight = (bitmap.height * (targetWidth.toFloat() / bitmap.width)).toInt()
        val scaled = if (bitmap.width <= targetWidth && bitmap.height <= targetHeight) {
            bitmap
        } else {
            bitmap.scale(targetWidth, targetHeight, false)
        }

        val mat = Mat().also { Utils.bitmapToMat(scaled, it) }
        val gray = Mat().also { Imgproc.cvtColor(mat, it, Imgproc.COLOR_RGBA2GRAY) }
        val gradX = Mat()
        val gradY = Mat()
        val absGradX = Mat()
        val absGradY = Mat()
        val sobelMat = Mat()

        // Hitung gradien Sobel horizontal (dx=1, dy=0) dan vertikal (dx=0, dy=1)
        Imgproc.Sobel(gray, gradX, CvType.CV_16S, 1, 0)
        Imgproc.Sobel(gray, gradY, CvType.CV_16S, 0, 1)

        // Konversi kembali ke 8-bit absolut
        Core.convertScaleAbs(gradX, absGradX)
        Core.convertScaleAbs(gradY, absGradY)

        // Gabungkan gradien X dan Y: 0.5 * absGradX + 0.5 * absGrady
        Core.addWeighted(absGradX, 0.5, absGradY, 0.5, 0.0, sobelMat)

        val resultMat = Mat().also { Imgproc.cvtColor(sobelMat, it, Imgproc.COLOR_GRAY2RGBA) }
        val resultBitmap = createBitmap(scaled.width, scaled.height, Bitmap.Config.ARGB_8888)
        Utils.matToBitmap(resultMat, resultBitmap)

        mat.release()
        gray.release()
        gradX.release()
        gradY.release()
        absGradX.release()
        absGradY.release()
        sobelMat.release()
        resultMat.release()

        return resultBitmap
    }

    private fun takePhoto() {
        val capture = imageCapture ?: return
        b.btnPhoto.isEnabled = false

        if (isEdgeDetectionActive) {
            capture.takePicture(
                ContextCompat.getMainExecutor(this),
                object : ImageCapture.OnImageCapturedCallback() {
                    override fun onError(exc: ImageCaptureException) {
                        b.btnPhoto.isEnabled = true
                        Toast.makeText(baseContext, "Gagal mengambil foto: ${exc.message}", Toast.LENGTH_SHORT).show()
                    }

                    override fun onCaptureSuccess(proxy: ImageProxy) {
                        lifecycleScope.launch(Dispatchers.IO) {
                            val bitmap = proxy.toBitmap()
                            val rotated = rotateBitmap(bitmap, proxy.imageInfo.rotationDegrees, false)
                            val squared = cropTo43(rotated)
                            val edgeBitmap = applySobelEdgeDetection(squared, rotated.width)
                            proxy.close()

                            val savedUri = saveBitmapToMediaStore(edgeBitmap)
                            withContext(Dispatchers.Main) {
                                b.btnPhoto.isEnabled = true
                                if (savedUri != null) {
                                    kembaliDenganHasilFoto(savedUri, "Kamera OpenCV (Sobel Edge Detection)")
                                }
                            }
                        }
                    }
                }
            )
        } else {
            val name = "UlasanCamX-${SimpleDateFormat("yyyyMMddHHmmssSSS", Locale.US).format(Date())}"
            val cv = contentValuesOf(
                MediaStore.MediaColumns.DISPLAY_NAME to name,
                MediaStore.MediaColumns.MIME_TYPE to "image/jpeg",
                MediaStore.Images.Media.RELATIVE_PATH to "Pictures/GriyaRias"
            )
            capture.takePicture(
                ImageCapture.OutputFileOptions.Builder(
                    contentResolver,
                    MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                    cv
                ).build(),
                ContextCompat.getMainExecutor(this),
                object : ImageCapture.OnImageSavedCallback {
                    override fun onError(exc: ImageCaptureException) {
                        b.btnPhoto.isEnabled = true
                        Toast.makeText(baseContext, "Gagal mengambil foto: ${exc.message}", Toast.LENGTH_SHORT).show()
                    }

                    override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                        b.btnPhoto.isEnabled = true
                        val uri = output.savedUri
                        if (uri != null) {
                            kembaliDenganHasilFoto(uri, "Kamera CameraX (Normal)")
                        }
                    }
                }
            )
        }
    }

    private suspend fun saveBitmapToMediaStore(bitmap: Bitmap): Uri? {
        val name = "UlasanOpenCV-${SimpleDateFormat("yyyyMMddHHmmssSSS", Locale.US).format(Date())}"
        val cv = contentValuesOf(
            MediaStore.MediaColumns.DISPLAY_NAME to name,
            MediaStore.MediaColumns.MIME_TYPE to "image/jpeg",
            MediaStore.Images.Media.RELATIVE_PATH to "Pictures/GriyaRias"
        )
        val uri = contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, cv)
        if (uri != null) {
            try {
                contentResolver.openOutputStream(uri)?.use {
                    bitmap.compress(Bitmap.CompressFormat.JPEG, 100, it)
                }
                withContext(Dispatchers.Main) {
                    Toast.makeText(baseContext, "Foto OpenCV berhasil diambil!", Toast.LENGTH_SHORT).show()
                }
                return uri
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    Toast.makeText(baseContext, "Gagal menyimpan foto: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }
        return null
    }

    private fun kembaliDenganHasilFoto(uri: Uri, modeLabel: String) {
        val resultIntent = Intent().apply {
            putExtra("EXTRA_PHOTO_URI", uri.toString())
            putExtra("EXTRA_CAMERA_MODE", modeLabel)
        }
        setResult(RESULT_OK, resultIntent)
        finish()
    }
}