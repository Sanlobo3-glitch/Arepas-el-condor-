package com.arepaselcondor.app

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

enum class CondorIconType {
    Cart, Refresh, Home, Package, User, Close, Check, Clock
}

@Composable
fun CondorIcon(
    type: CondorIconType,
    tint: Color,
    iconSize: Dp = 22.dp,
    description: String? = null,
    modifier: Modifier = Modifier
) {
    val accessibleModifier = if (description != null) {
        Modifier.semantics { contentDescription = description }
    } else Modifier

    Canvas(modifier = modifier.size(iconSize).then(accessibleModifier)) {
        val u = size.minDimension / 24f
        val sw = 2f * u
        val stroke = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)

        fun line(x1: Float, y1: Float, x2: Float, y2: Float) {
            drawLine(tint, Offset(x1*u, y1*u), Offset(x2*u, y2*u), sw, cap = StrokeCap.Round)
        }

        fun path(points: List<Pair<Float, Float>>, close: Boolean = false) {
            val p = Path().apply {
                moveTo(points.first().first*u, points.first().second*u)
                points.drop(1).forEach { lineTo(it.first*u, it.second*u) }
                if (close) close()
            }
            drawPath(p, tint, style = stroke)
        }

        when (type) {
            CondorIconType.Cart -> {
                line(3f, 4f, 6f, 4f)
                line(6f, 4f, 8f, 17f)
                line(8f, 17f, 20f, 17f)
                path(listOf(7f to 8f, 21f to 8f, 19f to 14f, 9f to 14f))
                drawCircle(tint, 1.4f*u, Offset(10f*u, 21f*u))
                drawCircle(tint, 1.4f*u, Offset(18f*u, 21f*u))
            }
            CondorIconType.Refresh -> {
                path(listOf(20f to 8f, 19f to 4f, 16f to 7f))
                path(listOf(19f to 6f, 17f to 5f, 14f to 4f, 10f to 4f, 7f to 6f, 5f to 9f))
                path(listOf(4f to 16f, 5f to 20f, 8f to 17f))
                path(listOf(5f to 18f, 7f to 20f, 11f to 20f, 15f to 19f, 18f to 16f, 19f to 13f))
            }
            CondorIconType.Home -> {
                path(listOf(3f to 11f, 12f to 3f, 21f to 11f))
                path(listOf(6f to 10f, 6f to 21f, 18f to 21f, 18f to 10f))
                line(10f, 21f, 10f, 14f)
                line(10f, 14f, 14f, 14f)
                line(14f, 14f, 14f, 21f)
            }
            CondorIconType.Package -> {
                path(listOf(3f to 7f, 12f to 2.5f, 21f to 7f, 12f to 12f, 3f to 7f))
                path(listOf(3f to 7f, 3f to 18f, 12f to 22f, 21f to 18f, 21f to 7f))
                line(12f, 12f, 12f, 22f)
                line(7.5f, 5f, 16.5f, 9.5f)
            }
            CondorIconType.User -> {
                drawCircle(tint, 4f*u, Offset(12f*u, 7.5f*u), style = stroke)
                path(listOf(3f to 21f, 4f to 17f, 7f to 14f, 12f to 13f, 17f to 14f, 20f to 17f, 21f to 21f))
            }
            CondorIconType.Close -> {
                line(5f, 5f, 19f, 19f)
                line(19f, 5f, 5f, 19f)
            }
            CondorIconType.Check -> {
                drawCircle(tint, 10f*u, Offset(12f*u, 12f*u), style = stroke)
                path(listOf(7f to 12f, 10.5f to 15.5f, 17.5f to 8.5f))
            }
            CondorIconType.Clock -> {
                drawCircle(tint, 9f*u, Offset(12f*u, 12f*u), style = stroke)
                line(12f, 6.5f, 12f, 12f)
                line(12f, 12f, 16f, 14.5f)
            }
        }
    }
}
