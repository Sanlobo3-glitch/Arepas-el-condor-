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
 * Tarjetas de producto: la de la cuadrícula del menú y la del detalle.
 * Extraídas de MainActivity sin cambiar comportamiento.
 */

@Composable
fun ProductGridCard(
    product: CondorProduct,
    quantity: Int,
    onClick: () -> Unit
) {
    val emoji = if (product.saleUnit == "libra") "🌽" else "🫓"
    val cardPresentation = when (product.saleUnit) {
        "paquete" -> "Paquete x ${product.arepasPerSale} und."
        "unidad" -> "Venta individual"
        "libra" -> "Precio por libra"
        else -> product.presentation
    }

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
                cardPresentation,
                color = CondorInk.copy(alpha = 0.6f),
                fontSize = 11.sp,
                maxLines = 1,
                minLines = 1,
                softWrap = false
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
fun ProductCard(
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
                                .size(48.dp)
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
                                .size(48.dp)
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
                            .padding(vertical = 14.dp),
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

