package wardhani.galuh.project_griyarias.data

import com.google.gson.annotations.SerializedName
import wardhani.galuh.project_griyarias.util.AesEncryptionHelper

data class Paket(
    val id: Long? = null,
    @SerializedName("nama_paket") val namaPaket: String,
    val kategori: String = "",
    val harga: Long,
    val deskripsi: String? = null,
    val status: String = "Aktif",
    @SerializedName("kategori_paket_id") val kategoriPaketId: Long? = null,
    val foto: String? = null
) {
    fun withResolvedKategoriId(): Paket {
        val resolvedId = kategoriPaketId ?: mapKategoriToId(kategori)
        return copy(kategoriPaketId = resolvedId)
    }

    companion object {
        fun mapKategoriToId(kategori: String): Long {
            val text = kategori.trim().lowercase()
            return when {
                text.contains("wisuda") -> 2L
                text.contains("lamaran") -> 3L
                text.contains("wedding") || text.contains("nikah") || text.contains("outdoor") || text.contains("event") -> 4L
                text.contains("siraman") || text.contains("pengajian") || text.contains("carnaval") || text.contains("karnaval") -> 1L
                else -> 1L
            }
        }

        fun mapIdToKategori(id: Long?): String = when (id) {
            1L -> "Siraman & Carnaval"
            2L -> "Rias Wisuda"
            3L -> "Paket Lamaran"
            4L -> "Wedding & Event"
            else -> "Umum"
        }
    }
}

data class PaketPage(
    @SerializedName("current_page") val currentPage: Int = 1,
    val data: List<Paket> = emptyList(),
    @SerializedName("last_page") val lastPage: Int = 1,
    val total: Int = 0
)

data class PaketListResponse(
    val success: Boolean,
    val data: PaketPage? = null
) {
    val listPaket: List<Paket>
        get() = (data?.data ?: emptyList()).map { item ->
            @Suppress("USELESS_ELVIS")
            val safeKategori = (item.kategori ?: "").ifBlank {
                Paket.mapIdToKategori(item.kategoriPaketId)
            }
            val decryptedDeskripsi = AesEncryptionHelper.decryptFromMaster(item.deskripsi)
            item.copy(kategori = safeKategori, deskripsi = decryptedDeskripsi)
        }
}

data class PaketResponse(
    val success: Boolean,
    val message: String? = null,
    val data: Paket? = null
)