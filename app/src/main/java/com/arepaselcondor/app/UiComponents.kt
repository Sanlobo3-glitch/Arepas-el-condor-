package com.arepaselcondor.app

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale

// ------------------------------------------------------------------ Paleta
val CondorGreen = Color(0xFF39833C)
val CondorGreenDark = Color(0xFF1B4D20)
val CondorLime = Color(0xFFE5D900)
val CondorOrange = Color(0xFFB45309)
val CondorOrangeLight = Color(0xFFD97706)
val CondorCream = Color(0xFFFFF8ED)
val CondorInk = Color(0xFF382316)
val CondorRed = Color(0xFFDC2626)
val CondorHeaderBrush = Brush.verticalGradient(listOf(CondorGreenDark, CondorGreen))

// ---------------------------------------------------------------- Botones

@Composable
fun CondorButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    leadingIcon: CondorIconType? = null,
    colors: List<Color> = listOf(CondorGreen, CondorGreenDark),
    height: Dp = 54.dp
) {
    val shape = RoundedCornerShape(50)
    val fill = if (enabled) colors else listOf(Color(0xFF9CA3AF), Color(0xFF9CA3AF))
    Box(
        modifier = modifier
            .height(height)
            .shadow(if (enabled) 6.dp else 0.dp, shape)
            .clip(shape)
            .background(Brush.horizontalGradient(fill))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 18.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (loading) {
                CircularProgressIndicator(
                    color = Color.White,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
            } else if (leadingIcon != null) {
                CondorIcon(leadingIcon, Color.White, 18.dp)
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text,
                color = Color.White,
                fontWeight = FontWeight.Black,
                fontSize = 15.sp,
                maxLines = 1
            )
        }
    }
}

@Composable
fun CondorOutlinedButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    color: Color = CondorOrange,
    height: Dp = 46.dp
) {
    val shape = RoundedCornerShape(50)
    val tint = if (enabled) color else Color(0xFF9CA3AF)
    Box(
        modifier = modifier
            .height(height)
            .clip(shape)
            .background(Color.White)
            .border(2.dp, tint, shape)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 18.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text,
            color = tint,
            fontWeight = FontWeight.Black,
            fontSize = 15.sp,
            maxLines = 1
        )
    }
}

@Composable
fun CondorSkeleton(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "skeleton")
    val alpha by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.9f,
        animationSpec = infiniteRepeatable(tween(800), RepeatMode.Reverse),
        label = "skeletonAlpha"
    )
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFFE5DCCB).copy(alpha = alpha))
    )
}

fun formatCop(value: Long): String =
    "$ " + String.format(Locale.US, "%,d", value).replace(',', '.')

@Composable
fun CondorChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    color: Color = CondorGreen
) {
    val shape = RoundedCornerShape(50)
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .clip(shape)
            .background(if (selected) color else Color.White)
            .border(1.dp, if (selected) color else Color(0xFFE5DCCB), shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Text(
            text,
            color = if (selected) Color.White else CondorInk,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
            maxLines = 1
        )
    }
}

@Composable
fun CondorTag(label: String, color: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(color.copy(alpha = 0.16f))
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(label, color = color, fontWeight = FontWeight.Black, fontSize = 12.sp, maxLines = 1)
    }
}

@Composable
fun CondorBanner(text: String, color: Color) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(color.copy(alpha = 0.14f))
            .padding(12.dp)
    ) {
        Text(text, color = color, fontSize = 13.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun HeaderPill(text: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(Color.White.copy(alpha = 0.18f))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CondorIcon(CondorIconType.Close, Color.White, 16.dp)
        Spacer(Modifier.width(6.dp))
        Text(text, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1)
    }
}

@Composable
fun CondorCard(title: String? = null, content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (title != null) {
                Text(
                    title.uppercase(),
                    color = CondorOrange,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.5.sp
                )
            }
            content()
        }
    }
}

@Composable
fun CondorDivider() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(Color(0xFFE5DCCB))
    )
}

// ------------------------------------------------- Pantallas a pantalla completa

/**
 * Reemplaza a los AlertDialog: ocupa toda la pantalla, respeta el botón Atrás
 * y sube con el teclado.
 */
@Composable
fun OverlayScreen(onBack: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    BackHandler(onBack = onBack)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CondorCream)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            )
            .imePadding(),
        content = content
    )
}

@Composable
fun OverlayHeader(
    title: String,
    subtitle: String,
    actionText: String?,
    onAction: () -> Unit,
    titleIcon: CondorIconType? = null
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
            .background(CondorHeaderBrush)
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (titleIcon != null) {
                CondorIcon(titleIcon, Color.White, 28.dp)
                Spacer(Modifier.width(10.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    title,
                    color = Color.White,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Black
                )
                Text(
                    subtitle,
                    color = CondorLime,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            if (actionText != null) HeaderPill(actionText, onAction)
        }
    }
}

@Composable
fun OverlayBottomBar(content: @Composable ColumnScope.() -> Unit) {
    Surface(
        color = Color.White,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        shadowElevation = 10.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .navigationBarsPadding()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            content = content
        )
    }
}


@Composable
fun CondorBottomNavigation(
    selectedTab: String,
    onHome: () -> Unit,
    onOrders: () -> Unit,
    onProfile: () -> Unit
) {
    Surface(
        color = Color.White,
        shadowElevation = 8.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val activeColor = CondorGreen
            val inactiveColor = CondorInk

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .clickable(onClick = onHome)
                    .padding(horizontal = 12.dp, vertical = 4.dp)
            ) {
                CondorIcon(
                    CondorIconType.Home,
                    if (selectedTab == "inicio") activeColor else inactiveColor,
                    23.dp
                )
                Text(
                    "Inicio",
                    color = if (selectedTab == "inicio") activeColor else inactiveColor,
                    fontWeight = FontWeight.Bold
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .clickable(onClick = onOrders)
                    .padding(horizontal = 12.dp, vertical = 4.dp)
            ) {
                CondorIcon(
                    CondorIconType.Package,
                    if (selectedTab == "pedidos") activeColor else inactiveColor,
                    23.dp
                )
                Text(
                    "Mis pedidos",
                    color = if (selectedTab == "pedidos") activeColor else inactiveColor,
                    fontWeight = FontWeight.Bold
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .clickable(onClick = onProfile)
                    .padding(horizontal = 12.dp, vertical = 4.dp)
            ) {
                CondorIcon(
                    CondorIconType.User,
                    if (selectedTab == "perfil") activeColor else inactiveColor,
                    23.dp
                )
                Text(
                    "Mi perfil",
                    color = if (selectedTab == "perfil") activeColor else inactiveColor,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
