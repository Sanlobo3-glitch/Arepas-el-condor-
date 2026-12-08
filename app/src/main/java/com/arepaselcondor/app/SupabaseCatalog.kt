package com.arepaselcondor.app

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

data class CondorProduct(
    val id: String,
    val category: String,
    val name: String,
    val presentation: String,
    val price: Int,
    val saleUnit: String, // "unidad", "paquete" o "libra"
    val arepasPerSale: Int = 0,
    val imageUrl: String? = null
)

/**
 * Menú de la app: viene de la tabla products de Supabase (solo productos activos).
 * El administrador cambia precios, productos y fotos desde su app; aquí solo se lee.
 * La última copia buena se guarda en el teléfono para abrir el menú aunque no haya internet.
 */
object SupabaseCatalog {
    private const val BASE_URL =
        "https://bznceibkjlkwuhwedckm.supabase.co"

    private const val PUBLISHABLE_KEY =
        "sb_publishable_01Qeo8Qwqge7WLf-h1czpA_1yHqm9jo"

    private const val PREFS = "condor_catalog_cache"
    private const val CACHE_KEY = "products_json"

    // Quita sufijos como " (paquete x 7)" o " (libra)" porque la presentación ya se muestra aparte.
    private val presentationSuffix =
        Regex("\\s*\\((paquete|libra|unidad)[^)]*\\)\\s*$", RegexOption.IGNORE_CASE)

    suspend fun load(context: Context, session: CondorSession): List<CondorProduct> =
        withContext(Dispatchers.IO) {
            val select = "id,name,category,sale_unit,units_per_sale,price_cop,image_url"
            val connection = URL(
                "$BASE_URL/rest/v1/products?select=$select" +
                    "&active=eq.true&order=sort_order.asc,name.asc"
            ).openConnection() as HttpURLConnection

            try {
                connection.requestMethod = "GET"
                connection.connectTimeout = 15000
                connection.readTimeout = 20000
                connection.setRequestProperty("apikey", PUBLISHABLE_KEY)
                connection.setRequestProperty("Authorization", "Bearer ${session.accessToken}")
                connection.setRequestProperty("Accept", "application/json")

                val code = connection.responseCode
                val stream = if (code in 200..299) {
                    connection.inputStream
                } else {
                    connection.errorStream
                }
                val text = stream?.bufferedReader()?.use { it.readText() }.orEmpty()

                if (code !in 200..299) {
                    throw IOException("No se pudo cargar el menú (código $code).")
                }

                val products = parse(text)
                val prefs = context.applicationContext
                    .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                if (products.isEmpty()) {
                    prefs.edit().remove(CACHE_KEY).apply()
                } else {
                    prefs.edit().putString(CACHE_KEY, text).apply()
                }
                products
            } finally {
                connection.disconnect()
            }
        }

    fun loadCached(context: Context): List<CondorProduct> {
        val text = context.applicationContext
            .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(CACHE_KEY, null)
            ?: return emptyList()

        return try {
            parse(text)
        } catch (e: Exception) {
            emptyList()
        }
    }

    private fun parse(text: String): List<CondorProduct> {
        val array = JSONArray(text)
        return (0 until array.length()).map { i ->
            val o = array.getJSONObject(i)
            val unit = o.optString("sale_unit")
            val units = o.optInt("units_per_sale", 1).coerceAtLeast(1)
            val rawName = o.optString("name")
            val cleanName = rawName.replace(presentationSuffix, "").ifBlank { rawName }

            CondorProduct(
                id = o.getString("id"),
                category = o.optString("category").ifBlank { "Otros" },
                name = cleanName,
                presentation = when (unit) {
                    "unit" -> "Venta individual"
                    "package" -> "Paquete de $units unidades"
                    "pound" -> "Precio por libra"
                    else -> ""
                },
                price = o.optInt("price_cop"),
                saleUnit = when (unit) {
                    "unit" -> "unidad"
                    "package" -> "paquete"
                    "pound" -> "libra"
                    else -> unit
                },
                arepasPerSale = if (unit == "unit" || unit == "package") units else 0,
                imageUrl = if (o.isNull("image_url")) {
                    null
                } else {
                    o.optString("image_url").ifBlank { null }
                }
            )
        }
    }
}
