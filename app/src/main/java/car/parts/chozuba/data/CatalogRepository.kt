
package car.parts.chozuba.data

import car.parts.chozuba.data.model.CategoryDto
import car.parts.chozuba.data.model.CategoryWriteDto
import car.parts.chozuba.data.model.CreateProductDto
import car.parts.chozuba.data.model.CreateProductImageDto
import car.parts.chozuba.data.model.CreateStockMovementDto
import car.parts.chozuba.data.model.InventoryItem
import car.parts.chozuba.data.model.ProductDto
import car.parts.chozuba.data.model.ProductIdDto
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Columns
import car.parts.chozuba.data.model.ProductImageDto
import car.parts.chozuba.data.model.StockMovementDto
import car.parts.chozuba.data.model.StockMovementItem
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import io.github.jan.supabase.storage.storage

object CatalogRepository {

    suspend fun getProducts(): List<ProductDto> {
        return SupabaseProvider.client
            .from("products")
            .select(
                columns = Columns.list(
                    "id",
                    "category_id",
                    "name",
                    "part_number",
                    "brand",
                    "description",
                    "price",
                    "quantity",
                    "low_stock_threshold",
                    "is_active"
                )
            )
            .decodeList<ProductDto>()
    }

    suspend fun getCategories(): List<CategoryDto> {
        return SupabaseProvider.client
            .from("categories")
            .select(
                columns = Columns.list(
                    "id",
                    "name",
                    "slug"
                )
            )
            .decodeList<CategoryDto>()
    }

    suspend fun addCategory(category: CategoryWriteDto) {
        SupabaseProvider.client
            .from("categories")
            .insert(category)
    }

    suspend fun updateCategory(
        categoryId: String,
        category: CategoryWriteDto
    ) {
        SupabaseProvider.client
            .from("categories")
            .update(category) {
                filter {
                    eq("id", categoryId)
                }
            }
    }

    suspend fun deleteCategory(categoryId: String) {
        SupabaseProvider.client
            .from("categories")
            .delete {
                filter {
                    eq("id", categoryId)
                }
            }
    }

    suspend fun getCategoryProductCount(categoryId: String): Int {
        return SupabaseProvider.client
            .from("products")
            .select(columns = Columns.list("id")) {
                filter {
                    eq("category_id", categoryId)
                }
            }
            .decodeList<ProductIdDto>()
            .size
    }

    suspend fun getProductImages(): List<ProductImageDto> {
        return SupabaseProvider.client
            .from("product_images")
            .select(
                columns = Columns.list(
                    "id",
                    "product_id",
                    "storage_path",
                    "alt_text",
                    "sort_order",
                    "created_at"
                )
            )
            .decodeList<ProductImageDto>()
    }

    suspend fun getProductImage(
        productId: String
    ): ProductImageDto? {
        return SupabaseProvider.client
            .from("product_images")
            .select(
                columns = Columns.list(
                    "id",
                    "product_id",
                    "storage_path",
                    "alt_text",
                    "sort_order",
                    "created_at"
                )
            ) {
                filter {
                    eq("product_id", productId)
                }
                order(
                    "created_at",
                    io.github.jan.supabase.postgrest.query.Order.DESCENDING
                )
            }
            .decodeList<ProductImageDto>()
            .firstOrNull()
    }



    suspend fun addProduct(product: CreateProductDto): ProductDto {
        return SupabaseProvider.client
            .from("products")
            .insert(product) {
                select()
            }
            .decodeSingle<ProductDto>()
    }

    suspend fun updateProduct(
        productId: String,
        product: CreateProductDto
    ) {
        SupabaseProvider.client
            .from("products")
            .update(product) {
                filter {
                    eq("id", productId)
                }
            }
    }

    suspend fun deleteProduct(productId: String) {
        SupabaseProvider.client
            .from("products")
            .delete {
                filter {
                    eq("id", productId)
                }
            }
    }

    fun getPublicImageUrl(storagePath: String): String {
        return SupabaseProvider.client
            .storage
            .from("product-images")
            .publicUrl(storagePath)
    }

    suspend fun uploadProductImage(
        productId: String,
        imageBytes: ByteArray
    ): String {

        val storagePath = "products/$productId/${System.currentTimeMillis()}.webp"

        SupabaseProvider.client
            .storage
            .from("product-images")
            .upload(storagePath, imageBytes)

        return storagePath
    }


    suspend fun saveProductImageRecord(
        productId: String,
        storagePath: String
    ) {
        SupabaseProvider.client
            .from("product_images")
            .insert(
                CreateProductImageDto(
                    productId = productId,
                    storagePath = storagePath,
                    altText = "Product image",
                    sortOrder = 0
                )
            )
    }


    suspend fun updateProductImageRecord(
        imageId: String,
        productId: String,
        storagePath: String
    ) {
        SupabaseProvider.client
            .from("product_images")
            .update(
                CreateProductImageDto(
                    productId = productId,
                    storagePath = storagePath,
                    altText = "Product image",
                    sortOrder = 0
                )
            ) {
                filter {
                    eq("id", imageId)
                }
            }

        val updatedImage = SupabaseProvider.client
            .from("product_images")
            .select(
                columns = Columns.list(
                    "id",
                    "product_id",
                    "storage_path",
                    "sort_order"
                )
            ) {
                filter {
                    eq("id", imageId)
                    eq("storage_path", storagePath)
                }
            }
            .decodeList<ProductImageDto>()

        if (updatedImage.isEmpty()) {
            throw Exception("Image record was not updated in Supabase.")
        }
    }


    suspend fun deleteProductImageRecord(imageId: String) {
        SupabaseProvider.client
            .from("product_images")
            .delete {
                filter {
                    eq("id", imageId)
                }
            }
    }

    suspend fun deleteProductImageFile(storagePath: String) {
        SupabaseProvider.client
            .storage
            .from("product-images")
            .delete(storagePath)
    }

    suspend fun deleteProductImage(
        imageId: String,
        storagePath: String
    ) {
        // Delete the image file from Supabase Storage.
        deleteProductImageFile(storagePath)

        // Delete its database record.
        deleteProductImageRecord(imageId)
    }


    suspend fun getInventoryItems(): List<InventoryItem> {

        val products = getProducts()
        val categories = getCategories()

        val categoryNames = categories.associate {
            it.id to it.name
        }

        return products.map { product ->
            InventoryItem(
                productId = product.id,
                productName = product.name,
                partNumber = product.partNumber,
                brand = product.brand,
                quantity = product.quantity,
                lowStockThreshold = product.lowStockThreshold,
                price = product.price,
                categoryName = categoryNames[product.categoryId] ?: "Other"
            )
        }
    }

    suspend fun addStockMovement(
        movement: CreateStockMovementDto
    ) {
        SupabaseProvider.client
            .from("stock_movements")
            .insert(movement)
    }

    suspend fun updateProductStock(
        productId: String,
        newQuantity: Int
    ) {
        SupabaseProvider.client
            .from("products")
            .update(
                {
                    set("quantity", newQuantity)
                }
            ) {
                filter {
                    eq("id", productId)
                }
            }
    }

    suspend fun adjustProductStock(
        productId: String,
        quantityChange: Int,
        reason: String?
    ) {
        SupabaseProvider.client
            .postgrest
            .rpc(
                function = "adjust_product_stock",
                parameters = buildJsonObject {
                    put("p_product_id", productId)
                    put("p_quantity_change", quantityChange)
                    put("p_reason", reason)
                }
            )
    }

    suspend fun getStockMovements(): List<StockMovementDto> {
        return SupabaseProvider.client
            .from("stock_movements")
            .select()
            .decodeList<StockMovementDto>()
    }

    suspend fun getStockMovementItems(): List<StockMovementItem> {
        val movements = getStockMovements()
        val products = getProducts().associateBy { it.id }

        return movements.mapNotNull { movement ->
            val product = products[movement.productId]
                ?: return@mapNotNull null

            StockMovementItem(
                id = movement.id,
                productName = product.name,
                quantityChange = movement.quantityChange,
                reason = movement.reason,
                createdAt = movement.createdAt
            )
        }.sortedByDescending { it.createdAt }
    }

}
