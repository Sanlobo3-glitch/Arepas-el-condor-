package com.arepaselcondor.app

/**
 * Cálculos puros del carrito: totales y reglas de cantidad.
 *
 * Sin Android ni Compose, para poder probarlos con pruebas unitarias
 * (app/src/test/.../CartMathTest.kt). La pantalla usa estas funciones;
 * si una regla cambia, cambia aquí y la prueba avisa si algo se rompe.
 */
object CartMath {

    const val MAX_PRODUCT_QUANTITY = 1000

    /** Total en pesos: precio de cada producto por su cantidad. */
    fun cartTotal(cart: Map<String, Int>, productsById: Map<String, CondorProduct>): Int =
        cart.entries.sumOf { (id, quantity) ->
            (productsById[id]?.price ?: 0) * quantity
        }

    /** Total real de arepas incluidas en unidades y paquetes. */
    fun totalArepas(cart: Map<String, Int>, productsById: Map<String, CondorProduct>): Int =
        cart.entries.sumOf { (id, quantity) ->
            (productsById[id]?.arepasPerSale ?: 0) * quantity
        }

    /** Total de libras solicitadas. */
    fun totalLibras(cart: Map<String, Int>, productsById: Map<String, CondorProduct>): Int =
        cart.entries.sumOf { (id, quantity) ->
            if (productsById[id]?.saleUnit == "libra") quantity else 0
        }

    /** Botones rápidos +1/+10/+20/+50/+100 (y -1): nunca pasa de 0..1000. */
    fun applyQuickStep(current: Int, step: Int): Int =
        (current + step).coerceIn(0, MAX_PRODUCT_QUANTITY)

    /** Cantidad manual: solo se acepta si cabe completa sin pasar de 1000. */
    fun addManual(current: Int, amount: Int): Int? =
        if (amount in 1..(MAX_PRODUCT_QUANTITY - current)) current + amount else null

    /** Fijar una cantidad directa (resumen del pedido): tope 1000. */
    fun clampQuantity(quantity: Int): Int =
        quantity.coerceAtMost(MAX_PRODUCT_QUANTITY)
}
