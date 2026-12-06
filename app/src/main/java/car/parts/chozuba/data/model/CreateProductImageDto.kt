
package car.parts.chozuba.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class CreateProductImageDto(
    @SerialName("product_id")
    val productId: String,

    @SerialName("storage_path")
    val storagePath: String,

    @SerialName("alt_text")
    val altText: String? = "Product image",

    @SerialName("sort_order")
    val sortOrder: Int = 0
)
