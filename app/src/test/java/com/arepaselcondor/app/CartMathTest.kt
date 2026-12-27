package com.arepaselcondor.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Pruebas de totales y cantidades del carrito.
 * Correr en Termux: bash ./gradlew --no-daemon testDebugUnitTest
 */
class CartMathTest {

    private val unidad = CondorProduct("u1", "Arepas", "Arepa unidad", "unidad", 1000, "unidad", arepasPerSale = 1)
    private val paquete = CondorProduct("p7", "Arepas", "Paquete x7", "paquete", 6000, "paquete", arepasPerSale = 7)
    private val libra = CondorProduct("l1", "Masa", "Masa por libra", "libra", 4000, "libra", arepasPerSale = 0)
    private val products = mapOf(unidad.id to unidad, paquete.id to paquete, libra.id to libra)

    @Test
    fun totalSumaPrecioPorCantidad() {
        val cart = mapOf("u1" to 3, "p7" to 2, "l1" to 1)
        assertEquals(3 * 1000 + 2 * 6000 + 4000, CartMath.cartTotal(cart, products))
    }

    @Test
    fun totalIgnoraProductosQueYaNoExisten() {
        val cart = mapOf("u1" to 2, "borrado" to 50)
        assertEquals(2000, CartMath.cartTotal(cart, products))
    }

    @Test
    fun arepasCuentanUnidadesYPaquetesNoLibras() {
        val cart = mapOf("u1" to 3, "p7" to 2, "l1" to 5)
        assertEquals(3 + 14, CartMath.totalArepas(cart, products))
        assertEquals(5, CartMath.totalLibras(cart, products))
    }

    @Test
    fun carritoVacioDaCero() {
        assertEquals(0, CartMath.cartTotal(emptyMap(), products))
        assertEquals(0, CartMath.totalArepas(emptyMap(), products))
        assertEquals(0, CartMath.totalLibras(emptyMap(), products))
    }

    @Test
    fun botonesRapidosSumanExacto() {
        assertEquals(1, CartMath.applyQuickStep(0, 1))
        assertEquals(10, CartMath.applyQuickStep(0, 10))
        assertEquals(20, CartMath.applyQuickStep(0, 20))
        assertEquals(50, CartMath.applyQuickStep(0, 50))
        assertEquals(100, CartMath.applyQuickStep(0, 100))
        assertEquals(51, CartMath.applyQuickStep(1, 50))
    }

    @Test
    fun botonesRapidosNoPasanDeMilNiBajanDeCero() {
        assertEquals(1000, CartMath.applyQuickStep(990, 50))
        assertEquals(1000, CartMath.applyQuickStep(1000, 1))
        assertEquals(0, CartMath.applyQuickStep(0, -1))
    }

    @Test
    fun cantidadManualExactaSinSumarDeMas() {
        // Regresión histórica: pedir 50 no debe convertirse en 51.
        assertEquals(50, CartMath.addManual(0, 50))
        assertEquals(100, CartMath.addManual(50, 50))
        assertEquals(1000, CartMath.addManual(900, 100))
    }

    @Test
    fun cantidadManualQueNoCabeSeRechaza() {
        assertNull(CartMath.addManual(990, 20))
        assertNull(CartMath.addManual(1000, 1))
        assertNull(CartMath.addManual(0, 0))
        assertNull(CartMath.addManual(0, -5))
    }

    @Test
    fun cantidadDirectaTieneTopeMil() {
        assertEquals(500, CartMath.clampQuantity(500))
        assertEquals(1000, CartMath.clampQuantity(1500))
    }
}
