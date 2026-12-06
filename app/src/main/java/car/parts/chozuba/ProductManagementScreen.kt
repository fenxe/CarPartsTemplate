
package car.parts.chozuba

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import car.parts.chozuba.data.CatalogRepository
import car.parts.chozuba.data.model.CategoryDto
import car.parts.chozuba.data.model.CreateProductDto
import car.parts.chozuba.data.model.ProductDto
import car.parts.chozuba.utils.ImageCompressor
import coil3.compose.AsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun ProductManagementScreen(
    currencyText: String,
    onBack: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    var selectedImageUri by remember {
        mutableStateOf<Uri?>(null)
    }

    var existingImagePath by remember {
        mutableStateOf<String?>(null)
    }

    var existingImageId by remember {
        mutableStateOf<String?>(null)
    }

    var existingImageUrl by remember {
        mutableStateOf<String?>(null)
    }

    var showDeleteImageDialog by remember {
        mutableStateOf(false)
    }

    var isDeletingImage by remember {
        mutableStateOf(false)
    }

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        selectedImageUri = uri
    }

    fun getImageBytes(uri: Uri): ByteArray {
        return ImageCompressor.compress(
            context = context,
            uri = uri,
            maxSizeBytes = 200 * 1024,
            maxDimension = 1200
        )
    }

    val background = Color(0xFF121212)
    val orange = Color(0xFFFF8A00)
    val textPrimary = Color(0xFFF5F5F5)
    val textSecondary = Color(0xFFAAAAAA)

    var products by remember {
        mutableStateOf<List<ProductDto>>(emptyList())
    }

    var categories by remember {
        mutableStateOf<List<CategoryDto>>(emptyList())
    }

    var productName by remember { mutableStateOf("") }
    var partNumber by remember { mutableStateOf("") }
    var brand by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var price by remember { mutableStateOf("") }
    var quantity by remember { mutableStateOf("0") }
    var lowStockThreshold by remember { mutableStateOf("5") }
    var formError by remember {
        mutableStateOf<String?>(null)
    }

    var isSaving by remember {
        mutableStateOf(false)
    }

    var saveSuccess by remember {
        mutableStateOf<String?>(null)
    }

    var selectedCategoryId by remember {
        mutableStateOf("")
    }

    var isProductActive by remember {
        mutableStateOf(true)
    }

    var showAddProductForm by remember {
        mutableStateOf(false)
    }

    var editingProduct by remember {
        mutableStateOf<ProductDto?>(null)
    }

    val isEditMode = editingProduct != null

    var productToDelete by remember {
        mutableStateOf<ProductDto?>(null)
    }

    var isDeleting by remember {
        mutableStateOf(false)
    }

    var isLoading by remember {
        mutableStateOf(true)
    }

    var error by remember {
        mutableStateOf<String?>(null)
    }

    BackHandler(
        enabled = showAddProductForm
    ) {
        showAddProductForm = false
        editingProduct = null
        selectedImageUri = null
        existingImagePath = null
        existingImageUrl = null
        existingImageId = null
        formError = null
        saveSuccess = null
    }

    LaunchedEffect(Unit) {
        try {
            isLoading = true
            error = null

            products = withContext(Dispatchers.IO) {
                CatalogRepository.getProducts()
            }

            categories = withContext(Dispatchers.IO) {
                CatalogRepository.getCategories()
            }
        } catch (e: Exception) {
            error = getFriendlyAdminError(e)
        } finally {
            isLoading = false
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(background)
            .padding(24.dp)
    ) {

        //adding

        if (showAddProductForm) {

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(background)
                    .verticalScroll(rememberScrollState())
            ) {
                TextButton(
                    onClick = {
                        showAddProductForm = false
                        editingProduct = null
                        selectedImageUri = null
                        existingImagePath = null
                        existingImageUrl = null
                        existingImageId = null
                        formError = null
                        saveSuccess = null
                    }
                ) {
                    Text(
                        "◀ Back to Products",
                        color = orange
                    )
                }

                Text(
                    text = if (isEditMode) "EDIT PRODUCT" else "ADD NEW PRODUCT",
                    color = textPrimary,
                    fontSize = 22.sp
                )

                Spacer(modifier = Modifier.height(20.dp))

                OutlinedTextField(
                    value = productName,
                    onValueChange = { productName = it },
                    label = { Text("Product Name *") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = partNumber,
                    onValueChange = { partNumber = it },
                    label = { Text("Part Number (Optional)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = brand,
                    onValueChange = { brand = it },
                    label = { Text("Brand (Optional)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description (Optional)") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 3
                )

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = price,
                    onValueChange = { price = it },
                    label = { Text("Price *") },
                    prefix = { Text (currencyText) },
                    modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Decimal
                    ),
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = quantity,
                    onValueChange = { quantity = it },
                    label = { Text("Stock Quantity *") },
                    modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number
                    ),
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = lowStockThreshold,
                    onValueChange = {
                        if (it.all { char -> char.isDigit() }) {
                            lowStockThreshold = it
                        }
                    },
                    label = { Text("Low Stock Threshold *") },
                    supportingText = {
                        Text("Alert when stock reaches this quantity.")
                    },
                    modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number
                    ),
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(16.dp))

                var categoryMenuExpanded by remember {
                    mutableStateOf(false)
                }

                val selectedCategory = categories.find {
                    it.id == selectedCategoryId
                }

                ExposedDropdownMenuBox(
                    expanded = categoryMenuExpanded,
                    onExpandedChange = {
                        categoryMenuExpanded = !categoryMenuExpanded
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = selectedCategory?.name ?: "",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Category *") },
                        placeholder = { Text("Select a category") },
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(
                                expanded = categoryMenuExpanded
                            )
                        },
                        modifier = Modifier
                            .menuAnchor(
                                type = ExposedDropdownMenuAnchorType.PrimaryNotEditable,
                                enabled = true
                            )
                            .fillMaxWidth()
                    )

                    ExposedDropdownMenu(
                        expanded = categoryMenuExpanded,
                        onDismissRequest = {
                            categoryMenuExpanded = false
                        }
                    ) {
                        categories.forEach { category ->
                            DropdownMenuItem(
                                text = {
                                    Text(category.name)
                                },
                                onClick = {
                                    selectedCategoryId = category.id
                                    categoryMenuExpanded = false
                                }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = isProductActive,
                        onCheckedChange = {
                            isProductActive = it
                        }
                    )

                    Text(
                        "Active Product (Show in storefront)",
                        color = textPrimary
                    )
                }

                // Product image selection

                Text(
                    text = "PRODUCT IMAGE",
                    color = textPrimary,
                    fontSize = 14.sp
                )

                Spacer(modifier = Modifier.height(8.dp))

                Button(
                    onClick = {
                        imagePickerLauncher.launch("image/*")
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF30313A)
                    )
                ) {
                    Text(
                        text = if (selectedImageUri != null) {
                            "Change Selected Image"
                        } else {
                            "Choose Product Image"
                        },
                        color = Color.White
                    )
                }

                selectedImageUri?.let { imageUri ->

                    Spacer(modifier = Modifier.height(12.dp))

                    AsyncImage(
                        model = imageUri,
                        contentDescription = "Selected product image",
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                }

                if (selectedImageUri == null) {
                    existingImageUrl?.let { imageUrl ->

                        Spacer(modifier = Modifier.height(12.dp))

                        AsyncImage(
                            model = imageUrl,
                            contentDescription = "Existing product image",
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(180.dp)
                                .clip(RoundedCornerShape(12.dp))
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        OutlinedButton(
                            onClick = {
                                showDeleteImageDialog = true
                            },
                            modifier = Modifier.fillMaxWidth(),
                            enabled = !isDeletingImage
                        ) {
                            Text(
                                "🗑️ Remove Existing Picture",
                                color = Color(0xFFFF7777)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                saveSuccess?.let { message ->
                    Text(
                        text = message,
                        color = Color(0xFF4CAF50),
                        fontSize = 14.sp
                    )

                    Spacer(modifier = Modifier.height(8.dp))
                }

                formError?.let { message ->
                    Text(
                        text = message,
                        color = Color(0xFFFF5252),
                        fontSize = 13.sp
                    )

                    Spacer(modifier = Modifier.height(8.dp))
                }

                Button(
                    enabled = !isSaving,
                    onClick = {
                        formError = null
                        saveSuccess = null

                        when {
                            productName.isBlank() ->
                                formError = "Please enter a product name."

                            selectedCategoryId.isBlank() ->
                                formError = "Please select a category."

                            price.toDoubleOrNull() == null || price.toDouble() <= 0 ->
                                formError = "Please enter a valid price greater than zero."

                            quantity.toIntOrNull() == null || quantity.toInt() < 0 ->
                                formError = "Please enter a valid stock quantity."

                            lowStockThreshold.toIntOrNull() == null ||
                                    lowStockThreshold.toInt() < 0 ->
                                formError = "Please enter a valid low-stock threshold."

                            // saving

                            else -> {
                                scope.launch {
                                    isSaving = true
                                    formError = null
                                    saveSuccess = null

                                    try {
                                        val newProduct = CreateProductDto(
                                            name = productName.trim(),
                                            categoryId = selectedCategoryId,
                                            partNumber = partNumber.trim().ifBlank { null },
                                            brand = brand.trim().ifBlank { null },
                                            description = description.trim().ifBlank { null },
                                            price = price.trim().toDouble(),
                                            quantity = quantity.trim().toInt(),
                                            lowStockThreshold = lowStockThreshold.trim().toInt(),
                                            isActive = isProductActive
                                        )


                                        val productBeingEdited = editingProduct

// Save the product first and obtain its ID.
                                        val savedProduct = withContext(Dispatchers.IO) {
                                            if (productBeingEdited != null) {
                                                CatalogRepository.updateProduct(
                                                    productId = productBeingEdited.id,
                                                    product = newProduct
                                                )
                                                productBeingEdited
                                            } else {
                                                CatalogRepository.addProduct(newProduct)
                                            }
                                        }


// Upload or replace the product image.
                                        selectedImageUri?.let { imageUri ->

                                            // Get the existing image record before uploading.
                                            val oldImage = if (productBeingEdited != null) {
                                                withContext(Dispatchers.IO) {
                                                    CatalogRepository.getProductImage(savedProduct.id)
                                                }
                                            } else {
                                                null
                                            }

                                            // Compress the selected image.
                                            val imageBytes = withContext(Dispatchers.IO) {
                                                getImageBytes(imageUri)
                                            }

                                            // Upload the new image.
                                            val newStoragePath = withContext(Dispatchers.IO) {
                                                CatalogRepository.uploadProductImage(
                                                    productId = savedProduct.id,
                                                    imageBytes = imageBytes
                                                )
                                            }

                                            // Update the existing database record or insert a new one.
                                            withContext(Dispatchers.IO) {
                                                if (oldImage != null) {
                                                    CatalogRepository.updateProductImageRecord(
                                                        imageId = oldImage.id,
                                                        productId = savedProduct.id,
                                                        storagePath = newStoragePath
                                                    )
                                                } else {
                                                    CatalogRepository.saveProductImageRecord(
                                                        productId = savedProduct.id,
                                                        storagePath = newStoragePath
                                                    )
                                                }
                                            }

                                            // Delete the previous Storage file after the database update succeeds.
                                            oldImage?.storagePath?.let { oldPath ->
                                                if (oldPath != newStoragePath) {
                                                    withContext(Dispatchers.IO) {
                                                        CatalogRepository.deleteProductImageFile(oldPath)
                                                    }
                                                }
                                            }
                                        }


// Refresh the product list.
                                        products = withContext(Dispatchers.IO) {
                                            CatalogRepository.getProducts()
                                        }

                                        saveSuccess = if (productBeingEdited != null) {
                                            "Product updated successfully!"
                                        } else {
                                            "Product added successfully!"
                                        }

// Clear the form.
                                        productName = ""
                                        partNumber = ""
                                        brand = ""
                                        description = ""
                                        price = ""
                                        quantity = "0"
                                        lowStockThreshold = "5"
                                        selectedCategoryId = ""
                                        isProductActive = true
                                        selectedImageUri = null
                                        existingImagePath = null
                                        existingImageUrl = null
                                        existingImageId = null
                                        editingProduct = null

                                    } catch (e: Exception) {
                                        formError = getFriendlyAdminError(e)
                                    } finally {
                                        isSaving = false
                                    }
                                }
                            }

                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = orange
                    )
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = Color.White,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text(if (isEditMode) "Update Product" else "Save Product")                    }
                }
            }
        }


        TextButton(onClick = onBack) {
            Text(
                "◀ Back to Dashboard",
                color = orange
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "PRODUCT MANAGEMENT",
            color = textPrimary,
            fontSize = 22.sp
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = "${products.size} products in your catalog",
            color = textSecondary,
            fontSize = 14.sp
        )

        Spacer(modifier = Modifier.height(16.dp))

        Button(
            onClick = {
                showAddProductForm = true
            },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(
                containerColor = orange
            ),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text(
                text = "+ Add New Product",
                color = Color.White
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        when {
            isLoading -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = orange)
                }
            }

            error != null -> {
                Text(
                    text = error ?: "Something went wrong.",
                    color = Color.Red
                )
            }

            products.isEmpty() -> {
                Text(
                    text = "No products found.",
                    color = textSecondary
                )
            }

            else -> {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    items(
                        items = products,
                        key = { it.id }
                    ) { product ->

                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            color = Color(0xFF202127),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp)
                            ) {
                                Text(
                                    text = product.name,
                                    color = textPrimary,
                                    fontSize = 17.sp
                                )

                                Spacer(modifier = Modifier.height(6.dp))

                                Text(
                                    text = "Part No: ${product.partNumber?.takeIf { it.isNotBlank() } ?: "Not provided"}",
                                    color = textSecondary,
                                    fontSize = 13.sp
                                )

                                Text(
                                    text = "Brand: ${product.brand ?: "N/A"}",
                                    color = textSecondary,
                                    fontSize = 13.sp
                                )

                                Spacer(modifier = Modifier.height(10.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "$currencyText${product.price}",
                                        color = orange,
                                        fontSize = 16.sp
                                    )

                                    Text(
                                        text = "Stock: ${product.quantity}",
                                        color = textPrimary,
                                        fontSize = 14.sp
                                    )
                                }

                                Spacer(modifier = Modifier.height(8.dp))

                                Text(
                                    text = if (product.isActive) "Active" else "Inactive",
                                    color = if (product.isActive) Color(0xFF4CAF50) else Color.Red,
                                    fontSize = 12.sp
                                )

                                Spacer(modifier = Modifier.height(12.dp))

                                Button(
                                    onClick = {
                                        editingProduct = product

                                        // Clear any previously selected image.
                                        selectedImageUri = null
                                        existingImagePath = null
                                        existingImageUrl = null
                                        existingImageId = null

                                        // Load the product's existing image.
                                        scope.launch {
                                            try {
                                                val image = withContext(Dispatchers.IO) {
                                                    CatalogRepository.getProductImage(product.id)
                                                }

                                                existingImageId = image?.id
                                                existingImagePath = image?.storagePath
                                                existingImageUrl = image?.storagePath?.let {
                                                    CatalogRepository.getPublicImageUrl(it)
                                                }
                                            } catch (e: Exception) {
                                                formError = getFriendlyAdminError(e)                                            }
                                        }

                                        productName = product.name
                                        partNumber = product.partNumber ?: ""
                                        brand = product.brand ?: ""
                                        description = product.description ?: ""
                                        price = product.price.toString()
                                        quantity = product.quantity.toString()
                                        lowStockThreshold = product.lowStockThreshold.toString()
                                        selectedCategoryId = product.categoryId
                                        isProductActive = product.isActive

                                        formError = null
                                        saveSuccess = null
                                        showAddProductForm = true
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color(0xFF30313A)
                                    ),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text(
                                        text = "Edit Product",
                                        color = Color.White
                                    )
                                }

                                Spacer(modifier = Modifier.height(8.dp))

                                Button(
                                    onClick = {
                                        productToDelete = product
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color(0xFF8B2525)
                                    ),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text(
                                        text = "Delete Product",
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

// delete and its confirmation
    if (productToDelete != null) {
        AlertDialog(
            onDismissRequest = {
                productToDelete = null
            },
            title = {
                Text("Delete Product?")
            },
            text = {
                Text(
                    "Are you sure you want to delete " +
                            "\"${productToDelete?.name}\"? " +
                            "This action cannot be undone."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val product = productToDelete

                        if (product != null) {
                            scope.launch {
                                isDeleting = true

                                try {
                                    withContext(Dispatchers.IO) {
                                        CatalogRepository.deleteProduct(product.id)
                                    }

                                    products = withContext(Dispatchers.IO) {
                                        CatalogRepository.getProducts()
                                    }

                                    productToDelete = null

                                } catch (e: Exception) {
                                    formError = getFriendlyAdminError(e)
                                } finally {
                                    isDeleting = false
                                }
                            }
                        }
                    },
                    enabled = !isDeleting
                ) {
                    Text(
                        text = if (isDeleting) "Deleting..." else "Delete",
                        color = Color.Red
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        productToDelete = null
                    },
                    enabled = !isDeleting
                ) {
                    Text("Cancel")
                }
            }
        )
    }

    // delete existing image
    if (showDeleteImageDialog) {
        AlertDialog(
            onDismissRequest = {
                if (!isDeletingImage) {
                    showDeleteImageDialog = false
                }
            },
            title = {
                Text("Remove Product Picture?")
            },
            text = {
                Text(
                    "Are you sure you want to permanently remove this product picture?"
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val imageId = existingImageId
                        val storagePath = existingImagePath

                        if (imageId != null && storagePath != null) {
                            scope.launch {
                                isDeletingImage = true

                                try {
                                    withContext(Dispatchers.IO) {
                                        CatalogRepository.deleteProductImage(
                                            imageId = imageId,
                                            storagePath = storagePath
                                        )
                                    }

                                    existingImageId = null
                                    existingImagePath = null
                                    existingImageUrl = null

                                    showDeleteImageDialog = false
                                    saveSuccess = "Product picture removed successfully!"

                                } catch (e: Exception) {
                                    formError = getFriendlyAdminError(e)

                                    showDeleteImageDialog = false
                                } finally {
                                    isDeletingImage = false
                                }
                            }
                        } else {
                            formError = "Unable to find the existing product picture."
                            showDeleteImageDialog = false
                        }
                    },
                    enabled = !isDeletingImage
                ) {
                    Text(
                        if (isDeletingImage) "Removing..." else "Remove",
                        color = Color(0xFFFF7777)
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        if (!isDeletingImage) {
                            showDeleteImageDialog = false
                        }
                    },
                    enabled = !isDeletingImage
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}

