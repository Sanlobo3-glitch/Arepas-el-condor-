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

/**
 * Piezas de la pantalla principal: encabezado, categorías, banner,
 * título del menú y barra de compra.
 * Extraídas de CondorHome sin cambiar comportamiento.
 */

@Composable
fun HomeHeader(cartCount: Int) {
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
}

@Composable
fun CategoryChips(
    categories: List<String>,
    selectedCategory: String,
    onCategorySelected: (String) -> Unit
) {
    if (categories.size > 2) Row(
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
                    .clickable { onCategorySelected(category) }
                    .padding(horizontal = 15.dp, vertical = 12.dp)
            )
        }
    }
}

@Composable
fun HomeBanner() {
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
}

@Composable
fun MenuHeader(
    catalogLoading: Boolean,
    onRefresh: () -> Unit,
    titleModifier: Modifier = Modifier
) {
    Text(
        "Nuestro menú",
        color = CondorInk,
        fontSize = 25.sp,
        fontWeight = FontWeight.Black,
        modifier = titleModifier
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
                .clickable(enabled = !catalogLoading) { onRefresh() }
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
}

@Composable
fun CartPurchaseBar(
    cartCount: Int,
    totalArepas: Int,
    totalLibras: Int,
    cartTotal: Int,
    onReview: () -> Unit
) {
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
                onClick = onReview,
                enabled = cartCount > 0,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
fun CatalogEmptyState(
    catalogLoading: Boolean,
    catalogError: String,
    onRetry: () -> Unit
) {
    Spacer(modifier = Modifier.height(24.dp))

    when {
        catalogLoading -> {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                repeat(3) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        CondorSkeleton(Modifier.weight(1f).height(190.dp))
                        CondorSkeleton(Modifier.weight(1f).height(190.dp))
                    }
                }
            }
        }

        catalogError.isNotBlank() -> {
            CondorBanner(catalogError, CondorRed)
            Spacer(modifier = Modifier.height(10.dp))
            CondorButton(
                text = "Reintentar",
                onClick = { onRetry() },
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

@Composable
fun CategorySection(
    category: String,
    items: List<CondorProduct>,
    cart: Map<String, Int>,
    onProductClick: (CondorProduct) -> Unit,
    titleModifier: Modifier = Modifier
) {
    Text(
        category.uppercase(),
        color = CondorOrange,
        fontSize = 13.sp,
        fontWeight = FontWeight.Black,
        letterSpacing = 1.5.sp,
        modifier = titleModifier.padding(top = 20.dp, bottom = 8.dp)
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
                        onClick = { onProductClick(product) }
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

@Composable
fun ProductDetailOverlay(
    product: CondorProduct,
    quantity: Int,
    manual: String,
    onClose: () -> Unit,
    onManualChange: (String) -> Unit,
    onQuick: (Int) -> Unit,
    onAddManual: (Int) -> Unit,
    onRemove: () -> Unit
) {
    OverlayScreen(onBack = onClose) {
        OverlayHeader(
            title = product.name,
            subtitle = product.presentation,
            actionText = "Cerrar",
            onAction = onClose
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
                manual = manual,
                onManualChange = onManualChange,
                onQuick = onQuick,
                onAddManual = onAddManual,
                onRemove = onRemove
            )
        }
    }
}
