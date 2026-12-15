package com.arepaselcondor.app

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

data class CondorSession(
    val userId: String,
    val accessToken: String
)

object SupabaseSession {
    private const val BASE_URL =
        "https://bznceibkjlkwuhwedckm.supabase.co"

    private const val PUBLISHABLE_KEY =
        "sb_publishable_01Qeo8Qwqge7WLf-h1czpA_1yHqm9jo"

    private const val PREFS = "condor_secure_session"
    private const val SESSION_KEY = "encrypted_session"
    private const val KEY_ALIAS = "condor_session_key"

    private data class StoredSession(
        val userId: String,
        val accessToken: String,
        val refreshToken: String,
        val expiresAt: Long
    )

    suspend fun getOrCreate(context: Context): CondorSession =
        withContext(Dispatchers.IO) {
            val app = context.applicationContext
            val old = load(app)

            if (old != null && old.expiresAt > System.currentTimeMillis() + 60000) {
                return@withContext CondorSession(old.userId, old.accessToken)
            }

            if (old != null) {
                try {
                    val refreshed = refresh(old)
                    save(app, refreshed)
                    return@withContext CondorSession(
                        refreshed.userId,
                        refreshed.accessToken
                    )
                } catch (e: SupabaseHttpException) {
                    if (e.statusCode != 400 && e.statusCode != 401) {
                        throw e
                    }
                    // Solo se crea otra sesión si Supabase rechaza
                    // expresamente el token de renovación.
                }
            }

            val created = anonymousSignIn()
            save(app, created)

            CondorSession(created.userId, created.accessToken)
        }

    suspend fun registerDeviceToken(context: Context, fcmToken: String) {
        require(fcmToken.length in 20..4096)

        val session = getOrCreate(context)

        withContext(Dispatchers.IO) {
            val connection = (URL("$BASE_URL/functions/v1/register-device")
                .openConnection() as HttpURLConnection)

            try {
                connection.requestMethod = "POST"
                connection.connectTimeout = 20000
                connection.readTimeout = 20000
                connection.doOutput = true
                connection.setRequestProperty("apikey", PUBLISHABLE_KEY)
                connection.setRequestProperty(
                    "Authorization",
                    "Bearer ${session.accessToken}"
                )
                connection.setRequestProperty("Content-Type", "application/json")
                connection.setRequestProperty("Accept", "application/json")

                val body = JSONObject().put("fcm_token", fcmToken)
                connection.outputStream.use {
                    it.write(body.toString().toByteArray(Charsets.UTF_8))
                }

                val code = connection.responseCode
                if (code !in 200..299) {
                    throw IOException("No se pudo registrar el dispositivo ($code).")
                }
            } finally {
                connection.disconnect()
            }
        }
    }

    private fun anonymousSignIn(): StoredSession {
        val response = request(
            "/auth/v1/signup",
            JSONObject().put("data", JSONObject())
        )
        return parseSession(response, null)
    }

    private fun refresh(old: StoredSession): StoredSession {
        val response = request(
            "/auth/v1/token?grant_type=refresh_token",
            JSONObject().put("refresh_token", old.refreshToken)
        )
        return parseSession(response, old.userId)
    }

    private fun parseSession(
        json: JSONObject,
        previousUserId: String?
    ): StoredSession {
        val user = json.optJSONObject("user")
        val userId = user?.optString("id")
            ?.takeIf { !it.isNullOrBlank() }
            ?: previousUserId
            ?: throw IOException("Supabase no devolvió el identificador del cliente.")

        val access = json.optString("access_token")
        val refresh = json.optString("refresh_token")

        if (access.isBlank() || refresh.isBlank()) {
            throw IOException("Supabase no devolvió los tokens de sesión.")
        }

        val expiresIn = json.optLong("expires_in", 3600)

        return StoredSession(
            userId = userId,
            accessToken = access,
            refreshToken = refresh,
            expiresAt = System.currentTimeMillis() + expiresIn * 1000
        )
    }

    private class SupabaseHttpException(
        val statusCode: Int
    ) : IOException("Error de conexión con Supabase ($statusCode).")

    private fun request(path: String, body: JSONObject): JSONObject {
        val connection = (URL("$BASE_URL$path").openConnection()
            as HttpURLConnection)

        try {
            connection.requestMethod = "POST"
            connection.connectTimeout = 20000
            connection.readTimeout = 20000
            connection.doOutput = true
            connection.setRequestProperty("apikey", PUBLISHABLE_KEY)
            connection.setRequestProperty("Content-Type", "application/json")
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

            val response = stream?.bufferedReader()?.use { it.readText() }.orEmpty()

            if (code !in 200..299) {
                throw SupabaseHttpException(code)
            }

            return JSONObject(response)
        } finally {
            connection.disconnect()
        }
    }

    private fun save(context: Context, session: StoredSession) {
        val json = JSONObject()
            .put("user_id", session.userId)
            .put("access_token", session.accessToken)
            .put("refresh_token", session.refreshToken)
            .put("expires_at", session.expiresAt)

        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, getSecretKey())

        val encrypted = cipher.doFinal(json.toString().toByteArray(Charsets.UTF_8))
        val combined = cipher.iv + encrypted

        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(SESSION_KEY, Base64.encodeToString(combined, Base64.NO_WRAP))
            .apply()
    }

    private fun load(context: Context): StoredSession? {
        return try {
            val encoded = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getString(SESSION_KEY, null) ?: return null

            val combined = Base64.decode(encoded, Base64.NO_WRAP)
            val iv = combined.copyOfRange(0, 12)
            val encrypted = combined.copyOfRange(12, combined.size)

            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(
                Cipher.DECRYPT_MODE,
                getSecretKey(),
                GCMParameterSpec(128, iv)
            )

            val json = JSONObject(
                String(cipher.doFinal(encrypted), Charsets.UTF_8)
            )

            StoredSession(
                userId = json.getString("user_id"),
                accessToken = json.getString("access_token"),
                refreshToken = json.getString("refresh_token"),
                expiresAt = json.getLong("expires_at")
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun getSecretKey(): SecretKey {
        val keyStore = KeyStore.getInstance("AndroidKeyStore")
        keyStore.load(null)

        val existing = keyStore.getKey(KEY_ALIAS, null)
        if (existing is SecretKey) return existing

        val generator = KeyGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_AES,
            "AndroidKeyStore"
        )

        generator.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setRandomizedEncryptionRequired(true)
                .build()
        )

        return generator.generateKey()
    }
}
