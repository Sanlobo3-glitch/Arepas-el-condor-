package com.arepaselcondor.app

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import java.io.File

@Composable
fun AppUpdateCard() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var update by remember { mutableStateOf<AppUpdateInfo?>(null) }
    var downloadedApk by remember { mutableStateOf<File?>(null) }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }

    // Comprobar automáticamente al abrir la pantalla.
    LaunchedEffect(Unit) {
        busy = true
        try {
            update = AppUpdateManager.checkForUpdate(context)
        } catch (_: Exception) {
            // Si no hay conexión, no mostrar una tarjeta innecesaria.
        } finally {
            busy = false
        }
    }

    // Sin actualización pendiente, no se dibuja nada ni se reserva espacio.
    val available = update ?: return

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                "Actualización de la aplicación",
                color = Color(0xFF382316),
                fontWeight = FontWeight.Black
            )

            Text(
                "Nueva versión ${available.versionName}",
                color = Color(0xFF39833C),
                fontWeight = FontWeight.Bold
            )

            if (available.releaseNotes.isNotBlank()) {
                Text(
                    available.releaseNotes,
                    color = Color(0xFF66564B)
                )
            }

            if (message.isNotBlank()) {
                Text(message, color = Color(0xFF66564B))
            }

            if (busy) {
                CircularProgressIndicator(color = Color(0xFF39833C))
            } else {
                Button(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF39833C)
                    ),
                    onClick = {
                        scope.launch {
                            busy = true
                            try {
                                val apk = downloadedApk
                                    ?: AppUpdateManager.downloadApk(
                                        context,
                                        available
                                    ).also { downloadedApk = it }

                                val opened =
                                    AppUpdateManager.installApk(context, apk, available.versionCode)

                                message = if (opened) {
                                    "Abriendo el instalador de Android..."
                                } else {
                                    "Permite instalar aplicaciones desde esta app y vuelve a intentarlo."
                                }
                            } catch (e: Exception) {
                                message = e.message
                                    ?: "No se pudo completar la actualización."
                            } finally {
                                busy = false
                            }
                        }
                    }
                ) {
                    Text(
                        if (downloadedApk != null) {
                            "Instalar actualización"
                        } else {
                            "Descargar e instalar"
                        }
                    )
                }

                TextButton(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        scope.launch {
                            busy = true
                            try {
                                val result =
                                    AppUpdateManager.checkForUpdate(context)

                                if (result == null) {
                                    update = null
                                    downloadedApk = null
                                    Toast.makeText(
                                        context,
                                        "Tu aplicación ya está actualizada.",
                                        Toast.LENGTH_LONG
                                    ).show()
                                } else {
                                    update = result
                                    downloadedApk = null
                                    message = "Hay una actualización disponible."
                                }
                            } catch (e: Exception) {
                                message = e.message
                                    ?: "No se pudo comprobar la actualización."
                            } finally {
                                busy = false
                            }
                        }
                    }
                ) {
                    Text("Comprobar de nuevo", color = Color(0xFF39833C))
                }
            }

            Spacer(modifier = Modifier.height(2.dp))

            Text(
                "La instalación solicitará tu confirmación en Android.",
                color = Color(0xFF80746C)
            )
        }
    }
}
