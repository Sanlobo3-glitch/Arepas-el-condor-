package com.arepaselcondor.app

import android.content.Context
import org.json.JSONObject

object CartStorage {

    private const val PREFS_NAME = "condor_cart_storage"
    private const val CART_KEY = "saved_cart"

    fun load(context: Context): Map<String, Int> {
        return try {
            val json = context
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getString(CART_KEY, "{}") ?: "{}"

            val objectJson = JSONObject(json)
            val result = mutableMapOf<String, Int>()
            val keys = objectJson.keys()

            while (keys.hasNext()) {
                val id = keys.next()
                val quantity = objectJson.optInt(id, 0)

                if (id.isNotBlank() && quantity in 1..1000) {
                    result[id] = quantity
                }
            }

            result
        } catch (_: Exception) {
            emptyMap()
        }
    }

    fun save(context: Context, cart: Map<String, Int>) {
        val json = JSONObject()

        cart.forEach { (id, quantity) ->
            if (id.isNotBlank() && quantity in 1..1000) {
                json.put(id, quantity)
            }
        }

        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(CART_KEY, json.toString())
            .apply()
    }
}
