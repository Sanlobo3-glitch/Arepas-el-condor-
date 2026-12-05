package com.arepaselcondor.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.util.Locale

private val CondorGreen = Color(0xFF39833C)
private val CondorYellow = Color(0xFFE5D900)
private val CondorOrange = Color(0xFFB45309)
private val CondorCream = Color(0xFFFFF8ED)
private val CondorDark = Color(0xFF382316)

data class CondorProduct(
    val category: String,
    val name: String,
    val presentation: String,
    val price: Int,
    val saleUnit: String,
    val arepasPerSale: Int = 0
)

private val condorProducts = listOf(
    // Arepas individuales
    CondorProduct(
        "Arepas",
        "Arepa tradicional",
        "Venta individual",
        150,
        "unidad",
        1
    ),
    CondorProduct(
        "Arepas",
        "Arepa pequeña",
        "Venta individual",
        125,
        "unidad",
        1
    ),

    // Arepas exclusivamente por paquetes
    CondorProduct(
        "Arepas",
        "Arepa mediana",
        "Paquete de 7 unidades",
        3000,
        "paquete",
        7
    ),
    CondorProduct(
        "Arepas",
        "Arepa grande",
        "Paquete de 5 unidades",
        3000,
        "paquete",
        5
    ),

    // Otros productos del catálogo anterior
    CondorProduct(
        "Otras presentaciones",
        "Arepa para rellenar",
        "Paquete de 5 unidades",
        5000,
        "paquete",
        5
    ),
    CondorProduct(
        "Otras presentaciones",
        "Boyaquense grande",
        "Paquete de 5 unidades",
        8000,
        "paquete",
        5
    ),
    CondorProduct(
        "Otras presentaciones",
        "Boyaquense pequeña",
        "Paquete de 10 unidades",
        10000,
        "paquete",
        10
    ),
    CondorProduct(
        "Otras presentaciones",
        "Arepa con queso",
        "Paquete de 2 unidades",
        6000,
        "paquete",
        2
    ),

    // Productos por libra
    CondorProduct(
        "Productos por libra",
        "Peto",
        "Precio por libra",
        1500,
        "libra"
    ),
    CondorProduct(
        "Productos por libra",
        "Masa blanca",
        "Precio por libra",
        1500,
        "libra"
    ),
    CondorProduct(
        "Productos por libra",
        "Masa amarilla",
        "Precio por libra",
        1500,
        "libra"
    )
)

private fun formatCOP(value: Int): String {
    return "$ " + String.format(Locale.US, "%,d", value).replace(',', '.')
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            MaterialTheme(
                colorScheme = lightColorScheme(
                    primary = CondorGreen,
                    onPrimary = Color.White,
                    secondary = CondorYellow,
                    onSecondary = CondorDark,
                    tertiary = CondorOrange,
                    background = CondorCream,
                    surface = Color.White,
                    onSurface = CondorDark
                )
            ) {
                CondorApp()
            }
        }
    }
}

@Composable
fun CondorApp() {
    var showSplash by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        delay(2200)
        showSplash = false
    }

    if (showSplash) {
        CondorSplash()
    } else {
        CondorHome()
    }
}

@Composable
fun CondorSplash() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CondorGreen),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Surface(
            modifier = Modifier.size(230.dp),
            shape = CircleShape,
            color = CondorCream
        ) {
            Image(
                painter = painterResource(R.drawable.logo_condor),
                contentDescription = "Arepas El Cóndor",
                modifier = Modifier
                    .fillMaxSize()
                    .padding(12.dp),
                contentScale = ContentScale.Fit
            )
        }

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
            color = CondorYellow,
            fontSize = 19.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(18.dp))

        Box(
            modifier = Modifier
                .width(65.dp)
                .height(4.dp)
                .background(CondorYellow, RoundedCornerShape(4.dp))
        )

        Spacer(modifier = Modifier.height(22.dp))

        Text(
            "Tradición, sabor y calidad",
            color = Color.White,
            fontSize = 15.sp
        )

        Spacer(modifier = Modifier.height(30.dp))

        CircularProgressIndicator(
            modifier = Modifier.size(30.dp),
            color = CondorYellow,
            strokeWidth = 3.dp
        )
    }
}

@Composable
fun CondorHome() {
    val cart = remember { mutableStateMapOf<Int, Int>() }
    val manualQuantities = remember { mutableStateMapOf<Int, String>() }
    var showOrder by remember { mutableStateOf(false) }
    var showCustomerForm by remember { mutableStateOf(false) }
    var showMyOrders by remember { mutableStateOf(false) }

    val cartCount = cart.values.sum()

    val cartTotal = cart.entries.sumOf { (index, quantity) ->
        condorProducts[index].price * quantity
    }

    // Total real de arepas incluidas en unidades y paquetes
    val totalArepas = cart.entries.sumOf { (index, quantity) ->
        condorProducts[index].arepasPerSale * quantity
    }

    // Total de libras solicitadas
    val totalLibras = cart.entries.sumOf { (index, quantity) ->
        if (condorProducts[index].saleUnit == "libra") quantity else 0
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CondorCream)
            .padding(18.dp)
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
        ) {
        // Encabezado
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    painter = painterResource(R.drawable.logo_condor),
                    contentDescription = "Logo Arepas El Cóndor",
                    modifier = Modifier.size(76.dp),
                    contentScale = ContentScale.Fit
                )

                Spacer(modifier = Modifier.width(9.dp))

                Column {
                    Text(
                        "AREPAS",
                        color = CondorOrange,
                        fontSize = 23.sp,
                        fontWeight = FontWeight.Black
                    )
                    Text(
                        "EL CÓNDOR",
                        color = CondorDark,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "100% NATURAL",
                        color = CondorGreen,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Surface(
                color = Color.White,
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("🛒", fontSize = 21.sp)
                    Text(
                        "$cartCount",
                        fontWeight = FontWeight.Bold,
                        color = CondorGreen
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        OutlinedButton(
            onClick = { showMyOrders = true },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text("📦  Mis pedidos", fontWeight = FontWeight.Bold)
        }

        Spacer(modifier = Modifier.height(22.dp))

        // Banner principal
        Surface(
            color = CondorGreen,
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(22.dp)) {
                Text(
                    "¡El sabor que reúne a la familia!",
                    color = Color.White,
                    fontSize = 25.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    "Tradición, sabor y calidad en cada arepa.",
                    color = Color.White,
                    fontSize = 15.sp
                )

                Spacer(modifier = Modifier.height(12.dp))

                Box(
                    modifier = Modifier
                        .width(55.dp)
                        .height(4.dp)
                        .background(CondorYellow, RoundedCornerShape(4.dp))
                )
            }
        }

        Spacer(modifier = Modifier.height(25.dp))

        Text(
            "Nuestro menú",
            color = CondorDark,
            fontSize = 23.sp,
            fontWeight = FontWeight.Bold
        )

        Text(
            "Agrega cantidades rápidas o escribe el pedido",
            color = Color.Gray,
            fontSize = 14.sp
        )

        Spacer(modifier = Modifier.height(14.dp))

        // Menú agrupado por categorías
        condorProducts.withIndex()
            .groupBy { it.value.category }
            .forEach { (category, items) ->

                Text(
                    category,
                    color = CondorGreen,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 12.dp, bottom = 5.dp)
                )

                items.forEach { indexedProduct ->
                    val index = indexedProduct.index
                    val product = indexedProduct.value
                    val quantity = cart[index] ?: 0

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = Color.White
                        ),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(15.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("🫓", fontSize = 30.sp)

                                Spacer(modifier = Modifier.width(11.dp))

                                Column(
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        product.name,
                                        fontWeight = FontWeight.Bold,
                                        color = CondorDark,
                                        fontSize = 16.sp
                                    )

                                    Text(
                                        product.presentation,
                                        color = Color.Gray,
                                        fontSize = 13.sp
                                    )

                                    Text(
                                        "${formatCOP(product.price)} / ${product.saleUnit}",
                                        color = CondorOrange,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            Text(
                                "Cantidad: $quantity ${product.saleUnit}(s)",
                                color = CondorDark,
                                fontWeight = FontWeight.Bold
                            )

                            if (product.arepasPerSale > 0 && quantity > 0) {
                                Text(
                                    "Equivale a ${quantity * product.arepasPerSale} arepas",
                                    color = CondorGreen,
                                    fontSize = 13.sp
                                )
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            // Incrementos rápidos
                            Text(
                                "Pedido rápido:",
                                color = Color.Gray,
                                fontSize = 12.sp
                            )

                            Spacer(modifier = Modifier.height(5.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                listOf(10, 20, 50, 100).forEach { step ->
                                    OutlinedButton(
                                        onClick = {
                                            cart[index] = (cart[index] ?: 0) + step
                                        },
                                        modifier = Modifier.weight(1f),
                                        contentPadding = PaddingValues(
                                            horizontal = 0.dp,
                                            vertical = 4.dp
                                        ),
                                        shape = RoundedCornerShape(9.dp)
                                    ) {
                                        Text(
                                            "+$step",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(9.dp))

                            // Cantidad manual
                            OutlinedTextField(
                                value = manualQuantities[index] ?: "",
                                onValueChange = { input ->
                                    manualQuantities[index] = input.filter { it.isDigit() }
                                },
                                modifier = Modifier.fillMaxWidth(),
                                label = {
                                    Text("Escribir cantidad de productos")
                                },
                                placeholder = {
                                    Text("Ejemplo: 900")
                                },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Number
                                ),
                                shape = RoundedCornerShape(12.dp)
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    formatCOP(product.price * quantity),
                                    color = CondorGreen,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 17.sp
                                )

                                Button(
                                    onClick = {
                                        val amount = manualQuantities[index]?.toIntOrNull() ?: 0
                                        if (amount > 0) {
                                            cart[index] = (cart[index] ?: 0) + amount
                                            manualQuantities[index] = ""
                                        }
                                    },
                                    enabled = (manualQuantities[index]?.toIntOrNull() ?: 0) > 0,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = CondorOrange
                                    )
                                ) {
                                    Text("Agregar")
                                }
                            }
                        }
                    }
                }
            }

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            "AREPAS EL CÓNDOR · Hechas con tradición",
            modifier = Modifier.fillMaxWidth(),
            color = CondorGreen,
            fontSize = 12.sp
        )

        Spacer(modifier = Modifier.height(12.dp))
        }

        // Barra fija de compra
        Surface(
            color = Color.White,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth(),
            shadowElevation = 5.dp
        ) {
            Column(
                modifier = Modifier.padding(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Presentaciones: $cartCount",
                            color = CondorDark,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "Arepas: $totalArepas · Libras: $totalLibras",
                            color = Color.Gray,
                            fontSize = 12.sp
                        )
                    }

                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            "TOTAL",
                            color = Color.Gray,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            formatCOP(cartTotal),
                            color = CondorGreen,
                            fontSize = 21.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Button(
                    onClick = { showOrder = true },
                    enabled = cartCount > 0,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CondorDark
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        "Revisar mi pedido",
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }

    // Detalle del pedido
    if (showOrder) {
        val orderSummary = buildString {
            cart.entries.sortedBy { it.key }.forEach { (index, quantity) ->
                val product = condorProducts[index]
                val subtotal = product.price * quantity

                append("$quantity ${product.saleUnit}(s) - ${product.name}")
                append(" = ${formatCOP(subtotal)}")

                if (product.arepasPerSale > 0) {
                    append(" (${quantity * product.arepasPerSale} arepas)")
                }

                append("\n")
            }
        }

        AlertDialog(
            onDismissRequest = { showOrder = false },
            title = {
                Text(
                    "Tu pedido",
                    color = CondorGreen,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState())
                ) {
                    Text(orderSummary)

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        "Total de arepas: $totalArepas"
                    )

                    Text(
                        "Total de libras: $totalLibras"
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        "TOTAL: ${formatCOP(cartTotal)}",
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Black,
                        color = CondorGreen
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    showOrder = false
                    showCustomerForm = true
                }) {
                    Text("Continuar")
                }
            },
            dismissButton = {
                TextButton(onClick = { showOrder = false }) {
                    Text("Cerrar")
                }
            }
        )
    }

    // Formulario y creación segura del pedido en Supabase
    if (showCustomerForm) {
        CustomerOrderDialog(
            cart = cart.toMap(),
            onDismiss = { showCustomerForm = false },
            onOrderCreated = { cart.clear() }
        )
    }

    if (showMyOrders) {
        CustomerOrdersDialog(
            onDismiss = { showMyOrders = false }
        )
    }

}
