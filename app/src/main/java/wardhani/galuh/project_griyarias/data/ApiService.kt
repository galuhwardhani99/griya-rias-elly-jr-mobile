package wardhani.galuh.project_griyarias.data

import retrofit2.http.*

data class ReservasiResponse(
    val success: Boolean = false,
    val status: String? = null,
    val message: String? = null,
    val data: Reservasi? = null
)

data class ReservasiListResponse(
    val success: Boolean = false,
    val status: String? = null,
    val message: String? = null,
    val data: List<Reservasi>? = emptyList()
)

interface ApiService {

    // --- PAKET ---
    @GET("pakets")
    suspend fun getPakets(@Query("search") search: String? = null): PaketListResponse

    @POST("pakets")
    suspend fun createPaket(@Body paket: Paket): PaketResponse

    @PUT("pakets/{id}")
    suspend fun updatePaket(@Path("id") id: Long, @Body paket: Paket): PaketResponse

    @DELETE("pakets/{id}")
    suspend fun deletePaket(@Path("id") id: Long): PaketResponse

    // --- RESERVASI ---
    @GET("reservasi")
    suspend fun getReservasi(): ReservasiListResponse

    @POST("reservasi")
    suspend fun createReservasi(@Body reservasi: Reservasi): ReservasiResponse

    @PUT("reservasi/{id}")
    suspend fun updateStatusReservasi(
        @Path("id") id: Long,
        @Body body: Map<String, String>
    ): ReservasiResponse
}