package car.parts.chozuba.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ProductImageDto(
    val id: String,

    @SerialName("product_id")
    val productId: String,

    @SerialName("storage_path")
    val storagePath: String,

    @SerialName("alt_text")
    val altText: String? = null,

    @SerialName("sort_order")
    val sortOrder: Int,

    @SerialName("created_at")
    val createdAt: String? = null
)
