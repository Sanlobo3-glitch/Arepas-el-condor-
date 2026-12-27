package com.arepaselcondor.app

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Pantalla de bienvenida que se muestra al abrir la app.
 * Extraída de MainActivity.kt sin cambiar comportamiento.
 */

@Composable
fun CondorSplash() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(CondorGreenDark, CondorGreen, Color(0xFF6BA43A))
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .statusBarsPadding()
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Image(
                painter = painterResource(R.drawable.logo_condor),
                contentDescription = "Arepas El Cóndor",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(210.dp)
                    .shadow(16.dp, CircleShape)
                    .clip(CircleShape)
                    .border(5.dp, CondorLime, CircleShape)
            )

            Spacer(modifier = Modifier.height(28.dp))

            Text(
                "AREPAS EL CÓNDOR",
                color = Color.White,
                fontSize = 27.sp,
                fontWeight = FontWeight.Black
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                "100% NATURAL",
                color = CondorLime,
                fontSize = 17.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 4.sp
            )

            Spacer(modifier = Modifier.height(18.dp))

            Box(
                modifier = Modifier
                    .width(65.dp)
                    .height(4.dp)
                    .background(CondorLime, RoundedCornerShape(4.dp))
            )

            Spacer(modifier = Modifier.height(22.dp))

            Text(
                "Tradición, sabor y calidad",
                color = Color.White.copy(alpha = 0.9f),
                fontSize = 15.sp
            )

            Spacer(modifier = Modifier.height(30.dp))

            CircularProgressIndicator(
                modifier = Modifier.size(30.dp),
                color = CondorLime,
                strokeWidth = 3.dp
            )
        }
    }
}
