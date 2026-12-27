package com.arepaselcondor.app

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/**
 * Guarda y carga la foto de perfil del cliente.
 * Separado de CustomerAvatar.kt sin cambiar comportamiento.
 */

object CustomerAvatarStorage {

    suspend fun loadSignedUrl(session: CondorSession): String? =
        withContext(Dispatchers.IO) {

            val rows = request(
                "/rest/v1/customer_avatars?select=avatar_path" +
                    "&user_id=eq.${session.userId}&limit=1",
                "GET",
                session
            )

            val path = JSONArray(rows)
                .optJSONObject(0)
                ?.optString("avatar_path")
                ?.takeIf { it.isNotBlank() }
                ?: return@withContext null

            val body = JSONObject().put("expiresIn", 3600)
            val response = request(
                "/storage/v1/object/sign/customer-avatars/$path",
                "POST",
                session,
                body.toString().toByteArray(),
                "application/json"
            )

            val signed = JSONObject(response).optString(
                "signedURL",
                JSONObject(response).optString("signedUrl")
            )

            if (signed.isBlank()) return@withContext null

            when {
                signed.startsWith("http") -> signed
                signed.startsWith("/storage/v1/") ->
                    SupabaseConfig.BASE_URL + signed
                else -> SupabaseConfig.BASE_URL + "/storage/v1" + signed
            }
        }

    suspend fun upload(
        context: Context,
        session: CondorSession,
        uri: Uri
    ): String = withContext(Dispatchers.IO) {

        val bytes = compressImage(context, uri)
        val path = "${session.userId}/avatar.jpg"

        request(
            "/storage/v1/object/customer-avatars/$path",
            "PUT",
            session,
            bytes,
            "image/jpeg",
            mapOf("x-upsert" to "true")
        )

        val profile = JSONObject()
            .put("user_id", session.userId)
            .put("avatar_path", path)
            .put("updated_at", java.time.Instant.now().toString())

        request(
            "/rest/v1/customer_avatars?on_conflict=user_id",
            "POST",
            session,
            profile.toString().toByteArray(),
            "application/json",
            mapOf("Prefer" to "resolution=merge-duplicates,return=minimal")
        )

        loadSignedUrl(session)
            ?: throw IOException("La foto se guardó, pero no se pudo mostrar.")
    }

    suspend fun delete(session: CondorSession) =
        withContext(Dispatchers.IO) {

            val path = "${session.userId}/avatar.jpg"
            val body = JSONObject()
                .put("prefixes", JSONArray().put(path))

            request(
                "/storage/v1/object/customer-avatars",
                "DELETE",
                session,
                body.toString().toByteArray(),
                "application/json"
            )

            request(
                "/rest/v1/customer_avatars?user_id=eq.${session.userId}",
                "DELETE",
                session
            )
        }

    private fun request(
        path: String,
        method: String,
        session: CondorSession,
        body: ByteArray? = null,
        contentType: String? = null,
        extraHeaders: Map<String, String> = emptyMap()
    ): String {

        val connection =
            URL("${SupabaseConfig.BASE_URL}$path").openConnection() as HttpURLConnection

        try {
            connection.requestMethod = method
            connection.connectTimeout = 20000
            connection.readTimeout = 30000

            connection.setRequestProperty("apikey", SupabaseConfig.PUBLISHABLE_KEY)
            connection.setRequestProperty(
                "Authorization",
                "Bearer ${session.accessToken}"
            )
            connection.setRequestProperty("Accept", "application/json")

            if (contentType != null) {
                connection.setRequestProperty("Content-Type", contentType)
            }

            extraHeaders.forEach { (key, value) ->
                connection.setRequestProperty(key, value)
            }

            if (body != null) {
                connection.doOutput = true
                connection.setFixedLengthStreamingMode(body.size)
                connection.outputStream.use { it.write(body) }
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
                throw IOException(
                    "Supabase no pudo procesar la foto. Código $code."
                )
            }

            return response
        } finally {
            connection.disconnect()
        }
    }

    private fun compressImage(
        context: Context,
        uri: Uri
    ): ByteArray {

        val resolver = context.contentResolver

        val bitmap = if (Build.VERSION.SDK_INT >= 28) {
            val source = ImageDecoder.createSource(resolver, uri)

            ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE

                val width = info.size.width
                val height = info.size.height
                val ratio = minOf(1f, 512f / maxOf(width, height))

                decoder.setTargetSize(
                    (width * ratio).toInt().coerceAtLeast(1),
                    (height * ratio).toInt().coerceAtLeast(1)
                )
            }
        } else {
            val original = resolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it)
            } ?: throw IOException(
                "Android no pudo decodificar esta imagen."
            )

            val maxDimension = maxOf(original.width, original.height)

            if (maxDimension > 512) {
                val ratio = 512f / maxDimension
                Bitmap.createScaledBitmap(
                    original,
                    (original.width * ratio).toInt().coerceAtLeast(1),
                    (original.height * ratio).toInt().coerceAtLeast(1),
                    true
                ).also { original.recycle() }
            } else {
                original
            }
        }

        val output = ByteArrayOutputStream()
        var quality = 86

        do {
            output.reset()
            bitmap.compress(Bitmap.CompressFormat.JPEG, quality, output)
            quality -= 8
        } while (output.size() > 1_900_000 && quality >= 38)

        bitmap.recycle()

        val result = output.toByteArray()

        if (result.isEmpty() || result.size > 2_097_152) {
            throw IOException("No se pudo comprimir la imagen al tamaño permitido.")
        }

        return result
    }
}
