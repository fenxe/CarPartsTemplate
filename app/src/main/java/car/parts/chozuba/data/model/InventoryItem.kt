package car.parts.chozuba.data.model

data class InventoryItem(
    val productId: String,
    val productName: String,
    val partNumber: String?,
    val brand: String?,
    val quantity: Int,
    val lowStockThreshold: Int,
    val price: Double,
    val categoryName: String
)