package com.arepaselcondor.app

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import java.util.Locale

@Composable
fun CustomerOrderDialog(
    cart: Map<Int, Int>,
    onDismiss: () -> Unit,
    onOrderCreated: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var neighborhood by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    var customerDataLoading by remember { mutableStateOf(false) }
    var customerDataError by remember { mutableStateOf("") }

    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    var success by remember { mutableStateOf<CondorOrderResult?>(null) }

    fun recoverCustomerData() {
        if (customerDataLoading) return

        customerDataLoading = true
        customerDataError = ""

        scope.launch {
            try {
                val session = SupabaseSession.getOrCreate(context)
                val saved = SupabaseOrders.loadCustomerData(session)

                if (saved != null) {
                    if (name.isBlank()) name = saved.name
                    if (phone.isBlank()) phone = saved.phone
                    if (address.isBlank()) address = saved.address
                    if (neighborhood.isBlank()) neighborhood = saved.neighborhood
                    if (notes.isBlank()) notes = saved.notes
                }
            } catch (e: Exception) {
                customerDataError = e.message
                    ?: "No fue posible recuperar tus datos. Puedes completarlos manualmente."
            } finally {
                customerDataLoading = false
            }
        }
    }

    LaunchedEffect(Unit) {
        recoverCustomerData()
    }

    AlertDialog(
        onDismissRequest = {
            if (!loading) onDismiss()
        },
        title = {
            Text(
                if (success == null) "Datos para tu entrega"
                else "¡Pedido recibido!",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 440.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (success == null) {
                    Text("Completa tus datos para registrar el pedido.")

                    if (customerDataLoading) {
                        LinearProgressIndicator(
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text("Buscando tus datos guardados...")
                    }

                    if (customerDataError.isNotBlank()) {
                        Text(
                            customerDataError,
                            color = MaterialTheme.colorScheme.error
                        )
                        TextButton(
                            enabled = !customerDataLoading,
                            onClick = { recoverCustomerData() }
                        ) {
                            Text("Reintentar recuperación")
                        }
                    }

                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Nombre completo") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text("WhatsApp") },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Phone
                        ),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = address,
                        onValueChange = { address = it },
                        label = { Text("Dirección de entrega") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = neighborhood,
                        onValueChange = { neighborhood = it },
                        label = { Text("Barrio") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("Notas adicionales (opcional)") },
                        minLines = 2,
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (error.isNotBlank()) {
                        Text(
                            error,
                            color = MaterialTheme.colorScheme.error
                        )
                    }

                    if (loading) {
                        CircularProgressIndicator()
                        Text("Registrando tu pedido...")
                    }
                } else {
                    Text(
                        "Tu pedido fue registrado correctamente.",
                        fontWeight = FontWeight.Bold
                    )
                    Text("Número de pedido: ${success!!.orderNumber}")
                    Text(
                        "Total: $ " + String.format(
                            Locale.US,
                            "%,d",
                            success!!.totalCop
                        ).replace(',', '.')
                    )
                    Text("Conserva este número para consultar tu pedido.")
                }
            }
        },
        confirmButton = {
            if (success != null) {
                TextButton(onClick = onDismiss) {
                    Text("Finalizar")
                }
            } else {
                Button(
                    enabled = !loading,
                    onClick = {
                        error = ""

                        when {
                            name.isBlank() ->
                                error = "Escribe tu nombre."

                            phone.filter { it.isDigit() }.length < 7 ->
                                error = "Verifica tu número de WhatsApp."

                            address.isBlank() ->
                                error = "Escribe la dirección de entrega."

                            neighborhood.isBlank() ->
                                error = "Escribe el barrio."

                            cart.isEmpty() ->
                                error = "El carrito está vacío."

                            else -> {
                                loading = true

                                scope.launch {
                                    try {
                                        val session =
                                            SupabaseSession.getOrCreate(context)

                                        val result =
                                            SupabaseOrders.createOrder(
                                                context = context,
                                                session = session,
                                                name = name,
                                                phone = phone,
                                                address = address,
                                                neighborhood = neighborhood,
                                                notes = notes,
                                                cart = cart
                                            )

                                        success = result
                                        onOrderCreated()
                                    } catch (e: Exception) {
                                        error = e.message
                                            ?: "No fue posible registrar el pedido. Intenta nuevamente."
                                    } finally {
                                        loading = false
                                    }
                                }
                            }
                        }
                    }
                ) {
                    Text("Confirmar pedido")
                }
            }
        },
        dismissButton = {
            if (success == null) {
                TextButton(
                    enabled = !loading,
                    onClick = onDismiss
                ) {
                    Text("Cancelar")
                }
            }
        }
    )
}
