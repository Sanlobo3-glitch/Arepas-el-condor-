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
 * Pantalla de resumen del pedido: líneas, cantidades y total.
 * Extraída de MainActivity sin cambiar comportamiento.
 */

@Composable
fun OrderSummaryScreen(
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

            CondorOutlinedButton(
                text = "Seguir comprando",
                onClick = onClose,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
