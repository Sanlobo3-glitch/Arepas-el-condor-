package com.arepaselcondor.app

import android.content.Context

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.UUID

data class CondorOrderResult(
    val orderId: String,
    val orderNumber: String,
    val totalCop: Long
)

data class CondorOrderSummary(
    val id: String,
    val orderNumber: Long,
    val status: String,
    val createdAt: String
)

data class CondorOrderItem(
    val productName: String,
    val quantity: Int,
    val unitPriceCop: Long,
    val unitsPerSale: Int,
    val lineTotalCop: Long
)

data class CondorCustomerData(
    val name: String,
    val phone: String,
    val address: String,
    val neighborhood: String,
    val notes: String
)

object SupabaseOrders {

    private const val BASE_URL =
        "https://bznceibkjlkwuhwedckm.supabase.co"

    private const val PUBLISHABLE_KEY =
        "sb_publishable_01Qeo8Qwqge7WLf-h1czpA_1yHqm9jo"

    suspend fun createOrder(
        context: Context,
        session: CondorSession,
        name: String,
        phone: String,
        address: String,
        neighborhood: String,
        notes: String,
        cart: Map<String, Int>
    ): CondorOrderResult = withContext(Dispatchers.IO) {

        val items = JSONArray()

        cart.toSortedMap().forEach { (productId, quantity) ->
            if (quantity > 0) {
                items.put(
                    JSONObject()
                        .put("product_id", productId)
                        .put("quantity", quantity)
                )
            }
        }

        if (items.length() == 0) {
            throw IOException("El carrito está vacío.")
        }

        val body = JSONObject()
            .put("p_customer_name", name.trim())
            .put("p_customer_phone", phone.trim())
            .put("p_delivery_address", address.trim())
            .put("p_neighborhood", neighborhood.trim())
            .put("p_delivery_notes", notes.trim())
            .put("p_items", items)

        val fingerprint = sha256(body.toString())
        val requestId = getOrCreateRequestId(context, fingerprint)
        body.put("p_request_id", requestId)

        val connection = URL(
            "$BASE_URL/rest/v1/rpc/create_customer_order_idempotent"
        ).openConnection() as HttpURLConnection

        try {
            connection.requestMethod = "POST"
            connection.connectTimeout = 20000
            connection.readTimeout = 30000
            connection.doOutput = true

            connection.setRequestProperty("apikey", PUBLISHABLE_KEY)
            connection.setRequestProperty(
                "Authorization",
                "Bearer ${session.accessToken}"
            )
            connection.setRequestProperty(
                "Content-Type",
                "application/json"
            )
            connection.setRequestProperty("Accept", "application/json")

            connection.outputStream.use {
                it.write(body.toString().toByteArray(Charsets.UTF_8))
            }

            val code = connection.responseCode
            val stream = if (code in 200..299) {
                connection.inputStream
            } else {
                connection.errorStream
            }

            val response = stream?.bufferedReader()
                ?.use { it.readText() }.orEmpty()

            if (code !in 200..299) {
                val message = try {
                    JSONObject(response).optString(
                        "message",
                        "No se pudo registrar el pedido."
                    )
                } catch (_: Exception) {
                    "No se pudo registrar el pedido. Código $code."
                }

                throw IOException(message)
            }

            val result = JSONObject(response)

            val orderResult = CondorOrderResult(
                orderId = result.getString("order_id"),
                orderNumber = result.get("order_number").toString(),
                totalCop = result.getLong("total_cop")
            )

            clearRequestId(context, fingerprint)

            orderResult
        } finally {
            connection.disconnect()
        }
    }

    private fun sha256(value: String): String {
        val bytes = MessageDigest.getInstance("SHA-256")
            .digest(value.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }

    @Synchronized
    private fun getOrCreateRequestId(
        context: Context,
        fingerprint: String
    ): String {
        val prefs = context.applicationContext.getSharedPreferences(
            "condor_order_retry",
            Context.MODE_PRIVATE
        )
        val preferenceKey = "request_$fingerprint"
        val savedRequestId = prefs.getString(preferenceKey, null)

        if (!savedRequestId.isNullOrBlank()) {
            return savedRequestId
        }

        val newRequestId = UUID.randomUUID().toString()
        val saved = prefs.edit()
            .putString(preferenceKey, newRequestId)
            .commit()

        if (!saved) {
            throw IOException("No se pudo guardar la protección del pedido. Intenta nuevamente.")
        }

        return newRequestId
    }

    private fun clearRequestId(
        context: Context,
        fingerprint: String
    ) {
        context.applicationContext
            .getSharedPreferences("condor_order_retry", Context.MODE_PRIVATE)
            .edit()
            .remove("request_$fingerprint")
            .commit()
    }

    suspend fun loadCustomerData(
        session: CondorSession
    ): CondorCustomerData? = withContext(Dispatchers.IO) {

        fun readTable(path: String): JSONArray {
            val connection = URL("$BASE_URL/rest/v1/$path")
                .openConnection() as HttpURLConnection
            try {
                connection.requestMethod = "GET"
                connection.connectTimeout = 20000
                connection.readTimeout = 30000
                connection.setRequestProperty("apikey", PUBLISHABLE_KEY)
                connection.setRequestProperty("Authorization", "Bearer ${session.accessToken}")
                connection.setRequestProperty("Accept", "application/json")

                val code = connection.responseCode
                val stream = if (code in 200..299) connection.inputStream else connection.errorStream
                val response = stream?.bufferedReader()?.use { it.readText() }.orEmpty()

                if (code !in 200..299) {
                    throw IOException("No se pudieron recuperar tus datos. Código $code.")
                }
                return JSONArray(response)
            } finally {
                connection.disconnect()
            }
        }

        val profile = readTable(
            "customer_profiles?select=full_name,phone&user_id=eq.${session.userId}&limit=1"
        ).optJSONObject(0) ?: return@withContext null

        val order = readTable(
            "orders?select=delivery_address,neighborhood,delivery_notes" +
                "&customer_id=eq.${session.userId}&order=created_at.desc&limit=1"
        ).optJSONObject(0)

        CondorCustomerData(
            name = profile.optString("full_name"),
            phone = profile.optString("phone"),
            address = order?.optString("delivery_address").orEmpty(),
            neighborhood = order?.optString("neighborhood").orEmpty(),
            notes = order?.optString("delivery_notes").orEmpty()
        )
    }


    suspend fun loadCustomerOrders(
        session: CondorSession
    ): List<CondorOrderSummary> = withContext(Dispatchers.IO) {
        val rows = readRestTable(
            session,
            "orders?select=id,order_number,status,created_at" +
                "&customer_id=eq.${session.userId}&order=created_at.desc&limit=50"
        )

        buildList {
            for (i in 0 until rows.length()) {
                val row = rows.getJSONObject(i)
                add(
                    CondorOrderSummary(
                        id = row.getString("id"),
                        orderNumber = row.getLong("order_number"),
                        status = row.optString("status", "pending"),
                        createdAt = row.optString("created_at")
                    )
                )
            }
        }
    }

    suspend fun loadOrderItems(
        session: CondorSession,
        orderId: String
    ): List<CondorOrderItem> = withContext(Dispatchers.IO) {
        val rows = readRestTable(
            session,
            "order_items?select=product_name,quantity,unit_price_cop,units_per_sale,line_total_cop" +
                "&order_id=eq.$orderId&order=created_at.asc"
        )

        buildList {
            for (i in 0 until rows.length()) {
                val row = rows.getJSONObject(i)
                add(
                    CondorOrderItem(
                        productName = row.optString("product_name"),
                        quantity = row.optInt("quantity"),
                        unitPriceCop = row.optLong("unit_price_cop"),
                        unitsPerSale = row.optInt("units_per_sale"),
                        lineTotalCop = row.optLong("line_total_cop")
                    )
                )
            }
        }
    }

    private fun readRestTable(
        session: CondorSession,
        path: String
    ): JSONArray {
        val connection = URL("$BASE_URL/rest/v1/$path")
            .openConnection() as HttpURLConnection

        try {
            connection.requestMethod = "GET"
            connection.connectTimeout = 20000
            connection.readTimeout = 30000
            connection.setRequestProperty("apikey", PUBLISHABLE_KEY)
            connection.setRequestProperty(
                "Authorization",
                "Bearer ${session.accessToken}"
            )
            connection.setRequestProperty("Accept", "application/json")

            val code = connection.responseCode
            val stream = if (code in 200..299) {
                connection.inputStream
            } else {
                connection.errorStream
            }
            val response = stream?.bufferedReader()
                ?.use { it.readText() }.orEmpty()

            if (code !in 200..299) {
                throw IOException(
                    "No se pudo consultar el historial. Código $code."
                )
            }
            return JSONArray(response)
        } finally {
            connection.disconnect()
        }
    }

}
