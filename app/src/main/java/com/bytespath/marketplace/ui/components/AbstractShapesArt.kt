package com.bytespath.marketplace.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import com.bytespath.marketplace.ui.theme.LocalBrandColor

@Composable
fun AbstractShapesArt(
    modifier: Modifier = Modifier,
    shapeTint: Color = if (isSystemInDarkTheme()) Color.White else Color.Black
) {
    val brandColor = LocalBrandColor.current
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        drawCircle(
            color = brandColor.copy(alpha = 0.35f),
            radius = w * 0.42f,
            center = Offset(w * 0.88f, h * 0.15f)
        )

        drawCircle(
            color = brandColor.copy(alpha = 0.22f),
            radius = w * 0.35f,
            center = Offset(w * 0.08f, h * 0.85f)
        )

        rotate(degrees = -28f, pivot = Offset(w * 0.5f, h * 0.5f)) {
            drawRoundRect(
                color = shapeTint.copy(alpha = 0.08f),
                topLeft = Offset(w * 0.22f, h * 0.1f),
                size = Size(w * 0.58f, h * 0.8f),
                cornerRadius = CornerRadius(32.dp.toPx(), 32.dp.toPx())
            )
        }

        drawCircle(
            color = shapeTint.copy(alpha = 0.14f),
            radius = 16.dp.toPx(),
            center = Offset(w * 0.72f, h * 0.72f)
        )
    }
}
