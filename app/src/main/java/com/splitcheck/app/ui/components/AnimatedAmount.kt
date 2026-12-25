package com.splitcheck.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import com.splitcheck.app.domain.MoneyFormatter
import java.math.BigDecimal

@Composable
fun AnimatedAmount(
    amount: BigDecimal,
    currency: String,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
) {
    val animatable = remember { Animatable(amount.toFloat()) }
    LaunchedEffect(amount) {
        animatable.animateTo(amount.toFloat(), tween(durationMillis = 700, easing = FastOutSlowInEasing))
    }
    val animatedColor by animateColorAsState(color, label = "amountColor")
    val shown = if (animatable.isRunning) animatable.value.toBigDecimal() else amount

    BasicText(
        text = MoneyFormatter.format(shown, currency),
        modifier = modifier,
        style = style.copy(color = animatedColor),
        maxLines = 1,
        overflow = TextOverflow.Clip,
        autoSize = TextAutoSize.StepBased(minFontSize = 16.sp, maxFontSize = style.fontSize),
    )
}
