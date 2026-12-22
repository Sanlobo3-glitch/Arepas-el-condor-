package com.arepaselcondor.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import java.util.Locale

@Composable
fun CustomerOrderDialog(
    cart: Map<String, Int>,
    visible: Boolean = true,
    onDismiss: () -> Unit,
    onFinish: () -> Unit,
    onOrderCreated: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var neighborhood by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    var validationAttempted by remember { mutableStateOf(false) }

    val nameFocusRequester = remember { FocusRequester() }
    val phoneFocusRequester = remember { FocusRequester() }
    val addressFocusRequester = remember { FocusRequester() }
    val neighborhoodFocusRequester = remember { FocusRequester() }
    val notesFocusRequester = remember { FocusRequester() }

    val nameError = validationAttempted && name.isBlank()
    val phoneError = validationAttempted &&
        phone.filter { it.isDigit() }.length < 7
    val addressError = validationAttempted && address.isBlank()
    val neighborhoodError = validationAttempted && neighborhood.isBlank()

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

    LaunchedEffect(visible) {
        if (visible) {
            success = null
            error = ""
            validationAttempted = false
        }
    }

    val result = success

    if (visible) {

        OverlayScreen(onBack = { if (!loading) onDismiss() }) {
        OverlayHeader(
            title = if (result == null) "Datos para tu entrega" else "¡Pedido recibido!",
            subtitle = if (result == null) "Completa tus datos para registrar el pedido"
            else "Gracias por tu compra",
            actionText = if (result == null) "Cancelar" else null,
            onAction = { if (!loading) onDismiss() }
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (result == null) {
                if (customerDataLoading) {
                    CondorCard {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        Text("Buscando tus datos guardados...")
                    }
                }

                if (customerDataError.isNotBlank()) {
                    CondorBanner(customerDataError, CondorRed)
                    TextButton(
                        enabled = !customerDataLoading,
                        onClick = { recoverCustomerData() }
                    ) {
                        Text("Reintentar recuperación")
                    }
                }

                CondorCard("Tus datos") {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Nombre completo") },
                        isError = nameError,
                        supportingText = {
                            if (nameError) Text("Escribe tu nombre.")
                        },
                        keyboardOptions = KeyboardOptions(
                            imeAction = ImeAction.Next
                        ),
                        keyboardActions = KeyboardActions(
                            onNext = { phoneFocusRequester.requestFocus() }
                        ),
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(nameFocusRequester)
                    )

                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text("WhatsApp") },
                        isError = phoneError,
                        supportingText = {
                            if (phoneError) Text("Verifica tu número de WhatsApp.")
                        },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Phone,
                            imeAction = ImeAction.Next
                        ),
                        keyboardActions = KeyboardActions(
                            onNext = { addressFocusRequester.requestFocus() }
                        ),
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(phoneFocusRequester)
                    )

                    OutlinedTextField(
                        value = address,
                        onValueChange = { address = it },
                        label = { Text("Dirección de entrega") },
                        isError = addressError,
                        supportingText = {
                            if (addressError) Text("Escribe la dirección de entrega.")
                        },
                        keyboardOptions = KeyboardOptions(
                            imeAction = ImeAction.Next
                        ),
                        keyboardActions = KeyboardActions(
                            onNext = { neighborhoodFocusRequester.requestFocus() }
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(addressFocusRequester)
                    )

                    OutlinedTextField(
                        value = neighborhood,
                        onValueChange = { neighborhood = it },
                        label = { Text("Barrio") },
                        isError = neighborhoodError,
                        supportingText = {
                            if (neighborhoodError) Text("Escribe el barrio.")
                        },
                        keyboardOptions = KeyboardOptions(
                            imeAction = ImeAction.Next
                        ),
                        keyboardActions = KeyboardActions(
                            onNext = { notesFocusRequester.requestFocus() }
                        ),
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(neighborhoodFocusRequester)
                    )

                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("Notas adicionales (opcional)") },
                        keyboardOptions = KeyboardOptions(
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = { }
                        ),
                        minLines = 2,
                        maxLines = 3,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(notesFocusRequester)
                    )
                }
                if (error.isNotBlank()) {
                    CondorBanner(error, CondorRed)
                }
            } else {
                CondorCard("Tu pedido") {
                    CondorIcon(CondorIconType.Check, CondorGreen, 56.dp, description = "Pedido registrado")
                    Text(
                        "Tu pedido fue registrado correctamente.",
                        fontWeight = FontWeight.Black,
                        fontSize = 18.sp
                    )
                    Text("Número de pedido", color = CondorOrange, fontWeight = FontWeight.Bold)
                    Text(
                        "#${result.orderNumber}",
                        fontSize = 34.sp,
                        fontWeight = FontWeight.Black,
                        color = CondorGreen
                    )
                    CondorDivider()
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Total", fontWeight = FontWeight.Black, modifier = Modifier.weight(1f))
                        Text(
                            "$ " + String.format(
                                Locale.US,
                                "%,d",
                                result.totalCop
                            ).replace(',', '.'),
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Black,
                            color = CondorGreen
                        )
                    }
                    Text(
                        "Conserva este número para consultar tu pedido.",
                        color = CondorInk.copy(alpha = 0.7f)
                    )
                }
            }
        }

        OverlayBottomBar {
            if (result != null) {
                CondorButton(
                    text = "Finalizar",
                    onClick = onFinish,
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                CondorButton(
                    text = if (loading) "Registrando tu pedido..." else "Confirmar pedido",
                    enabled = !loading,
                    loading = loading,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        error = ""

                        validationAttempted = true
                        when {
                            name.isBlank() -> {
                                error = "Escribe tu nombre."
                                nameFocusRequester.requestFocus()
                            }

                            phone.filter { it.isDigit() }.length < 7 -> {
                                error = "Verifica tu número de WhatsApp."
                                phoneFocusRequester.requestFocus()
                            }

                            address.isBlank() -> {
                                error = "Escribe la dirección de entrega."
                                addressFocusRequester.requestFocus()
                            }

                            neighborhood.isBlank() -> {
                                error = "Escribe el barrio."
                                neighborhoodFocusRequester.requestFocus()
                            }

                            cart.isEmpty() ->
                                error = "El carrito está vacío."

                            else -> {
                                loading = true

                                scope.launch {
                                    try {
                                        val session =
                                            SupabaseSession.getOrCreate(context)

                                        val created =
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

                                        success = created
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
                )
                CondorButton(
                    text = "Cancelar",
                    enabled = !loading,
                    onClick = onDismiss,
                    colors = listOf(CondorOrange, CondorOrangeLight),
                    height = 46.dp,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
    }
}
