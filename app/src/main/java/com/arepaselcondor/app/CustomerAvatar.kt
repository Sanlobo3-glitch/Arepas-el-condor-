package com.arepaselcondor.app

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.os.Build
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

private const val AVATAR_BASE_URL =
    "https://bznceibkjlkwuhwedckm.supabase.co"

private const val AVATAR_API_KEY =
    "sb_publishable_01Qeo8Qwqge7WLf-h1czpA_1yHqm9jo"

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
                    AVATAR_BASE_URL + signed
                else -> AVATAR_BASE_URL + "/storage/v1" + signed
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
            URL("$AVATAR_BASE_URL$path").openConnection() as HttpURLConnection

        try {
            connection.requestMethod = method
            connection.connectTimeout = 20000
            connection.readTimeout = 30000

            connection.setRequestProperty("apikey", AVATAR_API_KEY)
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

@Composable
fun CustomerAvatarDialog(
    onDismiss: () -> Unit,
    bottomNavigation: @Composable () -> Unit
) {

    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var session by remember { mutableStateOf<CondorSession?>(null) }
    var avatarUrl by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(true) }
    var working by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }

    fun uploadPhoto(uri: Uri) {
        scope.launch {
            working = true
            error = ""

            try {
                val activeSession =
                    session ?: SupabaseSession.getOrCreate(context)

                session = activeSession
                avatarUrl = CustomerAvatarStorage.upload(
                    context,
                    activeSession,
                    uri
                )
            } catch (e: Exception) {
                error = e.message ?: "No se pudo guardar la foto."
            } finally {
                working = false
            }
        }
    }

    val photoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) uploadPhoto(uri)
    }

    LaunchedEffect(Unit) {
        try {
            val activeSession = SupabaseSession.getOrCreate(context)
            session = activeSession
            avatarUrl = CustomerAvatarStorage.loadSignedUrl(activeSession)
        } catch (e: Exception) {
            error = e.message ?: "No se pudo cargar tu perfil."
        } finally {
            loading = false
        }
    }

    OverlayScreen(
        onBack = {
            if (!working) onDismiss()
        }
    ) {
        OverlayHeader(
            title = "Mi foto de perfil",
            subtitle = "Personaliza tu cuenta en Arepas El Cóndor",
            actionText = "Cerrar",
            onAction = {
                if (!working) onDismiss()
            }
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(28.dp),
                colors = CardDefaults.cardColors(
                    containerColor = Color.White
                ),
                elevation = CardDefaults.cardElevation(
                    defaultElevation = 3.dp
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    Text(
                        "Tu imagen de perfil",
                        style = MaterialTheme.typography.titleLarge,
                        color = CondorInk
                    )

                    Box(
                        modifier = Modifier
                            .size(160.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceVariant),
                        contentAlignment = Alignment.Center
                    ) {
                        if (avatarUrl != null) {
                            AsyncImage(
                                model = avatarUrl,
                                contentDescription = "Mi foto de perfil",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(160.dp)
                                    .clip(CircleShape)
                            )
                        } else {
                            CondorIcon(CondorIconType.User, CondorGreen, 58.dp, description = "Sin foto de perfil")
                        }
                    }

                    Text(
                        "Tu foto aparecerá en la información de tu pedido y ayudará a identificar tu perfil.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = CondorInk
                    )

                    if (loading || working) {
                        CircularProgressIndicator(
                            color = CondorGreen
                        )
                        Text(
                            if (loading) "Cargando tu perfil..."
                            else "Guardando los cambios...",
                            style = MaterialTheme.typography.bodySmall,
                            color = CondorGreenDark
                        )
                    }

                    if (error.isNotBlank()) {
                        Text(
                            error,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }

        OverlayBottomBar {
            CondorButton(
                text = "Elegir foto",
                onClick = {
                    photoPicker.launch(
                        PickVisualMediaRequest(
                            ActivityResultContracts.PickVisualMedia.ImageOnly
                        )
                    )
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = !working && !loading,
                loading = working
            )

            if (avatarUrl != null) {
                TextButton(
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !working,
                    onClick = {
                        scope.launch {
                            working = true
                            error = ""
                            try {
                                val activeSession = session
                                    ?: SupabaseSession.getOrCreate(context)

                                CustomerAvatarStorage.delete(activeSession)
                                avatarUrl = null
                            } catch (e: Exception) {
                                error = e.message
                                    ?: "No se pudo quitar la foto."
                            } finally {
                                working = false
                            }
                        }
                    }
                ) {
                    Text(
                        "Quitar foto",
                        color = CondorRed
                    )
                }
            }
        }

        bottomNavigation()
    }
}
