package wardhani.galuh.project_griyarias.util

import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec

object AesEncryptionHelper {

    private const val TRANSFORMATION = "AES/CBC/PKCS5Padding"
    private const val ALGORITHM = "AES"
    private const val PREFIX = "ENC:"
    private const val IV_LENGTH = 16
    private const val MASTER_SECRET = "GriyaRiasEllyJR_MasterAES_2026"

    private fun getSecretKey(): SecretKeySpec {
        val digest = MessageDigest.getInstance("SHA-256")
        val keyBytes = digest.digest(MASTER_SECRET.toByteArray(Charsets.UTF_8))
        return SecretKeySpec(keyBytes, ALGORITHM)
    }

    /**
     * Mengenkripsi teks deskripsi menjadi format "ENC:<Base64(IV + CipherText)>" sebelum disimpan ke MySQL
     */
    fun encryptForMaster(plainText: String?): String? {
        if (plainText.isNullOrBlank()) return plainText
        if (plainText.startsWith(PREFIX)) return plainText

        return try {
            val iv = ByteArray(IV_LENGTH)
            SecureRandom().nextBytes(iv)
            val ivSpec = IvParameterSpec(iv)

            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, getSecretKey(), ivSpec)

            val encryptedBytes = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))
            val combined = ByteArray(iv.size + encryptedBytes.size)
            System.arraycopy(iv, 0, combined, 0, iv.size)
            System.arraycopy(encryptedBytes, 0, combined, iv.size, encryptedBytes.size)

            val encoded = Base64.encodeToString(combined, Base64.NO_WRAP)
            "$PREFIX$encoded"
        } catch (e: Exception) {
            e.printStackTrace()
            plainText
        }
    }

    /**
     * Mendekripsi teks berawalan "ENC:" dari MySQL kembali menjadi teks normal untuk Admin & Client.
     * Jika data lama di database belum terenkripsi (tidak berawalan "ENC:"), teks tetap dikembalikan apa adanya.
     */
    fun decryptFromMaster(cipherText: String?): String? {
        if (cipherText.isNullOrBlank()) return cipherText
        if (!cipherText.startsWith(PREFIX)) return cipherText

        return try {
            val rawBase64 = cipherText.removePrefix(PREFIX)
            val combined = Base64.decode(rawBase64, Base64.DEFAULT)

            if (combined.size <= IV_LENGTH) return cipherText

            val iv = combined.copyOfRange(0, IV_LENGTH)
            val encryptedBytes = combined.copyOfRange(IV_LENGTH, combined.size)

            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, getSecretKey(), IvParameterSpec(iv))

            val decryptedBytes = cipher.doFinal(encryptedBytes)
            String(decryptedBytes, Charsets.UTF_8)
        } catch (e: Exception) {
            e.printStackTrace()
            cipherText
        }
    }
}