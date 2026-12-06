package car.parts.chozuba.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class StockMovementDto(
    val id: String,

    @SerialName("product_id")
    val productId: String,

    @SerialName("quantity_change")
    val quantityChange: Int,

    val reason: String? = null,

    @SerialName("created_by")
    val createdBy: String? = null,

    @SerialName("created_at")
    val createdAt: String
)