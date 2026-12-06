package car.parts.chozuba.data.model

data class StockMovementItem(
    val id: String,
    val productName: String,
    val quantityChange: Int,
    val reason: String?,
    val createdAt: String
)