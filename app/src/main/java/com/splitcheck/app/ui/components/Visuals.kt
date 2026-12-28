package com.splitcheck.app.ui.components

import com.splitcheck.app.ui.theme.HeroColor
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.draw.drawBehind
import com.splitcheck.app.ui.theme.Ink
import com.splitcheck.app.ui.theme.OnAccent
import com.splitcheck.app.ui.theme.Accent
import com.splitcheck.app.R
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.painterResource
import androidx.compose.material3.Icon
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.splitcheck.app.ui.theme.AvatarColors
import kotlin.math.abs

/**
 * Цветная шапка позади содержимого. Нижние [overlap] остаются без фона — туда заходит первая карточка.
 * [height] задаёт высоту шапки явно, если содержимое длиннее неё.
 */
@Composable
fun Modifier.heroBackground(overlap: Dp = 0.dp, height: Dp? = null): Modifier {
    val color = HeroColor
    return drawBehind {
        val radius = 28.dp.toPx()
        val bottom = height?.toPx() ?: (size.height - overlap.toPx())
        drawRoundRect(color, Offset(0f, -radius), Size(size.width, bottom + radius), CornerRadius(radius))
    }
}

@Composable
fun SoftCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 0.dp,
    ) {
        Column(Modifier.padding(18.dp), content = content)
    }
}

fun avatarColor(name: String): Color = AvatarColors[abs(name.hashCode()) % AvatarColors.size]

/** «Я» всегда выделен контрастным кружком, у друзей — свой цвет. */
@Composable
fun Avatar(
    name: String,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
) {
    val isMe = name == stringResource(R.string.me_name)
    Box(
        modifier
            .size(size)
            .clip(CircleShape)
            .background(if (isMe) Accent else avatarColor(name).copy(alpha = 0.22f)),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            name.take(1).uppercase(),
            color = if (isMe) OnAccent else Ink,
            fontWeight = FontWeight.SemiBold,
            fontSize = (size.value * 0.42f).sp,
        )
    }
}

@Composable
fun IconBadge(
    @DrawableRes icon: Int,
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 46.dp,
) {
    Box(
        modifier
            .size(size)
            .clip(RoundedCornerShape(size * 0.3f))
            .background(tint.copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(painterResource(icon), contentDescription = null, tint = tint, modifier = Modifier.size(size * 0.52f))
    }
}
