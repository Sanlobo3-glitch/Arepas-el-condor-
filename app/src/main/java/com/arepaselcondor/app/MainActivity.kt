package com.arepaselcondor.app

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale

private fun formatCOP(value: Int): String {
    return "$ " + String.format(Locale.US, "%,d", value).replace(',', '.')
}

private const val MAX_PRODUCT_QUANTITY = 1000

class MainActivity : ComponentActivity() {
    override fun onResume() {
        super.onResume()
        AppUpdateManager.cleanupInstalledUpdate(this)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            )
        )

        setContent {
            val notificationPermissionLauncher =
                rememberLauncherForActivityResult(
                    ActivityResultContracts.RequestPermission()
                ) { }

            LaunchedEffect(Unit) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    delay(1500)

                    if (
                        ContextCompat.checkSelfPermission(
                            this@MainActivity,
                            Manifest.permission.POST_NOTIFICATIONS
                        ) != PackageManager.PERMISSION_GRANTED
                    ) {
                        notificationPermissionLauncher.launch(
                            Manifest.permission.POST_NOTIFICATIONS
                        )
                    }
                }
            }

            MaterialTheme(
                colorScheme = lightColorScheme(
                    primary = CondorGreen,
                    onPrimary = Color.White,
                    secondary = CondorLime,
                    onSecondary = CondorInk,
                    tertiary = CondorOrange,
                    background = CondorCream,
                    onBackground = CondorInk,
                    surface = Color.White,
                    onSurface = CondorInk
                )
            ) {
                Surface(modifier = Modifier.fillMaxSize(), color = CondorCream) {
                    CondorApp()
                }
            }
        }
    }
}

@Composable
fun CondorApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showSplash by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        delay(2200)
        showSplash = false
    }

    LaunchedEffect(Unit) {
        try {
            FirebaseMessaging.getInstance().token.addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    val token = task.result
                    scope.launch {
                        try {
                            SupabaseSession.registerDeviceToken(context, token)
                        } catch (_: Exception) {
                            // El registro FCM no debe interrumpir la aplicación.
                        }
                    }
                }
            }
        } catch (_: Exception) {
            // Firebase no debe afectar el funcionamiento de los pedidos.
        }
    }

    if (showSplash) {
        CondorSplash()
    } else {
        CondorHome()
    }
}

@Composable
fun CondorSplash() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(CondorGreenDark, CondorGreen, Color(0xFF6BA43A))
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .statusBarsPadding()
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Image(
                painter = painterResource(R.drawable.logo_condor),
                contentDescription = "Arepas El Cóndor",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(210.dp)
                    .shadow(16.dp, CircleShape)
                    .clip(CircleShape)
                    .border(5.dp, CondorLime, CircleShape)
            )

            Spacer(modifier = Modifier.height(28.dp))

            Text(
                "AREPAS EL CÓNDOR",
                color = Color.White,
                fontSize = 27.sp,
                fontWeight = FontWeight.Black
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                "100% NATURAL",
                color = CondorLime,
                fontSize = 17.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 4.sp
            )

            Spacer(modifier = Modifier.height(18.dp))

            Box(
                modifier = Modifier
                    .width(65.dp)
                    .height(4.dp)
                    .background(CondorLime, RoundedCornerShape(4.dp))
            )

            Spacer(modifier = Modifier.height(22.dp))

            Text(
                "Tradición, sabor y calidad",
                color = Color.White.copy(alpha = 0.9f),
                fontSize = 15.sp
            )

            Spacer(modifier = Modifier.height(30.dp))

            CircularProgressIndicator(
                modifier = Modifier.size(30.dp),
                color = CondorLime,
                strokeWidth = 3.dp
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CondorHome() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    // El carrito se recupera del almacenamiento local del dispositivo.
    val cart = remember {
        mutableStateMapOf<String, Int>().apply {
            putAll(CartStorage.load(context))
        }
    }
    val manualQuantities = remember { mutableStateMapOf<String, String>() }

    val snackbarHostState = remember { SnackbarHostState() }

    fun removeFromCart(productId: String) {
        val previousQuantity = cart[productId] ?: return
        cart.remove(productId)

        scope.launch {
            val result = snackbarHostState.showSnackbar(
                message = "Producto eliminado",
                actionLabel = "Deshacer",
                withDismissAction = true
            )

            if (result == SnackbarResult.ActionPerformed && productId !in cart) {
                cart[productId] = previousQuantity
            }
        }
    }

    // Guarda automáticamente cada cambio del carrito.
    LaunchedEffect(cart.toMap()) {
        CartStorage.save(context, cart.toMap())
    }
    var showOrder by remember { mutableStateOf(false) }
    var showCustomerForm by remember { mutableStateOf(false) }
    var showMyOrders by remember { mutableStateOf(false) }
    var showCustomerProfile by remember { mutableStateOf(false) }
    var selectedCategory by remember { mutableStateOf("Todos") }
    var selectedProduct by remember { mutableStateOf<CondorProduct?>(null) }

    var catalog by remember { mutableStateOf<List<CondorProduct>>(emptyList()) }
    var catalogLoading by remember { mutableStateOf(true) }
    var catalogError by remember { mutableStateOf("") }

    fun reloadCatalog() {
        catalogLoading = true
        catalogError = ""
        scope.launch {
            try {
                val session = SupabaseSession.getOrCreate(context)
                catalog = SupabaseCatalog.load(context, session)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                catalogError = e.message ?: "No se pudo cargar el menú."
            } finally {
                catalogLoading = false
            }
        }
    }

    LaunchedEffect(Unit) {
        // Muestra de inmediato el último menú guardado y lo actualiza en segundo plano
        val cached = SupabaseCatalog.loadCached(context)
        if (cached.isNotEmpty()) catalog = cached
        reloadCatalog()
    }

    val productsById = catalog.associateBy { it.id }

    // Si el administrador oculta un producto que estaba en el carrito, se retira solo
    LaunchedEffect(catalog) {
        if (catalog.isNotEmpty()) {
            val ids = catalog.map { it.id }.toSet()
            cart.keys.filter { it !in ids }.forEach { cart.remove(it) }
        }
    }

    val cartCount = cart.values.sum()

    val cartTotal = cart.entries.sumOf { (id, quantity) ->
        (productsById[id]?.price ?: 0) * quantity
    }

    // Total real de arepas incluidas en unidades y paquetes
    val totalArepas = cart.entries.sumOf { (id, quantity) ->
        (productsById[id]?.arepasPerSale ?: 0) * quantity
    }

    // Total de libras solicitadas
    val totalLibras = cart.entries.sumOf { (id, quantity) ->
        if (productsById[id]?.saleUnit == "libra") quantity else 0
    }

    val categories = listOf("Todos") + catalog.map { it.category }.distinct()
    val menuScrollState = rememberScrollState()
    var menuViewportTopPx by remember { mutableStateOf(0f) }
    val categoryPositions = remember { mutableStateMapOf<String, Float>() }
    val menuTopRequester = remember { BringIntoViewRequester() }
    val categoryRequesters = remember(categories) {
        categories.filter { it != "Todos" }.associateWith {
            BringIntoViewRequester()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CondorCream)
    ) {
        Column(modifier = Modifier
            .fillMaxSize()
            .imePadding()
        ) {

            // ---------- Encabezado inmersivo
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
                    .background(CondorHeaderBrush)
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(
                        painter = painterResource(R.drawable.logo_condor),
                        contentDescription = "Logo Arepas El Cóndor",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(58.dp)
                            .clip(CircleShape)
                            .border(2.dp, CondorLime, CircleShape)
                    )

                    Spacer(modifier = Modifier.width(10.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "AREPAS EL CÓNDOR",
                            color = Color.White,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Black,
                            maxLines = 1
                        )
                        Text(
                            "100% NATURAL",
                            color = CondorLime,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 2.sp
                        )
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Color.White)
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CondorIcon(CondorIconType.Cart, CondorGreen, 20.dp)
                            Spacer(Modifier.width(7.dp))
                            Text(
                                "$cartCount",
                                color = CondorGreen,
                                fontWeight = FontWeight.Black,
                                fontSize = 15.sp
                            )
                        }
                    }
                }
            }

            // ---------- Categorías fijas debajo del encabezado
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.White)
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                categories.forEach { category ->
                    val selected = selectedCategory == category
                    Text(
                        category,
                        color = if (selected) Color.White else CondorGreen,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(if (selected) CondorGreen else CondorCream)
                            .clickable {
                                selectedCategory = category
                                scope.launch {
                                    if (category == "Todos") {
                                        menuTopRequester.bringIntoView()
                                    } else {
                                        val targetY = categoryPositions[category]
                                        if (targetY != null) {
                                            val target = (
                                                menuScrollState.value +
                                                targetY - menuViewportTopPx
                                            ).toInt().coerceAtLeast(0)
                                            menuScrollState.animateScrollTo(target)
                                        }
                                    }
                                }
                            }
                            .padding(horizontal = 15.dp, vertical = 9.dp)
                    )
                }
            }

            // ---------- Contenido desplazable
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .onGloballyPositioned {
                        menuViewportTopPx = it.positionInRoot().y
                    }
                    .verticalScroll(menuScrollState)
                    .padding(horizontal = 14.dp)
            ) {
                Spacer(modifier = Modifier.height(16.dp))

                // Banner principal
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(6.dp, RoundedCornerShape(24.dp))
                        .clip(RoundedCornerShape(24.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(CondorOrange, CondorOrangeLight)
                            )
                        )
                        .padding(22.dp)
                ) {
                    Column {
                        Text(
                            "¡El sabor que reúne a la familia!",
                            color = Color.White,
                            fontSize = 25.sp,
                            fontWeight = FontWeight.Black
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            "Tradición, sabor y calidad en cada arepa.",
                            color = Color.White.copy(alpha = 0.95f),
                            fontSize = 15.sp
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        Box(
                            modifier = Modifier
                                .width(55.dp)
                                .height(4.dp)
                                .background(CondorLime, RoundedCornerShape(4.dp))
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                AppUpdateCard()

                Spacer(modifier = Modifier.height(24.dp))

                Text(
                    "Nuestro menú",
                    color = CondorInk,
                    fontSize = 25.sp,
                    fontWeight = FontWeight.Black,
                    modifier = Modifier.bringIntoViewRequester(menuTopRequester)
                )

                Text(
                    "Agrega cantidades rápidas o escribe el pedido",
                    color = CondorInk.copy(alpha = 0.6f),
                    fontSize = 14.sp
                )

                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        if (catalogLoading) "Actualizando menú..." else "Menú actualizado",
                        color = CondorInk.copy(alpha = 0.6f),
                        fontSize = 12.sp,
                        modifier = Modifier.weight(1f)
                    )
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .clickable(enabled = !catalogLoading) { reloadCatalog() }
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CondorIcon(CondorIconType.Refresh, CondorGreen, 16.dp)
                        Spacer(Modifier.width(5.dp))
                        Text(
                            "Actualizar",
                            color = CondorGreen,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
if (catalog.isEmpty()) {
                    Spacer(modifier = Modifier.height(24.dp))

                    when {
                        catalogLoading -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(28.dp),
                                    color = CondorGreen,
                                    strokeWidth = 3.dp
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text("Cargando el menú...", fontWeight = FontWeight.Bold)
                            }
                        }

                        catalogError.isNotBlank() -> {
                            CondorBanner(catalogError, CondorRed)
                            Spacer(modifier = Modifier.height(10.dp))
                            CondorButton(
                                text = "Reintentar",
                                onClick = { reloadCatalog() },
                                height = 48.dp,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        else -> {
                            Text(
                                "Por ahora no hay productos disponibles. Vuelve a intentarlo más tarde.",
                                color = CondorInk.copy(alpha = 0.7f),
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
                // Se muestran todas las categorías; los chips desplazan hasta cada sección.
                catalog.groupBy { it.category }.forEach { (category, items) ->

                    Text(
                        category.uppercase(),
                        color = CondorOrange,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.5.sp,
                        modifier = Modifier
                            .onGloballyPositioned {
                                categoryPositions[category] = it.positionInRoot().y
                            }
                            .bringIntoViewRequester(categoryRequesters.getValue(category))
                            .padding(top = 20.dp, bottom = 8.dp)
                    )

                    items.chunked(2).forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            rowItems.forEach { product ->
                                Box(modifier = Modifier.weight(1f)) {
                                    ProductGridCard(
                                        product = product,
                                        quantity = cart[product.id] ?: 0,
                                        onClick = { selectedProduct = product }
                                    )
                                }
                            }
                            if (rowItems.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    "AREPAS EL CÓNDOR · Hechas con tradición",
                    modifier = Modifier.fillMaxWidth(),
                    color = CondorGreen,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(16.dp))
            }

            // ---------- Barra fija de compra: solo aparece con productos.
            if (cartCount > 0) {
            Surface(
                color = Color.White,
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                modifier = Modifier.fillMaxWidth(),
                shadowElevation = 12.dp
            ) {
                Column(
                    modifier = Modifier
                        .navigationBarsPadding()
                        .padding(horizontal = 14.dp)
                        .padding(top = 14.dp, bottom = 4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Presentaciones: $cartCount",
                                color = CondorInk,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "Arepas: $totalArepas · Libras: $totalLibras",
                                color = CondorInk.copy(alpha = 0.6f),
                                fontSize = 12.sp
                            )
                        }

                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                "TOTAL",
                                color = CondorInk.copy(alpha = 0.6f),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 1.5.sp
                            )
                            Text(
                                formatCOP(cartTotal),
                                color = CondorGreen,
                                fontSize = 23.sp,
                                fontWeight = FontWeight.Black
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    CondorButton(
                        text = "Revisar mi pedido",
                        onClick = { showOrder = true },
                        enabled = cartCount > 0,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
            }

            // ---------- Navegación inferior
            CondorBottomNavigation(
                selectedTab = "inicio",
                onHome = {
                    showMyOrders = false
                    showCustomerProfile = false
                    showOrder = false
                    showCustomerForm = false
                    selectedProduct = null
                },
                onOrders = {
                    showOrder = false
                    showCustomerForm = false
                    selectedProduct = null
                    showCustomerProfile = false
                    showMyOrders = true
                },
                onProfile = {
                    showOrder = false
                    showCustomerForm = false
                    selectedProduct = null
                    showMyOrders = false
                    showCustomerProfile = true
                }
            )
        }

        // ---------- Detalle individual del producto
        selectedProduct?.let { product ->
            val productId = product.id
            val quantity = cart[productId] ?: 0

            OverlayScreen(onBack = { selectedProduct = null }) {
                OverlayHeader(
                    title = product.name,
                    subtitle = product.presentation,
                    actionText = "Cerrar",
                    onAction = { selectedProduct = null }
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(14.dp)
                ) {
                    ProductCard(
                        product = product,
                        quantity = quantity,
                        manual = manualQuantities[productId] ?: "",
                        onManualChange = { input ->
                            val digits = input.filter { it.isDigit() }.take(4)
                            val current = cart[productId] ?: 0
                            val remaining = (MAX_PRODUCT_QUANTITY - current).coerceAtLeast(0)
                            val requested = digits.toIntOrNull()
                            if (digits.isEmpty() || (requested != null && requested <= remaining)) {
                                manualQuantities[productId] = digits
                            }
                        },
                        onQuick = { step ->
                            val current = cart[productId] ?: 0
                            val updated = (current + step).coerceIn(0, MAX_PRODUCT_QUANTITY)
                            if (updated == 0) {
                                removeFromCart(productId)
                            } else {
                                cart[productId] = updated
                            }
                        },
                        onAddManual = { amount ->
                            val current = cart[productId] ?: 0
                            if (amount in 1..(MAX_PRODUCT_QUANTITY - current)) {
                                cart[productId] = current + amount
                                manualQuantities[productId] = ""
                            }
                        },
                        onRemove = { removeFromCart(productId) }
                    )
                }
            }
        }

        // ---------- Pantallas a pantalla completa
        if (showOrder) {
            OrderSummaryScreen(
                cart = cart.toMap(),
                products = productsById,
                totalArepas = totalArepas,
                totalLibras = totalLibras,
                total = cartTotal,
                onClose = { showOrder = false },
                onContinue = {
                    showOrder = false
                    showCustomerForm = true
                },
                onQuantityChange = { productId, quantity ->
                    if (quantity <= 0) {
                        removeFromCart(productId)
                    } else {
                        cart[productId] = quantity.coerceAtMost(MAX_PRODUCT_QUANTITY)
                    }
                },
                onRemove = { productId ->
                    removeFromCart(productId)
                }
            )
        }

        // Formulario y creación segura del pedido en Supabase
        CustomerOrderDialog(
            cart = cart.toMap(),
            visible = showCustomerForm,
            onDismiss = {
                showCustomerForm = false
                showOrder = true
            },
            onFinish = {
                showCustomerForm = false
                showOrder = false
            },
            onOrderCreated = {
                cart.clear()
                manualQuantities.clear()
            }
        )

        if (showCustomerProfile) {
            CustomerAvatarDialog(
                onDismiss = { showCustomerProfile = false },
                bottomNavigation = {
                    CondorBottomNavigation(
                        selectedTab = "perfil",
                        onHome = {
                            showOrder = false
                            showCustomerForm = false
                            selectedProduct = null
                            showCustomerProfile = false
                            showMyOrders = false
                        },
                        onOrders = {
                            showCustomerProfile = false
                            showMyOrders = true
                        },
                        onProfile = {
                            showCustomerProfile = true
                            showMyOrders = false
                        }
                    )
                }
            )
        }

        if (showMyOrders) {
            CustomerOrdersDialog(
                onDismiss = { showMyOrders = false },
                bottomNavigation = {
                    CondorBottomNavigation(
                        selectedTab = "pedidos",
                        onHome = {
                            showOrder = false
                            showCustomerForm = false
                            selectedProduct = null
                            showCustomerProfile = false
                            showMyOrders = false
                        },
                        onOrders = {
                            showMyOrders = true
                            showCustomerProfile = false
                        },
                        onProfile = {
                            showMyOrders = false
                            showCustomerProfile = true
                        }
                    )
                }
            )
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
        )
    }
}

@Composable
private fun ProductGridCard(
    product: CondorProduct,
    quantity: Int,
    onClick: () -> Unit
) {
    val emoji = if (product.saleUnit == "libra") "🌽" else "🫓"

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        border = if (quantity > 0) BorderStroke(2.dp, CondorGreen) else null
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(112.dp)
                    .clip(RoundedCornerShape(15.dp))
                    .background(Color(0xFFFFF1D6)),
                contentAlignment = Alignment.Center
            ) {
                Text(emoji, fontSize = 42.sp)
                if (!product.imageUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = product.imageUrl,
                        contentDescription = product.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                if (quantity > 0) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                            .clip(RoundedCornerShape(50))
                            .background(CondorGreen)
                            .padding(horizontal = 9.dp, vertical = 5.dp)
                    ) {
                        Text(
                            "$quantity",
                            color = Color.White,
                            fontWeight = FontWeight.Black,
                            fontSize = 12.sp
                        )
                    }
                }
            }

            Text(
                product.name,
                color = CondorInk,
                fontWeight = FontWeight.Black,
                fontSize = 14.sp,
                maxLines = 2,
                minLines = 2
            )

            Text(
                product.presentation,
                color = CondorInk.copy(alpha = 0.6f),
                fontSize = 11.sp,
                maxLines = 2,
                minLines = 1
            )

            Text(
                formatCOP(product.price),
                color = CondorOrange,
                fontWeight = FontWeight.Black,
                fontSize = 17.sp
            )

            Text(
                "Ver producto  ›",
                color = CondorGreen,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp
            )
        }
    }
}

@Composable
private fun ProductCard(
    product: CondorProduct,
    quantity: Int,
    manual: String,
    onManualChange: (String) -> Unit,
    onQuick: (Int) -> Unit,
    onAddManual: (Int) -> Unit,
    onRemove: () -> Unit
) {
    val inCart = quantity > 0
    val emoji = if (product.saleUnit == "libra") "🌽" else "🫓"

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        border = if (inCart) BorderStroke(2.dp, CondorGreen) else null
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(76.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color(0xFFFFF1D6)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(emoji, fontSize = 32.sp)
                    if (!product.imageUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = product.imageUrl,
                            contentDescription = product.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        product.name,
                        fontWeight = FontWeight.Black,
                        color = CondorInk,
                        fontSize = 17.sp
                    )
                    Text(
                        product.presentation,
                        color = CondorInk.copy(alpha = 0.6f),
                        fontSize = 13.sp
                    )
                    Text(
                        "${formatCOP(product.price)} / ${product.saleUnit}",
                        color = CondorOrange,
                        fontWeight = FontWeight.Black,
                        fontSize = 15.sp
                    )
                }

                if (inCart) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(CondorGreen)
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            "$quantity",
                            color = Color.White,
                            fontWeight = FontWeight.Black,
                            fontSize = 15.sp
                        )
                    }
                }
            }

            if (inCart) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "En tu pedido: $quantity ${product.saleUnit}(s)",
                            color = CondorInk,
                            fontWeight = FontWeight.Bold
                        )
                        if (product.arepasPerSale > 0) {
                            Text(
                                "Equivale a ${quantity * product.arepasPerSale} arepas",
                                color = CondorGreen,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        Text(
                            formatCOP(product.price * quantity),
                            color = CondorGreen,
                            fontWeight = FontWeight.Black,
                            fontSize = 18.sp
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFE8F3E8))
                                .clickable { onQuick(-1) },
                            contentAlignment = Alignment.Center
                        ) {
                            Text("−", color = CondorGreen, fontSize = 23.sp, fontWeight = FontWeight.Black)
                        }
                        Text("$quantity", fontWeight = FontWeight.Black, color = CondorInk)
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFE8F3E8))
                                .clickable(enabled = quantity < MAX_PRODUCT_QUANTITY) { onQuick(1) },
                            contentAlignment = Alignment.Center
                        ) {
                            Text("+", color = CondorGreen, fontSize = 23.sp, fontWeight = FontWeight.Black)
                        }
                    }
                    CondorChip("Quitar", false, onRemove, CondorRed)
                }
            }

            Text(
                "Pedido rápido",
                color = CondorInk.copy(alpha = 0.6f),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(10, 20, 50, 100).forEach { step ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(50))
                            .background(Color(0xFFE8F3E8))
                            .clickable(enabled = quantity < MAX_PRODUCT_QUANTITY) { onQuick(step) }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "+$step",
                            color = CondorGreen,
                            fontWeight = FontWeight.Black,
                            fontSize = 14.sp
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = manual,
                    onValueChange = onManualChange,
                    modifier = Modifier.weight(1f),
                    label = { Text("Escribir cantidad") },
                    placeholder = { Text("Ej: 900") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(16.dp)
                )

                CondorButton(
                    text = "Agregar",
                    onClick = {
                        val amount = manual.toIntOrNull() ?: 0
                        if (amount > 0) onAddManual(amount)
                    },
                    enabled = (manual.toIntOrNull() ?: 0) in 1..(MAX_PRODUCT_QUANTITY - quantity),
                    colors = listOf(CondorOrange, CondorOrangeLight),
                    height = 52.dp
                )
            }
        }
    }
}

@Composable
private fun OrderSummaryScreen(
    cart: Map<String, Int>,
    products: Map<String, CondorProduct>,
    totalArepas: Int,
    totalLibras: Int,
    total: Int,
    onClose: () -> Unit,
    onContinue: () -> Unit,
    onQuantityChange: (String, Int) -> Unit,
    onRemove: (String) -> Unit
) {
    OverlayScreen(onBack = onClose) {
        OverlayHeader(
            title = "Tu pedido",
            subtitle = "Revisa antes de continuar",
            actionText = "Cerrar",
            onAction = onClose
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CondorCard("Productos") {
                val order = products.keys.toList()

                cart.entries.sortedBy { order.indexOf(it.key) }.forEach { (productId, quantity) ->
                    val product = products[productId] ?: return@forEach

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(product.name, fontWeight = FontWeight.Bold)
                                Text(
                                    if (product.arepasPerSale > 0)
                                        "${quantity * product.arepasPerSale} arepas · ${product.saleUnit}(s)"
                                    else
                                        "$quantity ${product.saleUnit}(s)",
                                    color = CondorInk.copy(alpha = 0.6f),
                                    fontSize = 12.sp
                                )
                            }

                            Text(
                                formatCOP(product.price * quantity),
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CondorChip(
                                "−",
                                false,
                                { onQuantityChange(productId, quantity - 1) },
                                CondorGreen
                            )

                            Text(
                                "$quantity",
                                color = CondorGreen,
                                fontWeight = FontWeight.Black
                            )

                            CondorChip(
                                "+",
                                false,
                                { onQuantityChange(productId, quantity + 1) },
                                CondorGreen
                            )

                            Spacer(modifier = Modifier.weight(1f))

                            CondorChip(
                                "Quitar",
                                false,
                                { onRemove(productId) },
                                CondorRed
                            )
                        }
                    }
                }

                CondorDivider()

                Row {
                    Text("Total de arepas", modifier = Modifier.weight(1f))
                    Text("$totalArepas", fontWeight = FontWeight.Bold)
                }

                Row {
                    Text("Total de libras", modifier = Modifier.weight(1f))
                    Text("$totalLibras", fontWeight = FontWeight.Bold)
                }

                CondorDivider()

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "TOTAL",
                        fontWeight = FontWeight.Black,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        formatCOP(total),
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Black,
                        color = CondorGreen
                    )
                }
            }
        }

        OverlayBottomBar {
            CondorButton(
                text = "Continuar con mis datos",
                onClick = onContinue,
                modifier = Modifier.fillMaxWidth()
            )

            CondorButton(
                text = "Seguir comprando",
                onClick = onClose,
                colors = listOf(CondorOrange, CondorOrangeLight),
                height = 46.dp,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
