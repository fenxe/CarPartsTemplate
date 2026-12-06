package car.parts.chozuba

import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.SelectableDropdownMenuItem
import androidx.compose.material3.*
import androidx.compose.material3.SheetValue
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import car.parts.chozuba.data.AuthRepository
import car.parts.chozuba.data.CatalogRepository
import car.parts.chozuba.data.WishlistPreferences
import car.parts.chozuba.data.model.CategoryDto
import car.parts.chozuba.data.model.InventoryItem
import car.parts.chozuba.data.model.ProductDto
import car.parts.chozuba.data.model.ProductImageDto
import car.parts.chozuba.data.model.StockMovementItem
import car.parts.chozuba.ui.theme.AppVerticalScrollbar
import car.parts.chozuba.utils.formatStockMovementDate
import coil3.compose.AsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.text.NumberFormat
import java.util.Locale
import androidx.core.content.edit
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import car.parts.chozuba.ui.theme.AppScrollStateScrollbar
import car.parts.chozuba.updater.InstallPermissionBanner
import car.parts.chozuba.updater.UpdateApkManager
import car.parts.chozuba.updater.UpdateAvailableBanner
import car.parts.chozuba.updater.UpdateDialog
import car.parts.chozuba.updater.UpdateInfo
import car.parts.chozuba.updater.UpdateRepository
import car.parts.chozuba.utils.formatAppInstalledSize
import car.parts.chozuba.utils.getAppCacheSize
import car.parts.chozuba.utils.getAppUserDataSize
import car.parts.chozuba.utils.getInstalledAppSize
import coil3.request.ImageRequest
import kotlinx.coroutines.Job
import java.io.File
import kotlin.coroutines.cancellation.CancellationException

// Car Parts color palette
private val Background = Color(0xFF101114)
private val SurfaceDark = Color(0xFF1B1D22)
private val CardDark = Color(0xFF22252B)
val Orange = Color(0xFFFF7626)
private val TextPrimary = Color(0xFFF5F5F5)
private val TextSecondary = Color(0xFF9B9DA5)
private val Green = Color(0xFF4CAF78)

private val CarPartsColors = darkColorScheme(
    primary = Orange,
    onPrimary = Color.White,
    background = Background,
    onBackground = TextPrimary,
    surface = SurfaceDark,
    onSurface = TextPrimary,
    secondary = Green
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(
                android.graphics.Color.TRANSPARENT
            )
        )

        setContent {
            MaterialTheme(colorScheme = CarPartsColors) {
                CarPartsApp()
            }
        }
    }
}

// Product model used by the UI
data class Product(
    val id: String,
    val name: String,
    val brand: String,
    val category: String,
    val price: Double,
    val quantity: Int,
    val lowStockThreshold: Int = 5,
    val emoji: String,
    val partNumber: String? = null,
    val imageUrl: String? = null,
    val description: String? = null
)

// Convert Supabase product data into our UI model
private fun ProductDto.toProduct(
    categoryName: String
): Product {
    return Product(
        id = id,
        name = name,
        brand = brand.orEmpty(),
        category = categoryName,
        price = price,
        quantity = quantity,
        lowStockThreshold = lowStockThreshold,
        emoji = emojiForCategory(categoryName),
        partNumber = partNumber,
        description = description
    )
}

// Temporary emoji based on product category
private fun emojiForCategory(category: String): String {
    return when (category.lowercase()) {
        "engine" -> "🛢️"
        "brakes" -> "⚙️"
        "filters" -> "🔧"
        "electrical" -> "🔋"
        else -> "🚗"
    }
}

// errors customization
private fun getFriendlyCatalogError(exception: Throwable): String {
    var current: Throwable? = exception

    while (current != null) {
        when (current) {
            is UnknownHostException -> {
                return "Please check your internet connection and try again."
            }

            is SocketTimeoutException -> {
                return "The connection took too long. Please try again."
            }

            is ConnectException -> {
                return "Our service is temporarily unavailable. Please try again shortly."
            }

            is IOException -> {
                return "Unreachable. Please check your internet connection and try again"
            }
        }

        current = current.cause
    }

    return "Something went wrong while loading the catalog. Please try again."
}

private fun getFriendlyLoginError(exception: Throwable): String {
    var current: Throwable? = exception
    val errorMessages = StringBuilder()

    while (current != null) {
        errorMessages.append(" ")
        errorMessages.append(current.message.orEmpty())

        // Reuse our friendly network error messages.
        when (current) {
            is UnknownHostException,
            is SocketTimeoutException,
            is ConnectException,
            is IOException -> {
                return getFriendlyCatalogError(exception)
            }
        }

        current = current.cause
    }

    val message = errorMessages.toString().lowercase()

    return when {
        message.contains("invalid login credentials") ||
                message.contains("user not found") ||
                message.contains("invalid_credentials") -> {
            "The email or password is incorrect. Please try again."
        }

        message.contains("email not confirmed") -> {
            "Please verify your email address before signing in."
        }

        message.contains("too many requests") ||
                message.contains("rate limit") -> {
            "Too many sign-in attempts. Please wait a moment and try again."
        }

        else -> {
            "Unable to sign in right now. Please try again."
        }
    }
}

// dashboard errors
fun getFriendlyAdminError(exception: Throwable): String {
    var current: Throwable? = exception

    while (current != null) {
        when (current) {
            is UnknownHostException -> {
                return "Please check your internet connection and try again."
            }

            is SocketTimeoutException -> {
                return "The connection took too long. Please try again."
            }

            is ConnectException -> {
                return "Our service is temporarily unavailable. Please try again shortly."
            }

            is IOException -> {
                return "We're having trouble connecting. Please check your internet connection."
            }
        }

        current = current.cause
    }

    return "Something went wrong. Please try again."
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun CarPartsApp() {

    val context = LocalContext.current
    val updateScope = rememberCoroutineScope()
    val appContext = LocalContext.current

    var searchQuery by remember {
        mutableStateOf("")
    }

    var selectedCategory by remember {
        mutableStateOf("All")
    }

    var products by remember {
        mutableStateOf<List<Product>>(emptyList())
    }

    var categories by remember {
        mutableStateOf<List<CategoryDto>>(emptyList())
    }

    var isLoading by remember {
        mutableStateOf(true)
    }

    var isPullRefreshing by remember { mutableStateOf(false) }

    var error by remember {
        mutableStateOf<String?>(null)
    }

    var refreshKey by remember {
        mutableIntStateOf(0)
    }

    var selectedProduct by remember {
        mutableStateOf<Product?>(null)
    }

    // logins
    var showAdminLogin by remember {
        mutableStateOf(false)
    }

    var isAdmin by remember {
        mutableStateOf(false)
    }

    var isLoggingIn by remember {
        mutableStateOf(false)
    }

    var loginError by remember {
        mutableStateOf<String?>(null)
    }

    var loginSuccess by remember {
        mutableStateOf<String?>(null)
    }

    val scope = rememberCoroutineScope()

// navbar
    var selectedTab by remember {
        mutableStateOf("Store")
    }

    var showProductManagement by remember {
        mutableStateOf(false)
    }

    var showInventory by remember {
        mutableStateOf(false)
    }

    var showStockMovementHistory by remember {
        mutableStateOf(false)
    }

    var showCategoryManagement by remember { mutableStateOf(false) }

    // wishlists
    var wishlistIds by remember {
        mutableStateOf(WishlistPreferences.getWishlist(context))
    }

    var showLogoutDialog by remember {
        mutableStateOf(false)
    }

    // settings page
    var showAccountSettings by remember { mutableStateOf(false) }
    val settingsPrefs = remember {
        context.getSharedPreferences(
            "car_parts_settings",
            android.content.Context.MODE_PRIVATE
        )
    }

    var currencyText by remember {
        mutableStateOf(
            settingsPrefs.getString("currency_text", "₹") ?: "₹"    // take ₹ as example
        )
    }

    var scrollbarPosition by remember {
        mutableStateOf(
            settingsPrefs.getString("scrollbar_position", "Right") ?: "Right"
        )
    }

    var scrollbarAutoHide by remember {
        mutableStateOf(
            settingsPrefs.getBoolean("scrollbar_auto_hide", true)
        )
    }

    var scrollbarHideDelay by remember {
        mutableIntStateOf(
            settingsPrefs.getInt("scrollbar_hide_delay", 2500)
        )
    }

    var scrollbarThickness by remember {
        mutableFloatStateOf(
            settingsPrefs.getFloat("scrollbar_thickness", 4f)
        )
    }

    var alwaysShowTypedPassword by remember {
        mutableStateOf(
            settingsPrefs.getBoolean("always_show_typed_password", false)
        )
    }

    var catalogStyle by remember {
        mutableStateOf(
            settingsPrefs.getString("catalog_style", "Dropdown") ?: "Dropdown"
        )
    }

    val settingsSheetState = rememberBottomSheetState(
        initialValue = SheetValue.PartiallyExpanded,
        enabledValues = setOf(
            SheetValue.PartiallyExpanded,
            SheetValue.Expanded
        )
    )

    val settingsScaffoldState = rememberBottomSheetScaffoldState(
        bottomSheetState = settingsSheetState
    )

        // update handlers

    var newApkSize by remember {
        mutableLongStateOf(-1L)
    }
    var isCheckingForUpdate by remember { mutableStateOf(false) }
    var availableUpdate by remember { mutableStateOf<UpdateInfo?>(null) }
    var updateCheckMessage by remember { mutableStateOf<String?>(null) }
    var isUpdateBannerDismissed by remember {
        mutableStateOf(false)
    }
    var showUpdateDialog by remember { mutableStateOf(false) }
    var autoCheckUpdates by remember {
        mutableStateOf(
            settingsPrefs.getBoolean("auto_check_updates", true)
        )
    }

    var updateCheckInterval by remember {
        mutableIntStateOf(
            settingsPrefs.getInt("update_check_interval", 10)
        )
    }
    // Update download state
    var isDownloadingUpdate by remember { mutableStateOf(false) }
    var isUpdateDownloaded by remember { mutableStateOf(false) }

    var downloadProgress by remember { mutableFloatStateOf(0f) }
    var downloadedBytes by remember { mutableLongStateOf(0L) }
    var totalDownloadBytes by remember { mutableLongStateOf(0L) }

    var downloadError by remember { mutableStateOf<String?>(null) }

    var downloadedApk by remember {
        mutableStateOf<File?>(null)
    }
    val updateDownloadScope = rememberCoroutineScope()

    var updateDownloadJob by remember {
        mutableStateOf<Job?>(null)
    }

    fun startUpdateDownload() {
        if (isDownloadingUpdate) return

        downloadError = null
        isUpdateDownloaded = false
        downloadedApk = null
        downloadedBytes = 0L
        totalDownloadBytes = 0L
        downloadProgress = 0f
        isDownloadingUpdate = true

        updateDownloadJob = updateDownloadScope.launch {
            try {
                downloadedApk = UpdateApkManager.downloadApk(
                    context = appContext,
                    downloadUrl = "https://car-parts-updater.cievemote.workers.dev/download"
                ) { received, total ->

                    downloadedBytes = received
                    totalDownloadBytes = total

                    downloadProgress = if (total > 0L) {
                        received.toFloat() / total.toFloat()
                    } else {
                        0f
                    }
                }

                isUpdateDownloaded = true

            } catch (_: CancellationException) {
                downloadError = null

            } catch (e: Exception) {
                downloadError = e.message ?: "Download failed."

            } finally {
                isDownloadingUpdate = false
                updateDownloadJob = null
            }
        }
    }

    // installing apk's
    var isInstallerLaunched by remember {
        mutableStateOf(false)
    }

    LaunchedEffect(Unit) {
        UpdateApkManager.cleanup(appContext)
    }

    var canInstallPackages by remember {
        mutableStateOf(
            appContext.packageManager.canRequestPackageInstalls()
        )
    }
    val lifecycleOwner = LocalLifecycleOwner.current

    // display useful information for app
    val appArchitecture = Build.SUPPORTED_ABIS.firstOrNull() ?: "Unknown"

    val appSize = remember {
        formatAppInstalledSize(getInstalledAppSize(appContext))
    }

    var appCacheSize by remember {
        mutableStateOf(formatAppInstalledSize(getAppCacheSize(appContext)))
    }

    var appUserDataSize by remember {
        mutableStateOf(formatAppInstalledSize(getAppUserDataSize(appContext)))
    }

    var totalAppSize by remember {
        mutableLongStateOf(
            getInstalledAppSize(appContext) +
                    getAppUserDataSize(appContext) +
                    getAppCacheSize(appContext)
        )
    }

    val currentAppVersion = BuildConfig.VERSION_NAME
    val appVersionCode = BuildConfig.VERSION_CODE

    // check update download size
    LaunchedEffect(availableUpdate) {
        if (availableUpdate != null) {
            newApkSize = -1L

            newApkSize = try {
                UpdateApkManager.getApkSize(
                    "https://car-parts-updater.cievemote.workers.dev/download"
                )
            } catch (_: Exception) {
                -2L
            }
        }
    }

    // categories experimental dropdown
    var catExposedMenuExpanded by remember { mutableStateOf(false) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                canInstallPackages =
                    appContext.packageManager.canRequestPackageInstalls()
                appCacheSize = formatAppInstalledSize(getAppCacheSize(appContext))
                appUserDataSize = formatAppInstalledSize(getAppUserDataSize(appContext))
                totalAppSize =
                    getInstalledAppSize(appContext) +
                            getAppUserDataSize(appContext) +
                            getAppCacheSize(appContext)

                if (isInstallerLaunched) {
                    val installedPackage = appContext.packageManager
                        .getPackageInfo(appContext.packageName, 0)

                    val installedVersionCode =
                        installedPackage.longVersionCode

                    val targetVersionCode = availableUpdate?.versionCode?.toLong()

                    if (
                        targetVersionCode != null &&
                        installedVersionCode >= targetVersionCode
                    ) {
                        // Update succeeded. Remove the downloaded APK.
                        UpdateApkManager.cleanup(appContext)

                        isUpdateDownloaded = false
                        downloadedApk = null
                        showUpdateDialog = false
                    }

                    // Reset the installer flag whether installation succeeded or was canceled.
                    isInstallerLaunched = false
                }

            }
        }

        lifecycleOwner.lifecycle.addObserver(observer)

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }



    LaunchedEffect(Unit) {
        if (autoCheckUpdates &&
            UpdateRepository.shouldAutoCheck(
                context = context,
                intervalMinutes = updateCheckInterval
            )
        ) {
            try {
                availableUpdate = UpdateRepository.checkForUpdate()

                // Save the time only after a successful check.
                UpdateRepository.saveAutoCheckTime(context)

                updateCheckMessage = if (availableUpdate != null) {
                    "A new version is available!"
                } else {
                    "You're using the latest version."
                }

            } catch (_: Exception) {
                // Don't save the check time.
                // A failed check can be retried on the next app launch.
            }
        }
    }

// products checklist later
    fun toggleWishlist(productId: String) {
        val updatedWishlist = wishlistIds.toMutableSet()

        if (productId in updatedWishlist) {
            updatedWishlist.remove(productId)
        } else {
            updatedWishlist.add(productId)
        }

        wishlistIds = updatedWishlist
        WishlistPreferences.saveWishlist(context, updatedWishlist)
    }

// Show changelog
    var showChangelog by remember { mutableStateOf(false) }

// sliders
    val updateIntervalSliderState = rememberSliderState(
        value = updateCheckInterval.toFloat(),
        trackRange = 5f..60f,
        steps = 10
    )

    val scrollbarThicknessSliderState = rememberSliderState(
        value = scrollbarThickness,
        trackRange = 2f..6f,
        steps = 3
    )



    BackHandler(
        enabled = selectedProduct != null ||
                showAdminLogin ||
                showProductManagement ||
                showInventory ||
                showStockMovementHistory ||
                showCategoryManagement ||
                showAccountSettings ||
                isAdmin
    ) {
        when {
            selectedProduct != null -> {
                selectedProduct = null
            }

            showAdminLogin -> {
                showAdminLogin = false
            }

            showProductManagement -> {
                showProductManagement = false
                refreshKey++
            }
            showInventory -> {
                showInventory = false
            }

            showStockMovementHistory -> {
                showStockMovementHistory = false
            }

            showCategoryManagement -> {
                showCategoryManagement = false
            }

            showAccountSettings -> {
                showAccountSettings = false
            }

            isAdmin -> {
                showLogoutDialog = true
            }
        }
    }


// Load products, categories, and product images from Supabase
    LaunchedEffect(refreshKey) {
//        isLoading = true
        isLoading = !isPullRefreshing
        error = null

        try {
            val loadedProducts = withContext(Dispatchers.IO) {
                CatalogRepository.getProducts()
            }

            val loadedCategories = withContext(Dispatchers.IO) {
                CatalogRepository.getCategories()
            }

            val loadedImages = withContext(Dispatchers.IO) {
                CatalogRepository.getProductImages()
            }

            categories = loadedCategories

            val categoryNames = loadedCategories.associate {
                it.id to it.name
            }


            val productImages = loadedImages
                .sortedWith(
                    compareBy<ProductImageDto> { it.sortOrder }
                        .thenByDescending { it.createdAt }
                )
                .distinctBy { it.productId }
                .associate { image ->
                    image.productId to CatalogRepository.getPublicImageUrl(
                        image.storagePath
                    )
                }


            products = loadedProducts
                .filter { it.isActive }
                .map { product ->
                    product.toProduct(
                        categoryNames[product.categoryId] ?: "Other"
                    ).copy(
                        imageUrl = productImages[product.id]
                    )
                }

        } catch (e: Exception) {
            error = getFriendlyCatalogError(e)
        } finally {
            isLoading = false
            isPullRefreshing = false
        }
    }

    val categoryNames = listOf("All") + categories.map { it.name }

    val filteredProducts = products.filter { product ->

        val matchesSearch =
            product.name.contains(searchQuery, ignoreCase = true) ||
                    product.brand.contains(searchQuery, ignoreCase = true) ||
                    (product.partNumber?.contains(searchQuery, ignoreCase = true) ?: false)
        val matchesCategory =
            selectedCategory == "All" ||
                    product.category == selectedCategory

        matchesSearch && matchesCategory
    }

    val catalogListState = rememberLazyListState()
    val pullToRefreshState = rememberPullToRefreshState()

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = Background,
//        contentWindowInsets = WindowInsets(0, 0, 0, 0)
        ) { innerPadding ->

        Column(
            modifier = Modifier.fillMaxSize()
        ) {
            // Installation permission banner
            if (!canInstallPackages) {
                InstallPermissionBanner(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            top = WindowInsets.statusBars
                                .asPaddingValues()
                                .calculateTopPadding() + 12.dp,
                            start = 16.dp,
                            end = 16.dp
                        )
                )
            }

            // Update banner
            if (availableUpdate != null && !isUpdateBannerDismissed) {
                UpdateAvailableBanner(
                    updateInfo = availableUpdate!!,
                    onDismiss = {
                        isUpdateBannerDismissed = true
                    },
                    onUpdateClick = {
                        showUpdateDialog = true
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            top = innerPadding.calculateTopPadding() + 12.dp,
                            start = 16.dp,
                            end = 16.dp,
                            bottom = 0.dp
                        )
                )
            }

            if (selectedProduct != null) {
                ProductDetailsScreen(
                    product = selectedProduct!!,
                    onBack = {
                        selectedProduct = null
                    },
                    isAddedToWishlist = selectedProduct!!.id in wishlistIds,
                    onAddToWishlist = { toggleWishlist(selectedProduct!!.id)},
                    currencyText = currencyText
                )
            } else if (showAdminLogin) {
                AccountLoginScreen(
                    onBack = {
                        showAdminLogin = false
                        loginError = null
                        loginSuccess = null
                    },
                    isLoading = isLoggingIn,
                    errorMessage = loginError,
                    successMessage = loginSuccess,
                    onLoginClick = { email, password ->

                        scope.launch {
                            isLoggingIn = true
                            loginError = null
                            loginSuccess = null

                            try {
                                AuthRepository.signIn(email, password)

                                val adminVerified = AuthRepository.isCurrentUserAdmin()

                                if (adminVerified) {
                                    isAdmin = true
                                    showAdminLogin = false
                                    loginSuccess = null
                                    loginError = null
                                } else {
                                    AuthRepository.signOut()
                                    loginError =
                                        "Access denied. This account is not an administrator."
                                }

                            } catch (e: Exception) {
                                loginError = getFriendlyLoginError(e)
                            } finally {
                                isLoggingIn = false
                            }
                        }
                    },
                    alwaysShowTypedPassword = alwaysShowTypedPassword
                )
            } else if (showProductManagement) {
                ProductManagementScreen(
                    currencyText = currencyText,
                    onBack = {
                        showProductManagement = false
                        refreshKey++
                    }
                )
            } else if (showInventory) {
                InventoryScreen(
                    onBack = {
                        showInventory = false
                    }
                )
            } else if (showStockMovementHistory) {
                StockMovementHistoryScreen(
                    onBack = {
                        showStockMovementHistory = false
                    }
                )
            } else if (showCategoryManagement) {
                CategoryManagementScreen(
                    onBack = {
                        showCategoryManagement = false
                    }
                )
            } else if (isAdmin) {
                AdminDashboardScreen(
                    onLogout = {
                        scope.launch {
                            AuthRepository.signOut()
                            isAdmin = false
                            selectedTab = "Account"
                        }
                    },
                    onProductsClick = {
                        showProductManagement = true
                    },
                    onInventoryClick = {
                        showInventory = true
                    },
                    onStockMovementHistoryClick = {
                        showStockMovementHistory = true
                    },
                    onCategoriesClick = {
                        showCategoryManagement = true
                    }
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
//                        .padding(innerPadding)
                ) {

                    if (selectedTab == "Store") {
                        PullToRefreshBox(
                            modifier = Modifier.fillMaxSize(),
                            state = pullToRefreshState,
                            isRefreshing = isPullRefreshing,
                            onRefresh = {
                                isPullRefreshing = true
                                refreshKey++
                            },
                            indicator = {
                                PullToRefreshDefaults.LoadingIndicator(
                                    state = pullToRefreshState,
                                    isRefreshing = isPullRefreshing,
                                    modifier = Modifier.align(Alignment.TopCenter)
                                )
                            }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxSize()
                            ) {
                                // left vert scrollbar
                                if (scrollbarPosition == "Left") {
                                    AppVerticalScrollbar(
                                        listState = catalogListState,
                                        modifier = Modifier
                                            .fillMaxHeight()
                                            .padding(start = 8.dp, top = 24.dp, bottom = 24.dp),
                                        thickness = scrollbarThickness,
                                        autoHide = scrollbarAutoHide,
                                        hideDelayMillis = scrollbarHideDelay
                                    )
                                }

                                LazyColumn(
                                    state = catalogListState,
                                    modifier = Modifier.weight(1f),

                                    contentPadding = PaddingValues(
                                        start = if (scrollbarPosition == "Left") 6.dp else 20.dp,
                                        end = if (scrollbarPosition == "Left") 12.dp else 12.dp,
                                        top = WindowInsets.statusBars.asPaddingValues()
                                            .calculateTopPadding() + 20.dp,
                                        bottom = 120.dp
                                    ),

                                    verticalArrangement = Arrangement.spacedBy(22.dp)
                                ) {

// Header
                                    if (!isLoading) {
                                        item {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Column {
                                                    Text(
                                                        text = "CAR PARTS",
                                                        color = Orange,
                                                        fontSize = 13.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        letterSpacing = 3.sp
                                                    )

                                                    Spacer(modifier = Modifier.height(5.dp))

                                                    Text(
                                                        text = "Find your parts.",
                                                        color = TextPrimary,
                                                        fontSize = 27.sp,
                                                        fontWeight = FontWeight.Bold
                                                    )

                                                }

                                                Surface(
                                                    shape = CircleShape,
                                                    color = CardDark,
                                                    modifier = Modifier.size(48.dp)
                                                ) {
                                                    Box(contentAlignment = Alignment.Center) {
                                                        Text("🚗", fontSize = 24.sp)
                                                    }
                                                }
                                            }
                                        }
                                    }

// Search
                                    if (!isLoading) {
                                        item {
                                            OutlinedTextField(
                                                value = searchQuery,
                                                onValueChange = { searchQuery = it },
                                                modifier = Modifier.fillMaxWidth(),

                                                placeholder = {
                                                    Text(
                                                        "Search parts, brands or part number",
                                                        color = TextSecondary,
                                                        fontSize = 13.sp
                                                    )
                                                },

                                                leadingIcon = {
                                                    Text("⌕", fontSize = 25.sp, color = Orange)
                                                },

                                                singleLine = true,
                                                shape = RoundedCornerShape(14.dp),

                                                colors = OutlinedTextFieldDefaults.colors(
                                                    focusedBorderColor = Orange,
                                                    unfocusedBorderColor = Color(0xFF34363D),
                                                    focusedTextColor = TextPrimary,
                                                    unfocusedTextColor = TextPrimary,
                                                    cursorColor = Orange,
                                                    focusedContainerColor = SurfaceDark,
                                                    unfocusedContainerColor = SurfaceDark
                                                )
                                            )
                                        }
                                    }

// Categories loaded from Supabase
                                    if (!isLoading && catalogStyle == "Chips") {
                                        item {
                                            Column(
                                                verticalArrangement = Arrangement.spacedBy(12.dp)
                                            ) {
                                                Text(
                                                    "Categories",
                                                    fontSize = 18.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = TextPrimary
                                                )

                                                LazyRow(
                                                    horizontalArrangement = Arrangement.spacedBy(9.dp)
                                                ) {
                                                    items(categoryNames) { category ->

                                                        FilterChip(
                                                            selected = selectedCategory == category,

                                                            onClick = {
                                                                selectedCategory = category
                                                            },

                                                            label = {
                                                                Text(category)
                                                            },

                                                            shape = RoundedCornerShape(12.dp),

                                                            colors = FilterChipDefaults.filterChipColors(
                                                                selectedContainerColor = Orange,
                                                                selectedLabelColor = Color.White,
                                                                containerColor = SurfaceDark,
                                                                labelColor = TextSecondary
                                                            ),

                                                            border = FilterChipDefaults.filterChipBorder(
                                                                enabled = true,
                                                                selected = selectedCategory == category,
                                                                borderColor = Color(0xFF34363D),
                                                                selectedBorderColor = Orange
                                                            )
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }

// Catalog heading
                                    item {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column {
                                                Text(
                                                    "Storefront",
                                                    fontSize = 20.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = TextPrimary
                                                )

                                                Text(
                                                    if (isLoading) {
                                                        "Loading products..."
                                                    } else {
                                                        "${filteredProducts.size} products available"
                                                    },
                                                    fontSize = 12.sp,
                                                    color = TextSecondary
                                                )
                                            }

                                            if (catalogStyle == "Dropdown" && !isLoading) {
                                                ExposedDropdownMenuBox(
                                                    expanded = catExposedMenuExpanded,
                                                    onExpandedChange = {
                                                        catExposedMenuExpanded = it
                                                    }
                                                ) {
                                                    OutlinedTextField(
                                                        value = selectedCategory,
                                                        onValueChange = {},
                                                        readOnly = true,
                                                        singleLine = true,
//                                                label = { Text("Category") },
                                                        trailingIcon = {
                                                            ExposedDropdownMenuDefaults.TrailingIcon(
                                                                expanded = catExposedMenuExpanded
                                                            )
                                                        },
                                                        modifier = Modifier
                                                            .menuAnchor(
                                                                ExposedDropdownMenuAnchorType.PrimaryNotEditable
                                                            )
                                                            .width(150.dp),
                                                        colors = OutlinedTextFieldDefaults.colors(
                                                            focusedTextColor = TextPrimary,
                                                            unfocusedTextColor = TextPrimary,
                                                            focusedBorderColor = Orange,
                                                            unfocusedBorderColor = TextSecondary,
                                                            focusedLabelColor = Orange,
                                                            unfocusedLabelColor = TextSecondary
                                                        )
                                                    )

                                                    ExposedDropdownMenu(
                                                        expanded = catExposedMenuExpanded,
                                                        onDismissRequest = {
                                                            catExposedMenuExpanded = false
                                                        },
                                                        containerColor = MenuDefaults.containerColor,
                                                        shape = MenuDefaults.shape
                                                    ) {
                                                        val optionCount = categoryNames.size

                                                        categoryNames.forEachIndexed { index, category ->
                                                            SelectableDropdownMenuItem(
                                                                selected = selectedCategory == category,
                                                                onClick = {
                                                                    selectedCategory = category
                                                                    catExposedMenuExpanded = false
                                                                },
                                                                text = {
                                                                    Text(
                                                                        text = category,
                                                                        style = MaterialTheme.typography.bodyLarge
                                                                    )
                                                                },
                                                                shapes = MenuDefaults.itemShape(
                                                                    index,
                                                                    optionCount
                                                                ),
                                                                selectedLeadingIcon = {
                                                                    Icon(
                                                                        imageVector = Icons.Filled.Check,
                                                                        contentDescription = null
                                                                    )
                                                                },
                                                                contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }

// Error state
                                    if (error != null) {
                                        item {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(vertical = 24.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.spacedBy(12.dp)
                                            ) {
                                                Text(
                                                    "Couldn't load catalog.",
                                                    color = Color(0xFFFF7777)
                                                )

                                                Text(
                                                    error ?: "",
                                                    color = TextSecondary,
                                                    fontSize = 12.sp
                                                )

                                                Button(
                                                    onClick = {
                                                        refreshKey++
                                                    },
                                                    colors = ButtonDefaults.buttonColors(
                                                        containerColor = Orange
                                                    )
                                                ) {
                                                    Text("Try Again")
                                                }
                                            }
                                        }
                                    }

// Empty state
                                    else if (filteredProducts.isEmpty() && !isLoading) {
                                        item {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(vertical = 40.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    "No products found.",
                                                    color = TextSecondary
                                                )
                                            }
                                        }
                                    }

// Live products
                                    else {
                                        items(
                                            items = filteredProducts,
                                            key = { it.id }
                                        ) { product ->
                                            ProductCard(
                                                product = product,
                                                currencySymbol = currencyText,
                                                isWishlisted = product.id in wishlistIds,
                                                onClick = {
                                                    selectedProduct = product
                                                },
                                                onWishlistClick = {
                                                    toggleWishlist(product.id)
                                                }
                                            )
                                        }
                                    }
                                }

//  right vert scrollbar
                                if (scrollbarPosition == "Right") {
                                    AppVerticalScrollbar(
                                        listState = catalogListState,
                                        modifier = Modifier
                                            .fillMaxHeight()
                                            .padding(end = 2.dp, top = 24.dp, bottom = 24.dp),
                                        thickness = scrollbarThickness,
                                        autoHide = scrollbarAutoHide,
                                        hideDelayMillis = scrollbarHideDelay
                                    )
                                }
                            }
                            // Loading state
                            if (isLoading && !isPullRefreshing) {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    LinearWavyProgressIndicator(color = Orange)
                                }
                            }
                        }

                        // s
                    } else if (selectedTab == "Wishlist") {


                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(
                                    start = 20.dp,
                                    end = 20.dp
                                )
                        ) {
                            Text(
                                "WISHLIST",
                                modifier = Modifier.padding(top = 28.dp),
                                color = Orange,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 2.sp
                            )

                            Spacer(modifier = Modifier.height(6.dp))

                            Text(
                                "My Saved Parts",
                                color = TextPrimary,
                                fontSize = 27.sp,
                                fontWeight = FontWeight.Bold
                            )

                            Spacer(modifier = Modifier.height(10.dp))

                            val wishlistProducts = products.filter {
                                it.id in wishlistIds
                            }

                            if (wishlistProducts.isEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text("♡", fontSize = 64.sp, color = Orange)

                                        Spacer(modifier = Modifier.height(12.dp))

                                        Text(
                                            "Your wishlist is empty",
                                            color = TextPrimary,
                                            fontSize = 20.sp,
                                            fontWeight = FontWeight.Bold
                                        )

                                        Text(
                                            "Tap the heart on any product to save it here.",
                                            color = TextSecondary,
                                            fontSize = 13.sp
                                        )
                                    }
                                }
                            } else {
                                LazyColumn(
                                    verticalArrangement = Arrangement.spacedBy(14.dp),
                                    contentPadding = PaddingValues(bottom = 100.dp)
                                ) {
                                    items(
                                        items = wishlistProducts,
                                        key = { it.id }
                                    ) { product ->
                                        ProductCard(
                                            product = product,
                                            currencySymbol = currencyText,
                                            isWishlisted = true,
                                            onClick = {
                                                selectedProduct = product
                                            },
                                            onWishlistClick = {
                                                toggleWishlist(product.id)
                                            }
                                        )
                                    }
                                }
                            }
                        }


                    } else {

                        if (!showAccountSettings) {
                            OutlinedButton(
                                onClick = {
                                    showAccountSettings = true
                                },
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(
                                        top = WindowInsets.statusBars.asPaddingValues()
                                            .calculateTopPadding() + 12.dp, end = 20.dp
                                    ),
                                border = BorderStroke(1.dp, Orange),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = Orange
                                )
                            ) {
                                Text("Settings")
                            }
                        }

                        if (showAccountSettings) {
                            BottomSheetScaffold(
                                scaffoldState = settingsScaffoldState,
                                sheetPeekHeight = 260.dp,
                                sheetContainerColor = MaterialTheme.colorScheme.background,
                                sheetDragHandle = {
                                    Text(
                                        text = if (settingsSheetState.currentValue == SheetValue.Expanded) {
                                            "▼ Collapse ▼"
                                        } else {
                                            "▲ Expand ▲"
                                        },
                                        color = Orange,
                                        style = MaterialTheme.typography.labelLarge,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                scope.launch {
                                                    if (settingsSheetState.currentValue == SheetValue.Expanded) {
                                                        settingsSheetState.partialExpand()
                                                    } else {
                                                        settingsSheetState.expand()
                                                    }
                                                }
                                            }
                                            .padding(
                                                top = if (settingsSheetState.currentValue == SheetValue.Expanded) {
                                                    WindowInsets.statusBars.asPaddingValues()
                                                        .calculateTopPadding()
                                                } else {
//                                                    16.dp
                                                    WindowInsets.statusBars.asPaddingValues()
                                                        .calculateTopPadding()
                                                },
                                                bottom = 16.dp
                                            ),
//                                            .padding(vertical = 16.dp),
                                        textAlign = TextAlign.Center
                                    )
                                },
                                sheetContent = {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .imePadding()
                                            .verticalScroll(rememberScrollState())
                                            .padding(horizontal = 24.dp)
                                            .padding(bottom = 74.dp)
                                    ) {

                                        OutlinedCard(
                                            colors = CardDefaults.cardColors(
                                                containerColor = MaterialTheme.colorScheme.surface
                                            ),
                                            border = BorderStroke(1.dp, color = Orange),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(16.dp)
                                            ) {

                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        "Settings",
                                                        color = TextPrimary,
                                                        fontSize = 24.sp,
                                                        textAlign = TextAlign.Center,
                                                        fontWeight = FontWeight.Bold
                                                    )

                                                    Spacer(modifier = Modifier.weight(1f))

                                                    TextButton(
                                                        onClick = {
                                                            showAccountSettings = false
                                                        }
                                                    ) {
                                                        Text("Done", color = Orange)
                                                    }
                                                }

                                                Spacer(modifier = Modifier.height(20.dp))

                                                Text(
                                                    "Appearance & behavior",
                                                    color = TextSecondary,
                                                    fontSize = 14.sp
                                                )

                                                Spacer(modifier = Modifier.height(20.dp))

                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Column(
                                                        modifier = Modifier.weight(1f)
                                                    ) {
                                                        Text("Use cars theme")
                                                    }

                                                    Switch(
                                                        checked = true,
                                                        onCheckedChange = {
                                                            /* dummy */
                                                        },
                                                        thumbContent = {
                                                            Box(
                                                                modifier = Modifier.size(
                                                                    SwitchDefaults.IconSize
                                                                ),
                                                                contentAlignment = Alignment.Center
                                                            ) {
                                                                Text(
                                                                    "ON",
                                                                    fontSize = 9.sp,
                                                                    fontWeight = FontWeight.Bold,
                                                                    color = Color.Green,
                                                                    lineHeight = 8.sp
                                                                )
                                                            }
                                                        },
                                                        enabled = false
                                                    )
                                                }

                                                Spacer(modifier = Modifier.height(20.dp))

                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Column(
                                                        modifier = Modifier.weight(1f)
                                                    ) {
                                                        Text("Always show typed password")
                                                        if (alwaysShowTypedPassword){
                                                            Text(
                                                                "This can lead to privacy leaks.",
                                                                fontSize = 12.sp,
                                                                color = Color.Red
                                                            )
                                                        }
                                                    }

                                                    Switch(
                                                        checked = alwaysShowTypedPassword,
                                                        onCheckedChange = { enabled ->
                                                            alwaysShowTypedPassword = enabled
                                                            settingsPrefs.edit {
                                                                putBoolean(
                                                                    "always_show_typed_password",
                                                                    enabled
                                                                )
                                                            }
                                                        },
                                                        thumbContent = {
                                                            if (alwaysShowTypedPassword) {
                                                                Box(
                                                                    modifier = Modifier.size(
                                                                        SwitchDefaults.IconSize
                                                                    ),
                                                                    contentAlignment = Alignment.Center
                                                                ) {
                                                                    Icon(
                                                                        Icons.Default.Check,
                                                                        contentDescription = "Check icon",
                                                                        tint = Color.Black
                                                                    )
                                                                }
                                                            }
                                                        }
                                                    )
                                                }

                                                Spacer(modifier = Modifier.height(20.dp))
                                                HorizontalDivider(color = Orange.copy(alpha = 0.3f))
                                                Spacer(modifier = Modifier.height(20.dp))

                                                Text(
                                                    "Currency settings",
                                                    color = TextPrimary,
                                                    fontSize = 18.sp,
                                                    fontWeight = FontWeight.Bold
                                                )

                                                Spacer(modifier = Modifier.height(10.dp))

                                                OutlinedTextField(
                                                    value = currencyText,
                                                    onValueChange = { value ->
                                                        currencyText = value
                                                        settingsPrefs.edit {
                                                            putString("currency_symbol", value)
                                                        }
                                                    },
                                                    modifier = Modifier.fillMaxWidth(),
                                                    singleLine = true,
                                                    placeholder = {
                                                        Text("Empty", fontStyle = FontStyle.Italic)
                                                    },
                                                    label = {
                                                        Text("Customize currency text")
                                                    },
                                                    colors = OutlinedTextFieldDefaults.colors(
                                                        focusedBorderColor = Orange,
                                                        unfocusedBorderColor = Orange.copy(alpha = 0.5f),
                                                        focusedLabelColor = Orange,
                                                        cursorColor = Orange
                                                    )
                                                )

                                                Spacer(modifier = Modifier.height(8.dp))

                                                Text(
                                                    "Example: ₹, $, USD, or your custom text.",
                                                    color = TextSecondary,
                                                    fontSize = 12.sp
                                                )

                                                Spacer(modifier = Modifier.height(20.dp))
                                                HorizontalDivider(color = Orange.copy(alpha = 0.3f))
                                                Spacer(modifier = Modifier.height(20.dp))

                                                Text(
                                                    "Catalog style",
                                                    color = TextPrimary,
                                                    fontSize = 18.sp,
                                                    fontWeight = FontWeight.Bold
                                                )

                                                Spacer(modifier = Modifier.height(8.dp))

                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        modifier = Modifier.weight(1f)
                                                    ) {
                                                        RadioButton(
                                                            selected = catalogStyle == "Dropdown",
                                                            onClick = {
                                                                catalogStyle = "Dropdown"
                                                                settingsPrefs.edit {
                                                                    putString(
                                                                        "catalog_style",
                                                                        "Dropdown"
                                                                    )
                                                                }
                                                            },
                                                            colors = RadioButtonDefaults.colors(
                                                                selectedColor = Orange
                                                            )
                                                        )

                                                        Text("Dropdown", color = TextPrimary)
                                                    }

                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        modifier = Modifier.weight(1f)
                                                    ) {
                                                        RadioButton(
                                                            selected = catalogStyle == "Chips",
                                                            onClick = {
                                                                catalogStyle = "Chips"
                                                                settingsPrefs.edit {
                                                                    putString(
                                                                        "catalog_style",
                                                                        "Chips"
                                                                    )
                                                                }
                                                            },
                                                            colors = RadioButtonDefaults.colors(
                                                                selectedColor = Orange
                                                            )
                                                        )

                                                        Text("Chips", color = TextPrimary)
                                                    }
                                                }
                                                Spacer(modifier = Modifier.height(20.dp))
                                                HorizontalDivider(color = Orange.copy(alpha = 0.3f))
                                                Spacer(modifier = Modifier.height(20.dp))


                                                Text(
                                                    "Scrollbar settings",
                                                    color = TextPrimary,
                                                    fontSize = 18.sp,
                                                    fontWeight = FontWeight.Bold
                                                )

                                                Spacer(modifier = Modifier.height(10.dp))

                                                Text(
                                                    "Position",
                                                    color = TextPrimary,
                                                    fontSize = 15.sp,
                                                    fontWeight = FontWeight.Medium
                                                )

                                                Spacer(modifier = Modifier.height(8.dp))

                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        modifier = Modifier.weight(1f)
                                                    ) {
                                                        RadioButton(
                                                            selected = scrollbarPosition == "Left",
                                                            onClick = {
                                                                scrollbarPosition = "Left"
                                                                settingsPrefs.edit {
                                                                    putString(
                                                                        "scrollbar_position",
                                                                        "Left"
                                                                    )
                                                                }
                                                            },
                                                            colors = RadioButtonDefaults.colors(
                                                                selectedColor = Orange
                                                            )
                                                        )

                                                        Text("Left", color = TextPrimary)
                                                    }

                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        modifier = Modifier.weight(1f)
                                                    ) {
                                                        RadioButton(
                                                            selected = scrollbarPosition == "Right",
                                                            onClick = {
                                                                scrollbarPosition = "Right"
                                                                settingsPrefs.edit {
                                                                    putString(
                                                                        "scrollbar_position",
                                                                        "Right"
                                                                    )
                                                                }
                                                            },
                                                            colors = RadioButtonDefaults.colors(
                                                                selectedColor = Orange
                                                            )
                                                        )

                                                        Text("Right", color = TextPrimary)
                                                    }
                                                }

                                                Spacer(modifier = Modifier.height(20.dp))

                                                Text(
                                                    "Thickness",
                                                    color = TextPrimary,
                                                    fontSize = 15.sp,
                                                    fontWeight = FontWeight.Medium
                                                )

                                                Spacer(modifier = Modifier.height(8.dp))

                                                Text(
                                                    "${scrollbarThickness.toInt()} dp",
                                                    color = Orange,
                                                    fontSize = 14.sp,
                                                    fontWeight = FontWeight.Medium
                                                )

                                                Slider(
                                                    state = scrollbarThicknessSliderState,
                                                    onValueChange = { value ->
                                                        scrollbarThicknessSliderState.value = value
                                                        scrollbarThickness = value
                                                    },
                                                    onValueChangeFinished = {
                                                        settingsPrefs.edit {
                                                            putFloat(
                                                                "scrollbar_thickness",
                                                                scrollbarThickness
                                                            )
                                                        }
                                                    },
                                                    colors = SliderDefaults.colors(
                                                        thumbColor = Orange,
                                                        activeTrackColor = Orange,
                                                        inactiveTrackColor = Orange.copy(alpha = 0.3f)
                                                    )
                                                )

                                                Spacer(modifier = Modifier.height(8.dp))

                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Column(
                                                        modifier = Modifier.weight(1f)
                                                    ) {
                                                        Text(
                                                            "Auto-hide scrollbar",
                                                            color = TextPrimary,
                                                            fontSize = 14.sp
                                                        )

                                                        Text(
                                                            "Hide the scrollbar when not in scrolling",
                                                            color = TextSecondary,
                                                            fontSize = 12.sp
                                                        )
                                                    }

                                                    Switch(
                                                        checked = scrollbarAutoHide,
                                                        onCheckedChange = { enabled ->
                                                            scrollbarAutoHide = enabled
                                                            settingsPrefs.edit {
                                                                putBoolean(
                                                                    "scrollbar_auto_hide",
                                                                    enabled
                                                                )
                                                            }
                                                        },
                                                        colors = SwitchDefaults.colors(
                                                            checkedThumbColor = Orange,
                                                            checkedTrackColor = Orange.copy(alpha = 0.35f)
                                                        ),
                                                        thumbContent = {
                                                            if (scrollbarAutoHide) {
                                                                Box(
                                                                    modifier = Modifier.size(
                                                                        SwitchDefaults.IconSize
                                                                    ),
                                                                    contentAlignment = Alignment.Center
                                                                ) {
                                                                    Icon(
                                                                        Icons.Default.Check,
                                                                        contentDescription = "Check icon",
                                                                        tint = Color.White
                                                                    )
                                                                }
                                                            }
                                                        }
                                                    )
                                                }

                                                if (scrollbarAutoHide) {

                                                    Spacer(modifier = Modifier.height(20.dp))

                                                    Text(
                                                        "Auto-hide delay",
                                                        color = TextPrimary,
                                                        fontSize = 15.sp,
                                                        fontWeight = FontWeight.Medium
                                                    )

                                                    Spacer(modifier = Modifier.height(8.dp))

                                                    val delayOptions = listOf(
                                                        1500 to "1.5 seconds",
                                                        2500 to "2.5 seconds",
                                                        4000 to "4 seconds",
                                                        5000 to "5 seconds"
                                                    )

                                                    delayOptions.forEach { [delay, label] ->
                                                        Row(
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .clickable {
                                                                    scrollbarHideDelay = delay
                                                                    settingsPrefs.edit {
                                                                        putInt(
                                                                            "scrollbar_hide_delay",
                                                                            delay
                                                                        )
                                                                    }
                                                                },
                                                            verticalAlignment = Alignment.CenterVertically
                                                        ) {
                                                            RadioButton(
                                                                selected = scrollbarHideDelay == delay,
                                                                onClick = {
                                                                    scrollbarHideDelay = delay
                                                                    settingsPrefs.edit {
                                                                        putInt(
                                                                            "scrollbar_hide_delay",
                                                                            delay
                                                                        )
                                                                    }
                                                                },
                                                                colors = RadioButtonDefaults.colors(
                                                                    selectedColor = Orange
                                                                )
                                                            )

                                                            Text(
                                                                label,
                                                                color = TextPrimary,
                                                                fontSize = 14.sp
                                                            )
                                                        }
                                                    }
                                                }

                                                Spacer(modifier = Modifier.height(28.dp))

                                                HorizontalDivider(color = Orange.copy(alpha = 0.3f))

                                                Spacer(modifier = Modifier.height(20.dp))

                                                Text(
                                                    "Update settings",
                                                    color = TextPrimary,
                                                    fontSize = 18.sp,
                                                    fontWeight = FontWeight.Bold
                                                )

                                                Spacer(modifier = Modifier.height(16.dp))

                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Column(
                                                        modifier = Modifier.weight(1f)
                                                    ) {
                                                        Text(
                                                            "Auto check updates on start",
                                                            color = TextPrimary,
                                                            fontSize = 14.sp
                                                        )

                                                        Text(
                                                            "Automatically check for new versions when opening the app.",
                                                            color = TextSecondary,
                                                            fontSize = 12.sp
                                                        )
                                                    }

                                                    Switch(
                                                        checked = autoCheckUpdates,
                                                        onCheckedChange = { enabled ->
                                                            autoCheckUpdates = enabled

                                                            settingsPrefs.edit {
                                                                putBoolean(
                                                                    "auto_check_updates",
                                                                    enabled
                                                                )
                                                            }
                                                        },
                                                        colors = SwitchDefaults.colors(
                                                            checkedThumbColor = Orange,
                                                            checkedTrackColor = Orange.copy(alpha = 0.35f)
                                                        ),
                                                        thumbContent = {
                                                            if (autoCheckUpdates) {
                                                                Box(
                                                                    modifier = Modifier.size(
                                                                        SwitchDefaults.IconSize
                                                                    ),
                                                                    contentAlignment = Alignment.Center
                                                                ) {
                                                                    Icon(
                                                                        Icons.Default.Check,
                                                                        contentDescription = "Check icon",
                                                                        tint = Color.White
                                                                    )
                                                                }
                                                            }
                                                        }
                                                    )
                                                }

                                                if (autoCheckUpdates) {

                                                    Spacer(modifier = Modifier.height(20.dp))

                                                    Text(
                                                        "Automatic check interval",
                                                        color = TextPrimary,
                                                        fontSize = 15.sp,
                                                        fontWeight = FontWeight.Medium
                                                    )

                                                    Spacer(modifier = Modifier.height(8.dp))

                                                    Text(
                                                        if (updateCheckInterval < 60) {
                                                            "$updateCheckInterval minutes"
                                                        } else {
                                                            "1 hour"
                                                        },
                                                        color = Orange,
                                                        fontSize = 14.sp,
                                                        fontWeight = FontWeight.Medium
                                                    )

                                                    Slider(
                                                        state = updateIntervalSliderState,
                                                        onValueChange = { value ->
                                                            updateIntervalSliderState.value = value
                                                            updateCheckInterval = value.toInt()
                                                        },
                                                        onValueChangeFinished = {
                                                            settingsPrefs.edit {
                                                                putInt(
                                                                    "update_check_interval",
                                                                    updateCheckInterval
                                                                )
                                                            }
                                                        },
                                                        colors = SliderDefaults.colors(
                                                            thumbColor = Orange,
                                                            activeTrackColor = Orange,
                                                            inactiveTrackColor = Orange.copy(alpha = 0.3f)
                                                        )
                                                    )

                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.SpaceBetween
                                                    ) {
                                                        Text(
                                                            "5 minutes",
                                                            color = TextSecondary,
                                                            fontSize = 11.sp
                                                        )
                                                        Text(
                                                            "1 hour",
                                                            color = TextSecondary,
                                                            fontSize = 11.sp
                                                        )
                                                    }
                                                }

                                            }
                                        }
                                    }
                                }
                            ) { innerPadding ->
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(innerPadding)
                                        .padding(horizontal = 24.dp)
                                        .verticalScroll(rememberScrollState()),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Top
                                ) {
                                    Spacer(modifier = Modifier.height(40.dp))

                                    AsyncImage(
                                        model = ImageRequest.Builder(LocalContext.current)
                                            .data(R.mipmap.ic_launcher)
                                            .build(),
                                        contentDescription = "Car Parts app icon",
                                        modifier = Modifier.size(72.dp)
                                    )

                                    Spacer(modifier = Modifier.height(12.dp))

                                    Text(
                                        text = "Car Parts",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = MaterialTheme.colorScheme.onBackground
                                    )

                                    Spacer(modifier = Modifier.height(4.dp))

                                    Text(
                                        text = "Version $currentAppVersion",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontFamily = FontFamily.Monospace
                                    )

                                    Spacer(modifier = Modifier.height(12.dp))

                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Row {
                                            InputChip(
                                                selected = true,
                                                onClick = {},
                                                shapes = InputChipDefaults.shapes(),
                                                colors = FilterChipDefaults.filterChipColors(
                                                    selectedContainerColor = Color.Black
                                                ),
                                                label = { Text( "Version code: $appVersionCode") }
                                            )

                                            Spacer(modifier = Modifier.width(8.dp))

                                            InputChip(
                                                selected = true,
                                                onClick = {},
                                                shapes = InputChipDefaults.shapes(),
                                                colors = FilterChipDefaults.filterChipColors(
                                                    selectedContainerColor = Color.Red
                                                ),
                                                label = { Text( "Architecture: $appArchitecture") }
                                            )
                                        }

                                        InputChip(
                                            selected = true,
                                            onClick = {},
                                            shapes = InputChipDefaults.shapes(),
                                            label = {
                                                Text(
                                                    "App size: $appSize",
                                                )
                                                VerticalDivider(modifier = Modifier
                                                    .height(20.dp)
                                                    .padding(5.dp), thickness = DividerDefaults.Thickness, color = Orange)
                                                Text(
                                                    "User data: $appUserDataSize",
                                                )
                                                VerticalDivider(modifier = Modifier
                                                    .height(20.dp)
                                                    .padding(5.dp), thickness = DividerDefaults.Thickness, color = Orange)
                                                Text(
                                                    "Cache: $appCacheSize",
                                                )
                                            }
                                        )

                                        InputChip(
                                            selected = true,
                                            onClick = {},
                                            shapes = InputChipDefaults.shapes(),
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = Color.White
                                            ),
                                            label = {
                                                Text(
                                                    "Total size: ${formatAppInstalledSize(totalAppSize)}",
                                                    color = Orange,
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        )

                                            InputChip(
                                                selected = true,
                                                onClick = {},
                                                shapes = InputChipDefaults.shapes(),
                                                colors = FilterChipDefaults.filterChipColors(
                                                    selectedContainerColor = Color.Gray
                                                ),
                                                label = { Text( "Frontend: Jetpack Compose") }
                                            )

                                            Spacer(modifier = Modifier.width(8.dp))

                                            InputChip(
                                                selected = true,
                                                onClick = {},
                                                shapes = InputChipDefaults.shapes(),
                                                label = { Text( "Backend: Supabase + Drime.cloud (as CDN)") }
                                            )
                                    }

                                    if (canInstallPackages) {
                                        Spacer(modifier = Modifier.height(12.dp))

                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.Center
                                        ) {
                                            Text(
                                                text = "✓",
                                                color = Color(0xFF4CAF50),
                                                fontSize = 18.sp,
                                                fontWeight = FontWeight.Bold
                                            )

                                            Spacer(modifier = Modifier.width(6.dp))

                                            Text(
                                                text = "Installer granted. Updates should work fine",
                                                color = Color(0xFF4CAF50),
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Medium
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(8.dp))
                                    OutlinedButton(
                                        onClick = {
                                            showChangelog = true
                                        },
                                        border = BorderStroke(1.dp, Orange),
                                        colors = ButtonDefaults.outlinedButtonColors(
                                            contentColor = Orange
                                        )
                                    ) {
                                        Text("Changelog", color = Orange)
                                    }
                                    Spacer(modifier = Modifier.height(16.dp))

                                    OutlinedButton(
                                        onClick = {
                                            if (availableUpdate != null) {
                                                // An update is already available.
                                                showUpdateDialog = true
                                            } else {
                                                // No known update. Perform a manual check.
                                                updateScope.launch {
                                                    isCheckingForUpdate = true
                                                    updateCheckMessage = null

                                                    try {
                                                        availableUpdate = UpdateRepository.checkForUpdate()

                                                        updateCheckMessage =
                                                            if (availableUpdate != null) {
                                                                "A new version is available!"
                                                            } else {
                                                                "You're using the latest version."
                                                            }

                                                    } catch (_: Exception) {
                                                        updateCheckMessage =
                                                            "Unable to check for updates. Please try again."
                                                    } finally {
                                                        isCheckingForUpdate = false
                                                    }
                                                }
                                            }
                                        },
                                        enabled = !isCheckingForUpdate,
                                        border = BorderStroke(1.dp, Orange),
                                        colors = ButtonDefaults.outlinedButtonColors(
                                            contentColor = Orange
                                        )
                                    ) {
                                        if (isCheckingForUpdate) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(18.dp),
                                                color = Orange,
                                                strokeWidth = 2.dp
                                            )

                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text("Checking...")
                                        } else {
                                            Text("↻", fontSize = 20.sp)

                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                if (availableUpdate != null) "Update Now"
                                                else "Check for Updates"
                                            )
                                        }
                                    }

                                    updateCheckMessage?.let { message ->
                                        Spacer(modifier = Modifier.height(8.dp))

                                        Text(
                                            text = message,
                                            color = if (availableUpdate != null) Orange else MaterialTheme.colorScheme.onSurfaceVariant,
                                            style = MaterialTheme.typography.bodySmall,
                                            textAlign = TextAlign.Center
                                        )
                                    }

                                }
                            }
                        } else {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text("👤", fontSize = 64.sp)

                                Spacer(modifier = Modifier.height(16.dp))

                                Text(
                                    "Account",
                                    color = TextPrimary,
                                    fontSize = 24.sp,
                                    fontWeight = FontWeight.Bold
                                )

                                Text(
                                    "Customer accounts are coming soon.",
                                    color = TextSecondary,
                                    fontSize = 14.sp
                                )

                                Spacer(modifier = Modifier.height(28.dp))

                                Button(
                                    onClick = {
                                        showAdminLogin = true
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Orange
                                    )
                                ) {
                                    Text("Login", color = Color.White)
                                }
                            }
                        }
                    }
                    FloatingBottomNavigation(
                        selectedTab = selectedTab,
                        onTabSelected = { selectedTab = it },
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 16.dp)
                    )
                }
            }
        }
    }
    //logout dialog
    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = {
                showLogoutDialog = false
            },
            title = {
                Text("Confirm Logout")
            },
            text = {
                Text("Are you sure you want to log out of the admin dashboard?")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showLogoutDialog = false

                        scope.launch {
                            try {
                                AuthRepository.signOut()
                            } finally {
                                isAdmin = false
                                selectedTab = "Account"
                            }
                        }
                    }
                ) {
                    Text(
                        "Logout",
                        color = Color(0xFFFF8A00)
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showLogoutDialog = false
                    }
                ) {
                    Text("Cancel")
                }
            },
            containerColor = Color(0xFF202127),
            titleContentColor = Color.White,
            textContentColor = Color.LightGray
        )
    }
// show update dialog
    if (showUpdateDialog && availableUpdate != null) {
        UpdateDialog(
            version = currentAppVersion,
            newVersion = availableUpdate!!.version,
            versionCode = appVersionCode,
            newVersionCode = availableUpdate!!.versionCode,
            currentSize = appSize,
            newSize = when {
                newApkSize >= 0L -> formatAppInstalledSize(newApkSize)
                newApkSize == -2L -> "Unavailable"
                else -> "Checking..."
            },
            changelog = availableUpdate!!.changelog,
            isDownloading = isDownloadingUpdate,
            downloadProgress = downloadProgress,
            downloadedSize = formatAppInstalledSize(downloadedBytes),
            totalDownloadSize = if (totalDownloadBytes > 0L) {
                formatAppInstalledSize(totalDownloadBytes)
            } else {
                "Unknown"
            },
            isDownloaded = isUpdateDownloaded,
            errorMessage = downloadError,
            onDownload = {
                startUpdateDownload()
            },

            onCancelDownload = {
                updateDownloadJob?.cancel()
            },

            onInstall = {
                val apkFile = downloadedApk

                if (apkFile != null && apkFile.exists()) {
                    try {
                        isInstallerLaunched = true
                        UpdateApkManager.installApk(
                            context = appContext,
                            apkFile = apkFile
                        )
                    } catch (e: Exception) {
                        downloadError = e.message ?: "Unable to open the installer."
                        isInstallerLaunched = false
                    }
                } else {
                    downloadError = "The downloaded APK could not be found. Please download it again."
                    isUpdateDownloaded = false
                }
            },

            onRedownload = {
                startUpdateDownload()
            },

            onClose = {
                showUpdateDialog = false

                val update = availableUpdate

                if (update != null) {
                    try {
                        val installedVersionCode = context.packageManager
                            .getPackageInfo(context.packageName, 0)
                            .longVersionCode

                        if (installedVersionCode >= update.versionCode.toLong()) {
                            // The update is installed. Clear the old update.
                            availableUpdate = null
                            isUpdateBannerDismissed = true
                            updateCheckMessage = "You're using the latest version."
                        } else {
                            // The update is still available. Show the banner again.
                            isUpdateBannerDismissed = false
                        }
                    } catch (_: Exception) {
                        // If we can't verify the installed version, show the banner.
                        isUpdateBannerDismissed = false
                    }
                }
            }
        )
    }

// changelog dialog
    if (showChangelog) {
        val resources= LocalResources.current
        val changelogScrollState = rememberScrollState()
        val changelog = remember {
            resources.openRawResource(R.raw.changelog)
                .bufferedReader()
                .use { it.readText() }
        }
        AlertDialog(
            modifier = Modifier.fillMaxWidth(),
            onDismissRequest = { },
            title = { Text("What's new")},
            text = {
                Box(
                    modifier = Modifier
                        .size(width = 600.dp, height = 300.dp)
                ) {
                        Column(
                            modifier = Modifier
                                .verticalScroll(changelogScrollState)
                        ) {
                            Text(
                                text = changelog,
                                color = TextPrimary,
                                fontSize = 14.sp
                            )
                        }
                        AppScrollStateScrollbar(
                            scrollState = changelogScrollState,
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .fillMaxHeight(),
//                                .padding(vertical = 8.dp, horizontal = 3.dp),
                            thickness = 2f
                        )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { showChangelog = false }
                ) {
                    Text("OKAY", color = Orange)
                }
            },
        )
    }
}

@Composable
fun ProductCard(
    product: Product,
    currencySymbol: String,
    isWishlisted: Boolean,
    onClick: () -> Unit,
    onWishlistClick: () -> Unit
) {

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = CardDark
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),

            verticalAlignment = Alignment.CenterVertically
        ) {

            /// Product image

            Box(
                modifier = Modifier
                    .size(92.dp)
                    .background(
                        color = SurfaceDark,
                        shape = RoundedCornerShape(14.dp)
                    )
            ) {
                if (product.imageUrl != null) {
                    AsyncImage(
                        model = product.imageUrl,
                        contentDescription = product.name,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(14.dp)),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            product.emoji,
                            fontSize = 39.sp
                        )
                    }
                }
            }


            Spacer(modifier = Modifier.width(14.dp))

            Box(
                modifier = Modifier.weight(1f)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(end = 36.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        product.brand.uppercase(),
                        color = Orange,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )

                    Text(
                        product.name,
                        color = TextPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )

                    product.partNumber?.takeIf { it.isNotBlank() }?.let { partNumber ->
                        Text(
                            "Part No: $partNumber",
                            color = TextSecondary,
                            fontSize = 11.sp
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = if (product.quantity > 0)
                                Color(0xFF183B2B)
                            else
                                Color(0xFF472323),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = if (product.quantity > 0)
                                    "In Stock"
                                else
                                    "Out of Stock",
                                color = if (product.quantity > 0)
                                    Green
                                else
                                    Color(0xFFFF7777),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(
                                    horizontal = 8.dp,
                                    vertical = 4.dp
                                )
                            )
                        }

                        Spacer(modifier = Modifier.width(7.dp))

                        Text(
                            "${product.quantity} available",
                            color = TextSecondary,
                            fontSize = 10.sp
                        )
                    }

                    Text(
                        text = "$currencySymbol${NumberFormat
                            .getNumberInstance(Locale.forLanguageTag("en-US"))
                            .format(product.price)}",
                        color = TextPrimary,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                // Wishlist heart button
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(28.dp)
                        .clickable { onWishlistClick() },
                    shape = CircleShape,
                    color = SurfaceDark
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = if (isWishlisted) "♥" else "♡",
                            color = if (isWishlisted) Orange else Color.White,
                            fontSize = 19.sp
                        )
                    }
                }
            }
        }
    }
}

// detail screen
@Composable
fun ProductDetailsScreen(
    product: Product,
    onBack: () -> Unit,
    isAddedToWishlist: Boolean,
    onAddToWishlist: () -> Unit,
    currencyText: String
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF121212))
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
    ) {

        // Back buttonBackgroundDark
        TextButton(onClick = onBack) {
            Text(
                text = "◀ Back to Store",
                color = Orange
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Product image
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(260.dp)
                .background(
                    SurfaceDark,
                    RoundedCornerShape(20.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            if (product.imageUrl != null) {
                AsyncImage(
                    model = product.imageUrl,
                    contentDescription = product.name,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Fit
                )
            } else {
                Text(
                    text = product.emoji,
                    fontSize = 100.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Brand
        Text(
            text = product.brand,
            color = Orange,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(8.dp))

        // Product name
        Text(
            text = product.name,
            color = Color.White,
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Part number
        product.partNumber?.takeIf { it.isNotBlank() }?.let { partNumber ->
            Text(
                text = "Part No: $partNumber",
                color = Color.Gray,
                fontSize = 14.sp
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Price
        Text(
            text = "$currencyText${"%,.2f".format(product.price)}",
            color = Orange,
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Stock availability
        Text(
            text = if (product.quantity > 0) {
                "In Stock • ${product.quantity} available"
            } else {
                "Out of Stock"
            },
            color = if (product.quantity > 0) Color(0xFF4CAF50) else Color.Red,
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium
        )

        Spacer(modifier = Modifier.height(24.dp))

        // Description
        Text(
            text = "Product Description",
            color = Color.White,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = product.description?.takeIf { it.isNotBlank() }
                ?: "No description available for this product.",
            color = Color.LightGray,
            fontSize = 15.sp,
            lineHeight = 24.sp
        )

        Spacer(modifier = Modifier.height(20.dp))

        FilledTonalButton(
            modifier = Modifier.fillMaxWidth(),
            enabled = true,
            colors = ButtonDefaults.buttonColors(),
            elevation = ButtonDefaults.filledTonalButtonElevation(
                defaultElevation = 1.dp,
                disabledElevation = 1.dp
            ),
            onClick = { onAddToWishlist() }
        ) {
            Text( if (isAddedToWishlist) "Remove from wishlist" else "Add to wishlist")
        }
    }
}

// nav bottom bar
@Composable
fun FloatingBottomNavigation(
    selectedTab: String,
    onTabSelected: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val tabs = listOf(
        Triple("Store", "⌂", "Store"),
        Triple("Wishlist", "♡", "Wishlist"),
        Triple("Account", "♙", "Account")
    )

    Surface(
        modifier = modifier,
        color = Color(0xFF25262D),
        shape = RoundedCornerShape(32.dp),
        shadowElevation = 12.dp
    ) {
        Row(
            modifier = Modifier.padding(6.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            tabs.forEach { [tab, symbol, label] ->

                val isSelected = selectedTab == tab

                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(28.dp))
                        .background(
                            if (isSelected) Orange
                            else Color.Transparent
                        )
                        .clickable {
                            onTabSelected(tab)
                        }
                        .padding(
                            horizontal = 16.dp,
                            vertical = 10.dp
                        ),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = symbol,
                        fontSize = 21.sp,
                        color = if (isSelected) {
                            Color(0xFF171717)
                        } else {
                            TextSecondary
                        }
                    )

                    Text(
                        text = label,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isSelected) {
                            Color(0xFF171717)
                        } else {
                            TextSecondary
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun InventoryScreen(
    onBack: () -> Unit
) {
    var inventoryItems by remember {
        mutableStateOf<List<InventoryItem>>(emptyList())
    }

    var selectedProduct by remember {
        mutableStateOf<InventoryItem?>(null)
    }

    var selectedStockFilter by remember {
        mutableStateOf<String?>(null)
    }

    val scope = rememberCoroutineScope()

    var refreshKey by remember {
        mutableIntStateOf(0)
    }

    var isUpdatingStock by remember {
        mutableStateOf(false)
    }

    var stockAdjustmentError by remember {
        mutableStateOf<String?>(null)
    }

    var isLoading by remember {
        mutableStateOf(true)
    }

    var error by remember {
        mutableStateOf<String?>(null)
    }

    LaunchedEffect(refreshKey) {
        isLoading = true
        error = null

        try {
            inventoryItems = withContext(Dispatchers.IO) {
                CatalogRepository.getInventoryItems()
            }
        } catch (e: Exception) {
            error = getFriendlyAdminError(e)
        } finally {
            isLoading = false
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF121212))
            .padding(horizontal = 24.dp),
        contentPadding = PaddingValues(
            top = 24.dp,
            bottom = 24.dp
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
        TextButton(onClick = onBack) {
            Text(
                "◀ Back to Dashboard",
                color = Color(0xFFFF8A00)
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            "Inventory Management",
            color = Color.White,
            fontSize = 25.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            "Manage your product stock and quantities.",
            color = Color(0xFFAAAAAA),
            fontSize = 14.sp
        )

        Spacer(modifier = Modifier.height(24.dp))

            }

        item {
            when {
                isLoading -> {
                    CircularProgressIndicator(
                        color = Color(0xFFFF8A00)
                    )
                }

                error != null -> {
                    Text(
                        text = error ?: "Unable to load inventory.",
                        color = Color(0xFFFF7777)
                    )
                }

                else -> {
                    val totalProducts = inventoryItems.size
                    val totalStock = inventoryItems.sumOf { it.quantity }
                    val outOfStock = inventoryItems.count { it.quantity == 0 }
                    val inStock = inventoryItems.count {
                        it.quantity > it.lowStockThreshold
                    }
                    val lowStock = inventoryItems.count {
                        it.quantity > 0 &&
                                it.quantity <= it.lowStockThreshold
                    }

                    Column(
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        InventoryStatCard(
                            title = "Total Products",
                            value = totalProducts.toString(),
                            icon = "📦"
                        )

                        InventoryStatCard(
                            title = "Total Stock Units",
                            value = totalStock.toString(),
                            icon = "📊"
                        )

                        InventoryStatCard(
                            title = "In Stock",
                            value = inStock.toString(),
                            icon = "✅",
                            onClick = {
                                selectedStockFilter =
                                    if (selectedStockFilter == "In Stock") null
                                    else "In Stock"
                            },
                            isSelected = selectedStockFilter == "In Stock"
                        )

                        InventoryStatCard(
                            title = "Low Stock",
                            value = lowStock.toString(),
                            icon = "⚠️",
                            onClick = {
                                selectedStockFilter =
                                    if (selectedStockFilter == "Low Stock") null
                                    else "Low Stock"
                            },
                            isSelected = selectedStockFilter == "Low Stock"
                        )

                        InventoryStatCard(
                            title = "Out of Stock",
                            value = outOfStock.toString(),
                            icon = "🚫",
                            onClick = {
                                selectedStockFilter =
                                    if (selectedStockFilter == "Out of Stock") null
                                    else "Out of Stock"
                            },
                            isSelected = selectedStockFilter == "Out of Stock"
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        Text(
                            "PRODUCT STOCK",
                            color = Color(0xFFFF8A00),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 2.sp
                        )

                    }
                }
            }
        }

        items(
            items = inventoryItems.filter { item ->
                when (selectedStockFilter) {
                    "In Stock" ->
                        item.quantity > item.lowStockThreshold

                    "Low Stock" ->
                        item.quantity > 0 &&
                                item.quantity <= item.lowStockThreshold

                    "Out of Stock" ->
                        item.quantity == 0

                    else -> true
                }
            },
            key = { it.productId }
        ) { item ->
            InventoryProductCard(
                item = item,
                onClick = {
                    selectedProduct = item
                }
            )
        }
    }

    selectedProduct?.let { product ->
        StockAdjustmentDialog(
            item = product,
            isUpdating = isUpdatingStock,
            error = stockAdjustmentError,
            onDismiss = {
                if (!isUpdatingStock) {
                    selectedProduct = null
                    stockAdjustmentError = null
                }
            },
            onConfirm = { quantityChange, reason ->
                scope.launch {
                    isUpdatingStock = true
                    stockAdjustmentError = null

                    try {
                        withContext(Dispatchers.IO) {
                            CatalogRepository.adjustProductStock(
                                productId = product.productId,
                                quantityChange = quantityChange,
                                reason = reason.ifBlank { null }
                            )
                        }

                        selectedProduct = null
                        refreshKey++

                    } catch (e: Exception) {
                        stockAdjustmentError = getFriendlyAdminError(e)
                    } finally {
                        isUpdatingStock = false
                    }
                }
            }
        )
    }
}

@Composable
fun InventoryStatCard(
    title: String,
    value: String,
    icon: String,
    onClick: (() -> Unit)? = null,
    isSelected: Boolean = false
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = onClick != null) {
                onClick?.invoke()
            },
        shape = RoundedCornerShape(16.dp),
        color = if (isSelected) Color(0xFF3A2A1A)
        else Color(0xFF202127),
        border = if (isSelected) {
            BorderStroke(1.dp, Color(0xFFFF8A00))
        } else null
    ) {
        Row(
            modifier = Modifier.padding(20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                icon,
                fontSize = 30.sp
            )

            Spacer(modifier = Modifier.width(16.dp))

            Column {
                Text(
                    title,
                    color = Color(0xFFAAAAAA),
                    fontSize = 13.sp
                )

                Text(
                    value,
                    color = Color.White,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun InventoryProductCard(
    item: InventoryItem,
    onClick: () -> Unit = {}
)  {
    val stockColor = when {
        item.quantity == 0 -> Color(0xFFFF7777)
        item.quantity <= item.lowStockThreshold -> Color(0xFFFFB74D)
        else -> Color(0xFF4CAF50)
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(14.dp),
        color = Color(0xFF202127)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Text(
                item.productName,
                color = Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )

            Text(
                "${item.brand ?: "Unknown brand"} • ${item.categoryName}",
                color = Color(0xFFAAAAAA),
                fontSize = 12.sp
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Stock: ${item.quantity}",
                    color = stockColor,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    when {
                        item.quantity == 0 -> "Out of Stock"
                        item.quantity <= item.lowStockThreshold -> "Low Stock"
                        else -> "In Stock"
                    },
                    color = stockColor,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }

    Spacer(modifier = Modifier.height(10.dp))
}

@Composable
fun StockAdjustmentDialog(
    item: InventoryItem,
    isUpdating: Boolean,
    error: String?,
    onDismiss: () -> Unit,
    onConfirm: (Int, String) -> Unit
) {
    var quantityText by remember {
        mutableStateOf("")
    }

    var reason by remember {
        mutableStateOf("")
    }

    var isAddingStock by remember {
        mutableStateOf(true)
    }

    val enteredQuantity = quantityText.toIntOrNull() ?: 0

    val previewStock = if (isAddingStock) {
        item.quantity + enteredQuantity
    } else {
        item.quantity - enteredQuantity
    }

    val showStockPreview =
        enteredQuantity > 0 &&
                previewStock != item.quantity &&
                previewStock >= 0

    AlertDialog(
        onDismissRequest = {},
        containerColor = Color(0xFF202127),
        title = {
            Text(
                "Adjust Stock",
                color = Color.White
            )
        },

        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    item.productName,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Current stock: ${item.quantity}",
                        color = Color(0xFFAAAAAA),
                        fontSize = 13.sp
                    )

                    if (showStockPreview) {
                        Text(
                            "New stock: $previewStock",
                            color = Color(0xFFFF8A00),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = isAddingStock,
                        onClick = { isAddingStock = true },
                        label = { Text("Add Stock") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Color(0xFFFF8A00),
                            selectedLabelColor = Color.Black,
                            labelColor = Color.White
                        )
                    )

                    FilterChip(
                        selected = !isAddingStock,
                        onClick = { isAddingStock = false },
                        label = { Text("Remove Stock") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Color(0xFFFF8A00),
                            selectedLabelColor = Color.Black,
                            labelColor = Color.White
                        )
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(
                        onClick = {
                            val current = quantityText.toIntOrNull() ?: 0
                            quantityText = if (current > 1) {
                                (current - 1).toString()
                            } else {
                                ""
                            }
                        },
                        enabled = !isUpdating && enteredQuantity > 0
                    ) {
                        Text(
                            "−",
                            color = Color.White,
                            fontSize = 24.sp
                        )
                    }

                    OutlinedTextField(
                        value = quantityText,
                        onValueChange = { newValue ->
                            if (newValue.all { it.isDigit() }) {
                                val entered = newValue.toIntOrNull() ?: 0

                                quantityText = if (!isAddingStock && entered > item.quantity) {
                                    item.quantity.toString()
                                } else {
                                    newValue
                                }
                            }
                        },
                        label = {
                            Text("Quantity")
                        },
                        placeholder = {
                            Text("Enter quantity")
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Number
                        ),
                        modifier = Modifier.weight(1f),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = Color(0xFFFF8A00),
                            unfocusedBorderColor = Color(0xFF666666),
                            focusedLabelColor = Color(0xFFFF8A00),
                            unfocusedLabelColor = Color(0xFFAAAAAA),
                            cursorColor = Color(0xFFFF8A00)
                        )
                    )

                    IconButton(
                        onClick = {
                            val current = quantityText.toIntOrNull() ?: 0

                            if (current < Int.MAX_VALUE) {
                                val next = current + 1

                                quantityText = if (!isAddingStock && next > item.quantity) {
                                    item.quantity.toString()
                                } else {
                                    next.toString()
                                }
                            }
                        },
                        enabled = !isUpdating && (
                                enteredQuantity < Int.MAX_VALUE &&
                                        (isAddingStock || enteredQuantity < item.quantity)
                                )
                    ) {
                        Text(
                            "+",
                            color = Color(0xFFFF8A00),
                            fontSize = 24.sp
                        )
                    }
                }

                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text("Reason (optional)") },
                    placeholder = {
                        Text("e.g. New stock received, damaged parts")
                    },
                    minLines = 2,
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = Color(0xFFFF8A00),
                        unfocusedBorderColor = Color(0xFF666666),
                        focusedLabelColor = Color(0xFFFF8A00),
                        unfocusedLabelColor = Color(0xFFAAAAAA),
                        cursorColor = Color(0xFFFF8A00)
                    )
                )

                if (error != null) {
                    Text(
                        text = error,
                        color = Color(0xFFFF7777),
                        fontSize = 13.sp
                    )
                }

                if (isUpdating) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        color = Color(0xFFFF8A00),
                        strokeWidth = 2.dp
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val quantity = quantityText.toIntOrNull() ?: 0

                    if (quantity > 0) {
                        val change = if (isAddingStock) {
                            quantity
                        } else {
                            -quantity
                        }

                        onConfirm(change, reason.trim())
                    }
                },
                enabled = !isUpdating && quantityText.toIntOrNull()?.let {
                    it > 0 && (isAddingStock || it <= item.quantity)
                } == true,
            ) {
                Text(
                    "Confirm",
                    color = Color(0xFFFF8A00)
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isUpdating
            ) {
                Text(
                    "Cancel",
                    color = Color(0xFFAAAAAA)
                )
            }
        }
    )
}

@Composable
fun StockMovementHistoryScreen(
    onBack: () -> Unit
) {
    var movements by remember {
        mutableStateOf<List<StockMovementItem>>(emptyList())
    }

    var searchQuery by remember {
        mutableStateOf("")
    }

    var selectedFilter by remember {
        mutableStateOf("All")
    }

    var isLoading by remember {
        mutableStateOf(true)
    }

    var error by remember {
        mutableStateOf<String?>(null)
    }

    LaunchedEffect(Unit) {
        isLoading = true
        error = null

        try {
            movements = withContext(Dispatchers.IO) {
                CatalogRepository.getStockMovementItems()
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
            .background(Color(0xFF121212))
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = onBack) {
                Text(
                    "◀ Back",
                    color = Color(0xFFFF8A00)
                )
            }

            Text(
                text = "Stock Movement History",
                color = Color.White,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )
        }

// search box
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 16.dp),
            placeholder = {
                Text("Search by product name...")
            },
            singleLine = true,
            leadingIcon = {
                Text("🔍")
            },
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White,
                focusedBorderColor = Color(0xFFFF8A00),
                unfocusedBorderColor = Color(0xFF666666),
                focusedLabelColor = Color(0xFFFF8A00),
                unfocusedLabelColor = Color(0xFFAAAAAA),
                cursorColor = Color(0xFFFF8A00)
            )
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("All", "Stock Added", "Stock Removed").forEach { filter ->
                FilterChip(
                    selected = selectedFilter == filter,
                    onClick = {
                        selectedFilter = filter
                    },
                    label = {
                        Text(filter)
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = Color(0xFFFF8A00),
                        selectedLabelColor = Color.Black,
                        labelColor = Color.White
                    )
                )
            }
        }

        when {
            isLoading -> {
                CircularProgressIndicator(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .padding(24.dp),
                    color = Color(0xFFFF8A00)
                )
            }

            error != null -> {
                Text(
                    text = error ?: "Unable to load stock history.",
                    color = Color(0xFFFF7777),
                    modifier = Modifier.padding(16.dp)
                )
            }

            movements.isEmpty() -> {
                Text(
                    text = "No stock movements yet.",
                    color = Color(0xFFAAAAAA),
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .padding(24.dp)
                )
            }
        }

// search filters
        val filteredMovements = movements.filter { movement ->

            val matchesSearch = movement.productName.contains(
                searchQuery.trim(),
                ignoreCase = true
            )

            val matchesFilter = when (selectedFilter) {
                "Stock Added" -> movement.quantityChange > 0
                "Stock Removed" -> movement.quantityChange < 0
                else -> true
            }

            matchesSearch && matchesFilter
        }

        if (!isLoading && error == null && movements.isNotEmpty()) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {

                // search blank filter
                if (filteredMovements.isEmpty()) {
                    item {
                        Text(
                            text = "No matching stock movements found.",
                            color = Color(0xFFAAAAAA),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            textAlign = TextAlign.Center
                        )
                    }
                }

                items(
                    items = filteredMovements,
                    key = { it.id }
                ) { movement ->

                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = Color(0xFF202127),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = movement.productName,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )

                                Text(
                                    text = if (movement.quantityChange > 0) {
                                        "Added +${movement.quantityChange}"
                                    } else {
                                        "Removed ${movement.quantityChange}"
                                    },
                                    color = if (movement.quantityChange > 0) {
                                        Color(0xFF4CAF50)
                                    } else {
                                        Color(0xFFFF7777)
                                    },
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                            }

                            Text(
                                text = movement.reason?.takeIf { it.isNotBlank() }
                                    ?: "No reason provided",
                                color = Color(0xFFAAAAAA),
                                fontSize = 13.sp
                            )

                            Text(
                                text = formatStockMovementDate(movement.createdAt),
                                color = Color(0xFF777777),
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }
        }
    }
}