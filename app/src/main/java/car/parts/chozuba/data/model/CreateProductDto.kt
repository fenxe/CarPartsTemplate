
package car.parts.chozuba.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class CreateProductDto(
    val name: String,
    @SerialName("category_id")
    val categoryId: String,
    @SerialName("part_number")
    val partNumber: String? = null,
    val brand: String? = null,
    val description: String? = null,
    val price: Double,
    val quantity: Int,
    @SerialName("low_stock_threshold")
    val lowStockThreshold: Int = 5,
    @SerialName("is_active")
    val isActive: Boolean = true
)
