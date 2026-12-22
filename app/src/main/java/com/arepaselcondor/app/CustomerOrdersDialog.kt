package com.arepaselcondor.app

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun CustomerOrdersDialog(
    onDismiss: () -> Unit,
    bottomNavigation: @Composable () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var orders by remember { mutableStateOf<List<CondorOrderSummary>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf("") }
    var expandedOrderId by remember { mutableStateOf<String?>(null) }

    val itemCache = remember { mutableStateMapOf<String, List<CondorOrderItem>>() }
    val itemLoading = remember { mutableStateMapOf<String, Boolean>() }
    val itemErrors = remember { mutableStateMapOf<String, String>() }

    fun loadOrders() {
        if (loading) return
        loading = true
        error = ""
        scope.launch {
            try {
                val session = SupabaseSession.getOrCreate(context)
                orders = SupabaseOrders.loadCustomerOrders(session)
                expandedOrderId = null
            } catch (e: Exception) {
                error = e.message ?: "No fue posible cargar tus pedidos."
            } finally {
                loading = false
            }
        }
    }

    fun expandOrder(orderId: String) {
        if (expandedOrderId == orderId) {
            expandedOrderId = null
            return
        }
        expandedOrderId = orderId
        if (itemCache.containsKey(orderId) || itemLoading[orderId] == true) return

        itemLoading[orderId] = true
        itemErrors.remove(orderId)
        scope.launch {
            try {
                val session = SupabaseSession.getOrCreate(context)
                itemCache[orderId] = SupabaseOrders.loadOrderItems(session, orderId)
            } catch (e: Exception) {
                itemErrors[orderId] = e.message ?: "No se pudo cargar el detalle."
            } finally {
                itemLoading[orderId] = false
            }
        }
    }

    LaunchedEffect(Unit) {
        try {
            val session = SupabaseSession.getOrCreate(context)
            orders = SupabaseOrders.loadCustomerOrders(session)
        } catch (e: Exception) {
            error = e.message ?: "No fue posible cargar tus pedidos."
        } finally {
            loading = false
        }
    }

    OverlayScreen(onBack = onDismiss) {
        OverlayHeader(
            title = "Mis pedidos",
            subtitle = "Tus últimos 50 pedidos y su estado",
            actionText = "Cerrar",
            titleIcon = CondorIconType.Package,
            onAction = onDismiss
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (loading && orders.isEmpty()) {
                repeat(3) {
                    CondorSkeleton(Modifier.fillMaxWidth().height(110.dp))
                }
            }

            if (error.isNotBlank()) {
                CondorBanner(error, CondorRed)
                TextButton(onClick = { loadOrders() }, enabled = !loading) {
                    Text("Reintentar")
                }
            }

            if (!loading && error.isBlank() && orders.isEmpty()) {
                CondorCard {
                    Text("🫓", fontSize = 40.sp)
                    Text(
                        "Todavía no tienes pedidos registrados.",
                        fontWeight = FontWeight.Bold
                    )
                    CondorButton(
                        text = "Ver el menú",
                        onClick = onDismiss,
                        height = 48.dp,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            orders.forEach { order ->
                val statusColor = orderStatusColor(order.status)

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                ) {
                    Row(modifier = Modifier.height(IntrinsicSize.Min)) {
                        Box(
                            modifier = Modifier
                                .width(8.dp)
                                .fillMaxHeight()
                                .background(statusColor)
                        )

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    "Pedido #${order.orderNumber}",
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Black
                                )
                                Spacer(modifier = Modifier.weight(1f))
                                CondorTag(businessOrderStatus(order.status), statusColor)
                            }

                            OrderProgress(order.status, statusColor)

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CondorIcon(
                                    CondorIconType.Clock,
                                    CondorInk.copy(alpha = 0.7f),
                                    16.dp
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    formatOrderDate(order.createdAt),
                                    fontSize = 13.sp,
                                    color = CondorInk.copy(alpha = 0.7f)
                                )
                            }

                            Text(
                                if (expandedOrderId == order.id)
                                    "▲  Ocultar productos"
                                else
                                    "▼  Ver productos y total",
                                color = CondorGreen,
                                fontWeight = FontWeight.Black,
                                fontSize = 14.sp,
                                modifier = Modifier
                                    .clickable { expandOrder(order.id) }
                                    .padding(vertical = 14.dp)
                            )

                            if (expandedOrderId == order.id) {
                                when {
                                    itemLoading[order.id] == true -> {
                                        LinearProgressIndicator(
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                        Text("Cargando detalle...")
                                    }
                                    itemErrors[order.id].orEmpty().isNotBlank() -> {
                                        CondorBanner(itemErrors[order.id].orEmpty(), CondorRed)
                                        TextButton(
                                            onClick = {
                                                itemCache.remove(order.id)
                                                expandedOrderId = null
                                                expandOrder(order.id)
                                            }
                                        ) {
                                            Text("Reintentar")
                                        }
                                    }
                                    itemCache.containsKey(order.id) -> {
                                        val items = itemCache[order.id].orEmpty()
                                        items.forEach { item ->
                                            val presentation = if (item.unitsPerSale > 1) {
                                                "${item.quantity} paquete(s) × ${item.unitsPerSale} unidades"
                                            } else {
                                                "${item.quantity} ${if (item.unitsPerSale == 1) "unidad(es)" else "presentación(es)"}"
                                            }
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        item.productName,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                    Text(
                                                        presentation,
                                                        fontSize = 12.sp,
                                                        color = CondorInk.copy(alpha = 0.6f)
                                                    )
                                                }
                                                Text(
                                                    formatOrderCop(item.lineTotalCop),
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                        CondorDivider()
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                "TOTAL",
                                                fontWeight = FontWeight.Black,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Text(
                                                formatOrderCop(items.sumOf { it.lineTotalCop }),
                                                fontSize = 22.sp,
                                                fontWeight = FontWeight.Black,
                                                color = CondorGreen
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        OverlayBottomBar {
            CondorButton(
                text = if (loading) "Actualizando..." else "Actualizar",
                onClick = { loadOrders() },
                enabled = !loading,
                loading = loading,
                leadingIcon = CondorIconType.Refresh,
                colors = listOf(CondorOrange, CondorOrangeLight),
                modifier = Modifier.fillMaxWidth()
            )
        }

        bottomNavigation()
    }
}

private fun orderStatusColor(status: String): Color =
    when (status.lowercase(Locale.ROOT)) {
        "pending" -> Color(0xFFF59E0B)
        "confirmed" -> Color(0xFF2563EB)
        "preparing", "in_preparation" -> Color(0xFFEA580C)
        "ready", "ready_for_delivery" -> Color(0xFF16A34A)
        "out_for_delivery", "on_the_way", "in_transit" -> Color(0xFF7C3AED)
        "delivered" -> Color(0xFF0F766E)
        "cancelled", "canceled" -> Color(0xFFDC2626)
        else -> Color(0xFF6B7280)
    }

private fun businessOrderStatus(status: String): String =
    when (status.lowercase(Locale.ROOT)) {
        "pending" -> "Pedido recibido"
        "confirmed" -> "Pedido confirmado"
        "preparing", "in_preparation" -> "En preparación"
        "ready", "ready_for_delivery" -> "Listo para entregar"
        "out_for_delivery", "on_the_way", "in_transit" -> "En camino"
        "delivered" -> "Entregado"
        "cancelled", "canceled" -> "Cancelado"
        else -> status.replace('_', ' ').replaceFirstChar { it.uppercase() }
    }

private fun formatOrderCop(value: Long): String = formatCop(value)

private val ORDER_STEPS = listOf(
    listOf("pending"),
    listOf("confirmed"),
    listOf("preparing", "in_preparation"),
    listOf("ready", "ready_for_delivery"),
    listOf("out_for_delivery", "on_the_way", "in_transit"),
    listOf("delivered")
)

@Composable
private fun OrderProgress(status: String, color: Color) {
    val key = status.lowercase(Locale.ROOT)
    val current = ORDER_STEPS.indexOfFirst { key in it }
    if (current < 0) return // cancelado u otro estado: sin línea de pasos

    val pending = Color(0xFFE5E7EB)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ORDER_STEPS.indices.forEach { index ->
            Box(
                modifier = Modifier
                    .size(if (index == current) 14.dp else 10.dp)
                    .clip(CircleShape)
                    .background(if (index <= current) color else pending)
            )
            if (index < ORDER_STEPS.lastIndex) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(3.dp)
                        .background(if (index < current) color else pending)
                )
            }
        }
    }
}

private fun formatOrderDate(value: String): String =
    try {
        val formatter = DateTimeFormatter.ofPattern(
            "dd/MM/yyyy hh:mm a",
            Locale("es", "CO")
        )
        Instant.parse(value)
            .atZone(ZoneId.of("America/Bogota"))
            .format(formatter)
    } catch (_: Exception) {
        value
    }
