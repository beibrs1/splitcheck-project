package com.splitcheck.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.max

class ReceiptShape(
    private val toothWidth: Dp = 18.dp,
    private val toothHeight: Dp = 8.dp,
    private val corner: Dp = 26.dp,
) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val height = with(density) { toothHeight.toPx() }
        val radius = with(density) { corner.toPx() }
        val teeth = max(1, (size.width / with(density) { toothWidth.toPx() }).toInt())
        val step = size.width / teeth
        val bottom = size.height - height

        val path = Path().apply {
            moveTo(0f, radius)
            quadraticTo(0f, 0f, radius, 0f)
            lineTo(size.width - radius, 0f)
            quadraticTo(size.width, 0f, size.width, radius)
            lineTo(size.width, bottom)
            for (i in teeth downTo 1) {
                lineTo(i * step - step / 2, size.height)
                lineTo((i - 1) * step, bottom)
            }
            close()
        }
        return Outline.Generic(path)
    }
}

@Composable
fun ReceiptCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = modifier,
        shape = ReceiptShape(),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 6.dp,
    ) {
        Column(Modifier.padding(start = 22.dp, end = 22.dp, top = 22.dp, bottom = 30.dp), content = content)
    }
}

@Composable
fun DashedDivider(
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.outline,
) {
    Canvas(
        modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp)
            .height(1.dp),
    ) {
        drawLine(
            color = color,
            start = Offset(0f, size.height / 2),
            end = Offset(size.width, size.height / 2),
            strokeWidth = 2.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(7.dp.toPx(), 6.dp.toPx())),
        )
    }
}

fun Modifier.readableWidth(): Modifier = this
    .fillMaxWidth()
    .wrapContentWidth()
    .widthIn(max = 640.dp)
    .fillMaxWidth()
