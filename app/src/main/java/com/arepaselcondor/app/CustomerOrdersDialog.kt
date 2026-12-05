package com.arepaselcondor.app

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun CustomerOrdersDialog(
    onDismiss: () -> Unit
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

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("📦 Mis pedidos", color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold)
        },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 500.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Consulta tus últimos 50 pedidos y revisa su estado.")

                if (loading) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    Text("Cargando tus pedidos...")
                }

                if (error.isNotBlank()) {
                    Text(error, color = MaterialTheme.colorScheme.error)
                    TextButton(onClick = { loadOrders() }, enabled = !loading) {
                        Text("Reintentar")
                    }
                }

                if (!loading && error.isBlank() && orders.isEmpty()) {
                    Text("Todavía no tienes pedidos registrados.")
                }

                orders.forEach { order ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp)
                        ) {
                            Text(
                                "Pedido #${order.orderNumber}",
                                fontWeight = FontWeight.Bold
                            )
                            Text("Fecha: ${formatOrderDate(order.createdAt)}")
                            Text("Estado: ${businessOrderStatus(order.status)}")

                            TextButton(
                                onClick = { expandOrder(order.id) }
                            ) {
                                Text(
                                    if (expandedOrderId == order.id)
                                        "Ocultar productos"
                                    else
                                        "Ver productos y total"
                                )
                            }

                            if (expandedOrderId == order.id) {
                                when {
                                    itemLoading[order.id] == true -> {
                                        LinearProgressIndicator(
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                        Text("Cargando detalle...")
                                    }
                                    itemErrors[order.id].orEmpty().isNotBlank() -> {
                                        Text(
                                            itemErrors[order.id].orEmpty(),
                                            color = MaterialTheme.colorScheme.error
                                        )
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
                                            Text("• ${item.productName}: $presentation")
                                            Text(
                                                "  ${formatOrderCop(item.lineTotalCop)}",
                                                fontWeight = FontWeight.Medium
                                            )
                                        }
                                        Divider()
                                        Text(
                                            "TOTAL: ${formatOrderCop(items.sumOf { it.lineTotalCop })}",
                                            fontWeight = FontWeight.Black
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Cerrar") }
        },
        dismissButton = {
            TextButton(
                onClick = { loadOrders() },
                enabled = !loading
            ) { Text("Actualizar") }
        }
    )
}

private fun businessOrderStatus(status: String): String =
    when (status.lowercase(Locale.ROOT)) {
        "pending" -> "Pedido recibido"
        "confirmed" -> "Pedido confirmado"
        "preparing", "in_preparation" -> "En preparación"
        "ready", "ready_for_delivery" -> "Listo para entregar"
        "on_the_way", "in_transit" -> "En camino"
        "delivered" -> "Entregado"
        "cancelled", "canceled" -> "Cancelado"
        else -> status.replace('_', ' ').replaceFirstChar { it.uppercase() }
    }

private fun formatOrderCop(value: Long): String =
    "$ " + String.format(Locale.US, "%,d", value).replace(',', '.')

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
