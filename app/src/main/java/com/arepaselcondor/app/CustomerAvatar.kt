package com.arepaselcondor.app

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import kotlinx.coroutines.launch

/**
 * Ventana para ver y cambiar la foto de perfil.
 * La lógica de guardado vive en CustomerAvatarStorage.kt.
 */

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
