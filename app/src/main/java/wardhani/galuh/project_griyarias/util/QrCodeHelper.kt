package wardhani.galuh.project_griyarias.util

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.MultiFormatWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import org.json.JSONObject
import wardhani.galuh.project_griyarias.data.Reservasi
import java.io.File
import java.io.FileOutputStream

object QrCodeHelper {

    fun buildPayloadJson(
        documentId: String,
        kodeReservasi: String,
        namaClient: String,
        nomorHp: String,
        paketLayanan: String,
        sesiWaktu: String,
        tanggalAcara: String,
        jamMulai: String,
        lokasi: String,
        catatan: String,
        statusReservasi: String
    ): String {
        return JSONObject().apply {
            put("app", "GriyaRiasEllyJR")
            put("doc_id", documentId)
            put("kode_reservasi", kodeReservasi)
            put("nama_client", namaClient)
            put("nomor_hp", nomorHp)
            put("paket_layanan", paketLayanan)
            put("sesi_waktu", sesiWaktu)
            put("tanggal_acara", tanggalAcara)
            put("jam_mulai", jamMulai)
            put("lokasi", lokasi)
            put("catatan", catatan)
            put("status_reservasi", statusReservasi)
        }.toString()
    }

    fun buildPayloadFromReservasi(item: Reservasi): String {
        if (!item.qrPayload.isNullOrBlank()) return item.qrPayload
        return buildPayloadJson(
            documentId = item.documentId,
            kodeReservasi = item.kodeReservasi ?: "RSV-${item.documentId.take(6).uppercase()}",
            namaClient = item.namaClient ?: "-",
            nomorHp = item.nomorHp ?: "-",
            paketLayanan = item.paketLayanan ?: "-",
            sesiWaktu = item.sesiWaktu ?: "-",
            tanggalAcara = item.tanggalAcara ?: "-",
            jamMulai = item.jamMulai ?: "-",
            lokasi = item.lokasi ?: "-",
            catatan = item.catatan ?: "-",
            statusReservasi = item.statusReservasi ?: "Pending"
        )
    }

    fun generateQrBitmap(content: String, size: Int = 720): Bitmap? {
        return try {
            val hints = mapOf(
                EncodeHintType.CHARACTER_SET to "UTF-8",
                EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M,
                EncodeHintType.MARGIN to 2
            )
            val bitMatrix = MultiFormatWriter().encode(
                content,
                BarcodeFormat.QR_CODE,
                size,
                size,
                hints
            )
            val width = bitMatrix.width
            val height = bitMatrix.height
            val pixels = IntArray(width * height)
            for (y in 0 until height) {
                val offset = y * width
                for (x in 0 until width) {
                    pixels[offset + x] = if (bitMatrix[x, y]) Color.BLACK else Color.WHITE
                }
            }
            Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).apply {
                setPixels(pixels, 0, width, 0, 0, width, height)
            }
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    fun saveBitmapToGallery(context: Context, bitmap: Bitmap, fileName: String): Boolean {
        return try {
            val cleanName = if (fileName.endsWith(".png")) fileName else "$fileName.png"
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, cleanName)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                    put(
                        MediaStore.Images.Media.RELATIVE_PATH,
                        Environment.DIRECTORY_PICTURES + "/GriyaRias"
                    )
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }

                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                    ?: return false

                resolver.openOutputStream(uri)?.use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                }

                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
                true
            } else {
                @Suppress("DEPRECATION")
                val dir = File(
                    Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES),
                    "GriyaRias"
                )
                if (!dir.exists()) dir.mkdirs()
                val file = File(dir, cleanName)
                FileOutputStream(file).use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                }
                true
            }
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }
}