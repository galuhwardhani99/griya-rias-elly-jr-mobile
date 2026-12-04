package wardhani.galuh.project_griyarias.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class GaleriModel(
    @SerialName("id")
    val id: Long? = null,

    @SerialName("image_url")
    val imageUrl: String? = "",

    @SerialName("created_at")
    val createdAt: String? = null
)

@Serializable
data class GaleriInsertRequest(
    @SerialName("image_url")
    val imageUrl: String
)