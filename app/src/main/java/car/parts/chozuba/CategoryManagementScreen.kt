package car.parts.chozuba

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import car.parts.chozuba.data.CatalogRepository
import car.parts.chozuba.data.model.CategoryDto
import car.parts.chozuba.data.model.CategoryWriteDto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun CategoryManagementScreen(
    onBack: () -> Unit
) {
    val background = Color(0xFF121212)
    val cardDark = Color(0xFF202127)
    val orange = Color(0xFFFF8A00)
    val textPrimary = Color(0xFFF5F5F5)
    val textSecondary = Color(0xFFAAAAAA)

    var categories by remember {
        mutableStateOf<List<CategoryDto>>(emptyList())
    }

    var categoryProductCounts by remember {
        mutableStateOf<Map<String, Int>>(emptyMap())
    }

    var isLoading by remember {
        mutableStateOf(true)
    }

    var error by remember {
        mutableStateOf<String?>(null)
    }

    var showCategoryDialog by remember {
        mutableStateOf(false)
    }

    var categoryName by remember {
        mutableStateOf("")
    }

    var editingCategory by remember {
        mutableStateOf<CategoryDto?>(null)
    }

    var categoryToDelete by remember {
        mutableStateOf<CategoryDto?>(null)
    }

    var isDeleting by remember {
        mutableStateOf(false)
    }

    var isSaving by remember {
        mutableStateOf(false)
    }

    var formError by remember {
        mutableStateOf<String?>(null)
    }

    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        try {
            isLoading = true
            error = null

            categories = withContext(Dispatchers.IO) {
                CatalogRepository.getCategories()
            }
            categoryProductCounts = withContext(Dispatchers.IO) {
                categories.associate { category ->
                    category.id to CatalogRepository.getCategoryProductCount(category.id)
                }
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
        TextButton(onClick = onBack) {
            Text(
                "◀ Back to Dashboard",
                color = orange
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            "CATEGORY MANAGEMENT",
            color = textPrimary,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            "${categories.size} categories",
            color = textSecondary,
            fontSize = 14.sp
        )

        Spacer(modifier = Modifier.height(20.dp))

        Button(
            onClick = {
                categoryName = ""
                formError = null
                showCategoryDialog = true
            },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(
                containerColor = orange
            ),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text(
                "+ Add New Category",
                color = Color.White
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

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
                    error ?: "Something went wrong.",
                    color = Color.Red
                )
            }

            categories.isEmpty() -> {
                Text(
                    "No categories found.",
                    color = textSecondary
                )
            }

            else -> {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(
                        items = categories,
                        key = { it.id }
                    ) { category ->

                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            color = cardDark,
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp)
                            ) {
                                Text(
                                    category.name,
                                    color = textPrimary,
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Bold
                                )

                                Spacer(
                                    modifier = Modifier.height(4.dp)
                                )

                                Text(
                                    "Slug: ${category.slug}",
                                    color = textSecondary,
                                    fontSize = 13.sp
                                )

                                Text(
                                    text = "${categoryProductCounts[category.id] ?: 0} products",
                                    color = textSecondary,
                                    fontSize = 13.sp
                                )

                                TextButton(
                                    onClick = {
                                        editingCategory = category
                                        categoryName = category.name
                                        formError = null
                                        showCategoryDialog = true
                                    },
                                    enabled = !isSaving && !isDeleting
                                ) {
                                    Text(
                                        "Edit Category",
                                        color = orange
                                    )
                                }

                                TextButton(
                                    onClick = {
                                        categoryToDelete = category
                                    },
                                    enabled = !isDeleting
                                ) {
                                    Text(
                                        "Delete Category",
                                        color = Color(0xFFFF5252)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    if (showCategoryDialog) {
        AlertDialog(
            onDismissRequest = {
                if (!isSaving) {
                    showCategoryDialog = false
                }
            },
            title = {
                Text(
                    if (editingCategory == null) {
                        "Add New Category"
                    } else {
                        "Edit Category"
                    }
                )
            },
            text = {
                Column {
                    OutlinedTextField(
                        value = categoryName,
                        onValueChange = {
                            categoryName = it
                            formError = null
                        },
                        label = {
                            Text("Category Name *")
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !isSaving
                    )

                    formError?.let { message ->
                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            message,
                            color = Color(0xFFFF5252),
                            fontSize = 13.sp
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (categoryName.isBlank()) {
                            formError = "Please enter a category name."
                        } else {
                            scope.launch {
                                isSaving = true
                                formError = null

                                try {
                                    val cleanName = categoryName.trim()

                                    val slug = cleanName
                                        .lowercase()
                                        .replace(Regex("[^a-z0-9]+"), "-")
                                        .trim('-')

                                    if (slug.isBlank()) {
                                        formError = "Please enter a valid category name."
                                    } else {
                                        withContext(Dispatchers.IO) {
                                            val category = editingCategory

                                            if (category == null) {
                                                CatalogRepository.addCategory(
                                                    CategoryWriteDto(
                                                        name = cleanName,
                                                        slug = slug
                                                    )
                                                )
                                            } else {
                                                CatalogRepository.updateCategory(
                                                    categoryId = category.id,
                                                    category = CategoryWriteDto(
                                                        name = cleanName,
                                                        slug = slug
                                                    )
                                                )
                                            }
                                        }

                                        categories = withContext(Dispatchers.IO) {
                                            CatalogRepository.getCategories()
                                        }

                                        showCategoryDialog = false
                                        categoryName = ""
                                        editingCategory = null
                                    }

                                } catch (e: Exception) {
                                    formError = getFriendlyAdminError(e)
                                } finally {
                                    isSaving = false
                                }
                            }
                        }
                    },
                    enabled = !isSaving
                ) {
                    Text("Continue")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        if (!isSaving) {
                            showCategoryDialog = false
                            editingCategory = null
                            categoryName = ""
                            formError = null
                        }
                    },
                    enabled = !isSaving
                ) {
                    Text("Cancel")
                }
            }
        )
    }

// delete category
    if (categoryToDelete != null) {
        AlertDialog(
            onDismissRequest = {
                if (!isDeleting) {
                    categoryToDelete = null
                    formError = null
                }
            },
            title = {
                Text("Delete Category?")
            },
            text = {
                Column {
                    Text(
                        "Are you sure you want to delete \"${categoryToDelete?.name}\"?"
                    )

                    Spacer(Modifier.height(8.dp))

                    Text(
                        "Categories containing products cannot be deleted.",
                        color = Color(0xFFFF5252),
                        fontSize = 13.sp
                    )

                    formError?.let { message ->
                        Spacer(Modifier.height(8.dp))
                        Text(
                            message,
                            color = Color(0xFFFF5252),
                            fontSize = 13.sp
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val category = categoryToDelete ?: return@TextButton

                        scope.launch {
                            isDeleting = true
                            formError = null

                            try {
                                val productCount = withContext(Dispatchers.IO) {
                                    CatalogRepository.getCategoryProductCount(category.id)
                                }

                                if (productCount > 0) {
                                    formError =
                                        "Cannot delete this category. It contains $productCount products."
                                } else {
                                    withContext(Dispatchers.IO) {
                                        CatalogRepository.deleteCategory(category.id)
                                    }

                                    categories = withContext(Dispatchers.IO) {
                                        CatalogRepository.getCategories()
                                    }

                                    categoryProductCounts = withContext(Dispatchers.IO) {
                                        categories.associate { item ->
                                            item.id to CatalogRepository.getCategoryProductCount(item.id)
                                        }
                                    }

                                    categoryToDelete = null
                                }
                            } catch (e: Exception) {
                                formError = getFriendlyAdminError(e)
                            } finally {
                                isDeleting = false
                            }
                        }
                    },
                    enabled = !isDeleting
                ) {
                    if (isDeleting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text(
                            "Delete",
                            color = Color(0xFFFF5252)
                        )
                    }
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        if (!isDeleting) {
                            categoryToDelete = null
                            formError = null
                        }
                    },
                    enabled = !isDeleting
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}